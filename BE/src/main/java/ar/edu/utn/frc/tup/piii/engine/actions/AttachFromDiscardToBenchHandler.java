package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;

import java.util.ArrayList;
import java.util.List;

class AttachFromDiscardToBenchHandler implements PendingDecisionHandler {

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState player = ctx.support().getPlayer(state, action.playerId());
        String contextStr = pending.getContext() != null ? pending.getContext() : "";
        int remaining = ctx.support().remainingFromContext(contextStr);

        if (contextStr.contains("phase=TARGET")) {
            String energyId = contextStr.substring(contextStr.indexOf("energy=") + "energy=".length());
            Card energy = player.getDiscardPile().stream()
                    .filter(c -> energyId.equals(c.getId()))
                    .findFirst()
                    .orElseThrow(() -> new RuleViolationException(
                            "Energy no longer in discard: " + energyId));
            if (!action.selectedCardId().startsWith("BENCH_")) {
                throw new RuleViolationException("Seafaring target must be a Benched Pokémon");
            }
            int benchIdx = Integer.parseInt(action.selectedCardId().substring("BENCH_".length()));
            if (benchIdx < 0 || benchIdx >= player.getBench().size()) {
                throw new RuleViolationException("Invalid bench index: " + benchIdx);
            }
            player.getDiscardPile().remove(energy);
            player.getBench().get(benchIdx).getAttachedEnergies().add(energy);

            int nextRemaining = remaining - 1;
            List<String> nextEnergies = ctx.support().waterEnergyIdsInDiscard(player);
            if (nextRemaining > 0 && !nextEnergies.isEmpty() && !player.getBench().isEmpty()) {
                state.setPendingDecision(new PendingDecision("ATTACH_FROM_DISCARD_TO_BENCH",
                        action.playerId(), nextEnergies,
                        "remaining=" + nextRemaining + ";phase=ENERGY"));
                return state;
            }
            return ctx.support().clearDecisionAndPublish(state, action, pub);
        } else {
            // phase=ENERGY: selected is a Water Energy in the discard
            List<String> benchTokens = new ArrayList<>();
            for (int i = 0; i < player.getBench().size(); i++) {
                benchTokens.add("BENCH_" + i);
            }
            if (benchTokens.isEmpty()) {
                throw new RuleViolationException("No Benched Pokémon to attach to");
            }
            state.setPendingDecision(new PendingDecision("ATTACH_FROM_DISCARD_TO_BENCH",
                    action.playerId(), benchTokens,
                    "remaining=" + remaining + ";phase=TARGET;energy=" + action.selectedCardId()));
            return state;
        }
    }
}
