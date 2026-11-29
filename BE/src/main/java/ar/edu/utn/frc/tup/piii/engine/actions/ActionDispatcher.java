package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidTurnException;

import ar.edu.utn.frc.tup.piii.engine.actions.commands.DrawCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.commands.EndTurnCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.commands.PlayBasicCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.commands.AttachEnergyCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.commands.RetreatCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.commands.EvolveCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.commands.UseStadiumCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.commands.UseAbilityCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.commands.PlayTrainerCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.commands.AttackCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.commands.ResolveSelectionCommand;

import java.util.HashMap;
import java.util.Map;

public class ActionDispatcher {

    private final RuleValidator rules;
    private final EnergyCostMatcher energyMatcher;
    private final StatusEffectManager statusMgr;
    private final TurnManager turnManager;
    private final AttackPipeline pipeline;
    private final DamageCalculator damageCalculator;
    private final CoinFlipper coinFlipper;
    private final KnockoutResolver knockoutResolver;
    private final EffectRegistry effectRegistry;
    private final EngineSupport support;
    private final Map<Class<? extends PlayerAction>, ActionCommand> commandMap;

    public ActionDispatcher(RuleValidator rules, EnergyCostMatcher energyMatcher,
                            StatusEffectManager statusMgr, TurnManager turnManager,
                            AttackPipeline pipeline, DamageCalculator damageCalculator,
                            CoinFlipper coinFlipper, KnockoutResolver knockoutResolver,
                            EffectRegistry effectRegistry) {
        this.rules = rules;
        this.energyMatcher = energyMatcher;
        this.statusMgr = statusMgr;
        this.turnManager = turnManager;
        this.pipeline = pipeline;
        this.damageCalculator = damageCalculator;
        this.coinFlipper = coinFlipper;
        this.knockoutResolver = knockoutResolver;
        this.effectRegistry = effectRegistry;
        this.support = new EngineSupport(rules);
        Map<Class<? extends PlayerAction>, ActionCommand> map = new HashMap<>();
        map.put(DrawAction.class, new DrawCommand());
        map.put(EndTurnAction.class, new EndTurnCommand());
        map.put(PlayBasicAction.class, new PlayBasicCommand());
        map.put(AttachEnergyAction.class, new AttachEnergyCommand());
        map.put(RetreatAction.class, new RetreatCommand());
        map.put(EvolveAction.class, new EvolveCommand());
        map.put(UseStadiumAction.class, new UseStadiumCommand());
        map.put(UseAbilityAction.class, new UseAbilityCommand());
        map.put(PlayTrainerAction.class, new PlayTrainerCommand());
        map.put(AttackAction.class, new AttackCommand());
        map.put(ResolveSelectionAction.class, new ResolveSelectionCommand());
        this.commandMap = map;
    }

    public GameState dispatch(PlayerAction action, GameState state, GameEventPublisher pub) {
        ActionCommand command = commandMap.get(action.getClass());
        if (command != null) {
            ActionContext ctx = buildContext(pub);
            return command.execute(action, state, ctx);
        }
        throw new InvalidTurnException("Unknown action type: " + action.getClass().getSimpleName());
    }

    private ActionContext buildContext(GameEventPublisher pub) {
        return new ActionContext(rules, energyMatcher, statusMgr, turnManager, pipeline,
                damageCalculator, coinFlipper, knockoutResolver, effectRegistry, pub, support);
    }

    /**
     * G6 — triggers a {@code CHOOSE_BENCH_DISCARD} pending decision when the player's bench
     * exceeds the effective limit. The player must discard {@code excessCount} Pokémon.
     *
     * <p>Delegates to {@link EngineSupport#triggerBenchOverLimitDiscard}.
     *
     * @param state       current game state
     * @param owner       the player who owns the overfull bench
     * @param excessCount number of Pokémon to discard
     * @param pub         event publisher
     */
    public void triggerBenchOverLimitDiscard(GameState state, GameState.PlayerState owner,
                                              int excessCount, GameEventPublisher pub) {
        support.triggerBenchOverLimitDiscard(state, owner, excessCount, pub);
    }
}
