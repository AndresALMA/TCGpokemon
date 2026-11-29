package ar.edu.utn.frc.tup.piii.engine.actions;

/**
 * Attaches one energy card from hand to a Pokémon.
 * targetBenchIndex: -1 means the active Pokémon; 0-4 means bench slot.
 */
public record AttachEnergyAction(
        String gameId,
        String playerId,
        int handIndex,
        int targetBenchIndex
) implements PlayerAction {}
