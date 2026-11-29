package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;

public interface ActionCommand {
    GameState execute(PlayerAction action, GameState state, ActionContext ctx);
}
