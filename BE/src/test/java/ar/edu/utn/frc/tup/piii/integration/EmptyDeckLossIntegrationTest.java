package ar.edu.utn.frc.tup.piii.integration;

import ar.edu.utn.frc.tup.piii.dtos.requests.ActionRequest;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * E2E: when a player attempts to draw from an empty deck, the engine declares
 * their opponent as the winner (empty-deck loss rule).
 *
 * <p>Scenario: it is P1's DRAW phase; P1's deck is empty. Applying DRAW triggers
 * {@code TurnManager.startTurn}, which detects the empty deck and sets gameOver=true
 * with P2 as winner.
 */
class EmptyDeckLossIntegrationTest extends GameScenarioBase {

    @Test
    void draw_withEmptyDeck_gameOver_p2Wins() {
        String gameId = "empty-deck-" + UUID.randomUUID();
        GameState state = buildState(gameId);
        persistGame(state);

        assertFalse(state.isGameOver(), "Game should not be over before the draw");

        ActionRequest drawAction = new ActionRequest(
                "DRAW", "p1",
                null, null, null, null, null, null, null, null, null, null, null);
        GameState afterDraw = applyAction(gameId, drawAction);

        assertTrue(afterDraw.isGameOver(),
                "Game should be over after drawing from empty deck");
        assertEquals("p2", afterDraw.getWinnerId(),
                "P2 should be the winner when P1 tries to draw from empty deck");
    }

    // ------------------------------------------------------------------
    // State builder
    // ------------------------------------------------------------------

    private GameState buildState(String gameId) {
        // P1: empty deck, it is their DRAW phase turn
        PokemonCard charmander = new PokemonCard();
        charmander.setId("test-charmander");
        charmander.setName("Charmander");
        charmander.setSupertype("Pokémon");
        charmander.setHp(60);
        charmander.setStage(CardStage.BASIC);
        charmander.setSubtypes(List.of("Basic"));
        charmander.setTypes(List.of("Fire"));
        charmander.setRetreatCost(List.of());
        charmander.setAttacks(List.of(new Attack("Scratch", "10", List.of(), null)));

        PokemonInPlay p1Active = new PokemonInPlay();
        p1Active.setCard(charmander);
        p1Active.setAttachedEnergies(new ArrayList<>());
        p1Active.setTurnsInPlay(2);

        GameState.PlayerState p1 = new GameState.PlayerState();
        p1.setPlayerId("p1");
        p1.setPlayerName("Player 1");
        p1.setActivePokemon(p1Active);
        p1.setBench(new ArrayList<>());
        p1.setHand(new ArrayList<>());
        p1.setDeck(new ArrayList<>()); // EMPTY deck — will trigger loss on draw
        p1.setDiscardPile(new ArrayList<>());
        p1.setPrizeCards(buildPrizeCards(6));
        // Not the first player (or has already played first turn) so draw is not skipped
        p1.setFirstPlayer(false);
        p1.setHasPlayedFirstTurn(true);

        // P2: has a deck and active Pokémon
        PokemonCard squirtle = new PokemonCard();
        squirtle.setId("test-squirtle");
        squirtle.setName("Squirtle");
        squirtle.setSupertype("Pokémon");
        squirtle.setHp(60);
        squirtle.setStage(CardStage.BASIC);
        squirtle.setSubtypes(List.of("Basic"));
        squirtle.setTypes(List.of("Water"));
        squirtle.setRetreatCost(List.of());
        squirtle.setAttacks(List.of());

        PokemonInPlay p2Active = new PokemonInPlay();
        p2Active.setCard(squirtle);
        p2Active.setAttachedEnergies(new ArrayList<>());
        p2Active.setTurnsInPlay(2);

        EnergyCard deckCard = new EnergyCard();
        deckCard.setId("energy-deck-1");
        deckCard.setName("Water Energy");
        deckCard.setSupertype("Energy");

        GameState.PlayerState p2 = new GameState.PlayerState();
        p2.setPlayerId("p2");
        p2.setPlayerName("Player 2");
        p2.setActivePokemon(p2Active);
        p2.setBench(new ArrayList<>());
        p2.setHand(new ArrayList<>());
        p2.setDeck(new ArrayList<>(List.of(deckCard)));
        p2.setDiscardPile(new ArrayList<>());
        p2.setPrizeCards(buildPrizeCards(6));
        p2.setFirstPlayer(true);
        p2.setHasPlayedFirstTurn(true);

        GameState state = new GameState();
        state.setGameId(gameId);
        state.setStatus(GameStatus.ACTIVE);
        state.setTurnPhase(TurnPhase.DRAW); // P1 must draw
        state.setTurn(3);
        state.setCurrentPlayerId("p1");
        state.setPlayer1(p1);
        state.setPlayer2(p2);
        state.setActionLog(new ArrayList<>());
        state.setRngSeed(42L);
        return state;
    }

    private List<ar.edu.utn.frc.tup.piii.models.Card> buildPrizeCards(int count) {
        List<ar.edu.utn.frc.tup.piii.models.Card> prizes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            EnergyCard card = new EnergyCard();
            card.setId("prize-" + i);
            card.setName("Prize " + i);
            card.setSupertype("Energy");
            prizes.add(card);
        }
        return prizes;
    }
}
