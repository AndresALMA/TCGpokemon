package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassCardRewardResponse;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassInventoryResponse;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerInventoryItemEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerInventoryItemRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.PlayerCardGrantService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared implementation of {@link PlayerCardGrantService}. Extracted from
 * {@code BattlePassServiceImpl} so both battle-pass rewards and pack-opening
 * flows use a single authoritative grant path.
 *
 * <p>Annotated with {@code REQUIRED} propagation so this service participates
 * in the caller's transaction (e.g. {@code PackServiceImpl.openPack()}'s
 * {@code @Transactional} boundary).
 */
@Service
@Transactional(propagation = Propagation.REQUIRED)
public class PlayerCardGrantServiceImpl implements PlayerCardGrantService {

    private final PlayerCardRepository playerCardRepository;
    private final PlayerInventoryItemRepository inventoryRepository;
    private final PlayerRepository playerRepository;

    public PlayerCardGrantServiceImpl(
            PlayerCardRepository playerCardRepository,
            PlayerInventoryItemRepository inventoryRepository,
            PlayerRepository playerRepository
    ) {
        this.playerCardRepository = playerCardRepository;
        this.inventoryRepository = inventoryRepository;
        this.playerRepository = playerRepository;
    }

    @Override
    public BattlePassCardRewardResponse grantCard(PlayerEntity player, CardEntity card) {
        PlayerCardEntity owned = playerCardRepository
                .findByPlayerIdAndCardId(player.getId(), card.getId())
                .orElseGet(() -> newPlayerCard(player, card));

        // Capture ownership state BEFORE the grant: a card is "new" only when the
        // player held 0 copies. This is the single authoritative source for the
        // isNew flag consumed by both pack-opening and battle-pass reward flows.
        boolean wasNew = owned.getQuantity() == 0;

        int duplicateCredits = 0;
        if (owned.getQuantity() < 4) {
            owned.setQuantity(owned.getQuantity() + 1);
            owned.setUpdatedAt(Instant.now());
            playerCardRepository.save(owned);
        } else {
            duplicateCredits = duplicateValue(card.getRarity());
            player.setCredits(player.getCredits() + duplicateCredits);
            playerRepository.save(player);
        }

        return new BattlePassCardRewardResponse(
                card.getId(),
                card.getName(),
                card.getImageUrl(),
                card.getRarity(),
                owned.getQuantity(),
                duplicateCredits,
                wasNew
        );
    }

    @Override
    public BattlePassInventoryResponse inventoryResponse(PlayerEntity player) {
        Map<String, Integer> items = new LinkedHashMap<>();
        for (PlayerInventoryItemEntity item : inventoryRepository.findByPlayerId(player.getId())) {
            items.put(item.getItemType() + ":" + item.getItemKey(), item.getQuantity());
        }
        Map<String, Integer> cards = new LinkedHashMap<>();
        for (PlayerCardEntity card : playerCardRepository.findByPlayerId(player.getId())) {
            cards.put(card.getCard().getId(), card.getQuantity());
        }
        return new BattlePassInventoryResponse(player.getCredits(), items, cards);
    }

    @Override
    public int duplicateValue(String rarity) {
        String normalized = rarity == null ? "" : rarity.toLowerCase();
        if (normalized.contains("ultra") || normalized.contains("secret")
                || normalized.contains("promo") || normalized.contains("mega")
                || normalized.contains("ex")) {
            return 400;
        }
        if (normalized.contains("rare")) {
            return 150;
        }
        return 50;
    }

    // ── private helpers ──────────────────────────────────────────────────────

    private PlayerCardEntity newPlayerCard(PlayerEntity player, CardEntity card) {
        PlayerCardEntity entity = new PlayerCardEntity();
        entity.setPlayer(player);
        entity.setCard(card);
        entity.setQuantity(0);
        entity.setUpdatedAt(Instant.now());
        return entity;
    }
}
