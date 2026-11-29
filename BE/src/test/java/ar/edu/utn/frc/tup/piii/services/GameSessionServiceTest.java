package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.dtos.requests.CreateGameRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.JoinGameRequest;
import ar.edu.utn.frc.tup.piii.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.dtos.responses.ActionLogEntryResponse;
import ar.edu.utn.frc.tup.piii.dtos.responses.GameSummaryResponse;
import ar.edu.utn.frc.tup.piii.dtos.responses.ReconnectResponse;
import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.entities.*;
import ar.edu.utn.frc.tup.piii.exceptions.ConflictException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.mappers.GameStateMapper;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.repositories.*;
import ar.edu.utn.frc.tup.piii.services.impl.GameSessionServiceImpl;
import ar.edu.utn.frc.tup.piii.services.support.GameStateSerializer;
import ar.edu.utn.frc.tup.piii.websocket.GameStateBroadcaster;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameSessionServiceTest {

    @Mock private GameRepository gameRepository;
    @Mock private GamePlayerRepository gamePlayerRepository;
    @Mock private GameActionLogRepository actionLogRepository;
    @Mock private DeckRepository deckRepository;
    @Mock private PlayerRepository playerRepository;
    @Mock private CardService cardService;
    @Mock private CardCertificationService cardCertificationService;
    @Mock private GameEventPublisher eventPublisher;
    @Mock private GameStateBroadcaster broadcaster;
    @Mock private GameEngine gameEngine;
    private SupportedSetsProperties supportedSets;

    private GameStateSerializer serializer;
    private GameSessionServiceImpl service;

    @BeforeEach
    void setUp() {
        serializer = new GameStateSerializer(new ObjectMapper());
        supportedSets = new SupportedSetsProperties();
        lenient().when(cardCertificationService.uncertifiedCardIds(any()))
                .thenReturn(List.of());
        service = new GameSessionServiceImpl(gameRepository, gamePlayerRepository, actionLogRepository,
                deckRepository, playerRepository, cardService, eventPublisher, broadcaster,
                new GameStateMapper(), serializer, gameEngine,
                cardCertificationService, supportedSets);
    }

    // -------------------- createGame --------------------

    @Test
    @DisplayName("createGame - valid - saves WAITING game and creator seat")
    void createGame_valid_savesWaitingGame() {
        when(playerRepository.existsById(1L)).thenReturn(true);
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck("xy1-1")));
        when(gameRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(gamePlayerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc(anyString()))
                .thenReturn(List.of(seat(1L, 10L, (short) 1)));

        GameSummaryResponse summary = service.createGame(new CreateGameRequest(1L, 10L, false));

        assertEquals(GameStatus.WAITING, summary.status());
        assertEquals(1L, summary.player1Id());
        assertNotNull(summary.gameId());
        var captor = org.mockito.ArgumentCaptor.forClass(GameEntity.class);
        verify(gameRepository).save(captor.capture());
        assertEquals(GameStatus.WAITING, captor.getValue().getStatus());
    }

    @Test
    @DisplayName("createGame - player not found - throws ResourceNotFoundException")
    void createGame_playerMissing_throws() {
        when(playerRepository.existsById(99L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> service.createGame(new CreateGameRequest(99L, 10L, false)));
        verify(gameRepository, never()).save(any());
    }

    @Test
    @DisplayName("createGame - deck not found - throws ResourceNotFoundException")
    void createGame_deckMissing_throws() {
        when(playerRepository.existsById(1L)).thenReturn(true);
        when(deckRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.createGame(new CreateGameRequest(1L, 10L, false)));
        verify(gameRepository, never()).save(any());
    }

    @Test
    void createGame_uncertifiedHostDeck_throwsConflict() {
        when(playerRepository.existsById(1L)).thenReturn(true);
        when(deckRepository.findById(10L))
                .thenReturn(Optional.of(deck("xy1-1")));
        when(cardCertificationService.uncertifiedCardIds(any()))
                .thenReturn(List.of("xy1-1"));

        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> service.createGame(new CreateGameRequest(1L, 10L, false)));

        assertTrue(exception.getMessage().contains("xy1-1"));
        verify(gameRepository, never()).save(any());
    }

    @Test
    void createGame_corruptedDeckWithTooFewCards_throwsConflict() {
        when(playerRepository.existsById(1L)).thenReturn(true);
        when(deckRepository.findById(10L))
                .thenReturn(Optional.of(corruptedDeck("xy1-1")));

        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> service.createGame(new CreateGameRequest(1L, 10L, false)));

        assertTrue(exception.getMessage().contains("exactly 60"));
        verify(gameRepository, never()).save(any());
    }

    @Test
    void createGame_deckWithNullCardName_throwsConflict() {
        DeckEntity deck = deck("xy1-1");
        deck.getCards().get(1).setName(null);
        when(playerRepository.existsById(1L)).thenReturn(true);
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck));

        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> service.createGame(new CreateGameRequest(1L, 10L, false)));

        assertTrue(exception.getMessage().contains("card names"));
        verify(gameRepository, never()).save(any());
    }

    // -------------------- joinGame --------------------

    @Test
    @DisplayName("joinGame - valid - runs setup, marks ACTIVE, broadcasts, returns joiner view")
    void joinGame_valid_activatesGame() {
        GameEntity waiting = waitingEntity("g1");
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(waiting));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(seat(1L, 10L, (short) 1)));
        when(playerRepository.existsById(2L)).thenReturn(true);
        when(deckRepository.findById(10L))
                .thenReturn(Optional.of(deck("xy1-host")));
        when(deckRepository.findById(20L))
                .thenReturn(Optional.of(deck("xy1-guest")));
        when(cardService.entitiesToCards(any())).thenReturn(basicDeck());
        when(gameRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(gamePlayerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(gameEngine.createGame(any(), any(), any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyBoolean())).thenReturn(activeState("g1", "1", "2"));

        GameStateView view = service.joinGame("g1", new JoinGameRequest(2L, 20L));

        assertEquals(GameStatus.ACTIVE, view.getStatus());
        assertEquals("2", view.getViewerId());
        verify(broadcaster).broadcastState(any(GameState.class));
        // creator seat updated + joiner seat created
        verify(gamePlayerRepository, times(2)).save(any());
    }

    @Test
    @DisplayName("joinGame - game not WAITING - throws ConflictException")
    void joinGame_notWaiting_throws() {
        GameEntity active = waitingEntity("g1");
        active.setStatus(GameStatus.ACTIVE);
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(active));

        assertThrows(ConflictException.class,
                () -> service.joinGame("g1", new JoinGameRequest(2L, 20L)));
    }

    @Test
    @DisplayName("joinGame - joiner is creator - throws ConflictException")
    void joinGame_ownGame_throws() {
        GameEntity waiting = waitingEntity("g1");
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(waiting));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(seat(1L, 10L, (short) 1)));

        assertThrows(ConflictException.class,
                () -> service.joinGame("g1", new JoinGameRequest(1L, 20L)));
    }

    @Test
    @DisplayName("joinGame - game not found - throws ResourceNotFoundException")
    void joinGame_missing_throws() {
        when(gameRepository.findByGameId("missing")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.joinGame("missing", new JoinGameRequest(2L, 20L)));
    }

    @Test
    void joinGame_uncertifiedGuestDeck_throwsConflict() {
        GameEntity waiting = waitingEntity("g1");
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(waiting));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(seat(1L, 10L, (short) 1)));
        when(playerRepository.existsById(2L)).thenReturn(true);
        when(deckRepository.findById(10L))
                .thenReturn(Optional.of(deck("xy1-host")));
        when(deckRepository.findById(20L))
                .thenReturn(Optional.of(deck("xy1-guest")));
        when(cardCertificationService.uncertifiedCardIds(
                argThat(ids -> ids.contains("xy1-guest"))))
                .thenReturn(List.of("xy1-guest"));

        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> service.joinGame("g1", new JoinGameRequest(2L, 20L)));

        assertTrue(exception.getMessage().contains("xy1-guest"));
        verify(gameEngine, never()).createGame(
                any(), any(), any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    void joinGame_revalidatesRevokedHostDeck() {
        GameEntity waiting = waitingEntity("g1");
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(waiting));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(seat(1L, 10L, (short) 1)));
        when(playerRepository.existsById(2L)).thenReturn(true);
        when(deckRepository.findById(10L))
                .thenReturn(Optional.of(deck("xy1-host")));
        when(cardCertificationService.uncertifiedCardIds(
                argThat(ids -> ids.contains("xy1-host"))))
                .thenReturn(List.of("xy1-host"));

        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> service.joinGame("g1", new JoinGameRequest(2L, 20L)));

        assertTrue(exception.getMessage().contains("xy1-host"));
        verify(deckRepository, never()).findById(20L);
        verify(gameEngine, never()).createGame(
                any(), any(), any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    // -------------------- getGame / list / log / reconnect --------------------

    @Test
    @DisplayName("getGame - WAITING (no snapshot) - returns minimal view")
    void getGame_waiting_returnsMinimal() {
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(waitingEntity("g1")));

        GameStateView view = service.getGame("g1", null);

        assertEquals(GameStatus.WAITING, view.getStatus());
        assertNull(view.getPlayer1());
    }

    @Test
    @DisplayName("getGame - ACTIVE - returns filtered view from snapshot")
    void getGame_active_returnsFilteredView() {
        GameEntity entity = waitingEntity("g1");
        entity.setStatus(GameStatus.ACTIVE);
        entity.setStateSnapshot(serializer.serialize(activeState("g1")));
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(entity));

        GameStateView view = service.getGame("g1", 1L);

        assertEquals(GameStatus.ACTIVE, view.getStatus());
        assertNotNull(view.getPlayer1().getHand(), "owner sees own hand");
        assertNull(view.getPlayer2().getHand(), "opponent hand hidden");
    }

    @Test
    @DisplayName("listGames - by status - maps summaries")
    void listGames_byStatus_mapsSummaries() {
        GameEntity g1 = waitingEntity("g1");
        when(gameRepository.findPublicByStatusOrderByCreatedAtAsc(GameStatus.WAITING)).thenReturn(List.of(g1));
        GamePlayerEntity s = seat(1L, 10L, (short) 1);
        s.setGame(g1);
        when(gamePlayerRepository.findByGame_GameIdIn(List.of("g1"))).thenReturn(List.of(s));

        List<GameSummaryResponse> summaries = service.listGames(GameStatus.WAITING);

        assertEquals(1, summaries.size());
        assertEquals("g1", summaries.get(0).gameId());
    }

    @Test
    @DisplayName("getActionLog - existing game - maps log entries")
    void getActionLog_existing_mapsEntries() {
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(waitingEntity("g1")));
        GameActionLogEntity log = new GameActionLogEntity();
        log.setSequence(1);
        log.setActionType("DRAW");
        log.setPlayerId(1L);
        when(actionLogRepository.findByGame_GameIdOrderBySequenceAsc("g1")).thenReturn(List.of(log));

        List<ActionLogEntryResponse> entries = service.getActionLog("g1");

        assertEquals(1, entries.size());
        assertEquals("DRAW", entries.get(0).actionType());
    }

    @Test
    @DisplayName("reconnect - returns current view plus actions after lastSequence")
    void reconnect_returnsMissedActions() {
        GameEntity entity = waitingEntity("g1");
        entity.setStatus(GameStatus.ACTIVE);
        entity.setStateSnapshot(serializer.serialize(activeState("g1")));
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(entity));
        GameActionLogEntity log = new GameActionLogEntity();
        log.setSequence(5);
        log.setActionType("ATTACK");
        when(actionLogRepository.findByGame_GameIdAndSequenceGreaterThanOrderBySequenceAsc("g1", 4))
                .thenReturn(List.of(log));

        ReconnectResponse response = service.reconnect("g1", 1L, 4);

        assertEquals(GameStatus.ACTIVE, response.state().getStatus());
        assertEquals(1, response.missedActions().size());
        assertEquals(5, response.missedActions().get(0).sequence());
    }

    // -------------------- abandonGame --------------------

    @Test
    @DisplayName("abandonGame - with snapshot - sets FINISHED, gameOver=true, winner is opponent")
    void abandonGame_setsStatusFinishedAndUpdatesSnapshot() {
        GameEntity entity = waitingEntity("g1");
        entity.setStatus(GameStatus.ACTIVE);
        GameState state = activeState("g1");
        entity.setStateSnapshot(serializer.serialize(state));

        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(entity));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(seat(1L, 10L, (short) 1), seat(2L, 20L, (short) 2)));
        when(gameRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.abandonGame("g1", 1L);

        var captor = org.mockito.ArgumentCaptor.forClass(GameEntity.class);
        verify(gameRepository).save(captor.capture());
        GameEntity saved = captor.getValue();
        assertEquals(GameStatus.FINISHED, saved.getStatus());

        GameState savedState = serializer.deserialize(saved.getStateSnapshot());
        assertTrue(savedState.isGameOver());
        assertEquals(GameStatus.FINISHED, savedState.getStatus());
        assertEquals("2", savedState.getWinnerId(), "winner must be the opponent of the abandoning player");
    }

    @Test
    @DisplayName("abandonGame - without snapshot - sets FINISHED without NPE")
    void abandonGame_whenNoSnapshot_setsStatusFinishedOnly() {
        GameEntity entity = waitingEntity("g1");
        entity.setStatus(GameStatus.ACTIVE);
        entity.setStateSnapshot(null);

        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(entity));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(seat(1L, 10L, (short) 1), seat(2L, 20L, (short) 2)));
        when(gameRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertDoesNotThrow(() -> service.abandonGame("g1", 1L));

        var captor = org.mockito.ArgumentCaptor.forClass(GameEntity.class);
        verify(gameRepository).save(captor.capture());
        assertEquals(GameStatus.FINISHED, captor.getValue().getStatus());
        assertNull(captor.getValue().getStateSnapshot());
    }

    // -------------------- getHistory --------------------

    @Test
    @DisplayName("getHistory - ignores non-finished or missing snapshot")
    void getHistory_filtersNonFinishedOrMissingSnapshot() {
        GameEntity noSnapshot = waitingEntity("g1");
        noSnapshot.setStatus(GameStatus.FINISHED);
        noSnapshot.setStateSnapshot(null);
        GamePlayerEntity gp1 = seat(1L, 10L, (short) 1);
        gp1.setGame(noSnapshot);

        GameEntity notFinished = waitingEntity("g2");
        notFinished.setStatus(GameStatus.ACTIVE);
        notFinished.setStateSnapshot(serializer.serialize(finishedState("g2", "1", null, 3)));
        GamePlayerEntity gp2 = seat(1L, 10L, (short) 1);
        gp2.setGame(notFinished);

        when(gamePlayerRepository.findByPlayerIdOrderByGame_UpdatedAtDesc(1L))
                .thenReturn(List.of(gp1, gp2));

        assertTrue(service.getHistory(1L).isEmpty());
        verify(gamePlayerRepository, never()).findByGame_GameIdIn(any());
    }

    @Test
    @DisplayName("getHistory - maps WIN and opponent id")
    void getHistory_mapsWinAndOpponent() {
        GameEntity game = waitingEntity("g1");
        game.setStatus(GameStatus.FINISHED);
        game.setStateSnapshot(serializer.serialize(finishedState("g1", "1", "1", 7)));
        GamePlayerEntity requester = seat(1L, 10L, (short) 1);
        requester.setGame(game);

        GamePlayerEntity opponent = seat(2L, 20L, (short) 2);
        opponent.setGame(game);

        when(gamePlayerRepository.findByPlayerIdOrderByGame_UpdatedAtDesc(1L))
                .thenReturn(List.of(requester));
        when(gamePlayerRepository.findByGame_GameIdIn(List.of("g1")))
                .thenReturn(List.of(requester, opponent));

        var history = service.getHistory(1L);

        assertEquals(1, history.size());
        assertEquals("g1", history.get(0).gameId());
        assertEquals(2L, history.get(0).opponentId());
        assertEquals("WIN", history.get(0).result());
        assertEquals(7, history.get(0).turn());
    }

    @Test
    @DisplayName("getHistory - maps DRAW when winnerId is null")
    void getHistory_mapsDrawWhenNoWinner() {
        GameEntity game = waitingEntity("g1");
        game.setStatus(GameStatus.FINISHED);
        game.setStateSnapshot(serializer.serialize(finishedState("g1", "1", null, 4)));
        GamePlayerEntity requester = seat(1L, 10L, (short) 1);
        requester.setGame(game);
        GamePlayerEntity opponent = seat(2L, 20L, (short) 2);
        opponent.setGame(game);

        when(gamePlayerRepository.findByPlayerIdOrderByGame_UpdatedAtDesc(1L))
                .thenReturn(List.of(requester));
        when(gamePlayerRepository.findByGame_GameIdIn(List.of("g1")))
                .thenReturn(List.of(requester, opponent));

        var history = service.getHistory(1L);

        assertEquals(1, history.size());
        assertEquals("DRAW", history.get(0).result());
    }

    // -------------------- listGames – extra branches --------------------

    @Test
    @DisplayName("listGames - null status - calls findAll")
    void listGames_nullStatus_callsFindAll() {
        when(gameRepository.findAll()).thenReturn(List.of());

        List<GameSummaryResponse> result = service.listGames(null);

        assertTrue(result.isEmpty());
        verify(gameRepository).findAll();
        verify(gameRepository, never()).findByStatus(any());
    }

    @Test
    @DisplayName("listGames - empty game list - returns empty without querying seats")
    void listGames_emptyList_noSeatQuery() {
        when(gameRepository.findPublicByStatusOrderByCreatedAtAsc(GameStatus.WAITING)).thenReturn(List.of());

        List<GameSummaryResponse> result = service.listGames(GameStatus.WAITING);

        assertTrue(result.isEmpty());
        verify(gamePlayerRepository, never()).findByGame_GameIdIn(any());
    }

    @Test
    @DisplayName("listGames - game with two seats - maps both player ids")
    void listGames_gameTwoSeats_mapsBothIds() {
        GameEntity g1 = waitingEntity("g1");
        when(gameRepository.findPublicByStatusOrderByCreatedAtAsc(GameStatus.WAITING)).thenReturn(List.of(g1));
        GamePlayerEntity s1 = seat(1L, 10L, (short) 1);
        s1.setGame(g1);
        GamePlayerEntity s2 = seat(2L, 20L, (short) 2);
        s2.setGame(g1);
        when(gamePlayerRepository.findByGame_GameIdIn(List.of("g1")))
                .thenReturn(List.of(s1, s2));

        List<GameSummaryResponse> result = service.listGames(GameStatus.WAITING);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).player1Id());
        assertEquals(2L, result.get(0).player2Id());
    }

    // -------------------- getGame – extra branches --------------------

    @Test
    @DisplayName("getGame - game not found - throws ResourceNotFoundException")
    void getGame_notFound_throws() {
        when(gameRepository.findByGameId("unknown")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.getGame("unknown", null));
    }

    @Test
    @DisplayName("getGame - ACTIVE with null viewerId - returns view without filtering")
    void getGame_active_nullViewerId_returnsView() {
        GameEntity entity = waitingEntity("g1");
        entity.setStatus(GameStatus.ACTIVE);
        entity.setStateSnapshot(serializer.serialize(activeState("g1")));
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(entity));

        GameStateView view = service.getGame("g1", null);

        assertEquals(GameStatus.ACTIVE, view.getStatus());
    }

    // -------------------- getActionLog – extra branches --------------------

    @Test
    @DisplayName("getActionLog - game not found - throws ResourceNotFoundException")
    void getActionLog_notFound_throws() {
        when(gameRepository.findByGameId("nope")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.getActionLog("nope"));
    }

    @Test
    @DisplayName("getActionLog - empty log - returns empty list")
    void getActionLog_emptyLog_returnsEmpty() {
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(waitingEntity("g1")));
        when(actionLogRepository.findByGame_GameIdOrderBySequenceAsc("g1"))
                .thenReturn(List.of());

        List<ActionLogEntryResponse> entries = service.getActionLog("g1");

        assertTrue(entries.isEmpty());
    }

    // -------------------- reconnect – extra branches --------------------

    @Test
    @DisplayName("reconnect - game not found - throws ResourceNotFoundException")
    void reconnect_notFound_throws() {
        when(gameRepository.findByGameId("nope")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.reconnect("nope", 1L, 0));
    }

    @Test
    @DisplayName("reconnect - no snapshot - returns minimal view")
    void reconnect_noSnapshot_returnsMinimalView() {
        GameEntity entity = waitingEntity("g1");
        entity.setStateSnapshot(null);
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(entity));
        when(actionLogRepository
                .findByGame_GameIdAndSequenceGreaterThanOrderBySequenceAsc("g1", 0))
                .thenReturn(List.of());

        ReconnectResponse response = service.reconnect("g1", 1L, 0);

        assertEquals(GameStatus.WAITING, response.state().getStatus());
        assertTrue(response.missedActions().isEmpty());
    }

    // -------------------- abandonGame – extra branches --------------------

    @Test
    @DisplayName("abandonGame - player not in game - throws ConflictException")
    void abandonGame_playerNotInGame_throws() {
        GameEntity entity = waitingEntity("g1");
        entity.setStatus(GameStatus.ACTIVE);
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(entity));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(seat(1L, 10L, (short) 1)));

        assertThrows(ConflictException.class,
                () -> service.abandonGame("g1", 99L));
        verify(gameRepository, never()).save(any());
    }

    @Test
    @DisplayName("abandonGame - game not found - throws ResourceNotFoundException")
    void abandonGame_gameNotFound_throws() {
        when(gameRepository.findByGameId("missing")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.abandonGame("missing", 1L));
    }

    @Test
    @DisplayName("abandonGame - with snapshot and single seat - finishes without winner")
    void abandonGame_singleSeat_noWinner() {
        GameEntity entity = waitingEntity("g1");
        entity.setStatus(GameStatus.ACTIVE);
        GameState state = activeState("g1");
        entity.setStateSnapshot(serializer.serialize(state));

        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(entity));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(seat(1L, 10L, (short) 1)));
        when(gameRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.abandonGame("g1", 1L);

        var captor = org.mockito.ArgumentCaptor.forClass(GameEntity.class);
        verify(gameRepository).save(captor.capture());
        assertEquals(GameStatus.FINISHED, captor.getValue().getStatus());
    }

    // -------------------- joinGame – extra branches --------------------

    @Test
    @DisplayName("joinGame - joiner player not found - throws ResourceNotFoundException")
    void joinGame_joinerPlayerNotFound_throws() {
        GameEntity waiting = waitingEntity("g1");
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(waiting));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(seat(1L, 10L, (short) 1)));
        when(playerRepository.existsById(2L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> service.joinGame("g1", new JoinGameRequest(2L, 20L)));
    }

    @Test
    @DisplayName("joinGame - joiner deck not found - throws ResourceNotFoundException")
    void joinGame_joinerDeckNotFound_throws() {
        GameEntity waiting = waitingEntity("g1");
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(waiting));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(seat(1L, 10L, (short) 1)));
        when(playerRepository.existsById(2L)).thenReturn(true);
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck("xy1-host")));
        when(deckRepository.findById(20L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.joinGame("g1", new JoinGameRequest(2L, 20L)));
    }

    // -------------------- deck validation branches --------------------

    @Test
    @DisplayName("createGame - deck with null card IDs - throws ConflictException")
    void createGame_deckWithNullCardId_throwsConflict() {
        DeckEntity deck = deck("xy1-1");
        deck.getCards().get(0).setId(null);
        when(playerRepository.existsById(1L)).thenReturn(true);
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck));

        ConflictException exception = assertThrows(ConflictException.class,
                () -> service.createGame(new CreateGameRequest(1L, 10L, false)));

        assertTrue(exception.getMessage().contains("card IDs"));
    }

    @Test
    @DisplayName("createGame - deck with no Basic Pokemon - throws ConflictException")
    void createGame_deckWithNoBasicPokemon_throwsConflict() {
        DeckEntity deck = new DeckEntity();
        List<ar.edu.utn.frc.tup.piii.entities.CardEntity> cards = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            ar.edu.utn.frc.tup.piii.entities.TrainerCardEntity trainer =
                    new ar.edu.utn.frc.tup.piii.entities.TrainerCardEntity();
            trainer.setId("xy1-trainer-" + i);
            trainer.setName("Trainer " + i);
            trainer.setSetCode("xy1");
            trainer.setSubtypes(List.of("Item"));
            cards.add(trainer);
        }
        deck.setCards(cards);
        when(playerRepository.existsById(1L)).thenReturn(true);
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck));

        ConflictException exception = assertThrows(ConflictException.class,
                () -> service.createGame(new CreateGameRequest(1L, 10L, false)));

        assertTrue(exception.getMessage().contains("Basic Pokémon"));
    }

    @Test
    @DisplayName("createGame - deck with more than 4 copies of same card name - throws ConflictException")
    void createGame_deckWithTooManyCopies_throwsConflict() {
        DeckEntity deck = new DeckEntity();
        List<ar.edu.utn.frc.tup.piii.entities.CardEntity> cards = new ArrayList<>();
        // 5 copies of the same named Pokémon
        for (int i = 0; i < 5; i++) {
            cards.add(deckBasic("xy1-copy-" + i, "Pikachu"));
        }
        // Fill remaining 55 with basics
        for (int i = 5; i < 60; i++) {
            cards.add(deckBasic("xy1-fill-" + i, "Fill " + i));
        }
        deck.setCards(cards);
        when(playerRepository.existsById(1L)).thenReturn(true);
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck));

        ConflictException exception = assertThrows(ConflictException.class,
                () -> service.createGame(new CreateGameRequest(1L, 10L, false)));

        assertTrue(exception.getMessage().contains("4 copies"));
    }

    @Test
    @DisplayName("createGame - deck with unsupported set code - throws ConflictException")
    void createGame_deckWithUnsupportedSet_throwsConflict() {
        DeckEntity deck = new DeckEntity();
        List<ar.edu.utn.frc.tup.piii.entities.CardEntity> cards = new ArrayList<>();
        // One unsupported-set card among 60
        ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity unsupported =
                new ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity();
        unsupported.setId("base1-1");
        unsupported.setName("Alakazam");
        unsupported.setSetCode("base1");
        unsupported.setSubtypes(List.of("Basic"));
        cards.add(unsupported);
        for (int i = 1; i < 60; i++) {
            cards.add(deckBasic("xy1-fill-" + i, "Fill " + i));
        }
        deck.setCards(cards);
        when(playerRepository.existsById(1L)).thenReturn(true);
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck));

        ConflictException exception = assertThrows(ConflictException.class,
                () -> service.createGame(new CreateGameRequest(1L, 10L, false)));

        assertTrue(exception.getMessage().contains("unsupported"));
    }

    // -------------------- getHistory – extra branches --------------------

    @Test
    @DisplayName("getHistory - maps LOSS when winner is opponent")
    void getHistory_mapsLoss() {
        GameEntity game = waitingEntity("g1");
        game.setStatus(GameStatus.FINISHED);
        // winner is "2", requester is 1 → LOSS
        game.setStateSnapshot(serializer.serialize(finishedState("g1", "1", "2", 5)));
        GamePlayerEntity requester = seat(1L, 10L, (short) 1);
        requester.setGame(game);
        GamePlayerEntity opponent = seat(2L, 20L, (short) 2);
        opponent.setGame(game);

        when(gamePlayerRepository.findByPlayerIdOrderByGame_UpdatedAtDesc(1L))
                .thenReturn(List.of(requester));
        when(gamePlayerRepository.findByGame_GameIdIn(List.of("g1")))
                .thenReturn(List.of(requester, opponent));

        var history = service.getHistory(1L);

        assertEquals(1, history.size());
        assertEquals("LOSS", history.get(0).result());
        assertEquals(2L, history.get(0).opponentId());
    }

    @Test
    @DisplayName("getHistory - opponent not found - opponentId is null")
    void getHistory_noOpponent_opponentIdNull() {
        GameEntity game = waitingEntity("g1");
        game.setStatus(GameStatus.FINISHED);
        game.setStateSnapshot(serializer.serialize(finishedState("g1", "1", "1", 3)));
        GamePlayerEntity requester = seat(1L, 10L, (short) 1);
        requester.setGame(game);

        when(gamePlayerRepository.findByPlayerIdOrderByGame_UpdatedAtDesc(1L))
                .thenReturn(List.of(requester));
        // only the requester is in game — no opponent
        when(gamePlayerRepository.findByGame_GameIdIn(List.of("g1")))
                .thenReturn(List.of(requester));

        var history = service.getHistory(1L);

        assertEquals(1, history.size());
        assertNull(history.get(0).opponentId());
        assertEquals("WIN", history.get(0).result());
    }

    @Test
    void joinGameByCode_uppercasesCodeAndDelegatesToJoinGame() {
        GameEntity waiting = waitingEntity("g1");
        when(gameRepository.findByRoomCode("ABC123")).thenReturn(Optional.of(waiting));
        when(gameRepository.findByGameId("g1")).thenReturn(Optional.of(waiting));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("g1"))
                .thenReturn(List.of(seat(1L, 10L, (short) 1)));
        when(playerRepository.existsById(2L)).thenReturn(true);
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck("xy1-host")));
        when(deckRepository.findById(20L)).thenReturn(Optional.of(deck("xy1-guest")));
        when(cardService.entitiesToCards(any())).thenReturn(basicDeck());
        when(gameRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(gamePlayerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(gameEngine.createGame(any(), any(), any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyBoolean()))
                .thenReturn(activeState("g1", "1", "2"));

        GameStateView view = service.joinGameByCode(
                new ar.edu.utn.frc.tup.piii.dtos.requests.JoinByCodeRequest("abc123", 2L, 20L));

        assertEquals(GameStatus.ACTIVE, view.getStatus());
        verify(gameRepository).findByRoomCode("ABC123");
    }

    @Test
    void isDeckPlayable_allowsRepeatedBasicEnergyCopies() {
        DeckEntity deck = new DeckEntity();
        List<CardEntity> cards = new ArrayList<>();
        cards.add(deckBasic("xy1-basic", "Basic"));
        EnergyCardEntity energy = new EnergyCardEntity();
        energy.setId("xy1-energy");
        energy.setName("Fire Energy");
        energy.setSetCode("xy1");
        energy.setSubtypes(List.of("Basic"));
        for (int i = 1; i < 60; i++) {
            cards.add(energy);
        }
        deck.setCards(cards);
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck));

        assertTrue(service.isDeckPlayable(10L));
    }

    // -------------------- helpers --------------------

    private GameEntity waitingEntity(String gameId) {
        GameEntity entity = new GameEntity();
        entity.setGameId(gameId);
        entity.setStatus(GameStatus.WAITING);
        return entity;
    }

    private GamePlayerEntity seat(Long playerId, Long deckId, short seat) {
        GamePlayerEntity gp = new GamePlayerEntity();
        gp.setPlayerId(playerId);
        gp.setDeckId(deckId);
        gp.setSeat(seat);
        return gp;
    }

    private DeckEntity deck(String cardId) {
        DeckEntity deck = new DeckEntity();
        List<CardEntity> cards = new ArrayList<>();
        cards.add(deckBasic(cardId, cardId));
        for (int i = 1; i < 60; i++) {
            cards.add(deckBasic("xy1-fill-" + i, "Fill " + i));
        }
        deck.setCards(cards);
        return deck;
    }

    private DeckEntity corruptedDeck(String cardId) {
        DeckEntity deck = new DeckEntity();
        deck.setCards(List.of(deckBasic(cardId, cardId)));
        return deck;
    }

    private PokemonCardEntity deckBasic(String id, String name) {
        PokemonCardEntity card = new PokemonCardEntity();
        card.setId(id);
        card.setName(name);
        card.setSetCode("xy1");
        card.setSubtypes(List.of("Basic"));
        return card;
    }

    private GameState activeState(String gameId, String p1Id, String p2Id) {
        GameState state = activeState(gameId);
        state.getPlayer1().setPlayerId(p1Id);
        state.getPlayer2().setPlayerId(p2Id);
        return state;
    }

    private GameState activeState(String gameId) {
        GameState state = new GameState();
        state.setGameId(gameId);
        state.setStatus(GameStatus.ACTIVE);
        state.setTurnPhase(TurnPhase.MAIN);
        state.setTurn(1);
        state.setCurrentPlayerId("1");
        state.setPlayer1(playerWithHand("1"));
        state.setPlayer2(playerWithHand("2"));
        return state;
    }

    private GameState finishedState(String gameId, String p1Id, String winnerId, int turn) {
        GameState state = activeState(gameId, p1Id, "2");
        state.setStatus(GameStatus.FINISHED);
        state.setGameOver(true);
        state.setWinnerId(winnerId);
        state.setTurn(turn);
        return state;
    }

    private GameState.PlayerState playerWithHand(String id) {
        GameState.PlayerState p = new GameState.PlayerState();
        p.setPlayerId(id);
        p.setHand(new ArrayList<>(List.of(basic("Hand-" + id))));
        p.setDeck(new ArrayList<>(List.of(basic("Deck-" + id))));
        p.setPrizeCards(new ArrayList<>());
        p.setDiscardPile(new ArrayList<>());
        p.setBench(new ArrayList<>());
        return p;
    }

    private List<Card> basicDeck() {
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            deck.add(basic("Basic-" + i));
        }
        return deck;
    }

    private Card basic(String name) {
        PokemonCard card = new PokemonCard();
        card.setId(name);
        card.setName(name);
        card.setSupertype("Pokémon");
        card.setHp(60);
        card.setStage(CardStage.BASIC);
        return card;
    }

    // -------------------- createGame — isPrivate flag --------------------

    @Test
    @DisplayName("createGame - isPrivate=true - saved entity has non-null roomCode")
    void createGame_withIsPrivateTrue_setsRoomCode() {
        when(playerRepository.existsById(1L)).thenReturn(true);
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck("xy1-1")));
        when(gameRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(gamePlayerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc(anyString()))
                .thenReturn(List.of(seat(1L, 10L, (short) 1)));
        when(gameRepository.findByRoomCode(anyString())).thenReturn(Optional.empty());

        service.createGame(new CreateGameRequest(1L, 10L, true));

        var captor = org.mockito.ArgumentCaptor.forClass(GameEntity.class);
        verify(gameRepository).save(captor.capture());
        assertNotNull(captor.getValue().getRoomCode(), "private game must have a roomCode");
        assertFalse(captor.getValue().getRoomCode().isBlank());
    }

    @Test
    @DisplayName("createGame - isPrivate=false - saved entity has null roomCode")
    void createGame_withIsPrivateFalse_leavesRoomCodeNull() {
        when(playerRepository.existsById(1L)).thenReturn(true);
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck("xy1-1")));
        when(gameRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(gamePlayerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(gamePlayerRepository.findByGame_GameIdOrderBySeatAsc(anyString()))
                .thenReturn(List.of(seat(1L, 10L, (short) 1)));

        service.createGame(new CreateGameRequest(1L, 10L, false));

        var captor = org.mockito.ArgumentCaptor.forClass(GameEntity.class);
        verify(gameRepository).save(captor.capture());
        assertNull(captor.getValue().getRoomCode(), "public game must have null roomCode");
    }

    // -------------------- joinGameByCode — null/blank guard --------------------

    @Test
    @DisplayName("joinGameByCode - null roomCode - throws ConflictException")
    void joinGameByCode_withNullCode_throwsConflictException() {
        assertThrows(ConflictException.class,
                () -> service.joinGameByCode(new ar.edu.utn.frc.tup.piii.dtos.requests.JoinByCodeRequest(null, 2L, 20L)));
        verify(gameRepository, never()).findByRoomCode(any());
    }

    @Test
    @DisplayName("joinGameByCode - blank roomCode - throws ConflictException")
    void joinGameByCode_withBlankCode_throwsConflictException() {
        assertThrows(ConflictException.class,
                () -> service.joinGameByCode(new ar.edu.utn.frc.tup.piii.dtos.requests.JoinByCodeRequest("   ", 2L, 20L)));
        verify(gameRepository, never()).findByRoomCode(any());
    }

    // -------------------- isDeckPlayable --------------------

    @Test
    @DisplayName("isDeckPlayable - valid deck - returns true")
    void isDeckPlayable_validDeck_returnsTrue() {
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck("xy1-1")));

        assertTrue(service.isDeckPlayable(10L));
    }

    @Test
    @DisplayName("isDeckPlayable - uncertified deck - returns false without throwing")
    void isDeckPlayable_uncertifiedDeck_returnsFalse() {
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck("xy1-bad")));
        when(cardCertificationService.uncertifiedCardIds(any()))
                .thenReturn(List.of("xy1-bad"));

        assertFalse(service.isDeckPlayable(10L));
    }

    @Test
    @DisplayName("isDeckPlayable - wrong-size deck - returns false without throwing")
    void isDeckPlayable_wrongSizeDeck_returnsFalse() {
        when(deckRepository.findById(10L)).thenReturn(Optional.of(corruptedDeck("xy1-1")));

        assertFalse(service.isDeckPlayable(10L));
    }

    @Test
    @DisplayName("isDeckPlayable - deck not found - returns false without throwing")
    void isDeckPlayable_deckNotFound_returnsFalse() {
        when(deckRepository.findById(99L)).thenReturn(Optional.empty());

        assertFalse(service.isDeckPlayable(99L));
    }
}
