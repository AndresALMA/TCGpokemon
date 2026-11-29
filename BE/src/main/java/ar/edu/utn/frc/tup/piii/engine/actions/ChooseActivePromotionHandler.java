package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;

import java.util.ArrayList;
import java.util.List;

class ChooseActivePromotionHandler implements PendingDecisionHandler {

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState player = ctx.support().getPlayer(state, action.playerId());
        if (!action.selectedCardId().startsWith("BENCH_")) {
            throw new RuleViolationException("Promotion target must be a Benched Pokémon");
        }
        int benchIdx = Integer.parseInt(action.selectedCardId().substring("BENCH_".length()));
        if (benchIdx < 0 || benchIdx >= player.getBench().size()) {
            throw new RuleViolationException("Invalid bench index for promotion: " + benchIdx);
        }
        PokemonInPlay promoted = player.getBench().remove(benchIdx);
        player.setActivePokemon(promoted);

        if (pending.getContext() != null && pending.getContext().startsWith("PENDING_PROMOTION:")) {
            String p2Id = pending.getContext().substring("PENDING_PROMOTION:".length());
            GameState.PlayerState p2State = ctx.support().getPlayer(state, p2Id);
            List<String> p2Options = new ArrayList<>();
            for (int i = 0; i < p2State.getBench().size(); i++) {
                p2Options.add("BENCH_" + i);
            }
            state.setPendingDecision(new PendingDecision(
                    "CHOOSE_ACTIVE_PROMOTION", p2Id, p2Options, ""));
            return state;
        }

        state.setPendingDecision(null);
        ctx.knockoutResolver().checkVictoryFinal(state, pub);
        if (!state.isGameOver()) {
            if (state.getTurnPhase() == TurnPhase.BETWEEN_TURNS) {
                ctx.turnManager().completeEndTurn(state, pub);
            } else {
                ctx.turnManager().endTurn(state, pub);
            }
        }
        return state;
    }
}
