package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;

class OpponentTopRevealHandler implements PendingDecisionHandler {

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState opp = ctx.support().getPlayer(state,
                ctx.support().opponentIdOf(state, action.playerId()));
        if ("SHUFFLE".equals(action.selectedCardId())) {
            ctx.support().shuffleDeck(state, opp);
        } else if (!"KEEP".equals(action.selectedCardId())) {
            throw new RuleViolationException("Mine resolution must be KEEP or SHUFFLE");
        }
        return ctx.support().clearDecisionAndPublish(state, action, pub);
    }
}
