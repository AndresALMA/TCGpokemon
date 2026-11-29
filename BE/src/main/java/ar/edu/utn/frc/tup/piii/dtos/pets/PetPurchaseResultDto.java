package ar.edu.utn.frc.tup.piii.dtos.pets;

/** Result of buying a pet: the granted player-pet plus the player's remaining credit balance. */
public record PetPurchaseResultDto(
        PlayerPetDto pet,
        int credits
) {}
