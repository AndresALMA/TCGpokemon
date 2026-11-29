package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.models.Deck;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.support.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

/**
 * Integration tests for {@link DeckService} using a real PostgreSQL database with Flyway
 * seed data. Complements the mock-based {@code DeckServiceTest} by verifying the two
 * trickiest validation rules against actual persisted cards.
 *
 * <p>Skipped automatically when Docker is not running (via {@link DockerAvailableCondition}).
 */
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=true",
        "pokemon.tcg.sync.enabled=false"
})
class DeckServiceIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    DeckService deckService;

    @Autowired
    CardRepository cardRepository;

    @Autowired
    PlayerRepository playerRepository;

    @Autowired
    PlayerCardRepository playerCardRepository;

    @MockitoBean
    CardCertificationService cardCertificationService;

    @BeforeEach
    void allowCertifiedCardsByDefault() {
        when(cardCertificationService.uncertifiedCardIds(anyCollection()))
                .thenReturn(List.of());
        // Grant player 1 the non-energy cards used in createDeck_validDeckWithRealCards_savesSuccessfully
        // so that validateOwnedCards passes. Energy cards are exempt from the collection check.
        playerCardRepository.deleteAll();
        PlayerEntity player = playerRepository.findById(1L).orElseThrow();
        for (String cardId : List.of("xy1-3", "bw10-95")) {
            CardEntity card = cardRepository.findById(cardId).orElseThrow();
            PlayerCardEntity pce = new PlayerCardEntity();
            pce.setPlayer(player);
            pce.setCard(card);
            pce.setQuantity(4);
            pce.setUpdatedAt(Instant.now());
            playerCardRepository.save(pce);
        }
    }

    /**
     * Deck with 5 copies of "Venusaur-EX" (xy1-1) — exceeds the 4-copy-per-name limit.
     * Uses real card IDs from the Flyway V2 seed.
     */
    @Test
    void createDeck_moreThan4CopiesOfSameNameWithRealCards_throwsBadRequest() {
        // 5 × xy1-1 (Venusaur-EX, Basic Pokémon from V2 seed)
        // + 1 ACE SPEC (bw10-94 Master Ball from V5 seed)
        // + 54 × xy1-132 (Basic Grass Energy from V2 seed)
        List<String> cardIds = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            cardIds.add("xy1-1");
        }
        cardIds.add("bw10-94");
        for (int i = 6; i < 60; i++) {
            cardIds.add("xy1-132");
        }
        assertEquals(60, cardIds.size());

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> deckService.createDeck("Too Many Venusaur", 1L, cardIds));

        assertTrue(ex.getMessage().contains("4 copies"),
                "Expected '4 copies' in exception message, got: " + ex.getMessage());
    }

    /**
     * Deck with two ACE SPEC cards (bw10-92 G Booster + bw10-94 Master Ball) —
     * violates the one-ACE-SPEC-per-deck rule.
     * Uses real ACE SPEC IDs from the Flyway V5 seed.
     */
    @Test
    void createDeck_twoAceSpecCardsWithRealCards_throwsBadRequest() {
        // 1 × xy1-1 (Basic Pokémon, required)
        // 1 × bw10-92 (G Booster, ACE SPEC)
        // 1 × bw10-94 (Master Ball, ACE SPEC) — second ACE SPEC, violates the rule
        // 57 × xy1-132 (Basic Grass Energy)
        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-1");
        cardIds.add("bw10-92");
        cardIds.add("bw10-94");
        for (int i = 3; i < 60; i++) {
            cardIds.add("xy1-132");
        }
        assertEquals(60, cardIds.size());

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> deckService.createDeck("Two ACE SPEC", 1L, cardIds));

        assertTrue(ex.getMessage().contains("ACE SPEC"),
                "Expected 'ACE SPEC' in exception message, got: " + ex.getMessage());
    }

    /**
     * A valid 60-card deck with real cards from Flyway seed.
     * Composition: 1 Basic Pokémon + 1 ACE SPEC Item + 58 Basic Energy.
     * All cards are from supported sets (xy1, bw10). Should persist successfully.
     */
    @Test
    void createDeck_validDeckWithRealCards_savesSuccessfully() {
        // 1 × xy1-3 (Weedle, Basic Pokémon from V2 seed)
        // 1 × bw10-95 (Scoop Up Cyclone, ACE SPEC from V5 seed)
        // 58 × xy1-133 (Basic Fire Energy from V2 seed)
        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-3");
        cardIds.add("bw10-95");
        for (int i = 2; i < 60; i++) {
            cardIds.add("xy1-133");
        }
        assertEquals(60, cardIds.size());

        Deck deck = assertDoesNotThrow(
                () -> deckService.createDeck("Valid Real Deck", 1L, cardIds));

        assertNotNull(deck, "Deck should not be null after successful creation");
        assertEquals(60, deck.getCards().size(), "Deck should contain exactly 60 cards");
        assertEquals("Valid Real Deck", deck.getName());
    }

    @Test
    void createDeck_withPersistedUncertifiedCard_rejectsDeck() {
        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-3");
        cardIds.add("bw10-95");
        for (int i = 2; i < 60; i++) {
            cardIds.add("xy1-133");
        }
        when(cardCertificationService.uncertifiedCardIds(anyCollection()))
                .thenReturn(List.of("bw10-95"));

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> deckService.createDeck(
                        "Blocked Real Deck", 1L, cardIds));

        assertTrue(exception.getMessage().contains("bw10-95"));
    }
}
