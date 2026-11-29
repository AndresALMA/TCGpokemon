package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionDispatcher;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.actions.ResolveSelectionAction;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.setup.GameSetup;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidTurnException;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;

import java.util.ArrayList;
import java.util.List;

/**
 * Facade class representing the Pokémon TCG Game Engine.
 * Coordinates setup, turn management, and action dispatching.
 */
public class GameEngine {

    private final GameSetup setup;
    private final TurnManager turnManager;
    private final ActionDispatcher dispatcher;

    /**
     * Initializes a new instance of the GameEngine with default rule validators,
     * action dispatchers, registries, and condition managers.
     */
    public GameEngine() {
        CoinFlipper coinFlipper = new CoinFlipper();
        EnergyCostMatcher energyMatcher = new EnergyCostMatcher();
        EffectRegistry registry = EffectRegistryFactory.build();
        StatusEffectManager statusMgr = new StatusEffectManager(coinFlipper, registry);
        VictoryConditionChecker checker = new VictoryConditionChecker();
        GameSetup setupInstance = new GameSetup(coinFlipper);
        KnockoutResolver knockoutResolver = new KnockoutResolver(checker, setupInstance);
        this.setup = setupInstance;
        this.turnManager = new TurnManager(statusMgr, knockoutResolver);
        this.dispatcher = new ActionDispatcher(
                new RuleValidator(energyMatcher, registry),
                energyMatcher,
                statusMgr,
                turnManager,
                new AttackPipeline(registry),
                new DamageCalculator(),
                coinFlipper,
                knockoutResolver,
                registry
        );
    }

    /**
     * Initializes a new instance of the GameEngine with explicit dependencies.
     * Useful for mocking and isolated unit testing.
     *
     * @param setup       the setup coordinator
     * @param turnManager the turn status manager
     * @param dispatcher  the dispatch handler for player actions
     */
    public GameEngine(GameSetup setup, TurnManager turnManager, ActionDispatcher dispatcher) {
        this.setup = setup;
        this.turnManager = turnManager;
        this.dispatcher = dispatcher;
    }

    /**
     * Configures and starts a new Pokémon TCG match.
     * Executes initial coin flips, mulligans, prize setups, and kicks off the first turn.
     *
     * @param gameId unique identifier for the game
     * @param p1Id   unique identifier for player 1
     * @param p2Id   unique identifier for player 2
     * @param deck1  list of cards for player 1's deck
     * @param deck2  list of cards for player 2's deck
     * @param pub    event publisher for broadcasting state changes
     * @return the fully initialized GameState
     */
    public GameState createGame(String gameId, String p1Id, String p2Id,
                                List<Card> deck1, List<Card> deck2,
                                GameEventPublisher pub) {
        return createGame(gameId, p1Id, p2Id, deck1, deck2, pub, false);
    }

    public GameState createGame(String gameId, String p1Id, String p2Id,
                                List<Card> deck1, List<Card> deck2,
                                GameEventPublisher pub, boolean interactive) {
        GameState state = buildInitialState(gameId, p1Id, p2Id, deck1, deck2);
        if (interactive) {
            state.setInteractiveSetup(true);
            setup.startInteractiveSetup(state, pub);
        } else {
            setup.execute(state, pub);
            turnManager.startTurn(state, pub);
        }
        return state;
    }

    /**
     * Validates and applies a game action submitted by a player.
     *
     * @param state  current state of the game
     * @param action the action to perform
     * @param pub    event publisher for broadcasting actions and outcomes
     * @return the updated GameState after applying the action
     * @throws InvalidTurnException if the game is already finished or if the player acts out of turn
     */
    public GameState applyAction(GameState state, PlayerAction action, GameEventPublisher pub) {
        if (state.isGameOver() || state.getStatus() == GameStatus.FINISHED) {
            throw new InvalidTurnException("Game is already over");
        }
        // G20: a pending decision may belong to the off-turn player (e.g. an attack rider sets it
        // right before endTurn, or Reversal Trigger fires on the defender). Its owner may resolve
        // it regardless of whose turn it is; everything else stays turn-gated.
        boolean offTurnResolution = state.getPendingDecision() != null
                && action instanceof ResolveSelectionAction
                && state.getPendingDecision().getPlayerId().equals(action.playerId());
        if (!offTurnResolution && !action.playerId().equals(state.getCurrentPlayerId())) {
            throw new InvalidTurnException("Not your turn: expected " + state.getCurrentPlayerId());
        }
        if (state.getPendingDecision() != null && !(action instanceof ResolveSelectionAction)) {
            throw new RuleViolationException("Resolve pending decision before taking another action");
        }
        return dispatcher.dispatch(action, state, pub);
    }

    private GameState buildInitialState(String gameId, String p1Id, String p2Id,
                                        List<Card> deck1, List<Card> deck2) {
        GameState state = new GameState();
        state.setGameId(gameId);
        state.setStatus(GameStatus.WAITING);
        state.setTurn(1);
        state.setRngSeed((long) gameId.hashCode());
        state.setActionLog(new ArrayList<>());
        state.setPlayer1(newPlayer(p1Id, deck1));
        state.setPlayer2(newPlayer(p2Id, deck2));
        return state;
    }

    private GameState.PlayerState newPlayer(String playerId, List<Card> deck) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(playerId);
        player.setDeck(new ArrayList<>(deck));
        player.setHand(new ArrayList<>());
        player.setBench(new ArrayList<>());
        player.setPrizeCards(new ArrayList<>());
        player.setDiscardPile(new ArrayList<>());
        return player;
    }
}
