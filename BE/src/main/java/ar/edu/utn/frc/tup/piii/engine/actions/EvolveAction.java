package ar.edu.utn.frc.tup.piii.engine.actions;

/**
 * Evolves a Pokémon on the field.
 * targetBenchIndex: -1 means the active Pokémon; 0-4 means bench slot.
 * rareCandy: when true, bypasses the Stage-1 intermediate (Rare Candy rule G4).
 */
public record EvolveAction(
        String gameId,
        String playerId,
        int handIndex,
        int targetBenchIndex,
        boolean rareCandy
) implements PlayerAction {
    /** Convenience constructor for non-Rare-Candy evolution (backward compat). */
    public EvolveAction(String gameId, String playerId, int handIndex, int targetBenchIndex) {
        this(gameId, playerId, handIndex, targetBenchIndex, false);
    }
}
