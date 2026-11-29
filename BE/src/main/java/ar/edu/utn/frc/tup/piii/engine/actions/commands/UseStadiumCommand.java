package ar.edu.utn.frc.tup.piii.engine.actions.commands;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.ActionContext;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.actions.UseStadiumAction;
import ar.edu.utn.frc.tup.piii.engine.effects.StadiumActionContext;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidTurnException;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;

public class UseStadiumCommand implements ActionCommand {

    @Override
    public GameState execute(PlayerAction action, GameState state, ActionContext ctx) {
        UseStadiumAction a = (UseStadiumAction) action;
        if (!state.getTurnPhase().toState().allowsMainActions()) {
            throw new InvalidTurnException("Stadium effects can only be used during the MAIN phase");
        }
        if (!state.getCurrentPlayerId().equals(a.playerId())) {
            throw new RuleViolationException("Only the current player may use the Stadium effect");
        }
        TrainerCard stadium = state.getStadium();
        if (stadium == null) {
            throw new RuleViolationException("No Stadium in play");
        }
        var strategy = ctx.effectRegistry().forStadiumAction(stadium.getId())
                .orElseThrow(() -> new RuleViolationException(
                        "This Stadium has no player-activated effect: " + stadium.getId()));
        GameState.PlayerState player = ctx.support().getPlayer(state, a.playerId());
        if (!strategy.canUse(state, player)) {
            throw new RuleViolationException("Stadium effect cannot be used right now");
        }
        strategy.apply(new StadiumActionContext(state, a.playerId(), a.selectedCardId(), ctx.publisher()));
        player.setUsedStadiumActionThisTurn(true);
        return state;
    }
}
