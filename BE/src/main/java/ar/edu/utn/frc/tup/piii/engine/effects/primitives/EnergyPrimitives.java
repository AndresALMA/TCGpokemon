package ar.edu.utn.frc.tup.piii.engine.effects.primitives;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Stream;

/** Energy discard, attachment, movement, and retrieval operations. */
final class EnergyPrimitives {

    private EnergyPrimitives() {}

    static void discardOneEnergy(AttackContext ctx) {
        List<Card> energies = ctx.getAttacker().getAttachedEnergies();
        if (!energies.isEmpty()) PrimitivesSupport.attackingPlayer(ctx).getDiscardPile().add(energies.remove(0));
    }

    static void discardAllEnergy(AttackContext ctx) {
        List<Card> energies = ctx.getAttacker().getAttachedEnergies();
        PrimitivesSupport.attackingPlayer(ctx).getDiscardPile().addAll(energies);
        energies.clear();
    }

    static void discardFirstTypedEnergy(AttackContext ctx, String typeName) {
        List<Card> energies = ctx.getAttacker().getAttachedEnergies();
        for (int i = 0; i < energies.size(); i++) {
            if (PrimitivesSupport.isType(energies.get(i), typeName)) {
                PrimitivesSupport.attackingPlayer(ctx).getDiscardPile().add(energies.remove(i));
                return;
            }
        }
        discardOneEnergy(ctx);
    }

    static void discardAllTypedEnergy(AttackContext ctx, String typeName) {
        List<Card> energies = ctx.getAttacker().getAttachedEnergies();
        List<Card> discard = PrimitivesSupport.attackingPlayer(ctx).getDiscardPile();
        energies.removeIf(c -> {
            if (PrimitivesSupport.isType(c, typeName)) { discard.add(c); return true; }
            return false;
        });
    }

    static void discardNEnergies(AttackContext ctx, int n) {
        List<Card> energies = ctx.getAttacker().getAttachedEnergies();
        List<Card> discard = PrimitivesSupport.attackingPlayer(ctx).getDiscardPile();
        int toRemove = Math.min(n, energies.size());
        for (int i = 0; i < toRemove; i++) discard.add(energies.remove(0));
    }

    static void discardSpecialEnergyFromDefender(AttackContext ctx) {
        GameState.PlayerState opp = PrimitivesSupport.defendingPlayer(ctx);
        List<Card> energies = ctx.getDefender().getAttachedEnergies();
        for (int i = 0; i < energies.size(); i++) {
            Card c = energies.get(i);
            if (c instanceof EnergyCard e && PrimitivesSupport.isSpecialEnergy(e)) {
                opp.getDiscardPile().add(energies.remove(i));
                return;
            }
        }
    }

    static void discardTypedEnergyFromDefender(AttackContext ctx, EnergyType type) {
        List<Card> energies = ctx.getDefender().getAttachedEnergies();
        for (int i = 0; i < energies.size(); i++) {
            Card c = energies.get(i);
            if (c instanceof EnergyCard ec && ec.getEnergyType() == type) {
                PrimitivesSupport.defendingPlayer(ctx).getDiscardPile().add(energies.remove(i));
                return;
            }
        }
    }

    static void discardAnyEnergyFromDefender(AttackContext ctx) {
        List<Card> energies = ctx.getDefender().getAttachedEnergies();
        if (!energies.isEmpty()) PrimitivesSupport.defendingPlayer(ctx).getDiscardPile().add(energies.remove(0));
    }

    static void discardNTypedEnergiesFromSelf(AttackContext ctx, EnergyType type, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        List<Card> energies = ctx.getAttacker().getAttachedEnergies();
        int discarded = 0;
        Iterator<Card> it = energies.iterator();
        while (it.hasNext() && discarded < n) {
            Card c = it.next();
            if (c instanceof EnergyCard ec && ec.getEnergyType() == type) {
                it.remove();
                player.getDiscardPile().add(ec);
                discarded++;
            }
        }
    }

    static void returnEnergiesOfTypeToHand(AttackContext ctx, EnergyType energyType, int count) {
        List<Card> energies = ctx.getAttacker().getAttachedEnergies();
        List<Card> toReturn = new ArrayList<>();
        for (int i = energies.size() - 1; i >= 0 && toReturn.size() < count; i--) {
            Card e = energies.get(i);
            if (e instanceof EnergyCard ec && ec.getEnergyType() == energyType) {
                toReturn.add(energies.remove(i));
            }
        }
        PrimitivesSupport.attackingPlayer(ctx).getHand().addAll(toReturn);
    }

    static void returnEnergyFromDefenderToOpponentHand(AttackContext ctx) {
        List<Card> energies = ctx.getDefender().getAttachedEnergies();
        if (energies.isEmpty()) return;
        PrimitivesSupport.defendingPlayer(ctx).getHand().add(energies.remove(0));
    }

    static void returnDefenderEnergiesToHandIfNamedKoedLastTurn(AttackContext ctx, String name) {
        GameState.PlayerState attacker = PrimitivesSupport.attackingPlayer(ctx);
        if (!attacker.getKoedByOpponentAttackLastTurn().contains(name)) return;
        GameState.PlayerState opponent = PrimitivesSupport.defendingPlayer(ctx);
        opponent.getHand().addAll(ctx.getDefender().getAttachedEnergies());
        ctx.getDefender().getAttachedEnergies().clear();
    }

    static void searchDeckForTypedEnergyAndAttachToSelf(AttackContext ctx, EnergyType type) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        for (int i = 0; i < player.getDeck().size(); i++) {
            Card c = player.getDeck().get(i);
            if (c instanceof EnergyCard ec && ec.getEnergyType() == type) {
                player.getDeck().remove(i);
                ctx.getAttacker().getAttachedEnergies().add(ec);
                PrimitivesSupport.shuffleAttackerDeck(ctx);
                return;
            }
        }
    }

    static void searchDeckForBasicEnergyAndAttachToAny(AttackContext ctx) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        for (int i = 0; i < player.getDeck().size(); i++) {
            Card c = player.getDeck().get(i);
            if (c instanceof EnergyCard ec && ec.getEnergyType() != EnergyType.SPECIAL) {
                player.getDeck().remove(i);
                PokemonInPlay target;
                Integer idx = ctx.getAttackTargetBenchIndex();
                if (idx == null || idx < 0) {
                    target = player.getActivePokemon();
                } else {
                    List<PokemonInPlay> bench = player.getBench();
                    target = idx < bench.size() ? bench.get(idx) : player.getActivePokemon();
                }
                if (target != null) target.getAttachedEnergies().add(ec);
                PrimitivesSupport.shuffleAttackerDeck(ctx);
                return;
            }
        }
    }

    static void searchDeckForTypedEnergyAndAttachToBenched(AttackContext ctx, EnergyType type, int benchIdx) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        List<PokemonInPlay> bench = player.getBench();
        if (benchIdx < 0 || benchIdx >= bench.size()) return;
        PokemonInPlay target = bench.get(benchIdx);
        Iterator<Card> it = player.getDeck().iterator();
        while (it.hasNext()) {
            Card c = it.next();
            if (c instanceof EnergyCard ec && ec.getEnergyType() == type) {
                it.remove();
                target.getAttachedEnergies().add(ec);
                PrimitivesSupport.shuffleAttackerDeck(ctx);
                return;
            }
        }
    }

    static void attachTypedEnergyFromDiscardToBenched(AttackContext ctx, EnergyType type) {
        Integer idx = ctx.getAttackTargetBenchIndex();
        if (idx == null) return;
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        List<PokemonInPlay> bench = player.getBench();
        if (idx < 0 || idx >= bench.size()) return;
        PokemonInPlay target = bench.get(idx);
        Iterator<Card> it = player.getDiscardPile().iterator();
        while (it.hasNext()) {
            Card c = it.next();
            if (c instanceof EnergyCard ec && ec.getEnergyType() == type) {
                it.remove();
                target.getAttachedEnergies().add(ec);
                return;
            }
        }
    }

    static void attachNTypedEnergyFromDiscardToSelf(AttackContext ctx, EnergyType type, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        int placed = 0;
        Iterator<Card> it = player.getDiscardPile().iterator();
        while (it.hasNext() && placed < n) {
            Card c = it.next();
            if (c instanceof EnergyCard ec && ec.getEnergyType() == type) {
                it.remove();
                ctx.getAttacker().getAttachedEnergies().add(ec);
                placed++;
            }
        }
    }

    static void retrieveNTypedEnergyFromDiscardToHand(AttackContext ctx, EnergyType type, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        int placed = 0;
        Iterator<Card> it = player.getDiscardPile().iterator();
        while (it.hasNext() && placed < n) {
            Card c = it.next();
            if (c instanceof EnergyCard ec && ec.getEnergyType() == type) {
                it.remove();
                player.getHand().add(ec);
                placed++;
            }
        }
    }

    static void moveTypedEnergyFromSelfToBenched(AttackContext ctx, EnergyType type) {
        Integer benchIdx = ctx.getAttackTargetBenchIndex();
        if (benchIdx == null) return;
        List<PokemonInPlay> bench = PrimitivesSupport.attackingPlayer(ctx).getBench();
        if (benchIdx < 0 || benchIdx >= bench.size() || bench.get(benchIdx) == null) return;
        List<Card> selfEnergies = ctx.getAttacker().getAttachedEnergies();
        for (int i = 0; i < selfEnergies.size(); i++) {
            Card c = selfEnergies.get(i);
            if (c instanceof EnergyCard ec && ec.getEnergyType() == type) {
                selfEnergies.remove(i);
                bench.get(benchIdx).getAttachedEnergies().add(ec);
                return;
            }
        }
    }

    static void moveTypedEnergyFromSelfToBenchTarget(AttackContext ctx, String typeWord) {
        Integer idx = ctx.getAttackTargetBenchIndex();
        if (idx == null) return;
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        if (idx < 0 || idx >= player.getBench().size()) return;
        PokemonInPlay target = player.getBench().get(idx);
        Iterator<Card> it = ctx.getAttacker().getAttachedEnergies().iterator();
        while (it.hasNext()) {
            Card c = it.next();
            if (c.getName() != null && c.getName().contains(typeWord)) {
                it.remove();
                target.getAttachedEnergies().add(c);
                return;
            }
        }
    }

    static void moveOpponentSpecialEnergiesBySelectedPairs(AttackContext ctx) {
        GameState.PlayerState opponent = PrimitivesSupport.defendingPlayer(ctx);
        List<String> pairs = ctx.getSelectedCardIds() != null ? ctx.getSelectedCardIds() : List.of();
        for (String pair : pairs) {
            int sep = pair.indexOf('>');
            if (sep <= 0) throw new ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException(
                    "Psyjamming selection must be 'energyId>TARGET': " + pair);
            String energyId = pair.substring(0, sep);
            PokemonInPlay to = PrimitivesSupport.resolveOpponentToken(opponent, pair.substring(sep + 1));
            PokemonInPlay from = Stream.concat(Stream.of(opponent.getActivePokemon()), opponent.getBench().stream())
                    .filter(java.util.Objects::nonNull)
                    .filter(pip -> pip.getAttachedEnergies().stream()
                            .anyMatch(e -> energyId.equals(e.getId())
                                    && e instanceof EnergyCard ec && ec.getEnergyType() == EnergyType.SPECIAL))
                    .findFirst()
                    .orElseThrow(() -> new ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException(
                            "No opponent Pokémon carries Special Energy: " + energyId));
            if (from == to) continue;
            Card energy = from.getAttachedEnergies().stream()
                    .filter(e -> energyId.equals(e.getId())).findFirst().orElseThrow();
            from.getAttachedEnergies().remove(energy);
            to.getAttachedEnergies().add(energy);
        }
    }

    static void discardTopOrAttachIfTypedEnergy(AttackContext ctx, EnergyType type) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        if (player.getDeck().isEmpty()) return;
        Card top = player.getDeck().remove(0);
        if (top instanceof EnergyCard ec && ec.getEnergyType() == type) {
            ctx.getAttacker().getAttachedEnergies().add(ec);
        } else {
            player.getDiscardPile().add(top);
        }
    }

    static void discardUpToNBasicWaterFromHandAndOverrideDamage(AttackContext ctx, int maxN, int damagePerCard) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        int discarded = 0;
        Iterator<Card> it = player.getHand().iterator();
        while (it.hasNext() && discarded < maxN) {
            Card c = it.next();
            if (c instanceof EnergyCard ec && ec.getEnergyType() == EnergyType.BASIC_WATER) {
                it.remove();
                player.getDiscardPile().add(ec);
                discarded++;
            }
        }
        DamagePrimitives.overrideBaseDamage(ctx, damagePerCard * discarded);
    }

    static void discardBasicTypedEnergyFromHandForDamage(AttackContext ctx, String typeWord, int max, int perCard) {
        GameState.PlayerState me = PrimitivesSupport.attackingPlayer(ctx);
        int discarded = 0;
        Iterator<Card> it = me.getHand().iterator();
        while (it.hasNext() && discarded < max) {
            Card c = it.next();
            if (c instanceof EnergyCard e
                    && e.getName() != null && e.getName().contains(typeWord)
                    && TrainerPrimitives.isBasicEnergy(e)) {
                it.remove();
                me.getDiscardPile().add(c);
                discarded++;
            }
        }
        DamagePrimitives.overrideBaseDamage(ctx, perCard * discarded);
    }

    static void discardSelectedOwnEnergiesTimesDamage(AttackContext ctx, int per) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        List<String> selected = ctx.getSelectedCardIds() != null ? ctx.getSelectedCardIds() : List.of();
        int discarded = 0;
        for (String id : selected) {
            PokemonInPlay holder = Stream.concat(Stream.of(player.getActivePokemon()), player.getBench().stream())
                    .filter(java.util.Objects::nonNull)
                    .filter(pip -> pip.getAttachedEnergies().stream().anyMatch(e -> id.equals(e.getId())))
                    .findFirst().orElse(null);
            if (holder == null) continue;
            Card energy = holder.getAttachedEnergies().stream()
                    .filter(e -> id.equals(e.getId())).findFirst().orElseThrow();
            holder.getAttachedEnergies().remove(energy);
            player.getDiscardPile().add(energy);
            discarded++;
        }
        DamagePrimitives.overrideBaseDamage(ctx, per * discarded);
    }

    static void flipNAttachWaterFromDiscardToBench(AttackContext ctx, int n) {
        int heads = CoinPrimitives.flipNHeads(ctx, n);
        if (heads <= 0) return;
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        List<String> water = player.getDiscardPile().stream()
                .filter(c -> c instanceof EnergyCard && c.getName() != null && c.getName().contains("Water"))
                .map(Card::getId)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        if (water.isEmpty() || player.getBench().isEmpty()) return;
        water.add("DONE");
        ctx.getState().setPendingDecision(new ar.edu.utn.frc.tup.piii.engine.state.PendingDecision(
                "ATTACH_FROM_DISCARD_TO_BENCH", ctx.getAttackingPlayerId(), water,
                "remaining=" + heads + ";phase=ENERGY"));
    }
}
