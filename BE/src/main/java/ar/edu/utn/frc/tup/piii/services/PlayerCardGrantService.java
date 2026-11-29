package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassCardRewardResponse;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassInventoryResponse;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;

/**
 * Shared collaborator for granting cards to players, building inventory snapshots,
 * and computing duplicate-card credit values. Both {@code BattlePassServiceImpl}
 * and {@code PackServiceImpl} delegate to this service so grant/inventory logic
 * stays in a single place.
 */
public interface PlayerCardGrantService {

    /**
     * Persists a card grant to {@code player_cards} (4-copy cap). If the player
     * already holds 4 copies, the card is NOT added and instead the duplicate
     * credit value is included in the response.
     *
     * @param player the player receiving the card
     * @param card   the card to grant
     * @return a response carrying quantity, duplicate credits, and card metadata
     */
    BattlePassCardRewardResponse grantCard(PlayerEntity player, CardEntity card);

    /**
     * Builds a full inventory snapshot for the player: credit balance, cosmetic
     * items, and the complete owned-card map.
     *
     * @param player the player whose inventory is read
     * @return the inventory snapshot DTO
     */
    BattlePassInventoryResponse inventoryResponse(PlayerEntity player);

    /**
     * Returns the credit value for a capped duplicate card based on rarity.
     * <ul>
     *   <li>ultra-rare (ultra / secret / promo / mega / ex) → 400</li>
     *   <li>rare → 150</li>
     *   <li>everything else → 50</li>
     * </ul>
     *
     * @param rarity the card's rarity string (may be {@code null})
     * @return the credit value for that rarity tier
     */
    int duplicateValue(String rarity);
}
