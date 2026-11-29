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
 * E2E: P1 attacks P2's active Pokémon, causes a knockout, P1 takes a prize card,
 * and P2's bench Pokémon is auto-promoted to active.
 *
 * <p>Scenario:
 * <ul>
 *   <li>P1 active = Caterpie with a 40-damage free-cost attack.</li>
 *   <li>P2 active = Weedle (40 HP, 0 damage counters). 40 damage => KO.</li>
 *   <li>P2 bench[0] = Pidgey (spare Pokémon that gets auto-promoted).</li>
 *   <li>P1 starts with 6 prize cards; after 1 non-EX KO should have 5.</li>
 * </ul>
 */
class KnockoutPrizeIntegrationTest extends GameScenarioBase {

    @Test
    void attack_knocksOutP2Active_prizeDecreased_benchPromoted() {
        String gameId = "ko-prize-" + UUID.randomUUID();
        GameState state = buildState(gameId);
        persistGame(state);

        int prizesBefore = state.getPlayer1().getPrizeCards().size();
        assertEquals(6, prizesBefore, "P1 should start with 6 prize cards");

        // P1 attacks with attackIndex=0 (40 damage, free cost)
        ActionRequest attackAction = new ActionRequest(
                "ATTACK", "p1",
                null, null, 0, null, null, null, null, null, null, null, null);
        applyAction(gameId, attackAction);

        // KO creates a CHOOSE_PRIZE_CARD decision — resolve it by selecting PRIZE_0
        GameState afterAttack = applyAction(gameId, resolvePrizeSelection("p1", "PRIZE_0"));

        // P1 took 1 prize (non-EX KO) → 5 prize cards remain in prize pile
        int prizesAfter = afterAttack.getPlayer1().getPrizeCards().size();
        assertEquals(5, prizesAfter, "P1 should have 5 prize cards after 1 non-EX KO");

        // P2's bench Pokémon was auto-promoted to active
        PokemonCard newActive = (PokemonCard) afterAttack.getPlayer2().getActivePokemon().getCard();
        assertEquals("Pidgey", newActive.getName(),
                "P2's bench Pokémon (Pidgey) should be promoted to active after KO");

        // P2's bench should now be empty
        assertTrue(afterAttack.getPlayer2().getBench().isEmpty(),
                "P2's bench should be empty after promotion");
    }

    // ------------------------------------------------------------------
    // State builder
    // ------------------------------------------------------------------

    private GameState buildState(String gameId) {
        // --- P1 active: Caterpie with a 40-damage free-cost attack ---
        PokemonCard caterpie = new PokemonCard();
        caterpie.setId("test-caterpie");
        caterpie.setName("Caterpie");
        caterpie.setSupertype("Pokémon");
        caterpie.setHp(60);
        caterpie.setStage(CardStage.BASIC);
        caterpie.setSubtypes(List.of("Basic"));
        caterpie.setTypes(List.of("Grass"));
        caterpie.setRetreatCost(List.of());
        Attack tackle = new Attack("Tackle", "40", List.of(), null);
        caterpie.setAttacks(List.of(tackle));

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
        p1.setPrizeCards(buildPrizeCards(6));
        p1.setFirstPlayer(false);
        p1.setHasPlayedFirstTurn(true);

        // --- P2 active: Weedle (40 HP, 0 damage counters) ---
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

        // --- P2 bench[0]: Pidgey (spare Pokémon for auto-promotion) ---
        PokemonCard pidgey = new PokemonCard();
        pidgey.setId("test-pidgey");
        pidgey.setName("Pidgey");
        pidgey.setSupertype("Pokémon");
        pidgey.setHp(60);
        pidgey.setStage(CardStage.BASIC);
        pidgey.setSubtypes(List.of("Basic"));
        pidgey.setTypes(List.of("Colorless"));
        pidgey.setRetreatCost(List.of());
        pidgey.setAttacks(List.of());

        PokemonInPlay pidgeyInPlay = new PokemonInPlay();
        pidgeyInPlay.setCard(pidgey);
        pidgeyInPlay.setAttachedEnergies(new ArrayList<>());
        pidgeyInPlay.setTurnsInPlay(1);

        GameState.PlayerState p2 = new GameState.PlayerState();
        p2.setPlayerId("p2");
        p2.setPlayerName("Player 2");
        p2.setActivePokemon(weedleInPlay);
        p2.setBench(new ArrayList<>(List.of(pidgeyInPlay)));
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
