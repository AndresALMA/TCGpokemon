package ar.edu.utn.frc.tup.piii.dtos.battlepass;

import java.time.Instant;
import java.util.List;

public record BattlePassStateResponse(
        String seasonId,
        int level,
        int xp,
        int xpRequired,
        boolean premium,
        Instant endsAt,
        Instant dailyResetAt,
        List<BattlePassQuestResponse> quests,
        List<BattlePassRewardResponse> rewards,
        BattlePassInventoryResponse inventory
) {
}
