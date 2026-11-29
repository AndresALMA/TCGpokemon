package ar.edu.utn.frc.tup.piii.engine.setup;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;

import java.util.Random;

public class CoinFlipper {

    public boolean flip(GameState state) {
        // Q-9: if the current player's flips are forced tails, always return false (tails).
        if (state.getCurrentPlayerId() != null) {
            GameState.PlayerState current = state.getCurrentPlayerId().equals(
                    state.getPlayer1() != null ? state.getPlayer1().getPlayerId() : null)
                    ? state.getPlayer1()
                    : state.getPlayer2();
            if (current != null && current.isCoinFlipsAreForcedTails()) {
                // Still advance seed so subsequent real flips aren't affected by skipped slots.
                if (state.getRngSeed() == null) {
                    state.setRngSeed(new java.security.SecureRandom().nextLong());
                }
                state.setRngSeed(state.getRngSeed() + 1);
                return false;
            }
        }
        if (state.getRngSeed() == null) {
            state.setRngSeed(new java.security.SecureRandom().nextLong());
        }
        long seed = state.getRngSeed();
        state.setRngSeed(seed + 1);
        // Murmur3 finalizer: consecutive integer seeds produce uniform bit distribution.
        // new Random(seed).nextBoolean() is severely biased for sequential seeds because
        // it only examines bit 47 of the first LCG step — identical for thousands of
        // consecutive inputs.
        long h = seed;
        h ^= (h >>> 33);
        h *= 0xff51afd7ed558ccdL;
        h ^= (h >>> 33);
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= (h >>> 33);
        return (h & 1L) != 0;
    }
}
