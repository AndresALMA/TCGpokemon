package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.certification.CardCertificationReport;
import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import ar.edu.utn.frc.tup.piii.certification.CardCertificationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class CardCertificationControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockitoBean
    private CardCertificationService cardCertificationService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void report_ReturnsAggregateCertificationStatus() throws Exception {
        when(cardCertificationService.report()).thenReturn(
                new CardCertificationReport(
                        461,
                        Map.of(
                                CardCertificationStatus.BLOCKED, 461L,
                                CardCertificationStatus.IN_REVIEW, 0L,
                                CardCertificationStatus.CERTIFIED, 0L),
                        Map.of(
                                "xy1", Map.of(
                                        CardCertificationStatus.BLOCKED, 149L,
                                        CardCertificationStatus.IN_REVIEW, 0L,
                                        CardCertificationStatus.CERTIFIED, 0L),
                                "bw10", Map.of(
                                        CardCertificationStatus.BLOCKED, 105L,
                                        CardCertificationStatus.IN_REVIEW, 0L,
                                        CardCertificationStatus.CERTIFIED, 0L),
                                "sv3pt5", Map.of(
                                        CardCertificationStatus.BLOCKED, 207L,
                                        CardCertificationStatus.IN_REVIEW, 0L,
                                        CardCertificationStatus.CERTIFIED, 0L))));

        mockMvc.perform(get("/certification/report"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCards").value(461))
                .andExpect(jsonPath("$.totalsByStatus.BLOCKED").value(461))
                .andExpect(jsonPath("$.totalsByStatus.CERTIFIED").value(0))
                .andExpect(jsonPath("$.totalsBySet.xy1.BLOCKED").value(149))
                .andExpect(jsonPath("$.totalsBySet.bw10.BLOCKED").value(105))
                .andExpect(jsonPath("$.totalsBySet.sv3pt5.BLOCKED").value(207));
    }
}
