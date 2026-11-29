package ar.edu.utn.frc.tup.piii.dtos.pets;

import ar.edu.utn.frc.tup.piii.entities.enums.PetRarity;

public record PetCatalogDto(
        Long id,
        String pokemonName,
        Integer pokemonNumber,
        PetRarity rarity,
        String glbAssetPath,
        String thumbnailUrl,
        int price
) {}
