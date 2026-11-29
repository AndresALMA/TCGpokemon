package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.requests.ActionRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.CreateGameRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.JoinByCodeRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.JoinGameRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.QuickMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.responses.ActionLogEntryResponse;
import ar.edu.utn.frc.tup.piii.dtos.responses.GameHistoryResponse;
import ar.edu.utn.frc.tup.piii.dtos.responses.GameSummaryResponse;
import ar.edu.utn.frc.tup.piii.dtos.responses.ReconnectResponse;
import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.exceptions.ForbiddenException;
import ar.edu.utn.frc.tup.piii.security.SessionAuthFilter;
import ar.edu.utn.frc.tup.piii.services.ChatMessageService;
import ar.edu.utn.frc.tup.piii.services.GameCommandService;
import ar.edu.utn.frc.tup.piii.services.GameSessionService;
import ar.edu.utn.frc.tup.piii.services.MatchmakingService;
import ar.edu.utn.frc.tup.piii.websocket.ChatMessage;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Game lobby + gameplay REST API (C5 §5.3). All state responses are filtered for the requesting
 * player via {@code viewerId} (RNF-05): opponents never see hand cards, deck order or prize contents.
 */
@RestController
@RequestMapping("/games")
public class GameController {

    private final GameSessionService sessionService;
    private final GameCommandService commandService;
    private final MatchmakingService matchmakingService;
    private final ChatMessageService chatMessageService;

    public GameController(GameSessionService sessionService,
                          GameCommandService commandService,
                          MatchmakingService matchmakingService,
                          ChatMessageService chatMessageService) {
        this.sessionService = sessionService;
        this.commandService = commandService;
        this.matchmakingService = matchmakingService;
        this.chatMessageService = chatMessageService;
    }

    @PostMapping
    public ResponseEntity<GameSummaryResponse> createGame(@Valid @RequestBody CreateGameRequest request,
                                                          HttpServletRequest httpRequest) {
        SessionAuthFilter.assertPlayer(httpRequest, request.player1Id());
        GameSummaryResponse response = sessionService.createGame(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{gameId}/join")
    public ResponseEntity<GameStateView> joinGame(@PathVariable String gameId,
                                                  @Valid @RequestBody JoinGameRequest request,
                                                  HttpServletRequest httpRequest) {
        SessionAuthFilter.assertPlayer(httpRequest, request.player2Id());
        return ResponseEntity.ok(sessionService.joinGame(gameId, request));
    }

    @GetMapping
    public ResponseEntity<List<GameSummaryResponse>> listGames(@RequestParam(required = false) GameStatus status) {
        return ResponseEntity.ok(sessionService.listGames(status));
    }

    /**
     * The viewer is the session player, never the client-supplied {@code viewerId} (RNF-05):
     * trusting the query param would let anyone fetch the opponent's hand with a forged id.
     * Unauthenticated requests get the spectator view (no hands, no deck order, no prizes).
     * The param is kept only so older clients don't break; it is validated, not trusted.
     */
    @GetMapping("/{gameId}")
    public ResponseEntity<GameStateView> getGame(@PathVariable String gameId,
                                                 @RequestParam(required = false) Long viewerId,
                                                 HttpServletRequest httpRequest) {
        Long sessionPlayer = SessionAuthFilter.currentPlayer(httpRequest);
        if (viewerId != null && sessionPlayer != null && !viewerId.equals(sessionPlayer)) {
            throw new ForbiddenException("viewerId does not match the session player.");
        }
        return ResponseEntity.ok(sessionService.getGame(gameId, sessionPlayer));
    }

    @GetMapping("/{gameId}/log")
    public ResponseEntity<List<ActionLogEntryResponse>> getActionLog(@PathVariable String gameId) {
        return ResponseEntity.ok(sessionService.getActionLog(gameId));
    }

    /** Full chat history of the live match (V71). Empty once the game is FINISHED. */
    @GetMapping("/{gameId}/chat")
    public ResponseEntity<List<ChatMessage>> getChatHistory(@PathVariable String gameId) {
        return ResponseEntity.ok(chatMessageService.history(gameId));
    }

    @GetMapping("/{gameId}/reconnect")
    public ResponseEntity<ReconnectResponse> reconnect(@PathVariable String gameId,
                                                       @RequestParam Long playerId,
                                                       @RequestParam(defaultValue = "0") int lastSequence,
                                                       HttpServletRequest httpRequest) {
        SessionAuthFilter.assertPlayer(httpRequest, playerId);
        return ResponseEntity.ok(sessionService.reconnect(gameId, playerId, lastSequence));
    }

    @PostMapping("/{gameId}/actions")
    public ResponseEntity<GameStateView> processAction(@PathVariable String gameId,
                                                       @Valid @RequestBody ActionRequest request,
                                                       HttpServletRequest httpRequest) {
        SessionAuthFilter.assertPlayer(httpRequest, parsePlayerId(request.playerId()));
        return ResponseEntity.ok(commandService.applyAction(gameId, request));
    }

    @PostMapping("/matchmaking")
    public ResponseEntity<GameStateView> quickMatch(@Valid @RequestBody QuickMatchRequest request,
                                                    HttpServletRequest httpRequest) {
        SessionAuthFilter.assertPlayer(httpRequest, request.playerId());
        return ResponseEntity.ok(matchmakingService.quickMatch(request));
    }

    @PostMapping("/join-by-code")
    public ResponseEntity<GameStateView> joinByCode(@Valid @RequestBody JoinByCodeRequest request,
                                                    HttpServletRequest httpRequest) {
        SessionAuthFilter.assertPlayer(httpRequest, request.player2Id());
        return ResponseEntity.ok(sessionService.joinGameByCode(request));
    }

    @GetMapping("/history")
    public ResponseEntity<List<GameHistoryResponse>> getHistory(@RequestParam Long playerId) {
        return ResponseEntity.ok(sessionService.getHistory(playerId));
    }

    @GetMapping("/active-for-player")
    public ResponseEntity<GameSummaryResponse> getActiveGameForPlayer(@RequestParam Long playerId,
                                                                      HttpServletRequest httpRequest) {
        SessionAuthFilter.assertPlayer(httpRequest, playerId);
        return sessionService.findActiveGameForPlayer(playerId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{gameId}")
    public ResponseEntity<Void> abandonGame(@PathVariable String gameId,
                                            @RequestParam Long playerId,
                                            HttpServletRequest httpRequest) {
        SessionAuthFilter.assertPlayer(httpRequest, playerId);
        sessionService.abandonGame(gameId, playerId);
        return ResponseEntity.noContent().build();
    }

    private Long parsePlayerId(String playerId) {
        try {
            return Long.valueOf(playerId);
        } catch (NumberFormatException e) {
            throw new ForbiddenException("Invalid playerId in action request: " + playerId);
        }
    }
}
