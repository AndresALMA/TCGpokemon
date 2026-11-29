package ar.edu.utn.frc.tup.piii.dtos.requests;

import jakarta.validation.constraints.NotNull;

/** Second player joining a WAITING game; triggers setup and transitions the game to ACTIVE. */
public record JoinGameRequest(
        @NotNull Long player2Id,
        @NotNull Long deckId2
) {}
