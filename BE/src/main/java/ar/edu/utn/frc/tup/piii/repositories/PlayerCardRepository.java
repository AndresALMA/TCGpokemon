package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PlayerCardEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlayerCardRepository extends JpaRepository<PlayerCardEntity, Long> {
    Optional<PlayerCardEntity> findByPlayerIdAndCardId(Long playerId, String cardId);
    List<PlayerCardEntity> findByPlayerId(Long playerId);
}
