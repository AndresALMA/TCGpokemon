package ar.edu.utn.frc.tup.piii.engine.events;

import java.time.Instant;

public record PrizeTakenEvent(
        String gameId,
        String playerId,
        int turn,
        Instant timestamp,
        int prizesTaken,
        int prizesRemaining
) implements GameEvent {}
