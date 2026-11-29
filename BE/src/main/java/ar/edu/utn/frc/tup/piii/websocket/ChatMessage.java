package ar.edu.utn.frc.tup.piii.websocket;

import java.time.Instant;

public record ChatMessage(
        String gameId,
        String playerId,
        String username,
        String text,
        Instant sentAt
) {}
