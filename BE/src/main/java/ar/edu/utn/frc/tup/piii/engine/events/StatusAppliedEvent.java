package ar.edu.utn.frc.tup.piii.engine.events;

import java.time.Instant;

public record StatusAppliedEvent(
        String gameId,
        String playerId,
        int turn,
        Instant timestamp,
        String targetCardId,
        String statusName
) implements GameEvent {}
