package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.events.EvolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.time.Instant;

class EvolveFromDeckHandler implements PendingDecisionHandler {

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState player = ctx.support().getPlayer(state, action.playerId());
        Card found = player.getDeck().stream()
                .filter(c -> action.selectedCardId().equals(c.getId()))
                .findFirst()
                .orElseThrow(() -> new RuleViolationException(
                        "Card not found in deck: " + action.selectedCardId()));
        if (!(found instanceof PokemonCard evolution)) {
            throw new RuleViolationException("Selected card is not a Pokémon");
        }
        PokemonInPlay target = ctx.support().evolutionTarget(player, evolution);
        if (target == null) {
            throw new RuleViolationException(
                    "No matching in-play Pokémon to evolve with " + evolution.getId());
        }
        Card previous = target.getCard();
        player.getDeck().remove(found);
        target.setCard(evolution);
        target.setTurnsInPlay(0);
        ctx.statusMgr().clearOnEvolve(target);
        ctx.support().shuffleDeck(state, player);
        pub.publish(new EvolvedEvent(state.getGameId(), action.playerId(), state.getTurn(),
                Instant.now(), ctx.support().cardId(previous), ctx.support().cardId(evolution)));
        state.setPendingDecision(null);
        return state;
    }
}
