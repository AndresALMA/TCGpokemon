package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionDispatcher;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayTrainerAction;
import ar.edu.utn.frc.tup.piii.engine.actions.ResolveSelectionAction;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.rules.ValidationResult;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Unit tests for G7 trainer effects: Ultra Ball (bw10-90) + RESOLVE_SELECTION. */
class TrainerG7Test {

    private GameState state;
    private ActionDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        state = buildState();
        dispatcher = buildDispatcher();
    }

    // ── Ultra Ball (bw10-90) — play phase ─────────────────────────────────────

    @Test
    @DisplayName("Ultra Ball — discards 2 hand cards and sets SEARCH_POKEMON pending decision")
    void ultraBall_discards2Cards_setsPendingDecision() {
        TrainerCard ultraBall = trainer("bw10-90", "Ultra Ball");
        EnergyCard e1 = energy("e1", "Fire Energy");
        EnergyCard e2 = energy("e2", "Water Energy");
        PokemonCard deckPokemon = pokemon("xy1-1", "Bulbasaur");

        state.getPlayer1().getHand().addAll(List.of(ultraBall, e1, e2));
        state.getPlayer1().getDeck().add(deckPokemon);

        // Ultra Ball is at index 0; after removal indices 0=e1, 1=e2
        dispatcher.dispatch(new PlayTrainerAction("g", "p1", 0, null, List.of(0, 1)), state, e -> {});

        assertEquals(0, state.getPlayer1().getHand().size(), "hand should be empty after discards");
        assertEquals(3, state.getPlayer1().getDiscardPile().size(), "Ultra Ball + 2 discards");
        assertNotNull(state.getPendingDecision());
        assertEquals("SEARCH_POKEMON", state.getPendingDecision().getType());
        assertEquals("p1", state.getPendingDecision().getPlayerId());
        assertTrue(state.getPendingDecision().getRevealedOptions().contains("xy1-1"));
    }

    @Test
    @DisplayName("Ultra Ball — only Pokémon are included in revealed options")
    void ultraBall_revealedOptions_onlyPokemons() {
        TrainerCard ultraBall = trainer("bw10-90", "Ultra Ball");
        EnergyCard e1 = energy("e1", "Fire Energy");
        EnergyCard e2 = energy("e2", "Water Energy");
        PokemonCard p1 = pokemon("xy1-1", "Bulbasaur");
        EnergyCard deckEnergy = energy("deck-e", "Grass Energy");
        TrainerCard deckTrainer = trainer("xy1-122", "Prof. Sycamore");

        state.getPlayer1().getHand().addAll(List.of(ultraBall, e1, e2));
        state.getPlayer1().getDeck().addAll(List.of(p1, deckEnergy, deckTrainer));

        dispatcher.dispatch(new PlayTrainerAction("g", "p1", 0, null, List.of(0, 1)), state, e -> {});

        List<String> opts = state.getPendingDecision().getRevealedOptions();
        assertEquals(List.of("xy1-1"), opts, "only Pokémon IDs should be revealed");
    }

    @Test
    @DisplayName("Ultra Ball — missing discard cost throws RuleViolationException")
    void ultraBall_missingDiscardCost_throwsRuleViolation() {
        TrainerCard ultraBall = trainer("bw10-90", "Ultra Ball");
        state.getPlayer1().getHand().add(ultraBall);

        assertThrows(RuleViolationException.class,
                () -> dispatcher.dispatch(new PlayTrainerAction("g", "p1", 0, null, null), state, e -> {}));
    }

    @Test
    @DisplayName("Ultra Ball — fewer than 2 discard indices throws RuleViolationException")
    void ultraBall_onlyOneDiscard_throwsRuleViolation() {
        TrainerCard ultraBall = trainer("bw10-90", "Ultra Ball");
        EnergyCard e1 = energy("e1", "Fire Energy");
        state.getPlayer1().getHand().addAll(List.of(ultraBall, e1));

        assertThrows(RuleViolationException.class,
                () -> dispatcher.dispatch(new PlayTrainerAction("g", "p1", 0, null, List.of(0)), state, e -> {}));
    }

    // ── RESOLVE_SELECTION ────────────────────────────────────────────────────

    @Test
    @DisplayName("RESOLVE_SELECTION — moves chosen Pokémon from deck to hand and clears pendingDecision")
    void resolveSelection_movesPokemonToHand_clearsPending() {
        PokemonCard bulbasaur = pokemon("xy1-1", "Bulbasaur");
        PokemonCard charmander = pokemon("xy1-2", "Charmander");
        state.getPlayer1().getDeck().addAll(List.of(bulbasaur, charmander));
        state.setPendingDecision(new PendingDecision(
                "SEARCH_POKEMON", "p1", new ArrayList<>(List.of("xy1-1", "xy1-2")), null));

        dispatcher.dispatch(new ResolveSelectionAction("g", "p1", "xy1-1"), state, e -> {});

        assertNull(state.getPendingDecision(), "pendingDecision should be cleared");
        assertTrue(state.getPlayer1().getHand().stream().anyMatch(c -> "xy1-1".equals(c.getId())),
                "chosen Pokémon should be in hand");
        assertEquals(1, state.getPlayer1().getDeck().size(), "deck should have 1 remaining card");
    }

    @Test
    @DisplayName("RESOLVE_SELECTION — selecting a card not in revealedOptions throws RuleViolationException")
    void resolveSelection_invalidSelection_throwsRuleViolation() {
        state.setPendingDecision(new PendingDecision(
                "SEARCH_POKEMON", "p1", new ArrayList<>(List.of("xy1-1")), null));

        assertThrows(RuleViolationException.class,
                () -> dispatcher.dispatch(new ResolveSelectionAction("g", "p1", "xy1-99"), state, e -> {}));
    }

    @Test
    @DisplayName("RESOLVE_SELECTION — resolving with no pending decision throws RuleViolationException")
    void resolveSelection_noPendingDecision_throwsRuleViolation() {
        assertThrows(RuleViolationException.class,
                () -> dispatcher.dispatch(new ResolveSelectionAction("g", "p1", "xy1-1"), state, e -> {}));
    }

    @Test
    @DisplayName("RESOLVE_SELECTION — wrong player cannot resolve another player's decision")
    void resolveSelection_wrongPlayer_throwsRuleViolation() {
        state.setPendingDecision(new PendingDecision(
                "SEARCH_POKEMON", "p1", new ArrayList<>(List.of("xy1-1")), null));

        assertThrows(RuleViolationException.class,
                () -> dispatcher.dispatch(new ResolveSelectionAction("g", "p2", "xy1-1"), state, e -> {}));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private TrainerCard trainer(String id, String name) {
        TrainerCard c = new TrainerCard();
        c.setId(id);
        c.setName(name);
        return c;
    }

    private EnergyCard energy(String id, String name) {
        EnergyCard c = new EnergyCard();
        c.setId(id);
        c.setName(name);
        return c;
    }

    private PokemonCard pokemon(String id, String name) {
        PokemonCard c = new PokemonCard();
        c.setId(id);
        c.setName(name);
        c.setHp(60);
        return c;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g7");
        s.setTurn(1);
        s.setRngSeed(2L);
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
        PokemonInPlay active = new PokemonInPlay();
        PokemonCard activeCard = new PokemonCard();
        activeCard.setId("active-" + id);
        activeCard.setName("Active");
        activeCard.setHp(100);
        active.setCard(activeCard);
        active.setAttachedEnergies(new ArrayList<>());
        ps.setActivePokemon(active);
        return ps;
    }

    private ActionDispatcher buildDispatcher() {
        RuleValidator rules = mock(RuleValidator.class);
        when(rules.canUseSupporter(any(), any())).thenReturn(ValidationResult.success());
        when(rules.canPlayStadium(any(), any(), any())).thenReturn(ValidationResult.success());
        return new ActionDispatcher(
                rules,
                mock(EnergyCostMatcher.class),
                mock(StatusEffectManager.class),
                mock(TurnManager.class),
                mock(AttackPipeline.class),
                mock(DamageCalculator.class),
                new CoinFlipper(),
                mock(KnockoutResolver.class),
                EffectRegistryFactory.build()
        );
    }
}
