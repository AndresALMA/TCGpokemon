package ar.edu.utn.frc.tup.piii.engine.events;

import java.time.Instant;

public record CardPlayedEvent(
        String gameId,
        String playerId,
        int turn,
        Instant timestamp,
        String cardId,
        String cardName
) implements GameEvent {}
