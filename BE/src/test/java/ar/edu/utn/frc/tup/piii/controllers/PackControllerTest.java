package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassInventoryResponse;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackCardResult;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackOpenResponse;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.security.SessionAuthFilter;
import ar.edu.utn.frc.tup.piii.services.PackService;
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

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class PackControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockitoBean
    private PackService packService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    private PackOpenResponse sampleResponse() {
        List<PackCardResult> cards = List.of(
                new PackCardResult("xy1-1", "Bulbasaur", "/xy1-1.png", "Common", 1, 0, true),
                new PackCardResult("xy1-2", "Ivysaur",   "/xy1-2.png", "Common", 1, 0, true),
                new PackCardResult("xy1-3", "Venusaur",  "/xy1-3.png", "Common", 2, 0, false),
                new PackCardResult("xy1-9", "Caterpie",  "/xy1-9.png", "Uncommon", 1, 0, true),
                new PackCardResult("xy1-10","Metapod",   "/xy1-10.png","Uncommon", 1, 0, true),
                new PackCardResult("xy1-14","Charizard", "/xy1-14.png","Rare Holo", 1, 0, true)
        );
        BattlePassInventoryResponse inventory =
                new BattlePassInventoryResponse(1500, Map.of(), Map.of("xy1-1", 1));
        return new PackOpenResponse(cards, inventory);
    }

    @Nested
    @DisplayName("POST /packs/open")
    class OpenPackTests {

        @Test
        @DisplayName("returns 200 with six cards for an authenticated player")
        void openPack_authenticatedPlayer_returns200WithCards() throws Exception {
            when(packService.openPack(1L, "xy-base")).thenReturn(sampleResponse());

            mockMvc.perform(post("/packs/open")
                            .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"packId\":\"xy-base\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.cards").isArray())
                    .andExpect(jsonPath("$.cards.length()").value(6))
                    .andExpect(jsonPath("$.inventory.credits").value(1500));

            verify(packService).openPack(1L, "xy-base");
        }

        @Test
        @DisplayName("returns 200 when playerId provided as request body field")
        void openPack_playerIdInBody_returns200() throws Exception {
            when(packService.openPack(42L, "xy-base")).thenReturn(sampleResponse());

            mockMvc.perform(post("/packs/open")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"packId\":\"xy-base\",\"playerId\":42}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.cards").isArray());

            verify(packService).openPack(42L, "xy-base");
        }

        @Test
        @DisplayName("returns 404 when packId not found in catalog")
        void openPack_unknownPackId_returns404() throws Exception {
            when(packService.openPack(anyLong(), eq("unknown-pack")))
                    .thenThrow(new ResourceNotFoundException("Pack not found: unknown-pack"));

            mockMvc.perform(post("/packs/open")
                            .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"packId\":\"unknown-pack\"}"))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("returns 400 when player has insufficient coins")
        void openPack_insufficientCoins_returns400() throws Exception {
            when(packService.openPack(anyLong(), eq("xy-base")))
                    .thenThrow(new BadRequestException("Insufficient coins"));

            mockMvc.perform(post("/packs/open")
                            .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"packId\":\"xy-base\"}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("returns 400 when packId is blank")
        void openPack_blankPackId_returns400DueToValidation() throws Exception {
            mockMvc.perform(post("/packs/open")
                            .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"packId\":\"\"}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("returns first card fields in response body")
        void openPack_responseBody_includesCardDetails() throws Exception {
            when(packService.openPack(1L, "xy-base")).thenReturn(sampleResponse());

            mockMvc.perform(post("/packs/open")
                            .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"packId\":\"xy-base\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.cards[0].id").value("xy1-1"))
                    .andExpect(jsonPath("$.cards[0].name").value("Bulbasaur"))
                    .andExpect(jsonPath("$.cards[0].rarity").value("Common"))
                    .andExpect(jsonPath("$.cards[0].quantity").value(1))
                    .andExpect(jsonPath("$.cards[0].isNew").value(true));
        }

        @Test
        @DisplayName("response includes inventory snapshot with coins and cards")
        void openPack_responseBody_includesInventorySnapshot() throws Exception {
            when(packService.openPack(1L, "xy-base")).thenReturn(sampleResponse());

            mockMvc.perform(post("/packs/open")
                            .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"packId\":\"xy-base\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.inventory.credits").value(1500))
                    .andExpect(jsonPath("$.inventory.cards['xy1-1']").value(1));
        }

        @Test
        @DisplayName("authenticated player overrides playerId in body when they match")
        void openPack_authenticatedPlayerMatchesBody_usesAuthenticatedId() throws Exception {
            when(packService.openPack(1L, "xy-base")).thenReturn(sampleResponse());

            mockMvc.perform(post("/packs/open")
                            .requestAttr(SessionAuthFilter.AUTH_PLAYER_ID, 1L)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"packId\":\"xy-base\",\"playerId\":1}"))
                    .andExpect(status().isOk());

            verify(packService).openPack(1L, "xy-base");
        }
    }
}
