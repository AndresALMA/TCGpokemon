package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.BattlePassProgressEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BattlePassProgressRepository extends JpaRepository<BattlePassProgressEntity, Long> {
    Optional<BattlePassProgressEntity> findByPlayerId(Long playerId);
}
