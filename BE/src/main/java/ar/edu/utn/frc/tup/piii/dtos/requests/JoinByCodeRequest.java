package ar.edu.utn.frc.tup.piii.dtos.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record JoinByCodeRequest(
        @NotBlank String roomCode,
        @NotNull Long player2Id,
        @NotNull Long deckId2
) {}
