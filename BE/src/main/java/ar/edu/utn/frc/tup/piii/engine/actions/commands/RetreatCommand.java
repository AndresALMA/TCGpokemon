package ar.edu.utn.frc.tup.piii.engine.actions.commands;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.ActionContext;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.actions.RetreatAction;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class RetreatCommand implements ActionCommand {

    @Override
    public GameState execute(PlayerAction action, GameState state, ActionContext ctx) {
        RetreatAction a = (RetreatAction) action;
        GameState.PlayerState player = ctx.support().getPlayer(state, a.playerId());
        ctx.require(ctx.rules().canRetreat(state, a.playerId()));
        PokemonInPlay active = player.getActivePokemon();
        if (a.benchTargetIndex() < 0 || a.benchTargetIndex() >= player.getBench().size()) {
            throw new RuleViolationException("Invalid bench target index for retreat");
        }
        List<Card> selected = ctx.support().selectedEnergies(active, a.energyIndicesToDiscard());
        PokemonCard activeCard = (PokemonCard) active.getCard();
        List<String> effectiveCost = ctx.rules().effectiveRetreatCost(state, active, activeCard);
        if (!ctx.energyMatcher().canAfford(selected, effectiveCost)) {
            throw new RuleViolationException("Selected energies don't cover retreat cost");
        }
        List<Integer> indices = new ArrayList<>(a.energyIndicesToDiscard());
        indices.sort(Comparator.reverseOrder());
        for (int index : indices) {
            player.getDiscardPile().add(active.getAttachedEnergies().remove(index));
        }
        ctx.statusMgr().clearOnRetreat(active);
        PokemonInPlay newActive = player.getBench().remove(a.benchTargetIndex());
        player.getBench().add(active);
        player.setActivePokemon(newActive);
        player.setRetreatUsedThisTurn(true);
        return state;
    }
}
