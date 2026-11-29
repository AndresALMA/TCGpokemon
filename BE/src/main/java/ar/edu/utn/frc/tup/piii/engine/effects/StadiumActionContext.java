package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;

/**
 * G31: context for a player-activated Stadium effect (e.g. sv3pt5-157 Cycling Road:
 * "Once during each player's turn, that player may discard a Basic Energy card from
 * their hand in order to draw a card.").
 *
 * @param selectedCardId optional id of the hand card chosen to pay the Stadium's cost;
 *                       null lets the strategy auto-pick the first qualifying card.
 */
public record StadiumActionContext(
        GameState state,
        String playerId,
        String selectedCardId,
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
