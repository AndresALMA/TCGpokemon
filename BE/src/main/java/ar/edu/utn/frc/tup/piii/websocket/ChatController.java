package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.ChatMessageService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.time.Instant;

/**
 * In-game chat relay. Identity is taken from the handshake Principal — never from the payload —
 * so a client cannot speak as another player (RNF-05: backend validates all inputs).
 */
@Controller
public class ChatController {

    static final int MAX_TEXT_LENGTH = 280;

    private final SimpMessagingTemplate messaging;
    private final PlayerRepository playerRepository;
    private final ChatMessageService chatMessageService;

    public ChatController(SimpMessagingTemplate messaging, PlayerRepository playerRepository,
                          ChatMessageService chatMessageService) {
        this.messaging = messaging;
        this.playerRepository = playerRepository;
        this.chatMessageService = chatMessageService;
    }

    @MessageMapping("/game/{gameId}/chat")
    public void handleChat(@DestinationVariable String gameId, @Payload ChatMessage incoming,
                           Principal principal) {
        if (principal == null) {
            return; // Anonymous connections cannot chat.
        }
        String text = sanitize(incoming.text());
        if (text == null) {
            return;
        }
        String playerId = principal.getName();
        ChatMessage stamped = new ChatMessage(
                gameId,
                playerId,
                resolveUsername(playerId),
                text,
                Instant.now()
        );
        // Persist before broadcasting so the history matches what every client sees (V71).
        chatMessageService.persist(stamped);
        messaging.convertAndSend("/topic/game/" + gameId + "/chat", stamped);
    }

    /** Trims, drops blank messages, strips control characters and caps the length. */
    private String sanitize(String text) {
        if (text == null) {
            return null;
        }
        String cleaned = text.replaceAll("\\p{Cntrl}", " ").trim();
        if (cleaned.isEmpty()) {
            return null;
        }
        return cleaned.length() > MAX_TEXT_LENGTH ? cleaned.substring(0, MAX_TEXT_LENGTH) : cleaned;
    }

    private String resolveUsername(String playerId) {
        try {
            return playerRepository.findById(Long.valueOf(playerId))
                    .map(PlayerEntity::getUsername)
                    .orElse("Jugador " + playerId);
        } catch (NumberFormatException e) {
            return "Jugador " + playerId;
        }
    }
}
