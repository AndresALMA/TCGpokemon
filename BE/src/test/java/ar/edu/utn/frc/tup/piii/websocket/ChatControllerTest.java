package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.ChatMessageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ChatControllerTest {

    private SimpMessagingTemplate messaging;
    private PlayerRepository playerRepository;
    private ChatMessageService chatMessageService;
    private ChatController controller;

    private final Principal player7 = () -> "7";

    @BeforeEach
    void setUp() {
        messaging = mock(SimpMessagingTemplate.class);
        playerRepository = mock(PlayerRepository.class);
        chatMessageService = mock(ChatMessageService.class);
        controller = new ChatController(messaging, playerRepository, chatMessageService);
    }

    private ChatMessage incoming(String playerId, String username, String text) {
        return new ChatMessage("g-1", playerId, username, text, null);
    }

    @Test
    void identityComesFromPrincipal_notFromPayload() {
        when(playerRepository.findById(7L)).thenReturn(Optional.of(
                new PlayerEntity(7L, "ash", "ash@poke.com", LocalDateTime.now())));

        controller.handleChat("g-1", incoming("999", "FakeName", "hola"), player7);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messaging).convertAndSend(eq("/topic/game/g-1/chat"), captor.capture());
        ChatMessage sent = (ChatMessage) captor.getValue();
        assertThat(sent.playerId()).isEqualTo("7");
        assertThat(sent.username()).isEqualTo("ash");
        assertThat(sent.text()).isEqualTo("hola");
        assertThat(sent.sentAt()).isNotNull();
    }

    @Test
    void validMessage_isPersistedBeforeBroadcast() {
        when(playerRepository.findById(7L)).thenReturn(Optional.of(
                new PlayerEntity(7L, "ash", "ash@poke.com", LocalDateTime.now())));

        controller.handleChat("g-1", incoming("7", "ash", "hola"), player7);

        ArgumentCaptor<ChatMessage> captor = ArgumentCaptor.forClass(ChatMessage.class);
        verify(chatMessageService).persist(captor.capture());
        ChatMessage persisted = captor.getValue();
        assertThat(persisted.playerId()).isEqualTo("7");
        assertThat(persisted.username()).isEqualTo("ash");
        assertThat(persisted.text()).isEqualTo("hola");
    }

    @Test
    void withoutPrincipal_messageIsDropped() {
        controller.handleChat("g-1", incoming("7", "ash", "hola"), null);
        verifyNoInteractions(messaging, chatMessageService);
    }

    @Test
    void blankText_isDropped() {
        controller.handleChat("g-1", incoming("7", "ash", "   \n\t "), player7);
        verifyNoInteractions(messaging, chatMessageService);
    }

    @Test
    void nullText_isDropped() {
        controller.handleChat("g-1", incoming("7", "ash", null), player7);
        verifyNoInteractions(messaging, chatMessageService);
    }

    @Test
    void longText_isTruncatedToMaxLength() {
        when(playerRepository.findById(7L)).thenReturn(Optional.of(
                new PlayerEntity(7L, "ash", "ash@poke.com", LocalDateTime.now())));

        controller.handleChat("g-1", incoming("7", "ash", "x".repeat(1000)), player7);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messaging).convertAndSend(any(String.class), captor.capture());
        assertThat(((ChatMessage) captor.getValue()).text())
                .hasSize(ChatController.MAX_TEXT_LENGTH);
    }

    @Test
    void controlCharacters_areStripped() {
        when(playerRepository.findById(7L)).thenReturn(Optional.of(
                new PlayerEntity(7L, "ash", "ash@poke.com", LocalDateTime.now())));

        controller.handleChat("g-1", incoming("7", "ash", "ho\u0007la!"), player7);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messaging).convertAndSend(any(String.class), captor.capture());
        assertThat(((ChatMessage) captor.getValue()).text()).isEqualTo("ho la!");
    }

    @Test
    void unknownPlayer_getsFallbackUsername() {
        when(playerRepository.findById(7L)).thenReturn(Optional.empty());

        controller.handleChat("g-1", incoming("7", "ash", "hola"), player7);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messaging).convertAndSend(any(String.class), captor.capture());
        assertThat(((ChatMessage) captor.getValue()).username()).isEqualTo("Jugador 7");
    }

    @Test
    void nonNumericPrincipal_getsFallbackUsername() {
        Principal guest = () -> "guest-7";

        controller.handleChat("g-1", incoming("7", "ash", "hola"), guest);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messaging).convertAndSend(any(String.class), captor.capture());
        assertThat(((ChatMessage) captor.getValue()).username()).isEqualTo("Jugador guest-7");
    }
}
