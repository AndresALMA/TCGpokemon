package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassClaimResponse;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassStateResponse;

public interface BattlePassService {
    BattlePassStateResponse getState(Long playerId);
    BattlePassClaimResponse claimReward(Long playerId, int level);
    void recordAction(Long playerId, String actionType, String eventKey);
}
