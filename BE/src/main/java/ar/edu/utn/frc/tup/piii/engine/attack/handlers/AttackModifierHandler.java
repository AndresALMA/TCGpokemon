package ar.edu.utn.frc.tup.piii.engine.attack.handlers;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;

public class AttackModifierHandler implements AttackHandler {

    private final EffectRegistry registry;

    public AttackModifierHandler(EffectRegistry registry) {
        this.registry = registry;
    }

    @Override
    public boolean handle(AttackContext ctx) {
        String cardId = ctx.getAttacker().getCard().getId();
        String attackName = ctx.getAttack().getName();
        registry.forAttack(cardId, attackName).ifPresent(effect -> effect.modifyDamage(ctx));

        // Also fire modifyDamage for attack effects registered under the attacker's tool (e.g. G Booster).
        ar.edu.utn.frc.tup.piii.models.TrainerCard tool = ctx.getAttacker().getAttachedTool();
        if (tool != null && tool.getId() != null) {
            registry.forAttack(tool.getId(), attackName).ifPresent(effect -> effect.modifyDamage(ctx));
        }

        // Attacker's Pokémon Tool passive modifier (e.g. Muscle Band: +20 before W/R)
        if (tool != null && tool.getId() != null) {
            registry.forPassive(tool.getId())
                    .ifPresent(pe -> ctx.addBonusDamage(pe.modifyAttackerBonus(ctx)));
        }
        // G27 (Cheering Bone): scan ALL of the attacker's player's in-play Pokémon for
        // ally-attack-bonus passives (skipped while the holder's Abilities are suppressed).
        ar.edu.utn.frc.tup.piii.engine.state.GameState.PlayerState attackingPlayer =
                ctx.getState().getPlayer1().getPlayerId().equals(ctx.getAttackingPlayerId())
                        ? ctx.getState().getPlayer1()
                        : ctx.getState().getPlayer2();
        java.util.stream.Stream.concat(
                        java.util.stream.Stream.of(attackingPlayer.getActivePokemon()),
                        attackingPlayer.getBench().stream())
                .filter(java.util.Objects::nonNull)
                .filter(holder -> holder.getCard() != null && holder.getCard().getId() != null)
                .filter(holder -> !ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives
                        .abilitiesSuppressed(holder, ctx.getState()))
                .forEach(holder -> registry.forPassive(holder.getCard().getId())
                        .ifPresent(pe -> ctx.addBonusDamage(pe.allyAttackBonus(holder, ctx))));

        // Consume self-set next-turn attack boost (e.g. Adrenalash)
        int boost = ctx.getAttacker().getNextTurnAttackBoost();
        if (boost > 0) {
            ctx.addBonusDamage(boost);
            ctx.getAttacker().setNextTurnAttackBoost(0);
        }
        return true;
    }
}
