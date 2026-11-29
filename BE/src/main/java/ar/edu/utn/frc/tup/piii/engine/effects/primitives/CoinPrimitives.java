package ar.edu.utn.frc.tup.piii.engine.effects.primitives;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;

/** Coin-flip primitives used as building blocks for attack effects. */
final class CoinPrimitives {

    private CoinPrimitives() {}

    static void ifHeads(AttackContext ctx, Runnable action) {
        if (ctx.getCoinFlipper().flip(ctx.getState())) action.run();
    }

    static void ifTails(AttackContext ctx, Runnable action) {
        if (!ctx.getCoinFlipper().flip(ctx.getState())) action.run();
    }

    static int flipNHeads(AttackContext ctx, int n) {
        int heads = 0;
        for (int i = 0; i < n; i++) {
            if (ctx.getCoinFlipper().flip(ctx.getState())) heads++;
        }
        return heads;
    }

    static int flipUntilTails(AttackContext ctx) {
        int heads = 0;
        while (ctx.getCoinFlipper().flip(ctx.getState())) heads++;
        return heads;
    }

    static void flipNAllHeadsOrNothing(AttackContext ctx, int n) {
        if (flipNHeads(ctx, n) < n) DamagePrimitives.overrideBaseDamage(ctx, 0);
    }

    static void singleFlipHeadsBonusTailsSelfDamage(AttackContext ctx, int bonus, int selfDmg) {
        if (ctx.getCoinFlipper().flip(ctx.getState())) {
            ctx.addBonusDamage(bonus);
        } else {
            ctx.getAttacker().setDamageCounters(ctx.getAttacker().getDamageCounters() + selfDmg / 10);
        }
    }

    static void flipUntilTailsOrConfuseIfFirstTails(AttackContext ctx, int damagePerHead) {
        boolean first = ctx.getCoinFlipper().flip(ctx.getState());
        if (!first) {
            DamagePrimitives.overrideBaseDamage(ctx, 0);
            StatusPrimitives.confuse(ctx);
            return;
        }
        int heads = 1;
        while (ctx.getCoinFlipper().flip(ctx.getState())) heads++;
        DamagePrimitives.overrideBaseDamage(ctx, heads * damagePerHead);
    }
}
