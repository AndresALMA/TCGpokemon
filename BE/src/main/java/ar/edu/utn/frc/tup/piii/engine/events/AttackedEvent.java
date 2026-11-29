package ar.edu.utn.frc.tup.piii.engine.events;

import java.time.Instant;

public record AttackedEvent(
        String gameId,
        String playerId,
        int turn,
        Instant timestamp,
        String attackerCardId,
        String attackName,
        String defenderCardId
) implements GameEvent {}
