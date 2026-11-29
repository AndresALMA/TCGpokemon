package ar.edu.utn.frc.tup.piii.integration;

import ar.edu.utn.frc.tup.piii.dtos.requests.CreateGameRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.JoinGameRequest;
import ar.edu.utn.frc.tup.piii.dtos.responses.GameSummaryResponse;
import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ConflictException;
import ar.edu.utn.frc.tup.piii.models.Deck;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import ar.edu.utn.frc.tup.piii.services.GameSessionService;
import ar.edu.utn.frc.tup.piii.support.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves the Batch 01 minimum-playable-core completion boundary end-to-end:
 * a legal 60-card deck built solely from newly certified card IDs can be created
 * and used to start a real game, while a deck that smuggles in one still-blocked
 * card is rejected both at deck creation and at game start.
 *
 * <p>This uses the real production certification manifests. It therefore proves
 * the Task 6 promotion state directly: the deck cards below are CERTIFIED, while
 * xy1-1 remains blocked.
 */
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=true",
        "pokemon.tcg.sync.enabled=false"
})
class CertifiedOnlyDeckGameStartTest extends AbstractPostgresIntegrationTest {

    // xy1-4 was certified in Batch 11; use a card that is still BLOCKED (PLAYER_CHOICE).
    private static final String BLOCKED_EX_CARD = "xy1-11-ex";

    @Autowired
    DeckService deckService;

    @Autowired
    GameSessionService gameSessionService;

    @Autowired
    CardRepository cardRepository;

    @Autowired
    DeckRepository deckRepository;

    @Autowired
    GameRepository gameRepository;

    @Autowired
    PlayerRepository playerRepository;

    @Autowired
    PlayerCardRepository playerCardRepository;

    /** Non-basic-energy Pokémon cards used in legalCertifiedOnlyDeckCardIds(). */
    private static final List<String> DECK_POKEMON_IDS = List.of("xy1-6", "xy1-15", "bw10-72", "sv3pt5-13");

    @BeforeEach
    void grantCollectionCards() {
        playerCardRepository.deleteAll();
        for (long playerId = 1L; playerId <= 2L; playerId++) {
            PlayerEntity player = playerRepository.findById(playerId).orElseThrow(
                    () -> new IllegalStateException("Seed player not found"));
            for (String cardId : DECK_POKEMON_IDS) {
                CardEntity card = cardRepository.findById(cardId).orElseThrow(
                        () -> new IllegalStateException("Seed card not found: " + cardId));
                PlayerCardEntity pce = new PlayerCardEntity();
                pce.setPlayer(player);
                pce.setCard(card);
                pce.setQuantity(4);
                pce.setUpdatedAt(Instant.now());
                playerCardRepository.save(pce);
            }
        }
    }

    /**
     * Composition:
     * 4x xy1-6 Ledyba, 4x xy1-15 Scatterbug, 4x bw10-72 Porygon,
     * 4x sv3pt5-13 Weedle, 22x xy1-132 Grass Energy, 22x xy1-133 Fire Energy.
     *
     * 16 Pokemon + 44 Energy = 60. This respects the 4-copy non-basic-energy
     * rule and contains at least one Basic Pokemon.
     */
    private static List<String> legalCertifiedOnlyDeckCardIds() {
        List<String> cardIds = new ArrayList<>();
        addCopies(cardIds, "xy1-6", 4);
        addCopies(cardIds, "xy1-15", 4);
        addCopies(cardIds, "bw10-72", 4);
        addCopies(cardIds, "sv3pt5-13", 4);
        addCopies(cardIds, "xy1-132", 22);
        addCopies(cardIds, "xy1-133", 22);
        return cardIds;
    }

    private static void addCopies(List<String> target, String cardId, int count) {
        for (int i = 0; i < count; i++) {
            target.add(cardId);
        }
    }

    @Test
    void legalCertifiedOnlyDeck_createsAndStartsGame() {
        List<String> cardIds = legalCertifiedOnlyDeckCardIds();
        assertEquals(60, cardIds.size());

        Deck hostDeck = assertDoesNotThrow(
                () -> deckService.createDeck("Batch 01 Certified Core", 1L, cardIds),
                "A deck composed solely of certified Batch 01 cards must be creatable");
        assertEquals(60, hostDeck.getCards().size());

        Deck guestDeck = deckService.createDeck("Batch 01 Certified Core Guest", 2L, cardIds);

        GameSummaryResponse summary = assertDoesNotThrow(
                () -> gameSessionService.createGame(new CreateGameRequest(1L, hostDeck.getId(), false)),
                "A game must be creatable from an all-certified deck");
        assertEquals(GameStatus.WAITING, summary.status());

        GameStateView view = assertDoesNotThrow(
                () -> gameSessionService.joinGame(summary.gameId(), new JoinGameRequest(2L, guestDeck.getId())),
                "A game must start once both all-certified decks are seated");
        assertEquals(GameStatus.ACTIVE, view.getStatus());
    }

    @Test
    void deckWithSingleBlockedCard_rejectedAtCreationAndAtGameStart() {
        List<String> cardIdsWithBlockedCard = legalCertifiedOnlyDeckCardIds();
        cardIdsWithBlockedCard.remove(0);
        cardIdsWithBlockedCard.add(BLOCKED_EX_CARD);
        assertEquals(60, cardIdsWithBlockedCard.size());

        BadRequestException creationEx = assertThrows(BadRequestException.class,
                () -> deckService.createDeck("Smuggled EX Deck", 1L, cardIdsWithBlockedCard),
                "Deck creation must reject a deck containing a still-blocked card");
        assertTrue(creationEx.getMessage().contains(BLOCKED_EX_CARD),
                "Expected " + BLOCKED_EX_CARD + " in exception message, got: " + creationEx.getMessage());

        long gamesBefore = gameRepository.count();
        DeckEntity staleDeck = persistDeckBypassingValidation("Stale Smuggled EX Deck", 1L, cardIdsWithBlockedCard);
        Long staleDeckId = staleDeck.getId();

        ConflictException gameStartEx = assertThrows(ConflictException.class,
                () -> gameSessionService.createGame(new CreateGameRequest(1L, staleDeckId, false)),
                "Game creation must reject a persisted deck containing a still-blocked card");
        assertTrue(gameStartEx.getMessage().contains(BLOCKED_EX_CARD),
                "Expected " + BLOCKED_EX_CARD + " in exception message, got: " + gameStartEx.getMessage());
        assertEquals(gamesBefore, gameRepository.count(), "No game should have been created");
    }

    private DeckEntity persistDeckBypassingValidation(String name, Long playerId, List<String> cardIds) {
        List<String> distinctIds = cardIds.stream().distinct().toList();
        List<CardEntity> uniqueEntities = cardRepository.findAllById(distinctIds);
        Map<String, CardEntity> entityMap = new HashMap<>();
        for (CardEntity entity : uniqueEntities) {
            entityMap.put(entity.getId(), entity);
        }

        DeckEntity deck = new DeckEntity();
        deck.setName(name);
        deck.setPlayerId(playerId);
        deck.setCards(cardIds.stream().map(entityMap::get).toList());
        return deckRepository.saveAndFlush(deck);
    }
}
