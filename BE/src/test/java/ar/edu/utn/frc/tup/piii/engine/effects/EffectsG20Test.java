package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;

/**
 * Merged G20 Test suite combining Cluster A and interactive selection / structural tests.
 */
class EffectsG20Test {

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
        statusMgr = new StatusEffectManager(flipper, registry);
        events = new ArrayList<>();
        state = buildState();
        attacker = pokemon("g20-attacker", "p1");
        defender = pokemon("g20-defender", "p2");
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);
    }

    // ── Registration smoke ────────────────────────────────────────────────────

    @Test
    @DisplayName("batch13_clusterA_registrationSmoke — all cluster A card IDs are registered")
    void batch13_clusterA_registrationSmoke() {
        assertTrue(registry.forPassive("sv3pt5-9").isPresent(),                  "sv3pt5-9 Solid Shell");
        assertTrue(registry.forAttack("sv3pt5-9", "Twin Cannons").isPresent(),   "sv3pt5-9 Twin Cannons");
        assertTrue(registry.forAttack("sv3pt5-80", "Big Yawn").isPresent(),      "sv3pt5-80 Big Yawn");
        assertTrue(registry.forAttack("sv3pt5-80", "Laid-Back Tackle").isPresent(), "sv3pt5-80 Laid-Back Tackle");
        assertTrue(registry.forAttack("sv3pt5-87", "Dual Splash").isPresent(),   "sv3pt5-87 Dual Splash");
        assertTrue(registry.forAttack("sv3pt5-111", "Push Down").isPresent(),    "sv3pt5-111 Push Down");
    }

    // ── Blastoise ex sv3pt5-9: Solid Shell ───────────────────────────────────

    @Test
    @DisplayName("Solid Shell: Blastoise ex takes 30 less damage after W/R")
    void solidShell_reduces30() {
        PassiveEffect effect = registry.forPassive("sv3pt5-9").orElseThrow();
        AttackContext ctx = buildCtx("atk", "Attacker", "p1", "sv3pt5-9", "Blastoise ex", "p2");
        assertEquals(70, effect.modifyIncomingDamage(100, ctx));
    }

    @Test
    @DisplayName("Solid Shell: reduction floors at 0 — never heals")
    void solidShell_floorsAtZero() {
        PassiveEffect effect = registry.forPassive("sv3pt5-9").orElseThrow();
        AttackContext ctx = buildCtx("atk", "Attacker", "p1", "sv3pt5-9", "Blastoise ex", "p2");
        assertEquals(0, effect.modifyIncomingDamage(20, ctx));
        assertEquals(0, effect.modifyIncomingDamage(0, ctx));
    }

    // ── Blastoise ex sv3pt5-9: Twin Cannons ──────────────────────────────────

    @Test
    @DisplayName("Twin Cannons: discards 2 Basic Water from hand — 280 damage")
    void twinCannons_twoWaters_280() {
        AttackContext ctx = buildCtx("sv3pt5-9", "Blastoise ex", "p1", "def", "Pikachu", "p2");
        EnergyCard w1 = basicEnergyCard("Water Energy", EnergyType.BASIC_WATER);
        EnergyCard w2 = basicEnergyCard("Water Energy", EnergyType.BASIC_WATER);
        EnergyCard w3 = basicEnergyCard("Water Energy", EnergyType.BASIC_WATER);
        state.getPlayer1().getHand().addAll(List.of(w1, w2, w3));

        registry.forAttack("sv3pt5-9", "Twin Cannons").orElseThrow().modifyDamage(ctx);

        assertEquals(280, ctx.getBaseDamageOverride(), "140 × 2 discarded");
        assertEquals(1, state.getPlayer1().getHand().size(), "third Water stays in hand (max 2)");
        assertEquals(2, state.getPlayer1().getDiscardPile().size(), "2 Waters discarded");
    }

    @Test
    @DisplayName("Twin Cannons: one Basic Water in hand — 140 damage")
    void twinCannons_oneWater_140() {
        AttackContext ctx = buildCtx("sv3pt5-9", "Blastoise ex", "p1", "def", "Pikachu", "p2");
        state.getPlayer1().getHand().add(basicEnergyCard("Water Energy", EnergyType.BASIC_WATER));

        registry.forAttack("sv3pt5-9", "Twin Cannons").orElseThrow().modifyDamage(ctx);

        assertEquals(140, ctx.getBaseDamageOverride());
        assertTrue(state.getPlayer1().getHand().isEmpty());
    }

    @Test
    @DisplayName("Twin Cannons: no Basic Water in hand — 0 damage")
    void twinCannons_noWater_zero() {
        AttackContext ctx = buildCtx("sv3pt5-9", "Blastoise ex", "p1", "def", "Pikachu", "p2");
        state.getPlayer1().getHand().add(basicEnergyCard("Fire Energy", EnergyType.BASIC_FIRE));

        registry.forAttack("sv3pt5-9", "Twin Cannons").orElseThrow().modifyDamage(ctx);

        assertEquals(0, ctx.getBaseDamageOverride(), "no qualifying card discarded");
        assertEquals(1, state.getPlayer1().getHand().size(), "Fire Energy untouched");
    }

    @Test
    @DisplayName("Twin Cannons: Special Energy with Water in its name does not qualify")
    void twinCannons_ignoresSpecialEnergy() {
        AttackContext ctx = buildCtx("sv3pt5-9", "Blastoise ex", "p1", "def", "Pikachu", "p2");
        EnergyCard special = basicEnergyCard("Wash Water Energy", EnergyType.BASIC_WATER);
        special.setSubtypes(List.of("Special"));
        state.getPlayer1().getHand().add(special);

        registry.forAttack("sv3pt5-9", "Twin Cannons").orElseThrow().modifyDamage(ctx);

        assertEquals(0, ctx.getBaseDamageOverride());
        assertEquals(1, state.getPlayer1().getHand().size(), "Special Energy stays in hand");
    }

    // ── Slowbro sv3pt5-80: Big Yawn / Laid-Back Tackle ───────────────────────

    @Test
    @DisplayName("Big Yawn: both Active Pokémon are now Asleep")
    void bigYawn_sleepsBothActives() {
        AttackContext ctx = buildCtx("sv3pt5-80", "Slowbro", "p1", "def", "Magmar", "p2");

        registry.forAttack("sv3pt5-80", "Big Yawn").orElseThrow().applyAfterDamage(ctx);

        assertEquals(ExclusiveStatusCondition.ASLEEP,
                ctx.getDefender().getStatusConditions().getExclusiveCondition(), "defender asleep");
        assertEquals(ExclusiveStatusCondition.ASLEEP,
                ctx.getAttacker().getStatusConditions().getExclusiveCondition(), "attacker asleep");
    }

    @Test
    @DisplayName("Laid-Back Tackle: does nothing if Slowbro evolved this turn")
    void laidBackTackle_evolvedThisTurn_doesNothing() {
        AttackContext ctx = buildCtx("sv3pt5-80", "Slowbro", "p1", "def", "Magmar", "p2");
        ctx.getAttacker().setTurnsInPlay(0);

        registry.forAttack("sv3pt5-80", "Laid-Back Tackle").orElseThrow().modifyDamage(ctx);

        assertEquals(0, ctx.getBaseDamageOverride(), "attack does nothing");
    }

    @Test
    @DisplayName("Laid-Back Tackle: full damage when Slowbro did not evolve this turn")
    void laidBackTackle_notEvolvedThisTurn_fullDamage() {
        AttackContext ctx = buildCtx("sv3pt5-80", "Slowbro", "p1", "def", "Magmar", "p2");
        ctx.getAttacker().setTurnsInPlay(1);

        registry.forAttack("sv3pt5-80", "Laid-Back Tackle").orElseThrow().modifyDamage(ctx);

        assertNull(ctx.getBaseDamageOverride(), "printed damage applies unchanged");
    }

    // ── Dewgong sv3pt5-87: Dual Splash ───────────────────────────────────────

    @Test
    @DisplayName("Dual Splash: 50 damage to each of two opponent Bench targets")
    void dualSplash_hitsTwoBenchTargets() {
        AttackContext ctx = buildCtx("sv3pt5-87", "Dewgong", "p1", "def", "Magmar", "p2");
        PokemonInPlay b0 = pip(pokemonCard("b0", "Bench Zero"));
        PokemonInPlay b1 = pip(pokemonCard("b1", "Bench One"));
        state.getPlayer2().getBench().addAll(List.of(b0, b1));
        ctx.setAttackTargetBenchIndex(0);
        ctx.setAttackSecondTargetBenchIndex(1);

        registry.forAttack("sv3pt5-87", "Dual Splash").orElseThrow().applyAfterDamage(ctx);

        assertEquals(5, b0.getDamageCounters(), "50 damage = 5 counters, no W/R");
        assertEquals(5, b1.getDamageCounters(), "50 damage = 5 counters, no W/R");
        assertEquals(0, ctx.getDefender().getDamageCounters(), "Active untouched by the spread");
    }

    @Test
    @DisplayName("Dual Splash: missing target index is a rule violation")
    void dualSplash_withoutTarget_throws() {
        AttackContext ctx = buildCtx("sv3pt5-87", "Dewgong", "p1", "def", "Magmar", "p2");

        assertThrows(RuleViolationException.class, () ->
                registry.forAttack("sv3pt5-87", "Dual Splash").orElseThrow().applyAfterDamage(ctx));
    }

    // ── Rhyhorn sv3pt5-111: Push Down ────────────────────────────────────────

    @Test
    @DisplayName("Push Down: switches the opponent's Active with the chosen Bench Pokémon")
    void pushDown_switchesOpponentActive() {
        AttackContext ctx = buildCtx("sv3pt5-111", "Rhyhorn", "p1", "def", "Magmar", "p2");
        PokemonInPlay oldActive = state.getPlayer2().getActivePokemon();
        PokemonInPlay benched = pip(pokemonCard("b0", "Bench Zero"));
        state.getPlayer2().getBench().add(benched);
        ctx.setAttackTargetBenchIndex(0);

        registry.forAttack("sv3pt5-111", "Push Down").orElseThrow().applyAfterDamage(ctx);

        assertSame(benched, state.getPlayer2().getActivePokemon(), "bench target promoted");
        assertTrue(state.getPlayer2().getBench().contains(oldActive), "old Active benched");
    }

    @Test
    @DisplayName("Push Down: empty opponent Bench is a rule violation")
    void pushDown_emptyBench_throws() {
        AttackContext ctx = buildCtx("sv3pt5-111", "Rhyhorn", "p1", "def", "Magmar", "p2");
        ctx.setAttackTargetBenchIndex(0);

        assertThrows(RuleViolationException.class, () ->
                registry.forAttack("sv3pt5-111", "Push Down").orElseThrow().applyAfterDamage(ctx));
    }

    // ── xy1-11 Simisage: Torment ─────────────────────────────────────────────

    @Test
    @DisplayName("Torment (xy1-11) — chosen defender attack is forbidden on the opponent's next turn")
    void torment_blocksChosenAttack() {
        ((PokemonCard) defender.getCard()).setAttacks(List.of(
                new Attack("Bite", "20", List.of(), ""),
                new Attack("Hyper Beam", "50", List.of(), "")));
        AttackContext ctx = buildCtx("xy1-11", "Torment", "20");
        ctx.setSelectedCardIds(List.of("Hyper Beam"));
        registry.forAttack("xy1-11", "Torment").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals("Hyper Beam", defender.getForbiddenAttackNextTurn());
        assertEquals(state.getTurn(), defender.getForbiddenAttackSetTurn());
    }

    @Test
    @DisplayName("Torment (xy1-11) — naming an attack the defender doesn't have throws")
    void torment_invalidAttackName_throws() {
        ((PokemonCard) defender.getCard()).setAttacks(List.of(new Attack("Bite", "20", List.of(), "")));
        AttackContext ctx = buildCtx("xy1-11", "Torment", "20");
        ctx.setSelectedCardIds(List.of("Solar Beam"));
        assertThrows(RuleViolationException.class, () ->
                registry.forAttack("xy1-11", "Torment").ifPresent(e -> e.applyAfterDamage(ctx)));
    }

    @Test
    @DisplayName("Torment (xy1-11) — missing selection throws")
    void torment_missingSelection_throws() {
        AttackContext ctx = buildCtx("xy1-11", "Torment", "20");
        assertThrows(RuleViolationException.class, () ->
                registry.forAttack("xy1-11", "Torment").ifPresent(e -> e.applyAfterDamage(ctx)));
    }

    @Test
    @DisplayName("Torment (xy1-11) is registered, Combustion Blast/Wild Blaze registered under xy1-11-ex")
    void torment_and_charizard_ex_registered() {
        assertTrue(registry.forAttack("xy1-11", "Torment").isPresent());
        assertTrue(registry.forAttack("xy1-11-ex", "Combustion Blast").isPresent());
        assertTrue(registry.forAttack("xy1-11-ex", "Wild Blaze").isPresent());
    }

    // ── xy1-17 Vivillon: Conversion Powder / Colorful Wind ──────────────────

    @Test
    @DisplayName("Conversion Powder (xy1-17) — choosing Asleep puts the defender to sleep")
    void conversionPowder_asleep() {
        AttackContext ctx = buildCtx("xy1-17", "Conversion Powder", "0");
        ctx.setSelectedCardIds(List.of("Asleep"));
        registry.forAttack("xy1-17", "Conversion Powder").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(ExclusiveStatusCondition.ASLEEP, defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Conversion Powder (xy1-17) — choosing Poisoned poisons the defender")
    void conversionPowder_poisoned() {
        AttackContext ctx = buildCtx("xy1-17", "Conversion Powder", "0");
        ctx.setSelectedCardIds(List.of("Poisoned"));
        registry.forAttack("xy1-17", "Conversion Powder").ifPresent(e -> e.applyAfterDamage(ctx));
        assertTrue(defender.getStatusConditions().isPoisoned());
    }

    @Test
    @DisplayName("Conversion Powder (xy1-17) — any other choice throws")
    void conversionPowder_invalidChoice_throws() {
        AttackContext ctx = buildCtx("xy1-17", "Conversion Powder", "0");
        ctx.setSelectedCardIds(List.of("Burned"));
        assertThrows(RuleViolationException.class, () ->
                registry.forAttack("xy1-17", "Conversion Powder").ifPresent(e -> e.applyAfterDamage(ctx)));
    }

    @Test
    @DisplayName("Colorful Wind (xy1-17) — +30 per distinct basic Energy type; Special excluded")
    void colorfulWind_distinctBasicTypes() {
        attacker.getAttachedEnergies().add(energy("Grass Energy", EnergyType.BASIC_GRASS));
        attacker.getAttachedEnergies().add(energy("Grass Energy", EnergyType.BASIC_GRASS));
        attacker.getAttachedEnergies().add(energy("Water Energy", EnergyType.BASIC_WATER));
        attacker.getAttachedEnergies().add(energy("Double Colorless Energy", EnergyType.SPECIAL));
        AttackContext ctx = modifyDamage("xy1-17", "Colorful Wind", "30+");
        assertEquals(60, ctx.getBonusDamage());
    }

    // ── xy1-19 Gogoat: Lead / Charge Dash ────────────────────────────────────

    @Test
    @DisplayName("Lead (xy1-19) — creates SEARCH_SUPPORTER pending with remaining=2 and DONE option")
    void lead_setsPendingChain() {
        state.getPlayer1().getDeck().add(supporter("Iris"));
        state.getPlayer1().getDeck().add(supporter("Caitlin"));
        applyAfterDamage("xy1-19", "Lead", "0", 0L);
        assertNotNull(state.getPendingDecision());
        assertEquals("SEARCH_SUPPORTER", state.getPendingDecision().getType());
        assertEquals("remaining=2", state.getPendingDecision().getContext());
        assertTrue(state.getPendingDecision().getRevealedOptions().contains("DONE"));
    }

    @Test
    @DisplayName("Lead (xy1-19) — no Supporters in deck: no pending decision")
    void lead_noSupporters_noPending() {
        applyAfterDamage("xy1-19", "Lead", "0", 0L);
        assertNull(state.getPendingDecision());
    }

    @Test
    @DisplayName("Charge Dash (xy1-19) — opt-in: +20 bonus and 20 self-damage")
    void chargeDash_optIn() {
        AttackContext ctx = buildCtx("xy1-19", "Charge Dash", "70+");
        ctx.setOptionalEffectOptIn(true);
        registry.forAttack("xy1-19", "Charge Dash").ifPresent(e -> e.modifyDamage(ctx));
        registry.forAttack("xy1-19", "Charge Dash").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(20, ctx.getBonusDamage());
        assertEquals(2, attacker.getDamageCounters());
    }

    @Test
    @DisplayName("Charge Dash (xy1-19) — declined: no bonus, no self-damage")
    void chargeDash_declined() {
        AttackContext ctx = buildCtx("xy1-19", "Charge Dash", "70+");
        registry.forAttack("xy1-19", "Charge Dash").ifPresent(e -> e.modifyDamage(ctx));
        registry.forAttack("xy1-19", "Charge Dash").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
        assertEquals(0, attacker.getDamageCounters());
    }

    // ── xy1-25 Braixen: Clairvoyant Eye ──────────────────────────────────────

    @Test
    @DisplayName("Clairvoyant Eye (xy1-25) — creates REORDER_TOP_DECK pending over the top 3")
    void clairvoyantEye_setsReorderPending() {
        state.getPlayer1().getDeck().add(supporter("A"));
        state.getPlayer1().getDeck().add(supporter("B"));
        state.getPlayer1().getDeck().add(supporter("C"));
        state.getPlayer1().getDeck().add(supporter("D"));
        applyAfterDamage("xy1-25", "Clairvoyant Eye", "0", 0L);
        assertNotNull(state.getPendingDecision());
        assertEquals("REORDER_TOP_DECK", state.getPendingDecision().getType());
        assertEquals(3, state.getPendingDecision().getRevealedOptions().size());
        assertEquals("remaining=3;window=3", state.getPendingDecision().getContext());
    }

    @Test
    @DisplayName("Clairvoyant Eye (xy1-25) — deck with 1 card: nothing to reorder")
    void clairvoyantEye_singleCard_noPending() {
        state.getPlayer1().getDeck().add(supporter("Only"));
        applyAfterDamage("xy1-25", "Clairvoyant Eye", "0", 0L);
        assertNull(state.getPendingDecision());
    }

    // ── xy1-35 Lapras: Seafaring / Hydro Pump ────────────────────────────────

    @Test
    @DisplayName("Seafaring (xy1-35) — heads with Water in discard and a Bench: pending chain starts")
    void seafaring_headsWaterBench_pending() {
        state.setRngSeed(seedForNConsecutiveHeads(3));
        state.getPlayer1().getDiscardPile().add(energy("Water Energy", EnergyType.BASIC_WATER));
        state.getPlayer1().getBench().add(pokemon("bench0", "p1"));
        AttackContext ctx = buildCtx("xy1-35", "Seafaring", "0");
        registry.forAttack("xy1-35", "Seafaring").ifPresent(e -> e.applyAfterDamage(ctx));
        assertNotNull(state.getPendingDecision());
        assertEquals("ATTACH_FROM_DISCARD_TO_BENCH", state.getPendingDecision().getType());
        assertEquals("remaining=3;phase=ENERGY", state.getPendingDecision().getContext());
    }

    @Test
    @DisplayName("Seafaring (xy1-35) — zero heads: no pending decision")
    void seafaring_zeroHeads_noPending() {
        state.setRngSeed(seedForZeroHeadsIn(3));
        state.getPlayer1().getDiscardPile().add(energy("Water Energy", EnergyType.BASIC_WATER));
        state.getPlayer1().getBench().add(pokemon("bench0", "p1"));
        AttackContext ctx = buildCtx("xy1-35", "Seafaring", "0");
        registry.forAttack("xy1-35", "Seafaring").ifPresent(e -> e.applyAfterDamage(ctx));
        assertNull(state.getPendingDecision());
    }

    @Test
    @DisplayName("Seafaring (xy1-35) — no Water in discard: no pending decision")
    void seafaring_noWater_noPending() {
        state.setRngSeed(seedForNConsecutiveHeads(3));
        state.getPlayer1().getBench().add(pokemon("bench0", "p1"));
        AttackContext ctx = buildCtx("xy1-35", "Seafaring", "0");
        registry.forAttack("xy1-35", "Seafaring").ifPresent(e -> e.applyAfterDamage(ctx));
        assertNull(state.getPendingDecision());
    }

    @Test
    @DisplayName("Hydro Pump (xy1-35) — +20 per Water Energy attached")
    void hydroPump_bonusPerWater() {
        attacker.getAttachedEnergies().add(energy("Water Energy", EnergyType.BASIC_WATER));
        attacker.getAttachedEnergies().add(energy("Water Energy", EnergyType.BASIC_WATER));
        AttackContext ctx = modifyDamage("xy1-35", "Hydro Pump", "10+");
        assertEquals(40, ctx.getBonusDamage());
    }

    // ── xy1-48 Arbok: Gastro Acid ────────────────────────────────────────────

    @Test
    @DisplayName("Gastro Acid (xy1-48) — suppresses defender Abilities until end of attacker's next turn")
    void gastroAcid_suppressionWindow() {
        state.setTurn(5);
        AttackContext ctx = buildCtx("xy1-48", "Gastro Acid", "20");
        registry.forAttack("xy1-48", "Gastro Acid").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(7, defender.getAbilitiesSuppressedUntilTurn());
        assertTrue(Primitives.abilitiesSuppressed(defender, state));
        state.setTurn(7);
        assertTrue(Primitives.abilitiesSuppressed(defender, state), "still suppressed on attacker's next turn");
        state.setTurn(8);
        assertFalse(Primitives.abilitiesSuppressed(defender, state), "expires after attacker's next turn");
    }

    // ── xy1-58 Diglett: Mine ─────────────────────────────────────────────────

    @Test
    @DisplayName("Mine (xy1-58) — reveals opponent's top card and offers KEEP/SHUFFLE")
    void mine_setsRevealPending() {
        state.getPlayer2().getDeck().add(supporter("Opp Top"));
        applyAfterDamage("xy1-58", "Mine", "0", 0L);
        assertNotNull(state.getPendingDecision());
        assertEquals("OPPONENT_TOP_REVEAL", state.getPendingDecision().getType());
        assertEquals(List.of("KEEP", "SHUFFLE"), state.getPendingDecision().getRevealedOptions());
        assertEquals("revealed=opp-top", state.getPendingDecision().getContext());
    }

    @Test
    @DisplayName("Mine (xy1-58) — empty opponent deck: no pending decision")
    void mine_emptyDeck_noPending() {
        applyAfterDamage("xy1-58", "Mine", "0", 0L);
        assertNull(state.getPendingDecision());
    }

    // ── bw10-4 Cradily: Lifesplosion / Spiral Drain ──────────────────────────

    @Test
    @DisplayName("Lifesplosion (bw10-4) — pending chain sized by attached Energy count")
    void lifesplosion_pendingPerEnergy() {
        attacker.getAttachedEnergies().add(energy("Grass Energy", EnergyType.BASIC_GRASS));
        attacker.getAttachedEnergies().add(energy("Grass Energy", EnergyType.BASIC_GRASS));
        PokemonCard stage2 = pokemonCard("stage2-deck", CardStage.STAGE_2);
        state.getPlayer1().getDeck().add(stage2);
        AttackContext ctx = buildCtx("bw10-4", "Lifesplosion", "0");
        registry.forAttack("bw10-4", "Lifesplosion").ifPresent(e -> e.applyAfterDamage(ctx));
        assertNotNull(state.getPendingDecision());
        assertEquals("SEARCH_STAGE2_TO_BENCH", state.getPendingDecision().getType());
        assertEquals("remaining=2", state.getPendingDecision().getContext());
        assertTrue(state.getPendingDecision().getRevealedOptions().contains("stage2-deck"));
        assertTrue(state.getPendingDecision().getRevealedOptions().contains("DONE"));
    }

    @Test
    @DisplayName("Lifesplosion (bw10-4) — no Stage 2 in deck: no pending, deck just shuffled")
    void lifesplosion_noStage2_noPending() {
        attacker.getAttachedEnergies().add(energy("Grass Energy", EnergyType.BASIC_GRASS));
        state.getPlayer1().getDeck().add(supporter("Filler"));
        AttackContext ctx = buildCtx("bw10-4", "Lifesplosion", "0");
        registry.forAttack("bw10-4", "Lifesplosion").ifPresent(e -> e.applyAfterDamage(ctx));
        assertNull(state.getPendingDecision());
    }

    @Test
    @DisplayName("Spiral Drain (bw10-4) — heals 20 from self")
    void spiralDrain_heals20() {
        attacker.setDamageCounters(4);
        applyAfterDamage("bw10-4", "Spiral Drain", "60", 0L);
        assertEquals(2, attacker.getDamageCounters());
    }

    // ── bw10-8 Accelgor: Retribution / Signal Beam ───────────────────────────

    @Test
    @DisplayName("Retribution (bw10-8) — Escavalier KO'd last turn: defender's energies go to opponent's hand")
    void retribution_conditionMet_energiesToHand() {
        state.getPlayer1().getKoedByOpponentAttackLastTurn().add("Escavalier");
        defender.getAttachedEnergies().add(energy("Fire Energy", EnergyType.BASIC_FIRE));
        defender.getAttachedEnergies().add(energy("Fire Energy", EnergyType.BASIC_FIRE));
        applyAfterDamage("bw10-8", "Retribution", "20", 0L);
        assertTrue(defender.getAttachedEnergies().isEmpty());
        assertEquals(2, state.getPlayer2().getHand().size());
    }

    @Test
    @DisplayName("Retribution (bw10-8) — no Escavalier KO record: energies untouched")
    void retribution_conditionNotMet_noOp() {
        defender.getAttachedEnergies().add(energy("Fire Energy", EnergyType.BASIC_FIRE));
        applyAfterDamage("bw10-8", "Retribution", "20", 0L);
        assertEquals(1, defender.getAttachedEnergies().size());
        assertTrue(state.getPlayer2().getHand().isEmpty());
    }

    @Test
    @DisplayName("Signal Beam (bw10-8) — defender becomes Confused")
    void signalBeam_confuses() {
        applyAfterDamage("bw10-8", "Signal Beam", "30", 0L);
        assertEquals(ExclusiveStatusCondition.CONFUSED, defender.getStatusConditions().getExclusiveCondition());
    }

    // ── bw10-28 Carracosta: Fossil Clutch ────────────────────────────────────

    @Test
    @DisplayName("Fossil Clutch (bw10-28) — opt-in with Fossil item in hand: +50 and the item is discarded")
    void fossilClutch_optIn_bonusAndDiscard() {
        state.getPlayer1().getHand().add(item("Cover Fossil"));
        AttackContext ctx = buildCtx("bw10-28", "Fossil Clutch", "50+");
        ctx.setOptionalEffectOptIn(true);
        registry.forAttack("bw10-28", "Fossil Clutch").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(50, ctx.getBonusDamage());
        assertTrue(state.getPlayer1().getHand().isEmpty());
        assertEquals(1, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("Fossil Clutch (bw10-28) — opt-in without a Fossil item: no bonus")
    void fossilClutch_optInNoFossil_noBonus() {
        state.getPlayer1().getHand().add(item("Potion"));
        AttackContext ctx = buildCtx("bw10-28", "Fossil Clutch", "50+");
        ctx.setOptionalEffectOptIn(true);
        registry.forAttack("bw10-28", "Fossil Clutch").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
        assertEquals(1, state.getPlayer1().getHand().size());
    }

    @Test
    @DisplayName("Fossil Clutch (bw10-28) — declined: no bonus, hand untouched")
    void fossilClutch_declined_noBonus() {
        state.getPlayer1().getHand().add(item("Cover Fossil"));
        AttackContext ctx = buildCtx("bw10-28", "Fossil Clutch", "50+");
        registry.forAttack("bw10-28", "Fossil Clutch").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
        assertEquals(1, state.getPlayer1().getHand().size());
    }

    // ── bw10-33 Eelektross: Crush and Burn / Thunder Tempest ─────────────────

    @Test
    @DisplayName("Crush and Burn (bw10-33) — discards selected energies across own Pokémon: 30 × n")
    void crushAndBurn_discardSelected() {
        EnergyCard e1 = energy("Lightning Energy", EnergyType.BASIC_LIGHTNING);
        e1.setId("cb-e1");
        EnergyCard e2 = energy("Lightning Energy", EnergyType.BASIC_LIGHTNING);
        e2.setId("cb-e2");
        attacker.getAttachedEnergies().add(e1);
        PokemonInPlay bench0 = pokemon("bench0", "p1");
        bench0.getAttachedEnergies().add(e2);
        state.getPlayer1().getBench().add(bench0);

        AttackContext ctx = buildCtx("bw10-33", "Crush and Burn", "30×");
        ctx.setSelectedCardIds(List.of("cb-e1", "cb-e2"));
        registry.forAttack("bw10-33", "Crush and Burn").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(60, ctx.getBaseDamageOverride());
        assertTrue(attacker.getAttachedEnergies().isEmpty());
        assertTrue(bench0.getAttachedEnergies().isEmpty());
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("Crush and Burn (bw10-33) — no selection: 0 damage, nothing discarded")
    void crushAndBurn_noSelection_zero() {
        AttackContext ctx = buildCtx("bw10-33", "Crush and Burn", "30×");
        registry.forAttack("bw10-33", "Crush and Burn").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Thunder Tempest (bw10-33) — 4 heads: 200 damage")
    void thunderTempest_4heads_200() {
        state.setRngSeed(seedForNConsecutiveHeads(4));
        AttackContext ctx = modifyDamage("bw10-33", "Thunder Tempest", "50×");
        assertEquals(200, ctx.getBaseDamageOverride());
    }

    // ── bw10-35 Drifblim: Drifting Balloon / Derail ──────────────────────────

    @Test
    @DisplayName("Drifting Balloon (bw10-35) — discount equals opponent's Team Plasma count in play")
    void driftingBalloon_discountPerOpponentPlasma() {
        PokemonInPlay plasmaActive = pokemon("plasma-active", "p2");
        ((PokemonCard) plasmaActive.getCard()).setSubtypes(List.of("Team Plasma"));
        state.getPlayer2().setActivePokemon(plasmaActive);
        PokemonInPlay plasmaBench = pokemon("plasma-bench", "p2");
        ((PokemonCard) plasmaBench.getCard()).setSubtypes(List.of("Team Plasma"));
        state.getPlayer2().getBench().add(plasmaBench);
        state.getPlayer2().getBench().add(pokemon("normal-bench", "p2"));

        int discount = registry.forPassive("bw10-35").orElseThrow()
                .attackCostColorlessDiscount(attacker, state);
        assertEquals(2, discount);
    }

    @Test
    @DisplayName("Drifting Balloon (bw10-35) — EnergyCostMatcher honors the Colorless discount")
    void driftingBalloon_costMatcherDiscount() {
        EnergyCostMatcher matcher = new EnergyCostMatcher();
        List<ar.edu.utn.frc.tup.piii.models.Card> attached =
                List.of(energy("Psychic Energy", EnergyType.BASIC_PSYCHIC));
        List<String> cost = List.of("Colorless", "Colorless", "Colorless");
        assertFalse(matcher.canAfford(attached, cost, 0));
        assertFalse(matcher.canAfford(attached, cost, 1));
        assertTrue(matcher.canAfford(attached, cost, 2));
        assertTrue(matcher.canAfford(attached, cost, 5), "over-discount floors at empty cost");
    }

    @Test
    @DisplayName("Derail (bw10-35) — discards a Special Energy from the defender")
    void derail_discardsSpecial() {
        EnergyCard dce = energy("Double Colorless Energy", EnergyType.SPECIAL);
        dce.setSubtypes(List.of("Special"));
        defender.getAttachedEnergies().add(dce);
        applyAfterDamage("bw10-35", "Derail", "70", 0L);
        assertTrue(defender.getAttachedEnergies().isEmpty());
    }

    // ── bw10-36 Uxie: Psypower ───────────────────────────────────────────────

    @Test
    @DisplayName("Psypower (bw10-36) — distributes 3 counters by tokens, repeats allowed")
    void psypower_distributes3() {
        PokemonInPlay bench0 = pokemon("opp-bench0", "p2");
        state.getPlayer2().getBench().add(bench0);
        AttackContext ctx = buildCtx("bw10-36", "Psypower", "0");
        ctx.setSelectedCardIds(List.of("ACTIVE", "ACTIVE", "BENCH_0"));
        registry.forAttack("bw10-36", "Psypower").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(2, defender.getDamageCounters());
        assertEquals(1, bench0.getDamageCounters());
    }

    @Test
    @DisplayName("Psypower (bw10-36) — wrong token count throws")
    void psypower_wrongCount_throws() {
        AttackContext ctx = buildCtx("bw10-36", "Psypower", "0");
        ctx.setSelectedCardIds(List.of("ACTIVE"));
        assertThrows(RuleViolationException.class, () ->
                registry.forAttack("bw10-36", "Psypower").ifPresent(e -> e.applyAfterDamage(ctx)));
    }

    // ── bw10-38 Azelf: Trading Places / Psyjamming ───────────────────────────

    @Test
    @DisplayName("Trading Places (bw10-38) — switches self with a Benched Pokémon")
    void tradingPlaces_switches() {
        PokemonInPlay bench0 = pokemon("my-bench0", "p1");
        state.getPlayer1().getBench().add(bench0);
        AttackContext ctx = buildCtx("bw10-38", "Trading Places", "0");
        ctx.setAttackTargetBenchIndex(0);
        registry.forAttack("bw10-38", "Trading Places").ifPresent(e -> e.applyAfterDamage(ctx));
        assertSame(bench0, state.getPlayer1().getActivePokemon());
    }

    @Test
    @DisplayName("Psyjamming (bw10-38) — moves opponent's Special Energy between their Pokémon")
    void psyjamming_movesSpecial() {
        EnergyCard special = energy("Plasma Energy", EnergyType.SPECIAL);
        special.setId("pj-special");
        defender.getAttachedEnergies().add(special);
        PokemonInPlay oppBench = pokemon("opp-bench0", "p2");
        state.getPlayer2().getBench().add(oppBench);

        AttackContext ctx = buildCtx("bw10-38", "Psyjamming", "0");
        ctx.setSelectedCardIds(List.of("pj-special>BENCH_0"));
        registry.forAttack("bw10-38", "Psyjamming").ifPresent(e -> e.applyAfterDamage(ctx));

        assertTrue(defender.getAttachedEnergies().isEmpty());
        assertTrue(oppBench.getAttachedEnergies().contains(special));
    }

    @Test
    @DisplayName("Psyjamming (bw10-38) — basic Energy cannot be moved")
    void psyjamming_basicEnergy_throws() {
        EnergyCard basic = energy("Psychic Energy", EnergyType.BASIC_PSYCHIC);
        basic.setId("pj-basic");
        defender.getAttachedEnergies().add(basic);
        state.getPlayer2().getBench().add(pokemon("opp-bench0", "p2"));

        AttackContext ctx = buildCtx("bw10-38", "Psyjamming", "0");
        ctx.setSelectedCardIds(List.of("pj-basic>BENCH_0"));
        assertThrows(RuleViolationException.class, () ->
                registry.forAttack("bw10-38", "Psyjamming").ifPresent(e -> e.applyAfterDamage(ctx)));
    }

    // ── bw10-41 Sigilyph: Toolbox ────────────────────────────────────────────

    @Test
    @DisplayName("Toolbox (bw10-41) — passive raises the Tool cap to 4")
    void toolbox_maxTools4() {
        assertEquals(4, registry.forPassive("bw10-41").orElseThrow().maxToolsAllowed());
    }

    // ── bw10-102 Exeggcute: Propagation ──────────────────────────────────────

    @Test
    @DisplayName("Propagation (bw10-102) — moves this Exeggcute from discard to hand")
    void propagation_discardToHand() {
        PokemonCard exeggcute = pokemonCard("bw10-102", CardStage.BASIC);
        state.getPlayer1().getDiscardPile().add(exeggcute);
        PokemonInPlay synthetic = new PokemonInPlay();
        synthetic.setCard(exeggcute);
        AbilityContext ctx = new AbilityContext(state, "p1", synthetic, null, null, flipper, events::add);
        registry.forAbility("bw10-102").orElseThrow().apply(ctx);
        assertTrue(state.getPlayer1().getDiscardPile().isEmpty());
        assertTrue(state.getPlayer1().getHand().contains(exeggcute));
    }

    @Test
    @DisplayName("Propagation (bw10-102) — registered as a discard-usable ability")
    void propagation_isDiscardMarker() {
        assertInstanceOf(ar.edu.utn.frc.tup.piii.engine.actions.DiscardAbilityMarker.class,
                registry.forAbility("bw10-102").orElseThrow());
    }

    // ── Cluster B registration smoke ─────────────────────────────────────────

    @Test
    @DisplayName("batch13_clusterB_registrationSmoke — Grimer, Muk and Eevee are registered")
    void batch13_clusterB_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-88", "Gummy Press").isPresent(),      "sv3pt5-88 Gummy Press");
        assertTrue(registry.forAttack("sv3pt5-89", "Sticky Jail").isPresent(),      "sv3pt5-89 Sticky Jail");
        assertTrue(registry.forAttack("sv3pt5-133", "Colorful Friends").isPresent(),"sv3pt5-133 Colorful Friends");
    }

    // ── Grimer sv3pt5-88: Gummy Press ────────────────────────────────────────

    @Test
    @DisplayName("Gummy Press: defender's Retreat Cost is 1 Colorless more next turn")
    void gummyPress_addsRetreatSurcharge() {
        AttackContext ctx = buildCtx("sv3pt5-88", "Grimer", "p1", "def", "Pidgey", "p2");

        registry.forAttack("sv3pt5-88", "Gummy Press").orElseThrow().applyAfterDamage(ctx);

        assertEquals(1, ctx.getDefender().getExtraRetreatCostNextTurn(), "+1 Colorless retreat");
        assertEquals(0, ctx.getDefender().getExtraAttackCostNextTurn(), "attack cost untouched");
    }

    @Test
    @DisplayName("Gummy Press: surcharge is reflected in effectiveRetreatCost")
    void gummyPress_effectiveRetreatCostIncludesSurcharge() {
        AttackContext ctx = buildCtx("sv3pt5-88", "Grimer", "p1", "def", "Pidgey", "p2");
        PokemonCard defCard = (PokemonCard) ctx.getDefender().getCard();
        defCard.setRetreatCost(List.of("Colorless"));

        registry.forAttack("sv3pt5-88", "Gummy Press").orElseThrow().applyAfterDamage(ctx);

        ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator rules =
                new ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator(new EnergyCostMatcher());
        List<String> cost = rules.effectiveRetreatCost(state, ctx.getDefender(), defCard);
        assertEquals(List.of("Colorless", "Colorless"), cost, "printed 1 + surcharge 1");
    }

    // ── Muk sv3pt5-89: Sticky Jail ───────────────────────────────────────────

    @Test
    @DisplayName("Sticky Jail: defender pays 1 Colorless more to attack AND to retreat next turn")
    void stickyJail_addsBothSurcharges() {
        AttackContext ctx = buildCtx("sv3pt5-89", "Muk", "p1", "def", "Pidgey", "p2");

        registry.forAttack("sv3pt5-89", "Sticky Jail").orElseThrow().applyAfterDamage(ctx);

        assertEquals(1, ctx.getDefender().getExtraRetreatCostNextTurn(), "+1 Colorless retreat");
        assertEquals(1, ctx.getDefender().getExtraAttackCostNextTurn(), "+1 Colorless attack");
    }

    @Test
    @DisplayName("Sticky Jail: effectiveAttackCost appends one Colorless to the printed cost")
    void stickyJail_effectiveAttackCostIncludesSurcharge() {
        AttackContext ctx = buildCtx("sv3pt5-89", "Muk", "p1", "def", "Pidgey", "p2");
        registry.forAttack("sv3pt5-89", "Sticky Jail").orElseThrow().applyAfterDamage(ctx);

        Attack defenderAttack = new Attack();
        defenderAttack.setName("Gust");
        defenderAttack.setCost(new ArrayList<>(List.of("Colorless")));

        List<String> cost = EnergyCostMatcher.effectiveAttackCost(ctx.getDefender(), defenderAttack);
        assertEquals(List.of("Colorless", "Colorless"), cost, "printed 1 + surcharge 1");
        assertEquals(List.of("Colorless"), defenderAttack.getCost(), "printed cost never mutated");
    }

    @Test
    @DisplayName("effectiveAttackCost: no surcharge returns the printed cost unchanged")
    void effectiveAttackCost_noSurcharge_printedCost() {
        AttackContext ctx = buildCtx("atk", "Attacker", "p1", "def", "Pidgey", "p2");
        Attack attack = new Attack();
        attack.setCost(List.of("Fire", "Colorless"));

        assertEquals(List.of("Fire", "Colorless"),
                EnergyCostMatcher.effectiveAttackCost(ctx.getDefender(), attack));
    }

    // ── Eevee sv3pt5-133: Colorful Friends ───────────────────────────────────

    @Test
    @DisplayName("Colorful Friends: takes up to 3 Pokémon of pairwise-different types")
    void colorfulFriends_takesThreeDistinctTypes() {
        AttackContext ctx = buildCtx("sv3pt5-133", "Eevee", "p1", "def", "Pidgey", "p2");
        PokemonCard fire1 = typedPokemon("f1", "Charmander", "Fire");
        PokemonCard fire2 = typedPokemon("f2", "Vulpix", "Fire");
        PokemonCard water = typedPokemon("w1", "Squirtle", "Water");
        PokemonCard grass = typedPokemon("g1", "Bulbasaur", "Grass");
        state.getPlayer1().getDeck().addAll(List.of(fire1, fire2, water, grass));

        registry.forAttack("sv3pt5-133", "Colorful Friends").orElseThrow().applyAfterDamage(ctx);

        List<Card> hand = state.getPlayer1().getHand();
        assertEquals(3, hand.size(), "3 distinct types taken");
        assertTrue(hand.contains(fire1), "first Fire in deck order");
        assertTrue(hand.contains(water));
        assertTrue(hand.contains(grass));
        assertTrue(state.getPlayer1().getDeck().contains(fire2), "duplicate type stays in deck");
    }

    @Test
    @DisplayName("Colorful Friends: fewer matches than requested — takes what exists")
    void colorfulFriends_fewerThanThree() {
        AttackContext ctx = buildCtx("sv3pt5-133", "Eevee", "p1", "def", "Pidgey", "p2");
        state.getPlayer1().getDeck().add(typedPokemon("w1", "Squirtle", "Water"));
        state.getPlayer1().getDeck().add(basicEnergyCard("Fire Energy", EnergyType.BASIC_FIRE));

        registry.forAttack("sv3pt5-133", "Colorful Friends").orElseThrow().applyAfterDamage(ctx);

        assertEquals(1, state.getPlayer1().getHand().size(), "only the Water Pokémon qualifies");
        assertEquals(1, state.getPlayer1().getDeck().size(), "Energy card shuffled back");
    }

    @Test
    @DisplayName("Colorful Friends: typeless Pokémon never qualify")
    void colorfulFriends_typelessPokemonIgnored() {
        AttackContext ctx = buildCtx("sv3pt5-133", "Eevee", "p1", "def", "Pidgey", "p2");
        state.getPlayer1().getDeck().add(pokemonCard("t1", "MissingNo"));

        registry.forAttack("sv3pt5-133", "Colorful Friends").orElseThrow().applyAfterDamage(ctx);

        assertTrue(state.getPlayer1().getHand().isEmpty(), "typeless card stays in deck");
        assertEquals(1, state.getPlayer1().getDeck().size());
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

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
        attack.setName("Test Attack");
        attack.setDamage("0");
        atkCard.setAttacks(List.of(attack));

        DamageCalculator calc = mock(DamageCalculator.class);
        when(calc.calculate(any(), any(), anyInt())).thenAnswer(inv -> inv.getArgument(2));
        when(calc.calculateNoWeakness(any(), any(), anyInt())).thenAnswer(inv -> inv.getArgument(2));
        when(calc.calculateNoResistance(any(), any(), anyInt())).thenAnswer(inv -> inv.getArgument(2));

        KnockoutResolver ko = mock(KnockoutResolver.class);
        CoinFlipper flipper = new CoinFlipper();
        StatusEffectManager statusMgr = new StatusEffectManager(flipper, registry);

        AttackContext ctx = new AttackContext(state, atkPlayer, 0, e -> {}, calc,
                statusMgr, flipper, new EnergyCostMatcher(), ko);
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(attack);
        ctx.setEffectRegistry(registry);
        return ctx;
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

    private PokemonCard typedPokemon(String id, String name, String type) {
        PokemonCard c = pokemonCard(id, name);
        c.setTypes(List.of(type));
        return c;
    }

    private EnergyCard basicEnergyCard(String name, EnergyType type) {
        EnergyCard e = new EnergyCard();
        e.setId(name.toLowerCase().replace(" ", "-"));
        e.setName(name);
        e.setSupertype("Energy");
        e.setSubtypes(List.of("Basic"));
        e.setEnergyType(type);
        return e;
    }


    private PokemonInPlay pip(Card card) {
        PokemonInPlay p = new PokemonInPlay();
        p.setCard(card);
        p.setAttachedEnergies(new ArrayList<>());
        return p;
    }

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
        s.setGameId("g20");
        s.setTurn(2);
        s.setTurnPhase(ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase.MAIN);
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
        ps.setPrizeCards(prizeList(6));
        ps.setBench(new ArrayList<>());
        return ps;
    }

    private PokemonInPlay pokemon(String cardId, String ownerId) {
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(pokemonCard(cardId, CardStage.BASIC));
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private PokemonCard pokemonCard(String cardId, CardStage stage) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName("Pokémon-" + cardId);
        card.setHp(100);
        card.setStage(stage);
        card.setTypes(List.of("Normal"));
        card.setSupertype("Pokémon");
        return card;
    }

    private EnergyCard energy(String name, EnergyType type) {
        EnergyCard e = new EnergyCard();
        e.setId(name.toLowerCase().replace(" ", "-") + "-" + type.name() + "-" + System.nanoTime());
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

}
