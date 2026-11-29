package ar.edu.utn.frc.tup.piii.dtos.battlepass;

import java.util.List;

public record BattlePassClaimResponse(
        BattlePassRewardResponse reward,
        List<BattlePassCardRewardResponse> cards,
        BattlePassStateResponse state
) {
}
