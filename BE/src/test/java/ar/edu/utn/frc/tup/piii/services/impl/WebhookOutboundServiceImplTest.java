package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.pets.AchievementDto;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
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

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebhookOutboundServiceImplTest {

    @Mock
    private RestClient restClient;

    @Mock
    private PlayerRepository playerRepository;

    private WebhookOutboundServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new WebhookOutboundServiceImpl("http://external-site.com", "my-secret-key", playerRepository);
        ReflectionTestUtils.setField(service, "restClient", restClient);
    }

    @Test
    @DisplayName("notifyGameEnded - skipped when externalSiteUrl is empty")
    void notifyGameEnded_skippedWhenUrlEmpty() {
        WebhookOutboundServiceImpl emptyService =
                new WebhookOutboundServiceImpl("", "my-secret-key", playerRepository);
        emptyService.notifyGameEnded(1L, 100, Collections.emptyList());
        verifyNoInteractions(restClient);
    }

    @Test
    @DisplayName("notifyGameEnded - skipped when the player has no linked external account")
    void notifyGameEnded_skippedWhenPlayerNotLinked() {
        when(playerRepository.findById(12L)).thenReturn(Optional.of(
                new PlayerEntity(12L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0)));

        service.notifyGameEnded(12L, 150, Collections.emptyList());

        verifyNoInteractions(restClient);
    }

    @Test
    @DisplayName("notifyGameEnded - sends webhook successfully")
    @SuppressWarnings("unchecked")
    void notifyGameEnded_sendsWebhookSuccessfully() {
        RestClient.RequestBodyUriSpec requestBodyUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec requestBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);
        PlayerEntity entity = new PlayerEntity(12L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);
        entity.setExternalUserId("USER123");

        when(playerRepository.findById(12L)).thenReturn(Optional.of(entity));
        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity()).thenReturn(mock(ResponseEntity.class));

        List<AchievementDto> achievements = List.of(new AchievementDto("ach-1", "Champion", "Desc", 100, java.time.LocalDateTime.now()));

        assertDoesNotThrow(() -> service.notifyGameEnded(12L, 150, achievements));

        verify(restClient, times(1)).post();
        verify(requestBodyUriSpec, times(1)).uri("http://external-site.com/api/tcg/game-ended");
        verify(requestBodySpec, times(2)).header(anyString(), anyString()); // Secret + Content-Type
        verify(requestBodySpec, times(1)).body(any(Object.class));
        verify(requestBodySpec, times(1)).retrieve();
        verify(responseSpec, times(1)).toBodilessEntity();
    }

    @Test
    @DisplayName("notifyGameEnded - handles exceptions gracefully")
    @SuppressWarnings("unchecked")
    void notifyGameEnded_handlesExceptionGracefully() {
        RestClient.RequestBodyUriSpec requestBodyUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec requestBodySpec = mock(RestClient.RequestBodySpec.class);
        PlayerEntity entity = new PlayerEntity(12L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);
        entity.setExternalUserId("USER123");

        when(playerRepository.findById(12L)).thenReturn(Optional.of(entity));
        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenThrow(new RuntimeException("Connection timed out"));

        assertDoesNotThrow(() -> service.notifyGameEnded(12L, 150, Collections.emptyList()));

        verify(restClient, times(1)).post();
        verify(requestBodySpec, times(1)).retrieve();
    }

    @Test
    @DisplayName("syncNewPlayerAccount - skipped when externalSiteUrl is empty")
    void syncNewPlayerAccount_skippedWhenUrlEmpty() {
        WebhookOutboundServiceImpl emptyService =
                new WebhookOutboundServiceImpl("", "my-secret-key", playerRepository);
        emptyService.syncNewPlayerAccount(1L, "Ash", "ash@pokemon.com", 5000);
        verifyNoInteractions(restClient);
    }

    @Test
    @DisplayName("syncNewPlayerAccount - links the player with the externalUserId returned by the site")
    @SuppressWarnings("unchecked")
    void syncNewPlayerAccount_linksReturnedExternalUserId() {
        RestClient.RequestBodyUriSpec requestBodyUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec requestBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);
        PlayerEntity entity = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);

        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri("http://external-site.com/api/tcg/users")).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(Map.class)).thenReturn(Map.of("externalUserId", "USER123"));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(entity));

        assertDoesNotThrow(() -> service.syncNewPlayerAccount(1L, "Ash", "ash@pokemon.com", 5000));

        assertEquals("USER123", entity.getExternalUserId());
        verify(playerRepository, times(1)).save(entity);
    }

    @Test
    @DisplayName("syncNewPlayerAccount - handles exceptions gracefully")
    @SuppressWarnings("unchecked")
    void syncNewPlayerAccount_handlesExceptionGracefully() {
        RestClient.RequestBodyUriSpec requestBodyUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec requestBodySpec = mock(RestClient.RequestBodySpec.class);

        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenThrow(new RuntimeException("Connection timed out"));

        assertDoesNotThrow(() -> service.syncNewPlayerAccount(1L, "Ash", "ash@pokemon.com", 5000));

        verify(playerRepository, never()).save(any());
    }

    @Test
    @DisplayName("notifyCoinsSpent - skipped when the player has no linked external account")
    void notifyCoinsSpent_skippedWhenPlayerNotLinked() {
        when(playerRepository.findById(12L)).thenReturn(Optional.of(
                new PlayerEntity(12L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0)));

        service.notifyCoinsSpent(12L, 500);

        verifyNoInteractions(restClient);
    }

    @Test
    @DisplayName("notifyCoinsSpent - sends webhook successfully")
    @SuppressWarnings("unchecked")
    void notifyCoinsSpent_sendsWebhookSuccessfully() {
        RestClient.RequestBodyUriSpec requestBodyUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec requestBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);
        PlayerEntity entity = new PlayerEntity(12L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);
        entity.setExternalUserId("USER123");

        when(playerRepository.findById(12L)).thenReturn(Optional.of(entity));
        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity()).thenReturn(mock(ResponseEntity.class));

        assertDoesNotThrow(() -> service.notifyCoinsSpent(12L, 500));

        verify(restClient, times(1)).post();
        verify(requestBodyUriSpec, times(1)).uri("http://external-site.com/api/tcg/coins-spent");
        verify(requestBodySpec, times(1)).retrieve();
    }

    @Test
    @DisplayName("notifyCoinsSpent - handles exceptions gracefully")
    @SuppressWarnings("unchecked")
    void notifyCoinsSpent_handlesExceptionGracefully() {
        RestClient.RequestBodyUriSpec requestBodyUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec requestBodySpec = mock(RestClient.RequestBodySpec.class);
        PlayerEntity entity = new PlayerEntity(12L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);
        entity.setExternalUserId("USER123");

        when(playerRepository.findById(12L)).thenReturn(Optional.of(entity));
        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenThrow(new RuntimeException("Connection timed out"));

        assertDoesNotThrow(() -> service.notifyCoinsSpent(12L, 500));

        verify(requestBodySpec, times(1)).retrieve();
    }
}
