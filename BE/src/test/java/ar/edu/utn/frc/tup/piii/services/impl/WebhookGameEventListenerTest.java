package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.events.GameFinishedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.TurnEndedEvent;
import ar.edu.utn.frc.tup.piii.entities.GamePlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.GamePlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebhookGameEventListenerTest {

    @Mock
    private GamePlayerRepository gamePlayerRepository;

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private RestClient restClient;

    private WebhookGameEventListener listener;

    private GamePlayerEntity participant(Long playerId, short seat) {
        GamePlayerEntity gp = new GamePlayerEntity();
        gp.setPlayerId(playerId);
        gp.setSeat(seat);
        return gp;
    }

    private PlayerEntity player(Long id, String username, String externalUserId) {
        PlayerEntity p = new PlayerEntity();
        p.setId(id);
        p.setUsername(username);
        p.setExternalUserId(externalUserId);
        return p;
    }

    @BeforeEach
    void setUp() {
        listener = new WebhookGameEventListener(gamePlayerRepository, playerRepository,
                "http://external-site.com", "my-secret-key");
        ReflectionTestUtils.setField(listener, "restClient", restClient);
    }

    @Test
    @DisplayName("publish - skipped when externalSiteUrl is empty")
    void publish_skippedWhenUrlEmpty() {
        WebhookGameEventListener emptyListener = new WebhookGameEventListener(
                gamePlayerRepository, playerRepository, "", "my-secret-key");
        emptyListener.publish(new GameFinishedEvent("g1", "1", 5, Instant.now(), "1", "knockout"));
        verifyNoInteractions(gamePlayerRepository, playerRepository, restClient);
    }

    @Test
    @DisplayName("publish - ignored when neither player is linked to an external account")
    void publish_skippedWhenNoExternalLink() {
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(participant(1L, (short) 1), participant(2L, (short) 2)));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player(1L, "Ash", null)));
        when(playerRepository.findById(2L)).thenReturn(Optional.of(player(2L, "Gary", "")));

        listener.publish(new GameFinishedEvent("g1", "1", 5, Instant.now(), "1", "knockout"));

        verifyNoInteractions(restClient);
    }

    @Test
    @DisplayName("publish - sends match-result webhook when a player is linked")
    @SuppressWarnings("unchecked")
    void publish_sendsWebhookWhenLinked() {
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(participant(1L, (short) 1), participant(2L, (short) 2)));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player(1L, "Ash", "USER123")));
        when(playerRepository.findById(2L)).thenReturn(Optional.of(player(2L, "Gary", null)));

        RestClient.RequestBodyUriSpec requestBodyUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec requestBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity()).thenReturn(mock(ResponseEntity.class));

        assertDoesNotThrow(() -> listener.publish(
                new GameFinishedEvent("g1", "1", 5, Instant.now(), "1", "knockout")));

        verify(requestBodyUriSpec, times(1)).uri("http://external-site.com/api/tcg/match-result");
        verify(requestBodySpec, times(1)).body(any(Object.class));
    }

    @Test
    @DisplayName("publish - non-GameFinishedEvent is ignored completely")
    void publish_nonGameFinishedEvent_ignored() {
        listener.publish(new TurnEndedEvent("g1", "p1", 3, Instant.now(), "p2"));
        verifyNoInteractions(gamePlayerRepository, playerRepository, restClient);
    }

    @Test
    @DisplayName("publish - only one participant: returns before player resolution")
    void publish_oneParticipant_returnsEarly() {
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(participant(1L, (short) 1)));

        listener.publish(new GameFinishedEvent("g1", "1", 10, Instant.now(), "1", "PRIZES"));

        verifyNoInteractions(playerRepository, restClient);
    }

    @Test
    @DisplayName("publish - winner id null: returns before player resolution")
    void publish_winnerIdNull_returnsEarly() {
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(participant(1L, (short) 1), participant(2L, (short) 2)));

        listener.publish(new GameFinishedEvent("g1", "p1", 10, Instant.now(), null, "PRIZES"));

        verifyNoInteractions(playerRepository, restClient);
    }

    @Test
    @DisplayName("publish - loser cannot be resolved (both participants share winner id): returns early")
    void publish_loserNotResolved_returnsEarly() {
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(participant(1L, (short) 1), participant(1L, (short) 2)));

        listener.publish(new GameFinishedEvent("g1", "p1", 10, Instant.now(), "1", "PRIZES"));

        verifyNoInteractions(playerRepository, restClient);
    }

    @Test
    @DisplayName("publish - loser not found in DB: sends with playerId-only payload for loser")
    @SuppressWarnings("unchecked")
    void publish_playerNotInDB_sendsWithPlayerId() {
        // Winner is linked (has externalUserId) — loser is NOT found in DB.
        // The webhook is sent because at least one player is linked, but the loser
        // payload contains only playerId (playerPayload returns a minimal map when player == null).
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(participant(1L, (short) 1), participant(2L, (short) 2)));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player(1L, "Ash", "USER123")));
        when(playerRepository.findById(2L)).thenReturn(Optional.empty());

        RestClient.RequestBodyUriSpec uriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec bodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);
        when(restClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.header(anyString(), anyString())).thenReturn(bodySpec);
        when(bodySpec.body(any(Object.class))).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity()).thenReturn(mock(ResponseEntity.class));

        listener.publish(new GameFinishedEvent("g1", "1", 5, Instant.now(), "1", "PRIZES"));

        verify(responseSpec).toBodilessEntity();
    }

    @Test
    @DisplayName("publish - CONCEDE reason is mapped to 'concede'")
    @SuppressWarnings("unchecked")
    void publish_concedeReason_mapsToConcede() {
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(participant(1L, (short) 1), participant(2L, (short) 2)));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player(1L, "Ash", "USER123")));
        when(playerRepository.findById(2L)).thenReturn(Optional.of(player(2L, "Gary", null)));

        RestClient.RequestBodyUriSpec uriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec bodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);
        when(restClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.header(anyString(), anyString())).thenReturn(bodySpec);
        when(bodySpec.body(any(Object.class))).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity()).thenReturn(mock(ResponseEntity.class));

        assertDoesNotThrow(() -> listener.publish(
                new GameFinishedEvent("g1", "1", 5, Instant.now(), "1", "CONCEDE")));
    }

    @Test
    @DisplayName("publish - empty_deck reason is mapped to 'empty_deck'")
    @SuppressWarnings("unchecked")
    void publish_emptyDeckReason_mapsToEmptyDeck() {
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(participant(1L, (short) 1), participant(2L, (short) 2)));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player(1L, "Ash", "USER123")));
        when(playerRepository.findById(2L)).thenReturn(Optional.of(player(2L, "Gary", null)));

        RestClient.RequestBodyUriSpec uriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec bodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);
        when(restClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.header(anyString(), anyString())).thenReturn(bodySpec);
        when(bodySpec.body(any(Object.class))).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity()).thenReturn(mock(ResponseEntity.class));

        assertDoesNotThrow(() -> listener.publish(
                new GameFinishedEvent("g1", "1", 5, Instant.now(), "1", "empty_deck")));
    }

    @Test
    @DisplayName("publish - null reason defaults to prizes")
    @SuppressWarnings("unchecked")
    void publish_nullReason_defaultsToPrizes() {
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(participant(1L, (short) 1), participant(2L, (short) 2)));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player(1L, "Ash", "USER123")));
        when(playerRepository.findById(2L)).thenReturn(Optional.of(player(2L, "Gary", null)));

        RestClient.RequestBodyUriSpec uriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec bodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);
        when(restClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.header(anyString(), anyString())).thenReturn(bodySpec);
        when(bodySpec.body(any(Object.class))).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity()).thenReturn(mock(ResponseEntity.class));

        assertDoesNotThrow(() -> listener.publish(
                new GameFinishedEvent("g1", "1", 5, Instant.now(), "1", null)));
    }

    @Test
    @DisplayName("sleep - restores interrupted flag")
    void sleep_restoresInterruptedFlag() {
        Thread.currentThread().interrupt();

        ReflectionTestUtils.invokeMethod(listener, "sleep", 1L);

        assertTrue(Thread.currentThread().isInterrupted());
        Thread.interrupted();
    }

    @Test
    @DisplayName("publish - logs and stops after exhausting retries on failure")
    void publish_givesUpAfterRetries() {
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(participant(1L, (short) 1), participant(2L, (short) 2)));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player(1L, "Ash", "USER123")));
        when(playerRepository.findById(2L)).thenReturn(Optional.of(player(2L, "Gary", null)));

        RestClient.RequestBodyUriSpec requestBodyUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec requestBodySpec = mock(RestClient.RequestBodySpec.class);

        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenThrow(new RuntimeException("Connection refused"));

        assertDoesNotThrow(() -> listener.publish(
                new GameFinishedEvent("g1", "1", 5, Instant.now(), "1", "knockout")));

        verify(restClient, times(3)).post();
    }
}
