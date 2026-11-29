package ar.edu.utn.frc.tup.piii.integration;

import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import ar.edu.utn.frc.tup.piii.dtos.requests.CreateGameRequest;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.exceptions.ConflictException;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.services.GameSessionService;
import ar.edu.utn.frc.tup.piii.support.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=true",
        "pokemon.tcg.sync.enabled=false"
})
class UncertifiedDeckGameStartIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private GameSessionService gameSessionService;

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private DeckRepository deckRepository;

    @Autowired
    private GameRepository gameRepository;

    @MockitoBean
    private CardCertificationService cardCertificationService;

    @Test
    void persistedLegacyDeckCannotCreateGameWhenCardIsBlocked() {
        CardEntity card = cardRepository.findById("xy1-3").orElseThrow();
        CardEntity otherCard = cardRepository.findById("xy1-133").orElseThrow();
        List<CardEntity> cards = new java.util.ArrayList<>();
        cards.add(card);
        for (int i = 0; i < 59; i++) {
            cards.add(otherCard);
        }
        DeckEntity staleDeck = new DeckEntity();
        staleDeck.setName("Legacy blocked deck");
        staleDeck.setPlayerId(1L);
        staleDeck.setCards(cards);
        staleDeck = deckRepository.saveAndFlush(staleDeck);
        when(cardCertificationService.uncertifiedCardIds(anyCollection()))
                .thenReturn(List.of("xy1-3"));
        long gamesBefore = gameRepository.count();

        Long deckId = staleDeck.getId();
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> gameSessionService.createGame(
                        new CreateGameRequest(1L, deckId, false)));

        assertTrue(exception.getMessage().contains("xy1-3"));
        assertEquals(gamesBefore, gameRepository.count());
    }
}
