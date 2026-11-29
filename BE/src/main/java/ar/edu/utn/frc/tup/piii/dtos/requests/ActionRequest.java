package ar.edu.utn.frc.tup.piii.dtos.requests;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record ActionRequest(
        @NotBlank String type,
        @NotBlank String playerId,
        Integer handIndex,
        Integer targetBenchIndex,
        Integer attackIndex,
        List<Integer> energyIndicesToDiscard,
        String attackName,
        String abilityName,
        Integer sourceBenchIndex,
        /** Hand indices to discard as upfront cost (e.g. Ultra Ball). Relative to hand after the played card is removed. */
        List<Integer> discardIndices,
        /** Card ID chosen to resolve a PendingDecision. */
        String selectedCardId,
        /** Opponent bench slot targeted by an attack (null = opponent's Active). */
        Integer attackTargetBenchIndex,
        /** Second opponent bench slot for attacks hitting two Bench Pokémon simultaneously (null when unused). */
        Integer attackSecondTargetBenchIndex,
        /** G20: opt-in flag for "you may ..." attack effects (e.g. Charge Dash). Null/false = declined. */
        Boolean optionalEffectOptIn,
        /** G20: upfront public-information selections for attacks that need them (card IDs / target tokens). */
        List<String> selectedCardIds,
        /** Generic selected ids for future multi-selection decisions. */
        List<String> selectedIds,
        /** Structured setup choice; mapped to GO_FIRST or GO_SECOND while the engine resolves one selected token. */
        Boolean chooseFirstPlayer,
        /** Structured setup choice for finishing initial Bench placement. */
        Boolean initialBenchDone,
        /** Structured mulligan draw count; mapped to DRAW_N while the engine resolves one selected token. */
        Integer mulliganDrawCount
) {
    /** Compatibility constructor for requests without G20 attack-selection fields. */
    public ActionRequest(String type, String playerId, Integer handIndex, Integer targetBenchIndex,
                         Integer attackIndex, List<Integer> energyIndicesToDiscard, String attackName,
                         String abilityName, Integer sourceBenchIndex, List<Integer> discardIndices,
                         String selectedCardId, Integer attackTargetBenchIndex,
                         Integer attackSecondTargetBenchIndex) {
        this(type, playerId, handIndex, targetBenchIndex, attackIndex, energyIndicesToDiscard,
                attackName, abilityName, sourceBenchIndex, discardIndices, selectedCardId,
                attackTargetBenchIndex, attackSecondTargetBenchIndex, null, null, null, null, null, null);
    }

    /** Compatibility constructor for requests with G20 attack-selection fields. */
    public ActionRequest(String type, String playerId, Integer handIndex, Integer targetBenchIndex,
                         Integer attackIndex, List<Integer> energyIndicesToDiscard, String attackName,
                         String abilityName, Integer sourceBenchIndex, List<Integer> discardIndices,
                         String selectedCardId, Integer attackTargetBenchIndex,
                         Integer attackSecondTargetBenchIndex, Boolean optionalEffectOptIn,
                         List<String> selectedCardIds) {
        this(type, playerId, handIndex, targetBenchIndex, attackIndex, energyIndicesToDiscard,
                attackName, abilityName, sourceBenchIndex, discardIndices, selectedCardId,
                attackTargetBenchIndex, attackSecondTargetBenchIndex, optionalEffectOptIn,
                selectedCardIds, null, null, null, null);
    }
}
