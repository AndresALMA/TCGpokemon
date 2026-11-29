package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.decks.UpdateCustomizationRequest;
import ar.edu.utn.frc.tup.piii.models.Deck;
import ar.edu.utn.frc.tup.piii.services.DeckService;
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

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class DeckControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockitoBean
    private DeckService deckService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void createDeck_whenRequestHasSixtyCardsIncludingBw10AceSpec_shouldReturnCreated() throws Exception {
        List<String> cardIds = validDeckCardIds();
        Deck deck = new Deck();
        deck.setId(1L);
        deck.setName("Swagger Valid Deck");
        deck.setPlayerId(1L);

        when(deckService.createDeck(eq("Swagger Valid Deck"), eq(1L), eq(cardIds))).thenReturn(deck);

        mockMvc.perform(post("/decks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(deckJson(cardIds)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Swagger Valid Deck"))
                .andExpect(jsonPath("$.playerId").value(1));

        verify(deckService).createDeck("Swagger Valid Deck", 1L, cardIds);
    }

    @Test
    void createDeck_whenRequestHasFewerThanSixtyCards_shouldReturnBadRequest() throws Exception {
        List<String> cardIds = List.of("xy1-23", "bw10-94");

        mockMvc.perform(post("/decks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(deckJson(cardIds)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    @Test
    void createRandomDeck_shouldReturnCreated() throws Exception {
        Deck deck = new Deck();
        deck.setId(2L);
        deck.setName("Random Test Deck");
        deck.setPlayerId(1L);

        when(deckService.createRandomDeck("Random Test Deck", 1L)).thenReturn(deck);

        mockMvc.perform(post("/decks/random")
                        .param("playerId", "1")
                        .param("name", "Random Test Deck")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.name").value("Random Test Deck"))
                .andExpect(jsonPath("$.playerId").value(1));

        verify(deckService).createRandomDeck("Random Test Deck", 1L);
    }

    @Test
    void getPublicDecks_shouldReturnPublicDecks() throws Exception {
        Deck deck = new Deck();
        deck.setId(10L);
        deck.setName("Public Deck");
        deck.setPlayerId(1L);
        deck.setPublic(true);

        when(deckService.getPublicDecks()).thenReturn(List.of(deck));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/decks/public")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].name").value("Public Deck"))
                .andExpect(jsonPath("$[0].isPublic").value(true));

        verify(deckService).getPublicDecks();
    }

    @Test
    void setVisibility_shouldToggleDeckVisibility() throws Exception {
        Deck deck = new Deck();
        deck.setId(10L);
        deck.setName("My Deck");
        deck.setPlayerId(1L);
        deck.setPublic(true);

        when(deckService.setVisibility(eq(10L), eq(true))).thenReturn(deck);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/decks/10/visibility")
                        .param("isPublic", "true")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.isPublic").value(true));

        verify(deckService).setVisibility(10L, true);
    }

    @Test
    @DisplayName("createDeck with cosmetics returns 201 and calls 6-arg overload")
    void createDeck_withCosmetics_returnsCreated() throws Exception {
        List<String> cardIds = validDeckCardIds();
        Deck deck = new Deck();
        deck.setId(3L);
        deck.setName("Custom Deck");
        deck.setPlayerId(1L);

        when(deckService.createDeck("Custom Deck", 1L, cardIds, "holo-box", "dark-sleeve", "gold-coin"))
                .thenReturn(deck);

        mockMvc.perform(post("/decks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(deckJsonWithCosmetics(cardIds, "holo-box", "dark-sleeve", "gold-coin")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3));

        verify(deckService).createDeck("Custom Deck", 1L, cardIds, "holo-box", "dark-sleeve", "gold-coin");
    }

    @Test
    @DisplayName("getDecksByPlayer returns 200 with player's decks")
    void getDecksByPlayer_returnsOk() throws Exception {
        Deck deck = new Deck();
        deck.setId(5L);
        deck.setName("Player Deck");
        deck.setPlayerId(1L);
        when(deckService.getAllDecksByPlayerId(1L)).thenReturn(List.of(deck));

        mockMvc.perform(get("/decks/player/1").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].name").value("Player Deck"));

        verify(deckService).getAllDecksByPlayerId(1L);
    }

    @Test
    @DisplayName("getDeckById returns 200 with the requested deck")
    void getDeckById_returnsOk() throws Exception {
        Deck deck = new Deck();
        deck.setId(7L);
        deck.setName("My Deck");
        deck.setPlayerId(2L);
        when(deckService.getDeckById(7L)).thenReturn(deck);

        mockMvc.perform(get("/decks/7").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.name").value("My Deck"));

        verify(deckService).getDeckById(7L);
    }

    @Test
    @DisplayName("updateDeck without cosmetics returns 200 using 3-arg overload")
    void updateDeck_withoutCosmetics_returnsOk() throws Exception {
        List<String> cardIds = validDeckCardIds();
        Deck deck = new Deck();
        deck.setId(8L);
        deck.setName("Updated Deck");
        when(deckService.updateDeck(8L, "Updated Deck", cardIds)).thenReturn(deck);

        mockMvc.perform(put("/decks/8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(deckJson(cardIds).replace("Swagger Valid Deck", "Updated Deck")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(8));

        verify(deckService).updateDeck(8L, "Updated Deck", cardIds);
    }

    @Test
    @DisplayName("updateDeck with cosmetics returns 200 using 6-arg overload")
    void updateDeck_withCosmetics_returnsOk() throws Exception {
        List<String> cardIds = validDeckCardIds();
        Deck deck = new Deck();
        deck.setId(9L);
        deck.setName("Swagger Valid Deck");
        when(deckService.updateDeck(9L, "Custom Deck", cardIds, "holo-box", "dark-sleeve", "gold-coin"))
                .thenReturn(deck);

        mockMvc.perform(put("/decks/9")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(deckJsonWithCosmetics(cardIds, "holo-box", "dark-sleeve", "gold-coin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(9));

        verify(deckService).updateDeck(9L, "Custom Deck", cardIds, "holo-box", "dark-sleeve", "gold-coin");
    }

    @Test
    @DisplayName("updateCustomization returns 200 with updated deck")
    void updateCustomization_returnsOk() throws Exception {
        Deck deck = new Deck();
        deck.setId(11L);
        deck.setDeckBox("holo-box");
        when(deckService.updateCustomization(11L, "holo-box", "sleek-sleeve", "silver-coin")).thenReturn(deck);

        mockMvc.perform(patch("/decks/11/customization")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content("{\"deckBox\":\"holo-box\",\"sleeve\":\"sleek-sleeve\",\"coin\":\"silver-coin\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(11));

        verify(deckService).updateCustomization(11L, "holo-box", "sleek-sleeve", "silver-coin");
    }

    @Test
    @DisplayName("deleteDeck returns 204 with no content")
    void deleteDeck_returnsNoContent() throws Exception {
        doNothing().when(deckService).deleteDeck(12L);

        mockMvc.perform(delete("/decks/12").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(deckService).deleteDeck(12L);
    }

    private List<String> validDeckCardIds() {
        List<String> ids = new ArrayList<>();
        ids.add("xy1-23");
        ids.add("bw10-94");
        for (int i = 0; i < 58; i++) {
            ids.add("xy1-135");
        }
        return ids;
    }

    private String deckJson(List<String> cardIds) {
        String joinedIds = cardIds.stream()
                .map(id -> "\"" + id + "\"")
                .reduce((left, right) -> left + "," + right)
                .orElse("");

        return "{"
                + "\"name\":\"Swagger Valid Deck\","
                + "\"playerId\":1,"
                + "\"cardIds\":[" + joinedIds + "]"
                + "}";
    }

    private String deckJsonWithCosmetics(List<String> cardIds, String deckBox, String sleeve, String coin) {
        String joinedIds = cardIds.stream()
                .map(id -> "\"" + id + "\"")
                .reduce((left, right) -> left + "," + right)
                .orElse("");

        return "{"
                + "\"name\":\"Custom Deck\","
                + "\"playerId\":1,"
                + "\"cardIds\":[" + joinedIds + "],"
                + "\"deckBox\":\"" + deckBox + "\","
                + "\"sleeve\":\"" + sleeve + "\","
                + "\"coin\":\"" + coin + "\""
                + "}";
    }
}
