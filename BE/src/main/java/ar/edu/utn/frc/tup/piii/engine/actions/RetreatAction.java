package ar.edu.utn.frc.tup.piii.engine.actions;

/** Retreats the active Pokémon by paying energy cost from hand. */
public record RetreatAction(
        String gameId,
        String playerId,
        int benchTargetIndex,
        java.util.List<Integer> energyIndicesToDiscard
) implements PlayerAction {}
