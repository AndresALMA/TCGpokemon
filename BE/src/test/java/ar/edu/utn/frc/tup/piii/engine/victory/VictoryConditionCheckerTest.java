package ar.edu.utn.frc.tup.piii.engine.victory;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VictoryConditionCheckerTest {

    private final VictoryConditionChecker checker = new VictoryConditionChecker();

    @Test
    void suddenDeath_triggeredWhenBothWinSimultaneously() {
        GameState state = state();
        state.getPlayer1().getPrizeCards().clear();
        state.getPlayer2().getPrizeCards().clear();

        assertEquals(VictoryResult.SUDDEN_DEATH, checker.check(state).orElseThrow());
    }

    @Test
    void prizesEmpty_player1Wins() {
        GameState state = state();
        state.getPlayer1().getPrizeCards().clear();
        assertEquals(VictoryResult.PLAYER1_WINS, checker.check(state).orElseThrow());
    }

    @Test
    void noPokemon_player2Loses() {
        GameState state = state();
        state.getPlayer2().setActivePokemon(null);
        assertEquals(VictoryResult.PLAYER1_WINS, checker.check(state).orElseThrow());
    }

    @Test
    void normalState_noWinner() {
        assertTrue(checker.check(state()).isEmpty());
    }

    private GameState state() {
        GameState state = new GameState();
        state.setStatus(ar.edu.utn.frc.tup.piii.engine.enums.GameStatus.ACTIVE);
        state.setPlayer1(player("p1"));
        state.setPlayer2(player("p2"));
        return state;
    }

    private GameState.PlayerState player(String id) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(id);
        player.setPrizeCards(new ArrayList<>(List.of(new PokemonCard())));
        player.setBench(new ArrayList<>());
        PokemonInPlay active = new PokemonInPlay();
        active.setCard(new PokemonCard());
        player.setActivePokemon(active);
        return player;
    }
}
