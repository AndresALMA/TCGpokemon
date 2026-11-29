package ar.edu.utn.frc.tup.piii.integration;

import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import ar.edu.utn.frc.tup.piii.dtos.requests.CreateGameRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.JoinByCodeRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.QuickMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.responses.GameSummaryResponse;
import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.services.GameSessionService;
import ar.edu.utn.frc.tup.piii.services.MatchmakingService;
import ar.edu.utn.frc.tup.piii.support.AbstractPostgresIntegrationTest;
import ar.edu.utn.frc.tup.piii.websocket.GameStateBroadcaster;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

/**
 * Integration test: verifies private room matchmaking isolation.
 *
 * <p>Spec refs:
 * <ul>
 *   <li>T8: quickMatch does NOT consume a private WAITING room (roomCode != null)</li>
 *   <li>T9: two public quickMatch calls pair the same game</li>
 * </ul>
 */
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=true",
        "pokemon.tcg.sync.enabled=false"
})
class MatchmakingPrivateRoomIntegrationTest extends AbstractPostgresIntegrationTest {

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

    @MockitoBean
    private CardCertificationService cardCertificationService;

    /** Mocked so WebSocket STOMP dependency is satisfied without a real broker. */
    @MockitoBean
    private GameStateBroadcaster broadcaster;

    // -------------------- helpers --------------------

    private DeckEntity buildDeck(long playerId, String name) {
        CardEntity pokemon = cardRepository.findById("xy1-1").orElseThrow();
        CardEntity energy = cardRepository.findById("xy1-133").orElseThrow();
        List<CardEntity> cards = new ArrayList<>();
        for (int i = 0; i < 4; i++) cards.add(pokemon); // 4x Basic Pokémon
        for (int i = 0; i < 56; i++) cards.add(energy);  // 56x Basic Energy
        DeckEntity deck = new DeckEntity();
        deck.setName(name);
        deck.setPlayerId(playerId);
        deck.setCards(cards);
        return deckRepository.saveAndFlush(deck);
    }

    // -------------------- T8: quickMatch does NOT consume a private room --------------------

    @Test
    @Transactional
    void quickMatch_doesNotConsumePrivateRoom() {
        when(cardCertificationService.uncertifiedCardIds(anyCollection())).thenReturn(List.of());

        DeckEntity p1Deck = buildDeck(1L, "P1 Private Deck");
        DeckEntity p2Deck = buildDeck(2L, "P2 Public Deck");

        // Player 1 creates a private room (isPrivate=true → roomCode != null)
        GameSummaryResponse privateRoom = gameSessionService.createGame(
                new CreateGameRequest(1L, p1Deck.getId(), true));

        assertNotNull(privateRoom.roomCode(), "private room must have a roomCode");
        assertEquals(GameStatus.WAITING, privateRoom.status());

        // Player 2 calls quickMatch — should NOT consume the private room
        GameStateView result = matchmakingService.quickMatch(
                new QuickMatchRequest(2L, p2Deck.getId()));

        // The private room must still be WAITING and untouched
        GameEntity privateReloaded = gameRepository.findByGameId(privateRoom.gameId()).orElseThrow();
        assertEquals(GameStatus.WAITING, privateReloaded.getStatus(),
                "private room must remain WAITING after quickMatch");

        // Player 2 must be in a DIFFERENT game
        assertNotEquals(privateRoom.gameId(), result.getGameId(),
                "quickMatch must not place player 2 into the private room");

        // Player 2's game is WAITING (they created a new public room)
        assertEquals(GameStatus.WAITING, result.getStatus());

        // Player 2 can still join the private room by code (seed only has players 1 and 2)
        GameStateView joined = gameSessionService.joinGameByCode(
                new JoinByCodeRequest(privateRoom.roomCode(), 2L, p2Deck.getId()));
        assertNotNull(joined, "invited player must be able to join by code");
    }

    // -------------------- T9: two public quickMatch calls pair the same game --------------------

    @Test
    @Transactional
    void quickMatch_pairsTwoPublicPlayers() {
        when(cardCertificationService.uncertifiedCardIds(anyCollection())).thenReturn(List.of());

        DeckEntity p1Deck = buildDeck(1L, "P1 Public Deck");
        DeckEntity p2Deck = buildDeck(2L, "P2 Joiner Deck");

        // Player 1 creates a public game (isPrivate=false → roomCode == null)
        GameSummaryResponse publicRoom = gameSessionService.createGame(
                new CreateGameRequest(1L, p1Deck.getId(), false));

        assertNull(publicRoom.roomCode(), "public game must have null roomCode");
        assertEquals(GameStatus.WAITING, publicRoom.status());

        // Player 2 quickMatch — must join player 1's game
        GameStateView result = matchmakingService.quickMatch(
                new QuickMatchRequest(2L, p2Deck.getId()));

        // Both players are in the same game and it is no longer WAITING
        assertEquals(publicRoom.gameId(), result.getGameId(),
                "quickMatch must pair player 2 with the existing public waiting room");
        assertNotEquals(GameStatus.WAITING, result.getStatus(),
                "game must advance beyond WAITING once both players joined");
    }
}
