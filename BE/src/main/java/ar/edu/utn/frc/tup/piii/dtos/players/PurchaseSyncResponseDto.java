package ar.edu.utn.frc.tup.piii.dtos.players;

import java.util.List;

/** Response for POST /integration/purchases (Canal E). */
public record PurchaseSyncResponseDto(boolean ok, boolean duplicate, boolean playerFound, List<String> grantedCardIds) {
}
