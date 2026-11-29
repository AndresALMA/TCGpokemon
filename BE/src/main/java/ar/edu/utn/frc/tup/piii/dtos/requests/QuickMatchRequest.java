package ar.edu.utn.frc.tup.piii.dtos.requests;

import jakarta.validation.constraints.NotNull;

/** Matchmaking request: join the oldest WAITING game or, if none, create one (C5 §5.1). */
public record QuickMatchRequest(
        @NotNull Long playerId,
        @NotNull Long deckId
) {}
