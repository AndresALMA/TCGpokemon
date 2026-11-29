package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;

class GrabberToBottomHandler implements PendingDecisionHandler {

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState opp = ctx.support().getPlayer(state,
                ctx.support().opponentOf(state, action.playerId()));
        Card found = opp.getHand().stream()
                .filter(c -> action.selectedCardId().equals(c.getId()))
                .findFirst()
                .orElseThrow(() -> new RuleViolationException(
                        "Card not found in opponent's hand: " + action.selectedCardId()));
        opp.getHand().remove(found);
        opp.getDeck().add(found);
        return ctx.support().clearDecisionAndPublish(state, action, pub);
    }
}
