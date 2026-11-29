package ar.edu.utn.frc.tup.piii.dtos.responses;

import java.time.LocalDateTime;

/** One entry of the immutable game action log (C5 §5.2). */
public record ActionLogEntryResponse(
        int sequence,
        Integer turn,
        Long playerId,
        String actionType,
        String payload,
        String result,
        LocalDateTime createdAt
) {}
