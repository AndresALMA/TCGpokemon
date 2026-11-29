package ar.edu.utn.frc.tup.piii.engine.actions.commands;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.ActionContext;
import ar.edu.utn.frc.tup.piii.engine.actions.DrawAction;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidTurnException;

public class DrawCommand implements ActionCommand {

    @Override
    public GameState execute(PlayerAction action, GameState state, ActionContext ctx) {
        DrawAction a = (DrawAction) action;
        if (!state.getTurnPhase().toState().allowsDraw()) {
            throw new InvalidTurnException("DrawAction only valid during DRAW phase");
        }
        ctx.turnManager().startTurn(state, ctx.publisher());
        return state;
    }
}
