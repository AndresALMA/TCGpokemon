package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TrainerContextTest {

    @Test
    void currentAndOpponentPlayer_resolveForSecondPlayer() {
        GameState state = state();
        TrainerContext ctx = new TrainerContext(state, new TrainerCard(), "p2", new CoinFlipper());

        assertSame(state.getPlayer2(), ctx.currentPlayer());
        assertSame(state.getPlayer1(), ctx.opponentPlayer());
    }

    @Test
    void targetOwnPokemon_withoutActivePokemon_throwsRuleViolation() {
        GameState state = state();
        state.getPlayer1().setActivePokemon(null);
        TrainerContext ctx = new TrainerContext(state, new TrainerCard(), "p1", new CoinFlipper());

        assertThrows(RuleViolationException.class, ctx::targetOwnPokemon);
    }

    private GameState state() {
        GameState state = new GameState();
        state.setPlayer1(player("p1"));
        state.setPlayer2(player("p2"));
        return state;
    }

    private GameState.PlayerState player(String playerId) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(playerId);
        player.setBench(new ArrayList<>());
        player.setActivePokemon(active(playerId));
        return player;
    }

    private PokemonInPlay active(String playerId) {
        PokemonCard card = new PokemonCard();
        card.setId(playerId + "-active");
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        return pip;
    }
}
