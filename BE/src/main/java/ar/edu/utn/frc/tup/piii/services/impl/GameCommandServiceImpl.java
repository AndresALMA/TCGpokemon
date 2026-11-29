package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.pets.AchievementDto;
import ar.edu.utn.frc.tup.piii.dtos.requests.ActionRequest;
import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;
import ar.edu.utn.frc.tup.piii.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.entities.GameActionLogEntity;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.exceptions.ConflictException;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidTurnException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.mappers.GameStateMapper;
import ar.edu.utn.frc.tup.piii.repositories.GameActionLogRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.services.AchievementService;
import ar.edu.utn.frc.tup.piii.services.BattlePassService;
import ar.edu.utn.frc.tup.piii.services.CreditService;
import ar.edu.utn.frc.tup.piii.services.GameCommandService;
import ar.edu.utn.frc.tup.piii.services.WebhookOutboundService;
import ar.edu.utn.frc.tup.piii.services.support.ActionRequestConverter;
import ar.edu.utn.frc.tup.piii.services.support.GameStateSerializer;
import ar.edu.utn.frc.tup.piii.websocket.GameStateBroadcaster;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class GameCommandServiceImpl implements GameCommandService {

    /**
     * Credits awarded to the winner at game end.
     *
     * <p>Value rationale: a standard match takes ~15–25 turns, so 50 credits represents
     * a meaningful but not game-breaking reward. The 5:1 win/loss ratio is intentional —
     * it incentivises playing to completion without making losses costless, keeping the
     * in-game economy balanced across both competitive and casual players.
     *
     * @see #CREDITS_LOSS
     * @see CreditService#awardCredits(Long, int)
     */
    private static final int CREDITS_WIN = 50;

    /**
     * Credits awarded to the loser at game end.
     *
     * <p>Even the losing player receives credits so that participation is always rewarded
     * and players are not punished for playing ranked games. The 10-credit floor prevents
     * grinding losses as a farming strategy while preserving player engagement.
     *
     * @see #CREDITS_WIN
     */
    private static final int CREDITS_LOSS = 10;

    private final GameRepository gameRepository;
    private final GameActionLogRepository actionLogRepository;
    private final GameEventPublisher eventPublisher;
    private final GameStateBroadcaster broadcaster;
    private final GameStateMapper mapper;
    private final GameStateSerializer serializer;
    private final GameEngine engine;
    private final CreditService creditService;
    private final BattlePassService battlePassService;
    private final AchievementService achievementService;
    private final WebhookOutboundService webhookOutboundService;

    public GameCommandServiceImpl(GameRepository gameRepository,
                                  GameActionLogRepository actionLogRepository,
                                  GameEventPublisher eventPublisher,
                                  GameStateBroadcaster broadcaster,
                                  GameStateMapper mapper,
                                  GameStateSerializer serializer,
                                  GameEngine engine,
                                  CreditService creditService,
                                  BattlePassService battlePassService,
                                  AchievementService achievementService,
                                  WebhookOutboundService webhookOutboundService) {
        this.gameRepository = gameRepository;
        this.actionLogRepository = actionLogRepository;
        this.eventPublisher = eventPublisher;
        this.broadcaster = broadcaster;
        this.mapper = mapper;
        this.serializer = serializer;
        this.engine = engine;
        this.creditService = creditService;
        this.battlePassService = battlePassService;
        this.achievementService = achievementService;
        this.webhookOutboundService = webhookOutboundService;
    }

    @Override
    public GameStateView applyAction(String gameId, ActionRequest request) {
        GameEntity entity = gameRepository.findByGameIdForUpdate(gameId)
                .orElseThrow(() -> new ResourceNotFoundException("Game not found: " + gameId));
        if (entity.getStateSnapshot() == null) {
            throw new ConflictException("Game " + gameId + " has not started yet");
        }

        GameState state = serializer.deserialize(entity.getStateSnapshot());
        PlayerAction action = ActionRequestConverter.convert(gameId, request);

        try {
            state = engine.applyAction(state, action, eventPublisher);
        } catch (InvalidTurnException | RuleViolationException e) {
            // Private error to the offending player (WS); also surfaced as HTTP 409/422 to the caller.
            broadcaster.sendError(request.playerId(), gameId, e.getMessage());
            throw e;
        }

        if (state.isGameOver()) {
            state.setStatus(GameStatus.FINISHED);
        }
        entity.setStateSnapshot(serializer.serialize(state));
        entity.setStatus(state.getStatus());
        gameRepository.save(entity);

        int actionSequence = appendLog(entity, state, request);
        Long actingPlayerId = parseLong(request.playerId());
        if (actingPlayerId != null) {
            battlePassService.recordAction(
                    actingPlayerId,
                    request.type(),
                    entity.getGameId() + ":" + actionSequence
            );
        }
        broadcaster.broadcastState(state);

        if (state.isGameOver() && state.getWinnerId() != null) {
            handleGameOver(state);
            recordGameCompletion(entity.getGameId(), state);
        }

        return mapper.toPlayerView(state, request.playerId());
    }

    private int appendLog(GameEntity entity, GameState state, ActionRequest request) {
        int nextSequence = actionLogRepository
                .findTopByGame_GameIdOrderBySequenceDesc(entity.getGameId())
                .map(last -> last.getSequence() + 1)
                .orElse(1);

        GameActionLogEntity log = new GameActionLogEntity();
        log.setGame(entity);
        log.setSequence(nextSequence);
        log.setTurn(state.getTurn());
        log.setPlayerId(parsePlayerId(request.playerId()));
        log.setActionType(request.type());
        log.setPayload(serializer.toJson(request));
        log.setResult(serializer.toJson(resultSummary(state)));
        actionLogRepository.save(log);
        return nextSequence;
    }

    /** Compact, queryable outcome of the action (full board lives in the game snapshot). */
    private Map<String, Object> resultSummary(GameState state) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", state.getStatus());
        result.put("turnPhase", state.getTurnPhase());
        result.put("turn", state.getTurn());
        result.put("currentPlayerId", state.getCurrentPlayerId());
        result.put("gameOver", state.isGameOver());
        result.put("winnerId", state.getWinnerId());
        return result;
    }

    private void handleGameOver(GameState state) {
        String winnerId = state.getWinnerId();
        String loserId = state.getPlayer1().getPlayerId().equals(winnerId)
                ? state.getPlayer2().getPlayerId()
                : state.getPlayer1().getPlayerId();

        Long winnerLong = parseLong(winnerId);
        Long loserLong = parseLong(loserId);
        if (winnerLong == null || loserLong == null) return;

        creditService.awardCredits(winnerLong, CREDITS_WIN);
        creditService.awardCredits(loserLong, CREDITS_LOSS);

        List<AchievementDto> winnerAchievements = new java.util.ArrayList<>();
        if (achievementService.award(winnerLong, "FIRST_WIN")) {
            winnerAchievements.add(new AchievementDto("FIRST_WIN", "Primera Victoria", null, 100, null));
        }
        achievementService.award(winnerLong, "FIRST_GAME");
        achievementService.award(loserLong, "FIRST_GAME");

        webhookOutboundService.notifyGameEnded(winnerLong, CREDITS_WIN, winnerAchievements);
        webhookOutboundService.notifyGameEnded(loserLong, CREDITS_LOSS, java.util.Collections.emptyList());
    }

    private void recordGameCompletion(String gameId, GameState state) {
        Long playerOneId = parseLong(state.getPlayer1().getPlayerId());
        Long playerTwoId = parseLong(state.getPlayer2().getPlayerId());
        Long winnerId = parseLong(state.getWinnerId());
        if (playerOneId != null) {
            battlePassService.recordAction(playerOneId, "GAME_PLAYED", gameId + ":completed:p1");
        }
        if (playerTwoId != null) {
            battlePassService.recordAction(playerTwoId, "GAME_PLAYED", gameId + ":completed:p2");
        }
        if (winnerId != null) {
            battlePassService.recordAction(winnerId, "GAME_WON", gameId + ":winner");
        }
    }

    private Long parseLong(String value) {
        try { return Long.valueOf(value); } catch (NumberFormatException e) { return null; }
    }

    private Long parsePlayerId(String playerId) {
        try {
            return Long.valueOf(playerId);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
