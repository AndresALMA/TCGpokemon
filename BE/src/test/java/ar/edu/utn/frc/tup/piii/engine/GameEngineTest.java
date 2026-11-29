package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.actions.DrawAction;
import ar.edu.utn.frc.tup.piii.engine.actions.ResolveSelectionAction;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidTurnException;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameEngineTest {

    private GameEngine engine;
    private GameState gameState;

    @BeforeEach
    void setUp() {
        engine = new GameEngine();
        gameState = new GameState();

        gameState.setGameId("game1");
        gameState.setPlayer1(player("player1"));
        gameState.setPlayer2(player("player2"));
        gameState.setCurrentPlayerId("player1");
        gameState.setStatus(GameStatus.ACTIVE);
        gameState.setTurnPhase(TurnPhase.DRAW);
        gameState.setTurn(1);
    }

    @Test
    void applyAction_drawAction_advancesPhaseAndDrawsCard() {
        DrawAction action = new DrawAction("game1", "player1");

        GameState result = engine.applyAction(gameState, action, event -> { });

        assertEquals(TurnPhase.MAIN, result.getTurnPhase(), "Phase should advance from DRAW to MAIN");
        assertEquals(1, result.getPlayer1().getHand().size(), "Should have drawn 1 card");
    }

    @Test
    void applyAction_drawInWrongPhase_throwsInvalidTurnException() {
        DrawAction action = new DrawAction("game1", "player1");
        gameState.setTurnPhase(TurnPhase.MAIN);

        assertThrows(InvalidTurnException.class, () -> engine.applyAction(gameState, action, event -> { }),
                "Should reject DrawAction outside DRAW phase");
    }

    @Test
    void applyAction_wrongPlayer_throwsInvalidTurnException() {
        DrawAction action = new DrawAction("game1", "player2");

        assertThrows(InvalidTurnException.class, () -> engine.applyAction(gameState, action, event -> { }));
    }

    @Test
    void applyAction_gameOver_throwsInvalidTurnException() {
        DrawAction action = new DrawAction("game1", "player1");
        gameState.setGameOver(true);

        assertThrows(InvalidTurnException.class, () -> engine.applyAction(gameState, action, event -> { }));
    }

    @Test
    void applyAction_finishedStatus_throwsInvalidTurnException() {
        DrawAction action = new DrawAction("game1", "player1");
        gameState.setStatus(GameStatus.FINISHED);

        assertThrows(InvalidTurnException.class, () -> engine.applyAction(gameState, action, event -> { }));
    }

    @Test
    void applyAction_nullAction_throwsException() {
        assertThrows(RuntimeException.class, () -> engine.applyAction(gameState, null, event -> { }));
    }

    @Test
    void applyAction_drawAction_emptyDeck_resultsInDefeat() {
        gameState.getPlayer1().getDeck().clear();
        DrawAction action = new DrawAction("game1", "player1");

        GameState result = engine.applyAction(gameState, action, event -> { });
        assertTrue(result.isGameOver(), "Game should be over if player cannot draw");
        assertEquals("player2", result.getWinnerId(), "Opponent should be the winner");
    }

    @Test
    void applyAction_pendingDecision_blocksNonResolveAction() {
        gameState.setPendingDecision(new PendingDecision("SEARCH_POKEMON", "player1", List.of("xy1-1"), null));

        assertThrows(RuleViolationException.class,
                () -> engine.applyAction(gameState, new DrawAction("game1", "player1"), event -> { }));
    }

    @Test
    void applyAction_pendingDecision_allowsResolveSelection() {
        PokemonCard option = new PokemonCard();
        option.setId("xy1-1");
        option.setName("Bulbasaur");
        gameState.getPlayer1().getDeck().clear();
        gameState.getPlayer1().getDeck().add(option);
        gameState.setPendingDecision(new PendingDecision("SEARCH_POKEMON", "player1", List.of("xy1-1"), null));

        GameState result = engine.applyAction(
                gameState,
                new ResolveSelectionAction("game1", "player1", "xy1-1"),
                event -> { });

        assertNull(result.getPendingDecision());
        assertTrue(result.getPlayer1().getHand().stream().anyMatch(c -> "xy1-1".equals(c.getId())));
    }

    @Test
    void createGame_nonInteractive_runsSetupAndStartsTurn() {
        ar.edu.utn.frc.tup.piii.engine.enums.CardStage basic =
                ar.edu.utn.frc.tup.piii.engine.enums.CardStage.BASIC;
        List<ar.edu.utn.frc.tup.piii.models.Card> deck = new java.util.ArrayList<>();
        for (int i = 0; i < 20; i++) {
            PokemonCard pc = new PokemonCard();
            pc.setId("c-" + i);
            pc.setName("Pikachu");
            pc.setHp(60);
            pc.setStage(basic);
            pc.setAttacks(new ArrayList<>());
            pc.setWeaknesses(new ArrayList<>());
            pc.setResistances(new ArrayList<>());
            deck.add(pc);
        }
        GameState result = engine.createGame("g1", "p1", "p2", deck, deck, e -> {});
        assertEquals(GameStatus.ACTIVE, result.getStatus());
        assertNotNull(result.getPlayer1().getActivePokemon());
    }

    @Test
    void createGame_interactive_setsPendingDecisionChooseFirstPlayer() {
        ar.edu.utn.frc.tup.piii.engine.enums.CardStage basic =
                ar.edu.utn.frc.tup.piii.engine.enums.CardStage.BASIC;
        List<ar.edu.utn.frc.tup.piii.models.Card> deck = new java.util.ArrayList<>();
        for (int i = 0; i < 20; i++) {
            PokemonCard pc = new PokemonCard();
            pc.setId("c-" + i);
            pc.setName("Charmander");
            pc.setHp(60);
            pc.setStage(basic);
            pc.setAttacks(new ArrayList<>());
            pc.setWeaknesses(new ArrayList<>());
            pc.setResistances(new ArrayList<>());
            deck.add(pc);
        }
        GameState result = engine.createGame("g2", "p1", "p2", deck, deck, e -> {}, true);
        assertNotNull(result.getPendingDecision());
        assertEquals("CHOOSE_FIRST_PLAYER", result.getPendingDecision().getType());
    }

    @Test
    void explicitConstructor_acceptsInjectedDependencies() {
        assertNotNull(new GameEngine(null, null, null));
    }

    @Test
    void applyAction_offTurnPlayerResolvesOwnPendingDecision_isAllowed() {
        // Simulate a scenario where the pending decision belongs to player2 but it's player1's turn.
        // player2 should be allowed to resolve their own pending decision off-turn.
        gameState.setCurrentPlayerId("player1");
        PokemonCard option = new PokemonCard();
        option.setId("off-turn-card");
        gameState.getPlayer2().getDeck().clear();
        gameState.getPlayer2().getDeck().add(option);
        gameState.setPendingDecision(
                new PendingDecision("SEARCH_POKEMON", "player2", List.of("off-turn-card"), null));

        GameState result = engine.applyAction(
                gameState,
                new ResolveSelectionAction("game1", "player2", "off-turn-card"),
                e -> {});

        assertNull(result.getPendingDecision());
        assertTrue(result.getPlayer2().getHand().stream().anyMatch(c -> "off-turn-card".equals(c.getId())));
    }

    private GameState.PlayerState player(String id) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(id);
        player.setHand(new ArrayList<>());
        player.setDeck(new ArrayList<>(List.of(
                new PokemonCard(), new PokemonCard(), new PokemonCard(),
                new PokemonCard(), new PokemonCard()
        )));
        player.setBench(new ArrayList<>());
        player.setPrizeCards(new ArrayList<>(List.of(
                new PokemonCard(), new PokemonCard(), new PokemonCard(),
                new PokemonCard(), new PokemonCard(), new PokemonCard()
        )));
        PokemonInPlay active = new PokemonInPlay();
        active.setCard(new PokemonCard());
        active.setStatusConditions(new StatusEffectSet());
        player.setActivePokemon(active);
        return player;
    }
}
