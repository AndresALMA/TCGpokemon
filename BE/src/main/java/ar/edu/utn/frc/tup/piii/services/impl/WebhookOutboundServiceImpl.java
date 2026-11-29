package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassCardRewardResponse;
import ar.edu.utn.frc.tup.piii.dtos.pets.AchievementDto;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.WebhookOutboundService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class WebhookOutboundServiceImpl implements WebhookOutboundService {

    private static final Logger log = LoggerFactory.getLogger(WebhookOutboundServiceImpl.class);

    private final RestClient restClient;
    private final String webhookSecret;
    private final String externalSiteUrl;
    private final PlayerRepository playerRepository;

    public WebhookOutboundServiceImpl(
            @Value("${pets.external-site.url:}") String externalSiteUrl,
            @Value("${pets.external-site.webhook-secret:}") String webhookSecret,
            PlayerRepository playerRepository) {
        this.externalSiteUrl = externalSiteUrl;
        this.webhookSecret = webhookSecret;
        this.playerRepository = playerRepository;
        this.restClient = RestClient.create();
    }

    @Override
    @Async
    public void notifyGameEnded(Long playerId, int coinsEarned, List<AchievementDto> achievements) {
        if (externalSiteUrl == null || externalSiteUrl.isBlank()) {
            log.debug("External site URL not configured — skipping webhook");
            return;
        }

        String externalUserId = playerRepository.findById(playerId)
                .map(PlayerEntity::getExternalUserId)
                .filter(id -> id != null && !id.isBlank())
                .orElse(null);
        if (externalUserId == null) {
            log.debug("Player {} is not linked to an external account — skipping game-ended webhook", playerId);
            return;
        }

        Map<String, Object> payload = Map.of(
                "externalUserId", externalUserId,
                "playerId", playerId,
                "coinsEarned", coinsEarned,
                "achievements", achievements.stream().map(AchievementDto::code).toList()
        );

        try {
            restClient.post()
                    .uri(externalSiteUrl + "/api/tcg/game-ended")
                    .header("X-TCG-Webhook-Secret", webhookSecret)
                    .header("Content-Type", "application/json")
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Webhook sent for player {} ({} coins, {} achievements)", playerId, coinsEarned, achievements.size());
        } catch (Exception e) {
            log.error("Failed to send webhook for player {}: {}", playerId, e.getMessage());
        }
    }

    @Override
    @Async
    public void syncNewPlayerAccount(Long playerId, String username, String email, int currentCoins) {
        if (externalSiteUrl == null || externalSiteUrl.isBlank()) {
            log.debug("External site URL not configured — skipping new-player sync webhook");
            return;
        }

        Map<String, Object> payload = Map.of(
                "playerId", playerId,
                "username", username,
                "email", email,
                "currentCoins", currentCoins
        );

        try {
            Map<?, ?> response = restClient.post()
                    .uri(externalSiteUrl + "/api/tcg/users")
                    .header("X-TCG-Webhook-Secret", webhookSecret)
                    .header("Content-Type", "application/json")
                    .body(payload)
                    .retrieve()
                    .body(Map.class);

            Object externalUserId = response != null ? response.get("externalUserId") : null;
            if (externalUserId instanceof String externalId && !externalId.isBlank()) {
                playerRepository.findById(playerId).ifPresent(entity -> {
                    entity.setExternalUserId(externalId);
                    playerRepository.save(entity);
                });
            }
            log.info("New-player sync webhook sent for player {}", playerId);
        } catch (Exception e) {
            log.error("Failed to sync new player {} with external site: {}", playerId, e.getMessage());
        }
    }

    @Override
    @Async
    public void notifyCoinsSpent(Long playerId, int amount) {
        if (externalSiteUrl == null || externalSiteUrl.isBlank()) {
            log.debug("External site URL not configured — skipping coins-spent webhook");
            return;
        }

        String externalUserId = playerRepository.findById(playerId)
                .map(PlayerEntity::getExternalUserId)
                .filter(id -> id != null && !id.isBlank())
                .orElse(null);
        if (externalUserId == null) {
            log.debug("Player {} is not linked to an external account — skipping coins-spent webhook", playerId);
            return;
        }

        Map<String, Object> payload = Map.of(
                "externalUserId", externalUserId,
                "amount", amount,
                "transactionId", java.util.UUID.randomUUID().toString()
        );

        try {
            restClient.post()
                    .uri(externalSiteUrl + "/api/tcg/coins-spent")
                    .header("X-TCG-Webhook-Secret", webhookSecret)
                    .header("Content-Type", "application/json")
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
            log.info("coins-spent webhook sent for player {} ({} coins)", playerId, amount);
        } catch (Exception e) {
            log.error("Failed to send coins-spent webhook for player {}: {}", playerId, e.getMessage());
        }
    }

    @Override
    @Async
    public void notifyPackOpened(Long playerId, List<BattlePassCardRewardResponse> cards) {
        if (externalSiteUrl == null || externalSiteUrl.isBlank()) {
            log.debug("External site URL not configured — skipping pack-opened webhook");
            return;
        }

        String externalUserId = playerRepository.findById(playerId)
                .map(PlayerEntity::getExternalUserId)
                .filter(id -> id != null && !id.isBlank())
                .orElse(null);
        if (externalUserId == null) {
            log.debug("Player {} is not linked to an external account — skipping pack-opened webhook", playerId);
            return;
        }

        List<Map<String, String>> cardPayload = cards.stream()
                .map(c -> Map.of(
                        "cardId", c.id(),
                        "cardName", c.name(),
                        "rarity", c.rarity() != null ? c.rarity() : ""))
                .toList();

        Map<String, Object> payload = Map.of(
                "externalUserId", externalUserId,
                "eventId", java.util.UUID.randomUUID().toString(),
                "cards", cardPayload
        );

        try {
            restClient.post()
                    .uri(externalSiteUrl + "/api/tcg/pack-opened")
                    .header("X-TCG-Webhook-Secret", webhookSecret)
                    .header("Content-Type", "application/json")
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
            log.info("pack-opened webhook sent for player {} ({} cards)", playerId, cards.size());
        } catch (Exception e) {
            log.error("Failed to send pack-opened webhook for player {}: {}", playerId, e.getMessage());
        }
    }
}
