package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.entities.GamePlayerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GamePlayerRepository extends JpaRepository<GamePlayerEntity, Long> {
    List<GamePlayerEntity> findByGame_GameIdOrderBySeatAsc(String gameId);
    List<GamePlayerEntity> findByGame_GameIdIn(List<String> gameIds);
    List<GamePlayerEntity> findByPlayerIdOrderByGame_UpdatedAtDesc(Long playerId);
    boolean existsByGame_GameIdAndPlayerId(String gameId, Long playerId);

    @Query("SELECT gp FROM GamePlayerEntity gp JOIN FETCH gp.game WHERE gp.playerId = :playerId AND gp.game.status IN :statuses ORDER BY gp.game.updatedAt DESC")
    List<GamePlayerEntity> findByPlayerIdAndGameStatusIn(@Param("playerId") Long playerId, @Param("statuses") List<GameStatus> statuses);
}
