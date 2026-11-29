package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for G23 effects: Batch 16 — xy1-57 Gourgeist.
 * Primitives:
 *   G23-P-1: putDamageCountersOnAllOpponentPokemon (Eerie Voice)
 *   G23-P-2: setBothActivesToTenHpRemaining (Spirit Scream)
 */
class EffectsG23Test {

    private EffectRegistry registry;
    private GameState state;
    private PokemonInPlay p1Active;
    private PokemonInPlay p2Active;
    private List<GameEvent> events;
    private CoinFlipper flipper;
    private StatusEffectManager statusMgr;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        flipper = new CoinFlipper();
        statusMgr = new StatusEffectManager(flipper);
        events = new ArrayList<>();
        p1Active = pokemon("xy1-57", "p1", 100);
        p2Active = pokemon("opp-active", "p2", 100);
        state = buildState();
        state.getPlayer1().setActivePokemon(p1Active);
        state.getPlayer2().setActivePokemon(p2Active);
    }

    // ── G23-P-1: putDamageCountersOnAllOpponentPokemon ───────────────────────

    @Test
    @DisplayName("Eerie Voice — no bench: only opponent Active gets 2 counters")
    void eerieVoice_onlyActive_gets2Counters() {
        AttackContext ctx = buildCtx("xy1-57", "Eerie Voice", "0");
        registry.forAttack("xy1-57", "Eerie Voice").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(2, p2Active.getDamageCounters(), "Opponent Active should get 2 counters (20 damage)");
        assertEquals(0, p1Active.getDamageCounters(), "Attacker's Active is unaffected");
    }

    @Test
    @DisplayName("Eerie Voice — Active + 1 bench slot: both get 2 counters each")
    void eerieVoice_activeAndOneBench_bothGet2Counters() {
        PokemonInPlay bench0 = pokemon("bench-0", "p2", 80);
        state.getPlayer2().getBench().add(bench0);

        AttackContext ctx = buildCtx("xy1-57", "Eerie Voice", "0");
        registry.forAttack("xy1-57", "Eerie Voice").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(2, p2Active.getDamageCounters(), "Opponent Active: 2 counters");
        assertEquals(2, bench0.getDamageCounters(), "Bench slot 0: 2 counters");
    }

    @Test
    @DisplayName("Eerie Voice — full bench (5 slots): all 6 opponent Pokémon get 2 counters")
    void eerieVoice_fullBench_all6PokemonGet2Counters() {
        List<PokemonInPlay> bench = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            bench.add(pokemon("bench-" + i, "p2", 60));
        }
        state.getPlayer2().getBench().addAll(bench);

        AttackContext ctx = buildCtx("xy1-57", "Eerie Voice", "0");
        registry.forAttack("xy1-57", "Eerie Voice").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(2, p2Active.getDamageCounters(), "Opponent Active: 2 counters");
        bench.forEach(b -> assertEquals(2, b.getDamageCounters(), "Each bench slot: 2 counters"));
    }

    @Test
    @DisplayName("Eerie Voice — pre-existing counters on Active: accumulates correctly")
    void eerieVoice_preExistingCounters_accumulates() {
        p2Active.setDamageCounters(3); // 30 pre-existing damage
        PokemonInPlay bench0 = pokemon("bench-0", "p2", 100);
        bench0.setDamageCounters(1);
        state.getPlayer2().getBench().add(bench0);

        AttackContext ctx = buildCtx("xy1-57", "Eerie Voice", "0");
        registry.forAttack("xy1-57", "Eerie Voice").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(5, p2Active.getDamageCounters(), "Active: 3 pre-existing + 2 new = 5");
        assertEquals(3, bench0.getDamageCounters(), "Bench: 1 pre-existing + 2 new = 3");
    }

    @Test
    @DisplayName("Eerie Voice — null Active: no NullPointerException")
    void eerieVoice_nullActive_noNpe() {
        state.getPlayer2().setActivePokemon(null);

        AttackContext ctx = buildCtx("xy1-57", "Eerie Voice", "0");
        assertDoesNotThrow(() ->
                registry.forAttack("xy1-57", "Eerie Voice").ifPresent(e -> e.applyAfterDamage(ctx)));
    }

    @Test
    @DisplayName("Eerie Voice (xy1-57) is registered in the EffectRegistry")
    void eerieVoice_registrationSmoke() {
        assertTrue(registry.forAttack("xy1-57", "Eerie Voice").isPresent());
    }

    // ── G23-P-2: setBothActivesToTenHpRemaining ──────────────────────────────

    @Test
    @DisplayName("Spirit Scream — both at full HP (100): each gets 9 counters leaving 10 HP")
    void spiritScream_bothAtFullHp_eachGets9Counters() {
        AttackContext ctx = buildCtx("xy1-57", "Spirit Scream", "0");
        registry.forAttack("xy1-57", "Spirit Scream").ifPresent(e -> e.applyAfterDamage(ctx));

        // 100 HP → 10 remaining = 90 damage = 9 counters
        assertEquals(9, p1Active.getDamageCounters(), "Attacker Active: 100 HP → 9 counters to reach 10 HP remaining");
        assertEquals(9, p2Active.getDamageCounters(), "Defender Active: 100 HP → 9 counters to reach 10 HP remaining");
    }

    @Test
    @DisplayName("Spirit Scream — attacker already at 10 HP remaining: no counters added to attacker")
    void spiritScream_attackerAlreadyAt10_noCountersAddedToAttacker() {
        p1Active.setDamageCounters(9); // 100 HP − 90 = 10 HP remaining

        AttackContext ctx = buildCtx("xy1-57", "Spirit Scream", "0");
        registry.forAttack("xy1-57", "Spirit Scream").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(9, p1Active.getDamageCounters(), "Attacker already at 10 HP: no new counters");
        assertEquals(9, p2Active.getDamageCounters(), "Defender still gets reduced to 10 HP");
    }

    @Test
    @DisplayName("Spirit Scream — defender already at 10 HP remaining: no counters added to defender")
    void spiritScream_defenderAlreadyAt10_noCountersAddedToDefender() {
        p2Active.setDamageCounters(9); // 100 HP − 90 = 10 HP remaining

        AttackContext ctx = buildCtx("xy1-57", "Spirit Scream", "0");
        registry.forAttack("xy1-57", "Spirit Scream").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(9, p1Active.getDamageCounters(), "Attacker gets reduced to 10 HP");
        assertEquals(9, p2Active.getDamageCounters(), "Defender already at 10 HP: no new counters");
    }

    @Test
    @DisplayName("Spirit Scream — defender below 10 HP (already KO'd state): no counters added")
    void spiritScream_defenderBelowTen_noCountersAdded() {
        p2Active.setDamageCounters(11); // 100 HP − 110 = negative (KO'd state)

        AttackContext ctx = buildCtx("xy1-57", "Spirit Scream", "0");
        assertDoesNotThrow(() ->
                registry.forAttack("xy1-57", "Spirit Scream").ifPresent(e -> e.applyAfterDamage(ctx)));
        assertEquals(11, p2Active.getDamageCounters(), "No additional counters when already beyond KO threshold");
    }

    @Test
    @DisplayName("Spirit Scream — different HP values: correct counters for each Active")
    void spiritScream_differentHps_correctCountersForEach() {
        // Attacker: 120 HP, 0 damage → needs (120-10)/10 = 11 counters
        PokemonInPlay attacker120 = pokemon("attacker-120", "p1", 120);
        state.getPlayer1().setActivePokemon(attacker120);

        // Defender: 80 HP, 0 damage → needs (80-10)/10 = 7 counters
        PokemonInPlay defender80 = pokemon("defender-80", "p2", 80);
        state.getPlayer2().setActivePokemon(defender80);

        AttackContext ctx = new AttackContext(state, "p1", 0, events::add,
                new DamageCalculator(), statusMgr, flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttacker(attacker120);
        ctx.setDefender(defender80);
        ctx.setAttack(new Attack("Spirit Scream", "0", List.of(), ""));

        registry.forAttack("xy1-57", "Spirit Scream").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(11, attacker120.getDamageCounters(), "120 HP → 11 counters leaves 10 HP remaining");
        assertEquals(7, defender80.getDamageCounters(), "80 HP → 7 counters leaves 10 HP remaining");
    }

    @Test
    @DisplayName("Spirit Scream — attacker Active is null: no NullPointerException")
    void spiritScream_attackerNull_noNpe() {
        state.getPlayer1().setActivePokemon(null);

        AttackContext ctx = buildCtx("xy1-57", "Spirit Scream", "0");
        assertDoesNotThrow(() ->
                registry.forAttack("xy1-57", "Spirit Scream").ifPresent(e -> e.applyAfterDamage(ctx)));
        assertEquals(9, p2Active.getDamageCounters(), "Defender is still reduced even if attacker Active is null");
    }

    @Test
    @DisplayName("Spirit Scream (xy1-57) is registered in the EffectRegistry")
    void spiritScream_registrationSmoke() {
        assertTrue(registry.forAttack("xy1-57", "Spirit Scream").isPresent());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private AttackContext buildCtx(String cardId, String attackName, String damage) {
        AttackContext ctx = new AttackContext(state, "p1", 0, events::add,
                new DamageCalculator(), statusMgr, flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttacker(p1Active);
        ctx.setDefender(p2Active);
        ctx.setAttack(new Attack(attackName, damage, List.of(), ""));
        return ctx;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g23");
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
        return ps;
    }

    private PokemonInPlay pokemon(String cardId, String ownerId, int hp) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName("Pokémon");
        card.setHp(hp);
        card.setTypes(List.of("Psychic"));
        card.setSupertype("Pokémon");
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }
}
