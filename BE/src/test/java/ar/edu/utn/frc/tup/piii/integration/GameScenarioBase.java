package ar.edu.utn.frc.tup.piii.integration;

import ar.edu.utn.frc.tup.piii.dtos.requests.ActionRequest;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;

import java.util.List;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.services.GameCommandService;
import ar.edu.utn.frc.tup.piii.services.support.GameStateSerializer;
import ar.edu.utn.frc.tup.piii.support.AbstractPostgresIntegrationTest;
import ar.edu.utn.frc.tup.piii.websocket.GameStateBroadcaster;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Abstract base for E2E game scenario integration tests.
 *
 * <p>Provides a real Spring context backed by a Testcontainers PostgreSQL instance with all
 * Flyway migrations applied. Subclasses build a {@link GameState}, persist it via
 * {@link #persistGame(GameState)}, apply actions via {@link #applyAction(String, ActionRequest)},
 * and assert on the resulting deserialized state.
 *
 * <p>Skipped automatically when Docker is not running (inherited from
 * {@link AbstractPostgresIntegrationTest}).
 */
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=true",
        "pokemon.tcg.sync.enabled=false",
        "game.scenario.integration=true"
})
public abstract class GameScenarioBase extends AbstractPostgresIntegrationTest {

    @Autowired
    protected GameCommandService gameCommandService;

    @Autowired
    protected GameRepository gameRepository;

    @Autowired
    protected GameStateSerializer serializer;

    /** Mocked so WebSocket STOMP dependency is satisfied without a real broker. */
    @MockitoBean
    protected GameStateBroadcaster broadcaster;

    /**
     * Persists a {@link GameState} snapshot to the database so that
     * {@link GameCommandService#applyAction} can load it by game ID.
     *
     * @return the game ID
     */
    protected String persistGame(GameState state) {
        GameEntity entity = new GameEntity();
        entity.setGameId(state.getGameId());
        entity.setStatus(state.getStatus());
        entity.setRngSeed(state.getRngSeed());
        entity.setStateSnapshot(serializer.serialize(state));
        gameRepository.save(entity);
        return state.getGameId();
    }

    /**
     * Builds a RESOLVE_SELECTION action for prize card selection (CHOOSE_PRIZE_CARD).
     * Call this after any attack action that causes a KO to resolve the async prize decision.
     */
    protected ActionRequest resolvePrizeSelection(String playerId, String... prizeTokens) {
        return new ActionRequest("RESOLVE_SELECTION", playerId,
                null, null, null, null, null, null, null, null, null, null, null,
                null, null, List.of(prizeTokens), null, null, null);
    }

    /**
     * Applies an {@link ActionRequest} to the given game and returns the resulting
     * deserialized {@link GameState} as stored in the database.
     */
    protected GameState applyAction(String gameId, ActionRequest request) {
        gameCommandService.applyAction(gameId, request);
        GameEntity saved = gameRepository.findByGameId(gameId)
                .orElseThrow(() -> new IllegalStateException("Game not found: " + gameId));
        return serializer.deserialize(saved.getStateSnapshot());
    }
}
