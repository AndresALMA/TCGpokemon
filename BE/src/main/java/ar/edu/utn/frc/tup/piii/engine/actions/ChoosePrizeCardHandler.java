package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.events.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

class ChoosePrizeCardHandler implements PendingDecisionHandler {

    @Override
    public boolean requiresOptionValidation() {
        return false;
    }

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState winner = ctx.support().getPlayer(state, action.playerId());
        List<String> ids = action.selectedIds() != null && !action.selectedIds().isEmpty()
                ? action.selectedIds()
                : List.of(action.selectedCardId());

        int required = pending.getMinSelections() != null ? pending.getMinSelections() : 1;
        if (ids.size() != required) {
            throw new RuleViolationException(
                    "Must select exactly " + required + " prize card(s); got " + ids.size());
        }

        List<String> options = pending.getRevealedOptions();
        Set<String> seen = new HashSet<>();
        List<Integer> indices = new ArrayList<>();
        for (String id : ids) {
            if (!options.contains(id)) throw new RuleViolationException("Prize token not in offered options: " + id);
            if (!seen.add(id)) throw new RuleViolationException("Duplicate prize selection: " + id);
            if (!id.startsWith("PRIZE_")) throw new RuleViolationException("Invalid prize token format: " + id);
            int idx = Integer.parseInt(id.substring("PRIZE_".length()));
            if (idx < 0 || idx >= winner.getPrizeCards().size()) {
                throw new RuleViolationException("Prize index out of range: " + idx);
            }
            indices.add(idx);
        }

        indices.sort(Comparator.reverseOrder());
        List<Card> taken = new ArrayList<>();
        for (int idx : indices) taken.add(0, winner.getPrizeCards().remove(idx));
        winner.getHand().addAll(taken);

        String gameId = state.getGameId();
        int turnNow = state.getTurn();
        for (Card card : taken) {
            pub.publish(new PrizeTakenEvent(gameId, winner.getPlayerId(), turnNow,
                    Instant.now(), 1, winner.getPrizeCards().size()));
        }

        String context = pending.getContext() != null ? pending.getContext() : "";
        Map<String, String> ctxMap = EngineSupport.parseContext(context);
        String loserId = ctxMap.get("loser");
        String dualKoNextLoser = ctxMap.get("dualko_next_loser");
        String dualKoNextPrizesStr = ctxMap.get("dualko_next_prizes");

        state.setPendingDecision(null);

        if (dualKoNextLoser != null) {
            int nextPrizes = 1;
            if (dualKoNextPrizesStr != null) {
                try { nextPrizes = Integer.parseInt(dualKoNextPrizesStr); } catch (NumberFormatException ignored) {}
            }
            GameState.PlayerState secondWinner = ctx.support().getPlayer(state,
                    ctx.support().opponentOf(state, dualKoNextLoser));
            if (!secondWinner.getPrizeCards().isEmpty()) {
                ctx.knockoutResolver().requestPrizeSelection(state, secondWinner, nextPrizes, dualKoNextLoser);
            } else {
                ctx.knockoutResolver().resolveSimultaneousPromotion(state,
                        loserId != null ? loserId : dualKoNextLoser, dualKoNextLoser, pub);
            }
            return state;
        }

        if (loserId != null) {
            GameState.PlayerState loser = ctx.support().getPlayer(state, loserId);
            if (loser.getActivePokemon() == null) {
                GameState.PlayerState other = ctx.support().getPlayer(state,
                        ctx.support().opponentOf(state, loserId));
                if (other.getActivePokemon() == null) {
                    ctx.knockoutResolver().resolveSimultaneousPromotion(state, loserId, other.getPlayerId(), pub);
                } else {
                    ctx.knockoutResolver().promoteOrAsk(state, loser, pub);
                }
            } else {
                ctx.knockoutResolver().checkVictoryFinal(state, pub);
                if (!state.isGameOver() && state.getPendingDecision() == null) {
                    if (state.getTurnPhase() == TurnPhase.BETWEEN_TURNS) {
                        ctx.turnManager().completeEndTurn(state, pub);
                    } else {
                        ctx.turnManager().endTurn(state, pub);
                    }
                }
            }
        } else {
            ctx.knockoutResolver().checkVictoryFinal(state, pub);
        }
        return state;
    }
}
