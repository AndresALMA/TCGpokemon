package ar.edu.utn.frc.tup.piii.engine.setup;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class CoinFlipperTest {

    private final CoinFlipper flipper = new CoinFlipper();

    @Test
    void flip_incrementsRngSeed() {
        GameState state = stateWithSeed(10L);

        flipper.flip(state);

        assertNotNull(state.getRngSeed());
        assertEquals(11L, state.getRngSeed(),
                "After a flip the seed must be incremented by exactly 1");
    }

    @Test
    void flip_deterministic_sameSeedSameResult() {
        GameState first = stateWithSeed(7L);
        GameState second = stateWithSeed(7L);

        boolean firstResult = flipper.flip(first);
        boolean secondResult = flipper.flip(second);

        assertEquals(firstResult, secondResult,
                "Two GameStates initialised with the same seed must yield the same flip result");
    }

    @Test
    void flip_consumesSeedSequentially() {
        GameState state = stateWithSeed(0L);

        flipper.flip(state);
        long seedAfterFirstFlip = state.getRngSeed();

        flipper.flip(state);
        long seedAfterSecondFlip = state.getRngSeed();

        assertEquals(1L, seedAfterFirstFlip,
                "First flip must advance the seed from 0 to 1");
        assertEquals(2L, seedAfterSecondFlip,
                "Second flip must advance the seed from 1 to 2 (sequential consumption)");
    }

    private GameState stateWithSeed(long seed) {
        GameState state = new GameState();
        state.setGameId("game");
        state.setTurn(1);
        state.setRngSeed(seed);
        return state;
    }
}
