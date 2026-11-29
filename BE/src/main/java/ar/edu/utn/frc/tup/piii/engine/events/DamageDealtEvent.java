package ar.edu.utn.frc.tup.piii.engine.events;

import java.time.Instant;

public record DamageDealtEvent(
        String gameId,
        String playerId,
        int turn,
        Instant timestamp,
        String targetCardId,
        int damageAmount,
        int totalDamageCounters
) implements GameEvent {}
