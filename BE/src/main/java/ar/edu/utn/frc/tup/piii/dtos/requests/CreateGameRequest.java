package ar.edu.utn.frc.tup.piii.dtos.requests;

import jakarta.validation.constraints.NotNull;

/**
 * Create a game in WAITING state (lobby). Only the creator (player 1) and their deck are supplied;
 * the second player arrives via {@link JoinGameRequest}. The engine derives a reproducible RNG seed
 * from the generated game id, so no seed is accepted here.
 */
public record CreateGameRequest(
        @NotNull Long player1Id,
        @NotNull Long deckId1,
        boolean isPrivate
) {}
