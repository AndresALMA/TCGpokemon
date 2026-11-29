package ar.edu.utn.frc.tup.piii.services.impl;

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
import ar.edu.utn.frc.tup.piii.services.GameSessionService;
import ar.edu.utn.frc.tup.piii.services.MatchmakingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class MatchmakingServiceImpl implements MatchmakingService {

    private static final Logger log = LoggerFactory.getLogger(MatchmakingServiceImpl.class);

    private final GameSessionService sessionService;
    private final GameRepository gameRepository;
    private final GamePlayerRepository gamePlayerRepository;

    public MatchmakingServiceImpl(GameSessionService sessionService,
                                  GameRepository gameRepository,
                                  GamePlayerRepository gamePlayerRepository) {
        this.sessionService = sessionService;
        this.gameRepository = gameRepository;
        this.gamePlayerRepository = gamePlayerRepository;
    }

    private static final int MATCHMAKING_WINDOW_MINUTES = 10;

    @Override
    public synchronized GameStateView quickMatch(QuickMatchRequest request) {
        LocalDateTime since = LocalDateTime.now().minusMinutes(MATCHMAKING_WINDOW_MINUTES);
        List<GameEntity> waiting = gameRepository.findPublicByStatusAndCreatedAtAfterOrderByCreatedAtAsc(GameStatus.WAITING, since);
        for (GameEntity game : waiting) {
            List<GamePlayerEntity> seats =
                    gamePlayerRepository.findByGame_GameIdOrderBySeatAsc(game.getGameId());
            if (seats.isEmpty()) continue;
            Long creatorDeckId = seats.get(0).getDeckId();
            boolean joinerNotAlreadySeated = seats.stream()
                    .noneMatch(seat -> request.playerId().equals(seat.getPlayerId()));
            if (!joinerNotAlreadySeated) continue;
            if (!sessionService.isDeckPlayable(creatorDeckId)) {
                log.warn("Skipping WAITING room {} — creator deck {} is not playable",
                        game.getGameId(), creatorDeckId);
                continue;
            }
            return sessionService.joinGame(game.getGameId(),
                    new JoinGameRequest(request.playerId(), request.deckId()));
        }
        GameSummaryResponse created = sessionService.createGame(
                new CreateGameRequest(request.playerId(), request.deckId(), false));
        return sessionService.getGame(created.gameId(), request.playerId());
    }

}
