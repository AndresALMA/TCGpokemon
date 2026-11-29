package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.players.PurchaseSyncResponseDto;

import java.util.List;

public interface ExternalPurchaseService {

    /**
     * Mirrors a completed purchase from pokemon.lmstores.com: deducts {@code totalPrice} coins
     * from the linked player and grants ownership of any {@code cardIds} that exist in the TPI
     * catalog (Canal E, ver docs/INTEGRACION_SITIO_EXTERNO_CONTRATO.md). Idempotent by
     * {@code transactionId} — a repeated call is a no-op.
     */
    PurchaseSyncResponseDto applyPurchase(String externalUserId, String transactionId, int totalPrice,
                                           List<String> cardIds);
}
