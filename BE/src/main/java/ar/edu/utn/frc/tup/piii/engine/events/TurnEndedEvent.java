package ar.edu.utn.frc.tup.piii.engine.events;

import java.time.Instant;

public record TurnEndedEvent(
        String gameId,
        String playerId,
        int turn,
        Instant timestamp,
        String nextPlayerId
) implements GameEvent {}
