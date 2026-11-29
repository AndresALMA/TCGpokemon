package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.repositories.GamePlayerRepository;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.support.DefaultHandshakeHandler;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Creates a STOMP Principal only when the requested player is seated in the requested game.
 */
@Component
public class PlayerHandshakeHandler extends DefaultHandshakeHandler {

    private final GamePlayerRepository gamePlayerRepository;

    public PlayerHandshakeHandler(GamePlayerRepository gamePlayerRepository) {
        this.gamePlayerRepository = gamePlayerRepository;
    }

    @Override
    protected Principal determineUser(ServerHttpRequest request, WebSocketHandler wsHandler,
                                      Map<String, Object> attributes) {
        Map<String, String> params = parseQuery(request.getURI().getQuery());
        Optional<String> gameId = Optional.ofNullable(params.get("gameId")).filter(v -> !v.isBlank());
        Optional<String> playerIdParam = Optional.ofNullable(params.get("playerId")).filter(v -> !v.isBlank());

        if (gameId.isPresent() && playerIdParam.isPresent()) {
            String playerId = playerIdParam.get();
            if (!isParticipant(gameId.get(), playerId)) {
                throw new IllegalArgumentException("Invalid WebSocket player for game");
            }
            attributes.put("gameId", gameId.get());
            attributes.put("playerId", playerId);
            return () -> playerId;
        }

        return super.determineUser(request, wsHandler, attributes);
    }

    private boolean isParticipant(String gameId, String playerId) {
        try {
            return gamePlayerRepository.existsByGame_GameIdAndPlayerId(gameId, Long.valueOf(playerId));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private Map<String, String> parseQuery(String query) {
        if (query == null || query.isBlank()) {
            return Map.of();
        }
        return Arrays.stream(query.split("&"))
                .map(part -> part.split("=", 2))
                .filter(pair -> pair.length == 2)
                .collect(Collectors.toMap(
                        pair -> decode(pair[0]),
                        pair -> decode(pair[1]),
                        (left, right) -> right
                ));
    }

    private String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }
}
