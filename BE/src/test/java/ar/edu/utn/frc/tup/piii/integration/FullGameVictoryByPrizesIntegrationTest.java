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
 * E2E: P1 collects the last prize card by knocking out P2's active Pokémon,
 * triggering an immediate game-over with P1 as winner (victory by prizes).
 *
 * <p>Scenario:
 * <ul>
 *   <li>P1 has 1 prize card remaining (5 already collected).</li>
 *   <li>P1 active = Caterpie with a 40-damage free-cost attack.</li>
 *   <li>P2 active = Weedle (40 HP, 0 damage counters). 40 damage => KO.</li>
 *   <li>P2 has no bench — cannot promote after KO.</li>
 *   <li>Expected: P1 takes last prize → gameOver=true, winnerId="p1".</li>
 * </ul>
 */
class FullGameVictoryByPrizesIntegrationTest extends GameScenarioBase {

    @Test
    void attack_takesLastPrize_gameOver_p1Wins() {
        String gameId = "victory-prizes-" + UUID.randomUUID();
        GameState state = buildState(gameId);
        persistGame(state);

        assertEquals(1, state.getPlayer1().getPrizeCards().size(),
                "P1 should start this scenario with exactly 1 prize card remaining");
        assertFalse(state.isGameOver(), "Game should be active before the winning attack");

        ActionRequest attackAction = new ActionRequest(
                "ATTACK", "p1",
                null, null, 0, null, null, null, null, null, null, null, null);
        applyAction(gameId, attackAction);

        // KO creates a CHOOSE_PRIZE_CARD decision — resolve it; taking the last prize triggers victory
        GameState afterAttack = applyAction(gameId, resolvePrizeSelection("p1", "PRIZE_0"));

        assertTrue(afterAttack.isGameOver(),
                "Game should be over after P1 takes the last prize card");
        assertEquals("p1", afterAttack.getWinnerId(),
                "P1 should be the winner after collecting all prize cards");
        assertEquals(0, afterAttack.getPlayer1().getPrizeCards().size(),
                "P1's prize pile should be empty after collecting all prizes");
    }

    // ------------------------------------------------------------------
    // State builder
    // ------------------------------------------------------------------

    private GameState buildState(String gameId) {
        // P1 active: Caterpie with a 40-damage free-cost attack
        PokemonCard caterpie = new PokemonCard();
        caterpie.setId("test-caterpie");
        caterpie.setName("Caterpie");
        caterpie.setSupertype("Pokémon");
        caterpie.setHp(60);
        caterpie.setStage(CardStage.BASIC);
        caterpie.setSubtypes(List.of("Basic"));
        caterpie.setTypes(List.of("Grass"));
        caterpie.setRetreatCost(List.of());
        caterpie.setAttacks(List.of(new Attack("Tackle", "40", List.of(), null)));

        PokemonInPlay p1Active = new PokemonInPlay();
        p1Active.setCard(caterpie);
        p1Active.setAttachedEnergies(new ArrayList<>());
        p1Active.setTurnsInPlay(2);

        GameState.PlayerState p1 = new GameState.PlayerState();
        p1.setPlayerId("p1");
        p1.setPlayerName("Player 1");
        p1.setActivePokemon(p1Active);
        p1.setBench(new ArrayList<>());
        p1.setHand(new ArrayList<>());
        p1.setDeck(new ArrayList<>());
        p1.setDiscardPile(new ArrayList<>());
        p1.setPrizeCards(buildPrizeCards(1)); // only 1 prize left — next KO wins
        p1.setFirstPlayer(false);
        p1.setHasPlayedFirstTurn(true);

        // P2 active: Weedle (40 HP) — will be KO'd by 40-damage Tackle
        PokemonCard weedle = new PokemonCard();
        weedle.setId("test-weedle");
        weedle.setName("Weedle");
        weedle.setSupertype("Pokémon");
        weedle.setHp(40);
        weedle.setStage(CardStage.BASIC);
        weedle.setSubtypes(List.of("Basic"));
        weedle.setTypes(List.of("Grass"));
        weedle.setRetreatCost(List.of());
        weedle.setAttacks(List.of());
        weedle.setEx(false);

        PokemonInPlay weedleInPlay = new PokemonInPlay();
        weedleInPlay.setCard(weedle);
        weedleInPlay.setAttachedEnergies(new ArrayList<>());
        weedleInPlay.setDamageCounters(0);
        weedleInPlay.setTurnsInPlay(1);

        GameState.PlayerState p2 = new GameState.PlayerState();
        p2.setPlayerId("p2");
        p2.setPlayerName("Player 2");
        p2.setActivePokemon(weedleInPlay);
        p2.setBench(new ArrayList<>()); // no bench — cannot promote after KO
        p2.setHand(new ArrayList<>());
        p2.setDeck(new ArrayList<>());
        p2.setDiscardPile(new ArrayList<>());
        p2.setPrizeCards(buildPrizeCards(6));
        p2.setFirstPlayer(true);
        p2.setHasPlayedFirstTurn(true);

        GameState state = new GameState();
        state.setGameId(gameId);
        state.setStatus(GameStatus.ACTIVE);
        state.setTurnPhase(TurnPhase.MAIN);
        state.setTurn(2);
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
