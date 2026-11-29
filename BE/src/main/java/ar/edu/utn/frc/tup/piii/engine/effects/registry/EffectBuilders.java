package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect;

import java.util.function.Consumer;

/**
 * Static factory helpers for constructing {@link AttackEffect} instances.
 * All methods were originally private statics on {@link EffectRegistryFactory}.
 */
final class EffectBuilders {
    private EffectBuilders() {}

    /** Effect that only acts after damage (status, heal, discard, etc.). */
    static AttackEffect rider(Consumer<ar.edu.utn.frc.tup.piii.engine.attack.AttackContext> after) {
        return new AttackEffect() {
            @Override
            public void applyAfterDamage(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                after.accept(ctx);
            }
        };
    }

    /**
     * Effect that pays a mandatory cost before damage (energy discard, etc.).
     * In the full pipeline, payCost() runs first and sets costPaid; applyAfterDamage() is skipped.
     * When unit tests call applyAfterDamage() directly (without running the pipeline), costPaid is
     * false so the cost still fires — preserving backward-compatible test behavior.
     */
    static AttackEffect cost(Consumer<ar.edu.utn.frc.tup.piii.engine.attack.AttackContext> pay) {
        return new AttackEffect() {
            @Override
            public void payCost(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                pay.accept(ctx);
            }
            @Override
            public void applyAfterDamage(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                if (!ctx.isCostPaid()) {
                    pay.accept(ctx);
                }
            }
        };
    }

    /**
     * Effect that pays a mandatory cost before damage AND has an after-damage rider.
     * Cost runs in payCost(); rider runs in applyAfterDamage() regardless.
     * When unit tests call applyAfterDamage() directly, costPaid is false so cost also fires there.
     */
    static AttackEffect costAndRider(
            Consumer<ar.edu.utn.frc.tup.piii.engine.attack.AttackContext> pay,
            Consumer<ar.edu.utn.frc.tup.piii.engine.attack.AttackContext> after) {
        return new AttackEffect() {
            @Override
            public void payCost(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                pay.accept(ctx);
            }
            @Override
            public void applyAfterDamage(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                if (!ctx.isCostPaid()) {
                    pay.accept(ctx);
                }
                after.accept(ctx);
            }
        };
    }

    /** Effect that only modifies base damage before the calculation step. */
    static AttackEffect modifier(Consumer<ar.edu.utn.frc.tup.piii.engine.attack.AttackContext> before) {
        return new AttackEffect() {
            @Override
            public void modifyDamage(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                before.accept(ctx);
            }
        };
    }

    /** Effect that runs in both phases. */
    static AttackEffect both(
            Consumer<ar.edu.utn.frc.tup.piii.engine.attack.AttackContext> before,
            Consumer<ar.edu.utn.frc.tup.piii.engine.attack.AttackContext> after) {
        return new AttackEffect() {
            @Override
            public void modifyDamage(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                before.accept(ctx);
            }
            @Override
            public void applyAfterDamage(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                after.accept(ctx);
            }
        };
    }
}
