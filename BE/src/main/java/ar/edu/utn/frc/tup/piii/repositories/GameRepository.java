package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface GameRepository extends JpaRepository<GameEntity, Long> {
    Optional<GameEntity> findByGameId(String gameId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from GameEntity g where g.gameId = :gameId")
    Optional<GameEntity> findByGameIdForUpdate(@Param("gameId") String gameId);

    List<GameEntity> findByStatus(GameStatus status);

    List<GameEntity> findByStatusOrderByCreatedAtAsc(GameStatus status);

    @Query("SELECT g FROM GameEntity g WHERE g.status = :status AND g.roomCode IS NULL ORDER BY g.createdAt ASC")
    List<GameEntity> findPublicByStatusOrderByCreatedAtAsc(@Param("status") GameStatus status);

    @Query("SELECT g FROM GameEntity g WHERE g.status = :status AND g.roomCode IS NULL AND g.createdAt >= :since ORDER BY g.createdAt ASC")
    List<GameEntity> findPublicByStatusAndCreatedAtAfterOrderByCreatedAtAsc(@Param("status") GameStatus status, @Param("since") LocalDateTime since);

    Optional<GameEntity> findByRoomCode(String roomCode);
}
