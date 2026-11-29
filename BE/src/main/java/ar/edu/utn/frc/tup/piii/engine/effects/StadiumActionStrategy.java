package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;

/**
 * G31: a Stadium effect that a player actively triggers during their own turn
 * (as opposed to passive Stadium rules read inline, e.g. Shadow Circle).
 * Once-per-player-per-turn gating lives on PlayerState.usedStadiumActionThisTurn,
 * reset by TurnManager at the end of that player's turn.
 */
public interface StadiumActionStrategy {

    /** Returns false if the Stadium effect cannot be used right now (already used, cost unpayable, ...). */
    default boolean canUse(GameState state, GameState.PlayerState player) {
        return !player.isUsedStadiumActionThisTurn();
    }

    void apply(StadiumActionContext ctx);
}
