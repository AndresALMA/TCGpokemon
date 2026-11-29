package ar.edu.utn.frc.tup.piii.dtos.battlepass;

import java.time.Instant;

public record BattlePassQuestResponse(
        String id,
        String actionType,
        String description,
        int current,
        int target,
        int xpReward,
        boolean completed,
        Instant expiresAt
) {
}
