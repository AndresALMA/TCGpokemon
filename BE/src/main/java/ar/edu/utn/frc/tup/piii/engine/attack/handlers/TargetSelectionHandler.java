package ar.edu.utn.frc.tup.piii.engine.attack.handlers;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackHandler;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;

public class TargetSelectionHandler implements AttackHandler {

    @Override
    public boolean handle(AttackContext ctx) {
        if (ctx.getDefender() == null) {
            var defenderPlayer = ctx.getState().getPlayer1().getPlayerId().equals(ctx.getAttackingPlayerId())
                    ? ctx.getState().getPlayer2()
                    : ctx.getState().getPlayer1();
            ctx.setDefender(defenderPlayer.getActivePokemon());
        }
        if (ctx.getDefender() == null) {
            throw new RuleViolationException("No target");
        }
        return true;
    }
}
