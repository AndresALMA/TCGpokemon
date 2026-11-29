package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;

public record TrainerContext(
        GameState state,
        TrainerCard card,
        String playerId,
        CoinFlipper coinFlipper,
        /** Bench slot index chosen by the player (-1 or null = active Pokémon). */
        Integer targetBenchIndex,
        /** Hand card indices to discard as upfront cost (e.g. Ultra Ball needs 2). Null if unused. */
        java.util.List<Integer> discardIndices
) {
    public TrainerContext(GameState state, TrainerCard card, String playerId, CoinFlipper coinFlipper) {
        this(state, card, playerId, coinFlipper, null, null);
    }

    public TrainerContext(GameState state, TrainerCard card, String playerId,
                          CoinFlipper coinFlipper, Integer targetBenchIndex) {
        this(state, card, playerId, coinFlipper, targetBenchIndex, null);
    }

    public GameState.PlayerState currentPlayer() {
        return state.getPlayer1().getPlayerId().equals(playerId)
                ? state.getPlayer1()
                : state.getPlayer2();
    }

    public GameState.PlayerState opponentPlayer() {
        return state.getPlayer1().getPlayerId().equals(playerId)
                ? state.getPlayer2()
                : state.getPlayer1();
    }

    public PokemonInPlay targetOwnPokemon() {
        GameState.PlayerState player = currentPlayer();
        if (targetBenchIndex == null || targetBenchIndex < 0) {
            PokemonInPlay active = player.getActivePokemon();
            if (active == null) {
                throw new RuleViolationException("No active Pokemon target");
            }
            return active;
        }
        if (targetBenchIndex >= player.getBench().size()) {
            throw new RuleViolationException("Invalid own bench target index: " + targetBenchIndex);
        }
        return player.getBench().get(targetBenchIndex);
    }
}
