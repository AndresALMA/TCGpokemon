package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.services.DictionaryService;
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

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class DictionaryControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockitoBean
    private DictionaryService dictionaryService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Nested
    @DisplayName("GET /dictionaries/subtypes")
    class SubtypesTests {

        @Test
        @DisplayName("returns 200 with list of subtypes")
        void getSubtypes_returns200WithList() throws Exception {
            when(dictionaryService.getSubtypes()).thenReturn(List.of("Basic", "Stage 1", "Stage 2", "EX", "GX"));

            mockMvc.perform(get("/dictionaries/subtypes").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0]").value("Basic"))
                    .andExpect(jsonPath("$[1]").value("Stage 1"))
                    .andExpect(jsonPath("$[4]").value("GX"));

            verify(dictionaryService).getSubtypes();
        }

        @Test
        @DisplayName("returns 200 with an empty array when no subtypes exist")
        void getSubtypes_emptyList_returns200WithEmptyArray() throws Exception {
            when(dictionaryService.getSubtypes()).thenReturn(List.of());

            mockMvc.perform(get("/dictionaries/subtypes").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$.length()").value(0));

            verify(dictionaryService).getSubtypes();
        }
    }

    @Nested
    @DisplayName("GET /dictionaries/rarities")
    class RaritiesTests {

        @Test
        @DisplayName("returns 200 with list of rarities")
        void getRarities_returns200WithList() throws Exception {
            when(dictionaryService.getRarities()).thenReturn(List.of("Common", "Uncommon", "Rare", "Rare Holo"));

            mockMvc.perform(get("/dictionaries/rarities").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0]").value("Common"))
                    .andExpect(jsonPath("$[3]").value("Rare Holo"));

            verify(dictionaryService).getRarities();
        }

        @Test
        @DisplayName("returns 200 with an empty array when no rarities exist")
        void getRarities_emptyList_returns200WithEmptyArray() throws Exception {
            when(dictionaryService.getRarities()).thenReturn(List.of());

            mockMvc.perform(get("/dictionaries/rarities").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$.length()").value(0));

            verify(dictionaryService).getRarities();
        }
    }

    @Nested
    @DisplayName("GET /dictionaries/types")
    class TypesTests {

        @Test
        @DisplayName("returns 200 with list of Pokemon types")
        void getTypes_returns200WithList() throws Exception {
            when(dictionaryService.getTypes()).thenReturn(List.of("Fire", "Water", "Grass", "Electric"));

            mockMvc.perform(get("/dictionaries/types").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0]").value("Fire"))
                    .andExpect(jsonPath("$[2]").value("Grass"));

            verify(dictionaryService).getTypes();
        }

        @Test
        @DisplayName("returns 200 with an empty array when no types exist")
        void getTypes_emptyList_returns200WithEmptyArray() throws Exception {
            when(dictionaryService.getTypes()).thenReturn(List.of());

            mockMvc.perform(get("/dictionaries/types").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$.length()").value(0));

            verify(dictionaryService).getTypes();
        }
    }
}
