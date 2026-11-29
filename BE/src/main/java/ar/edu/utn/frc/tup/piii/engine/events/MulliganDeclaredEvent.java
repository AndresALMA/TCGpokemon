package ar.edu.utn.frc.tup.piii.engine.events;

import java.time.Instant;

public record MulliganDeclaredEvent(
        String gameId,
        String playerId,
        int turn,
        Instant timestamp,
        int mulliganCount
) implements GameEvent {}
