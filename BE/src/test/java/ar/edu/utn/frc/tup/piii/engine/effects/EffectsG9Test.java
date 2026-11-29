package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for G9 effects: xy1 E gaps — recoil attacks and ifHeads energy discard from defender.
 */
class EffectsG9Test {

    private EffectRegistry registry;
    private GameState state;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;
    private List<GameEvent> events;
    private CoinFlipper flipper;
    private StatusEffectManager statusMgr;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        flipper = new CoinFlipper();
        statusMgr = new StatusEffectManager(flipper);
        events = new ArrayList<>();
        state = buildState();
        attacker = pokemon("xy1-13", "p1");
        defender = pokemon("xy1-50", "p2");
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);
    }

    // ── Recoil 10 ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Wood Hammer (xy1-13) — deals 10 recoil to self (1 counter)")
    void woodHammer_recoil10_addsOneSelfCounter() {
        applyAfterDamage("xy1-13", "Wood Hammer", "50", 0L);
        assertEquals(1, attacker.getDamageCounters());
    }

    @Test
    @DisplayName("Reckless Charge (xy1-31) — deals 10 recoil to self")
    void recklessCharge31_recoil10() {
        applyAfterDamage("xy1-31", "Reckless Charge", "20", 0L);
        assertEquals(1, attacker.getDamageCounters());
    }

    @Test
    @DisplayName("Reckless Charge (xy1-33) — deals 10 recoil to self")
    void recklessCharge33_recoil10() {
        applyAfterDamage("xy1-33", "Reckless Charge", "20", 0L);
        assertEquals(1, attacker.getDamageCounters());
    }

    @Test
    @DisplayName("Take Down (xy1-100) — deals 10 recoil to self")
    void takeDown_recoil10() {
        applyAfterDamage("xy1-100", "Take Down", "50", 0L);
        assertEquals(1, attacker.getDamageCounters());
    }

    @Test
    @DisplayName("Recoil 10 — accumulates on top of existing damage counters")
    void recoil10_accumulatesOnExistingCounters() {
        attacker.setDamageCounters(3);
        applyAfterDamage("xy1-13", "Wood Hammer", "50", 0L);
        assertEquals(4, attacker.getDamageCounters());
    }

    @Test
    @DisplayName("Recoil 10 — defender is unaffected")
    void recoil10_defenderUnaffected() {
        applyAfterDamage("xy1-13", "Wood Hammer", "50", 0L);
        assertEquals(0, defender.getDamageCounters());
    }

    // ── Seething Anger (xy1-100 Tauros) ──────────────────────────────────────
    // Found during Batch 02 Cluster C reconciliation: this formula ("Flip a
    // coin for each damage counter on this Pokémon. This attack does 30
    // damage times the number of heads.") is registered (EffectRegistryFactory
    // — modifier composing Primitives.overrideBaseDamage + flipNHeads +
    // selfDamageCounters) but had NO contract test anywhere — same
    // "silently unreachable" risk class as xy1-50 Psybeam, and per the plan
    // the most mechanically complex formula in this cluster (a variable
    // number of flips driven by mutable game state).

    @Test
    @DisplayName("Seething Anger (xy1-100) — overrides base damage to 30 × heads, one flip per self damage counter")
    void seethingAnger_overridesBaseDamage_byHeadsAcrossSelfDamageCounters() {
        attacker.setDamageCounters(3);
        long seed = 7L;
        state.setRngSeed(seed);
        AttackContext ctx = buildCtx("xy1-100", "Seething Anger", "30×");
        registry.forAttack("xy1-100", "Seething Anger").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(30 * countHeads(seed, 3), ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Seething Anger (xy1-100) — 0 damage counters on self: 0 flips, damage overridden to 0")
    void seethingAnger_zeroSelfDamageCounters_zeroFlips_zeroDamage() {
        attacker.setDamageCounters(0);
        state.setRngSeed(0L);
        AttackContext ctx = buildCtx("xy1-100", "Seething Anger", "30×");
        registry.forAttack("xy1-100", "Seething Anger").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBaseDamageOverride());
    }

    // ── Crunch (xy1-70) ───────────────────────────────────────────────────────

    @Test
    @DisplayName("Crunch (xy1-70) — heads: discards 1 energy from defending Active")
    void crunch_heads_discards1EnergyFromDefender() {
        EnergyCard darkEnergy = energy("Dark Energy");
        defender.setAttachedEnergies(new ArrayList<>(List.of(darkEnergy)));
        applyAfterDamage("xy1-70", "Crunch", "50", seedProducingHeads());
        assertTrue(defender.getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer2().getDiscardPile().contains(darkEnergy));
    }

    @Test
    @DisplayName("Crunch (xy1-70) — tails: defender energy unchanged")
    void crunch_tails_defenderEnergyUnchanged() {
        EnergyCard darkEnergy = energy("Dark Energy");
        defender.setAttachedEnergies(new ArrayList<>(List.of(darkEnergy)));
        applyAfterDamage("xy1-70", "Crunch", "50", seedProducingTails());
        assertEquals(1, defender.getAttachedEnergies().size());
        assertTrue(state.getPlayer2().getDiscardPile().isEmpty());
    }

    @Test
    @DisplayName("Crunch (xy1-70) — heads, no defender energy: no-op")
    void crunch_heads_noDefenderEnergy_noOp() {
        applyAfterDamage("xy1-70", "Crunch", "50", seedProducingHeads());
        assertTrue(defender.getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer2().getDiscardPile().isEmpty());
    }

    // ── Cut Down (xy1-81) ─────────────────────────────────────────────────────

    @Test
    @DisplayName("Cut Down (xy1-81) — heads: discards 1 energy from defending Active")
    void cutDown_heads_discards1EnergyFromDefender() {
        EnergyCard energy = energy("Metal Energy");
        defender.setAttachedEnergies(new ArrayList<>(List.of(energy)));
        applyAfterDamage("xy1-81", "Cut Down", "40", seedProducingHeads());
        assertTrue(defender.getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer2().getDiscardPile().contains(energy));
    }

    @Test
    @DisplayName("Cut Down (xy1-81) — tails: defender energy unchanged")
    void cutDown_tails_defenderEnergyUnchanged() {
        EnergyCard energy = energy("Metal Energy");
        defender.setAttachedEnergies(new ArrayList<>(List.of(energy)));
        applyAfterDamage("xy1-81", "Cut Down", "40", seedProducingTails());
        assertEquals(1, defender.getAttachedEnergies().size());
    }

    // ── Energy Cutoff (xy1-114) ───────────────────────────────────────────────

    @Test
    @DisplayName("Energy Cutoff (xy1-114) — heads: discards 1 energy from defending Active")
    void energyCutoff_heads_discards1EnergyFromDefender() {
        EnergyCard fairy = energy("Fairy Energy");
        defender.setAttachedEnergies(new ArrayList<>(List.of(fairy)));
        applyAfterDamage("xy1-114", "Energy Cutoff", "10", seedProducingHeads());
        assertTrue(defender.getAttachedEnergies().isEmpty());
    }

    @Test
    @DisplayName("Energy Cutoff (xy1-114) — tails: no discard")
    void energyCutoff_tails_noDiscard() {
        EnergyCard fairy = energy("Fairy Energy");
        defender.setAttachedEnergies(new ArrayList<>(List.of(fairy)));
        applyAfterDamage("xy1-114", "Energy Cutoff", "10", seedProducingTails());
        assertEquals(1, defender.getAttachedEnergies().size());
    }

    // ── Combustion Blast (xy1-11 Charizard-EX) ────────────────────────────────

    @Test
    @DisplayName("Combustion Blast (xy1-11-ex) — discards exactly 2 Fire energies from self")
    void combustionBlast_discards2FireEnergies() {
        EnergyCard f1 = energy("Fire Energy");
        EnergyCard f2 = energy("Fire Energy");
        EnergyCard f3 = energy("Fire Energy");
        attacker.setAttachedEnergies(new ArrayList<>(List.of(f1, f2, f3)));
        applyAfterDamage("xy1-11-ex", "Combustion Blast", "150", 0L);
        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("Combustion Blast (xy1-11-ex) — discards Fire first, falls back to any if < 2 Fire")
    void combustionBlast_fallsBackToAnyIfLessThan2Fire() {
        EnergyCard fire = energy("Fire Energy");
        EnergyCard colorless = energy("Colorless Energy");
        EnergyCard colorless2 = energy("Colorless Energy");
        attacker.setAttachedEnergies(new ArrayList<>(List.of(fire, colorless, colorless2)));
        applyAfterDamage("xy1-11-ex", "Combustion Blast", "150", 0L);
        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("Combustion Blast (xy1-11-ex) — defender unaffected by the discard")
    void combustionBlast_defenderUnaffected() {
        attacker.setAttachedEnergies(new ArrayList<>(List.of(energy("Fire Energy"), energy("Fire Energy"))));
        defender.setAttachedEnergies(new ArrayList<>(List.of(energy("Water Energy"))));
        applyAfterDamage("xy1-11-ex", "Combustion Blast", "150", 0L);
        assertEquals(1, defender.getAttachedEnergies().size());
    }

    @Test
    @DisplayName("Wild Blaze (xy1-11-ex) — discards hand")
    void wildBlaze_discardsHand() {
        state.getPlayer1().getHand().add(energy("Fire Energy"));
        state.getPlayer1().getHand().add(energy("Water Energy"));
        assertEquals(2, state.getPlayer1().getHand().size());
        applyAfterDamage("xy1-11-ex", "Wild Blaze", "300", 0L);
        assertEquals(0, state.getPlayer1().getHand().size());
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void applyAfterDamage(String cardId, String attackName, String damage, long seed) {
        state.setRngSeed(seed);
        AttackContext ctx = buildCtx(cardId, attackName, damage);
        registry.forAttack(cardId, attackName).ifPresent(e -> e.applyAfterDamage(ctx));
    }

    private AttackContext buildCtx(String cardId, String attackName, String damage) {
        AttackContext ctx = new AttackContext(state, "p1", 0, events::add,
                new DamageCalculator(), statusMgr, flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack(attackName, damage, List.of(), ""));
        return ctx;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g9");
        s.setTurn(1);
        s.setRngSeed(0L);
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

    private PokemonInPlay pokemon(String cardId, String ownerId) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName("Pokémon");
        card.setHp(100);
        card.setTypes(List.of("Normal"));
        card.setSupertype("Pokémon");
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private EnergyCard energy(String name) {
        EnergyCard e = new EnergyCard();
        e.setId(name.toLowerCase().replace(" ", "-"));
        e.setName(name);
        e.setSupertype("Energy");
        return e;
    }

    /** Mirrors CoinFlipper: flip i consumes seed+i, then increments by 1. */
    private int countHeads(long seed, int n) {
        int heads = 0;
        for (int i = 0; i < n; i++) {
            if (murmur3Flip(seed + i)) heads++;
        }
        return heads;
    }

    private static boolean murmur3Flip(long seed) {
        long h = seed;
        h ^= (h >>> 33);
        h *= 0xff51afd7ed558ccdL;
        h ^= (h >>> 33);
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= (h >>> 33);
        return (h & 1L) != 0;
    }

    private long seedProducingHeads() {
        for (long s = 0L; s < 100_000L; s++) {
            if (murmur3Flip(s)) return s;
        }
        throw new IllegalStateException("No heads seed found");
    }

    private long seedProducingTails() {
        for (long s = 0L; s < 100_000L; s++) {
            if (!murmur3Flip(s)) return s;
        }
        throw new IllegalStateException("No tails seed found");
    }
}
