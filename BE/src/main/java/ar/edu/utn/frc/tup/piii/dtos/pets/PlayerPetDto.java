package ar.edu.utn.frc.tup.piii.dtos.pets;

import ar.edu.utn.frc.tup.piii.entities.enums.PetRarity;

import java.time.LocalDateTime;

public record PlayerPetDto(
        Long playerPetId,
        Long catalogId,
        String pokemonName,
        Integer pokemonNumber,
        PetRarity rarity,
        String glbAssetPath,
        String thumbnailUrl,
        LocalDateTime acquiredAt,
        boolean activePet
) {}
