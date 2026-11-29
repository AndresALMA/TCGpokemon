package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.services.CosmeticsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class CosmeticsControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockitoBean
    private CosmeticsService cosmeticsService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Nested
    @DisplayName("GET /players/{id}/cosmetics")
    class GetCosmeticsTests {

        @Test
        @DisplayName("returns 200 with list of unlocked cosmetic keys")
        void getUnlockedCosmetics_returns200WithList() throws Exception {
            when(cosmeticsService.getUnlockedCosmetics(1L)).thenReturn(List.of("holo-pikachu", "dark-sleeve"));

            mockMvc.perform(get("/players/1/cosmetics"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0]").value("holo-pikachu"))
                    .andExpect(jsonPath("$[1]").value("dark-sleeve"));

            verify(cosmeticsService).getUnlockedCosmetics(1L);
        }

        @Test
        @DisplayName("returns 200 with empty list when no cosmetics unlocked")
        void getUnlockedCosmetics_emptyList_returns200() throws Exception {
            when(cosmeticsService.getUnlockedCosmetics(2L)).thenReturn(List.of());

            mockMvc.perform(get("/players/2/cosmetics"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$").isEmpty());
        }
    }

    @Nested
    @DisplayName("POST /players/{id}/cosmetics/unlock")
    class UnlockCosmeticTests {

        @Test
        @DisplayName("returns 204 when cosmetic is successfully unlocked")
        void unlockCosmetic_success_returns204() throws Exception {
            doNothing().when(cosmeticsService).unlockCosmetic(eq(1L), eq("holo-pikachu"), eq(250));

            mockMvc.perform(post("/players/1/cosmetics/unlock")
                            .param("cosmeticKey", "holo-pikachu"))
                    .andExpect(status().isNoContent());

            verify(cosmeticsService).unlockCosmetic(1L, "holo-pikachu", 250);
        }

        @Test
        @DisplayName("returns 204 when cosmetic is unlocked with custom price")
        void unlockCosmetic_customPrice_returns204() throws Exception {
            doNothing().when(cosmeticsService).unlockCosmetic(eq(1L), eq("dark-sleeve"), eq(500));

            mockMvc.perform(post("/players/1/cosmetics/unlock")
                            .param("cosmeticKey", "dark-sleeve")
                            .param("price", "500"))
                    .andExpect(status().isNoContent());

            verify(cosmeticsService).unlockCosmetic(1L, "dark-sleeve", 500);
        }

        @Test
        @DisplayName("returns 400 when player has insufficient coins")
        void unlockCosmetic_insufficientCoins_returns400() throws Exception {
            doThrow(new BadRequestException("No tenés suficientes monedas."))
                    .when(cosmeticsService).unlockCosmetic(anyLong(), anyString(), anyInt());

            mockMvc.perform(post("/players/1/cosmetics/unlock")
                            .param("cosmeticKey", "legendary-box"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("No tenés suficientes monedas."));
        }
    }
}
