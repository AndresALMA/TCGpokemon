package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionDispatcher;
import ar.edu.utn.frc.tup.piii.engine.actions.EndTurnAction;
import ar.edu.utn.frc.tup.piii.engine.actions.UseAbilityAction;
import ar.edu.utn.frc.tup.piii.engine.actions.UseStadiumAction;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for G31 effects: Batch 17 — sv3pt5 pool closure.
 *
 * - sv3pt5-132 Ditto, Ability "Transformative Start": "Once during your first turn, if this
 *   Pokémon is in the Active Spot, you may search your deck and choose a Basic Pokémon you find
 *   there, except any Ditto. If you do, discard this Pokémon and all attached cards, and put the
 *   chosen Pokémon in its place. Then, shuffle your deck." Attack Splup [C] 10 is pure damage.
 * - sv3pt5-157 Cycling Road (Stadium): "Once during each player's turn, that player may discard
 *   a Basic Energy card from their hand in order to draw a card."
 *
 * Card text verified from sv3pt5.json printedText fields (checkedAt 2026-06-09).
 */
class EffectsG31Test {

    private EffectRegistry registry;
    private GameState state;
    private List<GameEvent> events;
    private ActionDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        CoinFlipper flipper = new CoinFlipper();
        StatusEffectManager statusMgr = new StatusEffectManager(flipper, registry);
        events = new ArrayList<>();
        state = buildState();
        state.getPlayer1().setActivePokemon(pokemon("p1-active", "Active-P1", 100));
        state.getPlayer2().setActivePokemon(pokemon("p2-active", "Active-P2", 100));
        KnockoutResolver knockoutResolver = new KnockoutResolver(new VictoryConditionChecker());
        dispatcher = new ActionDispatcher(
                new RuleValidator(new EnergyCostMatcher(), registry),
                new EnergyCostMatcher(),
                statusMgr,
                new TurnManager(statusMgr, knockoutResolver),
                null,
                new DamageCalculator(),
                flipper,
                knockoutResolver,
                registry
        );
    }

    // ── G31 registration smoke tests ─────────────────────────────────────────

    @Test
    @DisplayName("G31 registrations — Ditto ability and Cycling Road stadium action are registered")
    void g31_registrationSmoke() {
        assertTrue(registry.forAbility("sv3pt5-132").isPresent(), "Transformative Start ability");
        assertTrue(registry.forStadiumAction("sv3pt5-157").isPresent(), "Cycling Road stadium action");
        // Splup [C] 10 is pure damage — must NOT have a registration
        assertTrue(registry.forAttack("sv3pt5-132", "Splup").isEmpty(), "Splup is pure damage");
    }

    // ── sv3pt5-132 Ditto — Transformative Start ──────────────────────────────

    @Test
    @DisplayName("Transformative Start — replaces active Ditto with first non-Ditto Basic from deck; Ditto and attachments discarded")
    void transformativeStart_happyPath() {
        PokemonInPlay ditto = dittoPip();
        EnergyCard attached = energyCard("e-attached", "Water Energy", List.of("Basic"));
        ditto.getAttachedEnergies().add(attached);
        state.getPlayer1().setActivePokemon(ditto);
        // deck: another Ditto (excluded), a Stage 1 (excluded), then a Basic (chosen)
        PokemonCard otherDitto = basicPokemonCard("deck-ditto", "Ditto");
        PokemonCard stage1 = stage1PokemonCard("deck-stage1", "Vaporeon");
        PokemonCard pikachu = basicPokemonCard("deck-pikachu", "Pikachu");
        state.getPlayer1().getDeck().addAll(List.of(otherDitto, stage1, pikachu));

        dispatcher.dispatch(new UseAbilityAction("g31", "p1", -1, "Transformative Start", null),
                state, events::add);

        assertSame(pikachu, state.getPlayer1().getActivePokemon().getCard(), "Pikachu put in Ditto's place");
        assertEquals(0, state.getPlayer1().getActivePokemon().getDamageCounters(), "replacement enters fresh");
        assertTrue(state.getPlayer1().getActivePokemon().getAttachedEnergies().isEmpty(),
                "attached cards do not transfer");
        assertTrue(state.getPlayer1().getDiscardPile().contains(ditto.getCard()), "Ditto discarded");
        assertTrue(state.getPlayer1().getDiscardPile().contains(attached), "attached Energy discarded");
        assertEquals(2, state.getPlayer1().getDeck().size(), "chosen Pokémon left the deck");
        assertFalse(state.getPlayer1().getDeck().contains(pikachu));
    }

    @Test
    @DisplayName("Transformative Start — cannot be used after the player's first turn")
    void transformativeStart_notFirstTurn_throws() {
        PokemonInPlay ditto = dittoPip();
        state.getPlayer1().setActivePokemon(ditto);
        state.getPlayer1().getDeck().add(basicPokemonCard("deck-pikachu", "Pikachu"));
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertThrows(RuleViolationException.class, () ->
                dispatcher.dispatch(new UseAbilityAction("g31", "p1", -1, "Transformative Start", null),
                        state, events::add));
    }

    @Test
    @DisplayName("Transformative Start — cannot be used from the bench (Active Spot only)")
    void transformativeStart_onBench_throws() {
        PokemonInPlay ditto = dittoPip();
        state.getPlayer1().getBench().add(ditto);
        state.getPlayer1().getDeck().add(basicPokemonCard("deck-pikachu", "Pikachu"));

        assertThrows(RuleViolationException.class, () ->
                dispatcher.dispatch(new UseAbilityAction("g31", "p1", 0, "Transformative Start", null),
                        state, events::add));
    }

    @Test
    @DisplayName("Transformative Start — no eligible Basic in deck: Ditto stays, deck shuffled, ability consumed")
    void transformativeStart_noEligibleTarget_noTransform() {
        PokemonInPlay ditto = dittoPip();
        state.getPlayer1().setActivePokemon(ditto);
        state.getPlayer1().getDeck().add(basicPokemonCard("deck-ditto-2", "Ditto"));
        state.getPlayer1().getDeck().add(stage1PokemonCard("deck-stage1", "Vaporeon"));

        dispatcher.dispatch(new UseAbilityAction("g31", "p1", -1, "Transformative Start", null),
                state, events::add);

        assertSame(ditto, state.getPlayer1().getActivePokemon(), "Ditto still active");
        assertEquals(2, state.getPlayer1().getDeck().size(), "deck unchanged in size");
        assertTrue(state.getPlayer1().getDiscardPile().isEmpty(), "nothing discarded");
        assertTrue(ditto.isAbilityUsedThisTurn(), "ability consumed");
    }

    @Test
    @DisplayName("Transformative Start — cannot be used on the opponent's turn")
    void transformativeStart_notYourTurn_throws() {
        PokemonInPlay ditto = dittoPip();
        state.getPlayer1().setActivePokemon(ditto);
        state.getPlayer1().getDeck().add(basicPokemonCard("deck-pikachu", "Pikachu"));
        state.setCurrentPlayerId("p2");

        assertThrows(RuleViolationException.class, () ->
                dispatcher.dispatch(new UseAbilityAction("g31", "p1", -1, "Transformative Start", null),
                        state, events::add));
    }

    // ── sv3pt5-157 Cycling Road — discard Basic Energy to draw 1 ─────────────

    @Test
    @DisplayName("Cycling Road — discards a Basic Energy from hand and draws a card")
    void cyclingRoad_happyPath() {
        state.setStadium(cyclingRoad());
        EnergyCard energy = energyCard("e-hand", "Fire Energy", List.of("Basic"));
        state.getPlayer1().getHand().add(energy);
        Card top = basicPokemonCard("deck-top", "Pikachu");
        state.getPlayer1().getDeck().add(top);

        dispatcher.dispatch(new UseStadiumAction("g31", "p1", null), state, events::add);

        assertTrue(state.getPlayer1().getDiscardPile().contains(energy), "Basic Energy discarded");
        assertFalse(state.getPlayer1().getHand().contains(energy));
        assertTrue(state.getPlayer1().getHand().contains(top), "drew the top deck card");
        assertTrue(state.getPlayer1().getDeck().isEmpty());
        assertTrue(state.getPlayer1().isUsedStadiumActionThisTurn(), "once-per-turn flag set");
    }

    @Test
    @DisplayName("Cycling Road — selectedCardId picks the specific Basic Energy to discard")
    void cyclingRoad_selectedCardId() {
        state.setStadium(cyclingRoad());
        EnergyCard fire = energyCard("e-fire", "Fire Energy", List.of("Basic"));
        EnergyCard water = energyCard("e-water", "Water Energy", List.of("Basic"));
        state.getPlayer1().getHand().addAll(List.of(fire, water));
        state.getPlayer1().getDeck().add(basicPokemonCard("deck-top", "Pikachu"));

        dispatcher.dispatch(new UseStadiumAction("g31", "p1", "e-water"), state, events::add);

        assertTrue(state.getPlayer1().getDiscardPile().contains(water), "chosen Energy discarded");
        assertTrue(state.getPlayer1().getHand().contains(fire), "other Energy kept");
    }

    @Test
    @DisplayName("Cycling Road — Special Energy does not pay the cost")
    void cyclingRoad_specialEnergyDoesNotQualify() {
        state.setStadium(cyclingRoad());
        EnergyCard special = energyCard("e-special", "Double Colorless Energy", List.of("Special"));
        state.getPlayer1().getHand().add(special);
        state.getPlayer1().getDeck().add(basicPokemonCard("deck-top", "Pikachu"));

        assertThrows(RuleViolationException.class, () ->
                dispatcher.dispatch(new UseStadiumAction("g31", "p1", null), state, events::add));
        assertTrue(state.getPlayer1().getHand().contains(special), "hand untouched");
    }

    @Test
    @DisplayName("Cycling Road — cannot be used twice in the same turn")
    void cyclingRoad_oncePerTurn() {
        state.setStadium(cyclingRoad());
        state.getPlayer1().getHand().add(energyCard("e-1", "Fire Energy", List.of("Basic")));
        state.getPlayer1().getHand().add(energyCard("e-2", "Fire Energy", List.of("Basic")));
        state.getPlayer1().getDeck().add(basicPokemonCard("deck-1", "Pikachu"));
        state.getPlayer1().getDeck().add(basicPokemonCard("deck-2", "Eevee"));

        dispatcher.dispatch(new UseStadiumAction("g31", "p1", null), state, events::add);
        assertThrows(RuleViolationException.class, () ->
                dispatcher.dispatch(new UseStadiumAction("g31", "p1", null), state, events::add));
    }

    @Test
    @DisplayName("Cycling Road — each player may use it once on their own turn; flag resets at end of turn")
    void cyclingRoad_eachPlayerOncePerTurn() {
        state.setStadium(cyclingRoad());
        state.getPlayer1().getHand().add(energyCard("e-p1", "Fire Energy", List.of("Basic")));
        state.getPlayer2().getHand().add(energyCard("e-p2", "Water Energy", List.of("Basic")));
        // decks need cards: draw at next startTurn + Cycling Road draws
        for (int i = 0; i < 3; i++) {
            state.getPlayer1().getDeck().add(basicPokemonCard("d1-" + i, "Pikachu"));
            state.getPlayer2().getDeck().add(basicPokemonCard("d2-" + i, "Eevee"));
        }

        dispatcher.dispatch(new UseStadiumAction("g31", "p1", null), state, events::add);
        // opponent may not trigger it on p1's turn
        assertThrows(RuleViolationException.class, () ->
                dispatcher.dispatch(new UseStadiumAction("g31", "p2", null), state, events::add));

        dispatcher.dispatch(new EndTurnAction("g31", "p1"), state, events::add);
        assertFalse(state.getPlayer1().isUsedStadiumActionThisTurn(), "p1 flag reset at end of turn");
        assertEquals("p2", state.getCurrentPlayerId());

        dispatcher.dispatch(new UseStadiumAction("g31", "p2", null), state, events::add);
        assertEquals(1, state.getPlayer2().getDiscardPile().size(), "p2 paid the cost on their turn");
    }

    @Test
    @DisplayName("Cycling Road — cannot be used with no Basic Energy in hand")
    void cyclingRoad_noBasicEnergy_throws() {
        state.setStadium(cyclingRoad());
        state.getPlayer1().getDeck().add(basicPokemonCard("deck-top", "Pikachu"));

        assertThrows(RuleViolationException.class, () ->
                dispatcher.dispatch(new UseStadiumAction("g31", "p1", null), state, events::add));
    }

    @Test
    @DisplayName("Cycling Road — cannot be used with an empty deck (nothing to draw); cost not paid")
    void cyclingRoad_emptyDeck_throws() {
        state.setStadium(cyclingRoad());
        EnergyCard energy = energyCard("e-hand", "Fire Energy", List.of("Basic"));
        state.getPlayer1().getHand().add(energy);

        assertThrows(RuleViolationException.class, () ->
                dispatcher.dispatch(new UseStadiumAction("g31", "p1", null), state, events::add));
        assertTrue(state.getPlayer1().getHand().contains(energy), "Energy not discarded");
    }

    @Test
    @DisplayName("UseStadiumAction — fails when no Stadium is in play or the Stadium has no triggered effect")
    void useStadium_noStadiumOrPassiveStadium_throws() {
        state.getPlayer1().getHand().add(energyCard("e-hand", "Fire Energy", List.of("Basic")));
        state.getPlayer1().getDeck().add(basicPokemonCard("deck-top", "Pikachu"));

        assertThrows(RuleViolationException.class, () ->
                dispatcher.dispatch(new UseStadiumAction("g31", "p1", null), state, events::add));

        TrainerCard passiveStadium = new TrainerCard();
        passiveStadium.setId("xy1-126");
        passiveStadium.setName("Shadow Circle");
        passiveStadium.setSupertype("Trainer");
        passiveStadium.setTrainerType(TrainerType.STADIUM);
        state.setStadium(passiveStadium);
        assertThrows(RuleViolationException.class, () ->
                dispatcher.dispatch(new UseStadiumAction("g31", "p1", null), state, events::add));
    }

    // ── fixtures ──────────────────────────────────────────────────────────────

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g31");
        s.setTurn(1);
        s.setRngSeed(2L);
        s.setTurnPhase(TurnPhase.MAIN);
        s.setCurrentPlayerId("p1");
        s.setPlayer1(playerState("p1"));
        s.setPlayer2(playerState("p2"));
        return s;
    }

    private GameState.PlayerState playerState(String id) {
        GameState.PlayerState ps = new GameState.PlayerState();
        ps.setPlayerId(id);
        ps.setHand(new ArrayList<>());
        ps.setDeck(new ArrayList<>());
        ps.setDiscardPile(new ArrayList<>());
        ps.setPrizeCards(new ArrayList<>());
        ps.setBench(new ArrayList<>());
        return ps;
    }

    private PokemonInPlay dittoPip() {
        PokemonCard ditto = basicPokemonCard("sv3pt5-132", "Ditto");
        ditto.setHp(60);
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(ditto);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private PokemonInPlay pokemon(String cardId, String name, int hp) {
        PokemonCard card = basicPokemonCard(cardId, name);
        card.setHp(hp);
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private PokemonCard basicPokemonCard(String id, String name) {
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName(name);
        card.setHp(70);
        card.setSupertype("Pokémon");
        card.setTypes(List.of("Colorless"));
        card.setStage(ar.edu.utn.frc.tup.piii.engine.enums.CardStage.BASIC);
        return card;
    }

    private PokemonCard stage1PokemonCard(String id, String name) {
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName(name);
        card.setHp(130);
        card.setSupertype("Pokémon");
        card.setTypes(List.of("Water"));
        card.setStage(ar.edu.utn.frc.tup.piii.engine.enums.CardStage.STAGE_1);
        return card;
    }

    private EnergyCard energyCard(String id, String name, List<String> subtypes) {
        EnergyCard ec = new EnergyCard();
        ec.setId(id);
        ec.setName(name);
        ec.setSupertype("Energy");
        ec.setEnergyType(subtypes.contains("Special") ? EnergyType.SPECIAL : EnergyType.BASIC_COLORLESS);
        ec.setSubtypes(subtypes);
        return ec;
    }

    private TrainerCard cyclingRoad() {
        TrainerCard tc = new TrainerCard();
        tc.setId("sv3pt5-157");
        tc.setName("Cycling Road");
        tc.setSupertype("Trainer");
        tc.setTrainerType(TrainerType.STADIUM);
        return tc;
    }
}
