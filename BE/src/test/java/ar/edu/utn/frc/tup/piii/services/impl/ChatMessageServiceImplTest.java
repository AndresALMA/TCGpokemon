package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.entities.GameChatMessageEntity;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.repositories.GameChatMessageRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.websocket.ChatMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatMessageServiceImplTest {

    @Mock
    private GameChatMessageRepository chatRepository;
    @Mock
    private GameRepository gameRepository;

    private ChatMessageServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ChatMessageServiceImpl(chatRepository, gameRepository);
    }

    private GameEntity gameWithStatus(GameStatus status) {
        GameEntity game = new GameEntity();
        game.setGameId("g-1");
        game.setStatus(status);
        return game;
    }

    private ChatMessage message(String text) {
        return new ChatMessage("g-1", "7", "ash", text, Instant.now());
    }

    @Test
    void persist_storesMessage_whenGameIsActive() {
        when(gameRepository.findByGameId("g-1")).thenReturn(Optional.of(gameWithStatus(GameStatus.ACTIVE)));

        service.persist(message("hola"));

        ArgumentCaptor<GameChatMessageEntity> captor = ArgumentCaptor.forClass(GameChatMessageEntity.class);
        verify(chatRepository).save(captor.capture());
        GameChatMessageEntity saved = captor.getValue();
        assertThat(saved.getPlayerId()).isEqualTo(7L);
        assertThat(saved.getUsername()).isEqualTo("ash");
        assertThat(saved.getText()).isEqualTo("hola");
    }

    @Test
    void persist_isNoOp_whenGameIsFinished() {
        when(gameRepository.findByGameId("g-1")).thenReturn(Optional.of(gameWithStatus(GameStatus.FINISHED)));

        service.persist(message("hola"));

        verify(chatRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void persist_isNoOp_whenGameIsUnknown() {
        when(gameRepository.findByGameId("g-1")).thenReturn(Optional.empty());

        service.persist(message("hola"));

        verify(chatRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void persist_storesNullPlayerId_forNonNumericPrincipal() {
        when(gameRepository.findByGameId("g-1")).thenReturn(Optional.of(gameWithStatus(GameStatus.ACTIVE)));

        service.persist(new ChatMessage("g-1", "guest-7", "ash", "hola", Instant.now()));

        ArgumentCaptor<GameChatMessageEntity> captor = ArgumentCaptor.forClass(GameChatMessageEntity.class);
        verify(chatRepository).save(captor.capture());
        assertThat(captor.getValue().getPlayerId()).isNull();
    }

    @Test
    void history_returnsMessagesOldestFirst_whenGameIsActive() {
        when(gameRepository.findByGameId("g-1")).thenReturn(Optional.of(gameWithStatus(GameStatus.ACTIVE)));
        GameChatMessageEntity row = new GameChatMessageEntity();
        row.setPlayerId(7L);
        row.setUsername("ash");
        row.setText("hola");
        row.setSentAt(Instant.now());
        when(chatRepository.findByGame_GameIdOrderBySentAtAsc("g-1")).thenReturn(List.of(row));

        List<ChatMessage> history = service.history("g-1");

        assertThat(history).hasSize(1);
        assertThat(history.get(0).playerId()).isEqualTo("7");
        assertThat(history.get(0).text()).isEqualTo("hola");
    }

    @Test
    void history_purgesAndReturnsEmpty_whenGameIsFinished() {
        when(gameRepository.findByGameId("g-1")).thenReturn(Optional.of(gameWithStatus(GameStatus.FINISHED)));

        List<ChatMessage> history = service.history("g-1");

        assertThat(history).isEmpty();
        verify(chatRepository).deleteByGame_GameId("g-1");
    }

    @Test
    void history_purgesAndReturnsEmpty_whenGameIsUnknown() {
        when(gameRepository.findByGameId("g-1")).thenReturn(Optional.empty());

        List<ChatMessage> history = service.history("g-1");

        assertThat(history).isEmpty();
        verify(chatRepository).deleteByGame_GameId("g-1");
    }
}
