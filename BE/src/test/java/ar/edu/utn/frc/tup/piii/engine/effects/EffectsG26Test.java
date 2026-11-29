package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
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

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for G26 effects: Batch 19 — multi-set attack-only certifications (0 new primitives).
 * Tier-B (registered effects): sv3pt5-26 Raichu, sv3pt5-34 Nidoking, bw10-74 Porygon-Z,
 *                               bw10-104 Dusknoir, bw10-16 Blastoise.
 * Tier-A (fixed-damage, no effect — registry absent confirmed): sv3pt5-14, 21, 27, 41, 44, 45, 53,
 *                                                                bw10-102.
 */
class EffectsG26Test {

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
        p1Active = pokemon("g26-attacker", 200);
        p2Active = pokemon("g26-defender", 200);
        state = buildState();
        state.getPlayer1().setActivePokemon(p1Active);
        state.getPlayer2().setActivePokemon(p2Active);
    }

    // ── Raichu Thunder (damageSelf 50) ────────────────────────────────────────

    @Test
    @DisplayName("Thunder — applies 50 damage to self (attacker)")
    void thunder_dealsSelfDamage50() {
        AttackContext ctx = buildCtx("sv3pt5-26", "Thunder", "180");
        registry.forAttack("sv3pt5-26", "Thunder").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(5, p1Active.getDamageCounters(), "Self-damage: 50 HP = 5 counters");
    }

    @Test
    @DisplayName("Thunder — self-damage does not affect defender")
    void thunder_defenderUnchanged() {
        AttackContext ctx = buildCtx("sv3pt5-26", "Thunder", "180");
        registry.forAttack("sv3pt5-26", "Thunder").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(0, p2Active.getDamageCounters(), "Defender untouched by self-damage");
    }

    @Test
    @DisplayName("Thunder (sv3pt5-26) registered")
    void thunder_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-26", "Thunder").isPresent());
    }

    // ── Nidoking Venomous Impact (poison) ────────────────────────────────────

    @Test
    @DisplayName("Venomous Impact — defender is Poisoned after attack")
    void venomousImpact_defenderPoisoned() {
        AttackContext ctx = buildCtx("sv3pt5-34", "Venomous Impact", "190");
        registry.forAttack("sv3pt5-34", "Venomous Impact").ifPresent(e -> e.applyAfterDamage(ctx));
        assertTrue(p2Active.getStatusConditions().isPoisoned(),
                "Defender should be Poisoned");
    }

    @Test
    @DisplayName("Venomous Impact — attacker is not Poisoned")
    void venomousImpact_attackerUnchanged() {
        AttackContext ctx = buildCtx("sv3pt5-34", "Venomous Impact", "190");
        registry.forAttack("sv3pt5-34", "Venomous Impact").ifPresent(e -> e.applyAfterDamage(ctx));
        assertFalse(p1Active.getStatusConditions().isPoisoned(), "Attacker not poisoned");
    }

    @Test
    @DisplayName("Venomous Impact (sv3pt5-34) registered")
    void venomousImpact_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-34", "Venomous Impact").isPresent());
    }

    // ── Porygon-Z Tri Attack (50 × flipNHeads(3)) ────────────────────────────

    @Test
    @DisplayName("Tri Attack — 3 heads: override 150")
    void triAttack_threeHeads_150damage() {
        long seed = findSeedForNHeads(3, 3);
        state.setRngSeed(seed);
        AttackContext ctx = buildCtx("bw10-74", "Tri Attack", "50");
        registry.forAttack("bw10-74", "Tri Attack").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(150, ctx.getBaseDamageOverride(), "3 heads × 50 = 150");
    }

    @Test
    @DisplayName("Tri Attack — 0 heads: override 0")
    void triAttack_zeroHeads_zeroDamage() {
        long seed = findSeedForNHeads(0, 3);
        state.setRngSeed(seed);
        AttackContext ctx = buildCtx("bw10-74", "Tri Attack", "50");
        registry.forAttack("bw10-74", "Tri Attack").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBaseDamageOverride(), "0 heads × 50 = 0");
    }

    @Test
    @DisplayName("Tri Attack — 2 heads: override 100")
    void triAttack_twoHeads_100damage() {
        long seed = findSeedForNHeads(2, 3);
        state.setRngSeed(seed);
        AttackContext ctx = buildCtx("bw10-74", "Tri Attack", "50");
        registry.forAttack("bw10-74", "Tri Attack").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(100, ctx.getBaseDamageOverride(), "2 heads × 50 = 100");
    }

    @Test
    @DisplayName("Tri Attack (bw10-74) registered")
    void triAttack_registrationSmoke() {
        assertTrue(registry.forAttack("bw10-74", "Tri Attack").isPresent());
    }

    // ── Dusknoir Shadow Punch (ignoreResistance) ──────────────────────────────

    @Test
    @DisplayName("Shadow Punch — sets ignoreResistance flag in context")
    void shadowPunch_setsIgnoreResistanceFlag() {
        AttackContext ctx = buildCtx("bw10-104", "Shadow Punch", "60");
        assertFalse(ctx.isIgnoreResistance(), "Flag is false before effect");
        registry.forAttack("bw10-104", "Shadow Punch").ifPresent(e -> e.modifyDamage(ctx));
        assertTrue(ctx.isIgnoreResistance(), "Flag should be true after Shadow Punch");
    }

    @Test
    @DisplayName("Shadow Punch (bw10-104) registered")
    void shadowPunch_registrationSmoke() {
        assertTrue(registry.forAttack("bw10-104", "Shadow Punch").isPresent());
    }

    // ── Blastoise Hydro Pump (10 per Water Energy on self) ───────────────────

    @Test
    @DisplayName("Hydro Pump — 3 Water Energy attached: +30 bonus damage")
    void hydroPump_threeWaterAttached_plus30() {
        p1Active.getAttachedEnergies().add(waterEnergy("w1"));
        p1Active.getAttachedEnergies().add(waterEnergy("w2"));
        p1Active.getAttachedEnergies().add(waterEnergy("w3"));
        AttackContext ctx = buildCtx("bw10-16", "Hydro Pump", "60");
        registry.forAttack("bw10-16", "Hydro Pump").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(30, ctx.getBonusDamage(), "3 Water × 10 = 30 bonus");
    }

    @Test
    @DisplayName("Hydro Pump — 0 Water Energy: no bonus")
    void hydroPump_noWaterAttached_noBonus() {
        AttackContext ctx = buildCtx("bw10-16", "Hydro Pump", "60");
        registry.forAttack("bw10-16", "Hydro Pump").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage(), "No Water → no bonus");
    }

    @Test
    @DisplayName("Hydro Pump — non-Water energies don't count")
    void hydroPump_nonWaterEnergies_noBonus() {
        p1Active.getAttachedEnergies().add(fireEnergy("f1"));
        AttackContext ctx = buildCtx("bw10-16", "Hydro Pump", "60");
        registry.forAttack("bw10-16", "Hydro Pump").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage(), "Non-Water energies don't count");
    }

    @Test
    @DisplayName("Hydro Pump (bw10-16) registered")
    void hydroPump_registrationSmoke() {
        assertTrue(registry.forAttack("bw10-16", "Hydro Pump").isPresent());
    }

    // ── Tier-A: registry-absent confirmations (fixed-damage falls through) ───

    @Test
    @DisplayName("Tier-A cards have no registered effect (base damage applies)")
    void tierA_noRegisteredEffect_baseDamageFallthrough() {
        // All these attacks are pure fixed damage; engine uses base damage by default.
        assertFalse(registry.forAttack("sv3pt5-14", "Zzzt").isPresent(),           "Kakuna Zzzt");
        assertFalse(registry.forAttack("sv3pt5-21", "Speed Dive").isPresent(),     "Spearow Speed Dive");
        assertFalse(registry.forAttack("sv3pt5-27", "Scratch").isPresent(),        "Sandshrew Scratch");
        assertFalse(registry.forAttack("sv3pt5-41", "Bite").isPresent(),           "Zubat Bite");
        assertFalse(registry.forAttack("sv3pt5-44", "Drool").isPresent(),          "Gloom Drool");
        assertFalse(registry.forAttack("sv3pt5-45", "Solar Beam").isPresent(),     "Vileplume Solar Beam");
        assertFalse(registry.forAttack("sv3pt5-53", "Slash").isPresent(),          "Persian Slash");
        assertFalse(registry.forAttack("bw10-102", "Seed Bomb").isPresent(),       "Exeggcute Seed Bomb");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private long findSeedForNHeads(int targetHeads, int flips) {
        // CoinFlipper derives each flip from new Random(seed + i), not a sequential stream.
        for (long s = 0; s < 100_000; s++) {
            int heads = 0;
            for (int i = 0; i < flips; i++) {
                if (murmur3Flip(s + i)) heads++;
            }
            if (heads == targetHeads) return s;
        }
        throw new IllegalStateException("No seed found for " + targetHeads + " heads in " + flips + " flips");
    }

    private EnergyCard waterEnergy(String id) {
        EnergyCard ec = new EnergyCard();
        ec.setId(id);
        ec.setName("Water Energy");
        ec.setSupertype("Energy");
        ec.setEnergyType(EnergyType.BASIC_WATER);
        ec.setSubtypes(List.of("Basic"));
        return ec;
    }

    private EnergyCard fireEnergy(String id) {
        EnergyCard ec = new EnergyCard();
        ec.setId(id);
        ec.setName("Fire Energy");
        ec.setSupertype("Energy");
        ec.setEnergyType(EnergyType.BASIC_FIRE);
        ec.setSubtypes(List.of("Basic"));
        return ec;
    }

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
        s.setGameId("g26");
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

    private PokemonInPlay pokemon(String cardId, int hp) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName("Pokémon-" + cardId);
        card.setHp(hp);
        card.setSupertype("Pokémon");
        card.setTypes(List.of("Colorless"));
        card.setRetreatCost(List.of("Colorless", "Colorless"));
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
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
}
