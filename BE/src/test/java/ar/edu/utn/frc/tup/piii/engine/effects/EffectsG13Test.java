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
 * Batch 03 contract tests for attack effects.
 * Covers: Cluster A (Poison), B (Paralysis), C (Confusion/Sleep), D (Search/Heal).
 */
class EffectsG13Test {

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
        attacker = pokemon("xy1-attacker", 100);
        defender = pokemon("xy1-defender", 80);
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);
    }

    // ── Cluster A: Poison ────────────────────────────────────────────────────

    @Test
    @DisplayName("Poison Sting (xy1-51) — defender becomes Poisoned")
    void poisonSting_poisonsDefender() {
        attacker = pokemon("xy1-51", 60);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-51", "Poison Sting", "10", "p1", 0L);
        assertTrue(defender.getStatusConditions().isPoisoned());
    }

    @Test
    @DisplayName("Random Peck (xy1-53) — 2 heads: +40 bonus damage")
    void randomPeck_twoHeads_plusForty() {
        attacker = pokemon("xy1-53", 120);
        state.getPlayer1().setActivePokemon(attacker);
        long seed = seedForNHeadsInRow(2);
        AttackContext ctx = buildCtx("xy1-53", "Random Peck", "20+", "p1", seed);
        registry.forAttack("xy1-53", "Random Peck").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(40, ctx.getBonusDamage(), "2 heads → +20 each = +40 bonus");
    }

    @Test
    @DisplayName("Random Peck (xy1-53) — 0 heads: no bonus damage")
    void randomPeck_zeroHeads_noBonus() {
        attacker = pokemon("xy1-53", 120);
        state.getPlayer1().setActivePokemon(attacker);
        long seed = seedForNTailsInRow(2);
        AttackContext ctx = buildCtx("xy1-53", "Random Peck", "20+", "p1", seed);
        registry.forAttack("xy1-53", "Random Peck").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage(), "0 heads → no bonus");
    }

    // ── Cluster B: Paralysis ─────────────────────────────────────────────────

    @Test
    @DisplayName("Glare (xy1-101) — heads: defender Paralyzed")
    void glare_heads_paralyzes() {
        attacker = pokemon("xy1-101", 80);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-101", "Glare", null, "p1", seedProducingHeads());
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Glare (xy1-101) — tails: defender NOT Paralyzed")
    void glare_tails_noParalysis() {
        attacker = pokemon("xy1-101", 80);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-101", "Glare", null, "p1", seedProducingTails());
        assertNull(defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Stun Spore (xy1-16) — heads: Paralyzed")
    void stunSpore_heads_paralyzes() {
        attacker = pokemon("xy1-16", 80);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-16", "Stun Spore", "40", "p1", seedProducingHeads());
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Stun Spore (xy1-16) — tails: NOT Paralyzed")
    void stunSpore_tails_noParalysis() {
        attacker = pokemon("xy1-16", 80);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-16", "Stun Spore", "40", "p1", seedProducingTails());
        assertNull(defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Lick (xy1-40) — heads: Paralyzed")
    void lick_heads_paralyzes() {
        attacker = pokemon("xy1-40", 80);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-40", "Lick", "30", "p1", seedProducingHeads());
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Lick (xy1-40) — tails: NOT Paralyzed")
    void lick_tails_noParalysis() {
        attacker = pokemon("xy1-40", 80);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-40", "Lick", "30", "p1", seedProducingTails());
        assertNull(defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Body Slam (xy1-88) — heads: Paralyzed")
    void bodySlam_heads_paralyzes() {
        attacker = pokemon("xy1-88", 70);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-88", "Body Slam", "20", "p1", seedProducingHeads());
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Body Slam (xy1-88) — tails: NOT Paralyzed")
    void bodySlam_tails_noParalysis() {
        attacker = pokemon("xy1-88", 70);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-88", "Body Slam", "20", "p1", seedProducingTails());
        assertNull(defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Clamp Crush (xy1-32) — heads: Paralyzed AND energy discarded from defender")
    void clampCrush_heads_paralyzeAndDiscard() {
        attacker = pokemon("xy1-32", 100);
        state.getPlayer1().setActivePokemon(attacker);
        EnergyCard energy = energy("Water Energy");
        defender.getAttachedEnergies().add(energy);
        applyAfterDamage("xy1-32", "Clamp Crush", "30", "p1", seedProducingHeads());
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                defender.getStatusConditions().getExclusiveCondition(),
                "heads → Paralyzed");
        assertTrue(defender.getAttachedEnergies().isEmpty(), "energy discarded from defender");
        assertFalse(state.getPlayer2().getDiscardPile().isEmpty(), "energy in opponent's discard");
    }

    @Test
    @DisplayName("Clamp Crush (xy1-32) — tails: no Paralysis, no discard")
    void clampCrush_tails_noEffect() {
        attacker = pokemon("xy1-32", 100);
        state.getPlayer1().setActivePokemon(attacker);
        EnergyCard energy = energy("Water Energy");
        defender.getAttachedEnergies().add(energy);
        applyAfterDamage("xy1-32", "Clamp Crush", "30", "p1", seedProducingTails());
        assertNull(defender.getStatusConditions().getExclusiveCondition(), "tails → no Paralysis");
        assertEquals(1, defender.getAttachedEnergies().size(), "energy not discarded on tails");
    }

    @Test
    @DisplayName("Fake Out (xy1-105) — heads: Paralyzed")
    void fakeOut_heads_paralyzes() {
        attacker = pokemon("xy1-105", 80);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-105", "Fake Out", "30", "p1", seedProducingHeads());
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Fake Out (xy1-105) — tails: NOT Paralyzed")
    void fakeOut_tails_noParalysis() {
        attacker = pokemon("xy1-105", 80);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-105", "Fake Out", "30", "p1", seedProducingTails());
        assertNull(defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Energy Salon (xy1-105) — takes up to 3 different basic energy types from deck")
    void energySalon_takes3DifferentTypes() {
        attacker = pokemon("xy1-105", 80);
        state.getPlayer1().setActivePokemon(attacker);
        GameState.PlayerState p1 = state.getPlayer1();
        p1.getDeck().add(basicEnergy("Grass Energy", "grass-energy"));
        p1.getDeck().add(basicEnergy("Fire Energy", "fire-energy"));
        p1.getDeck().add(basicEnergy("Water Energy", "water-energy"));
        p1.getDeck().add(basicEnergy("Grass Energy", "grass-energy-2")); // 2nd Grass, should not be taken
        int deckSizeBefore = p1.getDeck().size();

        applyAfterDamage("xy1-105", "Energy Salon", null, "p1", 0L);

        assertEquals(3, p1.getHand().size(), "exactly 3 different energy types in hand");
        assertEquals(deckSizeBefore - 3, p1.getDeck().size(), "3 cards removed from deck");
        long distinctTypes = p1.getHand().stream().map(c -> c.getName()).distinct().count();
        assertEquals(3, distinctTypes, "all 3 are different types");
    }

    // ── Cluster C: Confusion and Sleep ───────────────────────────────────────

    @Test
    @DisplayName("Confuse Ray (xy1-56) — defender becomes Confused")
    void confuseRay_confusesDefender() {
        attacker = pokemon("xy1-56", 60);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-56", "Confuse Ray", null, "p1", 0L);
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Dynamic Punch (xy1-67) — heads: +40 damage AND Confused")
    void dynamicPunch_heads_bonusAndConfuse() {
        attacker = pokemon("xy1-67", 140);
        state.getPlayer1().setActivePokemon(attacker);
        AttackContext ctx = buildCtx("xy1-67", "Dynamic Punch", "60+", "p1", seedProducingHeads());
        registry.forAttack("xy1-67", "Dynamic Punch").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(40, ctx.getBonusDamage(), "heads → +40 damage");
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                defender.getStatusConditions().getExclusiveCondition(), "heads → Confused");
    }

    @Test
    @DisplayName("Dynamic Punch (xy1-67) — tails: no bonus, no Confusion")
    void dynamicPunch_tails_noEffect() {
        attacker = pokemon("xy1-67", 140);
        state.getPlayer1().setActivePokemon(attacker);
        AttackContext ctx = buildCtx("xy1-67", "Dynamic Punch", "60+", "p1", seedProducingTails());
        registry.forAttack("xy1-67", "Dynamic Punch").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
        assertNull(defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Wake-Up Slap (xy1-67) — defender has special condition: +60 AND conditions cleared")
    void wakeUpSlap_specialCondition_bonusAndClear() {
        attacker = pokemon("xy1-67", 140);
        state.getPlayer1().setActivePokemon(attacker);
        defender.getStatusConditions().applyExclusive(ExclusiveStatusCondition.ASLEEP, 1);
        AttackContext ctx = buildCtx("xy1-67", "Wake-Up Slap", "30+", "p1", 0L);
        registry.forAttack("xy1-67", "Wake-Up Slap").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(60, ctx.getBonusDamage(), "special condition → +60 bonus");
        assertFalse(defender.getStatusConditions().hasAnyCondition(), "conditions cleared after hit");
    }

    @Test
    @DisplayName("Wake-Up Slap (xy1-67) — defender has no condition: no bonus")
    void wakeUpSlap_noCondition_noBonus() {
        attacker = pokemon("xy1-67", 140);
        state.getPlayer1().setActivePokemon(attacker);
        AttackContext ctx = buildCtx("xy1-67", "Wake-Up Slap", "30+", "p1", 0L);
        registry.forAttack("xy1-67", "Wake-Up Slap").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage(), "no condition → no bonus");
    }

    @Test
    @DisplayName("Distortion Beam (xy1-76) — heads: defender Asleep")
    void distortionBeam_heads_asleep() {
        attacker = pokemon("xy1-76", 100);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-76", "Distortion Beam", "30", "p1", seedProducingHeads());
        assertEquals(ExclusiveStatusCondition.ASLEEP,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Distortion Beam (xy1-76) — tails: defender Confused")
    void distortionBeam_tails_confused() {
        attacker = pokemon("xy1-76", 100);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-76", "Distortion Beam", "30", "p1", seedProducingTails());
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Mental Trash (xy1-76) — 4 tails: opponent discards 4 hand cards")
    void mentalTrash_allTails_discard4() {
        attacker = pokemon("xy1-76", 100);
        state.getPlayer1().setActivePokemon(attacker);
        // Fill opponent hand with 4 cards
        for (int i = 0; i < 4; i++) {
            state.getPlayer2().getHand().add(basicEnergy("Grass Energy", "g-" + i));
        }
        long seed = seedForNTailsInRow(4);
        applyAfterDamage("xy1-76", "Mental Trash", null, "p1", seed);
        assertEquals(0, state.getPlayer2().getHand().size(), "all 4 discarded on 4 tails");
        assertEquals(4, state.getPlayer2().getDiscardPile().size());
    }

    @Test
    @DisplayName("Mental Trash (xy1-76) — 4 heads: opponent discards nothing")
    void mentalTrash_allHeads_noDiscard() {
        attacker = pokemon("xy1-76", 100);
        state.getPlayer1().setActivePokemon(attacker);
        for (int i = 0; i < 4; i++) {
            state.getPlayer2().getHand().add(basicEnergy("Grass Energy", "g-" + i));
        }
        long seed = seedForNHeadsInRow(4);
        applyAfterDamage("xy1-76", "Mental Trash", null, "p1", seed);
        assertEquals(4, state.getPlayer2().getHand().size(), "0 tails → nothing discarded");
    }

    @Test
    @DisplayName("Metal Sound (xy1-82) — defender becomes Confused")
    void metalSound_confusesDefender() {
        attacker = pokemon("xy1-82", 90);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-82", "Metal Sound", null, "p1", 0L);
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Metal Wallop (xy1-82) — sets nextTurnAttackBoost +40 on attacker")
    void metalWallop_setsBoostForNextTurn() {
        attacker = pokemon("xy1-82", 90);
        state.getPlayer1().setActivePokemon(attacker);
        applyAfterDamage("xy1-82", "Metal Wallop", "40", "p1", 0L);
        assertEquals(40, attacker.getNextTurnAttackBoost(),
                "Metal Wallop sets +40 boost for attacker's next turn");
    }

    @Test
    @DisplayName("Double Headbutt (xy1-107) — 2 heads: base damage overridden to 60")
    void doubleHeadbutt_twoHeads_sixty() {
        attacker = pokemon("xy1-107", 100);
        state.getPlayer1().setActivePokemon(attacker);
        long seed = seedForNHeadsInRow(2);
        AttackContext ctx = buildCtx("xy1-107", "Double Headbutt", "30x", "p1", seed);
        registry.forAttack("xy1-107", "Double Headbutt").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(60, ctx.getBaseDamageOverride(), "2 heads → 30×2 = 60");
    }

    @Test
    @DisplayName("Double Headbutt (xy1-107) — 0 heads: base damage overridden to 0")
    void doubleHeadbutt_zeroHeads_zero() {
        attacker = pokemon("xy1-107", 100);
        state.getPlayer1().setActivePokemon(attacker);
        long seed = seedForNTailsInRow(2);
        AttackContext ctx = buildCtx("xy1-107", "Double Headbutt", "30x", "p1", seed);
        registry.forAttack("xy1-107", "Double Headbutt").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBaseDamageOverride(), "0 heads → 0 damage");
    }

    @Test
    @DisplayName("Hypno Headbutt (xy1-107) — applies +30 bonus and attacker goes Asleep")
    void hypnoHeadbutt_appliesBoostAndSelfSleep() {
        attacker = pokemon("xy1-107", 100);
        state.getPlayer1().setActivePokemon(attacker);
        // modifier step: +30 bonus + self-sleep
        AttackContext ctx = buildCtx("xy1-107", "Hypno Headbutt", "60+", "p1", 0L);
        registry.forAttack("xy1-107", "Hypno Headbutt").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(30, ctx.getBonusDamage(), "Hypno Headbutt adds +30 bonus");
        assertEquals(ExclusiveStatusCondition.ASLEEP,
                attacker.getStatusConditions().getExclusiveCondition(),
                "attacker becomes Asleep (self-sleep; simplified: opt-out not supported)");
    }

    // ── Cluster D: Search/Heal Attacks ───────────────────────────────────────

    @Test
    @DisplayName("Pheromotion (xy1-9) — Grass Pokémon move from deck to hand (up to 4)")
    void pheromotion_movesGrassPokemonToHand() {
        attacker = pokemon("xy1-9", 70);
        state.getPlayer1().setActivePokemon(attacker);
        GameState.PlayerState p1 = state.getPlayer1();
        PokemonCard grass1 = grassPokemon("xy1-G1", "Caterpie");
        PokemonCard grass2 = grassPokemon("xy1-G2", "Metapod");
        PokemonCard fire = firePokemon("xy1-F1", "Charmander");
        p1.getDeck().addAll(List.of(grass1, grass2, fire));

        applyAfterDamage("xy1-9", "Pheromotion", null, "p1", 0L);

        assertEquals(2, p1.getHand().size(), "2 Grass Pokémon moved to hand");
        assertEquals(1, p1.getDeck().size(), "non-Grass Pokémon stays in deck");
        assertTrue(p1.getDeck().contains(fire), "fire Pokémon remains in deck");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void applyAfterDamage(String cardId, String attackName, String damage,
                                   String playerId, long seed) {
        AttackContext ctx = buildCtx(cardId, attackName, damage, playerId, seed);
        registry.forAttack(cardId, attackName).ifPresent(e -> e.applyAfterDamage(ctx));
    }

    private AttackContext buildCtx(String cardId, String attackName, String damage,
                                    String playerId, long seed) {
        state.setRngSeed(seed);
        AttackContext ctx = new AttackContext(state, playerId, 0, events::add,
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
        s.setGameId("g13");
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

    private EnergyCard energy(String name) {
        EnergyCard e = new EnergyCard();
        e.setId(name.toLowerCase().replace(" ", "-"));
        e.setName(name);
        e.setSupertype("Energy");
        return e;
    }

    private EnergyCard basicEnergy(String name, String id) {
        EnergyCard e = new EnergyCard();
        e.setId(id);
        e.setName(name);
        e.setSupertype("Energy");
        return e;
    }

    private PokemonCard grassPokemon(String id, String name) {
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName(name);
        card.setHp(60);
        card.setTypes(List.of("Grass"));
        card.setSupertype("Pokémon");
        return card;
    }

    private PokemonCard firePokemon(String id, String name) {
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName(name);
        card.setHp(60);
        card.setTypes(List.of("Fire"));
        card.setSupertype("Pokémon");
        return card;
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

    /** Returns a seed that produces {@code n} consecutive heads. */
    private long seedForNHeadsInRow(int n) {
        outer: for (long s = 0L; s < 1_000_000L; s++) {
            long seed = s;
            for (int i = 0; i < n; i++) {
                if (!murmur3Flip(seed)) continue outer;
                seed++;
            }
            return s;
        }
        throw new IllegalStateException("No seed for " + n + " consecutive heads");
    }

    /** Returns a seed that produces {@code n} consecutive tails. */
    private long seedForNTailsInRow(int n) {
        outer: for (long s = 0L; s < 1_000_000L; s++) {
            long seed = s;
            for (int i = 0; i < n; i++) {
                if (murmur3Flip(seed)) continue outer;
                seed++;
            }
            return s;
        }
        throw new IllegalStateException("No seed for " + n + " consecutive tails");
    }
}
