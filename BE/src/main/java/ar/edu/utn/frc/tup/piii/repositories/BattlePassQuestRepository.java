package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.BattlePassProgressEntity;
import ar.edu.utn.frc.tup.piii.entities.BattlePassQuestEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BattlePassQuestRepository extends JpaRepository<BattlePassQuestEntity, Long> {
    List<BattlePassQuestEntity> findByProgressOrderByIdAsc(BattlePassProgressEntity progress);
    void deleteByProgress(BattlePassProgressEntity progress);
}
