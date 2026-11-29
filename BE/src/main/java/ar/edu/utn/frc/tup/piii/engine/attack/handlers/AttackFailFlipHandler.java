package ar.edu.utn.frc.tup.piii.engine.attack.handlers;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackHandler;

/**
 * G27 (sv3pt5-117 Seadra, Blinding Ink): if the attacker carries an attack-fail flip lock
 * ("if the Defending Pokémon tries to use an attack, your opponent flips N coins; if either
 * of them is tails, that attack doesn't happen"), flip all N coins; if ANY is tails the
 * pipeline is interrupted — the attack was attempted (turn proceeds) but does not happen.
 * Runs after the confusion check, mirroring its interrupt semantics.
 */
public class AttackFailFlipHandler implements AttackHandler {

    @Override
    public boolean handle(AttackContext ctx) {
        int flips = ctx.getAttacker().getAttackFailCoinFlipsNextTurn();
        if (flips <= 0) {
            return true;
        }
        boolean allHeads = true;
        for (int i = 0; i < flips; i++) {
            // Flip every coin (card text: "flips 2 coins"), even after a tails appears.
            if (!ctx.getCoinFlipper().flip(ctx.getState())) {
                allHeads = false;
            }
        }
        return allHeads;
    }
}
