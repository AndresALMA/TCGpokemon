package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.players.PurchaseSyncResponseDto;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PurchaseWebhookEventEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.PurchaseWebhookEventRepository;
import ar.edu.utn.frc.tup.piii.services.CreditService;
import ar.edu.utn.frc.tup.piii.services.ExternalPurchaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ExternalPurchaseServiceImpl implements ExternalPurchaseService {

    private static final Logger log = LoggerFactory.getLogger(ExternalPurchaseServiceImpl.class);

    private final PlayerRepository playerRepository;
    private final CardRepository cardRepository;
    private final PlayerCardRepository playerCardRepository;
    private final CreditService creditService;
    private final PurchaseWebhookEventRepository purchaseWebhookEventRepository;

    public ExternalPurchaseServiceImpl(PlayerRepository playerRepository,
                                        CardRepository cardRepository,
                                        PlayerCardRepository playerCardRepository,
                                        CreditService creditService,
                                        PurchaseWebhookEventRepository purchaseWebhookEventRepository) {
        this.playerRepository = playerRepository;
        this.cardRepository = cardRepository;
        this.playerCardRepository = playerCardRepository;
        this.creditService = creditService;
        this.purchaseWebhookEventRepository = purchaseWebhookEventRepository;
    }

    @Override
    public PurchaseSyncResponseDto applyPurchase(String externalUserId, String transactionId, int totalPrice,
                                                  List<String> cardIds) {
        if (purchaseWebhookEventRepository.existsById(transactionId)) {
            log.debug("Purchase {} already processed — skipping", transactionId);
            return new PurchaseSyncResponseDto(true, true, true, List.of());
        }

        Optional<PlayerEntity> playerOpt = playerRepository.findByExternalUserId(externalUserId);
        if (playerOpt.isEmpty()) {
            log.warn("Purchase {}: no player linked to externalUserId {} — credits/cards not applied",
                    transactionId, externalUserId);
            purchaseWebhookEventRepository.save(new PurchaseWebhookEventEntity(transactionId, OffsetDateTime.now()));
            return new PurchaseSyncResponseDto(true, false, false, List.of());
        }
        PlayerEntity player = playerOpt.get();

        creditService.adjustCreditsUnchecked(player.getId(), -totalPrice);

        List<String> granted = new ArrayList<>();
        for (String cardId : Optional.ofNullable(cardIds).orElse(Collections.emptyList())) {
            Optional<CardEntity> cardOpt = cardRepository.findById(cardId);
            if (cardOpt.isEmpty()) {
                log.warn("Purchase {}: card {} not found in catalog — skipped", transactionId, cardId);
                continue;
            }
            grantCard(player, cardOpt.get());
            granted.add(cardId);
        }

        purchaseWebhookEventRepository.save(new PurchaseWebhookEventEntity(transactionId, OffsetDateTime.now()));
        log.info("Purchase {} applied for player {}: -{} credits, {} cards granted",
                transactionId, player.getId(), totalPrice, granted.size());
        return new PurchaseSyncResponseDto(true, false, true, granted);
    }

    private void grantCard(PlayerEntity player, CardEntity card) {
        PlayerCardEntity owned = playerCardRepository
                .findByPlayerIdAndCardId(player.getId(), card.getId())
                .orElseGet(() -> newPlayerCard(player, card));
        if (owned.getQuantity() >= 4) {
            log.debug("Player {} already owns the max 4 copies of {} — purchase grants nothing more",
                    player.getId(), card.getId());
            return;
        }
        owned.setQuantity(owned.getQuantity() + 1);
        owned.setUpdatedAt(Instant.now());
        playerCardRepository.save(owned);
    }

    private PlayerCardEntity newPlayerCard(PlayerEntity player, CardEntity card) {
        PlayerCardEntity entity = new PlayerCardEntity();
        entity.setPlayer(player);
        entity.setCard(card);
        entity.setQuantity(0);
        entity.setUpdatedAt(Instant.now());
        return entity;
    }
}
