package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PlayerRepository extends JpaRepository<PlayerEntity, Long> {
    boolean existsByEmail(String email);
    boolean existsByUsername(String username);
    Optional<PlayerEntity> findByEmail(String email);
    Optional<PlayerEntity> findByExternalUserId(String externalUserId);
}
