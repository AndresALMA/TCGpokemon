package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.BattlePassProgressEntity;
import ar.edu.utn.frc.tup.piii.entities.BattlePassRewardClaimEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BattlePassRewardClaimRepository
        extends JpaRepository<BattlePassRewardClaimEntity, Long> {

    boolean existsByProgressAndSeasonIdAndRewardLevel(
            BattlePassProgressEntity progress,
            String seasonId,
            int rewardLevel
    );

    List<BattlePassRewardClaimEntity> findByProgressAndSeasonId(
            BattlePassProgressEntity progress,
            String seasonId
    );

    void deleteByProgress(BattlePassProgressEntity progress);
}
