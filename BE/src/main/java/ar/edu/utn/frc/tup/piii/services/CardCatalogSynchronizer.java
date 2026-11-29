package ar.edu.utn.frc.tup.piii.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "pokemon.tcg.sync.enabled", havingValue = "true", matchIfMissing = true)
public class CardCatalogSynchronizer implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(CardCatalogSynchronizer.class);

    private final CardService cardService;

    public CardCatalogSynchronizer(CardService cardService) {
        this.cardService = cardService;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            int synchronizedCards = cardService.synchronizeCatalog();
            LOGGER.info("Synchronized {} supported Pokemon TCG cards into the local cache.", synchronizedCards);
        } catch (RuntimeException exception) {
            LOGGER.warn("Catalog synchronization failed; starting with the local Flyway-seeded cache: {}",
                    exception.getMessage());
        }
    }
}
