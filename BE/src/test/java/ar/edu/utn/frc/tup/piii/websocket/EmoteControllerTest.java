package ar.edu.utn.frc.tup.piii.websocket;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.security.Principal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class EmoteControllerTest {

    @Mock
    private SimpMessagingTemplate messaging;

    private EmoteController controller;

    private final Principal player1 = () -> "player1";

    @BeforeEach
    void setUp() {
        controller = new EmoteController(messaging);
    }

    @Nested
    @DisplayName("handleEmote — happy paths")
    class HappyPaths {

        @Test
        @DisplayName("valid emote 'greet' is relayed to topic with stamped identity")
        void greetEmote_relayedWithPlayerIdentity() {
            EmoteMessage incoming = new EmoteMessage(null, null, "greet");

            controller.handleEmote("game-1", incoming, player1);

            ArgumentCaptor<EmoteMessage> captor = ArgumentCaptor.forClass(EmoteMessage.class);
            verify(messaging).convertAndSend(eq("/topic/game/game-1/emote"), captor.capture());
            EmoteMessage sent = captor.getValue();
            assertEquals("game-1", sent.gameId());
            assertEquals("player1", sent.playerId());
            assertEquals("greet", sent.emote());
        }

        @Test
        @DisplayName("payload playerId is ignored and principal identity is stamped")
        void payloadPlayerId_ignoredInFavorOfPrincipal() {
            EmoteMessage incoming = new EmoteMessage("game-1", "fake-player", "victory");
            Principal realPrincipal = () -> "real-player";

            controller.handleEmote("game-1", incoming, realPrincipal);

            ArgumentCaptor<EmoteMessage> captor = ArgumentCaptor.forClass(EmoteMessage.class);
            verify(messaging).convertAndSend(eq("/topic/game/game-1/emote"), captor.capture());
            EmoteMessage sent = captor.getValue();
            assertEquals("game-1", sent.gameId());
            assertEquals("real-player", sent.playerId());
            assertEquals("victory", sent.emote());
        }

        @Test
        @DisplayName("valid emote 'victory' is relayed to correct game topic")
        void victoryEmote_relayedToCorrectTopic() {
            controller.handleEmote("game-42", new EmoteMessage(null, null, "victory"), player1);
            verify(messaging).convertAndSend(eq("/topic/game/game-42/emote"), any(EmoteMessage.class));
        }

        @Test
        @DisplayName("valid emote 'idle' is relayed correctly")
        void idleEmote_relayed() {
            controller.handleEmote("g", new EmoteMessage(null, null, "idle"), player1);
            verify(messaging).convertAndSend(eq("/topic/game/g/emote"), any(EmoteMessage.class));
        }

        @Test
        @DisplayName("all three allowed emotes are dispatched without error")
        void allAllowedEmotes_allDispatched() {
            for (String emote : List.of("greet", "victory", "idle")) {
                controller.handleEmote("g", new EmoteMessage(null, null, emote), player1);
            }
            verify(messaging, times(3)).convertAndSend(any(String.class), any(EmoteMessage.class));
        }
    }

    @Nested
    @DisplayName("handleEmote — guard paths (no relay)")
    class GuardPaths {

        @Test
        @DisplayName("null principal: message is silently dropped")
        void nullPrincipal_messageDropped() {
            controller.handleEmote("game-1", new EmoteMessage(null, null, "greet"), null);
            verifyNoInteractions(messaging);
        }

        @Test
        @DisplayName("null incoming payload: message is silently dropped")
        void nullIncoming_messageDropped() {
            controller.handleEmote("game-1", null, player1);
            verifyNoInteractions(messaging);
        }

        @Test
        @DisplayName("invalid emote name: message is silently dropped")
        void invalidEmote_messageDropped() {
            controller.handleEmote("game-1", new EmoteMessage(null, null, "hack_client"), player1);
            verifyNoInteractions(messaging);
        }

        @Test
        @DisplayName("empty emote string: message is silently dropped")
        void emptyEmote_messageDropped() {
            controller.handleEmote("game-1", new EmoteMessage(null, null, ""), player1);
            verifyNoInteractions(messaging);
        }

        @Test
        @DisplayName("uppercase emote string: message is silently dropped")
        void uppercaseEmote_messageDropped() {
            controller.handleEmote("game-1", new EmoteMessage(null, null, "GREET"), player1);
            verifyNoInteractions(messaging);
        }
    }
}
