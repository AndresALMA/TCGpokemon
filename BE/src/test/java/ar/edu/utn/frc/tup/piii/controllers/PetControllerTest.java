package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.pets.AchievementDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PetCatalogDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PetPurchaseResultDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PlayerPetDto;
import ar.edu.utn.frc.tup.piii.entities.enums.PetRarity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.services.AchievementService;
import ar.edu.utn.frc.tup.piii.services.CreditService;
import ar.edu.utn.frc.tup.piii.services.PetService;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class PetControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockitoBean
    private PetService petService;

    @MockitoBean
    private CreditService creditService;

    @MockitoBean
    private AchievementService achievementService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    private PlayerPetDto samplePetDto(Long playerPetId, boolean active) {
        return new PlayerPetDto(playerPetId, 1L, "Pikachu", 25, PetRarity.COMMON,
                "/assets/pikachu.glb", "/thumbnails/pikachu.png", LocalDateTime.now(), active);
    }

    @Nested
    @DisplayName("GET /pets/catalog")
    class CatalogTests {

        @Test
        @DisplayName("returns 200 with pet catalog list")
        void getCatalog_returns200WithList() throws Exception {
            PetCatalogDto dto = new PetCatalogDto(1L, "Pikachu", 25, PetRarity.COMMON,
                    "/glb/pikachu.glb", "/thumb/pikachu.png", 100);
            when(petService.getCatalog()).thenReturn(List.of(dto));

            mockMvc.perform(get("/pets/catalog")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].pokemonName").value("Pikachu"))
                    .andExpect(jsonPath("$[0].rarity").value("COMMON"));

            verify(petService).getCatalog();
        }
    }

    @Nested
    @DisplayName("GET /players/{id}/pets")
    class GetPlayerPetsTests {

        @Test
        @DisplayName("returns 200 with player's pet list")
        void getPlayerPets_returns200WithList() throws Exception {
            when(petService.getPlayerPets(1L)).thenReturn(List.of(samplePetDto(10L, true)));

            mockMvc.perform(get("/players/1/pets")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].playerPetId").value(10))
                    .andExpect(jsonPath("$[0].pokemonName").value("Pikachu"));

            verify(petService).getPlayerPets(1L);
        }
    }

    @Nested
    @DisplayName("GET /players/{id}/pets/active")
    class GetActivePetTests {

        @Test
        @DisplayName("returns 200 with active pet when player has one")
        void getActivePet_hasPet_returns200() throws Exception {
            when(petService.getActivePet(1L)).thenReturn(Optional.of(samplePetDto(10L, true)));

            mockMvc.perform(get("/players/1/pets/active"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.activePet").value(true));
        }

        @Test
        @DisplayName("returns 204 when no active pet")
        void getActivePet_noPet_returns204() throws Exception {
            when(petService.getActivePet(2L)).thenReturn(Optional.empty());

            mockMvc.perform(get("/players/2/pets/active"))
                    .andExpect(status().isNoContent());
        }
    }

    @Nested
    @DisplayName("PATCH /players/{id}/pets/active")
    class SetActivePetTests {

        @Test
        @DisplayName("returns 200 when pet is set as active")
        void setActivePet_validRequest_returns200() throws Exception {
            when(petService.setActivePet(1L, 10L)).thenReturn(samplePetDto(10L, true));

            mockMvc.perform(patch("/players/1/pets/active")
                            .param("playerPetId", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.playerPetId").value(10));

            verify(petService).setActivePet(1L, 10L);
        }
    }

    @Nested
    @DisplayName("DELETE /players/{id}/pets/active")
    class DeactivatePetTests {

        @Test
        @DisplayName("returns 204 when pet is deactivated")
        void deactivatePet_returns204() throws Exception {
            doNothing().when(petService).deactivatePet(1L);

            mockMvc.perform(delete("/players/1/pets/active"))
                    .andExpect(status().isNoContent());

            verify(petService).deactivatePet(1L);
        }
    }

    @Nested
    @DisplayName("POST /players/{id}/pets/redeem")
    class RedeemCodeTests {

        @Test
        @DisplayName("returns 200 with redeemed pet when code is valid")
        void redeemCode_validCode_returns200() throws Exception {
            when(petService.redeemCode(eq(1L), eq("ABCD-1234"))).thenReturn(samplePetDto(20L, false));

            mockMvc.perform(post("/players/1/pets/redeem")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"code\":\"ABCD-1234\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.playerPetId").value(20));

            verify(petService).redeemCode(1L, "ABCD-1234");
        }

        @Test
        @DisplayName("returns 400 when code is invalid (service throws)")
        void redeemCode_invalidCode_returns400() throws Exception {
            when(petService.redeemCode(anyLong(), anyString()))
                    .thenThrow(new BadRequestException("Invalid or already used code"));

            mockMvc.perform(post("/players/1/pets/redeem")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"code\":\"INVALID\"}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("POST /players/{id}/pets/purchase")
    class PurchasePetTests {

        @Test
        @DisplayName("returns 200 with purchased pet and remaining coins")
        void purchasePet_validRequest_returns200() throws Exception {
            PlayerPetDto pet = samplePetDto(5L, false);
            PetPurchaseResultDto result = new PetPurchaseResultDto(pet, 400);
            when(petService.purchasePet(1L, 25L)).thenReturn(result);

            mockMvc.perform(post("/players/1/pets/purchase")
                            .param("petCatalogId", "25"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.credits").value(400))
                    .andExpect(jsonPath("$.pet.playerPetId").value(5));

            verify(petService).purchasePet(1L, 25L);
        }
    }

    @Nested
    @DisplayName("GET /players/{id}/achievements")
    class GetAchievementsTests {

        @Test
        @DisplayName("returns 200 with player's achievement list")
        void getAchievements_returns200WithList() throws Exception {
            AchievementDto ach = new AchievementDto("FIRST_WIN", "First Win",
                    "Win your first game", 50, LocalDateTime.now());
            when(achievementService.getPlayerAchievements(1L)).thenReturn(List.of(ach));

            mockMvc.perform(get("/players/1/achievements")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].code").value("FIRST_WIN"))
                    .andExpect(jsonPath("$[0].coinsReward").value(50));

            verify(achievementService).getPlayerAchievements(1L);
        }
    }

    @Nested
    @DisplayName("GET /players/{id}/credits")
    class CoinTests {

        @Test
        @DisplayName("returns 200 with coin balance")
        void getCredits_returns200WithBalance() throws Exception {
            when(creditService.getBalance(1L)).thenReturn(500);

            mockMvc.perform(get("/players/1/credits"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.credits").value(500));
        }
    }
}
