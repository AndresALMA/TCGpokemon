package ar.edu.utn.frc.tup.piii.dtos.pack;

import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassInventoryResponse;

import java.util.List;

/**
 * Response body for {@code POST /packs/open}.
 *
 * @param cards     the cards rolled in this pack opening
 * @param inventory a full inventory snapshot after the transaction completes
 */
public record PackOpenResponse(
        List<PackCardResult> cards,
        BattlePassInventoryResponse inventory
) {}
