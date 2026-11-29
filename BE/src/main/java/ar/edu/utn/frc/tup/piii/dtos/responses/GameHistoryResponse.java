package ar.edu.utn.frc.tup.piii.dtos.responses;

import java.time.LocalDateTime;

/** Single finished-game entry returned by the history endpoint. */
public record GameHistoryResponse(
        String gameId,
        Long opponentId,
        String result,
        int turn,
        LocalDateTime playedAt,
        Long deckId
) {}
