package ar.edu.utn.frc.tup.piii.engine.events;

import java.time.Instant;

public record EvolvedEvent(
        String gameId,
        String playerId,
        int turn,
        Instant timestamp,
        String fromCardId,
        String toCardId
) implements GameEvent {}
