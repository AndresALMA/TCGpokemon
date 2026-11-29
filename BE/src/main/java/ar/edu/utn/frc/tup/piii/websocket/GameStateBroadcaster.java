package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.mappers.GameStateMapper;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pushes player-filtered game state and private errors over STOMP (C5 §5.4).
 *
 * <ul>
 *   <li>{@code /topic/game/{id}/state/{playerId}} — each player's own filtered view.</li>
 *   <li>{@code /topic/game/{id}/state} — spectator view (no hands revealed).</li>
 *   <li>{@code /user/queue/errors} — private error for a single player (rejected action).</li>
 * </ul>
 *
 * Game events (knockouts, turn changes, ...) are published separately by
 * {@link WebSocketGameEventPublisher} on {@code /topic/game/{id}/events}.
 */
@Component
public class GameStateBroadcaster {

    private final SimpMessagingTemplate messagingTemplate;
    private final GameStateMapper mapper;

    public GameStateBroadcaster(SimpMessagingTemplate messagingTemplate, GameStateMapper mapper) {
        this.messagingTemplate = messagingTemplate;
        this.mapper = mapper;
    }

    /** Sends every participant their own filtered view, plus a spectator view on the base topic. */
    public void broadcastState(GameState state) {
        String base = "/topic/game/" + state.getGameId() + "/state";
        messagingTemplate.convertAndSend(base, mapper.toPlayerView(state, null));
        sendPlayerView(state, base, state.getPlayer1() == null ? null : state.getPlayer1().getPlayerId());
        sendPlayerView(state, base, state.getPlayer2() == null ? null : state.getPlayer2().getPlayerId());
    }

    /** Sends a private error to a single player's {@code /user/queue/errors}. */
    public void sendError(String playerId, String gameId, String message) {
        if (playerId == null) {
            return;
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("gameId", gameId);
        body.put("error", message);
        messagingTemplate.convertAndSendToUser(playerId, "/queue/errors", body);
    }

    private void sendPlayerView(GameState state, String base, String playerId) {
        if (playerId != null) {
            messagingTemplate.convertAndSend(base + "/" + playerId, mapper.toPlayerView(state, playerId));
        }
    }
}
