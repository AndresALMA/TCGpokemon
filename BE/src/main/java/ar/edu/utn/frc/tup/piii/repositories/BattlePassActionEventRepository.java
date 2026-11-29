package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.BattlePassActionEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BattlePassActionEventRepository
        extends JpaRepository<BattlePassActionEventEntity, Long> {

    boolean existsByEventKey(String eventKey);
}
