package ar.edu.utn.frc.tup.piii.dtos.pets;

import java.time.LocalDateTime;

public record AchievementDto(
        String code,
        String name,
        String description,
        int coinsReward,
        LocalDateTime earnedAt
) {}
