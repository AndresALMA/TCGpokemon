package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;

import java.util.HashSet;

/** Handles PEEK_PRIZE, REVEAL_PRIZE, and SWAP_PRIZE decisions. */
class PrizeVisibilityHandler implements PendingDecisionHandler {

    @Override
    public boolean requiresOptionValidation() {
        return false;
    }

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState player = ctx.support().getPlayer(state, action.playerId());
        String selected = action.selectedCardId();

        if (selected == null || !selected.startsWith("PRIZE_")) {
            throw new RuleViolationException("Prize visibility resolution requires a PRIZE_i token");
        }
        int prizeIdx = Integer.parseInt(selected.substring("PRIZE_".length()));
        if (prizeIdx < 0 || prizeIdx >= player.getPrizeCards().size()) {
            throw new RuleViolationException("Prize index out of range: " + prizeIdx);
        }

        switch (pending.getType()) {
            case "PEEK_PRIZE" -> state.getPeekedPrizeIndices()
                    .computeIfAbsent(player.getPlayerId(), k -> new HashSet<>())
                    .add(prizeIdx);
            case "REVEAL_PRIZE" -> state.getRevealedPrizeIndices().add(prizeIdx);
            case "SWAP_PRIZE" -> {
                String context = pending.getContext() != null ? pending.getContext() : "";
                String handCardId = context.startsWith("hand=") ? context.substring("hand=".length()) : null;
                if (handCardId == null) {
                    throw new RuleViolationException("SWAP_PRIZE requires context 'hand=<cardId>'");
                }
                Card handCard = player.getHand().stream()
                        .filter(c -> handCardId.equals(c.getId()))
                        .findFirst()
                        .orElseThrow(() -> new RuleViolationException(
                                "Hand card not found for swap: " + handCardId));
                player.getHand().remove(handCard);
                Card prizeCard = player.getPrizeCards().set(prizeIdx, handCard);
                player.getHand().add(prizeCard);
            }
        }
        state.setPendingDecision(null);
        return state;
    }
}
