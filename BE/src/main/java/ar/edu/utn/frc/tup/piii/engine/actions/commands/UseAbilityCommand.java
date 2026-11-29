package ar.edu.utn.frc.tup.piii.engine.actions.commands;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.ActionContext;
import ar.edu.utn.frc.tup.piii.engine.actions.DiscardAbilityMarker;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.actions.UseAbilityAction;
import ar.edu.utn.frc.tup.piii.engine.effects.AbilityContext;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;

public class UseAbilityCommand implements ActionCommand {

    @Override
    public GameState execute(PlayerAction action, GameState state, ActionContext ctx) {
        UseAbilityAction a = (UseAbilityAction) action;
        GameState.PlayerState player = ctx.support().getPlayer(state, a.playerId());
        if (a.sourceBenchIndex() == -2) {
            return handleDiscardAbility(a, state, ctx, player);
        }
        if (a.sourceBenchIndex() == -3) {
            return handleStadiumAction(a, state, ctx, player);
        }
        if (a.sourceBenchIndex() >= 0 && a.sourceBenchIndex() >= player.getBench().size()) {
            throw new RuleViolationException("Invalid bench index for ability: " + a.sourceBenchIndex());
        }
        PokemonInPlay source = a.sourceBenchIndex() < 0
                ? player.getActivePokemon()
                : player.getBench().get(a.sourceBenchIndex());
        if (source == null) {
            throw new RuleViolationException("No Pokémon at the specified position");
        }
        String cardId = source.getCard().getId();
        if (ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives.abilitiesSuppressed(source, state)) {
            throw new RuleViolationException("This Pokémon has no Abilities (Gastro Acid)");
        }
        var strategy = ctx.effectRegistry().forAbility(cardId)
                .orElseThrow(() -> new RuleViolationException("No ability registered for card: " + cardId));
        if (!strategy.canUse(state, source)) {
            throw new RuleViolationException("Ability cannot be used right now");
        }
        AbilityContext abilityCtx = new AbilityContext(
                state, a.playerId(), source, a.targetBenchIndex(), null, ctx.coinFlipper(), ctx.publisher());
        strategy.apply(abilityCtx);
        source.setAbilityUsedThisTurn(true);
        return state;
    }

    private GameState handleDiscardAbility(UseAbilityAction action, GameState state,
                                           ActionContext ctx, GameState.PlayerState player) {
        Card source = player.getDiscardPile().stream()
                .filter(c -> c instanceof PokemonCard && c.getId() != null
                        && ctx.effectRegistry().forAbility(c.getId())
                                .map(s -> s instanceof DiscardAbilityMarker)
                                .orElse(false))
                .findFirst()
                .orElseThrow(() -> new RuleViolationException(
                        "No Pokémon with a usable Ability in the discard pile"));
        PokemonInPlay synthetic = new PokemonInPlay();
        synthetic.setCard(source);
        var strategy = ctx.effectRegistry().forAbility(source.getId()).orElseThrow();
        AbilityContext abilityCtx = new AbilityContext(
                state, action.playerId(), synthetic, action.targetBenchIndex(), null,
                ctx.coinFlipper(), ctx.publisher());
        strategy.apply(abilityCtx);
        return state;
    }

    private GameState handleStadiumAction(UseAbilityAction action, GameState state,
                                          ActionContext ctx, GameState.PlayerState player) {
        TrainerCard stadium = state.getStadium();
        if (stadium == null) {
            throw new RuleViolationException("No Stadium in play");
        }
        var strategy = ctx.effectRegistry().forAbility(stadium.getId())
                .orElseThrow(() -> new RuleViolationException(
                        "The Stadium in play has no activatable effect: " + stadium.getId()));
        if (player.isUsedStadiumActionThisTurn()) {
            throw new RuleViolationException("Stadium action already used this turn");
        }
        PokemonInPlay synthetic = new PokemonInPlay();
        synthetic.setCard(stadium);
        if (!strategy.canUse(state, synthetic)) {
            throw new RuleViolationException("Stadium action cannot be used right now");
        }
        AbilityContext abilityCtx = new AbilityContext(
                state, action.playerId(), synthetic, action.targetBenchIndex(), null,
                ctx.coinFlipper(), ctx.publisher());
        strategy.apply(abilityCtx);
        player.setUsedStadiumActionThisTurn(true);
        return state;
    }
}
