package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.pets.PlayerPetDto;
import ar.edu.utn.frc.tup.piii.entities.enums.PetAcquisitionSource;
import ar.edu.utn.frc.tup.piii.entities.enums.PetRarity;
import ar.edu.utn.frc.tup.piii.services.PetService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@TestPropertySource(properties = "pets.external-site.webhook-secret=test-webhook-secret")
class WebhookControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockitoBean
    private PetService petService;

    private MockMvc mockMvc;

    private static final String CORRECT_SECRET = "test-webhook-secret";
    private static final String WRONG_SECRET = "wrong-secret";

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    private PlayerPetDto samplePetDto() {
        return new PlayerPetDto(10L, 1L, "Pikachu", 25, PetRarity.COMMON,
                "/glb/pikachu.glb", "/thumb/pikachu.png", LocalDateTime.now(), false);
    }

    @Nested
    @DisplayName("POST /api/webhooks/pet-acquired")
    class PetAcquiredTests {

        @Test
        @DisplayName("returns 200 with pet DTO when secret matches")
        void petAcquired_correctSecret_returns200() throws Exception {
            when(petService.assignPet(eq(1L), eq(5L), eq(PetAcquisitionSource.WEBHOOK)))
                    .thenReturn(samplePetDto());

            mockMvc.perform(post("/api/webhooks/pet-acquired")
                            .header("X-Webhook-Secret", CORRECT_SECRET)
                            .param("playerId", "1")
                            .param("petCatalogId", "5"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.pokemonName").value("Pikachu"));

            verify(petService).assignPet(1L, 5L, PetAcquisitionSource.WEBHOOK);
        }

        @Test
        @DisplayName("returns 401 when secret does not match")
        void petAcquired_wrongSecret_returns401() throws Exception {
            mockMvc.perform(post("/api/webhooks/pet-acquired")
                            .header("X-Webhook-Secret", WRONG_SECRET)
                            .param("playerId", "1")
                            .param("petCatalogId", "5"))
                    .andExpect(status().isUnauthorized());
        }
    }
}
