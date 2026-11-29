package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.events.GameFinishedEvent;
import ar.edu.utn.frc.tup.piii.entities.GamePlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.GamePlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Reports finished games to pokemon.lmstores.com so it can award TCG points to linked accounts
 * (Fase 2 — sync de cuentas, ver docs/INTEGRACION_SITIO_EXTERNO_CONTRATO.md Canal A).
 */
@Component
public class WebhookGameEventListener implements GameEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(WebhookGameEventListener.class);
    private static final int MAX_ATTEMPTS = 3;
    private static final long[] BACKOFF_MILLIS = {1000, 3000, 9000};

    private final GamePlayerRepository gamePlayerRepository;
    private final PlayerRepository playerRepository;
    private final RestClient restClient;
    private final String externalSiteUrl;
    private final String webhookSecret;

    public WebhookGameEventListener(
            GamePlayerRepository gamePlayerRepository,
            PlayerRepository playerRepository,
            @Value("${pets.external-site.url:}") String externalSiteUrl,
            @Value("${pets.external-site.webhook-secret:}") String webhookSecret) {
        this.gamePlayerRepository = gamePlayerRepository;
        this.playerRepository = playerRepository;
        this.externalSiteUrl = externalSiteUrl;
        this.webhookSecret = webhookSecret;
        this.restClient = RestClient.create();
    }

    @Override
    @Async
    public void publish(GameEvent event) {
        if (!(event instanceof GameFinishedEvent finished)) {
            return;
        }
        if (externalSiteUrl == null || externalSiteUrl.isBlank()) {
            log.debug("External site URL not configured — skipping match-result webhook");
            return;
        }

        List<GamePlayerEntity> participants = gamePlayerRepository
                .findByGame_GameIdOrderBySeatAsc(finished.gameId());
        if (participants.size() != 2 || finished.winnerId() == null) {
            log.debug("Game {} has no resolvable winner/loser pair — skipping match-result webhook",
                    finished.gameId());
            return;
        }

        Long winnerPlayerId = Long.valueOf(finished.winnerId());
        Long loserPlayerId = participants.stream()
                .map(GamePlayerEntity::getPlayerId)
                .filter(id -> !id.equals(winnerPlayerId))
                .findFirst()
                .orElse(null);
        if (loserPlayerId == null) {
            log.debug("Game {} could not resolve a distinct loser — skipping match-result webhook",
                    finished.gameId());
            return;
        }

        Optional<PlayerEntity> winner = playerRepository.findById(winnerPlayerId);
        Optional<PlayerEntity> loser = playerRepository.findById(loserPlayerId);
        boolean winnerLinked = winner.map(PlayerEntity::getExternalUserId).filter(id -> !id.isBlank()).isPresent();
        boolean loserLinked = loser.map(PlayerEntity::getExternalUserId).filter(id -> !id.isBlank()).isPresent();
        if (!winnerLinked && !loserLinked) {
            log.debug("Neither player in game {} is linked to an external account — skipping webhook",
                    finished.gameId());
            return;
        }

        Map<String, Object> payload = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "gameId", finished.gameId(),
                "occurredAt", Instant.now().toString(),
                "reason", mapReason(finished.reason()),
                "winner", playerPayload(winner.orElse(null), winnerPlayerId),
                "loser", playerPayload(loser.orElse(null), loserPlayerId),
                "turns", finished.turn()
        );

        sendWithRetries(payload, finished.gameId());
    }

    private Map<String, Object> playerPayload(PlayerEntity player, Long playerId) {
        if (player == null) {
            return Map.of("playerId", String.valueOf(playerId));
        }
        Map<String, Object> map = new java.util.HashMap<>();
        map.put("playerId", String.valueOf(player.getId()));
        map.put("playerName", player.getUsername());
        if (player.getExternalUserId() != null && !player.getExternalUserId().isBlank()) {
            map.put("externalUserId", player.getExternalUserId());
        }
        return map;
    }

    private String mapReason(String engineReason) {
        if (engineReason == null) {
            return "prizes";
        }
        return switch (engineReason) {
            case "CONCEDE" -> "concede";
            case "empty_deck" -> "empty_deck";
            default -> "prizes";
        };
    }

    private void sendWithRetries(Map<String, Object> payload, String gameId) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                restClient.post()
                        .uri(externalSiteUrl + "/api/tcg/match-result")
                        .header("X-TCG-Webhook-Secret", webhookSecret)
                        .header("Content-Type", "application/json")
                        .body(payload)
                        .retrieve()
                        .toBodilessEntity();
                log.info("match-result webhook sent for game {} (attempt {})", gameId, attempt);
                return;
            } catch (Exception e) {
                if (attempt == MAX_ATTEMPTS) {
                    log.error("match-result webhook failed for game {} after {} attempts: {}",
                            gameId, MAX_ATTEMPTS, e.getMessage());
                    return;
                }
                log.warn("match-result webhook attempt {} failed for game {}: {} — retrying",
                        attempt, gameId, e.getMessage());
                sleep(BACKOFF_MILLIS[attempt - 1]);
            }
        }
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
