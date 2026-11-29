package ar.edu.utn.frc.tup.piii.dtos.battlepass;

import java.util.Map;

public record BattlePassInventoryResponse(
        int credits,
        Map<String, Integer> items,
        Map<String, Integer> cards
) {
}
