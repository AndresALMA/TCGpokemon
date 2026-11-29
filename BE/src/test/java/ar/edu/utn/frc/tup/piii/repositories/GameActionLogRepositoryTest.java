package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.entities.GameActionLogEntity;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class GameActionLogRepositoryTest extends AbstractRepositoryTest {

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private GameActionLogRepository logRepository;

    private GameEntity game;

    @BeforeEach
    void setUp() {
        GameEntity g = new GameEntity();
        g.setGameId("game-log-test-001");
        g.setStatus(GameStatus.ACTIVE);
        game = gameRepository.save(g);

        logRepository.save(buildLog(game, 1, "PLAY_CARD"));
        logRepository.save(buildLog(game, 2, "ATTACK"));
        logRepository.save(buildLog(game, 3, "END_TURN"));
    }

    private GameActionLogEntity buildLog(GameEntity g, int sequence, String actionType) {
        GameActionLogEntity log = new GameActionLogEntity();
        log.setGame(g);
        log.setSequence(sequence);
        log.setActionType(actionType);
        log.setPlayerId(1L);
        return log;
    }

    // ── findByGame_GameIdOrderBySequenceAsc ───────────────────────────────────

    @Test
    @DisplayName("findByGame_GameIdOrderBySequenceAsc - devuelve todos los logs en orden ascendente")
    void findByGameId_returnsLogsOrderedBySequenceAsc() {
        List<GameActionLogEntity> logs =
                logRepository.findByGame_GameIdOrderBySequenceAsc("game-log-test-001");

        assertEquals(3, logs.size());
        assertEquals(1, logs.get(0).getSequence());
        assertEquals(2, logs.get(1).getSequence());
        assertEquals(3, logs.get(2).getSequence());
    }

    @Test
    @DisplayName("findByGame_GameIdOrderBySequenceAsc - gameId inexistente - devuelve lista vacía")
    void findByGameId_unknownGame_returnsEmptyList() {
        List<GameActionLogEntity> logs =
                logRepository.findByGame_GameIdOrderBySequenceAsc("no-such-game");

        assertTrue(logs.isEmpty());
    }

    // ── findByGame_GameIdAndSequenceGreaterThan (cursor pagination) ───────────

    @Test
    @DisplayName("cursor pagination - devuelve solo logs posteriores al cursor")
    void cursorPagination_returnsLogsAfterCursor() {
        List<GameActionLogEntity> logs =
                logRepository.findByGame_GameIdAndSequenceGreaterThanOrderBySequenceAsc(
                        "game-log-test-001", 1);

        assertEquals(2, logs.size());
        assertEquals(2, logs.get(0).getSequence());
        assertEquals(3, logs.get(1).getSequence());
    }

    @Test
    @DisplayName("cursor pagination - cursor apunta al último log - devuelve lista vacía")
    void cursorPagination_cursorAtLastSequence_returnsEmptyList() {
        List<GameActionLogEntity> logs =
                logRepository.findByGame_GameIdAndSequenceGreaterThanOrderBySequenceAsc(
                        "game-log-test-001", 3);

        assertTrue(logs.isEmpty());
    }

    @Test
    @DisplayName("cursor pagination - cursor 0 - devuelve todos los logs")
    void cursorPagination_cursorAtZero_returnsAllLogs() {
        List<GameActionLogEntity> logs =
                logRepository.findByGame_GameIdAndSequenceGreaterThanOrderBySequenceAsc(
                        "game-log-test-001", 0);

        assertEquals(3, logs.size());
    }

    // ── findTopByGame_GameIdOrderBySequenceDesc ───────────────────────────────

    @Test
    @DisplayName("findTopByGame_GameIdOrderBySequenceDesc - devuelve la última acción registrada")
    void findTop_returnsLastSequenceEntry() {
        Optional<GameActionLogEntity> last =
                logRepository.findTopByGame_GameIdOrderBySequenceDesc("game-log-test-001");

        assertTrue(last.isPresent());
        assertEquals(3, last.get().getSequence());
        assertEquals("END_TURN", last.get().getActionType());
    }

    @Test
    @DisplayName("findTopByGame_GameIdOrderBySequenceDesc - game sin logs - devuelve Optional vacío")
    void findTop_gameWithNoLogs_returnsEmpty() {
        GameEntity emptyGame = new GameEntity();
        emptyGame.setGameId("game-log-empty-002");
        emptyGame.setStatus(GameStatus.WAITING);
        gameRepository.save(emptyGame);

        Optional<GameActionLogEntity> last =
                logRepository.findTopByGame_GameIdOrderBySequenceDesc("game-log-empty-002");

        assertFalse(last.isPresent());
    }
}
