package ar.edu.utn.frc.tup.piii.engine.attack.handlers;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;

public class AttackPrerequisiteHandler implements AttackHandler {

    private final EffectRegistry registry;

    public AttackPrerequisiteHandler(EffectRegistry registry) {
        this.registry = registry;
    }

    @Override
    public boolean handle(AttackContext ctx) {
        String forbidden = ctx.getAttacker().getForbiddenAttackNextTurn();
        if (forbidden != null && forbidden.equals(ctx.getAttack().getName())) {
            return false;
        }
        String cardId = ctx.getAttacker().getCard().getId();
        String attackName = ctx.getAttack().getName();
        return registry.forAttack(cardId, attackName)
                .map(effect -> effect.prerequisite(ctx))
                .orElse(true);
    }
}
