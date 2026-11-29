package ar.edu.utn.frc.tup.piii.engine.actions;

/** Plays a Trainer card (Item, Supporter, Stadium, Tool, or ACE SPEC). */
public record PlayTrainerAction(
        String gameId,
        String playerId,
        int handIndex,
        /** Optional target — bench slot index or -1 for active. Null if not required. */
        Integer targetBenchIndex,
        /** Indices of hand cards to discard as upfront cost (e.g. Ultra Ball discards 2). Null if not required. */
        java.util.List<Integer> discardIndices
) implements PlayerAction {}
