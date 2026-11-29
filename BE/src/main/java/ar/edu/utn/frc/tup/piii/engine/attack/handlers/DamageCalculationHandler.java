package ar.edu.utn.frc.tup.piii.engine.attack.handlers;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.events.AttackedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.DamageDealtEvent;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;

import java.time.Instant;
import java.util.stream.Stream;

public class DamageCalculationHandler implements AttackHandler {

    private final EffectRegistry registry;

    public DamageCalculationHandler(EffectRegistry registry) {
        this.registry = registry;
    }

    @Override
    public boolean handle(AttackContext ctx) {
        // Silver Mirror (bw10-89): if the defender's tool grants full immunity, cancel attack.
        TrainerCard defTool = ctx.getDefender().getAttachedTool();
        if (defTool != null) {
            boolean immune = registry.forPassive(defTool.getId())
                    .map(pe -> pe.immuneToAttack(ctx))
                    .orElse(false);
            if (immune) {
                ctx.setFinalDamage(0);
                return false;
            }
        }

        int baseDamage = ctx.getBaseDamageOverride() != null
                ? ctx.getBaseDamageOverride()
                : parseDamage(ctx.getAttack().getDamage());
        PokemonCard attacker = (PokemonCard) ctx.getAttacker().getCard();
        PokemonCard defender = (PokemonCard) ctx.getDefender().getCard();
        // P-8: Iris — add bonus damage per opponent Prize card taken this turn
        GameState.PlayerState attackingPlayer = ctx.getState().getPlayer1().getPlayerId()
                .equals(ctx.getAttackingPlayerId())
                ? ctx.getState().getPlayer1()
                : ctx.getState().getPlayer2();
        if (attackingPlayer.getBonusDamagePerOpponentPrizeTaken() > 0) {
            GameState.PlayerState defendingPlayer = ctx.getState().getPlayer1().getPlayerId()
                    .equals(ctx.getAttackingPlayerId())
                    ? ctx.getState().getPlayer2()
                    : ctx.getState().getPlayer1();
            int prizesTaken = 6 - defendingPlayer.getPrizeCards().size();
            ctx.addBonusDamage(prizesTaken * attackingPlayer.getBonusDamagePerOpponentPrizeTaken());
        }
        int raw = baseDamage + ctx.getBonusDamage();

        // Stadium: Shadow Circle (xy1-126) removes Weakness for Darkness-energy Pokémon
        if (!ctx.isIgnoreWeaknessResistance() && isShadowCircleActive(ctx)) {
            ctx.setIgnoreWeakness(true);
        }

        // H-D: attacker's Active Pokémon passive may ignore defender's Resistance
        if (!ctx.isIgnoreResistance() && !ctx.isIgnoreWeaknessResistance()) {
            String atkCardId = ctx.getAttacker().getCard().getId();
            if (atkCardId != null) {
                registry.forPassive(atkCardId).ifPresent(pe -> {
                    if (pe.ignoresDefenderResistance(ctx)) ctx.setIgnoreResistance(true);
                });
            }
        }

        // H-E: any of defender's player's in-play Pokémon may suppress Weakness
        if (!ctx.isIgnoreWeakness() && !ctx.isIgnoreWeaknessResistance()) {
            GameState.PlayerState defenderPlayer = ctx.getState().getPlayer1().getPlayerId()
                    .equals(ctx.getAttackingPlayerId())
                    ? ctx.getState().getPlayer2()
                    : ctx.getState().getPlayer1();
            Stream.concat(Stream.of(defenderPlayer.getActivePokemon()), defenderPlayer.getBench().stream())
                    .filter(java.util.Objects::nonNull)
                    .forEach(holder -> {
                        if (holder.getCard() != null && holder.getCard().getId() != null) {
                            registry.forPassive(holder.getCard().getId()).ifPresent(pe -> {
                                if (pe.suppressesAllyWeakness(holder, ctx.getDefender(), ctx.getState())) {
                                    ctx.setIgnoreWeakness(true);
                                }
                            });
                        }
                    });
        }

        // S-3: defender's Pokémon Tool passive may suppress holder's own Weakness (e.g. Protective Goggles)
        if (!ctx.isIgnoreWeakness() && !ctx.isIgnoreWeaknessResistance() && defTool != null) {
            registry.forPassive(defTool.getId()).ifPresent(pe -> {
                if (pe.suppressesHolderWeakness(ctx)) ctx.setIgnoreWeakness(true);
            });
        }

        // G29 (sv3pt5-137 Porygon, Conversion 4): dynamic Weakness type override.
        // When set, the defender's Weakness type is replaced for this damage calculation only.
        // The multiplier (×2) is unchanged. Overrides the printed type: if the attacker's type
        // matches the override, weakness applies; if it only matched the printed type, it is suppressed.
        String weaknessOverride = ctx.getDefender().getWeaknessTypeOverride();
        if (weaknessOverride != null && !ctx.isIgnoreWeaknessResistance()) {
            String attackerType = (attacker.getTypes() != null && !attacker.getTypes().isEmpty())
                    ? attacker.getTypes().get(0) : null;
            boolean matchesOverride = weaknessOverride.equalsIgnoreCase(attackerType != null ? attackerType : "");
            // Check if weakness would normally apply (printed type matches attacker)
            boolean normalWeakness = !ctx.isIgnoreWeakness() && defender.getWeaknesses() != null
                    && defender.getWeaknesses().stream()
                            .anyMatch(w -> w.getType() != null && w.getType().equalsIgnoreCase(attackerType));
            if (matchesOverride && !normalWeakness) {
                // Override forces weakness that wouldn't normally apply.
                // Apply ×2 now (resistance may still apply downstream via calculateNoWeakness path).
                // We double raw here and suppress weakness in the damage calculator so it doesn't double again.
                raw = raw * 2;
                ctx.setIgnoreWeakness(true);
            } else if (!matchesOverride && normalWeakness) {
                // Override suppresses weakness that would normally apply.
                ctx.setIgnoreWeakness(true);
            }
            // If both or neither match: no change needed.
        }

        // G28 (sv3pt5-141 Kabutops, Ancient Way): scan the attacking player's in-play Pokémon
        // for a Weakness-multiplier override on the opponent's Active Pokémon (max wins, min 2).
        int weaknessMultiplier = Math.max(2, Stream.concat(
                        Stream.of(attackingPlayer.getActivePokemon()), attackingPlayer.getBench().stream())
                .filter(java.util.Objects::nonNull)
                .filter(holder -> holder.getCard() != null && holder.getCard().getId() != null)
                .filter(holder -> !ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives
                        .abilitiesSuppressed(holder, ctx.getState()))
                .mapToInt(holder -> registry.forPassive(holder.getCard().getId())
                        .map(pe -> pe.opponentActiveWeaknessMultiplier(holder, ctx))
                        .orElse(0))
                .max().orElse(0));

        int damage;
        if (ctx.isIgnoreWeaknessResistance() || (ctx.isIgnoreWeakness() && ctx.isIgnoreResistance())) {
            damage = Math.max(0, raw);
        } else if (ctx.isIgnoreWeakness()) {
            damage = ctx.getDmgCalc().calculateNoWeakness(attacker, defender, raw);
        } else if (ctx.isIgnoreResistance()) {
            // Use the 4-arg overload only on a real override, so the standard path keeps the
            // original 3-arg contract (tests stub/extend DamageCalculator against it).
            damage = weaknessMultiplier > 2
                    ? ctx.getDmgCalc().calculateNoResistance(attacker, defender, raw, weaknessMultiplier)
                    : ctx.getDmgCalc().calculateNoResistance(attacker, defender, raw);
        } else {
            damage = weaknessMultiplier > 2
                    ? ctx.getDmgCalc().calculate(attacker, defender, raw, weaknessMultiplier)
                    : ctx.getDmgCalc().calculate(attacker, defender, raw);
        }

        // Q-1: Withdraw / Defensive Posture — prevent all incoming damage next turn
        if (ctx.getDefender().isPreventAllIncomingDamageNextTurn()) {
            damage = 0;
        }

        // Q-7: Queen Press — prevent damage from Basic Pokémon next turn
        if (damage > 0 && ctx.getDefender().isPreventDamageFromBasicNextTurn()) {
            if (ctx.getAttacker().getCard() instanceof PokemonCard atkPc
                    && (atkPc.getStage() == null
                        || atkPc.getStage() == ar.edu.utn.frc.tup.piii.engine.enums.CardStage.BASIC)) {
                damage = 0;
            }
        }

        // P-8b (Batch 07): incoming damage reduction set by Moonblast/Barrier Attack
        int reduction = ctx.getDefender().getIncomingDamageReductionNextTurn();
        if (reduction > 0) {
            damage = Math.max(0, damage - reduction);
        }

        // Piercing flag (e.g. G Booster): bypass defender-side passive modifiers post-W/R.
        if (!ctx.isPiercing()) {
            // Defender's Pokémon Tool modifier (e.g. Hard Charm: -20 post-W/R)
            if (defTool != null) {
                final int beforeTool = damage;
                damage = registry.forPassive(defTool.getId())
                        .map(pe -> pe.modifyIncomingDamage(beforeTool, ctx))
                        .orElse(beforeTool);
            }

            // Defender's passive ability modifier (e.g. Fur Coat: -20 post-W/R)
            // G20 (Gastro Acid): skipped while the defender's Abilities are suppressed.
            String defCardId = ctx.getDefender().getCard().getId();
            if (defCardId != null && !ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives
                    .abilitiesSuppressed(ctx.getDefender(), ctx.getState())) {
                final int beforePassive = damage;
                damage = registry.forPassive(defCardId)
                        .map(pe -> pe.modifyIncomingDamage(beforePassive, ctx))
                        .orElse(beforePassive);
            }
        }

        damage = Math.max(0, damage);
        ctx.setBaseDamage(baseDamage);
        ctx.setFinalDamage(damage);

        ctx.addEvent(new AttackedEvent(ctx.getState().getGameId(), ctx.getAttackingPlayerId(),
                ctx.getState().getTurn(), Instant.now(), cardId(ctx.getAttacker()),
                ctx.getAttack().getName(), cardId(ctx.getDefender())));
        ctx.getDefender().setDamageCounters(ctx.getDefender().getDamageCounters() + damage / 10);
        ctx.addEvent(new DamageDealtEvent(ctx.getState().getGameId(), ctx.getAttackingPlayerId(),
                ctx.getState().getTurn(), Instant.now(), cardId(ctx.getDefender()), damage,
                ctx.getDefender().getDamageCounters()));
        return true;
    }

    private boolean isShadowCircleActive(AttackContext ctx) {
        TrainerCard stadium = ctx.getState().getStadium();
        if (stadium == null || !"xy1-126".equals(stadium.getId())) return false;
        // Shadow Circle only removes weakness for Pokémon with Darkness Energy attached
        PokemonInPlay defender = ctx.getDefender();
        return defender.getAttachedEnergies().stream()
                .anyMatch(e -> e.getName() != null && e.getName().contains("Darkness"));
    }

    private int parseDamage(String damageText) {
        if (damageText == null || damageText.isBlank()) return 0;
        String digits = damageText.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }

    private String cardId(PokemonInPlay pip) {
        return pip.getCard().getId() != null ? pip.getCard().getId() : pip.getCard().getName();
    }
}
