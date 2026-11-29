package ar.edu.utn.frc.tup.piii.engine.setup;

import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.events.MulliganDeclaredEvent;
import ar.edu.utn.frc.tup.piii.engine.events.OpponentDrewExtraCardEvent;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class GameSetup {

    private static final int HAND_SIZE = 7;
    private static final int PRIZE_COUNT = 6;
    private static final int SUDDEN_DEATH_PRIZE_COUNT = 1;
    private static final int MAX_BENCH = 5;

    private final CoinFlipper coinFlipper;

    public GameSetup(CoinFlipper coinFlipper) {
        this.coinFlipper = coinFlipper;
    }

    public void execute(GameState state, GameEventPublisher pub) {
        shufflePlayerDeck(state, state.getPlayer1());
        shufflePlayerDeck(state, state.getPlayer2());
        setupBoard(state, PRIZE_COUNT, pub);

        boolean player1First = coinFlipper.flip(state);
        state.getPlayer1().setFirstPlayer(player1First);
        state.getPlayer2().setFirstPlayer(!player1First);
        state.setCurrentPlayerId(player1First
                ? state.getPlayer1().getPlayerId()
                : state.getPlayer2().getPlayerId());
        state.setStatus(GameStatus.ACTIVE);
    }

    public void startInteractiveSetup(GameState state, GameEventPublisher pub) {
        shufflePlayerDeck(state, state.getPlayer1());
        shufflePlayerDeck(state, state.getPlayer2());

        boolean player1WinsCoin = coinFlipper.flip(state);
        String winnerId = player1WinsCoin ? state.getPlayer1().getPlayerId() : state.getPlayer2().getPlayerId();

        PendingDecision decision = new PendingDecision();
        decision.setType("CHOOSE_FIRST_PLAYER");
        decision.setPlayerId(winnerId);
        decision.setRevealedOptions(List.of("GO_FIRST", "GO_SECOND"));
        decision.setContext("");

        state.setPendingDecision(decision);
        state.setStatus(GameStatus.ACTIVE);
    }

    public void resetForSuddenDeath(GameState state, GameEventPublisher pub) {
        if (state.getRngSeed() == null) {
            state.setRngSeed(new java.security.SecureRandom().nextLong());
        }
        long seed = state.getRngSeed();
        state.setRngSeed(seed + 1);
        collectAllToDeck(state.getPlayer1());
        collectAllToDeck(state.getPlayer2());
        shufflePlayerDeck(state, state.getPlayer1());
        shufflePlayerDeck(state, state.getPlayer2());
        setupBoard(state, SUDDEN_DEATH_PRIZE_COUNT, pub);
        resetPerTurnFlags(state.getPlayer1());
        resetPerTurnFlags(state.getPlayer2());
        state.setStadium(null);
        state.setTurnPhase(TurnPhase.MAIN);
    }

    private void setupBoard(GameState state, int prizeCount, GameEventPublisher pub) {
        draw(state.getPlayer1(), HAND_SIZE);
        draw(state.getPlayer2(), HAND_SIZE);

        runMulligans(state, state.getPlayer1(), state.getPlayer2(), pub);
        runMulligans(state, state.getPlayer2(), state.getPlayer1(), pub);

        placeField(state.getPlayer1());
        placeField(state.getPlayer2());
        setPrizeCards(state.getPlayer1(), prizeCount);
        setPrizeCards(state.getPlayer2(), prizeCount);
    }

    private void collectAllToDeck(GameState.PlayerState player) {
        if (player.getActivePokemon() != null) {
            collectInPlay(player, player.getActivePokemon());
            player.setActivePokemon(null);
        }
        for (PokemonInPlay benched : player.getBench()) {
            collectInPlay(player, benched);
        }
        player.getBench().clear();
        player.getDeck().addAll(player.getHand());
        player.getHand().clear();
        player.getDeck().addAll(player.getDiscardPile());
        player.getDiscardPile().clear();
        player.getDeck().addAll(player.getPrizeCards());
        player.getPrizeCards().clear();
    }

    private void collectInPlay(GameState.PlayerState player, PokemonInPlay pip) {
        if (pip.getCard() != null) {
            player.getDeck().add(pip.getCard());
        }
        if (pip.getAttachedEnergies() != null) {
            player.getDeck().addAll(pip.getAttachedEnergies());
        }
        player.getDeck().addAll(pip.getAttachedTools());
    }

    private void resetPerTurnFlags(GameState.PlayerState player) {
        player.setAttachedEnergyThisTurn(false);
        player.setUsedSupporterThisTurn(false);
        player.setRetreatUsedThisTurn(false);
        player.setPlayedStadiumThisTurn(false);
    }

    private void shufflePlayerDeck(GameState state, GameState.PlayerState player) {
        if (state.getRngSeed() == null) {
            state.setRngSeed(new java.security.SecureRandom().nextLong());
        }
        long seed = state.getRngSeed();
        player.setDeck(new DeckShuffler(seed).shuffle(player.getDeck()));
        state.setRngSeed(seed + 1);
    }

    private void runMulligans(GameState state, GameState.PlayerState player,
                              GameState.PlayerState opponent, GameEventPublisher pub) {
        int opponentExtraCards = 0;
        int mulligans = 1;
        while (hasNoBasic(player.getHand())) {
            pub.publish(new MulliganDeclaredEvent(state.getGameId(), player.getPlayerId(), state.getTurn(),
                    Instant.now(), mulligans));
            player.getDeck().addAll(player.getHand());
            player.getHand().clear();
            if (hasNoBasic(player.getDeck())) {
                throw new IllegalStateException("Cannot setup game: player " + player.getPlayerId()
                        + " has no Basic Pokémon available after mulligan");
            }
            shufflePlayerDeck(state, player);
            draw(player, HAND_SIZE);

            if (!opponent.getDeck().isEmpty()) {
                opponent.getHand().add(opponent.getDeck().remove(0));
                opponentExtraCards++;
            }
            pub.publish(new OpponentDrewExtraCardEvent(state.getGameId(), opponent.getPlayerId(),
                    state.getTurn(), Instant.now(), opponentExtraCards));
            mulligans++;
        }
    }

    private void placeField(GameState.PlayerState player) {
        player.setActivePokemon(removeFirstBasic(player.getHand()));
        Iterator<Card> iterator = player.getHand().iterator();
        while (iterator.hasNext() && player.getBench().size() < MAX_BENCH) {
            Card card = iterator.next();
            if (isBasic(card)) {
                player.getBench().add(newInPlay(card));
                iterator.remove();
            }
        }
    }

    private PokemonInPlay removeFirstBasic(List<Card> hand) {
        Iterator<Card> iterator = hand.iterator();
        while (iterator.hasNext()) {
            Card card = iterator.next();
            if (isBasic(card)) {
                iterator.remove();
                return newInPlay(card);
            }
        }
        return null;
    }

    private PokemonInPlay newInPlay(Card card) {
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setDamageCounters(0);
        pip.setTurnsInPlay(0);
        return pip;
    }

    private void draw(GameState.PlayerState player, int count) {
        for (int i = 0; i < count && !player.getDeck().isEmpty(); i++) {
            player.getHand().add(player.getDeck().remove(0));
        }
    }

    private void setPrizeCards(GameState.PlayerState player, int count) {
        int prizeCount = Math.min(count, player.getDeck().size());
        List<Card> prizes = new ArrayList<>(player.getDeck().subList(0, prizeCount));
        player.getDeck().subList(0, prizeCount).clear();
        player.setPrizeCards(prizes);
    }

    private boolean hasNoBasic(List<Card> hand) {
        return hand.stream().noneMatch(this::isBasic);
    }

    private boolean isBasic(Card card) {
        return card instanceof PokemonCard pokemon && pokemon.getStage() == CardStage.BASIC;
    }
}
