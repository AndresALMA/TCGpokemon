package ar.edu.utn.frc.tup.piii.dtos.battlepass;

public record BattlePassRewardResponse(
        int level,
        String type,
        String label,
        int amount,
        String itemKey,
        String imageUrl,
        boolean premium,
        String status
) {
}
