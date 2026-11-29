package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.GameChatMessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GameChatMessageRepository extends JpaRepository<GameChatMessageEntity, Long> {

    List<GameChatMessageEntity> findByGame_GameIdOrderBySentAtAsc(String gameId);

    @Modifying
    void deleteByGame_GameId(String gameId);
}
