package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.GameActionLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GameActionLogRepository extends JpaRepository<GameActionLogEntity, Long> {

    List<GameActionLogEntity> findByGame_GameIdOrderBySequenceAsc(String gameId);

    List<GameActionLogEntity> findByGame_GameIdAndSequenceGreaterThanOrderBySequenceAsc(String gameId, int sequence);

    Optional<GameActionLogEntity> findTopByGame_GameIdOrderBySequenceDesc(String gameId);
}
