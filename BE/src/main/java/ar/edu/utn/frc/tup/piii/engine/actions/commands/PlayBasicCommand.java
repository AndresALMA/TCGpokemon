package ar.edu.utn.frc.tup.piii.engine.actions.commands;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.ActionContext;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayBasicAction;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.events.CardPlayedEvent;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.time.Instant;

public class PlayBasicCommand implements ActionCommand {

    @Override
    public GameState execute(PlayerAction action, GameState state, ActionContext ctx) {
        PlayBasicAction a = (PlayBasicAction) action;
        GameState.PlayerState player = ctx.support().getPlayer(state, a.playerId());
        Card card = ctx.support().handCard(player, a.handIndex());
        if (!(card instanceof PokemonCard pokemon)) {
            throw new RuleViolationException("Card at index is not a Pokemon");
        }
        ctx.require(ctx.rules().canPlayBasicToBench(state, a.playerId(), pokemon));
        player.getHand().remove(a.handIndex());
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(pokemon);
        player.getBench().add(pip);
        ctx.publisher().publish(new CardPlayedEvent(state.getGameId(), a.playerId(), state.getTurn(),
                Instant.now(), ctx.support().cardId(pokemon), pokemon.getName()));
        // H-F: onBenchPlayed — triggered after bench placement
        if (pokemon.getId() != null) {
            ctx.effectRegistry().forPassive(pokemon.getId())
                    .ifPresent(pe -> pe.onBenchPlayed(pip, state, ctx.publisher()));
        }
        return state;
    }
}
