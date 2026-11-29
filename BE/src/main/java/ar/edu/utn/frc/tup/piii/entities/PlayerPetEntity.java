package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.entities.enums.PetAcquisitionSource;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "player_pets")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlayerPetEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private PlayerEntity player;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pet_catalog_id", nullable = false)
    private PetCatalogEntity petCatalog;

    @Column(name = "acquired_at", nullable = false)
    private LocalDateTime acquiredAt = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false)
    private PetAcquisitionSource source;

    @Column(name = "is_active_pet", nullable = false)
    private boolean activePet = false;
}
