package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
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
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for G19 effects: Batch 12 Cluster A — bw10/xy1 closure (reuse + minor primitives).
 */
class EffectsG19Test {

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
        attacker = pokemon("g19-attacker", "p1");
        defender = pokemon("g19-defender", "p2");
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);
    }

    // ── bw10-48 Machoke: Last-Chance Chop ────────────────────────────────────

    @Test
    @DisplayName("Last-Chance Chop (bw10-48) — remaining HP exactly 10: +70 bonus")
    void lastChanceChop_hp10_bonus70() {
        ((PokemonCard) attacker.getCard()).setHp(90);
        attacker.setDamageCounters(8); // 90 - 80 = 10
        AttackContext ctx = modifyDamage("bw10-48", "Last-Chance Chop", "20+");
        assertEquals(70, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Last-Chance Chop (bw10-48) — remaining HP 20: no bonus")
    void lastChanceChop_hp20_noBonus() {
        ((PokemonCard) attacker.getCard()).setHp(90);
        attacker.setDamageCounters(7); // 90 - 70 = 20
        AttackContext ctx = modifyDamage("bw10-48", "Last-Chance Chop", "20+");
        assertEquals(0, ctx.getBonusDamage());
    }

    // ── bw10-51 Throh: Freestyle Strike / Shoulder Throw ─────────────────────

    @Test
    @DisplayName("Freestyle Strike (bw10-51) — 2 heads: 60 damage")
    void freestyleStrike_2heads_60() {
        state.setRngSeed(seedForNConsecutiveHeads(2));
        AttackContext ctx = modifyDamage("bw10-51", "Freestyle Strike", "30×");
        assertEquals(60, ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Freestyle Strike (bw10-51) — 0 heads: 0 damage")
    void freestyleStrike_0heads_0() {
        state.setRngSeed(seedForZeroHeadsIn(2));
        AttackContext ctx = modifyDamage("bw10-51", "Freestyle Strike", "30×");
        assertEquals(0, ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Shoulder Throw (bw10-51) — defender retreat cost 2: 80-40 = 40")
    void shoulderThrow_retreat2_40() {
        ((PokemonCard) defender.getCard()).setRetreatCost(List.of("Colorless", "Colorless"));
        AttackContext ctx = modifyDamage("bw10-51", "Shoulder Throw", "80-");
        assertEquals(40, ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Shoulder Throw (bw10-51) — no retreat cost: full 80")
    void shoulderThrow_retreat0_80() {
        ((PokemonCard) defender.getCard()).setRetreatCost(List.of());
        AttackContext ctx = modifyDamage("bw10-51", "Shoulder Throw", "80-");
        assertEquals(80, ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Shoulder Throw (bw10-51) — retreat cost 5: floors at 0")
    void shoulderThrow_retreat5_floorsAt0() {
        ((PokemonCard) defender.getCard()).setRetreatCost(
                List.of("Colorless", "Colorless", "Colorless", "Colorless", "Colorless"));
        AttackContext ctx = modifyDamage("bw10-51", "Shoulder Throw", "80-");
        assertEquals(0, ctx.getBaseDamageOverride());
    }

    // ── bw10-54 Archeops: Acrobatics / Swift Dive ────────────────────────────

    @Test
    @DisplayName("Acrobatics (bw10-54) — 2 heads: +40 bonus")
    void acrobatics_2heads_bonus40() {
        state.setRngSeed(seedForNConsecutiveHeads(2));
        AttackContext ctx = modifyDamage("bw10-54", "Acrobatics", "20+");
        assertEquals(40, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Swift Dive (bw10-54) — remaining HP 50: base becomes 50")
    void swiftDive_hp50_base50() {
        ((PokemonCard) attacker.getCard()).setHp(120);
        attacker.setDamageCounters(7); // 120 - 70 = 50
        AttackContext ctx = modifyDamage("bw10-54", "Swift Dive", "100");
        assertEquals(50, ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Swift Dive (bw10-54) — remaining HP 60: base unchanged")
    void swiftDive_hp60_noOverride() {
        ((PokemonCard) attacker.getCard()).setHp(120);
        attacker.setDamageCounters(6); // 120 - 60 = 60
        AttackContext ctx = modifyDamage("bw10-54", "Swift Dive", "100");
        assertNull(ctx.getBaseDamageOverride());
    }

    // ── bw10-70 Druddigon: Big Swing / Shred ─────────────────────────────────

    @Test
    @DisplayName("Big Swing (bw10-70) — both heads: damage stands")
    void bigSwing_allHeads_noOverride() {
        state.setRngSeed(seedForNConsecutiveHeads(2));
        AttackContext ctx = modifyDamage("bw10-70", "Big Swing", "40");
        assertNull(ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Big Swing (bw10-70) — any tails: does nothing (0)")
    void bigSwing_anyTails_zero() {
        state.setRngSeed(seedForZeroHeadsIn(2));
        AttackContext ctx = modifyDamage("bw10-70", "Big Swing", "40");
        assertEquals(0, ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Shred (bw10-70) — sets piercing flag")
    void shred_setsPiercing() {
        AttackContext ctx = modifyDamage("bw10-70", "Shred", "60");
        assertTrue(ctx.isPiercing());
    }

    // ── bw10-46 Golurk: Iron Fist of Justice / Shadow Punch ──────────────────

    @Test
    @DisplayName("Iron Fist of Justice (bw10-46) — own Team Plasma in play: does nothing")
    void ironFist_ownPlasma_zero() {
        PokemonInPlay plasma = pokemon("plasma-bench", "p1");
        ((PokemonCard) plasma.getCard()).setSubtypes(List.of("Basic", "Team Plasma"));
        state.getPlayer1().getBench().add(plasma);
        AttackContext ctx = modifyDamage("bw10-46", "Iron Fist of Justice", "60");
        assertEquals(0, ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Iron Fist of Justice (bw10-46) — no Team Plasma: damage stands")
    void ironFist_noPlasma_noOverride() {
        AttackContext ctx = modifyDamage("bw10-46", "Iron Fist of Justice", "60");
        assertNull(ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Shadow Punch (bw10-46) — sets ignoreResistance")
    void shadowPunch_ignoresResistance() {
        AttackContext ctx = modifyDamage("bw10-46", "Shadow Punch", "80");
        assertTrue(ctx.isIgnoreResistance());
    }

    // ── bw10-69 Haxorus: Dragonaxe / Strike of the Champion ──────────────────

    @Test
    @DisplayName("Dragonaxe (bw10-69) — 2 Metal Energy: 80 damage")
    void dragonaxe_2metal_80() {
        attacker.getAttachedEnergies().add(energy("Metal Energy", EnergyType.BASIC_METAL));
        attacker.getAttachedEnergies().add(energy("Metal Energy", EnergyType.BASIC_METAL));
        attacker.getAttachedEnergies().add(energy("Fire Energy", EnergyType.BASIC_FIRE));
        AttackContext ctx = modifyDamage("bw10-69", "Dragonaxe", "40×");
        assertEquals(80, ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Strike of the Champion (bw10-69) — Team Plasma defender: counters = hp/10")
    void strikeOfChampion_plasmaDefender_ko() {
        ((PokemonCard) defender.getCard()).setSubtypes(List.of("Basic", "Team Plasma"));
        applyAfterDamage("bw10-69", "Strike of the Champion", "0", 0L);
        assertEquals(10, defender.getDamageCounters()); // hp 100 → 10 counters
    }

    @Test
    @DisplayName("Strike of the Champion (bw10-69) — non-Plasma defender: nothing")
    void strikeOfChampion_nonPlasma_noOp() {
        applyAfterDamage("bw10-69", "Strike of the Champion", "0", 0L);
        assertEquals(0, defender.getDamageCounters());
    }

    // ── bw10-67 Axew: Strong Bond ────────────────────────────────────────────

    @Test
    @DisplayName("Strong Bond (bw10-67) — Iris in deck: moved to hand")
    void strongBond_irisInDeck_toHand() {
        TrainerCard iris = supporter("Iris");
        TrainerCard other = supporter("Professor Sycamore");
        state.getPlayer1().getDeck().addAll(List.of(other, iris));
        applyAfterDamage("bw10-67", "Strong Bond", "0", 0L);
        assertTrue(state.getPlayer1().getHand().contains(iris));
        assertFalse(state.getPlayer1().getHand().contains(other));
    }

    @Test
    @DisplayName("Strong Bond (bw10-67) — no Iris in deck: no-op")
    void strongBond_noIris_noOp() {
        state.getPlayer1().getDeck().add(supporter("Shauna"));
        applyAfterDamage("bw10-67", "Strong Bond", "0", 0L);
        assertTrue(state.getPlayer1().getHand().isEmpty());
    }

    // ── bw10-42 Solosis: Hide ────────────────────────────────────────────────

    @Test
    @DisplayName("Hide (bw10-42) — heads: prevents all incoming damage next turn")
    void hide_heads_setsPreventFlag() {
        applyAfterDamage("bw10-42", "Hide", "0", seedProducingHeads());
        assertTrue(attacker.isPreventAllIncomingDamageNextTurn());
    }

    @Test
    @DisplayName("Hide (bw10-42) — tails: flag not set")
    void hide_tails_noFlag() {
        applyAfterDamage("bw10-42", "Hide", "0", seedProducingTails());
        assertFalse(attacker.isPreventAllIncomingDamageNextTurn());
    }

    // ── xy1-57 Gourgeist: Spirit Scream ──────────────────────────────────────

    @Test
    @DisplayName("Spirit Scream (xy1-57) — both Actives left at 10 HP remaining")
    void spiritScream_bothActivesAt10Hp() {
        applyAfterDamage("xy1-57", "Spirit Scream", "0", 0L);
        assertEquals(9, attacker.getDamageCounters()); // hp 100 → 9 counters = 10 HP left
        assertEquals(9, defender.getDamageCounters());
    }

    @Test
    @DisplayName("Spirit Scream (xy1-57) — counters never removed if already below 10 HP")
    void spiritScream_doesNotHeal() {
        defender.setDamageCounters(10);
        applyAfterDamage("xy1-57", "Spirit Scream", "0", 0L);
        assertEquals(10, defender.getDamageCounters());
        assertEquals(9, attacker.getDamageCounters());
    }

    // ── bw10-13 Volcarona: Solar Transporter / Leech Life ────────────────────

    @Test
    @DisplayName("Solar Transporter (bw10-13) — top 5: Plasma cards to hand, rest discarded")
    void solarTransporter_takesPlasmaCards() {
        PokemonCard plasmaMon = new PokemonCard();
        plasmaMon.setId("bw10-8");
        plasmaMon.setName("Accelgor");
        plasmaMon.setSupertype("Pokémon");
        plasmaMon.setSubtypes(List.of("Stage 1", "Team Plasma"));
        EnergyCard normal = energy("Water Energy", EnergyType.BASIC_WATER);
        state.getPlayer1().getDeck().addAll(List.of(plasmaMon, normal));

        applyAfterDamage("bw10-13", "Solar Transporter", "0", 0L);

        assertTrue(state.getPlayer1().getHand().contains(plasmaMon));
        assertTrue(state.getPlayer1().getDiscardPile().contains(normal));
        assertTrue(state.getPlayer1().getDeck().isEmpty());
    }

    @Test
    @DisplayName("Leech Life (bw10-13) — heals attacker by the damage dealt")
    void leechLife_healsDamageDealt() {
        attacker.setDamageCounters(6);
        AttackContext ctx = buildCtx("bw10-13", "Leech Life", "50");
        ctx.setFinalDamage(50);
        registry.forAttack("bw10-13", "Leech Life").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(1, attacker.getDamageCounters()); // 6 - 5 = 1
    }

    // ── bw10-24 Relicanth: Fossil Hunt ───────────────────────────────────────

    @Test
    @DisplayName("Fossil Hunt (bw10-24) — moves 2 Fossil items from discard to hand")
    void fossilHunt_moves2Fossils() {
        TrainerCard f1 = item("Cover Fossil");
        TrainerCard f2 = item("Plume Fossil");
        TrainerCard notFossil = item("Potion");
        state.getPlayer1().getDiscardPile().addAll(List.of(notFossil, f1, f2));

        applyAfterDamage("bw10-24", "Fossil Hunt", "0", 0L);

        assertTrue(state.getPlayer1().getHand().containsAll(List.of(f1, f2)));
        assertFalse(state.getPlayer1().getHand().contains(notFossil));
    }

    // ── bw10-22 Glalie: Reflect Energy ───────────────────────────────────────

    @Test
    @DisplayName("Reflect Energy (bw10-22) — moves a Water Energy to the chosen bench Pokémon")
    void reflectEnergy_movesWaterToBench() {
        EnergyCard water = energy("Water Energy", EnergyType.BASIC_WATER);
        attacker.getAttachedEnergies().add(water);
        PokemonInPlay bench0 = pokemon("bench0", "p1");
        state.getPlayer1().getBench().add(bench0);

        AttackContext ctx = buildCtx("bw10-22", "Reflect Energy", "60");
        ctx.setAttackTargetBenchIndex(0);
        registry.forAttack("bw10-22", "Reflect Energy").ifPresent(e -> e.applyAfterDamage(ctx));

        assertTrue(bench0.getAttachedEnergies().contains(water));
        assertTrue(attacker.getAttachedEnergies().isEmpty());
    }

    // ── xy1-38 Simipour: Recycle ─────────────────────────────────────────────

    @Test
    @DisplayName("Recycle (xy1-38) — sets pending decision over all discard cards")
    void recycle_setsPendingDecision() {
        state.getPlayer1().getDiscardPile().add(item("Potion"));
        applyAfterDamage("xy1-38", "Recycle", "0", 0L);
        assertNotNull(state.getPendingDecision());
        assertEquals("REVIVE_POKEMON", state.getPendingDecision().getType());
        assertTrue(state.getPendingDecision().getRevealedOptions().contains("potion"));
    }

    @Test
    @DisplayName("Recycle (xy1-38) — empty discard: no pending decision")
    void recycle_emptyDiscard_noOp() {
        applyAfterDamage("xy1-38", "Recycle", "0", 0L);
        assertNull(state.getPendingDecision());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private AttackContext modifyDamage(String cardId, String attackName, String damage) {
        AttackContext ctx = buildCtx(cardId, attackName, damage);
        registry.forAttack(cardId, attackName).ifPresent(e -> e.modifyDamage(ctx));
        return ctx;
    }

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
        s.setGameId("g19");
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

    private EnergyCard energy(String name, EnergyType type) {
        EnergyCard e = new EnergyCard();
        e.setId(name.toLowerCase().replace(" ", "-") + "-" + type.name());
        e.setName(name);
        e.setSupertype("Energy");
        e.setEnergyType(type);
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

    private TrainerCard supporter(String name) {
        TrainerCard t = new TrainerCard();
        t.setId(name.toLowerCase().replace(" ", "-"));
        t.setName(name);
        t.setSupertype("Trainer");
        t.setTrainerType(TrainerType.SUPPORTER);
        return t;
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

    private long seedForNConsecutiveHeads(int n) {
        outer:
        for (long s = 0L; s < 1_000_000L; s++) {
            for (int i = 0; i < n; i++) {
                if (!murmur3Flip(s + i)) continue outer;
            }
            return s;
        }
        throw new IllegalStateException("No " + n + "-heads seed found");
    }

    private long seedForZeroHeadsIn(int n) {
        outer:
        for (long s = 0L; s < 1_000_000L; s++) {
            for (int i = 0; i < n; i++) {
                if (murmur3Flip(s + i)) continue outer;
            }
            return s;
        }
        throw new IllegalStateException("No zero-heads-in-" + n + " seed found");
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
