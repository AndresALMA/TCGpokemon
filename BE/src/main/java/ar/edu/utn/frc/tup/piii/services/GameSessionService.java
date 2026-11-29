package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.requests.CreateGameRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.JoinByCodeRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.JoinGameRequest;
import ar.edu.utn.frc.tup.piii.dtos.responses.ActionLogEntryResponse;
import ar.edu.utn.frc.tup.piii.dtos.responses.GameHistoryResponse;
import ar.edu.utn.frc.tup.piii.dtos.responses.GameSummaryResponse;
import ar.edu.utn.frc.tup.piii.dtos.responses.ReconnectResponse;
import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;

import java.util.List;
import java.util.Optional;

/**
 * Lobby / session lifecycle (C5 §5.1): create a game, join it, list and fetch games, replay on
 * reconnect, and read the action log. State-mutating gameplay lives in {@link GameCommandService}.
 */
public interface GameSessionService {

    GameSummaryResponse createGame(CreateGameRequest request);

    GameStateView joinGame(String gameId, JoinGameRequest request);

    List<GameSummaryResponse> listGames(GameStatus status);

    GameStateView getGame(String gameId, Long viewerId);

    List<ActionLogEntryResponse> getActionLog(String gameId);

    ReconnectResponse reconnect(String gameId, Long playerId, int lastSequence);

    GameStateView joinGameByCode(JoinByCodeRequest request);

    void abandonGame(String gameId, Long playerId);

    /**
     * Non-throwing playability check. Returns {@code true} if the deck passes all
     * {@code requirePlayableDeck} rules; {@code false} on any ConflictException or
     * ResourceNotFoundException (deck missing or uncertified).
     * Used by matchmaking pre-scan only — direct join paths still throw.
     */
    boolean isDeckPlayable(Long deckId);

    List<GameHistoryResponse> getHistory(Long playerId);

    Optional<GameSummaryResponse> findActiveGameForPlayer(Long playerId);
}
