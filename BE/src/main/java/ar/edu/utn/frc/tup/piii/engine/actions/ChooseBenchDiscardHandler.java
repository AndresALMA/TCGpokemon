package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

class ChooseBenchDiscardHandler implements PendingDecisionHandler {

    @Override
    public boolean requiresOptionValidation() {
        return false;
    }

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState player = ctx.support().getPlayer(state, action.playerId());
        List<String> ids = action.selectedIds() != null && !action.selectedIds().isEmpty()
                ? action.selectedIds()
                : (action.selectedCardId() != null ? List.of(action.selectedCardId()) : List.of());

        int required = pending.getMinSelections() != null ? pending.getMinSelections() : 1;
        if (ids.size() != required) {
            throw new RuleViolationException(
                    "Must select exactly " + required + " bench slot(s) to discard; got " + ids.size());
        }

        List<String> options = pending.getRevealedOptions();
        Set<String> seen = new HashSet<>();
        List<Integer> benchIndices = new ArrayList<>();
        for (String id : ids) {
            if (!options.contains(id)) throw new RuleViolationException("Bench token not in offered options: " + id);
            if (!seen.add(id)) throw new RuleViolationException("Duplicate bench slot selection: " + id);
            if (!id.startsWith("BENCH_")) throw new RuleViolationException("Invalid bench discard token format: " + id);
            int idx = Integer.parseInt(id.substring("BENCH_".length()));
            if (idx < 0 || idx >= player.getBench().size()) {
                throw new RuleViolationException("Bench index out of range: " + idx);
            }
            benchIndices.add(idx);
        }

        benchIndices.sort(Comparator.reverseOrder());
        for (int idx : benchIndices) {
            PokemonInPlay pip = player.getBench().remove(idx);
            player.getDiscardPile().addAll(pip.getAttachedEnergies());
            pip.getAttachedEnergies().clear();
            player.getDiscardPile().addAll(pip.getAttachedTools());
            pip.getAttachedTools().clear();
            player.getDiscardPile().addAll(pip.getEvolutionStack());
            pip.getEvolutionStack().clear();
            if (pip.getCard() != null) player.getDiscardPile().add(pip.getCard());
            if (pip.getFossilTrainerCard() != null) player.getDiscardPile().add(pip.getFossilTrainerCard());
        }

        state.setPendingDecision(null);

        int excess = player.getBench().size() - ctx.rules().effectiveBenchLimit(state, player);
        if (excess > 0) {
            ctx.support().triggerBenchOverLimitDiscard(state, player, excess, pub);
        }
        return state;
    }
}
