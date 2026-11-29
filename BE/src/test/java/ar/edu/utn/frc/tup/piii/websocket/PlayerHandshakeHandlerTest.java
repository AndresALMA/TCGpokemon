package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.repositories.GamePlayerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.web.socket.WebSocketHandler;

import java.net.URI;
import java.security.Principal;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlayerHandshakeHandlerTest {

    @Mock
    private GamePlayerRepository gamePlayerRepository;

    @Test
    void determineUser_acceptsPlayerSeatedInGame() {
        when(gamePlayerRepository.existsByGame_GameIdAndPlayerId("game-1", 7L)).thenReturn(true);
        TestableHandler handler = new TestableHandler(gamePlayerRepository);
        HashMap<String, Object> attributes = new HashMap<>();

        Principal principal = handler.determine(request("http://localhost/ws?gameId=game-1&playerId=7"),
                mock(WebSocketHandler.class), attributes);

        assertEquals("7", principal.getName());
        assertEquals("game-1", attributes.get("gameId"));
        assertEquals("7", attributes.get("playerId"));
    }

    @Test
    void determineUser_rejectsPlayerNotSeatedInGame() {
        when(gamePlayerRepository.existsByGame_GameIdAndPlayerId("game-1", 99L)).thenReturn(false);
        TestableHandler handler = new TestableHandler(gamePlayerRepository);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> handler.determine(request("http://localhost/ws?gameId=game-1&playerId=99"),
                        mock(WebSocketHandler.class), new HashMap<>()));

        assertTrue(ex.getMessage().contains("Invalid WebSocket player"));
    }

    @Test
    void determineUser_rejectsNonNumericPlayerId() {
        TestableHandler handler = new TestableHandler(gamePlayerRepository);

        assertThrows(IllegalArgumentException.class,
                () -> handler.determine(request("http://localhost/ws?gameId=game-1&playerId=abc"),
                        mock(WebSocketHandler.class), new HashMap<>()));
    }

    @Test
    void determineUser_missingPlayerFallsBackToDefaultHandler() {
        TestableHandler handler = new TestableHandler(gamePlayerRepository);
        HashMap<String, Object> attributes = new HashMap<>();

        Principal principal = handler.determine(request("http://localhost/ws?gameId=game-1"),
                mock(WebSocketHandler.class), attributes);

        assertNull(principal);
        assertTrue(attributes.isEmpty());
        verify(gamePlayerRepository, never()).existsByGame_GameIdAndPlayerId("game-1", 7L);
    }

    @Test
    void determineUser_withoutQueryFallsBackToDefaultHandler() {
        TestableHandler handler = new TestableHandler(gamePlayerRepository);

        Principal principal = handler.determine(request("http://localhost/ws"),
                mock(WebSocketHandler.class), new HashMap<>());

        assertNull(principal);
    }

    @Test
    void determineUser_duplicateQueryParamUsesLastValue() {
        when(gamePlayerRepository.existsByGame_GameIdAndPlayerId("game-1", 7L)).thenReturn(true);
        TestableHandler handler = new TestableHandler(gamePlayerRepository);

        Principal principal = handler.determine(
                request("http://localhost/ws?gameId=wrong&gameId=game-1&playerId=7"),
                mock(WebSocketHandler.class), new HashMap<>());

        assertEquals("7", principal.getName());
        verify(gamePlayerRepository).existsByGame_GameIdAndPlayerId("game-1", 7L);
    }

    private ServerHttpRequest request(String uri) {
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        when(request.getURI()).thenReturn(URI.create(uri));
        return request;
    }

    private static class TestableHandler extends PlayerHandshakeHandler {
        TestableHandler(GamePlayerRepository gamePlayerRepository) {
            super(gamePlayerRepository);
        }

        Principal determine(ServerHttpRequest request, WebSocketHandler wsHandler,
                            HashMap<String, Object> attributes) {
            return super.determineUser(request, wsHandler, attributes);
        }
    }
}
