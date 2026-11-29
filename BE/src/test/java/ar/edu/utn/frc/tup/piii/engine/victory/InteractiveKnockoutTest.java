package ar.edu.utn.frc.tup.piii.engine.victory;

import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class InteractiveKnockoutTest {

    private KnockoutResolver knockoutResolver;
    private GameEventPublisher publisher;
    private List<GameEvent> events;

    @BeforeEach
    void setUp() {
        knockoutResolver = new KnockoutResolver(new VictoryConditionChecker());
        events = new ArrayList<>();
        publisher = events::add;
    }

    private GameState createInteractiveState() {
        GameState state = new GameState();
        state.setStatus(GameStatus.ACTIVE);
        state.setInteractiveSetup(true);
        state.setGameId("test-game");
        state.setTurn(1);
        state.setCurrentPlayerId("p1");
        state.setTurnPhase(TurnPhase.BETWEEN_TURNS);

        state.setPlayer1(createPlayer("p1", 60, 60)); // Active HP 60, Damage 60 (KO)
        state.setPlayer2(createPlayer("p2", 60, 0));  // Active HP 60, Damage 0

        // Give player 1 some bench Pokemon
        state.getPlayer1().getBench().add(createPokemonInPlay("bench1_0"));
        state.getPlayer1().getBench().add(createPokemonInPlay("bench1_1"));

        // Give player 2 some bench Pokemon
        state.getPlayer2().getBench().add(createPokemonInPlay("bench2_0"));

        return state;
    }

    private GameState.PlayerState createPlayer(String id, int hp, int damage) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(id);
        player.setHand(new ArrayList<>());
        
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            deck.add(pokemon(id + "-deck-" + i));
        }
        player.setDeck(deck);
        
        player.setDiscardPile(new ArrayList<>());
        player.setPrizeCards(new ArrayList<>(List.of(pokemon("prize1"), pokemon("prize2"))));
        player.setBench(new ArrayList<>());

        PokemonInPlay active = new PokemonInPlay();
        PokemonCard card = pokemon(id + "-active");
        card.setHp(hp);
        active.setCard(card);
        active.setDamageCounters(damage / 10);
        player.setActivePokemon(active);

        return player;
    }

    private PokemonInPlay createPokemonInPlay(String name) {
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(pokemon(name));
        return pip;
    }

    private PokemonCard pokemon(String name) {
        PokemonCard card = new PokemonCard();
        card.setId(name);
        card.setName(name);
        card.setHp(60);
        card.setStage(ar.edu.utn.frc.tup.piii.engine.enums.CardStage.BASIC);
        return card;
    }

    @Test
    void testSinglePromotionChoiceInInteractiveSetup() {
        GameState state = createInteractiveState();
        // Player 1's active is KO'd, Player 2's active is not.
        assertTrue(state.getPlayer1().getActivePokemon().getDamageCounters() * 10 >= 60);

        knockoutResolver.resolveKnockoutsSimultaneous(state, publisher);

        // Active should be cleared (null) rather than auto-promoted
        assertNull(state.getPlayer1().getActivePokemon());
        // Player 2's active is untouched
        assertNotNull(state.getPlayer2().getActivePokemon());

        // A pending decision of type CHOOSE_ACTIVE_PROMOTION should be generated for p1
        PendingDecision decision = state.getPendingDecision();
        assertNotNull(decision);
        assertEquals("CHOOSE_ACTIVE_PROMOTION", decision.getType());
        assertEquals("p1", decision.getPlayerId());
        assertEquals(2, decision.getRevealedOptions().size());
        assertEquals("BENCH_0", decision.getRevealedOptions().get(0));
        assertEquals("BENCH_1", decision.getRevealedOptions().get(1));
        assertEquals("", decision.getContext());
    }

    @Test
    void testDualPromotionChoicesSimultaneousKO() {
        GameState state = createInteractiveState();
        // Set Player 2's active to also be KO'd
        state.getPlayer2().getActivePokemon().setDamageCounters(6);

        knockoutResolver.resolveKnockoutsSimultaneous(state, publisher);

        // Both actives should be cleared
        assertNull(state.getPlayer1().getActivePokemon());
        assertNull(state.getPlayer2().getActivePokemon());

        // A pending decision should be created for P1 with context pointing to P2
        PendingDecision decision = state.getPendingDecision();
        assertNotNull(decision);
        assertEquals("CHOOSE_ACTIVE_PROMOTION", decision.getType());
        assertEquals("p1", decision.getPlayerId());
        assertEquals("PENDING_PROMOTION:p2", decision.getContext());
    }

    @Test
    void testSuddenDeathTriggerOnSimultaneousKOWithoutBench() {
        GameState state = createInteractiveState();
        // Set Player 2's active to also be KO'd
        state.getPlayer2().getActivePokemon().setDamageCounters(6);

        // Clear bench for both players so no promotions can happen
        state.getPlayer1().getBench().clear();
        state.getPlayer2().getBench().clear();

        knockoutResolver.resolveKnockoutsSimultaneous(state, publisher);

        // Sudden death should trigger and reset the game state
        assertTrue(state.isSuddenDeathRestarted());
    }
}
