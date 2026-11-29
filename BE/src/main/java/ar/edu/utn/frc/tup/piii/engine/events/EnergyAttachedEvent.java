package ar.edu.utn.frc.tup.piii.engine.events;

import java.time.Instant;

public record EnergyAttachedEvent(
        String gameId,
        String playerId,
        int turn,
        Instant timestamp,
        String energyCardId,
        String targetPokemonId
) implements GameEvent {}
