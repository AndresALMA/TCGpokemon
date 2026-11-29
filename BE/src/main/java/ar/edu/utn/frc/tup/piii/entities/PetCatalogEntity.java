package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.entities.enums.PetRarity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "pet_catalog")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PetCatalogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pokemon_name", nullable = false)
    private String pokemonName;

    @Column(name = "pokemon_number")
    private Integer pokemonNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "rarity", nullable = false)
    private PetRarity rarity;

    @Column(name = "glb_asset_path")
    private String glbAssetPath;

    @Column(name = "thumbnail_url")
    private String thumbnailUrl;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}
