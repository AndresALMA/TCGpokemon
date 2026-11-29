package ar.edu.utn.frc.tup.piii.engine.effects.primitives;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.stream.Collectors;

/** Deck search, draw, mill, discard-to-hand retrieval, and interactive deck reorder chains. */
final class DeckPrimitives {

    private DeckPrimitives() {}

    static void millNCards(AttackContext ctx, int n) {
        GameState.PlayerState opp = PrimitivesSupport.defendingPlayer(ctx);
        int count = Math.min(n, opp.getDeck().size());
        for (int i = 0; i < count; i++) opp.getDiscardPile().add(opp.getDeck().remove(0));
    }

    static void drawCards(AttackContext ctx, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        for (int i = 0; i < n && !player.getDeck().isEmpty(); i++) player.getHand().add(player.getDeck().remove(0));
    }

    static void drawUntilHandSizeN(AttackContext ctx, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        while (player.getHand().size() < n && !player.getDeck().isEmpty()) {
            player.getHand().add(player.getDeck().remove(0));
        }
    }

    static void discardRandomOpponentHand(AttackContext ctx) {
        GameState.PlayerState opp = PrimitivesSupport.defendingPlayer(ctx);
        if (opp.getHand().isEmpty()) return;
        long seed = ctx.getState().getRngSeed() != null ? ctx.getState().getRngSeed() : 0L;
        int idx = new Random(seed).nextInt(opp.getHand().size());
        ctx.getState().setRngSeed(seed + 1);
        opp.getDiscardPile().add(opp.getHand().remove(idx));
    }

    static void discardNRandomFromOpponentHand(AttackContext ctx, int n) {
        GameState.PlayerState opp = PrimitivesSupport.defendingPlayer(ctx);
        long seed = ctx.getState().getRngSeed() != null ? ctx.getState().getRngSeed() : 0L;
        Random rng = new Random(seed);
        ctx.getState().setRngSeed(seed + 1);
        int count = Math.min(n, opp.getHand().size());
        for (int i = 0; i < count; i++) {
            int idx = rng.nextInt(opp.getHand().size());
            opp.getDiscardPile().add(opp.getHand().remove(idx));
        }
    }

    static void searchDeckForNBasicToBench(AttackContext ctx, EnergyType typeFilter, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        int placed = 0;
        Iterator<Card> it = player.getDeck().iterator();
        while (it.hasNext() && placed < n) {
            Card c = it.next();
            if (c instanceof PokemonCard pc && PrimitivesSupport.isBasicPokemonCard(pc)
                    && (typeFilter == null || PrimitivesSupport.matchesPokemonType(pc, typeFilter))) {
                it.remove();
                PokemonInPlay newPip = new PokemonInPlay();
                newPip.setCard(pc);
                player.getBench().add(newPip);
                placed++;
            }
        }
        if (placed > 0) PrimitivesSupport.shuffleAttackerDeck(ctx);
    }

    static void searchDeckForNPokemonToHand(AttackContext ctx, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        int placed = 0;
        Iterator<Card> it = player.getDeck().iterator();
        while (it.hasNext() && placed < n) {
            Card c = it.next();
            if (c instanceof PokemonCard) { it.remove(); player.getHand().add(c); placed++; }
        }
        if (placed > 0) PrimitivesSupport.shuffleAttackerDeck(ctx);
    }

    static void searchDeckForNamedPokemonToBench(AttackContext ctx, String name, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        int placed = 0;
        Iterator<Card> it = player.getDeck().iterator();
        while (it.hasNext() && placed < n && player.getBench().size() < 5) {
            Card c = it.next();
            if (c instanceof PokemonCard pc && name.equalsIgnoreCase(pc.getName())) {
                it.remove();
                PokemonInPlay pip = new PokemonInPlay();
                pip.setCard(pc);
                player.getBench().add(pip);
                placed++;
            }
        }
        if (placed > 0) PrimitivesSupport.shuffleAttackerDeck(ctx);
    }

    static void searchDeckForSupporterToHand(AttackContext ctx) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        Iterator<Card> it = player.getDeck().iterator();
        while (it.hasNext()) {
            Card c = it.next();
            if (c instanceof TrainerCard tc && tc.getTrainerType() == TrainerType.SUPPORTER) {
                it.remove();
                player.getHand().add(tc);
                PrimitivesSupport.shuffleAttackerDeck(ctx);
                return;
            }
        }
    }

    static void searchDeckForNamedSupporterToHand(AttackContext ctx, String supporterName) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        Iterator<Card> it = player.getDeck().iterator();
        while (it.hasNext()) {
            Card c = it.next();
            if (c instanceof TrainerCard tc && tc.getTrainerType() == TrainerType.SUPPORTER
                    && supporterName.equalsIgnoreCase(tc.getName())) {
                it.remove();
                player.getHand().add(tc);
                PrimitivesSupport.shuffleAttackerDeck(ctx);
                return;
            }
        }
        PrimitivesSupport.shuffleAttackerDeck(ctx);
    }

    static void searchDeckForUpToNSupportersToHand(AttackContext ctx, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        List<String> supporters = player.getDeck().stream()
                .filter(c -> c instanceof TrainerCard tc && tc.getTrainerType() == TrainerType.SUPPORTER)
                .map(Card::getId).filter(Objects::nonNull)
                .collect(Collectors.toCollection(ArrayList::new));
        if (supporters.isEmpty()) { PrimitivesSupport.shuffleAttackerDeck(ctx); return; }
        supporters.add("DONE");
        ctx.getState().setPendingDecision(new ar.edu.utn.frc.tup.piii.engine.state.PendingDecision(
                "SEARCH_SUPPORTER", ctx.getAttackingPlayerId(), supporters, "remaining=" + n));
    }

    static void searchDeckForNAnyCardsToHand(AttackContext ctx, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        int placed = 0;
        Iterator<Card> it = player.getDeck().iterator();
        while (it.hasNext() && placed < n) { player.getHand().add(it.next()); it.remove(); placed++; }
        if (placed > 0) PrimitivesSupport.shuffleAttackerDeck(ctx);
    }

    static void searchDeckForPokemonOfDistinctTypesToHand(AttackContext ctx, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        List<String> takenTypes = new ArrayList<>();
        Iterator<Card> it = player.getDeck().iterator();
        while (it.hasNext() && takenTypes.size() < n) {
            Card c = it.next();
            if (c instanceof PokemonCard pc && pc.getTypes() != null && !pc.getTypes().isEmpty()) {
                String type = pc.getTypes().get(0);
                if (takenTypes.stream().noneMatch(t -> t.equalsIgnoreCase(type))) {
                    it.remove();
                    player.getHand().add(c);
                    takenTypes.add(type);
                }
            }
        }
        PrimitivesSupport.shuffleAttackerDeck(ctx);
    }

    static void reorderTopNOfDeck(AttackContext ctx, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        int window = Math.min(n, player.getDeck().size());
        if (window <= 1) return;
        List<String> topIds = new ArrayList<>();
        for (int i = 0; i < window; i++) topIds.add(player.getDeck().get(i).getId());
        ctx.getState().setPendingDecision(new ar.edu.utn.frc.tup.piii.engine.state.PendingDecision(
                "REORDER_TOP_DECK", ctx.getAttackingPlayerId(), topIds,
                "remaining=" + window + ";window=" + window));
    }

    static void retrieveNPokemonFromDiscard(AttackContext ctx, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        int placed = 0;
        Iterator<Card> it = player.getDiscardPile().iterator();
        while (it.hasNext() && placed < n) {
            Card c = it.next();
            if (c instanceof PokemonCard) { it.remove(); player.getHand().add(c); placed++; }
        }
    }

    static void retrieveNItemCardsFromDiscard(AttackContext ctx, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        int placed = 0;
        Iterator<Card> it = player.getDiscardPile().iterator();
        while (it.hasNext() && placed < n) {
            Card c = it.next();
            if (c instanceof TrainerCard tc && tc.getTrainerType() == TrainerType.ITEM) {
                it.remove(); player.getHand().add(tc); placed++;
            }
        }
    }

    static void retrieveNItemsByNameFragmentFromDiscard(AttackContext ctx, String nameFragment, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        int placed = 0;
        Iterator<Card> it = player.getDiscardPile().iterator();
        while (it.hasNext() && placed < n) {
            Card c = it.next();
            if (c instanceof TrainerCard tc && tc.getTrainerType() == TrainerType.ITEM
                    && tc.getName() != null
                    && tc.getName().toLowerCase(java.util.Locale.ROOT).contains(nameFragment.toLowerCase(java.util.Locale.ROOT))) {
                it.remove(); player.getHand().add(tc); placed++;
            }
        }
    }

    static void retrieveNFossilItemsFromDiscard(AttackContext ctx, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        int moved = 0;
        Iterator<Card> it = player.getDiscardPile().iterator();
        while (it.hasNext() && moved < n) {
            Card c = it.next();
            if (c instanceof TrainerCard tc && tc.getTrainerType() == TrainerType.ITEM
                    && tc.getName() != null && tc.getName().contains("Fossil")) {
                it.remove(); player.getHand().add(tc); moved++;
            }
        }
    }

    static void revealTopNTakeTeamPlasmaToHand(AttackContext ctx, int n) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        for (int i = 0; i < n && !player.getDeck().isEmpty(); i++) {
            Card c = player.getDeck().remove(0);
            if (BoardPrimitives.isTeamPlasmaCard(c)) player.getHand().add(c);
            else player.getDiscardPile().add(c);
        }
    }

    static void revealOpponentTopCardOptionalShuffle(AttackContext ctx) {
        GameState.PlayerState opponent = PrimitivesSupport.defendingPlayer(ctx);
        if (opponent.getDeck().isEmpty()) return;
        String topId = opponent.getDeck().get(0).getId();
        ctx.getState().setPendingDecision(new ar.edu.utn.frc.tup.piii.engine.state.PendingDecision(
                "OPPONENT_TOP_REVEAL", ctx.getAttackingPlayerId(),
                new ArrayList<>(List.of("KEEP", "SHUFFLE")), "revealed=" + topId));
    }

    static void searchStage2ToBenchPerAttachedEnergy(AttackContext ctx) {
        GameState.PlayerState player = PrimitivesSupport.attackingPlayer(ctx);
        int n = ctx.getAttacker().getAttachedEnergies().size();
        List<String> stage2 = player.getDeck().stream()
                .filter(c -> c instanceof PokemonCard pc && pc.getStage() == CardStage.STAGE_2)
                .map(Card::getId).filter(Objects::nonNull)
                .collect(Collectors.toCollection(ArrayList::new));
        if (n <= 0 || stage2.isEmpty() || player.getBench().size() >= RuleValidator.MAX_BENCH_SIZE) {
            PrimitivesSupport.shuffleAttackerDeck(ctx);
            return;
        }
        stage2.add("DONE");
        ctx.getState().setPendingDecision(new ar.edu.utn.frc.tup.piii.engine.state.PendingDecision(
                "SEARCH_STAGE2_TO_BENCH", ctx.getAttackingPlayerId(), stage2, "remaining=" + n));
    }

    static void forceOpponentShuffleHandAndDraw(AttackContext ctx, int n) {
        GameState.PlayerState opp = PrimitivesSupport.defendingPlayer(ctx);
        opp.getDeck().addAll(opp.getHand());
        opp.getHand().clear();
        long seed = ctx.getState().getRngSeed() != null ? ctx.getState().getRngSeed() : 0L;
        Collections.shuffle(opp.getDeck(), new Random(seed));
        ctx.getState().setRngSeed(seed + 1);
        for (int i = 0; i < n && !opp.getDeck().isEmpty(); i++) opp.getHand().add(opp.getDeck().remove(0));
    }
}
