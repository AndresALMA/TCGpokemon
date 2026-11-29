package ar.edu.utn.frc.tup.piii.engine.effects.primitives;

import ar.edu.utn.frc.tup.piii.engine.effects.TrainerContext;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Reusable, stateless building blocks for trainer card effects. */
public final class TrainerPrimitives {

    private TrainerPrimitives() {}

    // ── Draw / deck manipulation ────────────────────────────────────────────

    /** Draws up to N cards from the top of the player's deck into their hand. */
    public static void drawCards(GameState.PlayerState player, int n) {
        for (int i = 0; i < n && !player.getDeck().isEmpty(); i++) {
            player.getHand().add(player.getDeck().remove(0));
        }
    }

    /**
     * Shuffles the player's hand into their deck using the state's RNG seed,
     * then increments the seed so subsequent operations are independent.
     */
    public static void shuffleHandIntoDeck(GameState state, GameState.PlayerState player) {
        player.getDeck().addAll(player.getHand());
        player.getHand().clear();
        if (state.getRngSeed() == null) {
            state.setRngSeed(new java.security.SecureRandom().nextLong());
        }
        long seed = state.getRngSeed();
        Collections.shuffle(player.getDeck(), new Random(seed));
        state.setRngSeed(seed + 1);
    }

    // ── Target resolution ───────────────────────────────────────────────────

    /**
     * Returns the current player's target Pokémon based on {@code ctx.targetBenchIndex()}.
     * Null or -1 → active; otherwise → bench slot at that index.
     */
    public static PokemonInPlay resolveOwnTarget(TrainerContext ctx) {
        Integer idx = ctx.targetBenchIndex();
        if (idx == null || idx < 0) {
            return ctx.currentPlayer().getActivePokemon();
        }
        List<PokemonInPlay> bench = ctx.currentPlayer().getBench();
        if (idx >= bench.size()) {
            throw new IllegalArgumentException("targetBenchIndex " + idx + " out of range (bench size " + bench.size() + ")");
        }
        return bench.get(idx);
    }

    // ── Healing ─────────────────────────────────────────────────────────────

    /**
     * Heals {@code amount} damage (in HP) from {@code target}.
     * Removes {@code amount/10} damage counters, floor at 0.
     */
    public static void healDamage(PokemonInPlay target, int amount) {
        int countersToRemove = amount / 10;
        target.setDamageCounters(Math.max(0, target.getDamageCounters() - countersToRemove));
    }

    /**
     * Heals {@code amount} HP from the selected own Pokémon (via {@code ctx.targetOwnPokemon()}).
     * Returns the actual HP healed (0 if target had no damage).
     */
    public static int healTarget(TrainerContext ctx, int amount) {
        PokemonInPlay target = ctx.targetOwnPokemon();
        int before = target.getDamageCounters();
        target.setDamageCounters(Math.max(0, before - amount / 10));
        return (before - target.getDamageCounters()) * 10;
    }

    // ── Energy discard ──────────────────────────────────────────────────────

    /**
     * Discards the first attached energy from {@code target} to {@code player}'s discard pile.
     * Does nothing if the target has no attached energies.
     */
    public static void discardOneEnergyFrom(GameState.PlayerState player, PokemonInPlay target) {
        List<Card> energies = target.getAttachedEnergies();
        if (!energies.isEmpty()) {
            player.getDiscardPile().add(energies.remove(0));
        }
    }

    /** Discards one attached Energy from the selected own Pokémon. No-op if none is attached. */
    public static void discardOneEnergyFromTarget(TrainerContext ctx) {
        List<Card> energies = ctx.targetOwnPokemon().getAttachedEnergies();
        if (!energies.isEmpty()) {
            ctx.currentPlayer().getDiscardPile().add(energies.remove(0));
        }
    }

    // ── Switch / gust ───────────────────────────────────────────────────────

    /**
     * Switches the current player's active Pokémon with the bench Pokémon at
     * {@code ctx.targetBenchIndex()}. The old active goes to the end of the bench.
     */
    public static void switchOwnActive(TrainerContext ctx) {
        GameState.PlayerState player = ctx.currentPlayer();
        int idx = requireBenchIndex(ctx);
        PokemonInPlay newActive = player.getBench().remove(idx);
        player.getBench().add(player.getActivePokemon());
        player.setActivePokemon(newActive);
    }

    /**
     * Swaps the active Pokémon with the bench Pokémon at {@code ctx.targetBenchIndex()},
     * preserving bench slot order (old active takes the vacated slot).
     */
    public static void switchOwnActiveWithBench(TrainerContext ctx) {
        GameState.PlayerState player = ctx.currentPlayer();
        Integer idx = ctx.targetBenchIndex();
        if (idx == null || idx < 0 || idx >= player.getBench().size()) {
            throw new RuleViolationException("Invalid own bench target index: " + idx);
        }
        PokemonInPlay active = player.getActivePokemon();
        if (active == null) {
            throw new RuleViolationException("No active Pokemon to switch");
        }
        PokemonInPlay selected = player.getBench().set(idx, active);
        player.setActivePokemon(selected);
    }

    /**
     * Moves the opponent's bench Pokémon at {@code ctx.targetBenchIndex()} to their active
     * spot; their current active goes to the bench (gust / Lysandre effect).
     */
    public static void gustOpponent(TrainerContext ctx) {
        GameState.PlayerState opponent = ctx.opponentPlayer();
        int idx = requireBenchIndex(ctx);
        PokemonInPlay newActive = opponent.getBench().remove(idx);
        opponent.getBench().add(opponent.getActivePokemon());
        opponent.setActivePokemon(newActive);
    }

    // ── Hand discard (upfront cost) ─────────────────────────────────────────

    /**
     * Discards the hand cards at the given indices (descending order to preserve index validity)
     * to the current player's discard pile.
     * Indices are relative to the hand AFTER the trainer card itself has been removed.
     */
    public static void discardFromHand(TrainerContext ctx, java.util.List<Integer> indices) {
        if (indices == null || indices.isEmpty()) return;
        GameState.PlayerState player = ctx.currentPlayer();
        java.util.List<Integer> sorted = new java.util.ArrayList<>(indices);
        sorted.sort(java.util.Comparator.reverseOrder());
        for (int idx : sorted) {
            if (idx < 0 || idx >= player.getHand().size()) {
                throw new ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException(
                        "Invalid discard index: " + idx);
            }
            player.getDiscardPile().add(player.getHand().remove(idx));
        }
    }

    // ── Deck utilities ──────────────────────────────────────────────────────

    /** Shuffles the current player's deck in place using the game's RNG seed. */
    public static void shuffleDeck(TrainerContext ctx) {
        GameState.PlayerState player = ctx.currentPlayer();
        GameState state = ctx.state();
        if (state.getRngSeed() == null) {
            state.setRngSeed(new java.security.SecureRandom().nextLong());
        }
        long seed = state.getRngSeed();
        Collections.shuffle(player.getDeck(), new Random(seed));
        state.setRngSeed(seed + 1);
    }

    /**
     * Returns true if the given card is a Basic Energy card.
     * A Basic Energy has supertype "Energy" and no "Special" subtype.
     */
    public static boolean isBasicEnergy(Card c) {
        if (!"Energy".equalsIgnoreCase(c.getSupertype())) return false;
        if (c instanceof EnergyCard e && e.getSubtypes() != null) {
            return e.getSubtypes().stream().noneMatch(s -> "Special".equalsIgnoreCase(s.trim()));
        }
        return true;
    }

    // ── Batch 10: S-4 / S-5 / S-6 ─────────────────────────────────────────────

    /**
     * S-4 (Bill's Transfer): Look at the top {@code n} cards of the deck.
     * Move all Pokémon found to hand; shuffle the rest back into the deck.
     */
    public static void searchTopNForPokemonToHand(TrainerContext ctx, int n) {
        List<Card> deck = ctx.currentPlayer().getDeck();
        int take = Math.min(n, deck.size());
        List<Card> top = new ArrayList<>(deck.subList(0, take));
        deck.subList(0, take).clear();
        List<Card> pokemon = top.stream().filter(c -> c instanceof PokemonCard).toList();
        List<Card> rest   = top.stream().filter(c -> !(c instanceof PokemonCard)).toList();
        ctx.currentPlayer().getHand().addAll(pokemon);
        deck.addAll(rest);
        shuffleDeck(ctx);
    }

    /**
     * S-5 (Energy Sticker): Flip a coin. If heads, attach the first Basic Energy from the
     * current player's discard pile to their Benched Pokémon at {@code ctx.targetBenchIndex()}.
     */
    public static void flipCoinAttachBasicEnergyFromDiscardToBenched(TrainerContext ctx) {
        if (!ctx.coinFlipper().flip(ctx.state())) return;
        Integer idx = ctx.targetBenchIndex();
        if (idx == null) return;
        List<PokemonInPlay> bench = ctx.currentPlayer().getBench();
        if (idx < 0 || idx >= bench.size() || bench.get(idx) == null) return;
        PokemonInPlay target = bench.get(idx);
        List<Card> discard = ctx.currentPlayer().getDiscardPile();
        Card energy = discard.stream().filter(TrainerPrimitives::isBasicEnergy).findFirst().orElse(null);
        if (energy == null) return;
        discard.remove(energy);
        target.getAttachedEnergies().add(energy);
    }

    /**
     * S-6 (Giovanni's Charisma): Take one Energy from the opponent's Active Pokémon and put
     * it into the opponent's hand. If you did, attach one Basic Energy from your hand to your
     * Active Pokémon.
     */
    public static void returnEnergyFromOpponentActiveThenAttachFromHandToOwn(TrainerContext ctx) {
        PokemonInPlay oppActive = ctx.opponentPlayer().getActivePokemon();
        if (oppActive == null || oppActive.getAttachedEnergies().isEmpty()) return;
        Card taken = oppActive.getAttachedEnergies().remove(0);
        ctx.opponentPlayer().getHand().add(taken);
        List<Card> hand = ctx.currentPlayer().getHand();
        Card ownEnergy = hand.stream().filter(TrainerPrimitives::isBasicEnergy).findFirst().orElse(null);
        if (ownEnergy == null) return;
        hand.remove(ownEnergy);
        PokemonInPlay ownActive = ctx.currentPlayer().getActivePokemon();
        if (ownActive != null) ownActive.getAttachedEnergies().add(ownEnergy);
    }

    private static int requireBenchIndex(TrainerContext ctx) {
        Integer idx = ctx.targetBenchIndex();
        if (idx == null || idx < 0) {
            throw new IllegalArgumentException("targetBenchIndex required for switch/gust effect");
        }
        return idx;
    }
}
