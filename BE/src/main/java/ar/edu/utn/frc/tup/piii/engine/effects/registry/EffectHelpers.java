package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.AbilityContext;
import ar.edu.utn.frc.tup.piii.engine.effects.AbilityStrategy;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.TrainerPrimitives;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.util.Collections;
import java.util.Objects;
import java.util.Random;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Static utility helpers extracted from {@link EffectRegistryFactory}.
 * All methods are package-private and stateless.
 */
final class EffectHelpers {
    private EffectHelpers() {}

    /** Shared deck shuffle for attack-triggered search effects. Mirrors TrainerPrimitives.shuffleDeck. */
    static void shufflePlayerDeck(GameState.PlayerState player, GameState state) {
        if (state.getRngSeed() == null) {
            state.setRngSeed(new java.security.SecureRandom().nextLong());
        }
        long seed = state.getRngSeed();
        Collections.shuffle(player.getDeck(), new Random(seed));
        state.setRngSeed(seed + 1);
    }

    /** Returns the PlayerState that currently has {@code pip} on their Active slot or Bench. */
    static GameState.PlayerState findPlayerOf(GameState state, PokemonInPlay pip) {
        if (state.getPlayer1().getActivePokemon() == pip
                || state.getPlayer1().getBench().contains(pip)) {
            return state.getPlayer1();
        }
        return state.getPlayer2();
    }

    /** Returns true if any in-play Pokémon (Active or Bench, either player) has the given name. */
    static boolean isPokemonNameInPlay(GameState state, String name) {
        return Stream.of(state.getPlayer1(), state.getPlayer2())
                .flatMap(p -> Stream.concat(
                        Stream.of(p.getActivePokemon()),
                        p.getBench().stream()))
                .filter(Objects::nonNull)
                .anyMatch(pip -> pip.getCard() != null
                        && name.equals(pip.getCard().getName()));
    }

    /** Returns true if {@code c} is a non-Special (basic) Energy card. */
    static boolean isBasicEnergy(Card c) {
        if (!"Energy".equalsIgnoreCase(c.getSupertype())) return false;
        if (c instanceof EnergyCard e && e.getSubtypes() != null) {
            return e.getSubtypes().stream().noneMatch(s -> "Special".equalsIgnoreCase(s.trim()));
        }
        return true;
    }

    /** Wraps an apply lambda as an ability usable any number of times per turn. */
    static AbilityStrategy repeatable(Consumer<AbilityContext> apply) {
        return new AbilityStrategy() {
            @Override
            public boolean canUse(GameState state, PokemonInPlay pokemon) {
                return true;
            }
            @Override
            public void apply(AbilityContext ctx) {
                apply.accept(ctx);
            }
        };
    }

    /** Resolves a Pokémon belonging to {@code player}: null or negative index → Active. */
    static PokemonInPlay ownTarget(GameState.PlayerState player, Integer benchIndex) {
        if (benchIndex == null || benchIndex < 0) {
            PokemonInPlay active = player.getActivePokemon();
            if (active == null) throw new RuleViolationException("No active Pokémon target");
            return active;
        }
        if (benchIndex >= player.getBench().size()) {
            throw new RuleViolationException("Invalid bench target index: " + benchIndex);
        }
        return player.getBench().get(benchIndex);
    }

    /** Moves the first attached Energy whose name contains {@code typeWord} from the Pokémon at
     *  targetBenchIndex to the one at secondTargetBenchIndex (both owned by the ability's player). */
    static void moveOwnEnergy(AbilityContext ctx, String typeWord) {
        GameState.PlayerState player = ctx.currentPlayer();
        PokemonInPlay from = ownTarget(player, ctx.targetBenchIndex());
        PokemonInPlay to = ownTarget(player, ctx.secondTargetBenchIndex());
        if (from == to) {
            throw new RuleViolationException("Energy transfer requires two different Pokémon");
        }
        Card energy = from.getAttachedEnergies().stream()
                .filter(c -> c.getName() != null && c.getName().contains(typeWord))
                .findFirst()
                .orElseThrow(() -> new RuleViolationException(
                        "No " + typeWord + " Energy attached to the source Pokémon"));
        from.getAttachedEnergies().remove(energy);
        to.getAttachedEnergies().add(energy);
    }

    /** Bottom-7 fossil search: bench the first card named {@code name} among the bottom 7 deck cards. */
    static void fossilBottomSearch(
            ar.edu.utn.frc.tup.piii.engine.effects.TrainerContext ctx, String name) {
        GameState.PlayerState p = ctx.currentPlayer();
        if (p.getBench().size() >= RuleValidator.MAX_BENCH_SIZE) {
            TrainerPrimitives.shuffleDeck(ctx);
            return;
        }
        java.util.List<Card> deck = p.getDeck();
        int from = Math.max(0, deck.size() - 7); // bottom of deck = end of list
        for (int i = deck.size() - 1; i >= from; i--) {
            if (deck.get(i) instanceof PokemonCard pc && name.equalsIgnoreCase(pc.getName())) {
                deck.remove(i);
                PokemonInPlay pip = new PokemonInPlay();
                pip.setCard(pc);
                p.getBench().add(pip);
                break;
            }
        }
        TrainerPrimitives.shuffleDeck(ctx);
    }

    /** True if {@code stage2} evolves (via its printed Stage 1) from a Basic named {@code basicName}.
     *  The intermediate Stage 1 is resolved against every card visible in the game state; in legal
     *  certified decks the evolution line is present, so the chain can always be verified. */
    static boolean stage2EvolvesFromBasic(GameState state, PokemonCard stage2, String basicName) {
        if (stage2.getEvolvesFrom() == null || basicName == null) return false;
        return Stream.of(state.getPlayer1(), state.getPlayer2())
                .flatMap(ps -> Stream.of(
                                ps.getDeck().stream(),
                                ps.getHand().stream(),
                                ps.getDiscardPile().stream(),
                                ps.getPrizeCards().stream(),
                                ps.getBench().stream().map(PokemonInPlay::getCard),
                                Stream.ofNullable(ps.getActivePokemon()).map(PokemonInPlay::getCard))
                        .flatMap(s -> s))
                .anyMatch(c -> c instanceof PokemonCard mid
                        && stage2.getEvolvesFrom().equals(mid.getName())
                        && basicName.equals(mid.getEvolvesFrom()));
    }

    /**
     * G30: removes the fossil PIP from its owner's active/bench slot and discards the original
     * trainer card. Called from the voluntary-discard ability of all three Antique Fossils.
     * No prizes are awarded — this is a voluntary discard, not a KO.
     */
    static void fossilSelfDiscard(AbilityContext ctx) {
        GameState state = ctx.state();
        PokemonInPlay source = ctx.source();
        GameState.PlayerState player = state.getPlayer1().getPlayerId().equals(ctx.playerId())
                ? state.getPlayer1()
                : state.getPlayer2();
        if (!source.isFossil()) {
            return; // safety guard
        }
        // Remove from active or bench
        if (player.getActivePokemon() == source) {
            // Moving Active to discard — must promote first bench Pokémon if any
            player.getDiscardPile().add(source.getFossilTrainerCard());
            player.getDiscardPile().addAll(source.getAttachedEnergies());
            player.getDiscardPile().addAll(source.getAttachedTools());
            player.setActivePokemon(player.getBench().isEmpty() ? null : player.getBench().remove(0));
        } else {
            boolean removed = player.getBench().remove(source);
            if (removed) {
                player.getDiscardPile().add(source.getFossilTrainerCard());
                player.getDiscardPile().addAll(source.getAttachedEnergies());
                player.getDiscardPile().addAll(source.getAttachedTools());
            }
        }
    }
}
