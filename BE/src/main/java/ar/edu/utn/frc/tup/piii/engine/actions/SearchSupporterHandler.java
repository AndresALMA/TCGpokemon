package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.events.CardPlayedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

class SearchSupporterHandler implements PendingDecisionHandler {

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState player = ctx.support().getPlayer(state, action.playerId());

        if ("DONE".equals(action.selectedCardId())) {
            ctx.support().shuffleDeck(state, player);
            return ctx.support().clearDecisionAndPublish(state, action, pub);
        }

        Card found = player.getDeck().stream()
                .filter(c -> action.selectedCardId().equals(c.getId()))
                .findFirst()
                .orElseThrow(() -> new RuleViolationException(
                        "Card not found in deck: " + action.selectedCardId()));
        player.getDeck().remove(found);
        player.getHand().add(found);

        int remaining = ctx.support().remainingFromContext(pending.getContext()) - 1;
        List<String> next = player.getDeck().stream()
                .filter(c -> c instanceof TrainerCard tc && tc.getTrainerType() == TrainerType.SUPPORTER)
                .map(Card::getId)
                .collect(Collectors.toCollection(ArrayList::new));

        if (remaining > 0 && !next.isEmpty()) {
            next.add("DONE");
            state.setPendingDecision(new PendingDecision(
                    "SEARCH_SUPPORTER", action.playerId(), next, "remaining=" + remaining));
            pub.publish(new CardPlayedEvent(state.getGameId(), action.playerId(), state.getTurn(),
                    Instant.now(), action.selectedCardId(), action.selectedCardId()));
            return state;
        }

        ctx.support().shuffleDeck(state, player);
        return ctx.support().clearDecisionAndPublish(state, action, pub);
    }
}
