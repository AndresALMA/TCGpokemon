package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Contract tests for Group 21 — Batch 13 sv3pt5 "151" closure, Cluster B (deferred effects).
 * Card: Victreebel (sv3pt5-71) — Slow-Acting Acid places 12 damage counters on the Defending
 * Pokémon at the end of the opponent's next turn.
 */
class EffectsG21Test {

    private EffectRegistry registry;
    private GameState state;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        state = buildState();
        state.setRngSeed(2L);
    }

    // ── Registration smoke ────────────────────────────────────────────────────

    @Test
    @DisplayName("batch13_clusterB_registrationSmoke — Slow-Acting Acid is registered")
    void batch13_clusterB_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-71", "Slow-Acting Acid").isPresent(),
                "sv3pt5-71 Slow-Acting Acid");
    }

    // ── Primitive: deferred counters are staged, not applied immediately ─────

    @Test
    @DisplayName("Slow-Acting Acid: stages 12 pending counters on the defender without immediate damage")
    void slowActingAcid_stagesPendingCounters() {
        AttackContext ctx = buildCtx("sv3pt5-71", "Victreebel", "p1", "def", "Magmar", "p2");

        registry.forAttack("sv3pt5-71", "Slow-Acting Acid").orElseThrow().applyAfterDamage(ctx);

        assertEquals(12, ctx.getDefender().getPendingDamageCountersEndOfTurn(),
                "12 counters staged for end of opponent's next turn");
        assertEquals(0, ctx.getDefender().getDamageCounters(),
                "no counters land on the attacker's turn");
    }

    @Test
    @DisplayName("delayed counters primitive accumulates across applications")
    void delayedCounters_accumulate() {
        AttackContext ctx = buildCtx("sv3pt5-71", "Victreebel", "p1", "def", "Magmar", "p2");

        Primitives.delayedDamageCountersOnDefenderEndOfNextTurn(ctx, 3);
        Primitives.delayedDamageCountersOnDefenderEndOfNextTurn(ctx, 4);

        assertEquals(7, ctx.getDefender().getPendingDamageCountersEndOfTurn());
    }

    // ── TurnManager lifecycle ─────────────────────────────────────────────────

    @Test
    @DisplayName("pending counters land when the affected player's turn ends, bypassing W/R")
    void pendingCounters_applyAtEndOfOwnersTurn() {
        PokemonInPlay defender = state.getPlayer2().getActivePokemon();
        defender.setPendingDamageCountersEndOfTurn(12);
        defender.setDamageCounters(1);
        ((PokemonCard) defender.getCard()).setHp(200);
        state.setCurrentPlayerId("p2");

        turnManager(mock(KnockoutResolver.class)).endTurn(state, e -> { });

        assertEquals(13, defender.getDamageCounters(), "1 existing + 12 deferred, no W/R math");
        assertEquals(0, defender.getPendingDamageCountersEndOfTurn(), "pending cleared after applying");
    }

    @Test
    @DisplayName("pending counters do NOT land at the end of the attacker's own turn")
    void pendingCounters_notAppliedOnAttackersTurn() {
        PokemonInPlay defender = state.getPlayer2().getActivePokemon();
        defender.setPendingDamageCountersEndOfTurn(12);
        state.setCurrentPlayerId("p1");

        turnManager(mock(KnockoutResolver.class)).endTurn(state, e -> { });

        assertEquals(0, defender.getDamageCounters(), "defender untouched on the attacker's turn");
        assertEquals(12, defender.getPendingDamageCountersEndOfTurn(), "effect survives into the defender's turn");
    }

    @Test
    @DisplayName("deferred KO: 12 counters knock out the defender and the knockout resolver runs")
    void pendingCounters_deferredKnockout_resolvesPrizes() {
        PokemonInPlay defender = state.getPlayer2().getActivePokemon();
        defender.setPendingDamageCountersEndOfTurn(12);
        ((PokemonCard) defender.getCard()).setHp(120);
        state.setCurrentPlayerId("p2");

        KnockoutResolver ko = mock(KnockoutResolver.class);
        turnManager(ko).endTurn(state, e -> { });

        assertEquals(12, defender.getDamageCounters(), "120 damage on a 120 HP Pokémon");
        verify(ko).resolveKnockout(eq(state), eq("p2"), any());
    }

    @Test
    @DisplayName("survivor: pending counters below HP do not trigger the knockout resolver")
    void pendingCounters_belowHp_noKnockout() {
        PokemonInPlay defender = state.getPlayer2().getActivePokemon();
        defender.setPendingDamageCountersEndOfTurn(5);
        ((PokemonCard) defender.getCard()).setHp(120);
        state.setCurrentPlayerId("p2");

        KnockoutResolver ko = mock(KnockoutResolver.class);
        turnManager(ko).endTurn(state, e -> { });

        assertEquals(5, defender.getDamageCounters());
        verify(ko, never()).resolveKnockout(any(), any(), any());
    }

    // ── Effect removal: retreat and evolve clear the deferred counters ───────

    @Test
    @DisplayName("retreating clears the deferred counters — the effect does not follow to the Bench")
    void clearOnRetreat_removesPendingCounters() {
        PokemonInPlay defender = state.getPlayer2().getActivePokemon();
        defender.setPendingDamageCountersEndOfTurn(12);

        new StatusEffectManager(new CoinFlipper(), registry).clearOnRetreat(defender);

        assertEquals(0, defender.getPendingDamageCountersEndOfTurn());
    }

    @Test
    @DisplayName("evolving clears the deferred counters — effects are removed on evolution")
    void clearOnEvolve_removesPendingCounters() {
        PokemonInPlay defender = state.getPlayer2().getActivePokemon();
        defender.setPendingDamageCountersEndOfTurn(12);

        new StatusEffectManager(new CoinFlipper(), registry).clearOnEvolve(defender);

        assertEquals(0, defender.getPendingDamageCountersEndOfTurn());
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private TurnManager turnManager(KnockoutResolver ko) {
        return new TurnManager(new StatusEffectManager(new CoinFlipper(), registry), ko);
    }

    private AttackContext buildCtx(String atkId, String atkName, String atkPlayer,
                                    String defId, String defName, String defPlayer) {
        PokemonCard atkCard = pokemonCard(atkId, atkName);
        PokemonCard defCard = pokemonCard(defId, defName);
        PokemonInPlay attacker = pip(atkCard);
        attacker.setTurnsInPlay(1);
        PokemonInPlay defender = pip(defCard);
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);

        Attack attack = new Attack();
        attack.setName("Slow-Acting Acid");
        attack.setDamage("120");
        atkCard.setAttacks(List.of(attack));

        DamageCalculator calc = mock(DamageCalculator.class);
        when(calc.calculate(any(), any(), anyInt())).thenAnswer(inv -> inv.getArgument(2));
        when(calc.calculateNoWeakness(any(), any(), anyInt())).thenAnswer(inv -> inv.getArgument(2));
        when(calc.calculateNoResistance(any(), any(), anyInt())).thenAnswer(inv -> inv.getArgument(2));

        KnockoutResolver ko = mock(KnockoutResolver.class);
        CoinFlipper flipper = new CoinFlipper();
        StatusEffectManager statusMgr = new StatusEffectManager(flipper, registry);

        AttackContext ctx = new AttackContext(state, atkPlayer, 0, e -> { }, calc,
                statusMgr, flipper, new EnergyCostMatcher(), ko);
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(attack);
        ctx.setEffectRegistry(registry);
        return ctx;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g");
        s.setTurnPhase(TurnPhase.MAIN);
        s.setTurn(2);
        s.setCurrentPlayerId("p1");

        s.setPlayer1(playerState("p1", "Victreebel"));
        s.setPlayer2(playerState("p2", "Magmar"));
        return s;
    }

    private GameState.PlayerState playerState(String id, String activeName) {
        GameState.PlayerState p = new GameState.PlayerState();
        p.setPlayerId(id);
        p.setHand(new ArrayList<>());
        p.setDeck(deckList(5));
        p.setDiscardPile(new ArrayList<>());
        p.setActivePokemon(pip(pokemonCard(id + "-active", activeName)));
        p.setBench(new ArrayList<>());
        p.setHasPlayedFirstTurn(true);
        p.setPrizeCards(prizeList(6));
        return p;
    }

    private List<Card> deckList(int n) {
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < n; i++) deck.add(pokemonCard("deck-" + i, "Deck Filler"));
        return deck;
    }

    private List<Card> prizeList(int n) {
        List<Card> prizes = new ArrayList<>();
        for (int i = 0; i < n; i++) prizes.add(pokemonCard("prize-" + i, "Prize"));
        return prizes;
    }

    private PokemonCard pokemonCard(String id, String name) {
        PokemonCard c = new PokemonCard();
        c.setId(id);
        c.setName(name);
        c.setHp(100);
        c.setStage(CardStage.BASIC);
        c.setAttacks(new ArrayList<>());
        c.setSubtypes(new ArrayList<>());
        return c;
    }

    private PokemonInPlay pip(Card card) {
        PokemonInPlay p = new PokemonInPlay();
        p.setCard(card);
        p.setAttachedEnergies(new ArrayList<>());
        return p;
    }
}
