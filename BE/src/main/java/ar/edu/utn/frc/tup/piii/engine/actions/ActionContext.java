package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.rules.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;

public record ActionContext(
        RuleValidator rules,
        EnergyCostMatcher energyMatcher,
        StatusEffectManager statusMgr,
        TurnManager turnManager,
        AttackPipeline pipeline,
        DamageCalculator damageCalculator,
        CoinFlipper coinFlipper,
        KnockoutResolver knockoutResolver,
        EffectRegistry effectRegistry,
        GameEventPublisher publisher,
        EngineSupport support
) {
    public GameState.PlayerState player(GameState state, String playerId) {
        return support.getPlayer(state, playerId);
    }

    public void require(ValidationResult result) {
        support.require(result);
    }
}
