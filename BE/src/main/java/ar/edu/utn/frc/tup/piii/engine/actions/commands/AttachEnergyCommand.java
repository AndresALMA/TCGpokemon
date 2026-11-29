package ar.edu.utn.frc.tup.piii.engine.actions.commands;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.ActionContext;
import ar.edu.utn.frc.tup.piii.engine.actions.AttachEnergyAction;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.events.EnergyAttachedEvent;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;

import java.time.Instant;

public class AttachEnergyCommand implements ActionCommand {

    @Override
    public GameState execute(PlayerAction action, GameState state, ActionContext ctx) {
        AttachEnergyAction a = (AttachEnergyAction) action;
        GameState.PlayerState player = ctx.support().getPlayer(state, a.playerId());
        ctx.require(ctx.rules().canAttachEnergy(state, a.playerId()));
        Card energy = ctx.support().handCard(player, a.handIndex());
        // H-C: check if opponent's Active Pokémon blocks Special Energy attachment by current player
        boolean isSpecialEnergy = energy instanceof EnergyCard ec
                && ec.getEnergyType() == EnergyType.SPECIAL;
        if (isSpecialEnergy) {
            GameState.PlayerState opponent = ctx.support().getPlayer(state,
                    state.getPlayer1().getPlayerId().equals(a.playerId())
                            ? state.getPlayer2().getPlayerId()
                            : state.getPlayer1().getPlayerId());
            PokemonInPlay oppActive = opponent.getActivePokemon();
            if (oppActive != null && oppActive.getCard() != null && oppActive.getCard().getId() != null
                    && !ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives
                            .abilitiesSuppressed(oppActive, state)) {
                boolean blocked = ctx.effectRegistry().forPassive(oppActive.getCard().getId())
                        .map(ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect::blocksOpponentSpecialEnergyAttach)
                        .orElse(false);
                if (blocked) {
                    throw new RuleViolationException("Opponent's ability prevents attaching Special Energy");
                }
            }
        }
        PokemonInPlay target = ctx.support().targetPokemon(player, a.targetBenchIndex());
        target.getAttachedEnergies().add(energy);
        // Rainbow Energy: "When you attach this card from your hand to 1 of your Pokémon, put 1 damage counter on that Pokémon."
        if ("Rainbow Energy".equals(energy.getName())) {
            target.setDamageCounters(target.getDamageCounters() + 1);
        }
        player.getHand().remove(a.handIndex());
        player.setAttachedEnergyThisTurn(true);
        ctx.publisher().publish(new EnergyAttachedEvent(state.getGameId(), a.playerId(), state.getTurn(),
                Instant.now(), ctx.support().cardId(energy), ctx.support().cardId(target.getCard())));
        return state;
    }
}
