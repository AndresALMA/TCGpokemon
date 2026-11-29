package ar.edu.utn.frc.tup.piii.dtos.players;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

import java.util.List;

/**
 * Payload sent by pokemon.lmstores.com when a purchase completes on the site, so the TPI can
 * mirror the spend in coins and grant any cards that are also playable in the game
 * (Canal E, ver docs/INTEGRACION_SITIO_EXTERNO_CONTRATO.md).
 */
@Value
@AllArgsConstructor(access = AccessLevel.PUBLIC)
public class IntegrationPurchaseRequestDto {

    @NotBlank(message = "externalUserId is required")
    String externalUserId;

    @NotBlank(message = "transactionId is required")
    String transactionId;

    @PositiveOrZero(message = "totalPrice cannot be negative")
    int totalPrice;

    /** TPI card ids (e.g. "xy1-42") tagged as playable on the site's purchased cards. */
    List<String> cardIds;
}
