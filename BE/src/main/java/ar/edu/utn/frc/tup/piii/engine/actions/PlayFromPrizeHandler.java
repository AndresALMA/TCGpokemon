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

class PlayFromPrizeHandler implements PendingDecisionHandler {

    @Override
    public boolean requiresOptionValidation() {
        return false;
    }

    @Override
    public GameState resolve(ResolveSelectionAction action, GameState state,
                             PendingDecision pending, ActionContext ctx, GameEventPublisher pub) {
        GameState.PlayerState player = ctx.support().getPlayer(state, action.playerId());
        String selected = action.selectedCardId() != null ? action.selectedCardId()
                : (action.selectedIds() != null && !action.selectedIds().isEmpty()
                        ? action.selectedIds().get(0) : null);
        if (selected == null || !selected.startsWith("PRIZE_")) {
            throw new RuleViolationException("PLAY_FROM_PRIZE requires a PRIZE_i token");
        }
        int prizeIdx = Integer.parseInt(selected.substring("PRIZE_".length()));
        if (prizeIdx < 0 || prizeIdx >= player.getPrizeCards().size()) {
            throw new RuleViolationException("Prize index out of range: " + prizeIdx);
        }
        Card card = player.getPrizeCards().get(prizeIdx);
        if (!(card instanceof PokemonCard pc) || pc.getStage() != CardStage.BASIC) {
            throw new RuleViolationException("Only a Basic Pokémon can be played from the prize zone");
        }
        if (player.getBench().size() >= ctx.rules().effectiveBenchLimit(state, player)) {
            throw new RuleViolationException("Bench is full — cannot play from prize zone");
        }
        player.getPrizeCards().remove(prizeIdx);
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(pc);
        player.getBench().add(pip);
        pub.publish(new CardPlayedEvent(state.getGameId(), action.playerId(), state.getTurn(),
                Instant.now(), card.getId() != null ? card.getId() : card.getName(), card.getName()));
        state.setPendingDecision(null);
        return state;
    }
}
