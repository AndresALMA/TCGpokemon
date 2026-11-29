package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

class ChooseInitialActiveHandler implements PendingDecisionHandler {

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState player = ctx.support().getPlayer(state, action.playerId());
        Card chosen = player.getHand().stream()
                .filter(c -> action.selectedCardId().equals(c.getId()))
                .findFirst()
                .orElseThrow(() -> new RuleViolationException(
                        "Card not found in hand: " + action.selectedCardId()));
        player.getHand().remove(chosen);

        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(chosen);
        pip.setDamageCounters(0);
        pip.setTurnsInPlay(0);
        player.setActivePokemon(pip);

        List<String> benchOptions = player.getHand().stream()
                .filter(c -> c instanceof PokemonCard pc && pc.getStage() == CardStage.BASIC)
                .map(Card::getId)
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
        benchOptions.add("DONE");

        PendingDecision next = new PendingDecision();
        next.setType("CHOOSE_INITIAL_BENCH");
        next.setPlayerId(player.getPlayerId());
        next.setRevealedOptions(benchOptions);
        next.setContext(pending.getContext());
        state.setPendingDecision(next);
        return state;
    }
}
