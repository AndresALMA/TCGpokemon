package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

class ErikaInvitationHandler implements PendingDecisionHandler {

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState opp = ctx.support().getPlayer(state,
                ctx.support().opponentOf(state, action.playerId()));
        Card found = opp.getHand().stream()
                .filter(c -> action.selectedCardId().equals(c.getId()))
                .findFirst()
                .orElseThrow(() -> new RuleViolationException(
                        "Card not found in opponent's hand: " + action.selectedCardId()));
        if (!(found instanceof PokemonCard pc)
                || (pc.getStage() != null && pc.getStage() != CardStage.BASIC)) {
            throw new RuleViolationException("Erika's Invitation requires a Basic Pokémon");
        }
        opp.getHand().remove(found);
        PokemonInPlay incoming = new PokemonInPlay();
        incoming.setCard(pc);
        PokemonInPlay previousActive = opp.getActivePokemon();
        if (previousActive != null) {
            opp.getBench().add(previousActive);
        }
        opp.setActivePokemon(incoming);
        return ctx.support().clearDecisionAndPublish(state, action, pub);
    }
}
