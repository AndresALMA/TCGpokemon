package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;

import java.util.ArrayList;
import java.util.List;

class ReorderTopDeckHandler implements PendingDecisionHandler {

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState player = ctx.support().getPlayer(state, action.playerId());
        int remaining = ctx.support().remainingFromContext(pending.getContext());
        int windowStart = ctx.support().reorderWindowFromContext(pending.getContext()) - remaining;
        int windowEnd = windowStart + remaining;

        int foundIdx = -1;
        for (int i = windowStart; i < windowEnd && i < player.getDeck().size(); i++) {
            if (action.selectedCardId().equals(player.getDeck().get(i).getId())) {
                foundIdx = i;
                break;
            }
        }
        if (foundIdx < 0) {
            throw new RuleViolationException(
                    "Card not found among the revealed top cards: " + action.selectedCardId());
        }

        Card chosen = player.getDeck().remove(foundIdx);
        player.getDeck().add(windowStart, chosen);

        List<String> next = new ArrayList<>(pending.getRevealedOptions());
        next.remove(action.selectedCardId());

        if (remaining - 1 > 1) {
            state.setPendingDecision(new PendingDecision("REORDER_TOP_DECK", action.playerId(), next,
                    "remaining=" + (remaining - 1)
                            + ";window=" + ctx.support().reorderWindowFromContext(pending.getContext())));
            return state;
        }

        return ctx.support().clearDecisionAndPublish(state, action, pub);
    }
}
