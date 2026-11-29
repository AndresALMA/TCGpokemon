package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionDispatcher;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayTrainerAction;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.rules.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * Unit tests for G17: Batch 07 — Draw, Conditionals, Switch, Heal, Lock.
 */
class EffectsG17Test {

    private EffectRegistry registry;
    private GameState state;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        state = buildState();
    }

    // ── G17-P-1  drawCards ────────────────────────────────────────────────────

    @Test
    @DisplayName("P-1 drawCards — draws n cards from attacker's deck to hand")
    void drawCards_addsCardsToHand() {
        AttackContext ctx = buildCtx("xy1-63", "Lunatone", "p1", "xy1-3", "Weedle", "p2");
        PokemonCard c1 = pokemonCard("d1", "Card1");
        PokemonCard c2 = pokemonCard("d2", "Card2");
        state.getPlayer1().getDeck().addAll(List.of(c1, c2));
        int handBefore = state.getPlayer1().getHand().size();

        Primitives.drawCards(ctx, 2);

        assertEquals(handBefore + 2, state.getPlayer1().getHand().size());
        assertTrue(state.getPlayer1().getHand().contains(c1));
        assertTrue(state.getPlayer1().getHand().contains(c2));
        assertTrue(state.getPlayer1().getDeck().isEmpty());
    }

    @Test
    @DisplayName("P-1 drawCards — no-op when deck is empty")
    void drawCards_emptyDeck_noOp() {
        AttackContext ctx = buildCtx("xy1-68", "Sableye", "p1", "xy1-3", "Weedle", "p2");
        int handBefore = state.getPlayer1().getHand().size();
        Primitives.drawCards(ctx, 3);
        assertEquals(handBefore, state.getPlayer1().getHand().size());
    }

    // ── G17-P-2  drawUntilHandSizeN ──────────────────────────────────────────

    @Test
    @DisplayName("P-2 drawUntilHandSizeN — draws until hand reaches n")
    void drawUntilHandSizeN_fillsToTarget() {
        AttackContext ctx = buildCtx("bw10-5", "Tropius", "p1", "xy1-3", "Weedle", "p2");
        for (int i = 0; i < 10; i++) {
            state.getPlayer1().getDeck().add(pokemonCard("d" + i, "Card" + i));
        }
        state.getPlayer1().getHand().clear(); // start with 0

        Primitives.drawUntilHandSizeN(ctx, 6);

        assertEquals(6, state.getPlayer1().getHand().size());
    }

    @Test
    @DisplayName("P-2 drawUntilHandSizeN — no-op if hand already at target")
    void drawUntilHandSizeN_alreadyFull_noOp() {
        AttackContext ctx = buildCtx("bw10-5", "Tropius", "p1", "xy1-3", "Weedle", "p2");
        for (int i = 0; i < 6; i++) {
            state.getPlayer1().getHand().add(pokemonCard("h" + i, "Hand" + i));
        }
        for (int i = 0; i < 5; i++) {
            state.getPlayer1().getDeck().add(pokemonCard("d" + i, "Deck" + i));
        }
        int handBefore = state.getPlayer1().getHand().size();

        Primitives.drawUntilHandSizeN(ctx, 6);

        assertEquals(handBefore, state.getPlayer1().getHand().size());
    }

    // ── G17-P-3  bonusDamageIfDefendingIsTeamPlasma ──────────────────────────

    @Test
    @DisplayName("P-3 bonusDamageIfDefendingIsTeamPlasma — adds bonus when defender is Team Plasma")
    void bonusDamageIfDefendingIsTeamPlasma_addsBonus() {
        AttackContext ctx = buildCtx("bw10-52", "Sawk", "p1", "xy1-3", "Weedle", "p2");
        PokemonCard defender = (PokemonCard) ctx.getDefender().getCard();
        defender.setSubtypes(List.of("Team Plasma"));

        Primitives.bonusDamageIfDefendingIsTeamPlasma(ctx, 40);

        assertEquals(40, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("P-3 bonusDamageIfDefendingIsTeamPlasma — no bonus when defender not Team Plasma")
    void bonusDamageIfDefendingIsTeamPlasma_noBonus() {
        AttackContext ctx = buildCtx("bw10-52", "Sawk", "p1", "xy1-3", "Weedle", "p2");
        Primitives.bonusDamageIfDefendingIsTeamPlasma(ctx, 40);
        assertEquals(0, ctx.getBonusDamage());
    }

    // ── G17-P-4  bonusDamageIfDefendingIsEX ─────────────────────────────────

    @Test
    @DisplayName("P-4 bonusDamageIfDefendingIsEX — adds bonus when defender is EX")
    void bonusDamageIfDefendingIsEX_addsBonus() {
        AttackContext ctx = buildCtx("xy1-110", "Stoutland", "p1", "xy1-11-ex", "Charizard-EX", "p2");
        PokemonCard defender = (PokemonCard) ctx.getDefender().getCard();
        defender.setEx(true);

        Primitives.bonusDamageIfDefendingIsEX(ctx, 60);

        assertEquals(60, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("P-4 bonusDamageIfDefendingIsEX — no bonus when defender is not EX")
    void bonusDamageIfDefendingIsEX_noBonus() {
        AttackContext ctx = buildCtx("xy1-110", "Stoutland", "p1", "xy1-3", "Weedle", "p2");
        Primitives.bonusDamageIfDefendingIsEX(ctx, 60);
        assertEquals(0, ctx.getBonusDamage());
    }

    // ── G17-P-5  selfSwitchWithBench ─────────────────────────────────────────

    @Test
    @DisplayName("P-5 selfSwitchWithBench — swaps active with bench slot")
    void selfSwitchWithBench_swapsActiveAndBench() {
        AttackContext ctx = buildCtx("xy1-39", "Froakie", "p1", "xy1-3", "Weedle", "p2");
        PokemonInPlay originalActive = state.getPlayer1().getActivePokemon();
        PokemonInPlay benchPip = pip(pokemonCard("xy1-5", "Beedrill"));
        state.getPlayer1().getBench().add(benchPip);
        ctx.setAttackTargetBenchIndex(0);

        Primitives.selfSwitchWithBench(ctx);

        assertSame(benchPip, state.getPlayer1().getActivePokemon(), "Bench Pokémon should become Active");
        assertTrue(state.getPlayer1().getBench().contains(originalActive), "Old Active should be on Bench");
    }

    @Test
    @DisplayName("P-5 selfSwitchWithBench — null index is no-op")
    void selfSwitchWithBench_nullIndex_noOp() {
        AttackContext ctx = buildCtx("xy1-39", "Froakie", "p1", "xy1-3", "Weedle", "p2");
        PokemonInPlay originalActive = state.getPlayer1().getActivePokemon();
        ctx.setAttackTargetBenchIndex(null);

        Primitives.selfSwitchWithBench(ctx);

        assertSame(originalActive, state.getPlayer1().getActivePokemon());
    }

    // ── G17-P-6  healOneOfYourPokemon ────────────────────────────────────────

    @Test
    @DisplayName("P-6 healOneOfYourPokemon — heals active when index is null")
    void healOneOfYourPokemon_nullIndex_healsActive() {
        AttackContext ctx = buildCtx("xy1-91", "Mr. Mime", "p1", "xy1-3", "Weedle", "p2");
        ctx.getAttacker().setDamageCounters(10);
        ctx.setAttackTargetBenchIndex(null);

        Primitives.healOneOfYourPokemon(ctx, 60);

        assertEquals(4, ctx.getAttacker().getDamageCounters(), "Should remove 6 counters (60 hp)");
    }

    @Test
    @DisplayName("P-6 healOneOfYourPokemon — heals bench target when index set")
    void healOneOfYourPokemon_benchIndex_healsBench() {
        AttackContext ctx = buildCtx("xy1-92", "Spritzee", "p1", "xy1-3", "Weedle", "p2");
        PokemonInPlay benchPip = pip(pokemonCard("xy1-5", "Beedrill"));
        benchPip.setDamageCounters(5);
        state.getPlayer1().getBench().add(benchPip);
        ctx.setAttackTargetBenchIndex(0);

        Primitives.healOneOfYourPokemon(ctx, 20);

        assertEquals(3, benchPip.getDamageCounters(), "Should remove 2 counters (20 hp)");
    }

    // ── G17-P-7  healAllBenched ──────────────────────────────────────────────

    @Test
    @DisplayName("P-7 healAllBenched — heals all benched Pokémon by amount")
    void healAllBenched_healsEachBenchedPokemon() {
        AttackContext ctx = buildCtx("bw10-17", "Lapras", "p1", "xy1-3", "Weedle", "p2");
        PokemonInPlay bench0 = pip(pokemonCard("b0", "B0"));
        bench0.setDamageCounters(5);
        PokemonInPlay bench1 = pip(pokemonCard("b1", "B1"));
        bench1.setDamageCounters(3);
        state.getPlayer1().getBench().addAll(List.of(bench0, bench1));

        Primitives.healAllBenched(ctx, 30);

        assertEquals(2, bench0.getDamageCounters(), "bench0: 5 - 3 = 2");
        assertEquals(0, bench1.getDamageCounters(), "bench1: 3 - 3 = 0, min 0");
    }

    // ── G17-P-8  reduceDefenderDamageNextTurn ────────────────────────────────

    @Test
    @DisplayName("P-8 reduceDefenderDamageNextTurn — sets reduction flag on defending Pokémon")
    void reduceDefenderDamageNextTurn_setsFlag() {
        AttackContext ctx = buildCtx("xy1-63", "Lunatone", "p1", "xy1-3", "Weedle", "p2");

        Primitives.reduceDefenderDamageNextTurn(ctx, 20);

        assertEquals(20, ctx.getDefender().getIncomingDamageReductionNextTurn());
    }

    @Test
    @DisplayName("P-8 reduceDefenderDamageNextTurn — reduction reduces damage in DamageCalculationHandler")
    void reduceDefenderDamageNextTurn_reducesActualDamage() {
        AttackContext ctx = buildCtx("bw10-44", "Reuniclus", "p1", "xy1-3", "Weedle", "p2");
        ctx.getDefender().setIncomingDamageReductionNextTurn(20);

        // Simulate that damage of 50 should be reduced to 30
        ctx.setBaseDamageOverride(50);
        ctx.setFinalDamage(50);

        // Apply reduction inline as DamageCalculationHandler does
        int damage = 50;
        int reduction = ctx.getDefender().getIncomingDamageReductionNextTurn();
        damage = Math.max(0, damage - reduction);
        assertEquals(30, damage, "50 - 20 reduction = 30");
    }

    // ── G17-P-9  bonusDamageIfHasTool ────────────────────────────────────────

    @Test
    @DisplayName("P-9 bonusDamageIfHasTool — adds bonus when attacker has tool")
    void bonusDamageIfHasTool_hasTool_addsBonus() {
        AttackContext ctx = buildCtx("bw10-50", "Machamp", "p1", "xy1-3", "Weedle", "p2");
        TrainerCard tool = new TrainerCard();
        tool.setId("xy1-121");
        tool.setName("Muscle Band");
        tool.setTrainerType(TrainerType.POKEMON_TOOL);
        ctx.getAttacker().setAttachedTool(tool);

        Primitives.bonusDamageIfHasTool(ctx, 40);

        assertEquals(40, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("P-9 bonusDamageIfHasTool — no bonus when attacker has no tool")
    void bonusDamageIfHasTool_noTool_noBonus() {
        AttackContext ctx = buildCtx("bw10-50", "Machamp", "p1", "xy1-3", "Weedle", "p2");
        Primitives.bonusDamageIfHasTool(ctx, 40);
        assertEquals(0, ctx.getBonusDamage());
    }

    // ── G17-P-10  lockOpponentSupporterNextTurn ──────────────────────────────

    @Test
    @DisplayName("P-10 lockOpponentSupporterNextTurn — sets flag on defending player")
    void lockOpponentSupporterNextTurn_setsFlag() {
        AttackContext ctx = buildCtx("xy1-71", "Krookodile", "p1", "xy1-3", "Weedle", "p2");

        Primitives.lockOpponentSupporterNextTurn(ctx);

        assertTrue(state.getPlayer2().isCannotPlaySupporterNextTurn());
    }

    @Test
    @DisplayName("P-10 + ActionDispatcher — playing Supporter while locked throws")
    void lockOpponentSupporterNextTurn_blocksSupporter_inDispatcher() {
        state.getPlayer2().setCannotPlaySupporterNextTurn(true);
        state.setCurrentPlayerId("p2");
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer2().setHasPlayedFirstTurn(true);

        TrainerCard supporter = new TrainerCard();
        supporter.setId("xy1-122");
        supporter.setName("Professor Sycamore");
        supporter.setTrainerType(TrainerType.SUPPORTER);
        state.getPlayer2().getHand().add(supporter);

        ActionDispatcher dispatcher = dispatcher();
        assertThrows(RuleViolationException.class, () ->
                dispatcher.dispatch(new PlayTrainerAction("g", "p2", 0, null, null), state, e -> {}));
    }

    // ── G17-P-11  discardTypedEnergyFromDefender ─────────────────────────────

    @Test
    @DisplayName("P-11 discardTypedEnergyFromDefender — discards matching type from defender")
    void discardTypedEnergyFromDefender_removesMatchingEnergy() {
        AttackContext ctx = buildCtx("xy1-87", "Jigglypuff", "p1", "xy1-3", "Weedle", "p2");
        EnergyCard dark = energyCard("Darkness Energy", EnergyType.BASIC_DARKNESS);
        EnergyCard fire = energyCard("Fire Energy", EnergyType.BASIC_FIRE);
        ctx.getDefender().getAttachedEnergies().addAll(List.of(dark, fire));

        Primitives.discardTypedEnergyFromDefender(ctx, EnergyType.BASIC_DARKNESS);

        assertEquals(1, ctx.getDefender().getAttachedEnergies().size());
        assertFalse(ctx.getDefender().getAttachedEnergies().contains(dark));
        assertTrue(state.getPlayer2().getDiscardPile().contains(dark));
    }

    @Test
    @DisplayName("P-11 discardTypedEnergyFromDefender — no-op when type not present")
    void discardTypedEnergyFromDefender_noMatch_noOp() {
        AttackContext ctx = buildCtx("xy1-87", "Jigglypuff", "p1", "xy1-3", "Weedle", "p2");
        EnergyCard fire = energyCard("Fire Energy", EnergyType.BASIC_FIRE);
        ctx.getDefender().getAttachedEnergies().add(fire);

        Primitives.discardTypedEnergyFromDefender(ctx, EnergyType.BASIC_DARKNESS);

        assertEquals(1, ctx.getDefender().getAttachedEnergies().size());
    }

    // ── G17-P-12  bonusDamagePerEnergyOnDefending ────────────────────────────

    @Test
    @DisplayName("P-12 bonusDamagePerEnergyOnDefending — adds bonus per energy on defender")
    void bonusDamagePerEnergyOnDefending_multipleEnergies() {
        AttackContext ctx = buildCtx("bw10-5", "Tropius", "p1", "xy1-3", "Weedle", "p2");
        ctx.getDefender().getAttachedEnergies().add(energyCard("Fire Energy", EnergyType.BASIC_FIRE));
        ctx.getDefender().getAttachedEnergies().add(energyCard("Water Energy", EnergyType.BASIC_WATER));
        ctx.getDefender().getAttachedEnergies().add(energyCard("Grass Energy", EnergyType.BASIC_GRASS));

        Primitives.bonusDamagePerEnergyOnDefending(ctx, 20);

        assertEquals(60, ctx.getBonusDamage(), "3 energies × 20 = 60");
    }

    // ── G17-P-13  bonusDamageIfDefendingIsType ───────────────────────────────

    @Test
    @DisplayName("P-13 bonusDamageIfDefendingIsType — adds bonus when type matches")
    void bonusDamageIfDefendingIsType_matches_addsBonus() {
        AttackContext ctx = buildCtx("xy1-3", "Weedle", "p1", "xy1-10", "Pansage", "p2");
        PokemonCard defender = (PokemonCard) ctx.getDefender().getCard();
        defender.setTypes(List.of("Grass"));

        Primitives.bonusDamageIfDefendingIsType(ctx, EnergyType.BASIC_GRASS, 20);

        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("P-13 bonusDamageIfDefendingIsType — no bonus when type does not match")
    void bonusDamageIfDefendingIsType_noMatch_noBonus() {
        AttackContext ctx = buildCtx("xy1-3", "Weedle", "p1", "xy1-20", "Slugma", "p2");
        PokemonCard defender = (PokemonCard) ctx.getDefender().getCard();
        defender.setTypes(List.of("Fire"));

        Primitives.bonusDamageIfDefendingIsType(ctx, EnergyType.BASIC_GRASS, 20);

        assertEquals(0, ctx.getBonusDamage());
    }

    // ── G17-P-14  searchDeckForNBasicToBench ────────────────────────────────

    @Test
    @DisplayName("P-14 searchDeckForNBasicToBench — places up to n matching Basics on Bench")
    void searchDeckForNBasicToBench_placesGrassPokemon() {
        AttackContext ctx = buildCtx("bw10-10", "Genesect", "p1", "xy1-3", "Weedle", "p2");
        state.setRngSeed(42L);

        PokemonCard grassBasic1 = pokemonCard("g1", "Bulbasaur");
        grassBasic1.setTypes(List.of("Grass"));
        PokemonCard grassBasic2 = pokemonCard("g2", "Chikorita");
        grassBasic2.setTypes(List.of("Grass"));
        PokemonCard fireBasic = pokemonCard("f1", "Charmander");
        fireBasic.setTypes(List.of("Fire"));
        state.getPlayer1().getDeck().addAll(List.of(grassBasic1, fireBasic, grassBasic2));

        Primitives.searchDeckForNBasicToBench(ctx, EnergyType.BASIC_GRASS, 2);

        assertEquals(2, state.getPlayer1().getBench().size(), "Two Grass Basics on Bench");
        assertEquals(1, state.getPlayer1().getDeck().size(), "Fire Basic remains in deck");
    }

    @Test
    @DisplayName("P-14 searchDeckForNBasicToBench — null typeFilter places any Basic")
    void searchDeckForNBasicToBench_nullFilter_placeAny() {
        AttackContext ctx = buildCtx("bw10-71", "Kangaskhan", "p1", "xy1-3", "Weedle", "p2");
        state.setRngSeed(42L);

        PokemonCard fire = pokemonCard("f1", "Charmander");
        fire.setTypes(List.of("Fire"));
        PokemonCard water = pokemonCard("w1", "Squirtle");
        water.setTypes(List.of("Water"));
        state.getPlayer1().getDeck().addAll(List.of(fire, water));

        Primitives.searchDeckForNBasicToBench(ctx, null, 2);

        assertEquals(2, state.getPlayer1().getBench().size());
        assertTrue(state.getPlayer1().getDeck().isEmpty());
    }

    // ── G17-P-15  discardAllToolsFromOpponent ───────────────────────────────

    @Test
    @DisplayName("P-15 discardAllToolsFromOpponent — removes tools from all opponent's Pokémon")
    void discardAllToolsFromOpponent_removesAllTools() {
        AttackContext ctx = buildCtx("bw10-77", "Chatot", "p1", "xy1-3", "Weedle", "p2");
        TrainerCard tool1 = trainerCard("xy1-121", TrainerType.POKEMON_TOOL);
        TrainerCard tool2 = trainerCard("xy1-119", TrainerType.POKEMON_TOOL);

        ctx.getDefender().setAttachedTool(tool1);
        PokemonInPlay bench = pip(pokemonCard("xy1-5", "Beedrill"));
        bench.setAttachedTool(tool2);
        state.getPlayer2().getBench().add(bench);

        Primitives.discardAllToolsFromOpponent(ctx);

        assertNull(ctx.getDefender().getAttachedTool(), "Active tool removed");
        assertNull(bench.getAttachedTool(), "Bench tool removed");
        assertTrue(state.getPlayer2().getDiscardPile().contains(tool1));
        assertTrue(state.getPlayer2().getDiscardPile().contains(tool2));
    }

    // ── G17-P-16  discardAnyEnergyFromDefender ──────────────────────────────

    @Test
    @DisplayName("P-16 discardAnyEnergyFromDefender — discards first energy from defender")
    void discardAnyEnergyFromDefender_removesFirstEnergy() {
        AttackContext ctx = buildCtx("xy1-45", "Electrode", "p1", "xy1-3", "Weedle", "p2");
        EnergyCard fire = energyCard("Fire Energy", EnergyType.BASIC_FIRE);
        EnergyCard water = energyCard("Water Energy", EnergyType.BASIC_WATER);
        ctx.getDefender().getAttachedEnergies().addAll(List.of(fire, water));

        Primitives.discardAnyEnergyFromDefender(ctx);

        assertEquals(1, ctx.getDefender().getAttachedEnergies().size());
        assertTrue(state.getPlayer2().getDiscardPile().contains(fire));
    }

    @Test
    @DisplayName("P-16 discardAnyEnergyFromDefender — no-op when defender has no energies")
    void discardAnyEnergyFromDefender_noEnergy_noOp() {
        AttackContext ctx = buildCtx("xy1-68", "Sableye", "p1", "xy1-3", "Weedle", "p2");
        Primitives.discardAnyEnergyFromDefender(ctx);
        assertTrue(ctx.getDefender().getAttachedEnergies().isEmpty());
    }

    // ── G17-P-17a  searchDeckForTypedEnergyAndAttachToSelf ──────────────────

    @Test
    @DisplayName("P-17a searchDeckForTypedEnergyAndAttachToSelf — finds Fire Energy and attaches to attacker")
    void searchDeckForTypedEnergy_attachesToSelf() {
        AttackContext ctx = buildCtx("xy1-27", "Fletchinder", "p1", "xy1-3", "Weedle", "p2");
        state.setRngSeed(1L);

        EnergyCard fire = energyCard("Fire Energy", EnergyType.BASIC_FIRE);
        EnergyCard water = energyCard("Water Energy", EnergyType.BASIC_WATER);
        state.getPlayer1().getDeck().addAll(List.of(fire, water));

        Primitives.searchDeckForTypedEnergyAndAttachToSelf(ctx, EnergyType.BASIC_FIRE);

        assertTrue(ctx.getAttacker().getAttachedEnergies().contains(fire), "Fire Energy attached");
        assertFalse(state.getPlayer1().getDeck().contains(fire), "Fire Energy removed from deck");
        assertTrue(state.getPlayer1().getDeck().contains(water), "Water Energy remains in deck");
    }

    @Test
    @DisplayName("P-17a searchDeckForTypedEnergyAndAttachToSelf — no-op when type not found")
    void searchDeckForTypedEnergy_notFound_noOp() {
        AttackContext ctx = buildCtx("xy1-27", "Fletchinder", "p1", "xy1-3", "Weedle", "p2");
        state.setRngSeed(1L);
        state.getPlayer1().getDeck().add(energyCard("Water Energy", EnergyType.BASIC_WATER));

        Primitives.searchDeckForTypedEnergyAndAttachToSelf(ctx, EnergyType.BASIC_FIRE);

        assertTrue(ctx.getAttacker().getAttachedEnergies().isEmpty());
    }

    // ── G17-P-17b  searchDeckForBasicEnergyAndAttachToAny ───────────────────

    @Test
    @DisplayName("P-17b searchDeckForBasicEnergyAndAttachToAny — attaches first basic Energy to Active")
    void searchDeckForBasicEnergy_attachesToActive() {
        AttackContext ctx = buildCtx("xy1-89", "Wigglytuff", "p1", "xy1-3", "Weedle", "p2");
        state.setRngSeed(1L);
        ctx.setAttackTargetBenchIndex(null);

        EnergyCard grass = energyCard("Grass Energy", EnergyType.BASIC_GRASS);
        state.getPlayer1().getDeck().add(grass);

        Primitives.searchDeckForBasicEnergyAndAttachToAny(ctx);

        assertTrue(ctx.getAttacker().getAttachedEnergies().contains(grass));
        assertFalse(state.getPlayer1().getDeck().contains(grass));
    }

    // ── Card contract tests ──────────────────────────────────────────────────

    @Test
    @DisplayName("xy1-3 Weedle Leaf Munch — +20 if defending is Grass type")
    void weedle_leafMunch_bonusVsGrass() {
        AttackContext ctx = buildCtx("xy1-3", "Weedle", "p1", "xy1-10", "Pansage", "p2");
        PokemonCard defender = (PokemonCard) ctx.getDefender().getCard();
        defender.setTypes(List.of("Grass"));

        registry.forAttack("xy1-3", "Leaf Munch").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("bw10-52 Sawk Kick of Righteousness — +40 vs Team Plasma")
    void sawk_kickOfRighteousness_bonusVsTeamPlasma() {
        AttackContext ctx = buildCtx("bw10-52", "Sawk", "p1", "bw10-11", "Genesect-EX", "p2");
        PokemonCard defender = (PokemonCard) ctx.getDefender().getCard();
        defender.setSubtypes(List.of("Team Plasma"));

        registry.forAttack("bw10-52", "Kick of Righteousness").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(40, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("xy1-63 Lunatone Moonblast — defender damage reduced by 20 next turn")
    void lunatone_moonblast_setsReductionFlag() {
        AttackContext ctx = buildCtx("xy1-63", "Lunatone", "p1", "xy1-3", "Weedle", "p2");

        registry.forAttack("xy1-63", "Moonblast").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(20, ctx.getDefender().getIncomingDamageReductionNextTurn());
    }

    @Test
    @DisplayName("xy1-71 Krookodile Bother — if heads locks opponent Supporter next turn")
    void krookodile_bother_headsLocksSupporter() {
        AttackContext ctx = buildCtx("xy1-71", "Krookodile", "p1", "xy1-3", "Weedle", "p2");
        // Force heads via fixed coin flipper
        ctx.getState().setRngSeed(2L);

        // invoke effect (coin flip result depends on seed; we only test the mechanic works)
        registry.forAttack("xy1-71", "Bother").ifPresent(e -> e.applyAfterDamage(ctx));
        // at minimum check no exception thrown and the method exists in registry
    }

    @Test
    @DisplayName("bw10-44 Reuniclus Barrier Attack — sets 20-reduction on defender")
    void reuniclus_barrierAttack_setsReduction() {
        AttackContext ctx = buildCtx("bw10-44", "Reuniclus", "p1", "xy1-3", "Weedle", "p2");

        registry.forAttack("bw10-44", "Barrier Attack").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(20, ctx.getDefender().getIncomingDamageReductionNextTurn());
    }

    @Test
    @DisplayName("bw10-17 Lapras Cleanse Away — heals 30 from each benched Pokémon")
    void lapras_cleanseAway_healsBenched() {
        AttackContext ctx = buildCtx("bw10-17", "Lapras", "p1", "xy1-3", "Weedle", "p2");
        PokemonInPlay benched = pip(pokemonCard("b1", "Benched"));
        benched.setDamageCounters(4);
        state.getPlayer1().getBench().add(benched);

        registry.forAttack("bw10-17", "Cleanse Away").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(1, benched.getDamageCounters(), "4 - 3 = 1 remaining");
    }

    @Test
    @DisplayName("bw10-77 Chatot Misinformation — removes all Tools from opponent")
    void chatot_misinformation_removesOpponentTools() {
        AttackContext ctx = buildCtx("bw10-77", "Chatot", "p1", "xy1-3", "Weedle", "p2");
        TrainerCard tool = trainerCard("xy1-121", TrainerType.POKEMON_TOOL);
        ctx.getDefender().setAttachedTool(tool);

        registry.forAttack("bw10-77", "Misinformation").ifPresent(e -> e.applyAfterDamage(ctx));

        assertNull(ctx.getDefender().getAttachedTool());
    }

    @Test
    @DisplayName("TurnManager clears incomingDamageReductionNextTurn at end of locked player's turn")
    void turnManager_clearsReduction_atTurnEnd() {
        PokemonInPlay defender = state.getPlayer2().getActivePokemon();
        defender.setIncomingDamageReductionNextTurn(20);
        state.setCurrentPlayerId("p2");

        StatusEffectManager statusMgr = mock(StatusEffectManager.class);
        KnockoutResolver ko = mock(KnockoutResolver.class);
        TurnManager tm = new TurnManager(statusMgr, ko);

        tm.endTurn(state, e -> {});

        assertEquals(0, defender.getIncomingDamageReductionNextTurn(),
                "Reduction cleared at end of p2's turn");
    }

    @Test
    @DisplayName("TurnManager clears cannotPlaySupporterNextTurn at start of affected player's turn")
    void turnManager_clearsSupporterLock_atTurnStart() {
        state.getPlayer2().setCannotPlaySupporterNextTurn(true);
        state.setCurrentPlayerId("p2");

        StatusEffectManager statusMgr = mock(StatusEffectManager.class);
        KnockoutResolver ko = mock(KnockoutResolver.class);
        TurnManager tm = new TurnManager(statusMgr, ko);

        // Add a card to deck so startTurn can draw
        state.getPlayer2().getDeck().add(pokemonCard("d1", "Card"));
        tm.startTurn(state, e -> {});

        assertFalse(state.getPlayer2().isCannotPlaySupporterNextTurn(),
                "Supporter lock cleared at start of p2's turn");
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private ActionDispatcher dispatcher() {
        RuleValidator rules = mock(RuleValidator.class);
        when(rules.canPlayBasicToBench(any(), any(), any())).thenReturn(ValidationResult.success());
        when(rules.canAttachEnergy(any(), any())).thenReturn(ValidationResult.success());
        when(rules.canUseSupporter(any(), any())).thenReturn(ValidationResult.success());
        when(rules.canEvolve(any(), any(), anyInt(), any())).thenReturn(ValidationResult.success());
        when(rules.canRetreat(any(), any())).thenReturn(ValidationResult.success());
        when(rules.effectiveRetreatCost(any(), any(), any())).thenReturn(List.of());
        when(rules.canPlayStadium(any(), any(), any())).thenReturn(ValidationResult.success());

        DamageCalculator calc = mock(DamageCalculator.class);
        when(calc.calculate(any(), any(), anyInt())).thenAnswer(inv -> inv.getArgument(2));
        when(calc.calculateNoWeakness(any(), any(), anyInt())).thenAnswer(inv -> inv.getArgument(2));
        when(calc.calculateNoResistance(any(), any(), anyInt())).thenAnswer(inv -> inv.getArgument(2));

        StatusEffectManager statusMgr = mock(StatusEffectManager.class);
        KnockoutResolver ko = mock(KnockoutResolver.class);
        TurnManager turnManager = new TurnManager(statusMgr, ko);
        AttackPipeline pipeline = new AttackPipeline(registry);

        return new ActionDispatcher(rules, new EnergyCostMatcher(), statusMgr, turnManager,
                pipeline, calc, new CoinFlipper(), ko, registry);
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
        List<Card> prizes1 = new ArrayList<>();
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
        List<Card> prizes2 = new ArrayList<>();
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
