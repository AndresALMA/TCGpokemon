package ar.edu.utn.frc.tup.piii.engine.actions.commands;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.ActionContext;
import ar.edu.utn.frc.tup.piii.engine.actions.EvolveAction;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.events.EvolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.time.Instant;

public class EvolveCommand implements ActionCommand {

    @Override
    public GameState execute(PlayerAction action, GameState state, ActionContext ctx) {
        EvolveAction a = (EvolveAction) action;
        GameState.PlayerState player = ctx.support().getPlayer(state, a.playerId());
        Card card = ctx.support().handCard(player, a.handIndex());
        if (!(card instanceof PokemonCard evolution)) {
            throw new RuleViolationException("Card at index is not a Pokemon");
        }
        PokemonInPlay target = a.targetBenchIndex() < 0
                ? player.getActivePokemon()
                : player.getBench().get(a.targetBenchIndex());
        if (a.rareCandy()) {
            // G4: Rare Candy — skip Stage-1 validation; go Basic → Stage-2 directly
            ctx.require(ctx.rules().canRareCandyEvolve(state, a.playerId(), target, evolution));
        } else {
            ctx.require(ctx.rules().canEvolve(state, a.playerId(), a.targetBenchIndex(), evolution));
        }
        Card previous = target.getCard();
        // G30: track evolution history so Devolution Ray can remove the highest-stage evolution card
        target.getEvolutionStack().add(previous);
        target.setCard(evolution);
        target.setTurnsInPlay(0);
        ctx.statusMgr().clearOnEvolve(target);
        player.getHand().remove(a.handIndex());
        ctx.publisher().publish(new EvolvedEvent(state.getGameId(), a.playerId(), state.getTurn(),
                Instant.now(), ctx.support().cardId(previous), ctx.support().cardId(evolution)));
        // H-G: onEvolvePlayed — triggered after evolution is applied
        if (evolution.getId() != null) {
            ctx.effectRegistry().forPassive(evolution.getId())
                    .ifPresent(pe -> pe.onEvolvePlayed(target, state, ctx.publisher()));
        }
        // F-1: MEGA Evolution rule — playing a MEGA card ends the turn immediately
        if (evolution.getStage() == ar.edu.utn.frc.tup.piii.engine.enums.CardStage.MEGA) {
            ctx.turnManager().endTurn(state, ctx.publisher());
        }
        return state;
    }
}
