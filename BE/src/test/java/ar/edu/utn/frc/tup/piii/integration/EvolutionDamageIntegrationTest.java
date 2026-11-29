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
 * E2E: evolve a bench Pokémon and then use the active's attack to deal damage.
 *
 * <p>Scenario:
 * <ol>
 *   <li>P1 active = Bulbasaur (1 free attack), bench[0] = Chespin (turnsInPlay=1).</li>
 *   <li>P1 hand = [Quilladin (Stage 1, evolvesFrom="Chespin")].</li>
 *   <li>Apply EVOLVE (handIndex=0, targetBenchIndex=0) — bench[0] becomes Quilladin.</li>
 *   <li>Apply ATTACK (attackIndex=0) from active Bulbasaur — P2's active takes damage.</li>
 * </ol>
 */
class EvolutionDamageIntegrationTest extends GameScenarioBase {

    @Test
    void evolve_benchPokemon_thenAttack_dealsDamage() {
        String gameId = "evo-dmg-" + UUID.randomUUID();
        GameState state = buildState(gameId);
        persistGame(state);

        // Step 1: Evolve bench[0] Chespin -> Quilladin
        ActionRequest evolveAction = new ActionRequest(
                "EVOLVE", "p1",
                0, 0,       // handIndex=0 (Quilladin), targetBenchIndex=0 (Chespin)
                null, null, null, null, null, null, null, null, null);
        GameState afterEvolve = applyAction(gameId, evolveAction);

        PokemonCard benchCard = (PokemonCard) afterEvolve.getPlayer1().getBench().get(0).getCard();
        assertEquals("Quilladin", benchCard.getName(),
                "After evolution bench[0] should be Quilladin");

        // Step 2: Attack with active Pokémon (free-cost attack)
        ActionRequest attackAction = new ActionRequest(
                "ATTACK", "p1",
                null, null, 0, null, null, null, null, null, null, null, null);
        GameState afterAttack = applyAction(gameId, attackAction);

        assertTrue(afterAttack.getPlayer2().getActivePokemon().getDamageCounters() > 0,
                "P2's active should have damage counters after the attack");
    }

    // ------------------------------------------------------------------
    // State builder
    // ------------------------------------------------------------------

    private GameState buildState(String gameId) {
        // --- P1 active: Bulbasaur with one free-cost attack ---
        PokemonCard bulbasaur = new PokemonCard();
        bulbasaur.setId("test-bulbasaur");
        bulbasaur.setName("Bulbasaur");
        bulbasaur.setSupertype("Pokémon");
        bulbasaur.setHp(60);
        bulbasaur.setStage(CardStage.BASIC);
        bulbasaur.setSubtypes(List.of("Basic"));
        bulbasaur.setTypes(List.of("Grass"));
        bulbasaur.setRetreatCost(List.of());
        Attack freeAttack = new Attack("Scratch", "10", List.of(), null);
        bulbasaur.setAttacks(List.of(freeAttack));

        PokemonInPlay p1Active = new PokemonInPlay();
        p1Active.setCard(bulbasaur);
        p1Active.setAttachedEnergies(new ArrayList<>());
        p1Active.setTurnsInPlay(2);

        // --- P1 bench[0]: Chespin ---
        PokemonCard chespin = new PokemonCard();
        chespin.setId("test-chespin");
        chespin.setName("Chespin");
        chespin.setSupertype("Pokémon");
        chespin.setHp(60);
        chespin.setStage(CardStage.BASIC);
        chespin.setSubtypes(List.of("Basic"));
        chespin.setTypes(List.of("Grass"));
        chespin.setRetreatCost(List.of());

        PokemonInPlay chespinInPlay = new PokemonInPlay();
        chespinInPlay.setCard(chespin);
        chespinInPlay.setAttachedEnergies(new ArrayList<>());
        chespinInPlay.setTurnsInPlay(1); // already survived 1 turn; eligible for evolution

        // --- P1 hand: [Quilladin] ---
        PokemonCard quilladin = new PokemonCard();
        quilladin.setId("test-quilladin");
        quilladin.setName("Quilladin");
        quilladin.setSupertype("Pokémon");
        quilladin.setHp(90);
        quilladin.setStage(CardStage.STAGE_1);
        quilladin.setSubtypes(List.of("Stage 1"));
        quilladin.setEvolvesFrom("Chespin");
        quilladin.setTypes(List.of("Grass"));
        quilladin.setRetreatCost(List.of());
        Attack woodHammer = new Attack("Wood Hammer", "70", List.of(), null);
        quilladin.setAttacks(List.of(woodHammer));

        GameState.PlayerState p1 = new GameState.PlayerState();
        p1.setPlayerId("p1");
        p1.setPlayerName("Player 1");
        p1.setActivePokemon(p1Active);
        p1.setBench(new ArrayList<>(List.of(chespinInPlay)));
        p1.setHand(new ArrayList<>(List.of(quilladin)));
        p1.setDeck(new ArrayList<>());
        p1.setDiscardPile(new ArrayList<>());
        p1.setPrizeCards(buildPrizeCards(6));
        p1.setFirstPlayer(false); // not first player => can attack
        p1.setHasPlayedFirstTurn(true);

        // --- P2 active: Weedle (50 HP) ---
        PokemonCard weedle = new PokemonCard();
        weedle.setId("test-weedle");
        weedle.setName("Weedle");
        weedle.setSupertype("Pokémon");
        weedle.setHp(50);
        weedle.setStage(CardStage.BASIC);
        weedle.setSubtypes(List.of("Basic"));
        weedle.setTypes(List.of("Grass"));
        weedle.setRetreatCost(List.of());
        weedle.setAttacks(List.of());

        PokemonInPlay weedleInPlay = new PokemonInPlay();
        weedleInPlay.setCard(weedle);
        weedleInPlay.setAttachedEnergies(new ArrayList<>());
        weedleInPlay.setTurnsInPlay(1);

        GameState.PlayerState p2 = new GameState.PlayerState();
        p2.setPlayerId("p2");
        p2.setPlayerName("Player 2");
        p2.setActivePokemon(weedleInPlay);
        p2.setBench(new ArrayList<>());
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
