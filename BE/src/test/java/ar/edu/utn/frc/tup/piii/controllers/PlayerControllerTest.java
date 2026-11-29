package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
public class PlayerControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private PlayerRepository playerRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        playerRepository.deleteAll();
    }

    @Test
    @DisplayName("POST /players - valid data - should return 201")
    void createPlayer_ValidData_ShouldReturn201() throws Exception {
        String requestBody = """
                {
                    "username": "Ash",
                    "email": "ash@pokemon.com"
                }
                """;

        mockMvc.perform(post("/players")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.username").value("Ash"))
                .andExpect(jsonPath("$.email").value("ash@pokemon.com"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    @DisplayName("POST /players - blank username - should return 400")
    void createPlayer_BlankUsername_ShouldReturn400() throws Exception {
        String requestBody = """
                {
                    "username": "",
                    "email": "ash@pokemon.com"
                }
                """;

        mockMvc.perform(post("/players")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /players - invalid email - should return 400")
    void createPlayer_InvalidEmail_ShouldReturn400() throws Exception {
        String requestBody = """
                {
                    "username": "Ash",
                    "email": "not-an-email"
                }
                """;

        mockMvc.perform(post("/players")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /players - duplicate email - should return 400")
    void createPlayer_DuplicateEmail_ShouldReturn400() throws Exception {
        PlayerEntity existing = new PlayerEntity(null, "Existing", "dup@pokemon.com", LocalDateTime.now(), 0);
        playerRepository.save(existing);

        String requestBody = """
                {
                    "username": "Ash",
                    "email": "dup@pokemon.com"
                }
                """;

        mockMvc.perform(post("/players")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    @DisplayName("GET /players/{id} - existing id - should return 200")
    void getPlayerById_ExistingId_ShouldReturn200() throws Exception {
        PlayerEntity saved = playerRepository.save(
                new PlayerEntity(null, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0));

        mockMvc.perform(get("/players/{id}", saved.getId())
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId()))
                .andExpect(jsonPath("$.username").value("Ash"))
                .andExpect(jsonPath("$.email").value("ash@pokemon.com"));
    }

    @Test
    @DisplayName("GET /players/{id} - non existing id - should return 404")
    void getPlayerById_NonExistingId_ShouldReturn404() throws Exception {
        mockMvc.perform(get("/players/{id}", 999L)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    @DisplayName("GET /players/{id} - invalid id type - should return 400")
    void getPlayerById_InvalidIdType_ShouldReturn400() throws Exception {
        mockMvc.perform(get("/players/{id}", "abc")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    @DisplayName("GET /players - when players exist - should return 200 with list")
    void getAllPlayers_WhenPlayersExist_ShouldReturn200() throws Exception {
        playerRepository.save(new PlayerEntity(null, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0));
        playerRepository.save(new PlayerEntity(null, "Misty", "misty@pokemon.com", LocalDateTime.now(), 0));

        mockMvc.perform(get("/players")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].username").value("Ash"))
                .andExpect(jsonPath("$[1].username").value("Misty"));
    }

    @Test
    @DisplayName("GET /players - when no players - should return 200 with empty array")
    void getAllPlayers_WhenNoPlayers_ShouldReturn200() throws Exception {
        mockMvc.perform(get("/players")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)))
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("PUT /players/{id}/avatar - valid URL - should return 200")
    void updateAvatar_ValidUrl_ShouldReturn200() throws Exception {
        PlayerEntity saved = playerRepository.save(
                new PlayerEntity(null, "Ash", "ash@pokemon.com", LocalDateTime.now()));

        String requestBody = """
                {
                    "avatarUrl": "http://avatar.url/new"
                }
                """;

        mockMvc.perform(put("/players/{id}/avatar", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId()))
                .andExpect(jsonPath("$.avatar").value("http://avatar.url/new"));
    }

    @Test
    @DisplayName("PUT /players/{id}/avatar - blank URL - should return 400")
    void updateAvatar_BlankUrl_ShouldReturn400() throws Exception {
        PlayerEntity saved = playerRepository.save(
                new PlayerEntity(null, "Ash", "ash@pokemon.com", LocalDateTime.now()));

        String requestBody = """
                {
                    "avatarUrl": ""
                }
                """;

        mockMvc.perform(put("/players/{id}/avatar", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /players/{id}/avatar - non existing player - should return 404")
    void updateAvatar_NonExistingPlayer_ShouldReturn404() throws Exception {
        String requestBody = """
                {
                    "avatarUrl": "http://avatar.url/new"
                }
                """;

        mockMvc.perform(put("/players/{id}/avatar", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
