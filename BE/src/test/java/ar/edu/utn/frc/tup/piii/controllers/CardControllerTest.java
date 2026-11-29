package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.services.CardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class CardControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @MockitoBean
    private CardService cardService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void getCardById_whenCardExists_shouldReturnOk() throws Exception {
        PokemonCard card = new PokemonCard();
        card.setId("xy1-1");
        card.setName("Venusaur-EX");

        when(cardService.getCardById("xy1-1")).thenReturn(card);

        mockMvc.perform(get("/cards/xy1-1").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("xy1-1"))
                .andExpect(jsonPath("$.name").value("Venusaur-EX"));
    }

    @Test
    void getCardById_whenCardDoesNotExist_shouldReturnErrorApi404() throws Exception {
        when(cardService.getCardById("xy1-missing"))
                .thenThrow(new ResourceNotFoundException("Card not found: xy1-missing"));

        mockMvc.perform(get("/cards/xy1-missing").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Card not found: xy1-missing"));
    }

    @Test
    void getCards_whenHpHasInvalidType_shouldReturnErrorApi400() throws Exception {
        mockMvc.perform(get("/cards").param("hp", "abc").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message", containsString("Invalid parameter: hp")));
    }

    @Test
    void getCards_shouldReturnList() throws Exception {
        when(cardService.getAllCards(null, null, null, null, null, null)).thenReturn(List.of());

        mockMvc.perform(get("/cards").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
