package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;

public record AbilityContext(
        GameState state,
        String playerId,
        PokemonInPlay source,
        /** Bench slot index chosen by the player (-1 or null = active Pokémon). */
        Integer targetBenchIndex,
        /** Second bench slot index for abilities that need two targets (e.g. Sinister Hand). Null if unused. */
        Integer secondTargetBenchIndex,
        CoinFlipper coinFlipper,
        GameEventPublisher pub
) {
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
}
