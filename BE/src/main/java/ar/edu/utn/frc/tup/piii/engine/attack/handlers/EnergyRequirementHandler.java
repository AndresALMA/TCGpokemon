package ar.edu.utn.frc.tup.piii.engine.attack.handlers;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;

public class EnergyRequirementHandler implements AttackHandler {

    /** Optional; enables passive-based cost discounts (G20 Drifting Balloon). Null in legacy tests. */
    private final EffectRegistry registry;

    public EnergyRequirementHandler() {
        this(null);
    }

    public EnergyRequirementHandler(EffectRegistry registry) {
        this.registry = registry;
    }

    @Override
    public boolean handle(AttackContext ctx) {
        hydrate(ctx);
        int discount = colorlessDiscount(ctx);
        if (!ctx.getEnergyMatcher().canAfford(ctx.getAttacker().getAttachedEnergies(),
                EnergyCostMatcher.effectiveAttackCost(ctx.getAttacker(), ctx.getAttack()), discount)) {
            throw new RuleViolationException("Insufficient energy for: " + ctx.getAttack().getName());
        }
        return true;
    }

    private int colorlessDiscount(AttackContext ctx) {
        if (registry == null || ctx.getAttacker().getCard() == null
                || ctx.getAttacker().getCard().getId() == null) {
            return 0;
        }
        return registry.forPassive(ctx.getAttacker().getCard().getId())
                .map(pe -> pe.attackCostColorlessDiscount(ctx.getAttacker(), ctx.getState()))
                .orElse(0);
    }

    private void hydrate(AttackContext ctx) {
        if (ctx.getAttacker() != null && ctx.getAttack() != null) {
            return;
        }
        var attackerPlayer = ctx.getState().getPlayer1().getPlayerId().equals(ctx.getAttackingPlayerId())
                ? ctx.getState().getPlayer1()
                : ctx.getState().getPlayer2();
        ctx.setAttacker(attackerPlayer.getActivePokemon());
        PokemonCard card = (PokemonCard) ctx.getAttacker().getCard();
        ctx.setAttack(card.getAttacks().get(ctx.getAttackIndex()));
    }
}
