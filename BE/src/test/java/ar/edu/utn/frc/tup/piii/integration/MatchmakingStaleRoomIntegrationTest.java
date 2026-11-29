package ar.edu.utn.frc.tup.piii.integration;

import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import ar.edu.utn.frc.tup.piii.dtos.requests.CreateGameRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.QuickMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.entities.GamePlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.GamePlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.services.GameSessionService;
import ar.edu.utn.frc.tup.piii.services.MatchmakingService;
import ar.edu.utn.frc.tup.piii.support.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

/**
 * Integration test: a stale WAITING room with an invalid creator deck must be bypassed
 * by quickMatch, which should create a new game for the joining player instead.
 * Spec ref: "All WAITING rooms have invalid creator decks — new game created"
 */
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=true",
        "pokemon.tcg.sync.enabled=false"
})
class MatchmakingStaleRoomIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private MatchmakingService matchmakingService;

    @Autowired
    private GameSessionService gameSessionService;

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private DeckRepository deckRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private GamePlayerRepository gamePlayerRepository;

    @MockitoBean
    private CardCertificationService cardCertificationService;

    @Test
    @Transactional
    void quickMatch_staleWaitingRoomWithInvalidCreatorDeck_createsNewGame() {
        // Player 1 = creator (player id 1 is seeded by Flyway)
        // Player 2 = joiner (player id 2 is seeded by Flyway)

        // Build an invalid (uncertified) deck for player 1 (creator)
        CardEntity baseCard = cardRepository.findById("xy1-3").orElseThrow();
        CardEntity fillCard = cardRepository.findById("xy1-133").orElseThrow();
        List<CardEntity> invalidCards = new ArrayList<>();
        invalidCards.add(baseCard); // will be flagged uncertified
        for (int i = 0; i < 59; i++) {
            invalidCards.add(fillCard);
        }
        DeckEntity creatorDeck = new DeckEntity();
        creatorDeck.setName("Stale uncertified deck");
        creatorDeck.setPlayerId(1L);
        creatorDeck.setCards(invalidCards);
        creatorDeck = deckRepository.saveAndFlush(creatorDeck);

        // Build a valid deck for player 2 (joiner) — certification will return empty for it.
        // Must include at least 1 Basic Pokémon (xy1-1) to pass deck validation.
        // xy1-133 (Fire Energy) is a Basic Energy and exempt from the 4-copy limit.
        CardEntity joinerPokemon = cardRepository.findById("xy1-1").orElseThrow();
        CardEntity validCard = cardRepository.findById("xy1-133").orElseThrow();
        List<CardEntity> validCards = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            validCards.add(joinerPokemon); // 4x Basic Pokémon (within copy limit)
        }
        for (int i = 0; i < 56; i++) {
            validCards.add(validCard); // 56x Fire Energy (Basic Energy, no copy limit)
        }
        DeckEntity joinerDeck = new DeckEntity();
        joinerDeck.setName("Valid joiner deck");
        joinerDeck.setPlayerId(2L);
        joinerDeck.setCards(validCards);
        joinerDeck = deckRepository.saveAndFlush(joinerDeck);

        // Seed a WAITING game owned by player 1 with the invalid deck
        // Use createGame — certification mock returns empty so it proceeds
        when(cardCertificationService.uncertifiedCardIds(anyCollection())).thenReturn(List.of());
        GameEntity staleGame = new GameEntity();
        staleGame.setGameId("stale-game-" + System.currentTimeMillis());
        staleGame.setStatus(GameStatus.WAITING);
        staleGame = gameRepository.saveAndFlush(staleGame);

        GamePlayerEntity creatorSeat = new GamePlayerEntity();
        creatorSeat.setGame(staleGame);
        creatorSeat.setPlayerId(1L);
        creatorSeat.setDeckId(creatorDeck.getId());
        creatorSeat.setSeat((short) 1);
        gamePlayerRepository.saveAndFlush(creatorSeat);

        // Now configure certification: creator deck is uncertified, joiner deck is valid
        final Long creatorDeckId = creatorDeck.getId();
        when(cardCertificationService.uncertifiedCardIds(anyCollection()))
                .thenAnswer(inv -> {
                    java.util.Collection<?> ids = inv.getArgument(0);
                    if (ids.contains("xy1-3")) {
                        return List.of("xy1-3");
                    }
                    return List.of();
                });

        long gameCountBefore = gameRepository.count();

        // Player 2 quick-matches — should skip stale room and create a new one
        GameStateView result = matchmakingService.quickMatch(
                new QuickMatchRequest(2L, joinerDeck.getId()));

        // Assert: a NEW game was created (not the stale one), status is WAITING
        assertEquals(GameStatus.WAITING, result.getStatus());
        assertNotEquals(staleGame.getGameId(), result.getGameId());
        // A second game was created
        assertEquals(gameCountBefore + 1, gameRepository.count());
        // Stale game remains WAITING and untouched
        GameEntity staleReloaded = gameRepository.findByGameId(staleGame.getGameId()).orElseThrow();
        assertEquals(GameStatus.WAITING, staleReloaded.getStatus());
    }
}
