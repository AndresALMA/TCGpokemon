package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PlayerPetEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlayerPetRepository extends JpaRepository<PlayerPetEntity, Long> {
    List<PlayerPetEntity> findAllByPlayer_Id(Long playerId);
    Optional<PlayerPetEntity> findByPlayer_IdAndActivePetTrue(Long playerId);
    boolean existsByPlayer_IdAndPetCatalog_Id(Long playerId, Long petCatalogId);
}
