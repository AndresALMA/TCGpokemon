package ar.edu.utn.frc.tup.piii.websocket;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Guards STOMP SUBSCRIBE frames (RNF-05). The per-player state topic carries the subscriber's full
 * hand, so without this check any connected client could subscribe to the opponent's topic and read
 * their hidden cards — the DTO filtering in {@code GameStateMapper} only helps if the transport
 * refuses to deliver another player's view.
 *
 * <ul>
 *   <li>{@code /topic/game/{gid}/state/{pid}} — only the handshake-authenticated player {@code pid},
 *       and only for the game they joined.</li>
 *   <li>Any other {@code /topic/game/{gid}/**} (events, chat, spectator state) — public information,
 *       but a client that authenticated for one game cannot subscribe into a different game.</li>
 * </ul>
 */
@Component
public class SubscriptionAuthInterceptor implements ChannelInterceptor {

    private static final Pattern PLAYER_STATE_TOPIC =
            Pattern.compile("^/topic/game/([^/]+)/state/([^/]+)$");
    private static final Pattern GAME_TOPIC =
            Pattern.compile("^/topic/game/([^/]+)(/.*)?$");

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
        if (!StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            return message;
        }
        String destination = accessor.getDestination();
        if (destination == null) {
            return message;
        }

        Matcher playerState = PLAYER_STATE_TOPIC.matcher(destination);
        if (playerState.matches()) {
            requireOwnStateTopic(accessor, playerState.group(1), playerState.group(2), destination);
            return message;
        }

        Matcher gameTopic = GAME_TOPIC.matcher(destination);
        if (gameTopic.matches()) {
            requireSameGame(accessor, gameTopic.group(1), destination);
        }
        return message;
    }

    private void requireOwnStateTopic(StompHeaderAccessor accessor, String gameId, String playerId,
                                      String destination) {
        Principal user = accessor.getUser();
        if (user == null || !playerId.equals(user.getName())) {
            throw new MessagingException(
                    "Subscription denied: " + destination + " belongs to another player.");
        }
        requireSameGame(accessor, gameId, destination);
    }

    private void requireSameGame(StompHeaderAccessor accessor, String gameId, String destination) {
        Map<String, Object> attributes = accessor.getSessionAttributes();
        Object joinedGame = attributes == null ? null : attributes.get("gameId");
        if (joinedGame != null && !joinedGame.equals(gameId)) {
            throw new MessagingException(
                    "Subscription denied: " + destination + " belongs to a different game.");
        }
    }
}
