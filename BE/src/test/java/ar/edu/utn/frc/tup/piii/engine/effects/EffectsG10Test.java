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
 * Unit tests for G10 attack effects: bw10 E-level Pokémon attacks.
 */
class EffectsG10Test {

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
        attacker = pokemon("bw10-7", "p1");
        defender = pokemon("bw10-50", "p2");
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);
    }

    // ── Sleep ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Yawn (bw10-7 Shelmet) — defender becomes Asleep")
    void yawn_sleepsDefender() {
        applyAfterDamage("bw10-7", "Yawn", null, 0L);
        assertEquals(ExclusiveStatusCondition.ASLEEP,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Powder Snow (bw10-21 Snorunt) — defender becomes Asleep")
    void powderSnow_sleepsDefender() {
        applyAfterDamage("bw10-21", "Powder Snow", null, 0L);
        assertEquals(ExclusiveStatusCondition.ASLEEP,
                defender.getStatusConditions().getExclusiveCondition());
    }

    // ── Ember — discard Fire energy from self ─────────────────────────────────

    @Test
    @DisplayName("Ember (bw10-12 Larvesta) — discards Fire energy from self")
    void ember_discardsFireEnergy() {
        EnergyCard fire = energy("Fire Energy");
        EnergyCard water = energy("Water Energy");
        attacker.setAttachedEnergies(new ArrayList<>(List.of(fire, water)));
        applyAfterDamage("bw10-12", "Ember", "30", 0L);
        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals("Water Energy", attacker.getAttachedEnergies().get(0).getName());
        assertTrue(state.getPlayer1().getDiscardPile().contains(fire));
    }

    @Test
    @DisplayName("Ember (bw10-12) — no energy attached: no-op")
    void ember_noEnergy_noOp() {
        applyAfterDamage("bw10-12", "Ember", "30", 0L);
        assertTrue(attacker.getAttachedEnergies().isEmpty());
    }

    // ── ifHeads paralyze ──────────────────────────────────────────────────────

    @Test
    @DisplayName("Bubble (bw10-14 Squirtle) — heads: defender Paralyzed")
    void bubble14_heads_paralyzed() {
        applyAfterDamage("bw10-14", "Bubble", "10", seedProducingHeads());
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Bubble (bw10-14 Squirtle) — tails: defender not Paralyzed")
    void bubble14_tails_notParalyzed() {
        applyAfterDamage("bw10-14", "Bubble", "10", seedProducingTails());
        assertNull(defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Bubble (bw10-15 Wartortle) — heads: defender Paralyzed")
    void bubble15_heads_paralyzed() {
        applyAfterDamage("bw10-15", "Bubble", "10", seedProducingHeads());
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Bubble Beam (bw10-18 Remoraid) — heads: defender Paralyzed")
    void bubbleBeam_heads_paralyzed() {
        // Corrected during Batch 02 reconciliation: registry/test previously used
        // "Bubblebeam" (no space) — the printed attack name is "Bubble Beam",
        // and bw10-18 was also a V10 stub missing its attack rows entirely
        // (see V27 migration), so the cardId#attackName lookup could never
        // match at runtime either way.
        applyAfterDamage("bw10-18", "Bubble Beam", "20", seedProducingHeads());
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Thunder Wave (bw10-32 Eelektrik) — heads: defender Paralyzed")
    void thunderWave_heads_paralyzed() {
        // Corrected during Batch 02 reconciliation: registry/test previously used
        // "Thunderwave" (no space), but the printed attack name is "Thunder Wave" —
        // the typo broke the cardId#attackName lookup key at runtime (see V26
        // migration and the certification manifest, both confirming "Thunder Wave").
        applyAfterDamage("bw10-32", "Thunder Wave", "10", seedProducingHeads());
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Paralyzing Gaze (bw10-68 Fraxure) — heads: defender Paralyzed")
    void paralyzingGaze_heads_paralyzed() {
        applyAfterDamage("bw10-68", "Paralyzing Gaze", "40", seedProducingHeads());
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Paralyzing Gaze (bw10-68) — tails: defender not Paralyzed")
    void paralyzingGaze_tails_notParalyzed() {
        applyAfterDamage("bw10-68", "Paralyzing Gaze", "40", seedProducingTails());
        assertNull(defender.getStatusConditions().getExclusiveCondition());
    }

    // ── Double Spin — flipNHeads 2 × 30 ──────────────────────────────────────

    @Test
    @DisplayName("Double Spin (bw10-15 Wartortle) — overrides base to 30 × heads count")
    void doubleSpin_overridesBaseDamage() {
        long seed = 0L;
        int expectedHeads = countHeads(seed, 2);
        AttackContext ctx = buildCtx("bw10-15", "Double Spin", "30×", seed);
        registry.forAttack("bw10-15", "Double Spin").ifPresent(e -> e.modifyDamage(ctx));
        assertNotNull(ctx.getBaseDamageOverride());
        assertEquals(30 * expectedHeads, ctx.getBaseDamageOverride());
    }

    // ── Fury Swipes — flipNHeads 3 × 10 ──────────────────────────────────────

    @Test
    @DisplayName("Fury Swipes (bw10-75 Teddiursa) — overrides base to 10 × heads count")
    void furySwipes_overridesBaseDamage() {
        long seed = 0L;
        int expectedHeads = countHeads(seed, 3);
        AttackContext ctx = buildCtx("bw10-75", "Fury Swipes", "10×", seed);
        registry.forAttack("bw10-75", "Fury Swipes").ifPresent(e -> e.modifyDamage(ctx));
        assertNotNull(ctx.getBaseDamageOverride());
        assertEquals(10 * expectedHeads, ctx.getBaseDamageOverride());
    }

    // ── Iron Head — flipUntilTails × N ────────────────────────────────────────

    @Test
    @DisplayName("Iron Head (bw10-57 Aron) — overrides base to 10 × flips-until-tails")
    void ironHead57_overridesBaseDamage() {
        long seed = 0L;
        int expectedHeads = countFlipUntilTails(seed);
        AttackContext ctx = buildCtx("bw10-57", "Iron Head", "10×", seed);
        registry.forAttack("bw10-57", "Iron Head").ifPresent(e -> e.modifyDamage(ctx));
        assertNotNull(ctx.getBaseDamageOverride());
        assertEquals(10 * expectedHeads, ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Iron Head (bw10-58 Lairon) — overrides base to 50 × flips-until-tails")
    void ironHead58_overridesBaseDamage() {
        long seed = 0L;
        int expectedHeads = countFlipUntilTails(seed);
        AttackContext ctx = buildCtx("bw10-58", "Iron Head", "50×", seed);
        registry.forAttack("bw10-58", "Iron Head").ifPresent(e -> e.modifyDamage(ctx));
        assertNotNull(ctx.getBaseDamageOverride());
        assertEquals(50 * expectedHeads, ctx.getBaseDamageOverride());
    }

    // ── ifHeads +20 bonus ─────────────────────────────────────────────────────

    @Test
    @DisplayName("Focused Wish (bw10-39 Munna) — heads: +20 bonus damage")
    void focusedWish39_heads_plus20() {
        long heads = seedProducingHeads();
        AttackContext ctx = buildCtx("bw10-39", "Focused Wish", "20+", heads);
        registry.forAttack("bw10-39", "Focused Wish").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Focused Wish (bw10-39 Munna) — tails: no bonus")
    void focusedWish39_tails_noBonus() {
        long tails = seedProducingTails();
        AttackContext ctx = buildCtx("bw10-39", "Focused Wish", "20+", tails);
        registry.forAttack("bw10-39", "Focused Wish").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Focused Wish (bw10-43 Duosion) — heads: +20 bonus damage")
    void focusedWish43_heads_plus20() {
        long heads = seedProducingHeads();
        AttackContext ctx = buildCtx("bw10-43", "Focused Wish", "20+", heads);
        registry.forAttack("bw10-43", "Focused Wish").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Knock Away (bw10-63 Shelgon) — heads: +20 bonus damage")
    void knockAway_heads_plus20() {
        long heads = seedProducingHeads();
        AttackContext ctx = buildCtx("bw10-63", "Knock Away", "40+", heads);
        registry.forAttack("bw10-63", "Knock Away").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Knock Away (bw10-63) — tails: no bonus")
    void knockAway_tails_noBonus() {
        long tails = seedProducingTails();
        AttackContext ctx = buildCtx("bw10-63", "Knock Away", "40+", tails);
        registry.forAttack("bw10-63", "Knock Away").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
    }

    // ── Ambush — ifHeads +10 ──────────────────────────────────────────────────

    @Test
    @DisplayName("Ambush (bw10-55 Houndour) — heads: +10 bonus damage")
    void ambush_heads_plus10() {
        long heads = seedProducingHeads();
        AttackContext ctx = buildCtx("bw10-55", "Ambush", "10+", heads);
        registry.forAttack("bw10-55", "Ambush").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(10, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Ambush (bw10-55) — tails: no bonus")
    void ambush_tails_noBonus() {
        long tails = seedProducingTails();
        AttackContext ctx = buildCtx("bw10-55", "Ambush", "10+", tails);
        registry.forAttack("bw10-55", "Ambush").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
    }

    // ── Outrage (bw10-30 Kyurem-EX) ──────────────────────────────────────────

    @Test
    @DisplayName("Outrage (bw10-30) — +10 per damage counter on self")
    void outrage_bonusByOwnDamageCounters() {
        attacker.setDamageCounters(6);
        AttackContext ctx = buildCtx("bw10-30", "Outrage", "20+", 0L);
        registry.forAttack("bw10-30", "Outrage").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(60, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Outrage (bw10-30) — 0 counters → no bonus")
    void outrage_zeroDamage_noBonus() {
        AttackContext ctx = buildCtx("bw10-30", "Outrage", "20+", 0L);
        registry.forAttack("bw10-30", "Outrage").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
    }

    // ── Giga Frost (bw10-30 Kyurem-EX) ──────────────────────────────────────

    @Test
    @DisplayName("Giga Frost (bw10-30) — discards 2 energies from self")
    void gigaFrost_discards2Energies() {
        EnergyCard w1 = energy("Water Energy");
        EnergyCard w2 = energy("Water Energy");
        EnergyCard w3 = energy("Water Energy");
        attacker.setAttachedEnergies(new ArrayList<>(List.of(w1, w2, w3)));
        applyAfterDamage("bw10-30", "Giga Frost", "120", 0L);
        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("Giga Frost (bw10-30) — only 1 energy: discards that 1")
    void gigaFrost_oneEnergy_discards1() {
        attacker.setAttachedEnergies(new ArrayList<>(List.of(energy("Water Energy"))));
        applyAfterDamage("bw10-30", "Giga Frost", "120", 0L);
        assertTrue(attacker.getAttachedEnergies().isEmpty());
        assertEquals(1, state.getPlayer1().getDiscardPile().size());
    }

    // ── Destructive Beam (bw10-73 Porygon2) ──────────────────────────────────

    @Test
    @DisplayName("Destructive Beam (bw10-73) — heads: discards 1 energy from defending Active")
    void destructiveBeam_heads_discards1EnergyFromDefender() {
        EnergyCard psychic = energy("Psychic Energy");
        defender.setAttachedEnergies(new ArrayList<>(List.of(psychic)));
        applyAfterDamage("bw10-73", "Destructive Beam", "60", seedProducingHeads());
        assertTrue(defender.getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer2().getDiscardPile().contains(psychic));
    }

    @Test
    @DisplayName("Destructive Beam (bw10-73) — tails: defender energy unchanged")
    void destructiveBeam_tails_defenderEnergyUnchanged() {
        EnergyCard psychic = energy("Psychic Energy");
        defender.setAttachedEnergies(new ArrayList<>(List.of(psychic)));
        applyAfterDamage("bw10-73", "Destructive Beam", "60", seedProducingTails());
        assertEquals(1, defender.getAttachedEnergies().size());
        assertTrue(state.getPlayer2().getDiscardPile().isEmpty());
    }

    // ── Knock Off (bw10-50 Machamp) ───────────────────────────────────────────
    // NOTE: Machamp's other printed attack, "Reinforced Lariat" (+40 dmg if
    // this Pokémon has a Pokémon Tool attached), has no registered effect —
    // it needs a new Tool-attachment-conditional-bonus-damage primitive that
    // is out of Batch 02 scope (see EffectRegistryFactory and the Batch 02
    // reconciliation plan). bw10-50 stays BLOCKED until that lands; this test
    // only certifies "Knock Off" against discardRandomOpponentHand.

    @Test
    @DisplayName("Knock Off (bw10-50 Machamp) — discards 1 random card from opponent's hand")
    void knockOff_discardsRandomCardFromOpponentHand() {
        addToHand(state.getPlayer2(), "h1", "h2", "h3");
        applyAfterDamage("bw10-50", "Knock Off", "60", 0L);
        assertEquals(2, state.getPlayer2().getHand().size());
        assertEquals(1, state.getPlayer2().getDiscardPile().size());
    }

    @Test
    @DisplayName("Knock Off (bw10-50) — opponent hand empty: no-op")
    void knockOff_emptyOpponentHand_noOp() {
        applyAfterDamage("bw10-50", "Knock Off", "60", 0L);
        assertTrue(state.getPlayer2().getHand().isEmpty());
        assertTrue(state.getPlayer2().getDiscardPile().isEmpty());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void applyAfterDamage(String cardId, String attackName, String damage, long seed) {
        AttackContext ctx = buildCtx(cardId, attackName, damage, seed);
        registry.forAttack(cardId, attackName).ifPresent(e -> e.applyAfterDamage(ctx));
    }

    private AttackContext buildCtx(String cardId, String attackName, String damage, long seed) {
        state.setRngSeed(seed);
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
        s.setGameId("g10");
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
        card.setHp(120);
        card.setTypes(List.of("Water"));
        card.setSupertype("Pokémon");
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private void addToHand(GameState.PlayerState p, String... ids) {
        for (String id : ids) {
            PokemonCard c = new PokemonCard();
            c.setId(id);
            c.setName(id);
            p.getHand().add(c);
        }
    }

    private EnergyCard energy(String name) {
        EnergyCard e = new EnergyCard();
        e.setId(name.toLowerCase().replace(" ", "-"));
        e.setName(name);
        e.setSupertype("Energy");
        return e;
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

    private int countHeads(long startSeed, int n) {
        long seed = startSeed;
        int heads = 0;
        for (int i = 0; i < n; i++) {
            if (murmur3Flip(seed)) heads++;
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
