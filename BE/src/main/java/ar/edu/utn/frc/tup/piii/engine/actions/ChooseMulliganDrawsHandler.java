package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.events.OpponentDrewExtraCardEvent;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

class ChooseMulliganDrawsHandler implements PendingDecisionHandler {

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState player = ctx.support().getPlayer(state, action.playerId());
        int count = Integer.parseInt(action.selectedCardId().substring("DRAW_".length()));
        ctx.support().drawCards(player, count);
        if (count > 0) {
            pub.publish(new OpponentDrewExtraCardEvent(
                    state.getGameId(), player.getPlayerId(), state.getTurn(), Instant.now(), count));
        }

        if (action.playerId().equals(state.getPlayer1().getPlayerId())) {
            int m1 = parseM1(pending.getContext());
            if (m1 > 0) {
                List<String> opts = new ArrayList<>();
                for (int i = 0; i <= m1; i++) opts.add("DRAW_" + i);
                PendingDecision next = new PendingDecision();
                next.setType("CHOOSE_MULLIGAN_DRAWS");
                next.setPlayerId(state.getPlayer2().getPlayerId());
                next.setRevealedOptions(opts);
                next.setContext(pending.getContext());
                state.setPendingDecision(next);
                return state;
            }
        }

        state.setPendingDecision(null);
        ctx.turnManager().startTurn(state, pub);
        return state;
    }

    private int parseM1(String context) {
        if (context == null || !context.contains(";")) return 0;
        for (String part : context.split(";")) {
            if (part.startsWith("m1=")) return Integer.parseInt(part.substring(3));
        }
        return 0;
    }
}
