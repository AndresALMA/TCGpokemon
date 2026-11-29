package ar.edu.utn.frc.tup.piii.dtos.pack;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for {@code POST /packs/open}.
 *
 * @param packId   identifier of the booster pack to open (must not be blank)
 * @param playerId optional player ID override; resolved from the session when absent
 */
public record PackOpenRequest(
        @NotBlank String packId,
        Long playerId
) {}
