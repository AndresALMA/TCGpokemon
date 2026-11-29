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
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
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
 * Unit tests for R-series primitives — Batch 09 sv3pt5 71–140.
 */
class EffectsR11Test {

    private EffectRegistry registry;
    private GameState state;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        state = buildState();
        state.setRngSeed(2L);
    }

    // ── Smoke test: REUSE_AS_IS registrations ────────────────────────────────

    @Test
    @DisplayName("batch09_reuseAsIs_registrationSmoke — all 26 REUSE_AS_IS card IDs have registered effects")
    void batch09_reuseAsIs_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-75", "Rock Throw").isPresent(), "sv3pt5-75 Rock Throw");
        assertTrue(registry.forAttack("sv3pt5-76", "Rising Lariat").isPresent(), "sv3pt5-76 Rising Lariat");
        assertTrue(registry.forAttack("sv3pt5-76", "Rock Wrecker").isPresent(), "sv3pt5-76 Rock Wrecker");
        assertTrue(registry.forAttack("sv3pt5-77", "Flaming Dash").isPresent(), "sv3pt5-77 Flaming Dash");
        assertTrue(registry.forAttack("sv3pt5-78", "Blaze").isPresent(), "sv3pt5-78 Blaze");
        assertTrue(registry.forAttack("sv3pt5-79", "Amnesia").isPresent(), "sv3pt5-79 Amnesia");
        assertTrue(registry.forAttack("sv3pt5-81", "Thunder Wave").isPresent(), "sv3pt5-81 Thunder Wave");
        assertTrue(registry.forAttack("sv3pt5-83", "Gluttony").isPresent(), "sv3pt5-83 Gluttony");
        assertTrue(registry.forAttack("sv3pt5-84", "Quick Attack").isPresent(), "sv3pt5-84 Quick Attack");
        assertTrue(registry.forAttack("sv3pt5-98", "Clamp").isPresent(), "sv3pt5-98 Clamp");
        assertTrue(registry.forAttack("sv3pt5-99", "Vise Grip").isPresent(), "sv3pt5-99 Vise Grip");
        assertTrue(registry.forAttack("sv3pt5-100", "Tackle").isPresent(), "sv3pt5-100 Tackle");
        assertTrue(registry.forAttack("sv3pt5-102", "Egg Barrage").isPresent(), "sv3pt5-102 Egg Barrage");
        assertTrue(registry.forAttack("sv3pt5-103", "Big Eggsplosion").isPresent(), "sv3pt5-103 Big Eggsplosion");
        assertTrue(registry.forAttack("sv3pt5-105", "Bonemerang").isPresent(), "sv3pt5-105 Bonemerang");
        assertTrue(registry.forAttack("sv3pt5-106", "Stretch Kick").isPresent(), "sv3pt5-106 Stretch Kick");
        assertTrue(registry.forAttack("sv3pt5-108", "Tongue Slap").isPresent(), "sv3pt5-108 Tongue Slap");
        assertTrue(registry.forAttack("sv3pt5-109", "Smog").isPresent(), "sv3pt5-109 Smog");
        assertTrue(registry.forAttack("sv3pt5-115", "Collect").isPresent(), "sv3pt5-115 Collect");
        assertTrue(registry.forAttack("sv3pt5-115", "Tail Smack").isPresent(), "sv3pt5-115 Tail Smack");
        assertTrue(registry.forAttack("sv3pt5-118", "Razor Fin").isPresent(), "sv3pt5-118 Razor Fin");
        assertTrue(registry.forAttack("sv3pt5-119", "Horn Drill").isPresent(), "sv3pt5-119 Horn Drill");
        assertTrue(registry.forAttack("sv3pt5-119", "Aqua Tail").isPresent(), "sv3pt5-119 Aqua Tail");
        assertTrue(registry.forAttack("sv3pt5-129", "Flail").isPresent(), "sv3pt5-129 Flail");
        assertTrue(registry.forAttack("sv3pt5-131", "Ferry").isPresent(), "sv3pt5-131 Ferry");
        assertTrue(registry.forAttack("sv3pt5-134", "Aqua Ring").isPresent(), "sv3pt5-134 Aqua Ring");
        assertTrue(registry.forAttack("sv3pt5-134", "Hydro Pump").isPresent(), "sv3pt5-134 Hydro Pump");
        assertTrue(registry.forAttack("sv3pt5-135", "Pin Missile").isPresent(), "sv3pt5-135 Pin Missile");
        assertTrue(registry.forAttack("sv3pt5-135", "Lightning Slash").isPresent(), "sv3pt5-135 Lightning Slash");
        assertTrue(registry.forAttack("sv3pt5-136", "Flare").isPresent(), "sv3pt5-136 Flare");
        assertTrue(registry.forAttack("sv3pt5-136", "Flame Slash").isPresent(), "sv3pt5-136 Flame Slash");
        assertTrue(registry.forAttack("sv3pt5-140", "Bone Club").isPresent(), "sv3pt5-140 Bone Club");
    }

    // ── R-1: flipUntilTailsOrConfuseIfFirstTails ─────────────────────────────

    @Test
    @DisplayName("R-1 Tentacruel: first flip tails → confuses defender and overrides damage to 0")
    void tentacruel_firstFlipTails_confusesAndZeroDamage() {
        // CoinFlipper with forced tails on first flip
        AttackContext ctx = buildCtxWithFlipper("sv3pt5-73", "Tentacruel", "p1",
                "def", "Tentacool", "p2", forcedFlipper(false));
        registry.forAttack("sv3pt5-73", "Tentacle Jam").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBaseDamageOverride());
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                ctx.getDefender().getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("R-1 Tentacruel: 2 heads before tails → damage override = 2 × 90 = 180")
    void tentacruel_headsBeforeTails_scalesDamage() {
        // Sequence: heads, heads, tails
        AttackContext ctx = buildCtxWithFlipper("sv3pt5-73", "Tentacruel", "p1",
                "def", "Tentacool", "p2", sequenceFlipper(true, true, false));
        registry.forAttack("sv3pt5-73", "Tentacle Jam").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(180, ctx.getBaseDamageOverride());
        assertNotEquals(ExclusiveStatusCondition.CONFUSED,
                ctx.getDefender().getStatusConditions().getExclusiveCondition());
    }

    // ── R-2: reduceIncomingDamageOnSelfNextTurn ───────────────────────────────

    @Test
    @DisplayName("R-2 Geodude Stiffen — sets incomingDamageReductionNextTurn on attacker's slot")
    void stiffen_reducesIncomingDamageOnSelf() {
        AttackContext ctx = buildCtx("sv3pt5-74", "Geodude", "p1", "def", "Caterpie", "p2");
        registry.forAttack("sv3pt5-74", "Stiffen").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(30, ctx.getAttacker().getIncomingDamageReductionNextTurn());
    }

    @Test
    @DisplayName("R-2 TurnManager clears incomingDamageReductionNextTurn on attacker at turn start")
    void turnManager_clearsReduceDamageOnSelf_atTurnStart() {
        state.getPlayer1().getActivePokemon().setIncomingDamageReductionNextTurn(30);
        state.setCurrentPlayerId("p1");
        state.getPlayer1().getDeck().add(pokemonCard("d1", "Squirtle"));

        TurnManager tm = new TurnManager(mock(StatusEffectManager.class), mock(KnockoutResolver.class));
        tm.startTurn(state, e -> {});

        assertEquals(0, state.getPlayer1().getActivePokemon().getIncomingDamageReductionNextTurn());
    }

    @Test
    @DisplayName("R-2 Shellder Shell Press — reduces self incoming damage by 30")
    void shellPress_reducesIncomingDamage30() {
        AttackContext ctx = buildCtx("sv3pt5-90", "Shellder", "p1", "def", "Caterpie", "p2");
        registry.forAttack("sv3pt5-90", "Shell Press").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(30, ctx.getAttacker().getIncomingDamageReductionNextTurn());
    }

    @Test
    @DisplayName("R-2 Cloyster Protect Charge — reduces self incoming damage by 80")
    void protectCharge_reducesIncomingDamage80() {
        AttackContext ctx = buildCtx("sv3pt5-91", "Cloyster", "p1", "def", "Caterpie", "p2");
        registry.forAttack("sv3pt5-91", "Protect Charge").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(80, ctx.getAttacker().getIncomingDamageReductionNextTurn());
    }

    // ── R-3: retrieveNItemCardsFromDiscard ────────────────────────────────────

    @Test
    @DisplayName("R-3 Magneton Junk Magnet: 2 Items in discard → 2 moved to hand")
    void junkMagnet_retrievesItemsFromDiscard() {
        AttackContext ctx = buildCtx("sv3pt5-82", "Magneton", "p1", "def", "Caterpie", "p2");
        TrainerCard item1 = trainerCard("item-1", TrainerType.ITEM);
        TrainerCard item2 = trainerCard("item-2", TrainerType.ITEM);
        state.getPlayer1().getDiscardPile().add(item1);
        state.getPlayer1().getDiscardPile().add(item2);

        registry.forAttack("sv3pt5-82", "Junk Magnet").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(2, state.getPlayer1().getHand().size());
        assertTrue(state.getPlayer1().getDiscardPile().isEmpty());
    }

    @Test
    @DisplayName("R-3 Magneton Junk Magnet: no Items in discard → no-op, no exception")
    void junkMagnet_noItemsInDiscard_noOp() {
        AttackContext ctx = buildCtx("sv3pt5-82", "Magneton", "p1", "def", "Caterpie", "p2");
        // Only non-Item cards in discard
        state.getPlayer1().getDiscardPile().add(trainerCard("supporter-1", TrainerType.SUPPORTER));

        assertDoesNotThrow(() ->
                registry.forAttack("sv3pt5-82", "Junk Magnet").ifPresent(e -> e.applyAfterDamage(ctx)));

        assertTrue(state.getPlayer1().getHand().isEmpty());
    }

    // ── R-4: bonusDamagePerDamageCounterOnSelf ────────────────────────────────

    @Test
    @DisplayName("R-4 Tauros Rage: 3 damage counters on self × 10 = +30 bonus damage")
    void rage_bonusPerDamageCounterOnSelf_withCounters() {
        AttackContext ctx = buildCtx("sv3pt5-128", "Tauros", "p1", "def", "Caterpie", "p2");
        ctx.getAttacker().setDamageCounters(3);

        registry.forAttack("sv3pt5-128", "Rage").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(30, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("R-4 Tauros Rage: self healthy (0 counters) → no bonus")
    void rage_selfHealthy_noBonus() {
        AttackContext ctx = buildCtx("sv3pt5-128", "Tauros", "p1", "def", "Caterpie", "p2");
        ctx.getAttacker().setDamageCounters(0);

        registry.forAttack("sv3pt5-128", "Rage").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBonusDamage());
    }

    // ── R-5: bonusDamageIfSupporterPlayedThisTurn ────────────────────────────

    @Test
    @DisplayName("R-5 Rhydon Charismatic Drill: Giovanni's Charisma played → +140 bonus")
    void rhydon_charismaticDrill_supporterMatch_bonus() {
        AttackContext ctx = buildCtx("sv3pt5-112", "Rhydon", "p1", "def", "Caterpie", "p2");
        state.getPlayer1().setLastSupporterPlayedThisTurn("Giovanni's Charisma");

        registry.forAttack("sv3pt5-112", "Charismatic Drill").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(140, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("R-5 Rhydon Charismatic Drill: different supporter → no bonus")
    void rhydon_charismaticDrill_wrongSupporter_noBonus() {
        AttackContext ctx = buildCtx("sv3pt5-112", "Rhydon", "p1", "def", "Caterpie", "p2");
        state.getPlayer1().setLastSupporterPlayedThisTurn("Erika's Invitation");

        registry.forAttack("sv3pt5-112", "Charismatic Drill").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("R-5 Tangela Tactful Tangling: Erika's Invitation played → +60 bonus")
    void tangela_tactfulTangling_erikaMatch_bonus() {
        AttackContext ctx = buildCtx("sv3pt5-114", "Tangela", "p1", "def", "Caterpie", "p2");
        state.getPlayer1().setLastSupporterPlayedThisTurn("Erika's Invitation");

        registry.forAttack("sv3pt5-114", "Tactful Tangling").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(60, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("R-5 Tangela Tactful Tangling: wrong supporter → no bonus")
    void tangela_tactfulTangling_wrongSupporter_noBonus() {
        AttackContext ctx = buildCtx("sv3pt5-114", "Tangela", "p1", "def", "Caterpie", "p2");
        state.getPlayer1().setLastSupporterPlayedThisTurn("Giovanni's Charisma");

        registry.forAttack("sv3pt5-114", "Tactful Tangling").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("S-2 ActionDispatcher-style: setting lastSupporterPlayedThisTurn works on PlayerState")
    void rhydon_actionDispatcher_recordsSupporter() {
        state.getPlayer1().setLastSupporterPlayedThisTurn("Giovanni's Charisma");

        assertEquals("Giovanni's Charisma", state.getPlayer1().getLastSupporterPlayedThisTurn());
    }

    @Test
    @DisplayName("S-2 TurnManager clears lastSupporterPlayedThisTurn at turn start")
    void turnManager_clearsSupporterPlayed_atTurnStart() {
        state.getPlayer1().setLastSupporterPlayedThisTurn("Giovanni's Charisma");
        state.setCurrentPlayerId("p1");
        state.getPlayer1().getDeck().add(pokemonCard("d1", "Squirtle"));

        TurnManager tm = new TurnManager(mock(StatusEffectManager.class), mock(KnockoutResolver.class));
        tm.startTurn(state, e -> {});

        assertNull(state.getPlayer1().getLastSupporterPlayedThisTurn());
    }

    // ── R-6: bonusDamageIfMorePrizesThanOpponent ──────────────────────────────

    @Test
    @DisplayName("R-6 Pinsir Reckless Throw: attacker has more prizes → +bonus")
    void bonusDamageIfMorePrizesThanOpponent_more() {
        AttackContext ctx = buildCtx("sv3pt5-127", "Pinsir", "p1", "def", "Caterpie", "p2");
        // p1 has 5 prizes, p2 has 3 prizes
        state.getPlayer1().setPrizeCards(prizeList(5));
        state.getPlayer2().setPrizeCards(prizeList(3));

        registry.forAttack("sv3pt5-127", "Reckless Throw").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(80, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("R-6 Pinsir Reckless Throw: equal prizes → no bonus")
    void bonusDamageIfMorePrizesThanOpponent_equal() {
        AttackContext ctx = buildCtx("sv3pt5-127", "Pinsir", "p1", "def", "Caterpie", "p2");
        state.getPlayer1().setPrizeCards(prizeList(4));
        state.getPlayer2().setPrizeCards(prizeList(4));

        registry.forAttack("sv3pt5-127", "Reckless Throw").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("R-6 Pinsir Reckless Throw: fewer prizes → no bonus")
    void bonusDamageIfMorePrizesThanOpponent_fewer() {
        AttackContext ctx = buildCtx("sv3pt5-127", "Pinsir", "p1", "def", "Caterpie", "p2");
        state.getPlayer1().setPrizeCards(prizeList(3));
        state.getPlayer2().setPrizeCards(prizeList(5));

        registry.forAttack("sv3pt5-127", "Reckless Throw").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBonusDamage());
    }

    // ── R-7: knockOutDefenderIfAsleep ────────────────────────────────────────

    @Test
    @DisplayName("R-7 Jynx ex Heart-Stopping Kiss: defender ASLEEP → damage counters set to hp/10")
    void knockOutDefenderIfAsleep_asleep() {
        AttackContext ctx = buildCtx("sv3pt5-124", "Jynx ex", "p1", "def", "Caterpie", "p2");
        PokemonCard defCard = (PokemonCard) ctx.getDefender().getCard();
        defCard.setHp(100);
        StatusEffectManager statusMgr = new StatusEffectManager(new CoinFlipper(), registry);
        statusMgr.applyExclusive(ctx.getDefender(), ExclusiveStatusCondition.ASLEEP, 1);

        registry.forAttack("sv3pt5-124", "Heart-Stopping Kiss").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(10, ctx.getDefender().getDamageCounters()); // 100/10 = 10
    }

    @Test
    @DisplayName("R-7 Jynx ex Heart-Stopping Kiss: defender not Asleep → no-op")
    void knockOutDefenderIfAsleep_notAsleep() {
        AttackContext ctx = buildCtx("sv3pt5-124", "Jynx ex", "p1", "def", "Caterpie", "p2");
        ctx.getDefender().setDamageCounters(0);

        registry.forAttack("sv3pt5-124", "Heart-Stopping Kiss").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(0, ctx.getDefender().getDamageCounters());
    }

    // ── R-8: bonusDamageIfNamedPokemonOnBench ────────────────────────────────

    @Test
    @DisplayName("R-8 Electabuzz Electro Combo: Magmar on attacker's bench → +80 bonus")
    void electroCombo_magmarOnBench_bonus() {
        AttackContext ctx = buildCtx("sv3pt5-125", "Electabuzz", "p1", "def", "Caterpie", "p2");
        PokemonInPlay magmar = pip(pokemonCard("magmar-id", "Magmar"));
        state.getPlayer1().getBench().add(magmar);

        registry.forAttack("sv3pt5-125", "Electro Combo").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(80, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("R-8 Electabuzz Electro Combo: no Magmar on bench → no bonus")
    void electroCombo_noBenchMatch_noBonus() {
        AttackContext ctx = buildCtx("sv3pt5-125", "Electabuzz", "p1", "def", "Caterpie", "p2");
        state.getPlayer1().getBench().add(pip(pokemonCard("some-id", "Flareon")));

        registry.forAttack("sv3pt5-125", "Electro Combo").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("R-8 Magmar Flare Combo: Electabuzz on bench → +80 bonus")
    void flareCombo_electabuzzOnBench_bonus() {
        AttackContext ctx = buildCtx("sv3pt5-126", "Magmar", "p1", "def", "Caterpie", "p2");
        state.getPlayer1().getBench().add(pip(pokemonCard("ebuzz-id", "Electabuzz")));

        registry.forAttack("sv3pt5-126", "Flare Combo").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(80, ctx.getBonusDamage());
    }

    // ── R-9: ignoreWeakness ───────────────────────────────────────────────────

    @Test
    @DisplayName("R-9 Swift: sets ignoreWeakness = true on context")
    void swift_ignoresWeakness() {
        AttackContext ctx = buildCtx("sv3pt5-120", "Staryu", "p1", "def", "Caterpie", "p2");

        registry.forAttack("sv3pt5-120", "Swift").ifPresent(e -> e.modifyDamage(ctx));

        assertTrue(ctx.isIgnoreWeakness());
    }

    @Test
    @DisplayName("R-9 Swift: sets ignoreResistance = true on context")
    void swift_ignoresResistance() {
        AttackContext ctx = buildCtx("sv3pt5-120", "Staryu", "p1", "def", "Caterpie", "p2");

        registry.forAttack("sv3pt5-120", "Swift").ifPresent(e -> e.modifyDamage(ctx));

        assertTrue(ctx.isIgnoreResistance());
    }

    // ── R-10: attachTypedEnergyFromDiscardToBenched ───────────────────────────

    @Test
    @DisplayName("R-10 Scyther Helpful Slash: Grass energy in discard → attached to bench slot 0")
    void helpfulSlash_attachesGrassEnergyToBench() {
        AttackContext ctx = buildCtx("sv3pt5-123", "Scyther", "p1", "def", "Caterpie", "p2");
        EnergyCard grass = energyCard("Grass Energy", EnergyType.BASIC_GRASS);
        state.getPlayer1().getDiscardPile().add(grass);
        PokemonInPlay benched = pip(pokemonCard("bench-1", "Bulbasaur"));
        state.getPlayer1().getBench().add(benched);
        ctx.setAttackTargetBenchIndex(0);

        registry.forAttack("sv3pt5-123", "Helpful Slash").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(1, benched.getAttachedEnergies().size());
        assertTrue(state.getPlayer1().getDiscardPile().isEmpty());
    }

    @Test
    @DisplayName("R-10 Scyther Helpful Slash: no Grass energy in discard → no-op")
    void helpfulSlash_noEnergyInDiscard_noOp() {
        AttackContext ctx = buildCtx("sv3pt5-123", "Scyther", "p1", "def", "Caterpie", "p2");
        PokemonInPlay benched = pip(pokemonCard("bench-1", "Bulbasaur"));
        state.getPlayer1().getBench().add(benched);
        ctx.setAttackTargetBenchIndex(0);

        assertDoesNotThrow(() ->
                registry.forAttack("sv3pt5-123", "Helpful Slash").ifPresent(e -> e.applyAfterDamage(ctx)));

        assertEquals(0, benched.getAttachedEnergies().size());
    }

    @Test
    @DisplayName("R-10 Scyther Helpful Slash: attackTargetBenchIndex null → no-op")
    void helpfulSlash_nullIndex_noOp() {
        AttackContext ctx = buildCtx("sv3pt5-123", "Scyther", "p1", "def", "Caterpie", "p2");
        EnergyCard grass = energyCard("Grass Energy", EnergyType.BASIC_GRASS);
        state.getPlayer1().getDiscardPile().add(grass);
        ctx.setAttackTargetBenchIndex(null);

        assertDoesNotThrow(() ->
                registry.forAttack("sv3pt5-123", "Helpful Slash").ifPresent(e -> e.applyAfterDamage(ctx)));

        assertEquals(1, state.getPlayer1().getDiscardPile().size());
    }

    // ── R-11: returnEnergyFromDefenderToOpponentHand ──────────────────────────

    @Test
    @DisplayName("R-11 Omanyte Tentacular Return: energy removed from defender, placed in opponent hand")
    void tentacularReturn_returnsEnergyToOpponentHand() {
        AttackContext ctx = buildCtx("sv3pt5-138", "Omanyte", "p1", "def", "Tentacool", "p2");
        EnergyCard water = energyCard("Water Energy", EnergyType.BASIC_WATER);
        ctx.getDefender().getAttachedEnergies().add(water);

        registry.forAttack("sv3pt5-138", "Tentacular Return").ifPresent(e -> e.applyAfterDamage(ctx));

        assertTrue(ctx.getDefender().getAttachedEnergies().isEmpty());
        assertEquals(1, state.getPlayer2().getHand().size());
        assertSame(water, state.getPlayer2().getHand().get(0));
    }

    @Test
    @DisplayName("R-11 Omanyte Tentacular Return: no energy attached → no-op")
    void tentacularReturn_noEnergy_noOp() {
        AttackContext ctx = buildCtx("sv3pt5-138", "Omanyte", "p1", "def", "Tentacool", "p2");

        assertDoesNotThrow(() ->
                registry.forAttack("sv3pt5-138", "Tentacular Return").ifPresent(e -> e.applyAfterDamage(ctx)));

        assertTrue(state.getPlayer2().getHand().isEmpty());
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private AttackContext buildCtx(String atkId, String atkName, String atkPlayer,
                                    String defId, String defName, String defPlayer) {
        return buildCtxWithFlipper(atkId, atkName, atkPlayer, defId, defName, defPlayer, new CoinFlipper());
    }

    private AttackContext buildCtxWithFlipper(String atkId, String atkName, String atkPlayer,
                                               String defId, String defName, String defPlayer,
                                               CoinFlipper flipper) {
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
        StatusEffectManager statusMgr = new StatusEffectManager(flipper, registry);

        AttackContext ctx = new AttackContext(state, atkPlayer, 0, e -> {}, calc,
                statusMgr, flipper, new EnergyCostMatcher(), ko);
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
        p1.setActivePokemon(pip(pokemonCard("p1-active", "Nidorina")));
        p1.setBench(new ArrayList<>());
        p1.setHasPlayedFirstTurn(true);
        p1.setPrizeCards(prizeList(6));

        GameState.PlayerState p2 = new GameState.PlayerState();
        p2.setPlayerId("p2");
        p2.setHand(new ArrayList<>());
        p2.setDeck(new ArrayList<>());
        p2.setDiscardPile(new ArrayList<>());
        p2.setActivePokemon(pip(pokemonCard("p2-active", "Charmander")));
        p2.setBench(new ArrayList<>());
        p2.setHasPlayedFirstTurn(true);
        p2.setPrizeCards(prizeList(6));

        s.setPlayer1(p1);
        s.setPlayer2(p2);
        return s;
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

    /** Flipper that always returns the given value. */
    private CoinFlipper forcedFlipper(boolean result) {
        CoinFlipper f = mock(CoinFlipper.class);
        when(f.flip(any())).thenReturn(result);
        return f;
    }

    /** Flipper that returns results in the given sequence, then false indefinitely. */
    private CoinFlipper sequenceFlipper(boolean... results) {
        CoinFlipper f = mock(CoinFlipper.class);
        var stub = when(f.flip(any())).thenReturn(results[0]);
        for (int i = 1; i < results.length; i++) {
            stub = stub.thenReturn(results[i]);
        }
        stub.thenReturn(false);
        return f;
    }
}
