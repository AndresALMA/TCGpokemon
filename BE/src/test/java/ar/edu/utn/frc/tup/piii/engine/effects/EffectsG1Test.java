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
 * Unit tests for G1 card effects registered in EffectRegistryFactory.
 * Tests are deterministic: coin-flip seeds are pre-computed using CoinFlipper's algorithm.
 */
class EffectsG1Test {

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
        attacker = activeWith("xy1-1", 100, "p1");
        defender = activeWith("xy1-50", 80, "p2");
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);
    }

    // ── A1: pure status ───────────────────────────────────────────────────────

    @Test
    @DisplayName("Poison Powder (xy1-1) — defender becomes Poisoned")
    void poisonPowder_poisonsDefender() {
        applyAfterDamage("xy1-1", "Poison Powder", "10", "p1", 0L);
        assertTrue(defender.getStatusConditions().isPoisoned());
    }

    @Test
    @DisplayName("Signal Beam (xy1-8) — defender becomes Confused")
    void signalBeam_confusesDefender() {
        applyAfterDamage("xy1-8", "Signal Beam", "30", "p1", 0L);
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Yawn (xy1-23) — defender becomes Asleep")
    void yawn_sleepsDefender() {
        applyAfterDamage("xy1-23", "Yawn", null, "p1", 0L);
        assertEquals(ExclusiveStatusCondition.ASLEEP,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Crisis Vine (xy1-2) — defender becomes Paralyzed AND Poisoned")
    void crisisVine_paralyzedAndPoisoned() {
        applyAfterDamage("xy1-2", "Crisis Vine", "120", "p1", 0L);
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                defender.getStatusConditions().getExclusiveCondition());
        assertTrue(defender.getStatusConditions().isPoisoned());
    }

    @Test
    @DisplayName("Confusion Wave (xy1-74) — both Active Pokémon become Confused")
    void confusionWave_bothConfused() {
        applyAfterDamage("xy1-74", "Confusion Wave", null, "p1", 0L);
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                defender.getStatusConditions().getExclusiveCondition());
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                attacker.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Poison Ring (xy1-53) — defender Poisoned AND cantRetreat flagged")
    void poisonRing_poisonedAndCantRetreat() {
        applyAfterDamage("xy1-53", "Poison Ring", "70", "p1", 0L);
        assertTrue(defender.getStatusConditions().isPoisoned());
        assertTrue(defender.isCantRetreat());
    }

    // ── A1: status with coin ───────────────────────────────────────────────────

    @Test
    @DisplayName("Nuzzle (xy1-42) — heads: defender Paralyzed")
    void nuzzle_heads_paralyzed() {
        long seedForHeads = seedProducingHeads();
        applyAfterDamage("xy1-42", "Nuzzle", null, "p1", seedForHeads);
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Nuzzle (xy1-42) — tails: defender NOT Paralyzed")
    void nuzzle_tails_notParalyzed() {
        long seedForTails = seedProducingTails();
        applyAfterDamage("xy1-42", "Nuzzle", null, "p1", seedForTails);
        assertNull(defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Splash Bomb (xy1-29) — tails: 3 damage counters on self")
    void splashBomb_tails_selfDamage() {
        long seedForTails = seedProducingTails();
        applyAfterDamage("xy1-29", "Splash Bomb", "120", "p1", seedForTails);
        assertEquals(3, attacker.getDamageCounters());
    }

    @Test
    @DisplayName("Splash Bomb (xy1-29) — heads: no self damage")
    void splashBomb_heads_noSelfDamage() {
        long seedForHeads = seedProducingHeads();
        applyAfterDamage("xy1-29", "Splash Bomb", "120", "p1", seedForHeads);
        assertEquals(0, attacker.getDamageCounters());
    }

    // ── A2: coin damage ────────────────────────────────────────────────────────

    @Test
    @DisplayName("Pin Missile (xy1-12) — 10× flip 4: base overridden to 10×headsCount")
    void pinMissile_coinDamage_overridesBase() {
        // Seed where we can predict headsCount
        long seed = 0L;
        int expectedHeads = countHeads(seed, 4);
        AttackContext ctx = buildCtx("xy1-12", "Pin Missile", "10×", "p1", seed);
        registry.forAttack("xy1-12", "Pin Missile").ifPresent(e -> e.modifyDamage(ctx));
        assertNotNull(ctx.getBaseDamageOverride());
        assertEquals(10 * expectedHeads, ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Quick Attack (xy1-9) — heads: +20 bonus damage")
    void quickAttack_heads_bonus20() {
        long seedForHeads = seedProducingHeads();
        AttackContext ctx = buildCtx("xy1-9", "Quick Attack", "20+", "p1", seedForHeads);
        registry.forAttack("xy1-9", "Quick Attack").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Quick Attack (xy1-9) — tails: no bonus")
    void quickAttack_tails_noBonus() {
        long seedForTails = seedProducingTails();
        AttackContext ctx = buildCtx("xy1-9", "Quick Attack", "20+", "p1", seedForTails);
        registry.forAttack("xy1-9", "Quick Attack").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Continuous Tumble (xy1-52) — flip until tails overrides base to 30×heads")
    void continuousTumble_untilTails_overridesBase() {
        long seed = 0L;
        int expectedHeads = countFlipUntilTails(seed);
        AttackContext ctx = buildCtx("xy1-52", "Continuous Tumble", "30×", "p1", seed);
        registry.forAttack("xy1-52", "Continuous Tumble").ifPresent(e -> e.modifyDamage(ctx));
        assertNotNull(ctx.getBaseDamageOverride());
        assertEquals(30 * expectedHeads, ctx.getBaseDamageOverride());
    }

    // ── A3: conditional damage ─────────────────────────────────────────────────

    @Test
    @DisplayName("Rage (xy1-99) — +10 per damage counter on self")
    void rage_bonusByOwnDamageCounters() {
        attacker.setDamageCounters(5);
        AttackContext ctx = buildCtx("xy1-99", "Rage", "20+", "p1", 0L);
        registry.forAttack("xy1-99", "Rage").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(50, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Second Bite (xy1-101) — +10 per damage counter on defender")
    void secondBite_bonusByDefenderDamageCounters() {
        defender.setDamageCounters(3);
        AttackContext ctx = buildCtx("xy1-101", "Second Bite", "10+", "p1", 0L);
        registry.forAttack("xy1-101", "Second Bite").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(30, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Tailspin Piledriver (xy1-80) — +40 if defender has damage counters")
    void tailspinPiledriver_bonusIfDefenderDamaged() {
        defender.setDamageCounters(2);
        AttackContext ctx = buildCtx("xy1-80", "Tailspin Piledriver", "80+", "p1", 0L);
        registry.forAttack("xy1-80", "Tailspin Piledriver").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(40, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Tailspin Piledriver (xy1-80) — no bonus if defender is undamaged")
    void tailspinPiledriver_noBonusIfUndamaged() {
        AttackContext ctx = buildCtx("xy1-80", "Tailspin Piledriver", "80+", "p1", 0L);
        registry.forAttack("xy1-80", "Tailspin Piledriver").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
    }

    // ── A4: healing ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Jungle Hammer (xy1-1) — heals 30 from self")
    void jungleHammer_healsSelf30() {
        attacker.setDamageCounters(5);
        applyAfterDamage("xy1-1", "Jungle Hammer", "90", "p1", 0L);
        assertEquals(2, attacker.getDamageCounters()); // 5 - 3 = 2
    }

    @Test
    @DisplayName("Jungle Hammer (xy1-1) — heal doesn't go below 0")
    void jungleHammer_healDoesNotUnderflow() {
        attacker.setDamageCounters(1);
        applyAfterDamage("xy1-1", "Jungle Hammer", "90", "p1", 0L);
        assertEquals(0, attacker.getDamageCounters());
    }

    @Test
    @DisplayName("Draining Kiss (xy1-95) — heals 30 from self")
    void drainingKiss_healsSelf30() {
        attacker.setDamageCounters(4);
        applyAfterDamage("xy1-95", "Draining Kiss", "30", "p1", 0L);
        assertEquals(1, attacker.getDamageCounters());
    }

    @Test
    @DisplayName("Refresh (xy1-36) — heals 30 and clears all status conditions")
    void refresh_healsAndClearsStatus() {
        attacker.setDamageCounters(5);
        attacker.getStatusConditions().setPoisoned(true);
        attacker.getStatusConditions().setBurned(true);
        applyAfterDamage("xy1-36", "Refresh", null, "p1", 0L);
        assertEquals(2, attacker.getDamageCounters());
        assertFalse(attacker.getStatusConditions().isPoisoned());
        assertFalse(attacker.getStatusConditions().isBurned());
        assertNull(attacker.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Heal Bell (xy1-104) — heals 10 from all own Pokémon including bench")
    void healBell_heals10All() {
        attacker.setDamageCounters(3);
        PokemonInPlay benched = inPlay("benched", 60, "p1");
        benched.setDamageCounters(2);
        state.getPlayer1().setBench(new ArrayList<>(List.of(benched)));
        applyAfterDamage("xy1-104", "Heal Bell", null, "p1", 0L);
        assertEquals(2, attacker.getDamageCounters());
        assertEquals(1, benched.getDamageCounters());
    }

    @Test
    @DisplayName("Recover (xy1-34) — discards 1 energy and heals all damage from self")
    void recover_discards1energyAndHealsAll() {
        attacker.setDamageCounters(8);
        EnergyCard energy = energy("Water Energy");
        attacker.setAttachedEnergies(new ArrayList<>(List.of(energy)));
        applyAfterDamage("xy1-34", "Recover", null, "p1", 0L);
        assertEquals(0, attacker.getDamageCounters());
        assertTrue(attacker.getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer1().getDiscardPile().contains(energy));
    }

    // ── A5: self-energy discard ────────────────────────────────────────────────

    @Test
    @DisplayName("Flamethrower xy1-20 — discards 1 energy from attacker")
    void flamethrower20_discardsOneEnergy() {
        EnergyCard e1 = energy("Fire Energy");
        EnergyCard e2 = energy("Fire Energy");
        attacker.setAttachedEnergies(new ArrayList<>(List.of(e1, e2)));
        applyAfterDamage("xy1-20", "Flamethrower", "50", "p1", 0L);
        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals(1, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("Thunderbolt (xy1-43) — discards ALL energy from attacker")
    void thunderbolt_discardsAllEnergy() {
        attacker.setAttachedEnergies(new ArrayList<>(List.of(energy("Electric Energy"), energy("Electric Energy"))));
        applyAfterDamage("xy1-43", "Thunderbolt", "100", "p1", 0L);
        assertTrue(attacker.getAttachedEnergies().isEmpty());
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("Flare Blitz (xy1-28) — discards only Fire energies, keeps others")
    void flareBlitz_discardsFireEnergyOnly() {
        EnergyCard fire1 = energy("Fire Energy");
        EnergyCard fire2 = energy("Fire Energy");
        EnergyCard water = energy("Water Energy");
        attacker.setAttachedEnergies(new ArrayList<>(List.of(fire1, water, fire2)));
        applyAfterDamage("xy1-28", "Flare Blitz", "100", "p1", 0L);
        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals("Water Energy", attacker.getAttachedEnergies().get(0).getName());
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("Flamethrower xy1-23 — discards Fire Energy specifically")
    void flamethrower23_discardsFireEnergy() {
        EnergyCard fire = energy("Fire Energy");
        EnergyCard water = energy("Water Energy");
        attacker.setAttachedEnergies(new ArrayList<>(List.of(fire, water)));
        applyAfterDamage("xy1-23", "Flamethrower", "90", "p1", 0L);
        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals("Water Energy", attacker.getAttachedEnergies().get(0).getName());
    }

    @Test
    @DisplayName("Night Claw (xy1-73) — tails: discards 2 energies from self")
    void nightClaw_tails_discards2Energies() {
        EnergyCard e1 = energy("Dark Energy");
        EnergyCard e2 = energy("Dark Energy");
        EnergyCard e3 = energy("Dark Energy");
        attacker.setAttachedEnergies(new ArrayList<>(List.of(e1, e2, e3)));
        long seedForTails = seedProducingTails();
        applyAfterDamage("xy1-73", "Night Claw", "100", "p1", seedForTails);
        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("Night Claw (xy1-73) — heads: no discard")
    void nightClaw_heads_noDiscard() {
        EnergyCard e1 = energy("Dark Energy");
        attacker.setAttachedEnergies(new ArrayList<>(List.of(e1)));
        long seedForHeads = seedProducingHeads();
        applyAfterDamage("xy1-73", "Night Claw", "100", "p1", seedForHeads);
        assertEquals(1, attacker.getAttachedEnergies().size());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void applyAfterDamage(String cardId, String attackName, String damage, String attackingPlayer, long seed) {
        AttackContext ctx = buildCtx(cardId, attackName, damage, attackingPlayer, seed);
        registry.forAttack(cardId, attackName).ifPresent(e -> e.applyAfterDamage(ctx));
    }

    private AttackContext buildCtx(String cardId, String attackName, String damage, String attackingPlayer, long seed) {
        state.setRngSeed(seed);
        AttackContext ctx = new AttackContext(state, attackingPlayer, 0, events::add,
                new DamageCalculator(), statusMgr, flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        Attack atk = new Attack(attackName, damage, List.of(), "");
        ctx.setAttack(atk);
        return ctx;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g1");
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

    private PokemonInPlay activeWith(String cardId, int hp, String ownerId) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName("Pokémon");
        card.setHp(hp);
        card.setTypes(List.of("Normal"));
        card.setSupertype("Pokémon");
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private PokemonInPlay inPlay(String cardId, int hp, String ownerId) {
        return activeWith(cardId, hp, ownerId);
    }

    private EnergyCard energy(String name) {
        EnergyCard e = new EnergyCard();
        e.setId(name.toLowerCase().replace(" ", "-"));
        e.setName(name);
        e.setSupertype("Energy");
        return e;
    }

    /** Returns a seed that produces heads (true) on the first flip. */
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
            if (murmur3Flip(s)) {
                return s;
            }
        }
        throw new IllegalStateException("No seed producing heads found");
    }

    /** Returns a seed that produces tails (false) on the first flip. */
    private long seedProducingTails() {
        for (long s = 0L; s < 100_000L; s++) {
            if (!murmur3Flip(s)) {
                return s;
            }
        }
        throw new IllegalStateException("No seed producing tails found");
    }

    private int countHeads(long startSeed, int n) {
        long seed = startSeed;
        int heads = 0;
        for (int i = 0; i < n; i++) {
            if (murmur3Flip(seed)) {
                heads++;
            }
            seed++;
        }
        return heads;
    }

    private int countFlipUntilTails(long startSeed) {
        long seed = startSeed;
        int heads = 0;
        while (murmur3Flip(seed)) {
            heads++;
            seed++;
        }
        return heads;
    }
}
