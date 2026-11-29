package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.models.SupportedSet;
import ar.edu.utn.frc.tup.piii.services.SupportedSetService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class SupportedSetControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @MockitoBean
    private SupportedSetService supportedSetService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void getSupportedSets_ShouldReturnConfiguredSets() throws Exception {
        SupportedSet set = new SupportedSet();
        set.setId("sv3pt5");
        set.setName("151");
        set.setSeries("Scarlet & Violet");
        set.setCachedCards(207L);
        set.setSyncStatus("SYNCED");
        set.setPlayabilityStatus("PARTIAL_ENGINE");

        when(supportedSetService.getSupportedSets()).thenReturn(List.of(set));

        mockMvc.perform(get("/sets/supported"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("sv3pt5"))
                .andExpect(jsonPath("$[0].name").value("151"))
                .andExpect(jsonPath("$[0].playabilityStatus").value("PARTIAL_ENGINE"));
    }
}
