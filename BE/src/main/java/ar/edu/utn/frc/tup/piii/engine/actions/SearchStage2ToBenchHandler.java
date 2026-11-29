package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.events.CardPlayedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.time.Instant;
import java.util.List;

class SearchStage2ToBenchHandler implements PendingDecisionHandler {

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState player = ctx.support().getPlayer(state, action.playerId());

        if ("DONE".equals(action.selectedCardId())) {
            ctx.support().shuffleDeck(state, player);
            return ctx.support().clearDecisionAndPublish(state, action, pub);
        }

        Card found = player.getDeck().stream()
                .filter(c -> action.selectedCardId().equals(c.getId()))
                .findFirst()
                .orElseThrow(() -> new RuleViolationException(
                        "Card not found in deck: " + action.selectedCardId()));
        if (!(found instanceof PokemonCard stage2) || stage2.getStage() != CardStage.STAGE_2) {
            throw new RuleViolationException("Selected card is not a Stage 2 Pokémon");
        }
        if (player.getBench().size() >= ctx.rules().effectiveBenchLimit(state, player)) {
            throw new RuleViolationException("Bench is full");
        }

        player.getDeck().remove(found);
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(stage2);
        player.getBench().add(pip);

        int remaining = ctx.support().remainingFromContext(pending.getContext()) - 1;
        List<String> next = ctx.support().stage2OptionsInDeck(player);
        if (remaining > 0 && !next.isEmpty()
                && player.getBench().size() < ctx.rules().effectiveBenchLimit(state, player)) {
            next.add("DONE");
            state.setPendingDecision(new PendingDecision(
                    "SEARCH_STAGE2_TO_BENCH", action.playerId(), next, "remaining=" + remaining));
            pub.publish(new CardPlayedEvent(state.getGameId(), action.playerId(), state.getTurn(),
                    Instant.now(), action.selectedCardId(), action.selectedCardId()));
            return state;
        }

        ctx.support().shuffleDeck(state, player);
        return ctx.support().clearDecisionAndPublish(state, action, pub);
    }
}
