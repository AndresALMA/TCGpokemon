package ar.edu.utn.frc.tup.piii.services;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CardCatalogSynchronizerTest {

    @Test
    void run_ShouldSynchronizeCatalogThroughService() {
        CardService cardService = mock(CardService.class);
        when(cardService.synchronizeCatalog()).thenReturn(150);
        CardCatalogSynchronizer synchronizer = new CardCatalogSynchronizer(cardService);

        synchronizer.run(new DefaultApplicationArguments(new String[0]));

        verify(cardService).synchronizeCatalog();
    }

    @Test
    void run_WhenExternalSynchronizationFails_ShouldContinueWithSeededCache() {
        CardService cardService = mock(CardService.class);
        doThrow(new RuntimeException("External API unavailable"))
                .when(cardService).synchronizeCatalog();
        CardCatalogSynchronizer synchronizer = new CardCatalogSynchronizer(cardService);

        assertDoesNotThrow(() -> synchronizer.run(new DefaultApplicationArguments(new String[0])));

        verify(cardService).synchronizeCatalog();
    }
}
