package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.models.SupportedSet;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SupportedSetServiceTest {

    private CardRepository cardRepository;
    private SupportedSetServiceImpl service;

    @BeforeEach
    void setUp() {
        SupportedSetsProperties properties = new SupportedSetsProperties();
        properties.setSupportedSets(List.of("xy1", "bw10", "sv3pt5"));
        cardRepository = mock(CardRepository.class);
        service = new SupportedSetServiceImpl(properties, cardRepository);
    }

    @Test
    void getSupportedSets_ShouldReturnMetadataInConfiguredOrder() {
        when(cardRepository.countBySetCode("xy1")).thenReturn(149L);
        when(cardRepository.countBySetCode("bw10")).thenReturn(105L);
        when(cardRepository.countBySetCode("sv3pt5")).thenReturn(207L);

        List<SupportedSet> result = service.getSupportedSets();

        assertEquals(List.of("xy1", "bw10", "sv3pt5"), result.stream().map(SupportedSet::getId).toList());
        assertEquals("XY", result.get(0).getName());
        assertEquals("Plasma Blast", result.get(1).getName());
        assertEquals("151", result.get(2).getName());
        assertEquals("Scarlet & Violet", result.get(2).getSeries());
        assertEquals(207L, result.get(2).getCachedCards());
        assertEquals("PARTIAL_ENGINE", result.get(2).getPlayabilityStatus());
    }
}
