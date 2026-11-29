package ar.edu.utn.frc.tup.piii.dtos.battlepass;

public record BattlePassCardRewardResponse(
        String id,
        String name,
        String imageUrl,
        String rarity,
        int quantity,
        int duplicateCredits,
        boolean isNew
) {
}
