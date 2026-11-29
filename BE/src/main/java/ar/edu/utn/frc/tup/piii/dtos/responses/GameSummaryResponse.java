package ar.edu.utn.frc.tup.piii.dtos.responses;

import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;

import java.time.LocalDateTime;

/** Lightweight game listing entry for the lobby (create + list). */
public record GameSummaryResponse(
        String gameId,
        GameStatus status,
        Long player1Id,
        Long player2Id,
        LocalDateTime createdAt,
        String roomCode,
        String player1Username,
        String deckName
) {}
