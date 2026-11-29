package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.mappers.GameStateMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GameStateBroadcasterTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @Mock
    private GameStateMapper mapper;

    private GameStateBroadcaster broadcaster;

    @BeforeEach
    void setUp() {
        broadcaster = new GameStateBroadcaster(messagingTemplate, mapper);
    }

    private GameState buildState(String gameId, String p1Id, String p2Id) {
        GameState state = new GameState();
        state.setGameId(gameId);
        GameState.PlayerState p1 = new GameState.PlayerState();
        p1.setPlayerId(p1Id);
        GameState.PlayerState p2 = new GameState.PlayerState();
        p2.setPlayerId(p2Id);
        state.setPlayer1(p1);
        state.setPlayer2(p2);
        return state;
    }

    @Nested
    @DisplayName("broadcastState")
    class BroadcastStateTests {

        @Test
        @DisplayName("sends spectator view to base topic")
        void broadcastState_sendsSpectatorViewToBaseTopic() {
            GameState state = buildState("g1", "p1", "p2");
            GameStateView spectatorView = new GameStateView();
            GameStateView p1View = new GameStateView();
            GameStateView p2View = new GameStateView();
            when(mapper.toPlayerView(state, null)).thenReturn(spectatorView);
            when(mapper.toPlayerView(state, "p1")).thenReturn(p1View);
            when(mapper.toPlayerView(state, "p2")).thenReturn(p2View);

            broadcaster.broadcastState(state);

            verify(messagingTemplate).convertAndSend("/topic/game/g1/state", (Object) spectatorView);
        }

        @Test
        @DisplayName("sends player-1 filtered view to p1 topic")
        void broadcastState_sendsP1ViewToP1Topic() {
            GameState state = buildState("g1", "p1", "p2");
            GameStateView view = new GameStateView();
            when(mapper.toPlayerView(eq(state), any())).thenReturn(view);

            broadcaster.broadcastState(state);

            verify(messagingTemplate).convertAndSend("/topic/game/g1/state/p1", (Object) view);
        }

        @Test
        @DisplayName("sends player-2 filtered view to p2 topic")
        void broadcastState_sendsP2ViewToP2Topic() {
            GameState state = buildState("g1", "p1", "p2");
            GameStateView view = new GameStateView();
            when(mapper.toPlayerView(eq(state), any())).thenReturn(view);

            broadcaster.broadcastState(state);

            verify(messagingTemplate).convertAndSend("/topic/game/g1/state/p2", (Object) view);
        }

        @Test
        @DisplayName("sends exactly 3 messages per broadcastState call")
        void broadcastState_sendsExactlyThreeMessages() {
            GameState state = buildState("g1", "p1", "p2");
            GameStateView view = new GameStateView();
            when(mapper.toPlayerView(any(), any())).thenReturn(view);

            broadcaster.broadcastState(state);

            verify(messagingTemplate, times(3)).convertAndSend(anyString(), (Object) any());
        }

        @Test
        @DisplayName("null player1: sendPlayerView skips null playerId")
        void broadcastState_nullPlayer1_skipsP1View() {
            GameState state = new GameState();
            state.setGameId("g1");
            state.setPlayer1(null);
            GameState.PlayerState p2 = new GameState.PlayerState();
            p2.setPlayerId("p2");
            state.setPlayer2(p2);
            GameStateView view = new GameStateView();
            when(mapper.toPlayerView(any(), any())).thenReturn(view);

            broadcaster.broadcastState(state);

            verify(messagingTemplate, times(2)).convertAndSend(anyString(), (Object) any());
            verify(messagingTemplate, never()).convertAndSend(eq("/topic/game/g1/state/null"), (Object) any());
        }

        @Test
        @DisplayName("null player2: sendPlayerView skips null playerId")
        void broadcastState_nullPlayer2_skipsP2View() {
            GameState state = new GameState();
            state.setGameId("g2");
            GameState.PlayerState p1 = new GameState.PlayerState();
            p1.setPlayerId("p1");
            state.setPlayer1(p1);
            state.setPlayer2(null);
            GameStateView view = new GameStateView();
            when(mapper.toPlayerView(any(), any())).thenReturn(view);

            broadcaster.broadcastState(state);

            verify(messagingTemplate, times(2)).convertAndSend(anyString(), (Object) any());
        }
    }

    @Nested
    @DisplayName("sendError")
    class SendErrorTests {

        @Test
        @DisplayName("sends error body to user queue")
        void sendError_sendsBodyWithGameIdAndMessage() {
            broadcaster.sendError("p1", "g1", "Not your turn");

            ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
            verify(messagingTemplate).convertAndSendToUser(eq("p1"), eq("/queue/errors"), captor.capture());

            Object body = captor.getValue();
            assertInstanceOf(Map.class, body);
            Map<?, ?> map = (Map<?, ?>) body;
            assertEquals("g1", map.get("gameId"));
            assertEquals("Not your turn", map.get("error"));
        }

        @Test
        @DisplayName("null playerId: sendError returns without sending")
        void sendError_nullPlayerId_noMessageSent() {
            broadcaster.sendError(null, "g1", "some error");
            verifyNoInteractions(messagingTemplate);
        }
    }
}
