package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PlayerInventoryItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlayerInventoryItemRepository extends JpaRepository<PlayerInventoryItemEntity, Long> {
    Optional<PlayerInventoryItemEntity> findByPlayerIdAndItemTypeAndItemKey(
            Long playerId,
            String itemType,
            String itemKey
    );

    List<PlayerInventoryItemEntity> findByPlayerId(Long playerId);
}
