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
import ar.edu.utn.frc.tup.piii.exceptions.ConflictException;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidTurnException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.security.SessionAuthFilter;
import ar.edu.utn.frc.tup.piii.services.GameCommandService;
import ar.edu.utn.frc.tup.piii.services.GameSessionService;
import ar.edu.utn.frc.tup.piii.services.MatchmakingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class GameControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockitoBean
    private GameSessionService sessionService;
    @MockitoBean
    private GameCommandService commandService;
    @MockitoBean
    private MatchmakingService matchmakingService;
    @MockitoBean
    private ar.edu.utn.frc.tup.piii.services.ChatMessageService chatMessageService;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void createGame_validRequest_returnsCreated() throws Exception {
        GameSummaryResponse summary = new GameSummaryResponse("g-1", GameStatus.WAITING, 1L, null, null, null, null, null);
        when(sessionService.createGame(any(CreateGameRequest.class))).thenReturn(summary);

        mockMvc.perform(post("/games")
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateGameRequest(1L, 10L, false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gameId").value("g-1"))
                .andExpect(jsonPath("$.status").value("WAITING"));
    }

    @Test
    void createGame_missingPlayerId_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deckId1\":10}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void joinGame_validRequest_returnsOk() throws Exception {
        GameStateView view = new GameStateView();
        view.setGameId("g-1");
        view.setStatus(GameStatus.ACTIVE);
        when(sessionService.joinGame(eq("g-1"), any(JoinGameRequest.class))).thenReturn(view);

        mockMvc.perform(post("/games/g-1/join")
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new JoinGameRequest(2L, 20L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value("g-1"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void joinGame_nonWaitingGame_returnsConflict() throws Exception {
        when(sessionService.joinGame(eq("g-1"), any(JoinGameRequest.class)))
                .thenThrow(new ConflictException("not joinable"));

        mockMvc.perform(post("/games/g-1/join")
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new JoinGameRequest(2L, 20L))))
                .andExpect(status().isConflict());
    }

    @Test
    void listGames_returnsOk() throws Exception {
        when(sessionService.listGames(eq(GameStatus.WAITING)))
                .thenReturn(List.of(new GameSummaryResponse("g-1", GameStatus.WAITING, 1L, null, null, null, null, null)));

        mockMvc.perform(get("/games").param("status", "WAITING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].gameId").value("g-1"));
    }

    @Test
    void getGame_existing_returnsOk() throws Exception {
        GameStateView view = new GameStateView();
        view.setGameId("g-1");
        view.setStatus(GameStatus.ACTIVE);
        when(sessionService.getGame("g-1", 1L)).thenReturn(view);

        mockMvc.perform(get("/games/g-1")
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                        .param("viewerId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value("g-1"));
    }

    @Test
    void getGame_notFound_returnsNotFound() throws Exception {
        when(sessionService.getGame(eq("missing"), any()))
                .thenThrow(new ResourceNotFoundException("Game not found"));

        mockMvc.perform(get("/games/missing"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getActionLog_returnsOk() throws Exception {
        when(sessionService.getActionLog("g-1")).thenReturn(List.of());

        mockMvc.perform(get("/games/g-1/log"))
                .andExpect(status().isOk());
    }

    @Test
    void getChatHistory_returnsOk() throws Exception {
        when(chatMessageService.history("g-1")).thenReturn(List.of(
                new ar.edu.utn.frc.tup.piii.websocket.ChatMessage(
                        "g-1", "7", "ash", "hola", java.time.Instant.now())));

        mockMvc.perform(get("/games/g-1/chat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("ash"))
                .andExpect(jsonPath("$[0].text").value("hola"));
    }

    @Test
    void processAction_valid_returnsOk() throws Exception {
        GameStateView view = new GameStateView();
        view.setGameId("g-1");
        when(commandService.applyAction(eq("g-1"), any(ActionRequest.class))).thenReturn(view);

        mockMvc.perform(post("/games/g-1/actions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                        .content(actionJson("DRAW", "1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value("g-1"));
    }

    @Test
    void processAction_wrongTurn_returnsConflict() throws Exception {
        when(commandService.applyAction(eq("g-1"), any(ActionRequest.class)))
                .thenThrow(new InvalidTurnException("Not your turn"));

        mockMvc.perform(post("/games/g-1/actions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 2L)
                        .content(actionJson("DRAW", "2")))
                .andExpect(status().isConflict());
    }

    @Test
    void processAction_ruleViolation_returnsUnprocessableEntity() throws Exception {
        when(commandService.applyAction(eq("g-1"), any(ActionRequest.class)))
                .thenThrow(new RuleViolationException("illegal move"));

        mockMvc.perform(post("/games/g-1/actions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                        .content(actionJson("ATTACK", "1")))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void processAction_missingRequiredFields_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/games/g-1/actions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"DRAW\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void processAction_withoutSession_returnsUnauthorized() throws Exception {
        mockMvc.perform(post("/games/g-1/actions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actionJson("DRAW", "1")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void processAction_asAnotherPlayer_returnsForbidden() throws Exception {
        mockMvc.perform(post("/games/g-1/actions")
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actionJson("DRAW", "1")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getGame_viewerIdOfAnotherPlayer_returnsForbidden() throws Exception {
        mockMvc.perform(get("/games/g-1")
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                        .param("viewerId", "2"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getGame_withoutSession_returnsSpectatorView() throws Exception {
        GameStateView view = new GameStateView();
        view.setGameId("g-1");
        when(sessionService.getGame("g-1", null)).thenReturn(view);

        mockMvc.perform(get("/games/g-1").param("viewerId", "2"))
                .andExpect(status().isOk());
    }

    @Test
    void reconnect_asAnotherPlayer_returnsForbidden() throws Exception {
        mockMvc.perform(get("/games/g-1/reconnect")
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                        .param("playerId", "2"))
                .andExpect(status().isForbidden());
    }

    @Test
    void reconnect_validOwner_returnsOk() throws Exception {
        GameStateView view = new GameStateView();
        view.setGameId("g-1");
        ReconnectResponse response = new ReconnectResponse(view, List.of());
        when(sessionService.reconnect("g-1", 1L, 5)).thenReturn(response);

        mockMvc.perform(get("/games/g-1/reconnect")
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                        .param("playerId", "1")
                        .param("lastSequence", "5"))
                .andExpect(status().isOk());

        verify(sessionService).reconnect("g-1", 1L, 5);
    }

    @Test
    void quickMatch_validRequest_returnsOk() throws Exception {
        GameStateView view = new GameStateView();
        view.setGameId("g-qm");
        when(matchmakingService.quickMatch(any(QuickMatchRequest.class))).thenReturn(view);

        mockMvc.perform(post("/games/matchmaking")
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 3L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new QuickMatchRequest(3L, 30L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value("g-qm"));

        verify(matchmakingService).quickMatch(any(QuickMatchRequest.class));
    }

    @Test
    void joinByCode_validRequest_returnsOk() throws Exception {
        GameStateView view = new GameStateView();
        view.setGameId("g-private");
        when(sessionService.joinGameByCode(any(JoinByCodeRequest.class))).thenReturn(view);

        mockMvc.perform(post("/games/join-by-code")
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 4L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new JoinByCodeRequest("ABCD", 4L, 40L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value("g-private"));

        verify(sessionService).joinGameByCode(any(JoinByCodeRequest.class));
    }

    @Test
    void getHistory_returnsOk() throws Exception {
        GameHistoryResponse entry = new GameHistoryResponse("g-1", 2L, "WIN", 12, LocalDateTime.now(), 10L);
        when(sessionService.getHistory(1L)).thenReturn(List.of(entry));

        mockMvc.perform(get("/games/history").param("playerId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].gameId").value("g-1"))
                .andExpect(jsonPath("$[0].result").value("WIN"));

        verify(sessionService).getHistory(1L);
    }

    @Test
    void abandonGame_validOwner_returnsNoContent() throws Exception {
        doNothing().when(sessionService).abandonGame("g-1", 1L);

        mockMvc.perform(delete("/games/g-1")
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                        .param("playerId", "1"))
                .andExpect(status().isNoContent());

        verify(sessionService).abandonGame("g-1", 1L);
    }

    @Test
    void processAction_nonNumericPlayerId_returnsForbidden() throws Exception {
        mockMvc.perform(post("/games/g-1/actions")
                        .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"DRAW\",\"playerId\":\"not-a-number\"}"))
                .andExpect(status().isForbidden());
    }

    private String actionJson(String type, String playerId) {
        return "{\"type\":\"" + type + "\",\"playerId\":\"" + playerId + "\"}";
    }
}
