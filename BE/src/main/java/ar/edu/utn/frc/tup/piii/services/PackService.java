package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.pack.PackOpenResponse;

/**
 * Business logic for booster pack operations.
 */
public interface PackService {

    /**
     * Opens a booster pack for the given player.
     *
     * <p>The operation is atomic: coins are deducted, cards are rolled and persisted,
     * and the caller receives a full inventory snapshot, all within a single
     * transaction.
     *
     * @param playerId the player performing the purchase
     * @param packId   the identifier of the pack to open
     * @return a response containing the rolled cards and the updated inventory
     * @throws ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException if
     *         {@code packId} does not exist in the catalog
     * @throws ar.edu.utn.frc.tup.piii.exceptions.BadRequestException if the player
     *         has insufficient coins
     */
    PackOpenResponse openPack(Long playerId, String packId);
}
