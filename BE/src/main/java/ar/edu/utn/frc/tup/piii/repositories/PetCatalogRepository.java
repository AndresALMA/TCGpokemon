package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PetCatalogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PetCatalogRepository extends JpaRepository<PetCatalogEntity, Long> {
    List<PetCatalogEntity> findAllByActiveTrue();
}
