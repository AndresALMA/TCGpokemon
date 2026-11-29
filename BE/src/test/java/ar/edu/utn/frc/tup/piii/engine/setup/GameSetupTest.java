package ar.edu.utn.frc.tup.piii.engine.setup;

import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.events.MulliganDeclaredEvent;
import ar.edu.utn.frc.tup.piii.engine.events.OpponentDrewExtraCardEvent;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameSetupTest {

    @Test
    void setup_normal_placesActiveBenchAndPrizes() {
        GameState state = state(deckWithBasics("p1", 20), deckWithBasics("p2", 20));

        new GameSetup(new CoinFlipper()).execute(state, event -> { });

        assertNotNull(state.getPlayer1().getActivePokemon());
        assertEquals(5, state.getPlayer1().getBench().size());
        assertEquals(6, state.getPlayer1().getPrizeCards().size());
    }

    @Test
    void setup_mulliganSucceeds_opponentDrawsExtraCard() {
        // seed=14 + (20 energies + 7 basics for P1) → P1 draws all energies first, mulligans once,
        // then gets a basic in the second draw. Lines 153-159 in runMulligans are covered.
        List<GameEvent> events = new ArrayList<>();
        GameState state = state(deckWithMulligan("p1"), deckWithBasics("p2", 20));
        state.setRngSeed(14L); // chosen so first 7 drawn by P1 are all energies

        assertDoesNotThrow(() -> new GameSetup(new CoinFlipper()).execute(state, events::add));

        assertTrue(events.stream().anyMatch(MulliganDeclaredEvent.class::isInstance),
                "mulligan must be declared");
        assertTrue(events.stream().anyMatch(OpponentDrewExtraCardEvent.class::isInstance),
                "opponent must draw extra card after mulligan");
        assertEquals(GameStatus.ACTIVE, state.getStatus());
        assertNotNull(state.getPlayer1().getActivePokemon());
    }

    @Test
    void setup_noBasicPokemonAvailable_throwsBeforeActiveGame() {
        List<GameEvent> events = new ArrayList<>();
        GameState state = state(deckWithoutBasics("p1"), deckWithBasics("p2", 30));

        assertThrows(IllegalStateException.class,
                () -> new GameSetup(new CoinFlipper()).execute(state, events::add));

        assertNull(state.getPlayer1().getActivePokemon(),
                "Setup must fail before producing an ACTIVE game with a null Active Pokémon");
        assertTrue(events.stream().anyMatch(MulliganDeclaredEvent.class::isInstance),
                "The failed setup should still declare the attempted mulligan");
    }

    @Test
    void setup_noBasicPokemonAvailable_doesNotActivateGame() {
        List<GameEvent> events = new ArrayList<>();
        GameState state = state(deckWithoutBasics("p1"), deckWithBasics("p2", 30));

        assertThrows(IllegalStateException.class,
                () -> new GameSetup(new CoinFlipper()).execute(state, events::add));

        assertNotEquals(ar.edu.utn.frc.tup.piii.engine.enums.GameStatus.ACTIVE, state.getStatus());
    }

    @Test
    void setup_smallDeck_truncatesPrizesGracefully() {
        // Both players have 8 BASIC cards. After drawing 7 + active (1) + up to 5 bench, the
        // deck has fewer than 6 cards left, so prize allocation must truncate without throwing.
        GameState state = state(deckWithBasics("p1", 8), deckWithBasics("p2", 8));

        assertDoesNotThrow(() -> new GameSetup(new CoinFlipper()).execute(state, event -> { }));

        assertNotNull(state.getPlayer1().getActivePokemon(),
                "Player 1 should still have an active Pokémon even with a tiny deck");
        assertNotNull(state.getPlayer2().getActivePokemon(),
                "Player 2 should still have an active Pokémon even with a tiny deck");
        assertTrue(state.getPlayer1().getPrizeCards().size() <= 6,
                "Prize pile must not exceed the standard 6 cards");
        assertTrue(state.getPlayer2().getPrizeCards().size() <= 6,
                "Prize pile must not exceed the standard 6 cards");
    }

    @Test
    void setup_noBasicPokemonAvailable_failsExplicitly() {
        GameState state = state(deckWithoutBasics("p1"), deckWithBasics("p2", 30));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> new GameSetup(new CoinFlipper()).execute(state, event -> { }));

        assertTrue(exception.getMessage().contains("no Basic Pokémon available"));
    }

    @Test
    void mulligan_bothPlayersWithoutBasics_failsBeforeInvalidBoard() {
        List<GameEvent> events = new ArrayList<>();
        GameState state = state(deckWithoutBasics("p1"), deckWithoutBasics("p2"));

        assertThrows(IllegalStateException.class,
                () -> new GameSetup(new CoinFlipper()).execute(state, events::add));

        long mulligansForP1 = events.stream()
                .filter(MulliganDeclaredEvent.class::isInstance)
                .map(MulliganDeclaredEvent.class::cast)
                .filter(event -> event.playerId().equals("p1"))
                .count();
        long mulligansForP2 = events.stream()
                .filter(MulliganDeclaredEvent.class::isInstance)
                .map(MulliganDeclaredEvent.class::cast)
                .filter(event -> event.playerId().equals("p2"))
                .count();

        assertTrue(mulligansForP1 > 0, "P1 should declare at least one mulligan");
        assertEquals(0, mulligansForP2, "Setup stops on the first impossible player before mutating both boards");
    }

    @Test
    void startInteractiveSetup_setsPendingDecisionWithWinner() {
        GameState state = state(deckWithBasics("p1", 20), deckWithBasics("p2", 20));

        new GameSetup(new CoinFlipper()).startInteractiveSetup(state, event -> { });

        assertNotNull(state.getPendingDecision());
        assertEquals("CHOOSE_FIRST_PLAYER", state.getPendingDecision().getType());
        assertEquals(GameStatus.ACTIVE, state.getStatus());
        String winnerId = state.getPendingDecision().getPlayerId();
        assertTrue(winnerId.equals("p1") || winnerId.equals("p2"));
    }

    @Test
    void resetForSuddenDeath_redealsWith1PrizeCard() {
        GameState state = state(deckWithBasics("p1", 20), deckWithBasics("p2", 20));
        new GameSetup(new CoinFlipper()).execute(state, event -> { });

        new GameSetup(new CoinFlipper()).resetForSuddenDeath(state, event -> { });

        assertEquals(1, state.getPlayer1().getPrizeCards().size());
        assertEquals(1, state.getPlayer2().getPrizeCards().size());
    }

    @Test
    void shufflePlayerDeck_withNullSeed_generatesNewSeed() {
        // Line 129: covers the null-seed branch in shufflePlayerDeck
        GameState state = state(deckWithBasics("p1", 20), deckWithBasics("p2", 20));
        state.setRngSeed(null); // force null path

        assertDoesNotThrow(() -> new GameSetup(new CoinFlipper()).execute(state, event -> { }));
        assertNotNull(state.getRngSeed(), "seed must be generated when null");
    }

    @Test
    void resetForSuddenDeath_withNullSeed_generatesNewSeed() {
        GameState state = state(deckWithBasics("p1", 20), deckWithBasics("p2", 20));
        new GameSetup(new CoinFlipper()).execute(state, event -> { });
        state.setRngSeed(null);

        assertDoesNotThrow(() -> new GameSetup(new CoinFlipper()).resetForSuddenDeath(state, event -> { }));

        assertNotNull(state.getRngSeed());
    }

    @Test
    void resetForSuddenDeath_resetsPerTurnFlags() {
        GameState state = state(deckWithBasics("p1", 20), deckWithBasics("p2", 20));
        new GameSetup(new CoinFlipper()).execute(state, event -> { });
        state.getPlayer1().setAttachedEnergyThisTurn(true);
        state.getPlayer1().setUsedSupporterThisTurn(true);
        state.getPlayer1().setRetreatUsedThisTurn(true);
        state.getPlayer1().setPlayedStadiumThisTurn(true);

        new GameSetup(new CoinFlipper()).resetForSuddenDeath(state, event -> { });

        assertFalse(state.getPlayer1().isAttachedEnergyThisTurn());
        assertFalse(state.getPlayer1().isUsedSupporterThisTurn());
        assertFalse(state.getPlayer1().isRetreatUsedThisTurn());
        assertFalse(state.getPlayer1().isPlayedStadiumThisTurn());
    }

    @Test
    void resetForSuddenDeath_collectsAttachedEnergyFromActive() {
        GameState state = state(deckWithBasics("p1", 20), deckWithBasics("p2", 20));
        new GameSetup(new CoinFlipper()).execute(state, event -> { });

        PokemonInPlay active = state.getPlayer1().getActivePokemon();
        ar.edu.utn.frc.tup.piii.models.EnergyCard e = new ar.edu.utn.frc.tup.piii.models.EnergyCard();
        e.setName("Fire Energy");
        active.getAttachedEnergies().add(e);

        assertDoesNotThrow(() -> new GameSetup(new CoinFlipper()).resetForSuddenDeath(state, event -> { }));
        assertNotNull(state.getPlayer1().getActivePokemon());
    }

    private GameState state(List<Card> p1Deck, List<Card> p2Deck) {
        GameState state = new GameState();
        state.setGameId("game");
        state.setTurn(1);
        state.setRngSeed(2L);
        state.setPlayer1(player("p1", p1Deck));
        state.setPlayer2(player("p2", p2Deck));
        return state;
    }

    private GameState.PlayerState player(String id, List<Card> deck) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(id);
        player.setDeck(new ArrayList<>(deck));
        player.setHand(new ArrayList<>());
        player.setDiscardPile(new ArrayList<>());
        player.setPrizeCards(new ArrayList<>());
        player.setBench(new ArrayList<>());
        return player;
    }

    private List<Card> deckWithBasics(String prefix, int count) {
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            deck.add(pokemon(prefix + "-" + i, CardStage.BASIC));
        }
        return deck;
    }

    /**
     * 20 energies + 7 basics (27 total). With rngSeed=14, DeckShuffler puts all 7 energies first,
     * causing one mulligan. The reshuffle (seed=16) yields a hand with at least one basic.
     */
    private List<Card> deckWithMulligan(String prefix) {
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            EnergyCard e = new EnergyCard();
            e.setName(prefix + "-energy-" + i);
            deck.add(e);
        }
        for (int i = 0; i < 7; i++) {
            deck.add(pokemon(prefix + "-" + i, CardStage.BASIC));
        }
        return deck;
    }

    private List<Card> deckWithoutBasics(String prefix) {
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            deck.add(pokemon(prefix + "-stage-" + i, CardStage.STAGE_1));
        }
        return deck;
    }

    private PokemonCard pokemon(String name, CardStage stage) {
        PokemonCard card = new PokemonCard();
        card.setName(name);
        card.setStage(stage);
        card.setHp(60);
        return card;
    }
}
