package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.pets.AchievementDto;

import java.util.List;

public interface AchievementService {
    List<AchievementDto> getPlayerAchievements(Long playerId);
    boolean award(Long playerId, String achievementCode);
}
