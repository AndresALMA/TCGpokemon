package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.pets.AchievementDto;
import ar.edu.utn.frc.tup.piii.entities.AchievementEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerAchievementEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.AchievementRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerAchievementRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.AchievementService;
import ar.edu.utn.frc.tup.piii.services.CreditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class AchievementServiceImpl implements AchievementService {

    private static final Logger log = LoggerFactory.getLogger(AchievementServiceImpl.class);

    private final AchievementRepository achievementRepository;
    private final PlayerAchievementRepository playerAchievementRepository;
    private final PlayerRepository playerRepository;
    private final CreditService creditService;

    public AchievementServiceImpl(AchievementRepository achievementRepository,
                                   PlayerAchievementRepository playerAchievementRepository,
                                   PlayerRepository playerRepository,
                                   CreditService creditService) {
        this.achievementRepository = achievementRepository;
        this.playerAchievementRepository = playerAchievementRepository;
        this.playerRepository = playerRepository;
        this.creditService = creditService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AchievementDto> getPlayerAchievements(Long playerId) {
        return playerAchievementRepository.findAllByPlayer_Id(playerId).stream()
                .map(pa -> new AchievementDto(
                        pa.getAchievement().getCode(),
                        pa.getAchievement().getName(),
                        pa.getAchievement().getDescription(),
                        pa.getAchievement().getCoinsReward(),
                        pa.getEarnedAt()))
                .toList();
    }

    @Override
    public boolean award(Long playerId, String achievementCode) {
        if (playerAchievementRepository.existsByPlayer_IdAndAchievement_Code(playerId, achievementCode)) {
            return false;
        }

        AchievementEntity achievement = achievementRepository.findByCode(achievementCode).orElse(null);
        if (achievement == null) {
            log.warn("Achievement code not found: {}", achievementCode);
            return false;
        }

        PlayerEntity player = playerRepository.findById(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + playerId));

        PlayerAchievementEntity pa = new PlayerAchievementEntity();
        pa.setPlayer(player);
        pa.setAchievement(achievement);
        pa.setEarnedAt(LocalDateTime.now());
        playerAchievementRepository.save(pa);

        if (achievement.getCoinsReward() > 0) {
            creditService.awardCredits(playerId, achievement.getCoinsReward());
            log.info("Player {} earned achievement {} (+{} credits)", playerId, achievementCode, achievement.getCoinsReward());
        }

        return true;
    }
}
