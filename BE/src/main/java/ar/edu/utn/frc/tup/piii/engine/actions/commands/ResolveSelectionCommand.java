package ar.edu.utn.frc.tup.piii.engine.actions.commands;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.ActionContext;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.actions.ResolveSelectionAction;
import ar.edu.utn.frc.tup.piii.engine.actions.SelectionResolver;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;

public class ResolveSelectionCommand implements ActionCommand {

    @Override
    public GameState execute(PlayerAction action, GameState state, ActionContext ctx) {
        ResolveSelectionAction a = (ResolveSelectionAction) action;
        return new SelectionResolver(ctx).resolve(a, state);
    }
}
