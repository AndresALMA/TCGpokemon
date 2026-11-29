package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassClaimResponse;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassStateResponse;
import ar.edu.utn.frc.tup.piii.security.SessionAuthFilter;
import ar.edu.utn.frc.tup.piii.services.BattlePassService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class BattlePassControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockitoBean
    private BattlePassService battlePassService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    private BattlePassStateResponse sampleState(int level, int xp) {
        return new BattlePassStateResponse(
                "season-2026", level, xp, 1000, false,
                Instant.parse("2026-07-15T00:00:00Z"),
                Instant.parse("2026-06-25T00:00:00Z"),
                List.of(), List.of(), null);
    }

    @Nested
    @DisplayName("GET /battle-pass")
    class GetStateTests {

        @Test
        @DisplayName("returns 200 with level and xp when authenticated player provided")
        void getState_withAuthenticatedPlayer_returns200() throws Exception {
            BattlePassStateResponse state = sampleState(5, 300);
            when(battlePassService.getState(1L)).thenReturn(state);

            mockMvc.perform(get("/battle-pass")
                            .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.level").value(5))
                    .andExpect(jsonPath("$.xp").value(300))
                    .andExpect(jsonPath("$.seasonId").value("season-2026"));

            verify(battlePassService).getState(1L);
        }

        @Test
        @DisplayName("returns 200 when playerId query param provided without auth")
        void getState_withQueryParamPlayerId_returns200() throws Exception {
            BattlePassStateResponse state = sampleState(3, 100);
            when(battlePassService.getState(42L)).thenReturn(state);

            mockMvc.perform(get("/battle-pass")
                            .param("playerId", "42"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.level").value(3));

            verify(battlePassService).getState(42L);
        }

        @Test
        @DisplayName("returns level 1 player with empty rewards list")
        void getState_level1_emptyRewards() throws Exception {
            BattlePassStateResponse state = sampleState(1, 0);
            when(battlePassService.getState(2L)).thenReturn(state);

            mockMvc.perform(get("/battle-pass")
                            .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 2L))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.level").value(1))
                    .andExpect(jsonPath("$.rewards").isArray());
        }

        @Test
        @DisplayName("returns 403 when session player and query playerId do not match")
        void getState_mismatchedSessionAndPlayerId_returnsForbidden() throws Exception {
            mockMvc.perform(get("/battle-pass")
                            .param("playerId", "9")
                            .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 7L)
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("returns 401 when no playerId or authenticated session is provided")
        void getState_withoutPlayerIdOrSession_returnsUnauthorized() throws Exception {
            mockMvc.perform(get("/battle-pass")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("POST /battle-pass/rewards/{level}/claim")
    class ClaimRewardTests {

        @Test
        @DisplayName("returns 200 with updated state when reward claimed successfully")
        void claimReward_validLevel_returns200WithState() throws Exception {
            BattlePassStateResponse newState = sampleState(5, 300);
            BattlePassClaimResponse claimResponse = new BattlePassClaimResponse(
                    null, List.of(), newState);
            when(battlePassService.claimReward(1L, 5)).thenReturn(claimResponse);

            mockMvc.perform(post("/battle-pass/rewards/5/claim")
                            .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.state.level").value(5));

            verify(battlePassService).claimReward(eq(1L), eq(5));
        }

        @Test
        @DisplayName("claim via playerId query param without auth")
        void claimReward_withQueryParamPlayerId_returns200() throws Exception {
            BattlePassStateResponse newState = sampleState(2, 0);
            BattlePassClaimResponse claimResponse = new BattlePassClaimResponse(null, List.of(), newState);
            when(battlePassService.claimReward(10L, 2)).thenReturn(claimResponse);

            mockMvc.perform(post("/battle-pass/rewards/2/claim")
                            .param("playerId", "10")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.state.level").value(2));
        }
    }
}
