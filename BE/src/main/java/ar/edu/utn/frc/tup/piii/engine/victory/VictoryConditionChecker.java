package ar.edu.utn.frc.tup.piii.engine.victory;

import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;

import java.util.Optional;

public class VictoryConditionChecker {

    public Optional<VictoryResult> check(GameState state) {
        if (state.getStatus() != GameStatus.ACTIVE) {
            return Optional.empty();
        }
        boolean p1Wins = state.getPlayer1().getPrizeCards().isEmpty()
                || hasNoPokemonInField(state.getPlayer2());
        boolean p2Wins = state.getPlayer2().getPrizeCards().isEmpty()
                || hasNoPokemonInField(state.getPlayer1());

        if (p1Wins && p2Wins) {
            return Optional.of(VictoryResult.SUDDEN_DEATH);
        }
        if (p1Wins) {
            return Optional.of(VictoryResult.PLAYER1_WINS);
        }
        if (p2Wins) {
            return Optional.of(VictoryResult.PLAYER2_WINS);
        }
        return Optional.empty();
    }

    private boolean hasNoPokemonInField(GameState.PlayerState player) {
        return player.getActivePokemon() == null && (player.getBench() == null || player.getBench().isEmpty());
    }
}
