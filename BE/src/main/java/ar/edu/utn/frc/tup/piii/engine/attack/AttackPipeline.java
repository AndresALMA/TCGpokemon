package ar.edu.utn.frc.tup.piii.engine.attack;

import ar.edu.utn.frc.tup.piii.engine.attack.handlers.AttackCostPaymentHandler;
import ar.edu.utn.frc.tup.piii.engine.attack.handlers.AttackModifierHandler;
import ar.edu.utn.frc.tup.piii.engine.attack.handlers.AttackPrerequisiteHandler;
import ar.edu.utn.frc.tup.piii.engine.attack.handlers.AttackFailFlipHandler;
import ar.edu.utn.frc.tup.piii.engine.attack.handlers.ConfusionCheckHandler;
import ar.edu.utn.frc.tup.piii.engine.attack.handlers.DamageCalculationHandler;
import ar.edu.utn.frc.tup.piii.engine.attack.handlers.EnergyRequirementHandler;
import ar.edu.utn.frc.tup.piii.engine.attack.handlers.PostDamageEffectHandler;
import ar.edu.utn.frc.tup.piii.engine.attack.handlers.TargetSelectionHandler;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;

import java.util.List;

/**
 * Chain of Responsibility for resolving an attack. Handlers run in fixed order:
 * EnergyRequirement → Confusion → AttackFailFlip → TargetSelection → Prerequisite → Modifier →
 * DamageCalculation → PostDamageEffect. If any handler returns {@code false},
 * the chain is interrupted (e.g. confusion tails) and the context is flagged.
 */
public class AttackPipeline {

    private final List<AttackHandler> handlers;

    public AttackPipeline(EffectRegistry registry) {
        this.handlers = List.of(
                new EnergyRequirementHandler(registry),
                new ConfusionCheckHandler(),
                new AttackFailFlipHandler(),
                new TargetSelectionHandler(),
                new AttackPrerequisiteHandler(registry),
                new AttackCostPaymentHandler(registry),
                new AttackModifierHandler(registry),
                new DamageCalculationHandler(registry),
                new PostDamageEffectHandler(registry)
        );
    }

    public AttackContext execute(AttackContext ctx) {
        for (AttackHandler handler : handlers) {
            if (!handler.handle(ctx)) {
                ctx.interrupt();
                break;
            }
        }
        return ctx;
    }
}
