package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.actions.*;
import ar.edu.utn.frc.tup.piii.engine.enums.*;
import ar.edu.utn.frc.tup.piii.engine.events.*;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.models.*;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DomainModelTest {

    // --- Card hierarchy ---

    @Test
    void pokemonCard_shouldHaveStageAndEXFlag() {
        PokemonCard card = new PokemonCard();
        card.setStage(CardStage.BASIC);
        card.setEx(false);
        assertEquals(CardStage.BASIC, card.getStage());
        assertFalse(card.isEx());
    }

    @Test
    void pokemonCard_exFlag_shouldBeSettable() {
        PokemonCard card = new PokemonCard();
        card.setEx(true);
        assertTrue(card.isEx());
    }

    @Test
    void trainerCard_shouldHaveTrainerType() {
        TrainerCard card = new TrainerCard();
        card.setTrainerType(TrainerType.ITEM_ACE_SPEC);
        assertEquals(TrainerType.ITEM_ACE_SPEC, card.getTrainerType());
    }

    @Test
    void energyCard_shouldDistinguishBasicAndSpecial() {
        EnergyCard basic = new EnergyCard();
        basic.setEnergyType(EnergyType.BASIC);

        EnergyCard special = new EnergyCard();
        special.setEnergyType(EnergyType.SPECIAL);

        assertEquals(EnergyType.BASIC, basic.getEnergyType());
        assertEquals(EnergyType.SPECIAL, special.getEnergyType());
        assertNotEquals(basic.getEnergyType(), special.getEnergyType());
    }

    @Test
    void cardSubtypes_shouldBeDistinctClasses() {
        PokemonCard pokemon = new PokemonCard();
        TrainerCard trainer = new TrainerCard();
        EnergyCard energy = new EnergyCard();

        assertInstanceOf(PokemonCard.class, pokemon);
        assertInstanceOf(TrainerCard.class, trainer);
        assertInstanceOf(EnergyCard.class, energy);
        assertNotEquals(pokemon.getClass(), trainer.getClass());
        assertNotEquals(trainer.getClass(), energy.getClass());
    }

    // --- StatusEffectSet ---

    @Test
    void statusEffectSet_shouldNotAllowTwoExclusiveConditions() {
        StatusEffectSet set = new StatusEffectSet();
        set.applyExclusive(ExclusiveStatusCondition.ASLEEP, 1);
        assertEquals(ExclusiveStatusCondition.ASLEEP, set.getExclusiveCondition());

        set.applyExclusive(ExclusiveStatusCondition.CONFUSED, 1);
        assertEquals(ExclusiveStatusCondition.CONFUSED, set.getExclusiveCondition(),
                "Applying CONFUSED must replace ASLEEP");
    }

    @Test
    void statusEffectSet_burnedAndPoisonedCoexist() {
        StatusEffectSet set = new StatusEffectSet();
        set.setBurned(true);
        set.setPoisoned(true);
        assertTrue(set.isBurned());
        assertTrue(set.isPoisoned());
        assertTrue(set.hasAnyCondition());
    }

    @Test
    void statusEffectSet_clearAll_removesEverything() {
        StatusEffectSet set = new StatusEffectSet();
        set.setBurned(true);
        set.setPoisoned(true);
        set.applyExclusive(ExclusiveStatusCondition.PARALYZED, 1);
        set.clearAll();

        assertFalse(set.isBurned());
        assertFalse(set.isPoisoned());
        assertNull(set.getExclusiveCondition());
        assertFalse(set.hasAnyCondition());
    }

    // --- PlayerState flags ---

    @Test
    void playerState_shouldInitializeFlagsToFalse() {
        GameState.PlayerState state = new GameState.PlayerState();
        assertFalse(state.isUsedSupporterThisTurn());
        assertFalse(state.isAttachedEnergyThisTurn());
        assertFalse(state.isRetreatUsedThisTurn());
        assertFalse(state.isFirstPlayer());
        assertFalse(state.isHasPlayedFirstTurn());
    }

    // --- PlayerAction sealed hierarchy ---

    @Test
    void playerActions_shouldBeInstantiableAndCastable() {
        PlayerAction draw = new DrawAction("g1", "p1");
        PlayerAction attack = new AttackAction("g1", "p1", 0, null, null);
        PlayerAction end = new EndTurnAction("g1", "p1");

        assertInstanceOf(DrawAction.class, draw);
        assertInstanceOf(AttackAction.class, attack);
        assertInstanceOf(EndTurnAction.class, end);
        assertEquals("g1", draw.gameId());
        assertEquals(0, ((AttackAction) attack).attackIndex());
    }

    @Test
    void evolveAction_shouldCarryTargetIndex() {
        EvolveAction action = new EvolveAction("g1", "p1", 2, 0);
        assertEquals(2, action.handIndex());
        assertEquals(0, action.targetBenchIndex());
    }

    // --- GameEvent sealed hierarchy ---

    @Test
    void gameEvents_shouldCarryGameContext() {
        Instant now = Instant.now();
        GameEvent knockout = new KnockoutEvent("g1", "p1", 3, now, "xy1-1", 2);
        assertInstanceOf(KnockoutEvent.class, knockout);
        assertEquals("g1", knockout.gameId());
        assertEquals(3, knockout.turn());
        assertEquals(2, ((KnockoutEvent) knockout).prizesAwarded());
    }

    @Test
    void gameEvent_allSubtypesShouldImplementInterface() {
        Instant t = Instant.now();
        List<GameEvent> events = List.of(
                new CardPlayedEvent("g", "p", 1, t, "id", "name"),
                new EnergyAttachedEvent("g", "p", 1, t, "eId", "tId"),
                new EvolvedEvent("g", "p", 1, t, "from", "to"),
                new AttackedEvent("g", "p", 1, t, "atk", "move", "def"),
                new DamageDealtEvent("g", "p", 1, t, "tgt", 30, 3),
                new KnockoutEvent("g", "p", 1, t, "ko", 1),
                new PrizeTakenEvent("g", "p", 1, t, 1, 5),
                new StatusAppliedEvent("g", "p", 1, t, "tgt", "BURNED"),
                new TurnEndedEvent("g", "p", 1, t, "p2"),
                new GameFinishedEvent("g", "p", 1, t, "p1", "PRIZES"),
                new MulliganDeclaredEvent("g", "p", 1, t, 1),
                new OpponentDrewExtraCardEvent("g", "p", 1, t, 1),
                new SuddenDeathStartedEvent("g", "p", 1, t)
        );
        assertEquals(13, events.size());
        events.forEach(e -> assertNotNull(e.gameId()));
    }
}
