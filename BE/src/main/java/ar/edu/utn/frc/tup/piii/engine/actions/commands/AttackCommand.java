package ar.edu.utn.frc.tup.piii.engine.actions.commands;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.ActionContext;
import ar.edu.utn.frc.tup.piii.engine.actions.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;

public class AttackCommand implements ActionCommand {

    @Override
    public GameState execute(PlayerAction action, GameState state, ActionContext ctx) {
        AttackAction a = (AttackAction) action;
        ctx.support().require(ctx.rules().canAttack(state, a.playerId(), a.attackIndex()));
        AttackContext attackCtx = new AttackContext(state, a.playerId(), a.attackIndex(), ctx.publisher(),
                ctx.damageCalculator(), ctx.statusMgr(), ctx.coinFlipper(), ctx.energyMatcher(),
                ctx.knockoutResolver());
        attackCtx.setEffectRegistry(ctx.effectRegistry());
        attackCtx.setAttackTargetBenchIndex(a.attackTargetBenchIndex());
        attackCtx.setAttackSecondTargetBenchIndex(a.attackSecondTargetBenchIndex());
        attackCtx.setOptionalEffectOptIn(a.optionalEffectOptIn());
        attackCtx.setSelectedCardIds(a.selectedCardIds());
        ctx.pipeline().execute(attackCtx);
        if (state.isSuddenDeathRestarted()) {
            state.setSuddenDeathRestarted(false);
            return state;
        }
        if (!state.isGameOver() && state.getPendingDecision() == null) {
            ctx.turnManager().endTurn(state, ctx.publisher());
        }
        return state;
    }
}
