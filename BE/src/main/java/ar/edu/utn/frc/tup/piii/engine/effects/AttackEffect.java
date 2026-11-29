package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;

/**
 * Multi-phase attack effect:
 * - prerequisite runs in AttackPrerequisiteHandler (step 4); return false to abort the pipeline.
 * - payCost runs in AttackCostPaymentHandler (step 5) for mandatory costs (e.g. energy discard) — before damage.
 * - modifyDamage runs in AttackModifierHandler (step 6) to adjust bonus damage before calculation.
 * - applyAfterDamage runs in PostDamageEffectHandler (step 8) for riders (status, heal, spread, etc.).
 */
public interface AttackEffect {
    default boolean prerequisite(AttackContext ctx) { return true; }
    /** Mandatory cost payment (e.g. energy discard) — runs before damage, after prerequisite checks. */
    default void payCost(AttackContext ctx) {}
    default void modifyDamage(AttackContext ctx) {}
    default void applyAfterDamage(AttackContext ctx) {}
}
