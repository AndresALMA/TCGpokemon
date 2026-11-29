package ar.edu.utn.frc.tup.piii.engine.events;

import java.time.Instant;

public record KnockoutEvent(
        String gameId,
        String playerId,
        int turn,
        Instant timestamp,
        String knockedOutCardId,
        /** Number of prize cards the opponent draws (1 normally, 2 for EX/Mega). */
        int prizesAwarded
) implements GameEvent {}
