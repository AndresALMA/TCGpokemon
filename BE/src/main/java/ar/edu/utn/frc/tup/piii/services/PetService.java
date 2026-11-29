package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.pets.PetCatalogDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PetPurchaseResultDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PlayerPetDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.RedeemCodeBatchDto;
import ar.edu.utn.frc.tup.piii.entities.enums.PetAcquisitionSource;

import java.util.List;
import java.util.Optional;

public interface PetService {
    List<PetCatalogDto> getCatalog();
    List<PlayerPetDto> getPlayerPets(Long playerId);
    Optional<PlayerPetDto> getActivePet(Long playerId);
    PlayerPetDto assignPet(Long playerId, Long petCatalogId, PetAcquisitionSource source);
    PlayerPetDto setActivePet(Long playerId, Long playerPetId);
    void deactivatePet(Long playerId);

    /**
     * Buys a catalog pet with in-game coins (price by rarity). Validates the player does not
     * already own it and has enough coins, then deducts the price and grants the pet
     * ({@code source = PURCHASE}).
     */
    PetPurchaseResultDto purchasePet(Long playerId, Long petCatalogId);

    /**
     * Redeems a single-use code (from a physical figure) for its pet. Validates the code exists,
     * was not redeemed yet, and the player does not already own that pet, then grants it
     * ({@code source = REDEEM}).
     */
    PlayerPetDto redeemCode(Long playerId, String code);

    /**
     * Generates {@code count} unique single-use codes for a given pet catalog entry and persists
     * them under the given {@code batch} label. Admin-only operation.
     */
    RedeemCodeBatchDto generateRedeemCodes(Long petCatalogId, int count, String batch);
}
