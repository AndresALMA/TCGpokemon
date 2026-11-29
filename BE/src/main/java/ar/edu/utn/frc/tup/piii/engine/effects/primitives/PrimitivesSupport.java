package ar.edu.utn.frc.tup.piii.engine.effects.primitives;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.events.StatusAppliedEvent;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.stream.Stream;

/** Shared package-private helpers used by all Primitives* classes. Not part of the public API. */
final class PrimitivesSupport {

    private PrimitivesSupport() {}

    static GameState.PlayerState attackingPlayer(AttackContext ctx) {
        String aid = ctx.getAttackingPlayerId();
        if (ctx.getState().getPlayer1().getPlayerId().equals(aid)) return ctx.getState().getPlayer1();
        if (ctx.getState().getPlayer2().getPlayerId().equals(aid)) return ctx.getState().getPlayer2();
        throw new RuleViolationException("Unknown attackingPlayerId: " + aid);
    }

    static GameState.PlayerState defendingPlayer(AttackContext ctx) {
        String aid = ctx.getAttackingPlayerId();
        if (ctx.getState().getPlayer1().getPlayerId().equals(aid)) return ctx.getState().getPlayer2();
        if (ctx.getState().getPlayer2().getPlayerId().equals(aid)) return ctx.getState().getPlayer1();
        throw new RuleViolationException("Unknown attackingPlayerId: " + aid);
    }

    static String defendingPlayerId(AttackContext ctx) {
        return defendingPlayer(ctx).getPlayerId();
    }

    static boolean isType(Card card, String typeName) {
        if (card == null || typeName == null || !"Energy".equals(card.getSupertype())) return false;
        String normalizedType = normalize(typeName);
        if (card instanceof EnergyCard energy && energy.getSubtypes() != null) {
            boolean subtypeMatches = energy.getSubtypes().stream()
                    .map(PrimitivesSupport::normalize).anyMatch(normalizedType::equals);
            if (subtypeMatches) return true;
        }
        return card.getName() != null && Arrays.stream(card.getName().split("[^A-Za-z]+"))
                .map(PrimitivesSupport::normalize).anyMatch(normalizedType::equals);
    }

    static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).trim();
    }

    static String energyTypeToPokeTypeName(EnergyType type) {
        String name = type.name();
        if (name.startsWith("BASIC_")) name = name.substring(6);
        String lower = name.toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    static boolean isBasicPokemonCard(PokemonCard pc) {
        return pc.getStage() == null || pc.getStage() == CardStage.BASIC;
    }

    static boolean matchesPokemonType(PokemonCard pc, EnergyType type) {
        if (pc.getTypes() == null) return false;
        String typeName = energyTypeToPokeTypeName(type);
        return pc.getTypes().stream().anyMatch(t -> t.equalsIgnoreCase(typeName));
    }

    static boolean isSpecialEnergy(EnergyCard e) {
        if (e.getSubtypes() == null) return false;
        return e.getSubtypes().stream().anyMatch(s -> "Special".equalsIgnoreCase(s.trim()));
    }

    static void shuffleAttackerDeck(AttackContext ctx) {
        GameState.PlayerState player = attackingPlayer(ctx);
        long seed = ctx.getState().getRngSeed() != null ? ctx.getState().getRngSeed() : 0L;
        Collections.shuffle(player.getDeck(), new Random(seed));
        ctx.getState().setRngSeed(seed + 1);
    }

    static void healPip(PokemonInPlay pip, int amount) {
        pip.setDamageCounters(Math.max(0, pip.getDamageCounters() - amount / 10));
    }

    static void applyCounterDamageToTarget(GameState.PlayerState opp, Integer index, int damage) {
        if (index == null) return;
        PokemonInPlay target;
        if (index == -1) {
            target = opp.getActivePokemon();
        } else if (index >= 0 && index < opp.getBench().size()) {
            target = opp.getBench().get(index);
        } else {
            return;
        }
        if (target == null) return;
        target.setDamageCounters(target.getDamageCounters() + damage / 10);
    }

    static void reduceActiveToTenHp(GameState.PlayerState player) {
        PokemonInPlay active = player.getActivePokemon();
        if (active == null || !(active.getCard() instanceof PokemonCard pc)) return;
        int remainingHp = pc.getHp() - active.getDamageCounters() * 10;
        if (remainingHp > 10) {
            active.setDamageCounters(active.getDamageCounters() + (remainingHp - 10) / 10);
        }
    }

    static void shufflePokemonIntoDeck(AttackContext ctx, GameState.PlayerState owner, PokemonInPlay pip) {
        owner.getDeck().add(pip.getCard());
        owner.getDeck().addAll(pip.getAttachedEnergies());
        owner.getDeck().addAll(pip.getAttachedTools());
        long seed = ctx.getState().getRngSeed() != null ? ctx.getState().getRngSeed() : 0L;
        Collections.shuffle(owner.getDeck(), new Random(seed));
        ctx.getState().setRngSeed(seed + 1);
    }

    static void publishStatus(AttackContext ctx, PokemonInPlay target, String ownerPlayerId, String statusName) {
        String cardId = target.getCard().getId() != null ? target.getCard().getId() : target.getCard().getName();
        ctx.addEvent(new StatusAppliedEvent(ctx.getState().getGameId(), ownerPlayerId,
                ctx.getState().getTurn(), Instant.now(), cardId, statusName));
    }

    static boolean isStatusBlocked(AttackContext ctx, PokemonInPlay target) {
        EffectRegistry registry = ctx.getEffectRegistry();
        if (registry == null) return false;
        GameState.PlayerState targetPlayer = defendingPlayer(ctx);
        return Stream.concat(Stream.of(targetPlayer.getActivePokemon()), targetPlayer.getBench().stream())
                .filter(java.util.Objects::nonNull)
                .anyMatch(holder -> {
                    if (holder.getCard() == null || holder.getCard().getId() == null) return false;
                    return registry.forPassive(holder.getCard().getId())
                            .map(pe -> pe.preventsSpecialConditionsFor(holder, target, ctx.getState()))
                            .orElse(false);
                });
    }

    static String firstSelected(AttackContext ctx) {
        return ctx.getSelectedCardIds() != null && !ctx.getSelectedCardIds().isEmpty()
                ? ctx.getSelectedCardIds().get(0) : null;
    }

    static PokemonInPlay resolveOpponentToken(GameState.PlayerState opponent, String token) {
        if ("ACTIVE".equals(token)) {
            if (opponent.getActivePokemon() == null) {
                throw new RuleViolationException("Opponent has no Active Pokémon");
            }
            return opponent.getActivePokemon();
        }
        if (token != null && token.startsWith("BENCH_")) {
            int idx = Integer.parseInt(token.substring("BENCH_".length()));
            if (idx < 0 || idx >= opponent.getBench().size()) {
                throw new RuleViolationException("Invalid bench token: " + token);
            }
            return opponent.getBench().get(idx);
        }
        throw new RuleViolationException("Unknown target token: " + token);
    }
}
