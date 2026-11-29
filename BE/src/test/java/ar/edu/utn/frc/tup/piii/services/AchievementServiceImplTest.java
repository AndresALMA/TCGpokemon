package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.pets.AchievementDto;
import ar.edu.utn.frc.tup.piii.entities.AchievementEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerAchievementEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.AchievementRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerAchievementRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.impl.AchievementServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AchievementServiceImplTest {

    @Mock private AchievementRepository achievementRepository;
    @Mock private PlayerAchievementRepository playerAchievementRepository;
    @Mock private PlayerRepository playerRepository;
    @Mock private CreditService creditService;
    @InjectMocks private AchievementServiceImpl achievementService;

    @Test
    @DisplayName("award - new achievement - saves and awards coins")
    void award_newAchievement_savesAndAwardsCoins() {
        AchievementEntity ach = achievement("FIRST_WIN", 100);
        PlayerEntity player = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);

        when(playerAchievementRepository.existsByPlayer_IdAndAchievement_Code(1L, "FIRST_WIN")).thenReturn(false);
        when(achievementRepository.findByCode("FIRST_WIN")).thenReturn(Optional.of(ach));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(playerAchievementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        boolean result = achievementService.award(1L, "FIRST_WIN");

        assertTrue(result);
        verify(playerAchievementRepository).save(any(PlayerAchievementEntity.class));
        verify(creditService).awardCredits(1L, 100);
    }

    @Test
    @DisplayName("award - already earned - returns false and does not save")
    void award_alreadyEarned_returnsFalse() {
        when(playerAchievementRepository.existsByPlayer_IdAndAchievement_Code(1L, "FIRST_WIN")).thenReturn(true);

        boolean result = achievementService.award(1L, "FIRST_WIN");

        assertFalse(result);
        verify(playerAchievementRepository, never()).save(any());
        verifyNoInteractions(creditService);
    }

    @Test
    @DisplayName("award - unknown achievement code - returns false")
    void award_unknownCode_returnsFalse() {
        when(playerAchievementRepository.existsByPlayer_IdAndAchievement_Code(1L, "UNKNOWN")).thenReturn(false);
        when(achievementRepository.findByCode("UNKNOWN")).thenReturn(Optional.empty());

        boolean result = achievementService.award(1L, "UNKNOWN");

        assertFalse(result);
        verify(playerAchievementRepository, never()).save(any());
    }

    @Test
    @DisplayName("award - achievement with 0 coins reward - does not call creditService")
    void award_zeroCoinsReward_doesNotAwardCoins() {
        AchievementEntity ach = achievement("FIRST_GAME", 0);
        PlayerEntity player = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);

        when(playerAchievementRepository.existsByPlayer_IdAndAchievement_Code(1L, "FIRST_GAME")).thenReturn(false);
        when(achievementRepository.findByCode("FIRST_GAME")).thenReturn(Optional.of(ach));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(playerAchievementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        boolean result = achievementService.award(1L, "FIRST_GAME");

        assertTrue(result);
        verifyNoInteractions(creditService);
    }

    @Test
    @DisplayName("award - player not found - throws ResourceNotFoundException")
    void award_playerNotFound_throws() {
        AchievementEntity ach = achievement("FIRST_WIN", 100);
        when(playerAchievementRepository.existsByPlayer_IdAndAchievement_Code(99L, "FIRST_WIN")).thenReturn(false);
        when(achievementRepository.findByCode("FIRST_WIN")).thenReturn(Optional.of(ach));
        when(playerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> achievementService.award(99L, "FIRST_WIN"));
    }

    @Test
    @DisplayName("getPlayerAchievements - returns mapped DTOs")
    void getPlayerAchievements_returnsMapped() {
        AchievementEntity ach = achievement("FIRST_WIN", 100);
        PlayerEntity player = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);
        PlayerAchievementEntity pa = new PlayerAchievementEntity();
        pa.setPlayer(player);
        pa.setAchievement(ach);
        pa.setEarnedAt(LocalDateTime.now());

        when(playerAchievementRepository.findAllByPlayer_Id(1L)).thenReturn(List.of(pa));

        List<AchievementDto> result = achievementService.getPlayerAchievements(1L);

        assertEquals(1, result.size());
        assertEquals("FIRST_WIN", result.get(0).code());
        assertEquals(100, result.get(0).coinsReward());
    }

    private AchievementEntity achievement(String code, int coins) {
        AchievementEntity e = new AchievementEntity();
        e.setId(1L);
        e.setCode(code);
        e.setName(code);
        e.setDescription("desc");
        e.setCoinsReward(coins);
        return e;
    }
}
