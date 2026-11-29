package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionDispatcher;
import ar.edu.utn.frc.tup.piii.engine.actions.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.actions.EvolveAction;
import ar.edu.utn.frc.tup.piii.engine.actions.UseAbilityAction;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.rules.ValidationResult;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import ar.edu.utn.frc.tup.piii.models.WeaknessResistance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for G16: Batch 06 — Rule-Box EX, MEGA Evolution, Bench Targeting.
 */
class EffectsG16Test {

    private EffectRegistry registry;
    private GameState state;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        state = buildState();
    }

    // ── F-1 MEGA end-turn ─────────────────────────────────────────────────────

    @Test
    @DisplayName("MEGA evolve — turn ends immediately after MEGA evolution applied")
    void megaEvolve_endsTurn() {
        ActionDispatcher dispatcher = dispatcher();
        GameState.PlayerState p1 = state.getPlayer1();

        PokemonCard venusaurEx = pokemonCard("xy1-1", "Venusaur-EX");
        venusaurEx.setStage(CardStage.BASIC);
        PokemonInPlay active = pip(venusaurEx);
        active.setTurnsInPlay(1);
        p1.setActivePokemon(active);

        PokemonCard mVenusaur = pokemonCard("xy1-2", "M Venusaur-EX");
        mVenusaur.setStage(CardStage.MEGA);
        mVenusaur.setEvolvesFrom("Venusaur-EX");
        p1.getHand().add(mVenusaur);

        String turnPlayerBefore = state.getCurrentPlayerId();
        dispatcher.dispatch(new EvolveAction("g", "p1", 0, -1), state, e -> {});

        // After MEGA evolve the turn must have advanced to opponent
        assertNotEquals(turnPlayerBefore, state.getCurrentPlayerId(),
                "MEGA evolution must end the current player's turn");
    }

    // ── F-2 + P-2  single bench-target damage ────────────────────────────────

    @Test
    @DisplayName("P-2 damageSingleBenchTarget — deals damage to specified bench slot, no W/R")
    void damageSingleBenchTarget_dealsCorrectDamage() {
        AttackContext ctx = buildCtx("bw10-65", "Dialga-EX", "p1",
                "bw10-36", "Uxie", "p2");
        // put a bench target for p2
        PokemonInPlay benchTarget = pip(pokemonCard("xy1-3", "Weedle"));
        benchTarget.setDamageCounters(0);
        state.getPlayer2().getBench().add(benchTarget);
        ctx.setAttackTargetBenchIndex(0);  // bench slot 0

        registry.forPassive("p2-bench-target-test").ifPresent(pe -> {}); // noop, tested via EffectRegistryFactory
        // Direct primitive test
        ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives.damageSingleBenchTarget(ctx, 30);

        assertEquals(3, benchTarget.getDamageCounters(), "Should put 3 damage counters (30 dmg) on bench target");
    }

    @Test
    @DisplayName("P-2 damageSingleBenchTarget — null index throws RuleViolationException")
    void damageSingleBenchTarget_nullIndex_throws() {
        AttackContext ctx = buildCtx("bw10-65", "Dialga-EX", "p1",
                "bw10-36", "Uxie", "p2");
        ctx.setAttackTargetBenchIndex(null);

        assertThrows(RuleViolationException.class,
                () -> ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives.damageSingleBenchTarget(ctx, 30));
    }

    // ── F-2 + P-3  two bench-target damage ───────────────────────────────────

    @Test
    @DisplayName("P-3 damageTwoBenchTargets — deals damage to both specified bench slots")
    void damageTwoBenchTargets_dealsCorrectDamage() {
        AttackContext ctx = buildCtx("xy1-46", "Emolga-EX", "p1",
                "xy1-3", "Weedle", "p2");
        PokemonInPlay bench0 = pip(pokemonCard("xy1-3", "Weedle"));
        PokemonInPlay bench1 = pip(pokemonCard("xy1-5", "Beedrill"));
        state.getPlayer2().getBench().addAll(List.of(bench0, bench1));
        ctx.setAttackTargetBenchIndex(0);
        ctx.setAttackSecondTargetBenchIndex(1);

        ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives.damageTwoBenchTargets(ctx, 20);

        assertEquals(2, bench0.getDamageCounters(), "Bench0 should take 2 counters (20 dmg)");
        assertEquals(2, bench1.getDamageCounters(), "Bench1 should take 2 counters (20 dmg)");
    }

    @Test
    @DisplayName("P-3 damageTwoBenchTargets — only first index: second target skipped")
    void damageTwoBenchTargets_secondIndexNull_onlyFirstHit() {
        AttackContext ctx = buildCtx("xy1-46", "Emolga-EX", "p1",
                "xy1-3", "Weedle", "p2");
        PokemonInPlay bench0 = pip(pokemonCard("xy1-3", "Weedle"));
        state.getPlayer2().getBench().add(bench0);
        ctx.setAttackTargetBenchIndex(0);
        ctx.setAttackSecondTargetBenchIndex(null);

        ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives.damageTwoBenchTargets(ctx, 20);

        assertEquals(2, bench0.getDamageCounters());
    }

    // ── P-1  damage per excess energy ────────────────────────────────────────

    @Test
    @DisplayName("P-1 damagePerExcessEnergyOfType — 2 excess Water = 60 bonus damage")
    void damagePerExcessEnergyOfType_twoExcess_addsBonusDamage() {
        AttackContext ctx = buildCtx("xy1-29", "Blastoise-EX", "p1",
                "xy1-3", "Weedle", "p2");
        // Hydro Pump costs 3 Water; attach 5 Water = 2 excess
        EnergyCard water = energyCard("Water Energy", EnergyType.BASIC_WATER);
        for (int i = 0; i < 5; i++) ctx.getAttacker().getAttachedEnergies().add(water);

        ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives
                .damagePerExcessEnergyOfType(ctx, EnergyType.BASIC_WATER, 3, 30);

        assertEquals(60, ctx.getBonusDamage(), "2 excess × 30 = 60 bonus");
    }

    @Test
    @DisplayName("P-1 damagePerExcessEnergyOfType — exactly cost, no excess = 0 bonus")
    void damagePerExcessEnergyOfType_exactCost_noBonusDamage() {
        AttackContext ctx = buildCtx("xy1-29", "Blastoise-EX", "p1",
                "xy1-3", "Weedle", "p2");
        EnergyCard water = energyCard("Water Energy", EnergyType.BASIC_WATER);
        for (int i = 0; i < 3; i++) ctx.getAttacker().getAttachedEnergies().add(water);

        ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives
                .damagePerExcessEnergyOfType(ctx, EnergyType.BASIC_WATER, 3, 30);

        assertEquals(0, ctx.getBonusDamage());
    }

    // ── P-4  force opponent bench switch ─────────────────────────────────────

    @Test
    @DisplayName("P-4 forceOpponentBenchSwitch — swaps opponent active with chosen bench slot")
    void forceOpponentBenchSwitch_swapsActiveAndBench() {
        AttackContext ctx = buildCtx("bw10-66", "Palkia-EX", "p1",
                "xy1-3", "Weedle", "p2");
        PokemonInPlay originalActive = state.getPlayer2().getActivePokemon();
        PokemonInPlay benchPokemon = pip(pokemonCard("xy1-5", "Beedrill"));
        state.getPlayer2().getBench().add(benchPokemon);
        ctx.setAttackTargetBenchIndex(0);

        ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives.forceOpponentBenchSwitch(ctx);

        assertSame(benchPokemon, state.getPlayer2().getActivePokemon(),
                "Bench Pokémon should now be Active");
        assertTrue(state.getPlayer2().getBench().contains(originalActive),
                "Original Active should be on Bench");
    }

    @Test
    @DisplayName("P-4 forceOpponentBenchSwitch — null index throws")
    void forceOpponentBenchSwitch_nullIndex_throws() {
        AttackContext ctx = buildCtx("bw10-66", "Palkia-EX", "p1",
                "xy1-3", "Weedle", "p2");
        ctx.setAttackTargetBenchIndex(null);

        assertThrows(RuleViolationException.class,
                () -> ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives.forceOpponentBenchSwitch(ctx));
    }

    // ── P-5  return energies to hand ─────────────────────────────────────────

    @Test
    @DisplayName("P-5 returnEnergiesOfTypeToHand — removes 2 Water from attacker, adds to hand")
    void returnEnergiesOfTypeToHand_removesFromAttacherAddsToHand() {
        AttackContext ctx = buildCtx("bw10-66", "Palkia-EX", "p1",
                "xy1-3", "Weedle", "p2");
        EnergyCard water1 = energyCard("Water Energy", EnergyType.BASIC_WATER);
        EnergyCard water2 = energyCard("Water Energy", EnergyType.BASIC_WATER);
        EnergyCard metal = energyCard("Metal Energy", EnergyType.BASIC_METAL);
        ctx.getAttacker().getAttachedEnergies().addAll(List.of(water1, water2, metal));
        int handSizeBefore = state.getPlayer1().getHand().size();

        ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives
                .returnEnergiesOfTypeToHand(ctx, EnergyType.BASIC_WATER, 2);

        assertEquals(1, ctx.getAttacker().getAttachedEnergies().size(), "Only Metal remains");
        assertEquals(handSizeBefore + 2, state.getPlayer1().getHand().size(), "2 Waters added to hand");
    }

    // ── P-6  lock opponent stadium ────────────────────────────────────────────

    @Test
    @DisplayName("P-6 lockOpponentStadiumNextTurn — sets cannotPlayStadiumNextTurn on defender's player")
    void lockOpponentStadiumNextTurn_setsFlag() {
        AttackContext ctx = buildCtx("bw10-65", "Dialga-EX", "p1",
                "xy1-3", "Weedle", "p2");

        ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives.lockOpponentStadiumNextTurn(ctx);

        assertTrue(state.getPlayer2().isCannotPlayStadiumNextTurn());
    }

    @Test
    @DisplayName("F-5 + Dispatcher — playing Stadium while locked throws RuleViolationException")
    void chronoWind_stadiumLocked_throwsOnPlay() {
        state.getPlayer2().setCannotPlayStadiumNextTurn(true);
        state.setCurrentPlayerId("p2");
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer2().setHasPlayedFirstTurn(true);

        TrainerCard stadium = new TrainerCard();
        stadium.setId("xy1-126");
        stadium.setName("Shadow Circle");
        stadium.setTrainerType(TrainerType.STADIUM);
        state.getPlayer2().getHand().add(stadium);

        ActionDispatcher dispatcher = dispatcher();
        assertThrows(RuleViolationException.class, () ->
                dispatcher.dispatch(
                        new ar.edu.utn.frc.tup.piii.engine.actions.PlayTrainerAction(
                                "g", "p2", 0, null, null),
                        state, e -> {}));
    }

    // ── P-7  lock specific attack next turn ──────────────────────────────────

    @Test
    @DisplayName("P-7 lockThisAttackNextTurn — sets forbiddenAttackNextTurn on attacker PokemonInPlay")
    void lockThisAttackNextTurn_setsForbiddenAttack() {
        AttackContext ctx = buildCtx("bw10-65", "Dialga-EX", "p1",
                "xy1-3", "Weedle", "p2");
        Attack fullMetalImpact = new Attack();
        fullMetalImpact.setName("Full Metal Impact");
        ctx.setAttack(fullMetalImpact);

        ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives.lockThisAttackNextTurn(ctx);

        assertEquals("Full Metal Impact", ctx.getAttacker().getForbiddenAttackNextTurn());
        assertEquals(state.getTurn(), ctx.getAttacker().getForbiddenAttackSetTurn());
    }

    // ── P-8  Iris damage bonus ────────────────────────────────────────────────

    @Test
    @DisplayName("P-8 — Iris sets bonusDamagePerOpponentPrizeTaken on attacking player")
    void iris_setsBonusDamageFlag() {
        registry.forTrainer("bw10-81").ifPresent(fx -> {
            ar.edu.utn.frc.tup.piii.engine.effects.TrainerContext trainerCtx =
                    new ar.edu.utn.frc.tup.piii.engine.effects.TrainerContext(
                            state, trainerCard("bw10-81", TrainerType.SUPPORTER), "p1",
                            new CoinFlipper(), null, null);
            fx.apply(trainerCtx);
        });
        assertEquals(10, state.getPlayer1().getBonusDamagePerOpponentPrizeTaken());
    }

    @Test
    @DisplayName("P-8 — Iris bonus included in damage (opponent took 3 prizes → +30 damage)")
    void iris_bonusDamageAppliedInDamageCalc() {
        // p2 has taken 3 prizes (3 cards removed from starting 6)
        state.getPlayer2().getPrizeCards().remove(0);
        state.getPlayer2().getPrizeCards().remove(0);
        state.getPlayer2().getPrizeCards().remove(0);
        state.getPlayer1().setBonusDamagePerOpponentPrizeTaken(10);

        AttackContext ctx = buildCtx("bw10-65", "Dialga-EX", "p1",
                "xy1-3", "Weedle", "p2");
        // Set base 100 damage
        ctx.setBaseDamageOverride(100);

        // Run damage calc handler directly
        new ar.edu.utn.frc.tup.piii.engine.attack.handlers.DamageCalculationHandler(registry)
                .handle(ctx);

        // 100 base + 30 Iris bonus = 130; no W/R applied (attacker is Metal, defender has no W/R set)
        assertTrue(ctx.getFinalDamage() >= 130,
                "Expected at least 130 damage (100 base + 30 Iris), got " + ctx.getFinalDamage());
    }

    // ── F-3 Aegislash Stance Change ───────────────────────────────────────────

    @Test
    @DisplayName("Stance Change — swaps Active Aegislash with Benched Aegislash")
    void stanceChange_swapsActiveWithBenchAegislash() {
        ActionDispatcher dispatcher = dispatcher();
        GameState.PlayerState p1 = state.getPlayer1();

        PokemonCard aegislashActive = pokemonCard("xy1-85", "Aegislash");
        PokemonInPlay activeAeg = pip(aegislashActive);
        activeAeg.setDamageCounters(3);
        p1.setActivePokemon(activeAeg);

        PokemonCard aegislashBench = pokemonCard("xy1-86", "Aegislash");
        PokemonInPlay benchAeg = pip(aegislashBench);
        p1.getBench().add(benchAeg);

        dispatcher.dispatch(new UseAbilityAction("g", "p1", -1, "Stance Change", null), state, e -> {});

        assertSame(benchAeg, p1.getActivePokemon(), "Bench Aegislash should be new Active");
        assertTrue(p1.getBench().contains(activeAeg), "Old Active Aegislash should be on Bench");
    }

    @Test
    @DisplayName("Stance Change — no Benched Aegislash throws RuleViolationException")
    void stanceChange_noBenchedAegislash_throws() {
        ActionDispatcher dispatcher = dispatcher();
        GameState.PlayerState p1 = state.getPlayer1();

        PokemonCard aegislash = pokemonCard("xy1-85", "Aegislash");
        p1.setActivePokemon(pip(aegislash));
        // No Aegislash on bench

        assertThrows(RuleViolationException.class, () ->
                dispatcher.dispatch(new UseAbilityAction("g", "p1", -1, "Stance Change", null), state, e -> {}));
    }

    // ── Registry presence — REUSE_AS_IS + new cards ──────────────────────────

    @Test @DisplayName("Skarmory-EX xy1-80 — no passive/ability entry (vanilla EX, rule-box only)")
    void skarmoryEx_xy1_80_noPassiveNeeded() {
        // Skarmory-EX attacks use standard primitives; no special passive registered
        assertTrue(registry.forPassive("xy1-80").isEmpty());
    }

    @Test @DisplayName("Dialga-EX bw10-65 — passive registered")
    void diaglaEx_bw10_65_passiveRegistered() {
        assertTrue(registry.forPassive("bw10-65").isPresent());
    }

    @Test @DisplayName("Dialga-EX bw10-99 FA — same passive as bw10-65")
    void diaglaEx_bw10_99_passiveRegistered() {
        assertTrue(registry.forPassive("bw10-99").isPresent());
    }

    @Test @DisplayName("Palkia-EX bw10-66 — passive registered")
    void palkiaEx_bw10_66_passiveRegistered() {
        assertTrue(registry.forPassive("bw10-66").isPresent());
    }

    @Test @DisplayName("Palkia-EX bw10-100 FA — same passive as bw10-66")
    void palkiaEx_bw10_100_passiveRegistered() {
        assertTrue(registry.forPassive("bw10-100").isPresent());
    }

    @Test @DisplayName("Aegislash xy1-85 — ability registered (Stance Change)")
    void aegislash_xy1_85_abilityRegistered() {
        assertTrue(registry.forAbility("xy1-85").isPresent());
    }

    @Test @DisplayName("Aegislash xy1-86 — ability registered (Stance Change)")
    void aegislash_xy1_86_abilityRegistered() {
        assertTrue(registry.forAbility("xy1-86").isPresent());
    }

    @Test @DisplayName("Iris bw10-81 — trainer effect registered")
    void iris_bw10_81_trainerRegistered() {
        assertTrue(registry.forTrainer("bw10-81").isPresent());
    }

    @Test @DisplayName("Iris bw10-101 FA — same trainer effect")
    void iris_bw10_101_trainerRegistered() {
        assertTrue(registry.forTrainer("bw10-101").isPresent());
    }

    // ── Resolved IN_REVIEW: bench-targeting attacks (Batch 03 gap) ───────────

    @Test
    @DisplayName("xy1-103 Swellow Drive Off — force switch passive registered")
    void swellow_xy1_103_passiveRegistered() {
        assertTrue(registry.forPassive("xy1-103").isPresent());
    }

    @Test
    @DisplayName("bw10-11 Genesect-EX Red Signal — force switch passive registered")
    void genesectEx_bw10_11_passiveRegistered() {
        assertTrue(registry.forPassive("bw10-11").isPresent());
    }

    @Test
    @DisplayName("bw10-97 Genesect-EX FA — same force switch passive as bw10-11")
    void genesectEx_bw10_97_passiveRegistered() {
        assertTrue(registry.forPassive("bw10-97").isPresent());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private ActionDispatcher dispatcher() {
        RuleValidator rules = mock(RuleValidator.class);
        when(rules.canAttack(any(), any(), anyInt())).thenReturn(ValidationResult.success());
        when(rules.canEvolve(any(), any(), anyInt(), any())).thenReturn(ValidationResult.success());
        when(rules.canUseSupporter(any(), any())).thenReturn(ValidationResult.success());
        when(rules.canAttachEnergy(any(), any())).thenReturn(ValidationResult.success());
        when(rules.canRetreat(any(), any())).thenReturn(ValidationResult.success());
        when(rules.canPlayBasicToBench(any(), any(), any())).thenReturn(ValidationResult.success());
        when(rules.canPlayStadium(any(), any(), any())).thenCallRealMethod();
        StatusEffectManager statusMgr = mock(StatusEffectManager.class);
        KnockoutResolver ko = mock(KnockoutResolver.class);
        TurnManager tm = new TurnManager(statusMgr, ko);
        return new ActionDispatcher(rules, mock(EnergyCostMatcher.class), statusMgr, tm,
                mock(AttackPipeline.class), mock(DamageCalculator.class),
                new CoinFlipper(), ko, registry);
    }

    private AttackContext buildCtx(String atkId, String atkName, String atkPlayer,
                                    String defId, String defName, String defPlayer) {
        PokemonCard atkCard = pokemonCard(atkId, atkName);
        PokemonCard defCard = pokemonCard(defId, defName);
        PokemonInPlay attacker = pip(atkCard);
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
        StatusEffectManager statusMgr = mock(StatusEffectManager.class);

        AttackContext ctx = new AttackContext(state, atkPlayer, 0, e -> {}, calc,
                statusMgr, new CoinFlipper(), new EnergyCostMatcher(), ko);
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

        GameState.PlayerState p1 = new GameState.PlayerState();
        p1.setPlayerId("p1");
        p1.setHand(new ArrayList<>());
        p1.setDeck(new ArrayList<>());
        p1.setDiscardPile(new ArrayList<>());
        p1.setActivePokemon(pip(pokemonCard("p1-active", "Bulbasaur")));
        p1.setBench(new ArrayList<>());
        p1.setHasPlayedFirstTurn(true);
        List<ar.edu.utn.frc.tup.piii.models.Card> prizes1 = new ArrayList<>();
        for (int i = 0; i < 6; i++) prizes1.add(pokemonCard("prize", "Prize"));
        p1.setPrizeCards(prizes1);

        GameState.PlayerState p2 = new GameState.PlayerState();
        p2.setPlayerId("p2");
        p2.setHand(new ArrayList<>());
        p2.setDeck(new ArrayList<>());
        p2.setDiscardPile(new ArrayList<>());
        p2.setActivePokemon(pip(pokemonCard("p2-active", "Charmander")));
        p2.setBench(new ArrayList<>());
        p2.setHasPlayedFirstTurn(true);
        List<ar.edu.utn.frc.tup.piii.models.Card> prizes2 = new ArrayList<>();
        for (int i = 0; i < 6; i++) prizes2.add(pokemonCard("prize", "Prize"));
        p2.setPrizeCards(prizes2);

        s.setPlayer1(p1);
        s.setPlayer2(p2);
        return s;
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

    private EnergyCard energyCard(String name, EnergyType type) {
        EnergyCard e = new EnergyCard();
        e.setName(name);
        e.setEnergyType(type);
        return e;
    }

    private TrainerCard trainerCard(String id, TrainerType type) {
        TrainerCard t = new TrainerCard();
        t.setId(id);
        t.setName(id);
        t.setTrainerType(type);
        return t;
    }

    private PokemonInPlay pip(Card card) {
        PokemonInPlay p = new PokemonInPlay();
        p.setCard(card);
        p.setAttachedEnergies(new ArrayList<>());
        return p;
    }
}
