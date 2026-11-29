package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.requests.CreateGameRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.JoinGameRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.QuickMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.responses.GameSummaryResponse;
import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.entities.GamePlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.GamePlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.services.impl.MatchmakingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchmakingServiceTest {

    @Mock private GameSessionService sessionService;
    @Mock private GameRepository gameRepository;
    @Mock private GamePlayerRepository gamePlayerRepository;

    private MatchmakingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MatchmakingServiceImpl(sessionService, gameRepository, gamePlayerRepository);
    }

    @Test
    @DisplayName("quickMatch - open game by another player with valid creator deck - joins it")
    void quickMatch_openGame_joins() {
        GameEntity waiting = waitingEntity("g1");
        when(gameRepository.findPublicByStatusAndCreatedAtAfterOrderByCreatedAtAsc(eq(GameStatus.WAITING), any(LocalDateTime.class)))
                .thenReturn(List.of(waiting));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(seat(1L, 10L)));
        when(sessionService.isDeckPlayable(10L)).thenReturn(true);
        GameStateView joined = new GameStateView();
        joined.setGameId("g1");
        when(sessionService.joinGame(eq("g1"), any(JoinGameRequest.class))).thenReturn(joined);

        GameStateView result = service.quickMatch(new QuickMatchRequest(2L, 20L));

        assertEquals("g1", result.getGameId());
        verify(sessionService).joinGame(eq("g1"), any(JoinGameRequest.class));
        verify(sessionService, never()).createGame(any());
    }

    @Test
    @DisplayName("quickMatch - no open games - creates a new one")
    void quickMatch_noOpenGames_creates() {
        when(gameRepository.findPublicByStatusAndCreatedAtAfterOrderByCreatedAtAsc(eq(GameStatus.WAITING), any(LocalDateTime.class))).thenReturn(List.of());
        when(sessionService.createGame(any(CreateGameRequest.class)))
                .thenReturn(new GameSummaryResponse("new-g", GameStatus.WAITING, 2L, null, null, null, null, null));
        GameStateView created = new GameStateView();
        created.setGameId("new-g");
        when(sessionService.getGame("new-g", 2L)).thenReturn(created);

        GameStateView result = service.quickMatch(new QuickMatchRequest(2L, 20L));

        assertEquals("new-g", result.getGameId());
        verify(sessionService).createGame(any(CreateGameRequest.class));
        verify(sessionService, never()).joinGame(any(), any());
    }

    @Test
    @DisplayName("quickMatch - only own waiting game - creates a new one instead of self-joining")
    void quickMatch_onlyOwnGame_creates() {
        GameEntity ownGame = waitingEntity("own");
        when(gameRepository.findPublicByStatusAndCreatedAtAfterOrderByCreatedAtAsc(eq(GameStatus.WAITING), any(LocalDateTime.class)))
                .thenReturn(List.of(ownGame));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("own"))
                .thenReturn(List.of(seat(2L, 20L)));
        when(sessionService.createGame(any(CreateGameRequest.class)))
                .thenReturn(new GameSummaryResponse("new-g", GameStatus.WAITING, 2L, null, null, null, null, null));
        when(sessionService.getGame("new-g", 2L)).thenReturn(new GameStateView());

        service.quickMatch(new QuickMatchRequest(2L, 20L));

        verify(sessionService, never()).joinGame(any(), any());
        verify(sessionService).createGame(any(CreateGameRequest.class));
    }

    @Test
    @DisplayName("quickMatch - WAITING room with invalid creator deck - skips it and creates new game")
    void quickMatch_invalidCreatorDeck_skipsRoomAndCreatesNew() {
        GameEntity g1 = waitingEntity("g1");
        when(gameRepository.findPublicByStatusAndCreatedAtAfterOrderByCreatedAtAsc(eq(GameStatus.WAITING), any(LocalDateTime.class)))
                .thenReturn(List.of(g1));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(seat(1L, 10L)));
        when(sessionService.isDeckPlayable(10L)).thenReturn(false);
        when(sessionService.createGame(any(CreateGameRequest.class)))
                .thenReturn(new GameSummaryResponse("new-g", GameStatus.WAITING, 2L, null, null, null, null, null));
        when(sessionService.getGame("new-g", 2L)).thenReturn(new GameStateView());

        service.quickMatch(new QuickMatchRequest(2L, 20L));

        verify(sessionService, never()).joinGame(any(), any());
        verify(sessionService).createGame(any(CreateGameRequest.class));
    }

    @Test
    @DisplayName("quickMatch - first room has invalid creator deck, second has valid - joins second room")
    void quickMatch_firstRoomInvalidCreatorDeck_joinsSecondRoom() {
        GameEntity g1 = waitingEntity("g1");
        GameEntity g2 = waitingEntity("g2");
        when(gameRepository.findPublicByStatusAndCreatedAtAfterOrderByCreatedAtAsc(eq(GameStatus.WAITING), any(LocalDateTime.class)))
                .thenReturn(List.of(g1, g2));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(seat(1L, 10L)));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g2"))
                .thenReturn(List.of(seat(1L, 11L)));
        when(sessionService.isDeckPlayable(10L)).thenReturn(false);
        when(sessionService.isDeckPlayable(11L)).thenReturn(true);
        GameStateView joined = new GameStateView();
        joined.setGameId("g2");
        when(sessionService.joinGame(eq("g2"), any(JoinGameRequest.class))).thenReturn(joined);

        GameStateView result = service.quickMatch(new QuickMatchRequest(2L, 20L));

        assertEquals("g2", result.getGameId());
        verify(sessionService, never()).joinGame(eq("g1"), any());
        verify(sessionService).joinGame(eq("g2"), any(JoinGameRequest.class));
        verify(sessionService, never()).createGame(any());
    }

    // -------------------- private room isolation tests --------------------

    @Test
    @DisplayName("quickMatch - WAITING room with non-null roomCode (private) - skips it and creates new public game")
    void quickMatch_skipsPrivateWaitingRoom_createsNewPublicGame() {
        when(gameRepository.findPublicByStatusAndCreatedAtAfterOrderByCreatedAtAsc(eq(GameStatus.WAITING), any(LocalDateTime.class)))
                .thenReturn(List.of());
        when(sessionService.createGame(any(CreateGameRequest.class)))
                .thenReturn(new GameSummaryResponse("new-g", GameStatus.WAITING, 2L, null, null, null, null, null));
        when(sessionService.getGame("new-g", 2L)).thenReturn(new GameStateView());

        service.quickMatch(new QuickMatchRequest(2L, 20L));

        verify(sessionService, never()).joinGame(eq("private-g"), any());
        ArgumentCaptor<CreateGameRequest> captor = ArgumentCaptor.forClass(CreateGameRequest.class);
        verify(sessionService).createGame(captor.capture());
        assertFalse(captor.getValue().isPrivate(), "quickMatch create-fallback must produce a public game");
    }

    @Test
    @DisplayName("quickMatch - WAITING room with null roomCode (public) - joins it")
    void quickMatch_joinsPublicWaitingRoom() {
        GameEntity publicRoom = waitingEntity("public-g");
        // roomCode is null by default from waitingEntity helper
        when(gameRepository.findPublicByStatusAndCreatedAtAfterOrderByCreatedAtAsc(eq(GameStatus.WAITING), any(LocalDateTime.class)))
                .thenReturn(List.of(publicRoom));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("public-g"))
                .thenReturn(List.of(seat(1L, 10L)));
        when(sessionService.isDeckPlayable(10L)).thenReturn(true);
        GameStateView joined = new GameStateView();
        joined.setGameId("public-g");
        when(sessionService.joinGame(eq("public-g"), any(JoinGameRequest.class))).thenReturn(joined);

        GameStateView result = service.quickMatch(new QuickMatchRequest(2L, 20L));

        assertEquals("public-g", result.getGameId());
        verify(sessionService).joinGame(eq("public-g"), any(JoinGameRequest.class));
        verify(sessionService, never()).createGame(any());
    }

    @Test
    @DisplayName("quickMatch - no waiting games - create-fallback passes isPrivate=false")
    void quickMatch_createFallback_passesIsPrivateFalse() {
        when(gameRepository.findPublicByStatusAndCreatedAtAfterOrderByCreatedAtAsc(eq(GameStatus.WAITING), any(LocalDateTime.class))).thenReturn(List.of());
        when(sessionService.createGame(any(CreateGameRequest.class)))
                .thenReturn(new GameSummaryResponse("new-g", GameStatus.WAITING, 2L, null, null, null, null, null));
        when(sessionService.getGame("new-g", 2L)).thenReturn(new GameStateView());

        service.quickMatch(new QuickMatchRequest(2L, 20L));

        ArgumentCaptor<CreateGameRequest> captor = ArgumentCaptor.forClass(CreateGameRequest.class);
        verify(sessionService).createGame(captor.capture());
        assertFalse(captor.getValue().isPrivate(), "create-fallback must pass isPrivate=false");
    }

    private GameEntity waitingEntity(String gameId) {
        GameEntity entity = new GameEntity();
        entity.setGameId(gameId);
        entity.setStatus(GameStatus.WAITING);
        return entity;
    }

    private GamePlayerEntity seat(Long playerId, Long deckId) {
        GamePlayerEntity gp = new GamePlayerEntity();
        gp.setPlayerId(playerId);
        gp.setDeckId(deckId);
        gp.setSeat((short) 1);
        return gp;
    }
}
