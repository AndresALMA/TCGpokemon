package ar.edu.utn.frc.tup.piii.websocket;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.Set;

/**
 * Relays ephemeral pet emotes between players. Identity comes from the handshake Principal —
 * never the payload — so a client cannot emote as another player (RNF-05). Only a fixed set of
 * cosmetic emote names is accepted; the value never touches game state.
 */
@Controller
public class EmoteController {

    private static final Set<String> ALLOWED_EMOTES = Set.of("greet", "victory", "idle");

    private final SimpMessagingTemplate messaging;

    public EmoteController(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    @MessageMapping("/game/{gameId}/emote")
    public void handleEmote(@DestinationVariable String gameId, @Payload EmoteMessage incoming,
                            java.security.Principal principal) {
        if (principal == null || incoming == null || !ALLOWED_EMOTES.contains(incoming.emote())) {
            return;
        }
        EmoteMessage stamped = new EmoteMessage(gameId, principal.getName(), incoming.emote());
        messaging.convertAndSend("/topic/game/" + gameId + "/emote", stamped);
    }
}
