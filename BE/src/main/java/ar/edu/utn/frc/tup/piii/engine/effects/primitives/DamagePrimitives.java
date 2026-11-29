package ar.edu.utn.frc.tup.piii.engine.effects.primitives;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** Damage counter placement, spread, overrides, and KO mechanics. */
final class DamagePrimitives {

    private DamagePrimitives() {}

    static void overrideBaseDamage(AttackContext ctx, int value) {
        ctx.setBaseDamageOverride(value);
    }

    static void damageSelf(AttackContext ctx, int amount) {
        ctx.getAttacker().setDamageCounters(ctx.getAttacker().getDamageCounters() + amount / 10);
    }

    static void damageEachBothSidesBenched(AttackContext ctx, int amount) {
        int counters = amount / 10;
        PrimitivesSupport.attackingPlayer(ctx).getBench().forEach(pip -> pip.setDamageCounters(pip.getDamageCounters() + counters));
        PrimitivesSupport.defendingPlayer(ctx).getBench().forEach(pip -> pip.setDamageCounters(pip.getDamageCounters() + counters));
        ctx.getKnockoutResolver().resolveBenchKnockouts(ctx.getState(), ctx.getAttackingPlayerId(), ctx::addEvent);
        ctx.getKnockoutResolver().resolveBenchKnockouts(ctx.getState(), PrimitivesSupport.defendingPlayerId(ctx), ctx::addEvent);
    }

    static void damageEachOpponentBenched(AttackContext ctx, int amount) {
        int counters = amount / 10;
        PrimitivesSupport.defendingPlayer(ctx).getBench().forEach(pip ->
                pip.setDamageCounters(pip.getDamageCounters() + counters));
        ctx.getKnockoutResolver().resolveBenchKnockouts(ctx.getState(), PrimitivesSupport.defendingPlayerId(ctx), ctx::addEvent);
    }

    static void damageEachOpponentPokemon(AttackContext ctx, int amount) {
        int counters = amount / 10;
        GameState.PlayerState defender = PrimitivesSupport.defendingPlayer(ctx);
        if (defender.getActivePokemon() != null) {
            defender.getActivePokemon().setDamageCounters(defender.getActivePokemon().getDamageCounters() + counters);
        }
        defender.getBench().forEach(pip -> pip.setDamageCounters(pip.getDamageCounters() + counters));
        ctx.getKnockoutResolver().resolveBenchKnockouts(ctx.getState(), PrimitivesSupport.defendingPlayerId(ctx), ctx::addEvent);
    }

    static void damageEachOwnBenched(AttackContext ctx, int amount) {
        int counters = amount / 10;
        PrimitivesSupport.attackingPlayer(ctx).getBench().forEach(pip ->
                pip.setDamageCounters(pip.getDamageCounters() + counters));
        ctx.getKnockoutResolver().resolveBenchKnockouts(ctx.getState(), ctx.getAttackingPlayerId(), ctx::addEvent);
    }

    static void damageSingleBenchTarget(AttackContext ctx, int damage) {
        if (ctx.getAttackTargetBenchIndex() == null) {
            throw new RuleViolationException("attackTargetBenchIndex required for bench-targeting attack");
        }
        GameState.PlayerState opp = PrimitivesSupport.defendingPlayer(ctx);
        List<PokemonInPlay> bench = opp.getBench();
        if (ctx.getAttackTargetBenchIndex() < 0 || ctx.getAttackTargetBenchIndex() >= bench.size()) {
            throw new RuleViolationException("Invalid attackTargetBenchIndex: " + ctx.getAttackTargetBenchIndex());
        }
        PokemonInPlay target = bench.get(ctx.getAttackTargetBenchIndex());
        target.setDamageCounters(target.getDamageCounters() + damage / 10);
        ctx.getKnockoutResolver().resolveBenchKnockouts(ctx.getState(), PrimitivesSupport.defendingPlayerId(ctx), ctx::addEvent);
    }

    static void damageTwoBenchTargets(AttackContext ctx, int damage) {
        if (ctx.getAttackTargetBenchIndex() == null) {
            throw new RuleViolationException("attackTargetBenchIndex required for damageTwoBenchTargets");
        }
        GameState.PlayerState opp = PrimitivesSupport.defendingPlayer(ctx);
        List<PokemonInPlay> bench = opp.getBench();
        if (ctx.getAttackTargetBenchIndex() >= 0 && ctx.getAttackTargetBenchIndex() < bench.size()) {
            PokemonInPlay t1 = bench.get(ctx.getAttackTargetBenchIndex());
            t1.setDamageCounters(t1.getDamageCounters() + damage / 10);
        }
        if (ctx.getAttackSecondTargetBenchIndex() != null
                && ctx.getAttackSecondTargetBenchIndex() >= 0
                && ctx.getAttackSecondTargetBenchIndex() < bench.size()) {
            PokemonInPlay t2 = bench.get(ctx.getAttackSecondTargetBenchIndex());
            t2.setDamageCounters(t2.getDamageCounters() + damage / 10);
        }
        ctx.getKnockoutResolver().resolveBenchKnockouts(ctx.getState(), PrimitivesSupport.defendingPlayerId(ctx), ctx::addEvent);
    }

    static void damageTwoOpponentTargets(AttackContext ctx, int damage) {
        GameState.PlayerState opp = PrimitivesSupport.defendingPlayer(ctx);
        PrimitivesSupport.applyCounterDamageToTarget(opp, ctx.getAttackTargetBenchIndex(), damage);
        PrimitivesSupport.applyCounterDamageToTarget(opp, ctx.getAttackSecondTargetBenchIndex(), damage);
        ctx.getKnockoutResolver().resolveBenchKnockouts(ctx.getState(), PrimitivesSupport.defendingPlayerId(ctx), ctx::addEvent);
    }

    static void damageBenchTargetIfHasCounters(AttackContext ctx, int damage) {
        GameState.PlayerState opp = PrimitivesSupport.defendingPlayer(ctx);
        Integer idx = ctx.getAttackTargetBenchIndex();
        if (idx == null || idx < 0 || idx >= opp.getBench().size()) return;
        PokemonInPlay target = opp.getBench().get(idx);
        if (target == null || target.getDamageCounters() == 0) return;
        target.setDamageCounters(target.getDamageCounters() + damage / 10);
        ctx.getKnockoutResolver().resolveBenchKnockouts(ctx.getState(), PrimitivesSupport.defendingPlayerId(ctx), ctx::addEvent);
    }

    static void putDamageCountersOnAllOpponentPokemon(AttackContext ctx, int counters) {
        GameState.PlayerState opp = PrimitivesSupport.defendingPlayer(ctx);
        if (opp.getActivePokemon() != null) {
            PokemonInPlay active = opp.getActivePokemon();
            active.setDamageCounters(active.getDamageCounters() + counters);
        }
        for (PokemonInPlay benched : opp.getBench()) {
            if (benched != null) benched.setDamageCounters(benched.getDamageCounters() + counters);
        }
        ctx.getKnockoutResolver().resolveBenchKnockouts(ctx.getState(), PrimitivesSupport.defendingPlayerId(ctx), ctx::addEvent);
    }

    static void setBothActivesToTenHpRemaining(AttackContext ctx) {
        PrimitivesSupport.reduceActiveToTenHp(PrimitivesSupport.attackingPlayer(ctx));
        PrimitivesSupport.reduceActiveToTenHp(PrimitivesSupport.defendingPlayer(ctx));
        ctx.getKnockoutResolver().resolveBenchKnockouts(ctx.getState(), PrimitivesSupport.defendingPlayerId(ctx), ctx::addEvent);
    }

    static void setBothActivesRemainingHpTo10(AttackContext ctx) {
        for (PokemonInPlay pip : List.of(ctx.getAttacker(), ctx.getDefender())) {
            if (!(pip.getCard() instanceof PokemonCard pc) || pc.getHp() == null) continue;
            int target = (pc.getHp() - 10) / 10;
            if (pip.getDamageCounters() < target) pip.setDamageCounters(target);
        }
    }

    static void delayedDamageCountersOnDefenderEndOfNextTurn(AttackContext ctx, int counters) {
        PokemonInPlay defender = ctx.getDefender();
        defender.setPendingDamageCountersEndOfTurn(defender.getPendingDamageCountersEndOfTurn() + counters);
    }

    static int selfDamageCounters(AttackContext ctx) {
        return ctx.getAttacker().getDamageCounters();
    }

    static int defenderDamageCounters(AttackContext ctx) {
        return ctx.getDefender().getDamageCounters();
    }

    static int selfRemainingHp(AttackContext ctx) {
        if (!(ctx.getAttacker().getCard() instanceof PokemonCard pc) || pc.getHp() == null) return 0;
        return pc.getHp() - ctx.getAttacker().getDamageCounters() * 10;
    }

    static void distributeCountersBySelectedTokens(AttackContext ctx, int counters) {
        GameState.PlayerState opponent = PrimitivesSupport.defendingPlayer(ctx);
        List<String> tokens = ctx.getSelectedCardIds() != null ? ctx.getSelectedCardIds() : List.of();
        if (tokens.size() != counters) {
            throw new RuleViolationException("Psypower requires exactly " + counters + " target tokens");
        }
        for (String token : tokens) {
            PokemonInPlay target = PrimitivesSupport.resolveOpponentToken(opponent, token);
            target.setDamageCounters(target.getDamageCounters() + 1);
        }
        ctx.getKnockoutResolver().resolveBenchKnockouts(ctx.getState(), PrimitivesSupport.defendingPlayerId(ctx), ctx::addEvent);
    }

    static void damagePerExcessEnergyOfType(AttackContext ctx, EnergyType energyType, int cost, int bonusPerExcess) {
        long attached = ctx.getAttacker().getAttachedEnergies().stream()
                .filter(c -> c instanceof EnergyCard ec && ec.getEnergyType() == energyType)
                .count();
        int excess = (int) Math.max(0, attached - cost);
        if (excess > 0) ctx.addBonusDamage(excess * bonusPerExcess);
    }

    static void knockOutDefenderIfAsleep(AttackContext ctx) {
        PokemonInPlay defender = ctx.getDefender();
        if (defender.getStatusConditions().getExclusiveCondition() != ExclusiveStatusCondition.ASLEEP) return;
        if (!(defender.getCard() instanceof PokemonCard pc) || pc.getHp() == null) return;
        defender.setDamageCounters(pc.getHp() / 10);
    }

    static void knockOutDefenderIfTeamPlasma(AttackContext ctx) {
        PokemonInPlay defender = ctx.getDefender();
        if (!(defender.getCard() instanceof PokemonCard pc) || pc.getHp() == null) return;
        if (pc.getSubtypes() == null || !pc.getSubtypes().contains("Team Plasma")) return;
        defender.setDamageCounters(pc.getHp() / 10);
    }

    static void minusDamagePerDefenderRetreatCost(AttackContext ctx, int base, int per) {
        int retreat = 0;
        if (ctx.getDefender().getCard() instanceof PokemonCard pc && pc.getRetreatCost() != null) {
            retreat = pc.getRetreatCost().size();
        }
        overrideBaseDamage(ctx, Math.max(0, base - per * retreat));
    }

    static void overrideBaseDamageIfSelfRemainingHpAtMost(AttackContext ctx, int threshold, int value) {
        if (selfRemainingHp(ctx) <= threshold) overrideBaseDamage(ctx, value);
    }

    static void reduceDamageByDefenderColorlessRetreatCost(AttackContext ctx, int reductionPerColorless) {
        if (!(ctx.getDefender().getCard() instanceof PokemonCard pc)) return;
        int count = (pc.getRetreatCost() == null) ? 0
                : (int) pc.getRetreatCost().stream().filter(e -> "Colorless".equalsIgnoreCase(e)).count();
        ctx.addBonusDamage(-reductionPerColorless * count);
    }

    static void discard5FromDeckAndDamage80PerRetreatCost4Pokemon(AttackContext ctx) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        int count = 0;
        for (int i = 0; i < 5 && !player.getDeck().isEmpty(); i++) {
            Card c = player.getDeck().remove(0);
            player.getDiscardPile().add(c);
            if (c instanceof PokemonCard pc && pc.getRetreatCost() != null && pc.getRetreatCost().size() == 4) {
                count++;
            }
        }
        overrideBaseDamage(ctx, 80 * count);
    }

    static void baseDamageTimesOpponentHandTrainerCount(AttackContext ctx, int damagePerTrainer) {
        long trainerCount = PrimitivesSupport.defendingPlayer(ctx).getHand().stream()
                .filter(c -> c instanceof ar.edu.utn.frc.tup.piii.models.TrainerCard)
                .count();
        overrideBaseDamage(ctx, (int) (damagePerTrainer * trainerCount));
    }

    static void doNothingIfSelfEvolvedThisTurn(AttackContext ctx) {
        if (ctx.getAttacker().getTurnsInPlay() == 0) overrideBaseDamage(ctx, 0);
    }

    static void doNothingIfOwnTeamPlasmaInPlay(AttackContext ctx) {
        GameState.PlayerState me = PrimitivesSupport.attackingPlayer(ctx);
        boolean hasPlasma = Stream.concat(Stream.ofNullable(me.getActivePokemon()), me.getBench().stream())
                .filter(Objects::nonNull)
                .anyMatch(pip -> pip.getCard() instanceof PokemonCard pc
                        && pc.getSubtypes() != null && pc.getSubtypes().contains("Team Plasma"));
        if (hasPlasma) overrideBaseDamage(ctx, 0);
    }

    static void requiresSelfConfusedOrDoNothing(AttackContext ctx) {
        if (ctx.getAttacker().getStatusConditions().getExclusiveCondition()
                != ExclusiveStatusCondition.CONFUSED) {
            overrideBaseDamage(ctx, 0);
            ctx.setBonusDamage(0);
        }
    }

    static void bonusPrizeIfKO(AttackContext ctx, int extra) {
        PokemonInPlay defender = ctx.getDefender();
        if (!(defender.getCard() instanceof PokemonCard pc) || pc.getHp() == null) return;
        if (defender.getDamageCounters() * 10 >= pc.getHp()) {
            GameState.PlayerState attacker = PrimitivesSupport.attackingPlayer(ctx);
            int toTake = Math.min(extra, attacker.getPrizeCards().size());
            for (int i = 0; i < toTake; i++) attacker.getHand().add(attacker.getPrizeCards().remove(0));
        }
    }
}
