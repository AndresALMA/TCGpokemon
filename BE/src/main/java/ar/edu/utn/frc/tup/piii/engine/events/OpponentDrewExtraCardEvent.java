package ar.edu.utn.frc.tup.piii.engine.events;

import java.time.Instant;

public record OpponentDrewExtraCardEvent(
        String gameId,
        String playerId,
        int turn,
        Instant timestamp,
        int extraCardsDrawn
) implements GameEvent {}
