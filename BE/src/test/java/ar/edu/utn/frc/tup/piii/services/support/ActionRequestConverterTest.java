package ar.edu.utn.frc.tup.piii.services.support;

import ar.edu.utn.frc.tup.piii.dtos.requests.ActionRequest;
import ar.edu.utn.frc.tup.piii.engine.actions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ActionRequestConverterTest {

    @ParameterizedTest(name = "convert[{0}] -> {1}")
    @MethodSource("knownActionTypes")
    @DisplayName("convert - each known type - returns matching PlayerAction record")
    void convert_eachKnownType_returnsExpectedRecord(String type, Class<? extends PlayerAction> expected) {
        ActionRequest request = new ActionRequest(type, "p1", 0, 0, 0, List.of(), null, "Some Ability", 0, null, null, null, null);

        PlayerAction action = ActionRequestConverter.convert("game-id", request);

        assertEquals(expected, action.getClass());
        assertEquals("game-id", action.gameId());
        assertEquals("p1", action.playerId());
    }

    private static Stream<Arguments> knownActionTypes() {
        return Stream.of(
                Arguments.of("DRAW", DrawAction.class),
                Arguments.of("END_TURN", EndTurnAction.class),
                Arguments.of("PLAY_BASIC", PlayBasicAction.class),
                Arguments.of("PLAY_TRAINER", PlayTrainerAction.class),
                Arguments.of("ATTACH_ENERGY", AttachEnergyAction.class),
                Arguments.of("RETREAT", RetreatAction.class),
                Arguments.of("EVOLVE", EvolveAction.class),
                Arguments.of("USE_ABILITY", UseAbilityAction.class),
                Arguments.of("ATTACK", AttackAction.class));
    }

    @Test
    @DisplayName("convert - RESOLVE_SELECTION - returns ResolveSelectionAction with selectedCardId")
    void convert_resolveSelection_returnsAction() {
        ActionRequest request = new ActionRequest("RESOLVE_SELECTION", "p1", null, null, null, null, null, null, null, null, "xy1-1", null, null);

        ResolveSelectionAction action = (ResolveSelectionAction) ActionRequestConverter.convert("g1", request);

        assertEquals("xy1-1", action.selectedCardId());
    }

    @Test
    @DisplayName("convert - RESOLVE_SELECTION - maps structured decision fields to selected tokens")
    void convert_resolveSelectionStructuredFields_returnsAction() {
        ActionRequest first = new ActionRequest("RESOLVE_SELECTION", "p1", null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, true, null, null);
        ActionRequest benchDone = new ActionRequest("RESOLVE_SELECTION", "p1", null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, true, null);
        ActionRequest mulligan = new ActionRequest("RESOLVE_SELECTION", "p1", null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, 2);
        ActionRequest selectedIds = new ActionRequest("RESOLVE_SELECTION", "p1", null, null, null, null, null, null,
                null, null, null, null, null, null, null, List.of("BENCH_0"), null, null, null);
        ActionRequest selectedCardIds = new ActionRequest("RESOLVE_SELECTION", "p1", null, null, null, null, null, null,
                null, null, null, null, null, null, List.of("xy1-1"), null, null, null, null);

        assertEquals("GO_FIRST", ((ResolveSelectionAction) ActionRequestConverter.convert("g1", first)).selectedCardId());
        assertEquals("DONE", ((ResolveSelectionAction) ActionRequestConverter.convert("g1", benchDone)).selectedCardId());
        assertEquals("DRAW_2", ((ResolveSelectionAction) ActionRequestConverter.convert("g1", mulligan)).selectedCardId());
        assertEquals("BENCH_0", ((ResolveSelectionAction) ActionRequestConverter.convert("g1", selectedIds)).selectedCardId());
        assertEquals("xy1-1", ((ResolveSelectionAction) ActionRequestConverter.convert("g1", selectedCardIds)).selectedCardId());
    }

    @Test
    @DisplayName("convert - RESOLVE_SELECTION without selectedCardId - throws IllegalArgumentException")
    void convert_resolveSelectionMissingCard_throws() {
        ActionRequest request = new ActionRequest("RESOLVE_SELECTION", "p1", null, null, null, null, null, null, null, null, null, null, null);

        assertThrows(IllegalArgumentException.class,
                () -> ActionRequestConverter.convert("g1", request));
    }

    @Test
    @DisplayName("convert - unknown type - throws IllegalArgumentException")
    void convert_unknownType_throws() {
        ActionRequest request = new ActionRequest("NONSENSE", "p1", null, null, null, null, null, null, null, null, null, null, null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ActionRequestConverter.convert("g1", request));
        assertTrue(ex.getMessage().contains("Unknown action type"));
    }

    @Test
    @DisplayName("convert - ATTACH_ENERGY without target - defaults to active (-1)")
    void convert_attachEnergyNullTarget_defaultsToActive() {
        ActionRequest request = new ActionRequest("ATTACH_ENERGY", "p1", 2, null, null, null, null, null, null, null, null, null, null);

        AttachEnergyAction action = (AttachEnergyAction) ActionRequestConverter.convert("g1", request);

        assertEquals(2, action.handIndex());
        assertEquals(-1, action.targetBenchIndex());
    }

    @Test
    @DisplayName("convert - ATTACK - prefers attackIndex over handIndex")
    void convert_attack_usesAttackIndex() {
        ActionRequest request = new ActionRequest("ATTACK", "p1", 5, null, 1, null, null, null, null, null, null, null, null);

        AttackAction action = (AttackAction) ActionRequestConverter.convert("g1", request);

        assertEquals(1, action.attackIndex());
    }

    @Test
    @DisplayName("convert - ATTACK without attackIndex - falls back to handIndex")
    void convert_attackWithoutAttackIndex_usesHandIndex() {
        ActionRequest request = new ActionRequest("ATTACK", "p1", 2, null, null, null, null, null, null, null, null, null, null);

        AttackAction action = (AttackAction) ActionRequestConverter.convert("g1", request);

        assertEquals(2, action.attackIndex());
    }

    @Test
    @DisplayName("convert - ATTACK - passes bench targeting indices to AttackAction")
    void convert_attack_passesBenchTargetingIndices() {
        ActionRequest request = new ActionRequest("ATTACK", "p1", null, null, 0, null, null, null, null, null, null, 2, 3);

        AttackAction action = (AttackAction) ActionRequestConverter.convert("g1", request);

        assertEquals(2, action.attackTargetBenchIndex());
        assertEquals(3, action.attackSecondTargetBenchIndex());
    }

    @Test
    @DisplayName("convert - PLAY_BASIC without handIndex - throws IllegalArgumentException (not NPE)")
    void convert_playBasicMissingHandIndex_throws() {
        ActionRequest request = new ActionRequest("PLAY_BASIC", "p1", null, null, null, null, null, null, null, null, null, null, null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ActionRequestConverter.convert("g1", request));
        assertTrue(ex.getMessage().contains("handIndex"));
    }

    @Test
    @DisplayName("convert - EVOLVE without targetBenchIndex - throws IllegalArgumentException")
    void convert_evolveMissingTarget_throws() {
        ActionRequest request = new ActionRequest("EVOLVE", "p1", 0, null, null, null, null, null, null, null, null, null, null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ActionRequestConverter.convert("g1", request));
        assertTrue(ex.getMessage().contains("targetBenchIndex"));
    }

    @Test
    @DisplayName("convert - ATTACK without any index - throws IllegalArgumentException")
    void convert_attackMissingIndex_throws() {
        ActionRequest request = new ActionRequest("ATTACK", "p1", null, null, null, null, null, null, null, null, null, null, null);

        assertThrows(IllegalArgumentException.class,
                () -> ActionRequestConverter.convert("g1", request));
    }

    // ---------------------------------------------------------------
    // Negative-index guard (Ola 4)
    // ---------------------------------------------------------------

    @Test
    @DisplayName("convert - PLAY_BASIC with negative handIndex - throws IAE with '>= 0'")
    void convert_negativeHandIndex_playBasic_throws() {
        ActionRequest request = new ActionRequest(
                "PLAY_BASIC", "p1",
                -1, null, null, null, null, null, null, null, null, null, null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ActionRequestConverter.convert("g1", request));

        assertTrue(ex.getMessage().contains(">= 0"),
                "Expected message about >= 0, got: " + ex.getMessage());
    }

    @Test
    @DisplayName("convert - EVOLVE with targetBenchIndex -1 - evolves the Active Pokémon")
    void convert_activeTargetBenchIndex_evolve_returnsAction() {
        // -1 is the Active-Pokémon sentinel (see EvolveAction / RuleValidator.canEvolve).
        ActionRequest request = new ActionRequest(
                "EVOLVE", "p1",
                0, -1, null, null, null, null, null, null, null, null, null);

        EvolveAction action = (EvolveAction) ActionRequestConverter.convert("g1", request);

        assertEquals(0, action.handIndex());
        assertEquals(-1, action.targetBenchIndex());
    }

    @Test
    @DisplayName("convert - DRAW with null handIndex - no exception")
    void convert_draw_noIndexRequired() {
        ActionRequest request = new ActionRequest(
                "DRAW", "p1",
                null, null, null, null, null, null, null, null, null, null, null);

        assertDoesNotThrow(() -> ActionRequestConverter.convert("g1", request));
    }

    @Test
    @DisplayName("convert - END_TURN with null handIndex - no exception")
    void convert_endTurn_noIndexRequired() {
        ActionRequest request = new ActionRequest(
                "END_TURN", "p1",
                null, null, null, null, null, null, null, null, null, null, null);

        assertDoesNotThrow(() -> ActionRequestConverter.convert("g1", request));
    }

    @Test
    @DisplayName("convert - PLAY_BASIC with handIndex=2 - returns PlayBasicAction with index 2")
    void convert_validPlayBasic_returnsAction() {
        ActionRequest request = new ActionRequest(
                "PLAY_BASIC", "p1",
                2, null, null, null, null, null, null, null, null, null, null);

        PlayerAction action = ActionRequestConverter.convert("g42", request);

        assertInstanceOf(PlayBasicAction.class, action);
        assertEquals(2, ((PlayBasicAction) action).handIndex());
    }

    @Test
    @DisplayName("convert - USE_STADIUM with no selectedCardId - returns UseStadiumAction")
    void convert_useStadium_noSelectedCard_returnsUseStadiumAction() {
        // Args: type, playerId, handIndex, targetBenchIndex, attackIndex, energyIndicesToDiscard,
        //        attackName, abilityName, sourceBenchIndex, discardIndices, selectedCardId,
        //        attackTargetBenchIndex, attackSecondTargetBenchIndex
        ActionRequest request = new ActionRequest(
                "USE_STADIUM", "p1",
                null, null, null, null, null, null, null, null, null, null, null);

        PlayerAction action = ActionRequestConverter.convert("g1", request);

        assertInstanceOf(UseStadiumAction.class, action);
        assertNull(((UseStadiumAction) action).selectedCardId());
    }

    @Test
    @DisplayName("convert - USE_STADIUM with selectedCardId - passes it through")
    void convert_useStadium_withSelectedCardId_passesThrough() {
        ActionRequest request = new ActionRequest(
                "USE_STADIUM", "p1",
                null, null, null, null, null, null, null, null, "water-energy-id", null, null);

        PlayerAction action = ActionRequestConverter.convert("g1", request);

        assertInstanceOf(UseStadiumAction.class, action);
        assertEquals("water-energy-id", ((UseStadiumAction) action).selectedCardId());
    }
}
