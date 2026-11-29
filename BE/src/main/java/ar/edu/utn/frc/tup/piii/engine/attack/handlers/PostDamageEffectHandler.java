package ar.edu.utn.frc.tup.piii.engine.attack.handlers;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;

public class PostDamageEffectHandler implements AttackHandler {

    private final EffectRegistry registry;

    public PostDamageEffectHandler(EffectRegistry registry) {
        this.registry = registry;
    }

    @Override
    public boolean handle(AttackContext ctx) {
        String cardId = ctx.getAttacker().getCard().getId();
        String attackName = ctx.getAttack().getName();
        registry.forAttack(cardId, attackName).ifPresent(effect -> effect.applyAfterDamage(ctx));

        // Also fire attack effects registered under the attacker's attached tool (e.g. G Booster).
        TrainerCard attackerTool = ctx.getAttacker().getAttachedTool();
        if (attackerTool != null) {
            registry.forAttack(attackerTool.getId(), attackName)
                    .ifPresent(effect -> effect.applyAfterDamage(ctx));
        }

        // H-A: afterDamagedByAttack — fire on defender's passive after damage counters applied
        if (ctx.getFinalDamage() > 0) {
            String defCardId = ctx.getDefender().getCard().getId();
            if (defCardId != null) {
                registry.forPassive(defCardId)
                        .ifPresent(pe -> pe.afterDamagedByAttack(ctx.getDefender(), ctx));
            }
        }

        PokemonCard defender = (PokemonCard) ctx.getDefender().getCard();
        if (defender.getHp() != null && ctx.getDefender().getDamageCounters() * 10 >= defender.getHp()) {
            String defenderPlayerId = ctx.getState().getPlayer1().getPlayerId().equals(ctx.getAttackingPlayerId())
                    ? ctx.getState().getPlayer2().getPlayerId()
                    : ctx.getState().getPlayer1().getPlayerId();
            PokemonInPlay koTarget = ctx.getDefender();

            // G29 (Guts): give the defender's passive a chance to intercept the KO before prizes
            // are taken. If interceptFatalDamage returns true, the KO is cancelled — damage counters
            // have been adjusted by the hook so remaining HP = 10, and we skip resolveKnockout.
            String defCardIdPre = koTarget.getCard() != null ? koTarget.getCard().getId() : null;
            boolean koIntercepted = defCardIdPre != null && registry.forPassive(defCardIdPre)
                    .map(pe -> pe.interceptFatalDamage(koTarget, ctx))
                    .orElse(false);
            if (koIntercepted) {
                return true;
            }

            // Save tool reference before resolveKnockout discards it.
            TrainerCard koTool = koTarget.getAttachedTool();
            // G20 (Retribution): record the KO-by-attack on the defender owner's tracker.
            var defenderPlayer = ctx.getState().getPlayer1().getPlayerId().equals(defenderPlayerId)
                    ? ctx.getState().getPlayer1()
                    : ctx.getState().getPlayer2();
            if (defender.getName() != null) {
                defenderPlayer.getKoedByOpponentAttackLastTurn().add(defender.getName());
            }

            if (ctx.getState().isInteractiveSetup()) {
                // Reversal Trigger (bw10-86): fire on-KO hook on the defender's tool passive.
                if (koTool != null) {
                    registry.forPassive(koTool.getId())
                            .ifPresent(pe -> pe.onKnockoutByOpponentAttack(koTarget, ctx.getState()));
                }
                // G27: fire on-KO hook on the KO'd Pokémon's OWN card passive
                if (koTarget.getCard() != null && koTarget.getCard().getId() != null) {
                    registry.forPassive(koTarget.getCard().getId())
                            .ifPresent(pe -> pe.onKnockoutByOpponentAttack(koTarget, ctx.getState()));
                }
                // Coordinate (possibly simultaneous, e.g. recoil) knockouts and promotions in a
                // single pass. resolveKnockoutsSimultaneous re-derives KO status from damage
                // counters, so it must be the only call that nulls out an active Pokémon here —
                // an earlier individual resolveKnockout() call would null the active before this
                // re-check runs, making it see "no KO" and silently skip creating the
                // CHOOSE_ACTIVE_PROMOTION decision (the player would be stuck with active == null
                // and no way to promote a benched Pokémon).
                ctx.getKnockoutResolver().resolveKnockoutsSimultaneous(ctx.getState(), ctx::addEvent);
            } else {
                ctx.getKnockoutResolver().resolveKnockout(ctx.getState(), defenderPlayerId, ctx::addEvent);
                // Reversal Trigger (bw10-86): fire on-KO hook on the defender's tool passive.
                if (koTool != null) {
                    registry.forPassive(koTool.getId())
                            .ifPresent(pe -> pe.onKnockoutByOpponentAttack(koTarget, ctx.getState()));
                }
                // G27: fire on-KO hook on the KO'd Pokémon's OWN card passive
                if (koTarget.getCard() != null && koTarget.getCard().getId() != null) {
                    registry.forPassive(koTarget.getCard().getId())
                            .ifPresent(pe -> pe.onKnockoutByOpponentAttack(koTarget, ctx.getState()));
                }
                // G27: on-KO hooks may have knocked out the ATTACKER. Resolve that knockout.
                PokemonInPlay attackerPip = ctx.getAttacker();
                if (attackerPip != null && attackerPip.getCard() instanceof PokemonCard atkCard
                        && atkCard.getHp() != null
                        && attackerPip.getDamageCounters() * 10 >= atkCard.getHp()) {
                    ctx.getKnockoutResolver().resolveKnockout(
                            ctx.getState(), ctx.getAttackingPlayerId(), ctx::addEvent);
                }
            }
        }
        return true;
    }
}
