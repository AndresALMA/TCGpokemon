package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.util.List;

class ChooseFirstPlayerHandler implements PendingDecisionHandler {

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState winner = ctx.support().getPlayer(state, action.playerId());
        GameState.PlayerState opponent = ctx.support().getPlayer(state,
                ctx.support().opponentOf(state, action.playerId()));

        GameState.PlayerState firstPlayer;
        GameState.PlayerState secondPlayer;

        if ("GO_FIRST".equals(action.selectedCardId())) {
            firstPlayer = winner;
            secondPlayer = opponent;
        } else if ("GO_SECOND".equals(action.selectedCardId())) {
            firstPlayer = opponent;
            secondPlayer = winner;
        } else {
            throw new RuleViolationException(
                    "Invalid selection for CHOOSE_FIRST_PLAYER: " + action.selectedCardId());
        }

        firstPlayer.setFirstPlayer(true);
        secondPlayer.setFirstPlayer(false);
        state.setCurrentPlayerId(firstPlayer.getPlayerId());

        ctx.support().drawCards(state.getPlayer1(), 7);
        ctx.support().drawCards(state.getPlayer2(), 7);

        int m1 = ctx.support().runInteractiveMulligans(state, state.getPlayer1(), pub);
        int m2 = ctx.support().runInteractiveMulligans(state, state.getPlayer2(), pub);

        List<String> activeOptions = firstPlayer.getHand().stream()
                .filter(c -> c instanceof PokemonCard pc && pc.getStage() == CardStage.BASIC)
                .map(Card::getId)
                .distinct()
                .toList();

        PendingDecision next = new PendingDecision();
        next.setType("CHOOSE_INITIAL_ACTIVE");
        next.setPlayerId(firstPlayer.getPlayerId());
        next.setRevealedOptions(activeOptions);
        next.setContext("m1=" + m1 + ";m2=" + m2);
        state.setPendingDecision(next);
        return state;
    }
}
