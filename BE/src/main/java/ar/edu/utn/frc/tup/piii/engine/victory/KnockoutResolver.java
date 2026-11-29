package ar.edu.utn.frc.tup.piii.engine.victory;

import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.events.GameFinishedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.KnockoutEvent;
import ar.edu.utn.frc.tup.piii.engine.events.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.events.SuddenDeathStartedEvent;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.setup.GameSetup;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import ar.edu.utn.frc.tup.piii.engine.state.PendingDecisionType;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class KnockoutResolver {

    private final VictoryConditionChecker victoryChecker;
    private final GameSetup gameSetup;

    public KnockoutResolver(VictoryConditionChecker victoryChecker) {
        this(victoryChecker, new GameSetup(new CoinFlipper()));
    }

    public KnockoutResolver(VictoryConditionChecker victoryChecker, GameSetup gameSetup) {
        this.victoryChecker = victoryChecker;
        this.gameSetup = gameSetup;
    }

    /**
     * Resolves a KO for the active Pokémon of {@code losingPlayerId}: discards card and attachments,
     * transfers prizes (2 for EX, 1 otherwise), auto-promotes the first benched Pokémon, then checks
     * the victory condition. On {@link VictoryResult#SUDDEN_DEATH} it triggers a re-setup via
     * {@link GameSetup#resetForSuddenDeath} and flags the state — {@code gameOver} stays {@code false}.
     *
     * @return {@code true} only if a real victory was declared; {@code false} otherwise (including Sudden Death).
     */
    public boolean resolveKnockout(GameState state, String losingPlayerId, GameEventPublisher pub) {
        GameState.PlayerState loser = getPlayer(state, losingPlayerId);
        GameState.PlayerState winner = getOpponent(state, losingPlayerId);
        PokemonInPlay knockedOut = loser.getActivePokemon();
        if (knockedOut == null) {
            return false;
        }

        // G30 (Antique Fossils): fossil PIPs use the original trainer card as discard identity;
        // no prizes are awarded when a fossil is Knocked Out (per fossil rule text).
        // isFossil() is true only while the current card IS the fossil stub — an evolved fossil
        // (e.g. Aerodactyl) takes the normal prize path below.
        if (knockedOut.isFossil()) {
            loser.getDiscardPile().add(knockedOut.getFossilTrainerCard());
            loser.getDiscardPile().addAll(knockedOut.getAttachedEnergies());
            loser.getDiscardPile().addAll(knockedOut.getAttachedTools());
            discardEvolutionHistory(loser, knockedOut);
            String fossilId = knockedOut.getFossilTrainerCard().getId() != null
                    ? knockedOut.getFossilTrainerCard().getId()
                    : knockedOut.getFossilTrainerCard().getName();
            pub.publish(new KnockoutEvent(state.getGameId(), losingPlayerId, state.getTurn(),
                    Instant.now(), fossilId, 0));
            if (state.isInteractiveSetup()) {
                loser.setActivePokemon(null);
                return false;
            }
            return promoteOrAsk(state, loser, pub);
        }

        loser.getDiscardPile().add(knockedOut.getCard());
        loser.getDiscardPile().addAll(knockedOut.getAttachedEnergies());
        loser.getDiscardPile().addAll(knockedOut.getAttachedTools());
        // G30: discard evolution-history cards and, for an evolved fossil, the underlying
        // fossil trainer card too (its stub sits in the evolution stack; the trainer card
        // travels with the PIP and is discarded — never awarded as a prize source).
        discardEvolutionHistory(loser, knockedOut);
        if (knockedOut.getFossilTrainerCard() != null) {
            loser.getDiscardPile().add(knockedOut.getFossilTrainerCard());
        }

        PokemonCard koCard = (PokemonCard) knockedOut.getCard();
        int prizesToAward = koCard.prizeCount();

        pub.publish(new KnockoutEvent(state.getGameId(), losingPlayerId, state.getTurn(),
                Instant.now(), cardId(koCard), prizesToAward));

        loser.setActivePokemon(null);

        if (state.isInteractiveSetup()) {
            return false;
        }

        if (winner.getPrizeCards().isEmpty()) {
            // Winner already has no prizes — go directly to promotion/victory check.
            return promoteOrAsk(state, loser, pub);
        }
        requestPrizeSelection(state, winner, prizesToAward, losingPlayerId);
        return false;
    }

    /**
     * Resolves KOs for any knocked-out Pokémon on the bench of {@code losingPlayerId}.
     * Unlike active KOs, no auto-promotion occurs — the slot is vacated and prizes are awarded.
     * Call this after applying spread damage to the bench.
     */
    public void resolveBenchKnockouts(GameState state, String losingPlayerId, GameEventPublisher pub) {
        GameState.PlayerState loser = getPlayer(state, losingPlayerId);
        GameState.PlayerState winner = getOpponent(state, losingPlayerId);
        List<PokemonInPlay> bench = loser.getBench();
        for (int i = bench.size() - 1; i >= 0; i--) {
            PokemonInPlay pip = bench.get(i);
            if (!isKnockedOut(pip)) {
                continue;
            }
            bench.remove(i);
            loser.getDiscardPile().addAll(pip.getAttachedEnergies());
            loser.getDiscardPile().addAll(pip.getAttachedTools());
            // G30: fossil bench KO — discard trainer card, no prizes awarded
            if (pip.isFossil()) {
                loser.getDiscardPile().add(pip.getFossilTrainerCard());
                discardEvolutionHistory(loser, pip);
                String fossilId = pip.getFossilTrainerCard().getId() != null
                        ? pip.getFossilTrainerCard().getId()
                        : pip.getFossilTrainerCard().getName();
                pub.publish(new KnockoutEvent(state.getGameId(), losingPlayerId, state.getTurn(),
                        Instant.now(), fossilId, 0));
                if (!state.isInteractiveSetup()) {
                    if (handleVictoryCheck(state, pub)) {
                        return;
                    }
                }
                continue;
            }
            loser.getDiscardPile().add(pip.getCard());
            // G30: evolution-history cards (and underlying fossil trainer card) go to discard
            discardEvolutionHistory(loser, pip);
            if (pip.getFossilTrainerCard() != null) {
                loser.getDiscardPile().add(pip.getFossilTrainerCard());
            }
            PokemonCard koCard = (PokemonCard) pip.getCard();
            int prizesToAward = koCard.prizeCount();
            int actualPrizes = takePrizes(winner, prizesToAward);
            pub.publish(new KnockoutEvent(state.getGameId(), losingPlayerId, state.getTurn(),
                    Instant.now(), cardId(koCard), actualPrizes));
            pub.publish(new PrizeTakenEvent(state.getGameId(), winner.getPlayerId(), state.getTurn(),
                    Instant.now(), actualPrizes, winner.getPrizeCards().size()));
            if (!state.isInteractiveSetup()) {
                if (handleVictoryCheck(state, pub)) {
                    return;
                }
            }
        }
    }

    public void resolveKnockoutsSimultaneous(GameState state, GameEventPublisher pub) {
        String p1Id = state.getPlayer1().getPlayerId();
        String p2Id = state.getPlayer2().getPlayerId();

        boolean p1ActiveKo = isKnockedOut(state.getPlayer1().getActivePokemon());
        boolean p2ActiveKo = isKnockedOut(state.getPlayer2().getActivePokemon());

        // Resolve bench knockouts first for both players
        resolveBenchKnockouts(state, p1Id, pub);
        resolveBenchKnockouts(state, p2Id, pub);

        if (p1ActiveKo && p2ActiveKo) {
            // Dual-KO path: discard both actives with all side-effects, then chain prize selections.
            // We must NOT call resolveKnockout() for each (they fight over the pendingDecision slot).
            GameState.PlayerState p1 = state.getPlayer1();
            GameState.PlayerState p2 = state.getPlayer2();

            // Capture prize counts before discard (prizeCount() reads card.isEx())
            PokemonCard p1KoCard = (PokemonCard) p1.getActivePokemon().getCard();
            PokemonCard p2KoCard = (PokemonCard) p2.getActivePokemon().getCard();
            int p1Prizes = p1KoCard.prizeCount();
            int p2Prizes = p2KoCard.prizeCount();

            // Discard p1's active (and evolution history / fossil / tools / energies)
            PokemonInPlay p1Ko = p1.getActivePokemon();
            p1.getDiscardPile().add(p1Ko.getCard());
            p1.getDiscardPile().addAll(p1Ko.getAttachedEnergies());
            p1.getDiscardPile().addAll(p1Ko.getAttachedTools());
            discardEvolutionHistory(p1, p1Ko);
            if (p1Ko.getFossilTrainerCard() != null) {
                p1.getDiscardPile().add(p1Ko.getFossilTrainerCard());
            }
            pub.publish(new KnockoutEvent(state.getGameId(), p1Id, state.getTurn(),
                    java.time.Instant.now(), cardId(p1KoCard), p1Prizes));
            p1.setActivePokemon(null);

            // Discard p2's active
            PokemonInPlay p2Ko = p2.getActivePokemon();
            p2.getDiscardPile().add(p2Ko.getCard());
            p2.getDiscardPile().addAll(p2Ko.getAttachedEnergies());
            p2.getDiscardPile().addAll(p2Ko.getAttachedTools());
            discardEvolutionHistory(p2, p2Ko);
            if (p2Ko.getFossilTrainerCard() != null) {
                p2.getDiscardPile().add(p2Ko.getFossilTrainerCard());
            }
            pub.publish(new KnockoutEvent(state.getGameId(), p2Id, state.getTurn(),
                    java.time.Instant.now(), cardId(p2KoCard), p2Prizes));
            p2.setActivePokemon(null);

            if (state.isInteractiveSetup()) {
                // In interactive setup, skip prize selection and coordinate promotions directly
                // using the existing PENDING_PROMOTION mechanism.
                boolean p1NeedsBench = !p1.getBench().isEmpty();
                boolean p2NeedsBench = !p2.getBench().isEmpty();
                if (p1NeedsBench && p2NeedsBench) {
                    List<String> p1Options = new ArrayList<>();
                    for (int i = 0; i < p1.getBench().size(); i++) {
                        p1Options.add("BENCH_" + i);
                    }
                    state.setPendingDecision(new PendingDecision(
                            "CHOOSE_ACTIVE_PROMOTION", p1Id, p1Options, "PENDING_PROMOTION:" + p2Id));
                } else if (p1NeedsBench) {
                    List<String> p1Options = new ArrayList<>();
                    for (int i = 0; i < p1.getBench().size(); i++) {
                        p1Options.add("BENCH_" + i);
                    }
                    state.setPendingDecision(new PendingDecision(
                            "CHOOSE_ACTIVE_PROMOTION", p1Id, p1Options, ""));
                } else if (p2NeedsBench) {
                    List<String> p2Options = new ArrayList<>();
                    for (int i = 0; i < p2.getBench().size(); i++) {
                        p2Options.add("BENCH_" + i);
                    }
                    state.setPendingDecision(new PendingDecision(
                            "CHOOSE_ACTIVE_PROMOTION", p2Id, p2Options, ""));
                } else {
                    // No bench for either player: check victory / sudden death
                    checkVictoryFinal(state, pub);
                }
                return;
            }

            // Chain prize selections: p2 (winner of p1's KO) picks first, then p1 picks.
            // If a winner has no prizes, skip their selection step.
            requestDualKoPrizeSelection(state, p2, p1Prizes, p1Id, p2Id, p2Prizes, pub);
            return;
        }

        // Single active KO paths (unchanged from original)
        if (p1ActiveKo) {
            resolveKnockout(state, p1Id, pub);
        }
        if (p2ActiveKo) {
            resolveKnockout(state, p2Id, pub);
        }

        // Coordinate active promotions for single-KO (interactive or non-interactive)
        boolean p1NeedsPromotion = p1ActiveKo && !state.getPlayer1().getBench().isEmpty()
                && state.getPlayer1().getActivePokemon() == null;
        boolean p2NeedsPromotion = p2ActiveKo && !state.getPlayer2().getBench().isEmpty()
                && state.getPlayer2().getActivePokemon() == null;

        if (state.isInteractiveSetup() && (p1NeedsPromotion || p2NeedsPromotion)) {
            // In interactive setup with a single KO: set CHOOSE_ACTIVE_PROMOTION
            if (p1NeedsPromotion) {
                List<String> p1Options = new ArrayList<>();
                for (int i = 0; i < state.getPlayer1().getBench().size(); i++) {
                    p1Options.add("BENCH_" + i);
                }
                state.setPendingDecision(new PendingDecision(
                        "CHOOSE_ACTIVE_PROMOTION", p1Id, p1Options, ""));
            } else {
                List<String> p2Options = new ArrayList<>();
                for (int i = 0; i < state.getPlayer2().getBench().size(); i++) {
                    p2Options.add("BENCH_" + i);
                }
                state.setPendingDecision(new PendingDecision(
                        "CHOOSE_ACTIVE_PROMOTION", p2Id, p2Options, ""));
            }
            return;
        }

        // For non-interactive single-KO: if a CHOOSE_PRIZE_CARD decision is pending, defer victory check.
        if (state.getPendingDecision() == null) {
            checkVictoryFinal(state, pub);
        }
    }

    /**
     * Sets a chained {@code CHOOSE_PRIZE_CARD} decision for the first winner in a dual-KO
     * scenario. The context string encodes the deferred obligation of the second winner so
     * that {@code handleChoosePrizeCard} in {@code ActionDispatcher} can chain the second
     * prize selection after the first resolves.
     *
     * <p>Format of the chained context:
     * {@code loser=<firstLoserId>;dualko_next_loser=<secondLoserId>;dualko_next_prizes=<N>}
     *
     * <p>If {@code firstWinner} has no prizes remaining, skips to the second winner's prize
     * selection (or directly to simultaneous promotion if both have no prizes).
     */
    private void requestDualKoPrizeSelection(GameState state,
                                              GameState.PlayerState firstWinner, int firstPrizes,
                                              String firstLoserId,
                                              String secondLoserId, int secondPrizes,
                                              GameEventPublisher pub) {
        // Guard: if first winner has no prizes, skip to second winner's selection (or promotion)
        if (firstWinner.getPrizeCards().isEmpty()) {
            // Try the second winner
            GameState.PlayerState secondWinner = getOpponent(state, secondLoserId);
            if (!secondWinner.getPrizeCards().isEmpty()) {
                requestPrizeSelection(state, secondWinner, secondPrizes, secondLoserId);
                // After second winner picks, ActionDispatcher sees no dualko_next → resolveSimultaneousPromotion
            } else {
                // Both winners have no prizes — go straight to promotion
                resolveSimultaneousPromotion(state, firstLoserId, secondLoserId, pub);
            }
            return;
        }

        List<String> prizeOptions = new ArrayList<>();
        for (int i = 0; i < firstWinner.getPrizeCards().size(); i++) {
            prizeOptions.add("PRIZE_" + i);
        }
        int toAward = Math.min(firstPrizes, firstWinner.getPrizeCards().size());
        String context = "loser=" + firstLoserId
                + ";dualko_next_loser=" + secondLoserId
                + ";dualko_next_prizes=" + secondPrizes;
        PendingDecision decision = new PendingDecision(
                PendingDecisionType.CHOOSE_PRIZE_CARD,
                firstWinner.getPlayerId(),
                prizeOptions,
                context
        );
        decision.setMinSelections(toAward);
        decision.setMaxSelections(toAward);
        state.setPendingDecision(decision);
    }

    /**
     * Coordinates simultaneous active promotion after both prize decisions have resolved in a
     * dual-KO chain. Reuses the existing {@code PENDING_PROMOTION:} two-step mechanism so
     * {@code handleChooseActivePromotion} in {@code ActionDispatcher} can chain the second
     * player's promotion without any new logic there.
     *
     * <ul>
     *   <li>Both players need promotion (most common case): sets {@code CHOOSE_ACTIVE_PROMOTION}
     *       for {@code p1Id} with context {@code PENDING_PROMOTION:<p2Id>}.</li>
     *   <li>Only one player needs promotion: delegates to {@link #promoteOrAsk}.</li>
     *   <li>Neither needs promotion (auto-promoted during prize resolution): calls
     *       {@link #checkVictoryFinal}.</li>
     * </ul>
     */
    public void resolveSimultaneousPromotion(GameState state, String p1Id, String p2Id,
                                              GameEventPublisher pub) {
        GameState.PlayerState p1 = getPlayer(state, p1Id);
        GameState.PlayerState p2 = getPlayer(state, p2Id);

        boolean p1NeedsPromotion = p1.getActivePokemon() == null && !p1.getBench().isEmpty();
        boolean p2NeedsPromotion = p2.getActivePokemon() == null && !p2.getBench().isEmpty();

        if (p1NeedsPromotion && p2NeedsPromotion) {
            List<String> p1Options = new ArrayList<>();
            for (int i = 0; i < p1.getBench().size(); i++) {
                p1Options.add("BENCH_" + i);
            }
            state.setPendingDecision(new PendingDecision(
                    "CHOOSE_ACTIVE_PROMOTION",
                    p1Id,
                    p1Options,
                    "PENDING_PROMOTION:" + p2Id
            ));
        } else if (p1NeedsPromotion) {
            promoteOrAsk(state, p1, pub);
        } else if (p2NeedsPromotion) {
            promoteOrAsk(state, p2, pub);
        } else {
            checkVictoryFinal(state, pub);
        }
    }

    /**
     * Handles active-Pokémon promotion after a KO on the single-KO path.
     * <ul>
     *   <li>bench &gt; 1 → builds BENCH_i options, sets a {@link PendingDecision} of type
     *       {@code CHOOSE_ACTIVE_PROMOTION} on the state for the loser, sets active to null,
     *       and returns {@code false} (victory is not checked until the decision resolves).</li>
     *   <li>bench == 1 → auto-promotes the single bench Pokémon, then delegates to
     *       {@link #handleVictoryCheck}.</li>
     *   <li>bench == 0 → sets active to null, then delegates to {@link #handleVictoryCheck}
     *       (no-Pokémon victory condition fires).</li>
     * </ul>
     */
    public boolean promoteOrAsk(GameState state, GameState.PlayerState loser, GameEventPublisher pub) {
        List<PokemonInPlay> bench = loser.getBench();
        if (bench.size() > 1) {
            List<String> options = new ArrayList<>();
            for (int i = 0; i < bench.size(); i++) {
                options.add("BENCH_" + i);
            }
            state.setPendingDecision(new PendingDecision(
                    "CHOOSE_ACTIVE_PROMOTION",
                    loser.getPlayerId(),
                    options,
                    ""
            ));
            loser.setActivePokemon(null);
            return false;
        } else if (bench.size() == 1) {
            loser.setActivePokemon(bench.remove(0));
            return handleVictoryCheck(state, pub);
        } else {
            loser.setActivePokemon(null);
            return handleVictoryCheck(state, pub);
        }
    }

    /**
     * Creates a {@link PendingDecisionType#CHOOSE_PRIZE_CARD} decision for the winner so the
     * player can interactively select which prize cards to take.
     *
     * <p>If the winner has no prizes remaining (e.g. already won via all prizes taken), no decision
     * is created and victory is checked immediately instead.
     *
     * @param state         the current game state
     * @param winner        the player who earned prizes by knocking out the opponent's Pokémon
     * @param prizesToAward number of prize cards the knockout entitles the winner to take
     * @param loserId       ID of the losing player (stored in context so the resolver can chain
     *                      into {@link #promoteOrAsk} after prizes are claimed)
     */
    public void requestPrizeSelection(GameState state, GameState.PlayerState winner,
                                       int prizesToAward, String loserId) {
        List<String> prizeOptions = new ArrayList<>();
        for (int i = 0; i < winner.getPrizeCards().size(); i++) {
            prizeOptions.add("PRIZE_" + i);
        }
        if (prizeOptions.isEmpty()) {
            // Winner already has no prizes — skip selection and go straight to victory/promotion.
            return;
        }
        int toAward = Math.min(prizesToAward, winner.getPrizeCards().size());
        PendingDecision decision = new PendingDecision(
                PendingDecisionType.CHOOSE_PRIZE_CARD,
                winner.getPlayerId(),
                prizeOptions,
                "loser=" + loserId
        );
        decision.setMinSelections(toAward);
        decision.setMaxSelections(toAward);
        state.setPendingDecision(decision);
    }

    private boolean handleVictoryCheck(GameState state, GameEventPublisher pub) {
        return checkVictoryFinal(state, pub);
    }

    public boolean checkVictoryFinal(GameState state, GameEventPublisher pub) {
        Optional<VictoryResult> result = victoryChecker.check(state);
        if (result.isEmpty()) {
            return false;
        }
        if (result.get() == VictoryResult.SUDDEN_DEATH) {
            gameSetup.resetForSuddenDeath(state, pub);
            state.setSuddenDeathRestarted(true);
            pub.publish(new SuddenDeathStartedEvent(state.getGameId(), state.getCurrentPlayerId(),
                    state.getTurn(), Instant.now()));
            return false;
        }

        String winnerId = result.get() == VictoryResult.PLAYER1_WINS
                ? state.getPlayer1().getPlayerId()
                : state.getPlayer2().getPlayerId();
        state.setGameOver(true);
        state.setStatus(GameStatus.FINISHED);
        state.setWinnerId(winnerId);
        pub.publish(new GameFinishedEvent(state.getGameId(), winnerId, state.getTurn(),
                Instant.now(), winnerId, "knockout"));
        return true;
    }

    /**
     * G30: moves the PIP's evolution-history cards to the owner's discard pile, skipping the
     * synthetic fossil stub (it is not a real card — the fossil's discard identity is the
     * trainer card, which is discarded separately by the caller). Clears the stack.
     */
    private static void discardEvolutionHistory(GameState.PlayerState owner, PokemonInPlay pip) {
        String fossilId = pip.getFossilTrainerCard() != null
                ? pip.getFossilTrainerCard().getId()
                : null;
        for (Card previous : pip.getEvolutionStack()) {
            boolean isFossilStub = fossilId != null && fossilId.equals(previous.getId());
            if (!isFossilStub) {
                owner.getDiscardPile().add(previous);
            }
        }
        pip.getEvolutionStack().clear();
    }

    private static boolean isKnockedOut(PokemonInPlay pip) {
        if (pip == null || !(pip.getCard() instanceof PokemonCard pokemon) || pokemon.getHp() == null) {
            return false;
        }
        return pip.getDamageCounters() * 10 >= pokemon.getHp();
    }

    private int takePrizes(GameState.PlayerState winner, int prizesToAward) {
        int actualPrizes = 0;
        for (int i = 0; i < prizesToAward && !winner.getPrizeCards().isEmpty(); i++) {
            winner.getHand().add(winner.getPrizeCards().remove(0));
            actualPrizes++;
        }
        return actualPrizes;
    }

    private String cardId(Card card) {
        return card.getId() != null ? card.getId() : card.getName();
    }

    private GameState.PlayerState getPlayer(GameState state, String playerId) {
        return state.getPlayer1().getPlayerId().equals(playerId)
                ? state.getPlayer1()
                : state.getPlayer2();
    }

    private GameState.PlayerState getOpponent(GameState state, String playerId) {
        return state.getPlayer1().getPlayerId().equals(playerId)
                ? state.getPlayer2()
                : state.getPlayer1();
    }
}
