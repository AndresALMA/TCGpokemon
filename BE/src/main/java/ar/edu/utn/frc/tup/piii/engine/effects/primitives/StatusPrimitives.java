package ar.edu.utn.frc.tup.piii.engine.effects.primitives;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;

/** Status condition effects applied to attacker or defender. */
final class StatusPrimitives {

    private StatusPrimitives() {}

    static void poison(AttackContext ctx) {
        if (PrimitivesSupport.isStatusBlocked(ctx, ctx.getDefender())) return;
        ctx.getStatusMgr().applyPoisoned(ctx.getDefender());
        PrimitivesSupport.publishStatus(ctx, ctx.getDefender(), PrimitivesSupport.defendingPlayerId(ctx), "POISONED");
    }

    static void confuse(AttackContext ctx) {
        if (PrimitivesSupport.isStatusBlocked(ctx, ctx.getDefender())) return;
        ctx.getStatusMgr().applyExclusive(ctx.getDefender(), ExclusiveStatusCondition.CONFUSED, ctx.getState().getTurn());
        PrimitivesSupport.publishStatus(ctx, ctx.getDefender(), PrimitivesSupport.defendingPlayerId(ctx), "CONFUSED");
    }

    static void paralyze(AttackContext ctx) {
        if (PrimitivesSupport.isStatusBlocked(ctx, ctx.getDefender())) return;
        ctx.getStatusMgr().applyExclusive(ctx.getDefender(), ExclusiveStatusCondition.PARALYZED, ctx.getState().getTurn());
        PrimitivesSupport.publishStatus(ctx, ctx.getDefender(), PrimitivesSupport.defendingPlayerId(ctx), "PARALYZED");
    }

    static void sleep(AttackContext ctx) {
        if (PrimitivesSupport.isStatusBlocked(ctx, ctx.getDefender())) return;
        ctx.getStatusMgr().applyExclusive(ctx.getDefender(), ExclusiveStatusCondition.ASLEEP, ctx.getState().getTurn());
        PrimitivesSupport.publishStatus(ctx, ctx.getDefender(), PrimitivesSupport.defendingPlayerId(ctx), "ASLEEP");
    }

    static void burn(AttackContext ctx) {
        if (PrimitivesSupport.isStatusBlocked(ctx, ctx.getDefender())) return;
        ctx.getStatusMgr().applyBurned(ctx.getDefender());
        PrimitivesSupport.publishStatus(ctx, ctx.getDefender(), PrimitivesSupport.defendingPlayerId(ctx), "BURNED");
    }

    static void confuseSelf(AttackContext ctx) {
        ctx.getStatusMgr().applyExclusive(ctx.getAttacker(), ExclusiveStatusCondition.CONFUSED, ctx.getState().getTurn());
        PrimitivesSupport.publishStatus(ctx, ctx.getAttacker(), ctx.getAttackingPlayerId(), "CONFUSED");
    }

    static void sleepSelf(AttackContext ctx) {
        ctx.getStatusMgr().applyExclusive(ctx.getAttacker(), ExclusiveStatusCondition.ASLEEP, ctx.getState().getTurn());
        PrimitivesSupport.publishStatus(ctx, ctx.getAttacker(), ctx.getAttackingPlayerId(), "ASLEEP");
    }

    static void confuseAndPoison(AttackContext ctx) {
        confuse(ctx);
        poison(ctx);
    }

    static void sleepBothActives(AttackContext ctx) {
        sleep(ctx);
        sleepSelf(ctx);
    }

    static void applyChosenStatusCondition(AttackContext ctx) {
        String chosen = PrimitivesSupport.firstSelected(ctx);
        if ("Asleep".equalsIgnoreCase(chosen)) {
            sleep(ctx);
        } else if ("Poisoned".equalsIgnoreCase(chosen)) {
            poison(ctx);
        } else {
            throw new RuleViolationException("Conversion Powder requires choosing Asleep or Poisoned");
        }
    }

    static void suppressDefenderAbilities(AttackContext ctx) {
        ctx.getDefender().setAbilitiesSuppressedUntilTurn(ctx.getState().getTurn() + 2);
    }

    static boolean abilitiesSuppressed(PokemonInPlay pip,
                                       ar.edu.utn.frc.tup.piii.engine.state.GameState state) {
        return pip != null && pip.getAbilitiesSuppressedUntilTurn() != null
                && state.getTurn() <= pip.getAbilitiesSuppressedUntilTurn();
    }
}
