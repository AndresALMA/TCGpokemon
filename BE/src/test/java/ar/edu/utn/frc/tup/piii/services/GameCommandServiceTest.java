package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.requests.ActionRequest;
import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.entities.GameActionLogEntity;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.exceptions.ConflictException;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidTurnException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.mappers.GameStateMapper;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.repositories.GameActionLogRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.services.AchievementService;
import ar.edu.utn.frc.tup.piii.services.CreditService;
import ar.edu.utn.frc.tup.piii.services.WebhookOutboundService;
import ar.edu.utn.frc.tup.piii.services.impl.GameCommandServiceImpl;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameCommandServiceTest {

    @Mock private GameRepository gameRepository;
    @Mock private GameActionLogRepository actionLogRepository;
    @Mock private GameEventPublisher eventPublisher;
    @Mock private GameStateBroadcaster broadcaster;
    @Mock private GameEngine gameEngine;
    @Mock private CreditService creditService;
    @Mock private BattlePassService battlePassService;
    @Mock private AchievementService achievementService;
    @Mock private WebhookOutboundService webhookOutboundService;

    private GameStateSerializer serializer;
    private GameCommandServiceImpl service;

    @BeforeEach
    void setUp() {
        serializer = new GameStateSerializer(new ObjectMapper());
        service = new GameCommandServiceImpl(gameRepository, actionLogRepository,
                eventPublisher, broadcaster, new GameStateMapper(), serializer, gameEngine,
                creditService, battlePassService, achievementService, webhookOutboundService);
    }

    @Test
    @DisplayName("applyAction - valid DRAW - persists snapshot, appends log, broadcasts state")
    void applyAction_validDraw_persistsAndLogs() {
        GameState state = drawableState("g1", "1");
        GameEntity entity = entityWith(state);
        when(gameRepository.findByGameIdForUpdate("g1")).thenReturn(Optional.of(entity));
        when(actionLogRepository.findTopByGame_GameIdOrderBySequenceDesc("g1")).thenReturn(Optional.empty());
        when(gameEngine.applyAction(any(), any(), any())).thenReturn(state);

        GameStateView view = service.applyAction("g1", new ActionRequest("DRAW", "1",
                null, null, null, null, null, null, null, null, null, null, null));

        assertEquals("g1", view.getGameId());
        verify(gameRepository).save(entity);
        var logCaptor = org.mockito.ArgumentCaptor.forClass(GameActionLogEntity.class);
        verify(actionLogRepository).save(logCaptor.capture());
        assertEquals(1, logCaptor.getValue().getSequence());
        assertEquals("DRAW", logCaptor.getValue().getActionType());
        assertEquals(1L, logCaptor.getValue().getPlayerId());
        verify(battlePassService).recordAction(1L, "DRAW", "g1:1");
        verify(broadcaster).broadcastState(any(GameState.class));
    }

    @Test
    void applyAction_gameOver_normalizesFinishedBeforePersisting() {
        GameState state = drawableState("g1", "1");
        GameEntity entity = entityWith(state);
        GameState finished = drawableState("g1", "1");
        finished.setGameOver(true);
        finished.setWinnerId("1");
        when(gameRepository.findByGameIdForUpdate("g1")).thenReturn(Optional.of(entity));
        when(actionLogRepository.findTopByGame_GameIdOrderBySequenceDesc("g1")).thenReturn(Optional.empty());
        when(gameEngine.applyAction(any(), any(), any())).thenReturn(finished);

        service.applyAction("g1", new ActionRequest("DRAW", "1",
                null, null, null, null, null, null, null, null, null, null, null));

        assertEquals(GameStatus.FINISHED, entity.getStatus());
        assertEquals(GameStatus.FINISHED, serializer.deserialize(entity.getStateSnapshot()).getStatus());
    }

    @Test
    void applyAction_gameOverWithFirstWin_sendsAchievementWebhook() {
        GameState state = drawableState("g1", "1");
        GameEntity entity = entityWith(state);
        GameState finished = drawableState("g1", "1");
        finished.setGameOver(true);
        finished.setWinnerId("1");
        when(gameRepository.findByGameIdForUpdate("g1")).thenReturn(Optional.of(entity));
        when(actionLogRepository.findTopByGame_GameIdOrderBySequenceDesc("g1")).thenReturn(Optional.empty());
        when(gameEngine.applyAction(any(), any(), any())).thenReturn(finished);
        when(achievementService.award(1L, "FIRST_WIN")).thenReturn(true);

        service.applyAction("g1", new ActionRequest("DRAW", "1",
                null, null, null, null, null, null, null, null, null, null, null));

        verify(webhookOutboundService).notifyGameEnded(eq(1L), eq(50), any());
    }

    @Test
    void applyAction_gameOverWithNonNumericWinner_skipsCoinAwards() {
        GameState state = drawableState("g1", "1");
        GameEntity entity = entityWith(state);
        GameState finished = drawableState("g1", "1");
        finished.setGameOver(true);
        finished.setWinnerId("guest");
        when(gameRepository.findByGameIdForUpdate("g1")).thenReturn(Optional.of(entity));
        when(actionLogRepository.findTopByGame_GameIdOrderBySequenceDesc("g1")).thenReturn(Optional.empty());
        when(gameEngine.applyAction(any(), any(), any())).thenReturn(finished);

        service.applyAction("g1", new ActionRequest("DRAW", "1",
                null, null, null, null, null, null, null, null, null, null, null));

        verify(creditService, never()).awardCredits(anyLong(), anyInt());
        verify(webhookOutboundService, never()).notifyGameEnded(anyLong(), anyInt(), any());
    }

    @Test
    @DisplayName("applyAction - game not found - throws ResourceNotFoundException")
    void applyAction_gameNotFound_throws() {
        when(gameRepository.findByGameIdForUpdate("missing")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.applyAction("missing", new ActionRequest("DRAW", "1",
                        null, null, null, null, null, null, null, null, null, null, null)));
        verify(gameRepository, never()).save(any());
    }

    @Test
    @DisplayName("applyAction - game not started (null snapshot) - throws ConflictException")
    void applyAction_notStarted_throwsConflict() {
        GameEntity entity = new GameEntity();
        entity.setGameId("g1");
        entity.setStateSnapshot(null);
        when(gameRepository.findByGameIdForUpdate("g1")).thenReturn(Optional.of(entity));

        assertThrows(ConflictException.class,
                () -> service.applyAction("g1", new ActionRequest("DRAW", "1",
                        null, null, null, null, null, null, null, null, null, null, null)));
        verify(gameRepository, never()).save(any());
    }

    @Test
    @DisplayName("applyAction - wrong player - propagates InvalidTurnException and sends WS error")
    void applyAction_wrongPlayer_propagatesAndSignals() {
        GameState state = drawableState("g1", "1"); // current is "1"
        GameEntity entity = entityWith(state);
        when(gameRepository.findByGameIdForUpdate("g1")).thenReturn(Optional.of(entity));
        when(gameEngine.applyAction(any(), any(), any())).thenThrow(new InvalidTurnException("Not your turn"));

        assertThrows(InvalidTurnException.class,
                () -> service.applyAction("g1", new ActionRequest("DRAW", "2",
                        null, null, null, null, null, null, null, null, null, null, null)));
        verify(broadcaster).sendError(eq("2"), eq("g1"), anyString());
        verify(gameRepository, never()).save(any());
    }

    @Test
    @DisplayName("applyAction - ability (unimplemented) - propagates RuleViolationException and signals")
    void applyAction_ruleViolation_propagatesAndSignals() {
        GameState state = drawableState("g1", "1");
        state.setTurnPhase(TurnPhase.MAIN);
        GameEntity entity = entityWith(state);
        when(gameRepository.findByGameIdForUpdate("g1")).thenReturn(Optional.of(entity));
        when(gameEngine.applyAction(any(), any(), any())).thenThrow(new RuleViolationException("Rule violated"));

        assertThrows(RuleViolationException.class,
                () -> service.applyAction("g1", new ActionRequest("USE_ABILITY", "1",
                        null, null, null, null, null, "Some Ability", 0, null, null, null, null)));
        verify(broadcaster).sendError(eq("1"), eq("g1"), anyString());
        verify(gameRepository, never()).save(any());
    }

    @Test
    @DisplayName("applyAction - unknown action type - throws IllegalArgumentException before engine")
    void applyAction_unknownType_throws() {
        GameState state = drawableState("g1", "1");
        GameEntity entity = entityWith(state);
        when(gameRepository.findByGameIdForUpdate("g1")).thenReturn(Optional.of(entity));

        assertThrows(IllegalArgumentException.class,
                () -> service.applyAction("g1", new ActionRequest("WAT", "1",
                        null, null, null, null, null, null, null, null, null, null, null)));
        verify(gameRepository, never()).save(any());
    }

    @Test
    void applyAction_nonNumericPlayerId_logsNullPlayerAndSkipsBattlePass() {
        GameState state = drawableState("g1", "1");
        GameEntity entity = entityWith(state);
        when(gameRepository.findByGameIdForUpdate("g1")).thenReturn(Optional.of(entity));
        when(actionLogRepository.findTopByGame_GameIdOrderBySequenceDesc("g1")).thenReturn(Optional.empty());
        when(gameEngine.applyAction(any(), any(), any())).thenReturn(state);

        service.applyAction("g1", new ActionRequest("DRAW", "guest",
                null, null, null, null, null, null, null, null, null, null, null));

        var logCaptor = org.mockito.ArgumentCaptor.forClass(GameActionLogEntity.class);
        verify(actionLogRepository).save(logCaptor.capture());
        assertNull(logCaptor.getValue().getPlayerId());
        verify(battlePassService, never()).recordAction(anyLong(), anyString(), anyString());
    }

    // -------------------- helpers --------------------

    /** State in DRAW phase whose current player will draw a card (not first turn, deck non-empty). */
    private GameState drawableState(String gameId, String currentPlayerId) {
        GameState state = new GameState();
        state.setGameId(gameId);
        state.setStatus(GameStatus.ACTIVE);
        state.setTurnPhase(TurnPhase.DRAW);
        state.setTurn(2);
        state.setCurrentPlayerId(currentPlayerId);
        state.setActionLog(new ArrayList<>());
        state.setPlayer1(player("1", true));   // will draw
        state.setPlayer2(player("2", false));
        return state;
    }

    private GameState.PlayerState player(String id, boolean withDeckCard) {
        GameState.PlayerState p = new GameState.PlayerState();
        p.setPlayerId(id);
        p.setHasPlayedFirstTurn(true);
        p.setFirstPlayer(false);
        p.setHand(new ArrayList<>());
        List<Card> deck = new ArrayList<>();
        if (withDeckCard) {
            deck.add(basic("DeckCard"));
        }
        p.setDeck(deck);
        p.setBench(new ArrayList<>());
        p.setPrizeCards(new ArrayList<>());
        p.setDiscardPile(new ArrayList<>());
        return p;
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

    private GameEntity entityWith(GameState state) {
        GameEntity entity = new GameEntity();
        entity.setGameId(state.getGameId());
        entity.setStatus(state.getStatus());
        entity.setStateSnapshot(serializer.serialize(state));
        return entity;
    }
}
