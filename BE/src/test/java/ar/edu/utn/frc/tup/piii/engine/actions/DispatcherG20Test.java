package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Dispatcher-level tests for G20 (Batch 13): pending-decision resolution chains,
 * Tool capacity (Toolbox), Gastro Acid suppression, and the discard-ability path.
 */
class DispatcherG20Test {

    // ── SEARCH_SUPPORTER resolution (also covers the previously unhandled type) ──

    @Test
    @DisplayName("SEARCH_SUPPORTER — resolution moves the Supporter from deck to hand")
    void searchSupporter_resolution_movesToHand() {
        GameState state = state();
        TrainerCard iris = supporter("Iris");
        state.getPlayer1().getDeck().add(iris);
        state.setPendingDecision(new PendingDecision("SEARCH_SUPPORTER", "p1",
                List.of("iris"), null));

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "iris"), state, e -> { });

        assertTrue(state.getPlayer1().getHand().contains(iris));
        assertNull(state.getPendingDecision());
    }

    @Test
    @DisplayName("SEARCH_SUPPORTER — remaining=2 chains a second search; DONE stops it")
    void searchSupporter_chainAndDone() {
        GameState state = state();
        TrainerCard iris = supporter("Iris");
        TrainerCard caitlin = supporter("Caitlin");
        state.getPlayer1().getDeck().add(iris);
        state.getPlayer1().getDeck().add(caitlin);
        state.setPendingDecision(new PendingDecision("SEARCH_SUPPORTER", "p1",
                List.of("iris", "caitlin", "DONE"), "remaining=2"));

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "iris"), state, e -> { });
        assertNotNull(state.getPendingDecision(), "second search should be pending");
        assertEquals("remaining=1", state.getPendingDecision().getContext());

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "DONE"), state, e -> { });
        assertNull(state.getPendingDecision());
        assertTrue(state.getPlayer1().getHand().contains(iris));
        assertFalse(state.getPlayer1().getHand().contains(caitlin));
    }

    @Test
    @DisplayName("SEARCH_DECK_ANY_CARD — resolution moves any card from deck to hand")
    void searchDeckAnyCard_resolution() {
        GameState state = state();
        TrainerCard potion = item("Potion");
        state.getPlayer1().getDeck().add(potion);
        state.setPendingDecision(new PendingDecision("SEARCH_DECK_ANY_CARD", "p1",
                List.of("potion"), null));

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "potion"), state, e -> { });

        assertTrue(state.getPlayer1().getHand().contains(potion));
        assertNull(state.getPendingDecision());
    }

    // ── SEARCH_STAGE2_TO_BENCH (Lifesplosion) ────────────────────────────────

    @Test
    @DisplayName("SEARCH_STAGE2_TO_BENCH — benches the Stage 2 and chains while remaining > 1")
    void searchStage2_benchesAndChains() {
        GameState state = state();
        PokemonCard s2a = pokemon("Cradily-Target-A", CardStage.STAGE_2);
        PokemonCard s2b = pokemon("Cradily-Target-B", CardStage.STAGE_2);
        state.getPlayer1().getDeck().add(s2a);
        state.getPlayer1().getDeck().add(s2b);
        state.setPendingDecision(new PendingDecision("SEARCH_STAGE2_TO_BENCH", "p1",
                List.of(s2a.getId(), s2b.getId(), "DONE"), "remaining=2"));

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", s2a.getId()), state, e -> { });
        assertEquals(1, state.getPlayer1().getBench().size());
        assertNotNull(state.getPendingDecision());
        assertEquals("remaining=1", state.getPendingDecision().getContext());

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", s2b.getId()), state, e -> { });
        assertEquals(2, state.getPlayer1().getBench().size());
        assertNull(state.getPendingDecision());
    }

    // ── REORDER_TOP_DECK (Clairvoyant Eye) ───────────────────────────────────

    @Test
    @DisplayName("REORDER_TOP_DECK — full chain rebuilds the top 3 in the chosen order")
    void reorderTopDeck_fullChain() {
        GameState state = state();
        state.getPlayer1().getDeck().clear();
        TrainerCard a = item("Card A");
        TrainerCard b = item("Card B");
        TrainerCard c = item("Card C");
        TrainerCard d = item("Card D");
        state.getPlayer1().getDeck().addAll(List.of(a, b, c, d));
        state.setPendingDecision(new PendingDecision("REORDER_TOP_DECK", "p1",
                new ArrayList<>(List.of("card-a", "card-b", "card-c")), "remaining=3;window=3"));

        // Chosen order: C, A (B forced last)
        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "card-c"), state, e -> { });
        assertNotNull(state.getPendingDecision());
        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "card-a"), state, e -> { });
        assertNull(state.getPendingDecision());

        assertEquals(List.of("card-c", "card-a", "card-b", "card-d"),
                state.getPlayer1().getDeck().stream().map(ar.edu.utn.frc.tup.piii.models.Card::getId).toList());
    }

    @Test
    @DisplayName("REORDER_TOP_DECK — selecting a card outside the revealed window throws")
    void reorderTopDeck_cardOutsideWindow_throws() {
        GameState state = state();
        state.getPlayer1().getDeck().clear();
        state.getPlayer1().getDeck().addAll(List.of(item("Card A"), item("Card B"), item("Card C")));
        state.setPendingDecision(new PendingDecision("REORDER_TOP_DECK", "p1",
                new ArrayList<>(List.of("card-a", "card-b")), "remaining=2;window=2"));

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "card-c"), state, e -> { }));
    }

    // ── OPPONENT_TOP_REVEAL (Mine) ───────────────────────────────────────────

    @Test
    @DisplayName("OPPONENT_TOP_REVEAL — KEEP leaves the opponent's deck untouched")
    void opponentTopReveal_keep() {
        GameState state = state();
        List<String> before = state.getPlayer2().getDeck().stream()
                .map(ar.edu.utn.frc.tup.piii.models.Card::getId).toList();
        state.setPendingDecision(new PendingDecision("OPPONENT_TOP_REVEAL", "p1",
                List.of("KEEP", "SHUFFLE"), "revealed=x"));

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "KEEP"), state, e -> { });

        assertNull(state.getPendingDecision());
        assertEquals(before, state.getPlayer2().getDeck().stream()
                .map(ar.edu.utn.frc.tup.piii.models.Card::getId).toList());
    }

    @Test
    @DisplayName("OPPONENT_TOP_REVEAL — SHUFFLE reshuffles the opponent's deck")
    void opponentTopReveal_shuffle() {
        GameState state = state();
        state.getPlayer2().getDeck().clear();
        for (int i = 0; i < 10; i++) {
            state.getPlayer2().getDeck().add(item("Filler " + i));
        }
        List<String> before = state.getPlayer2().getDeck().stream()
                .map(ar.edu.utn.frc.tup.piii.models.Card::getId).toList();
        state.setPendingDecision(new PendingDecision("OPPONENT_TOP_REVEAL", "p1",
                List.of("KEEP", "SHUFFLE"), "revealed=filler-0"));

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "SHUFFLE"), state, e -> { });

        assertNull(state.getPendingDecision());
        assertNotEquals(before, state.getPlayer2().getDeck().stream()
                .map(ar.edu.utn.frc.tup.piii.models.Card::getId).toList());
    }

    // ── ATTACH_FROM_DISCARD_TO_BENCH (Seafaring) ─────────────────────────────

    @Test
    @DisplayName("ATTACH_FROM_DISCARD_TO_BENCH — two-phase resolution attaches and decrements the chain")
    void attachFromDiscard_twoPhase() {
        GameState state = state();
        EnergyCard w1 = energy("Water Energy");
        w1.setId("sea-w1");
        EnergyCard w2 = energy("Water Energy");
        w2.setId("sea-w2");
        state.getPlayer1().getDiscardPile().addAll(List.of(w1, w2));
        PokemonInPlay bench0 = inPlay(pokemon("Bench0", CardStage.BASIC));
        state.getPlayer1().getBench().add(bench0);
        state.setPendingDecision(new PendingDecision("ATTACH_FROM_DISCARD_TO_BENCH", "p1",
                List.of("sea-w1", "sea-w2"), "remaining=2;phase=ENERGY"));

        // Phase ENERGY → pick w1 → phase TARGET with bench tokens
        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "sea-w1"), state, e -> { });
        assertEquals(List.of("BENCH_0"), state.getPendingDecision().getRevealedOptions());

        // Phase TARGET → attach to bench 0 → chain continues (remaining=1, water left)
        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "BENCH_0"), state, e -> { });
        assertTrue(bench0.getAttachedEnergies().contains(w1));
        assertNotNull(state.getPendingDecision());
        assertEquals("remaining=1;phase=ENERGY", state.getPendingDecision().getContext());

        // Second round
        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "sea-w2"), state, e -> { });
        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "BENCH_0"), state, e -> { });
        assertTrue(bench0.getAttachedEnergies().contains(w2));
        assertNull(state.getPendingDecision());
    }

    @Test
    @DisplayName("CHOOSE_BENCH_DISCARD — fossil trainer card is discarded with the Pokémon")
    void chooseBenchDiscard_fossilTrainerCardMovesToDiscard() {
        GameState state = state();
        TrainerCard fossil = item("Antique Dome Fossil");
        fossil.setId("sv3pt5-152");
        PokemonInPlay fossilInPlay = inPlay(pokemon("Antique Dome Fossil", CardStage.BASIC));
        fossilInPlay.setFossilTrainerCard(fossil);
        state.getPlayer1().getBench().add(fossilInPlay);
        state.setPendingDecision(new PendingDecision("CHOOSE_BENCH_DISCARD", "p1",
                List.of("BENCH_0"), null));

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "BENCH_0"), state, e -> { });

        assertTrue(state.getPlayer1().getDiscardPile().contains(fossil));
        assertNull(state.getPendingDecision());
    }

    // ── Toolbox: tool capacity ───────────────────────────────────────────────

    @Test
    @DisplayName("Toolbox (bw10-41) — Sigilyph accepts up to 4 Tools; the 5th is rejected")
    void toolbox_capacity4() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard sigilyph = pokemon("Sigilyph", CardStage.BASIC);
        sigilyph.setId("bw10-41");
        state.getPlayer1().setActivePokemon(inPlay(sigilyph));
        ActionDispatcher d = dispatcherWithRealEffects();

        for (int i = 0; i < 4; i++) {
            TrainerCard tool = tool("Tool " + i);
            state.getPlayer1().getHand().add(tool);
            d.dispatch(new PlayTrainerAction("game", "p1",
                    state.getPlayer1().getHand().size() - 1, -1, null), state, e -> { });
        }
        assertEquals(4, state.getPlayer1().getActivePokemon().getAttachedTools().size());

        TrainerCard fifth = tool("Tool 5");
        state.getPlayer1().getHand().add(fifth);
        assertThrows(RuleViolationException.class, () ->
                d.dispatch(new PlayTrainerAction("game", "p1",
                        state.getPlayer1().getHand().size() - 1, -1, null), state, e -> { }));
    }

    @Test
    @DisplayName("Standard Pokémon — second Tool is rejected (cap 1)")
    void standardPokemon_secondToolRejected() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        ActionDispatcher d = dispatcherWithRealEffects();
        TrainerCard first = tool("Tool A");
        state.getPlayer1().getHand().add(first);
        d.dispatch(new PlayTrainerAction("game", "p1",
                state.getPlayer1().getHand().size() - 1, -1, null), state, e -> { });

        TrainerCard second = tool("Tool B");
        state.getPlayer1().getHand().add(second);
        assertThrows(RuleViolationException.class, () ->
                d.dispatch(new PlayTrainerAction("game", "p1",
                        state.getPlayer1().getHand().size() - 1, -1, null), state, e -> { }));
    }

    // ── Gastro Acid: suppression blocks activated abilities ──────────────────

    @Test
    @DisplayName("Gastro Acid — a suppressed Pokémon cannot use its registered Ability")
    void gastroAcid_blocksUseAbility() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard blastoise = pokemon("Blastoise", CardStage.STAGE_2);
        blastoise.setId("bw10-16"); // Deluge: registered repeatable ability
        PokemonInPlay pip = inPlay(blastoise);
        pip.setAbilitiesSuppressedUntilTurn(state.getTurn() + 1);
        state.getPlayer1().setActivePokemon(pip);
        state.getPlayer1().getHand().add(energy("Water Energy"));

        assertThrows(RuleViolationException.class, () ->
                dispatcherWithRealEffects().dispatch(
                        new UseAbilityAction("game", "p1", -1, "Deluge", null), state, e -> { }));
    }

    // ── Propagation: discard-ability path ────────────────────────────────────

    @Test
    @DisplayName("Propagation — sourceBenchIndex -2 invokes the ability from the discard pile")
    void propagation_dispatchFromDiscard() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard exeggcute = pokemon("Exeggcute", CardStage.BASIC);
        exeggcute.setId("bw10-102");
        state.getPlayer1().getDiscardPile().add(exeggcute);

        dispatcherWithRealEffects().dispatch(
                new UseAbilityAction("game", "p1", -2, "Propagation", null), state, e -> { });

        assertTrue(state.getPlayer1().getHand().contains(exeggcute));
        assertTrue(state.getPlayer1().getDiscardPile().isEmpty());
    }

    @Test
    @DisplayName("Propagation — no eligible card in discard: throws")
    void propagation_emptyDiscard_throws() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        assertThrows(RuleViolationException.class, () ->
                dispatcherWithRealEffects().dispatch(
                        new UseAbilityAction("game", "p1", -2, "Propagation", null), state, e -> { }));
    }

    // ── Harness (mirrors ActionDispatcherTest) ───────────────────────────────

    private ActionDispatcher dispatcher() {
        return dispatcherWithRegistry(new EffectRegistry());
    }

    private ActionDispatcher dispatcherWithRealEffects() {
        return dispatcherWithRegistry(EffectRegistryFactory.build());
    }

    private ActionDispatcher dispatcherWithRegistry(EffectRegistry registry) {
        EnergyCostMatcher energyMatcher = new EnergyCostMatcher();
        RuleValidator rules = new RuleValidator(energyMatcher, registry);
        CoinFlipper coinFlipper = new CoinFlipper();
        StatusEffectManager statusMgr = new StatusEffectManager(coinFlipper);
        KnockoutResolver knockoutResolver = new KnockoutResolver(new VictoryConditionChecker());
        TurnManager turnManager = new TurnManager(statusMgr, knockoutResolver);
        AttackPipeline pipeline = new AttackPipeline(registry);
        DamageCalculator damageCalculator = new DamageCalculator();
        return new ActionDispatcher(rules, energyMatcher, statusMgr, turnManager,
                pipeline, damageCalculator, coinFlipper, knockoutResolver, registry);
    }

    private GameState state() {
        GameState state = new GameState();
        state.setGameId("game");
        state.setTurn(1);
        state.setCurrentPlayerId("p1");
        state.setRngSeed(1L);
        state.setPlayer1(player("p1"));
        state.setPlayer2(player("p2"));
        return state;
    }

    private GameState.PlayerState player(String id) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(id);
        player.setHand(new ArrayList<>());
        player.setDeck(new ArrayList<>(List.of(pokemon(id + "-deck", CardStage.BASIC))));
        player.setDiscardPile(new ArrayList<>());
        player.setPrizeCards(new ArrayList<>());
        player.setBench(new ArrayList<>());
        player.setActivePokemon(inPlay(pokemon(id + "-active", CardStage.BASIC)));
        return player;
    }

    private PokemonInPlay inPlay(PokemonCard card) {
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        return pip;
    }

    private PokemonCard pokemon(String name, CardStage stage) {
        PokemonCard card = new PokemonCard();
        card.setId(name.toLowerCase().replace(" ", "-"));
        card.setName(name);
        card.setHp(120);
        card.setStage(stage);
        card.setTypes(List.of("Normal"));
        card.setSupertype("Pokémon");
        return card;
    }

    private EnergyCard energy(String name) {
        EnergyCard e = new EnergyCard();
        e.setId(name.toLowerCase().replace(" ", "-") + "-" + System.nanoTime());
        e.setName(name);
        e.setSupertype("Energy");
        e.setEnergyType(EnergyType.BASIC_WATER);
        return e;
    }

    private TrainerCard item(String name) {
        TrainerCard t = new TrainerCard();
        t.setId(name.toLowerCase().replace(" ", "-"));
        t.setName(name);
        t.setSupertype("Trainer");
        t.setTrainerType(TrainerType.ITEM);
        return t;
    }

    private TrainerCard tool(String name) {
        TrainerCard t = new TrainerCard();
        t.setId(name.toLowerCase().replace(" ", "-"));
        t.setName(name);
        t.setSupertype("Trainer");
        t.setTrainerType(TrainerType.POKEMON_TOOL);
        return t;
    }

    private TrainerCard supporter(String name) {
        TrainerCard t = new TrainerCard();
        t.setId(name.toLowerCase().replace(" ", "-"));
        t.setName(name);
        t.setSupertype("Trainer");
        t.setTrainerType(TrainerType.SUPPORTER);
        return t;
    }
}
