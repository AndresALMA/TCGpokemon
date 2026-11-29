package ar.edu.utn.frc.tup.piii.engine.events;

import java.time.Instant;

public record SuddenDeathStartedEvent(
        String gameId,
        String playerId,
        int turn,
        Instant timestamp
) implements GameEvent {}
