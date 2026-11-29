package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DictionaryServiceImplTest {

    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private DictionaryServiceImpl dictionaryService;

    @Test
    @DisplayName("getTypes - reads distinct types from the database")
    void getTypes_readsFromDatabase() {
        List<String> expected = List.of("Grass", "Fire", "Water");
        when(cardRepository.findDistinctTypes()).thenReturn(expected);

        List<String> result = dictionaryService.getTypes();

        assertEquals(expected, result);
        verify(cardRepository, times(1)).findDistinctTypes();
        verifyNoMoreInteractions(cardRepository);
    }

    @Test
    @DisplayName("getTypes - empty catalog - returns empty list")
    void getTypes_emptyFromDatabase_returnsEmpty() {
        when(cardRepository.findDistinctTypes()).thenReturn(Collections.emptyList());

        List<String> result = dictionaryService.getTypes();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("getSubtypes - reads distinct subtypes from the database")
    void getSubtypes_readsFromDatabase() {
        List<String> expected = List.of("Basic", "Stage 1", "Stage 2", "Supporter");
        when(cardRepository.findDistinctSubtypes()).thenReturn(expected);

        List<String> result = dictionaryService.getSubtypes();

        assertEquals(expected, result);
        verify(cardRepository, times(1)).findDistinctSubtypes();
        verifyNoMoreInteractions(cardRepository);
    }

    @Test
    @DisplayName("getRarities - reads distinct rarities from the database")
    void getRarities_readsFromDatabase() {
        List<String> expected = List.of("Common", "Uncommon", "Rare", "Rare Holo EX");
        when(cardRepository.findDistinctRarities()).thenReturn(expected);

        List<String> result = dictionaryService.getRarities();

        assertEquals(expected, result);
        verify(cardRepository, times(1)).findDistinctRarities();
        verifyNoMoreInteractions(cardRepository);
    }
}
