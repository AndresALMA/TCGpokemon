package ar.edu.utn.frc.tup.piii.engine.events;

import java.time.Instant;

public record GameFinishedEvent(
        String gameId,
        String playerId,
        int turn,
        Instant timestamp,
        String winnerId,
        String reason
) implements GameEvent {}
