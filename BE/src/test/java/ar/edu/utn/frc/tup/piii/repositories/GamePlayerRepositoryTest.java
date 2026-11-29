package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.entities.GamePlayerEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GamePlayerRepositoryTest extends AbstractRepositoryTest {

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private GamePlayerRepository gamePlayerRepository;

    private GameEntity game;

    @BeforeEach
    void setUp() {
        GameEntity g = new GameEntity();
        g.setGameId("gp-test-game-001");
        g.setStatus(GameStatus.ACTIVE);
        game = gameRepository.save(g);

        // Seat 2 guardado primero para validar el orden ascendente de seat
        gamePlayerRepository.save(buildGamePlayer(game, 200L, (short) 2, false));
        gamePlayerRepository.save(buildGamePlayer(game, 100L, (short) 1, true));
    }

    private GamePlayerEntity buildGamePlayer(GameEntity g, Long playerId, short seat, boolean isFirstPlayer) {
        GamePlayerEntity gp = new GamePlayerEntity();
        gp.setGame(g);
        gp.setPlayerId(playerId);
        gp.setSeat(seat);
        gp.setFirstPlayer(isFirstPlayer);
        gp.setDeckId(null);
        return gp;
    }

    // ── findByGame_GameIdOrderBySeatAsc ───────────────────────────────────────

    @Test
    @DisplayName("findByGame_GameIdOrderBySeatAsc - devuelve jugadores ordenados por seat")
    void findByGameId_returnsPlayersOrderedBySeat() {
        List<GamePlayerEntity> players =
                gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("gp-test-game-001");

        assertEquals(2, players.size());
        assertEquals((short) 1, players.get(0).getSeat());
        assertEquals(100L, players.get(0).getPlayerId());
        assertEquals((short) 2, players.get(1).getSeat());
        assertEquals(200L, players.get(1).getPlayerId());
    }

    @Test
    @DisplayName("findByGame_GameIdOrderBySeatAsc - gameId inexistente - devuelve lista vacía")
    void findByGameId_unknownGame_returnsEmptyList() {
        List<GamePlayerEntity> players =
                gamePlayerRepository.findByGame_GameIdOrderBySeatAsc("no-such-game");

        assertTrue(players.isEmpty());
    }

    // ── findByGame_GameIdIn ───────────────────────────────────────────────────

    @Test
    @DisplayName("findByGame_GameIdIn - filtra por múltiples gameIds")
    void findByGameIdIn_multiplGames_returnsMatchingEntries() {
        GameEntity game2 = new GameEntity();
        game2.setGameId("gp-test-game-002");
        game2.setStatus(GameStatus.WAITING);
        gameRepository.save(game2);
        gamePlayerRepository.save(buildGamePlayer(game2, 300L, (short) 1, true));

        List<GamePlayerEntity> result = gamePlayerRepository.findByGame_GameIdIn(
                List.of("gp-test-game-001", "gp-test-game-002"));

        assertEquals(3, result.size());
    }

    @Test
    @DisplayName("findByGame_GameIdIn - lista vacía - no devuelve resultados")
    void findByGameIdIn_emptyList_returnsNoResults() {
        List<GamePlayerEntity> result = gamePlayerRepository.findByGame_GameIdIn(List.of());
        assertTrue(result.isEmpty());
    }

    // ── findByPlayerIdOrderByGame_UpdatedAtDesc ───────────────────────────────

    @Test
    @DisplayName("findByPlayerIdOrderByGame_UpdatedAtDesc - devuelve las partidas de un jugador")
    void findByPlayerId_returnsPlayerHistory() {
        List<GamePlayerEntity> result =
                gamePlayerRepository.findByPlayerIdOrderByGame_UpdatedAtDesc(100L);

        assertEquals(1, result.size());
        assertEquals(100L, result.get(0).getPlayerId());
    }

    @Test
    @DisplayName("findByPlayerIdOrderByGame_UpdatedAtDesc - jugador sin partidas - devuelve lista vacía")
    void findByPlayerId_playerWithNoGames_returnsEmptyList() {
        List<GamePlayerEntity> result =
                gamePlayerRepository.findByPlayerIdOrderByGame_UpdatedAtDesc(999L);

        assertTrue(result.isEmpty());
    }

    // ── existsByGame_GameIdAndPlayerId ────────────────────────────────────────

    @Test
    @DisplayName("existsByGame_GameIdAndPlayerId - jugador en la partida - devuelve true")
    void existsByGameAndPlayer_participantExists_returnsTrue() {
        assertTrue(gamePlayerRepository.existsByGame_GameIdAndPlayerId("gp-test-game-001", 100L));
    }

    @Test
    @DisplayName("existsByGame_GameIdAndPlayerId - jugador NO en la partida - devuelve false")
    void existsByGameAndPlayer_nonParticipant_returnsFalse() {
        assertFalse(gamePlayerRepository.existsByGame_GameIdAndPlayerId("gp-test-game-001", 999L));
    }

    @Test
    @DisplayName("existsByGame_GameIdAndPlayerId - gameId incorrecto - devuelve false aunque el jugador exista")
    void existsByGameAndPlayer_wrongGameId_returnsFalse() {
        assertFalse(gamePlayerRepository.existsByGame_GameIdAndPlayerId("wrong-game", 100L));
    }
}
