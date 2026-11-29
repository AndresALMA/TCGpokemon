package ar.edu.utn.frc.tup.piii.engine.attack.handlers;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;

/**
 * Runs mandatory cost payment (e.g. energy discard) for the current attack.
 * Executes after prerequisite checks and before damage calculation — per GAME_FLOW.md §11 step 6.
 */
public class AttackCostPaymentHandler implements AttackHandler {

    private final EffectRegistry registry;

    public AttackCostPaymentHandler(EffectRegistry registry) {
        this.registry = registry;
    }

    @Override
    public boolean handle(AttackContext ctx) {
        if (ctx.getAttacker() == null || ctx.getAttack() == null) return true;
        String cardId = ctx.getAttacker().getCard() != null ? ctx.getAttacker().getCard().getId() : null;
        String attackName = ctx.getAttack().getName();
        registry.forAttack(cardId, attackName).ifPresent(effect -> {
            effect.payCost(ctx);
            ctx.setCostPaid(true);
        });
        return true;
    }
}
