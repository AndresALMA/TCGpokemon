package ar.edu.utn.frc.tup.piii.engine.effects.primitives;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.util.List;
import java.util.Objects;

/** Healing effects and bonus-damage modifiers (both adjust attack outcomes). */
final class HealBonusPrimitives {

    private HealBonusPrimitives() {}

    // ── Healing ──────────────────────────────────────────────────────────────

    static void healSelf(AttackContext ctx, int amount) {
        PokemonInPlay pip = ctx.getAttacker();
        pip.setDamageCounters(Math.max(0, pip.getDamageCounters() - amount / 10));
    }

    static void healSelfAll(AttackContext ctx) {
        ctx.getAttacker().setDamageCounters(0);
    }

    static void healSelfAndClearStatus(AttackContext ctx, int amount) {
        healSelf(ctx, amount);
        if (ctx.getAttacker().getStatusConditions() != null) {
            ctx.getAttacker().getStatusConditions().clearAll();
        }
    }

    static void healAll(AttackContext ctx, int amount) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        if (player.getActivePokemon() != null) PrimitivesSupport.healPip(player.getActivePokemon(), amount);
        player.getBench().forEach(p -> PrimitivesSupport.healPip(p, amount));
    }

    static void healAllBenched(AttackContext ctx, int amount) {
        PrimitivesSupport.attackingPlayer(ctx).getBench().forEach(pip -> PrimitivesSupport.healPip(pip, amount));
    }

    static void healOneOfYourPokemon(AttackContext ctx, int amount) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        Integer idx = ctx.getAttackTargetBenchIndex();
        PokemonInPlay target;
        if (idx == null || idx < 0) {
            target = player.getActivePokemon();
        } else {
            List<PokemonInPlay> bench = player.getBench();
            if (idx >= bench.size()) return;
            target = bench.get(idx);
        }
        if (target != null) target.setDamageCounters(Math.max(0, target.getDamageCounters() - amount / 10));
    }

    static void healSelfEqualToDamageDealt(AttackContext ctx) {
        int healed = ctx.getFinalDamage() / 10;
        PokemonInPlay self = ctx.getAttacker();
        self.setDamageCounters(Math.max(0, self.getDamageCounters() - healed));
    }

    // ── Bonus damage modifiers ───────────────────────────────────────────────

    static void bonusDamageIfDefendingIsTeamPlasma(AttackContext ctx, int bonus) {
        if (ctx.getDefender().getCard() instanceof PokemonCard pc
                && pc.getSubtypes() != null && pc.getSubtypes().contains("Team Plasma")) {
            ctx.addBonusDamage(bonus);
        }
    }

    static void bonusDamageIfDefendingIsEX(AttackContext ctx, int bonus) {
        if (ctx.getDefender().getCard() instanceof PokemonCard pc && pc.isEx()) {
            ctx.addBonusDamage(bonus);
        }
    }

    static void bonusDamageIfDefendingIsType(AttackContext ctx, EnergyType type, int bonus) {
        if (ctx.getDefender().getCard() instanceof PokemonCard pc
                && pc.getTypes() != null
                && pc.getTypes().stream().anyMatch(t -> t.equalsIgnoreCase(PrimitivesSupport.energyTypeToPokeTypeName(type)))) {
            ctx.addBonusDamage(bonus);
        }
    }

    static void bonusDamagePerEnergyOnDefending(AttackContext ctx, int bonus) {
        ctx.addBonusDamage(bonus * ctx.getDefender().getAttachedEnergies().size());
    }

    static void bonusDamagePerDamageCounterOnDefender(AttackContext ctx, int bonus) {
        ctx.addBonusDamage(bonus * ctx.getDefender().getDamageCounters());
    }

    static void bonusDamageIfDefenderHasDamageCounters(AttackContext ctx, int bonus) {
        if (ctx.getDefender().getDamageCounters() > 0) ctx.addBonusDamage(bonus);
    }

    static void bonusDamageIfSelfHasDamageCounters(AttackContext ctx, int bonus) {
        if (ctx.getAttacker().getDamageCounters() > 0) ctx.addBonusDamage(bonus);
    }

    static void bonusDamageIfSameHandCount(AttackContext ctx, int bonus) {
        int h1 = ctx.getState().getPlayer1().getHand().size();
        int h2 = ctx.getState().getPlayer2().getHand().size();
        if (h1 == h2) ctx.addBonusDamage(bonus);
    }

    static void bonusDamagePerOpponentBenchedCount(AttackContext ctx, int bonusPerBench) {
        ctx.addBonusDamage(bonusPerBench * PrimitivesSupport.defendingPlayer(ctx).getBench().size());
    }

    static void bonusDamageIfAnySupporterPlayedThisTurn(AttackContext ctx, int bonus) {
        if (PrimitivesSupport.attackingPlayer(ctx).getLastSupporterPlayedThisTurn() != null) {
            ctx.addBonusDamage(bonus);
        }
    }

    static void bonusDamagePerDistinctBasicEnergyType(AttackContext ctx, int bonus) {
        long distinct = ctx.getAttacker().getAttachedEnergies().stream()
                .filter(c -> c instanceof EnergyCard ec && ec.getEnergyType() != EnergyType.SPECIAL)
                .map(ar.edu.utn.frc.tup.piii.models.Card::getName)
                .filter(Objects::nonNull)
                .distinct()
                .count();
        ctx.addBonusDamage((int) (bonus * distinct));
    }

    static void bonusDamageIfHasTool(AttackContext ctx, int bonus) {
        if (ctx.getAttacker().getAttachedTool() != null) ctx.addBonusDamage(bonus);
    }

    static void bonusDamagePerDamageCounterOnSelf(AttackContext ctx, int bonus) {
        ctx.addBonusDamage(bonus * ctx.getAttacker().getDamageCounters());
    }

    static void bonusDamageIfSupporterPlayedThisTurn(AttackContext ctx, String name, int bonus) {
        String played = PrimitivesSupport.attackingPlayer(ctx).getLastSupporterPlayedThisTurn();
        if (played != null && played.equalsIgnoreCase(name)) ctx.addBonusDamage(bonus);
    }

    static void bonusDamageIfMorePrizesThanOpponent(AttackContext ctx, int bonus) {
        int myPrizes = PrimitivesSupport.attackingPlayer(ctx).getPrizeCards().size();
        int oppPrizes = PrimitivesSupport.defendingPlayer(ctx).getPrizeCards().size();
        if (myPrizes > oppPrizes) ctx.addBonusDamage(bonus);
    }

    static void bonusDamageIfNamedPokemonOnBench(AttackContext ctx, String name, int bonus) {
        boolean found = PrimitivesSupport.attackingPlayer(ctx).getBench().stream()
                .filter(Objects::nonNull)
                .anyMatch(pip -> pip.getCard() != null && name.equalsIgnoreCase(pip.getCard().getName()));
        if (found) ctx.addBonusDamage(bonus);
    }

    static void bonusDamageIfSelfRemainingHpIs(AttackContext ctx, int hp, int bonus) {
        if (DamagePrimitives.selfRemainingHp(ctx) == hp) ctx.addBonusDamage(bonus);
    }

    @SafeVarargs
    static void bonusDamageAndMultiStatusIfHandEmpty(AttackContext ctx, int bonus,
            java.util.function.Consumer<AttackContext>... effects) {
        if (PrimitivesSupport.attackingPlayer(ctx).getHand().isEmpty()) {
            ctx.addBonusDamage(bonus);
            for (var effect : effects) effect.accept(ctx);
        }
    }

    static void ignoreResistance(AttackContext ctx) {
        ctx.setIgnoreResistance(true);
    }

    static void ignoreWeakness(AttackContext ctx) {
        ctx.setIgnoreWeakness(true);
    }

    static void selfAttackBoostNextTurn(AttackContext ctx, int amount) {
        ctx.getAttacker().setNextTurnAttackBoost(ctx.getAttacker().getNextTurnAttackBoost() + amount);
    }

    static void optionalBoostBonus(AttackContext ctx, int bonus) {
        if (Boolean.TRUE.equals(ctx.getOptionalEffectOptIn())) ctx.addBonusDamage(bonus);
    }

    static void optionalBoostSelfDamage(AttackContext ctx, int selfDmg) {
        if (Boolean.TRUE.equals(ctx.getOptionalEffectOptIn())) DamagePrimitives.damageSelf(ctx, selfDmg);
    }
}
