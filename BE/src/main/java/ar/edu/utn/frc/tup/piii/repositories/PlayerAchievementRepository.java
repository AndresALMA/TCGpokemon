package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PlayerAchievementEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PlayerAchievementRepository extends JpaRepository<PlayerAchievementEntity, Long> {
    List<PlayerAchievementEntity> findAllByPlayer_Id(Long playerId);
    boolean existsByPlayer_IdAndAchievement_Code(Long playerId, String code);
    long countByPlayer_IdAndAchievement_CodeIn(Long playerId, List<String> codes);
}
