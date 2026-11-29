package ar.edu.utn.frc.tup.piii.engine.attack;

import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.events.DamageDealtEvent;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.WeaknessResistance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AttackPipelineTest {

    private GameState state;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;
    private List<GameEvent> events;

    @BeforeEach
    void setUp() {
        state = new GameState();
        state.setGameId("game");
        state.setStatus(GameStatus.ACTIVE);
        state.setTurn(1);
        state.setRngSeed(1L);
        state.setCurrentPlayerId("p1");
        state.setPlayer1(player("p1"));
        state.setPlayer2(player("p2"));

        PokemonCard attackerCard = pokemon("attacker", 100, "Grass");
        attackerCard.setAttacks(List.of(new Attack("Vine Whip", "30", List.of(), "")));
        attacker = inPlay(attackerCard);
        state.getPlayer1().setActivePokemon(attacker);

        PokemonCard defenderCard = pokemon("defender", 80, "Water");
        defenderCard.setWeaknesses(List.of(new WeaknessResistance("Grass", "x2")));
        defender = inPlay(defenderCard);
        state.getPlayer2().setActivePokemon(defender);
        events = new ArrayList<>();
    }

    @Test
    void attackPipeline_successfulAttack_dealsDamageCounters() {
        AttackContext result = execute(new CoinFlipper());

        assertFalse(result.isInterrupted());
        assertEquals(60, result.getFinalDamage());
        assertEquals(6, defender.getDamageCounters());
    }

    @Test
    void confusion_onTails_dealsSelfDamageAndAbortsAttack() {
        attacker.getStatusConditions().applyExclusive(ExclusiveStatusCondition.CONFUSED, 1);

        AttackContext result = execute(new FixedCoinFlipper(false));

        assertTrue(result.isInterrupted());
        assertEquals(3, attacker.getDamageCounters());
        assertEquals(0, defender.getDamageCounters());
        assertEquals(1, events.stream().filter(DamageDealtEvent.class::isInstance).count());
    }

    @Test
    void attackPipeline_confusionHeads_continuesAttack() {
        attacker.getStatusConditions().applyExclusive(ExclusiveStatusCondition.CONFUSED, 1);

        AttackContext result = execute(new FixedCoinFlipper(true));

        assertFalse(result.isInterrupted());
        assertEquals(0, attacker.getDamageCounters());
        assertEquals(6, defender.getDamageCounters());
    }

    @Test
    void confusionTails_selfKnockout_pendingPrizeSelectionThenGameOver() {
        // After self-KO by confusion: CHOOSE_PRIZE_CARD pending for the winner (p2).
        // Once p2 picks their prize, the game ends (no bench for p1 to promote to).
        ((PokemonCard) attacker.getCard()).setHp(30);
        attacker.getStatusConditions().applyExclusive(ExclusiveStatusCondition.CONFUSED, 1);

        execute(new FixedCoinFlipper(false));

        assertNull(state.getPlayer1().getActivePokemon(), "loser active must be null after KO");
        assertTrue(events.stream().anyMatch(event -> event.getClass().getSimpleName().equals("KnockoutEvent")));

        // Prize selection is now pending — game is NOT over yet
        ar.edu.utn.frc.tup.piii.engine.state.PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd, "CHOOSE_PRIZE_CARD must be pending after KO");
        assertEquals("CHOOSE_PRIZE_CARD", pd.getType());
        assertEquals("p2", pd.getPlayerId(), "winner (p2) must select their prize");
        assertFalse(state.isGameOver(), "game must not be over while prize selection is pending");

        // Simulate prize resolution: take one prize from p2's prizes
        simulatePrizeResolution(state, "p2", 1, new KnockoutResolver(new VictoryConditionChecker()), events);

        // After prize selection + no p1 bench → game over
        assertTrue(state.isGameOver(), "game must end after prize is taken with no p1 bench");
        assertEquals("p2", state.getWinnerId());
    }

    @Test
    void attackPipeline_knockout_createsChoosePrizeDecision() {
        // After KO: CHOOSE_PRIZE_CARD is pending for the winner.
        // Bench promotion happens after the winner resolves their prize selection.
        ((PokemonCard) defender.getCard()).setHp(60);
        state.getPlayer2().getBench().add(inPlay(pokemon("bench", 70, "Water")));

        execute(new CoinFlipper());

        assertTrue(events.stream().anyMatch(event -> event.getClass().getSimpleName().equals("KnockoutEvent")));
        ar.edu.utn.frc.tup.piii.engine.state.PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd, "CHOOSE_PRIZE_CARD must be pending after KO");
        assertEquals("CHOOSE_PRIZE_CARD", pd.getType());
        assertEquals("p1", pd.getPlayerId(), "winner (p1) must select their prize");
        // Prize still in prizeCards (not taken yet)
        assertEquals(6, state.getPlayer1().getPrizeCards().size(), "prizes must not be taken before decision resolves");
    }

    /**
     * Simulates resolving a CHOOSE_PRIZE_CARD decision by taking the first N prizes
     * from the winner's prize zone, then delegating to promoteOrAsk for the loser.
     */
    private void simulatePrizeResolution(GameState gs, String winnerId, int count,
                                          KnockoutResolver resolver, List<GameEvent> evts) {
        ar.edu.utn.frc.tup.piii.engine.state.PendingDecision pd = gs.getPendingDecision();
        if (pd == null || !"CHOOSE_PRIZE_CARD".equals(pd.getType())) {
            return;
        }
        String loserId = pd.getContext() != null && pd.getContext().startsWith("loser=")
                ? pd.getContext().substring("loser=".length()) : null;
        GameState.PlayerState winner = gs.getPlayer1().getPlayerId().equals(winnerId)
                ? gs.getPlayer1() : gs.getPlayer2();
        for (int i = 0; i < count && !winner.getPrizeCards().isEmpty(); i++) {
            winner.getHand().add(winner.getPrizeCards().remove(0));
        }
        gs.setPendingDecision(null);
        if (loserId != null) {
            GameState.PlayerState loser = gs.getPlayer1().getPlayerId().equals(loserId)
                    ? gs.getPlayer1() : gs.getPlayer2();
            resolver.promoteOrAsk(gs, loser, evts::add);
        } else {
            resolver.checkVictoryFinal(gs, evts::add);
        }
    }

    private AttackContext execute(CoinFlipper flipper) {
        AttackContext ctx = new AttackContext(state, "p1", 0, events::add,
                new DamageCalculator(), new StatusEffectManager(flipper), flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        return new AttackPipeline(new ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry()).execute(ctx);
    }

    private GameState.PlayerState player(String playerId) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(playerId);
        player.setHand(new ArrayList<>());
        player.setDeck(new ArrayList<>());
        player.setDiscardPile(new ArrayList<>());
        player.setPrizeCards(new ArrayList<>(List.of(
                pokemon(playerId + "-p1", 60, "Colorless"),
                pokemon(playerId + "-p2", 60, "Colorless"),
                pokemon(playerId + "-p3", 60, "Colorless"),
                pokemon(playerId + "-p4", 60, "Colorless"),
                pokemon(playerId + "-p5", 60, "Colorless"),
                pokemon(playerId + "-p6", 60, "Colorless")
        )));
        player.setBench(new ArrayList<>());
        return player;
    }

    private PokemonInPlay inPlay(Card card) {
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        return pip;
    }

    private PokemonCard pokemon(String name, int hp, String type) {
        PokemonCard pokemon = new PokemonCard();
        pokemon.setId(name);
        pokemon.setName(name);
        pokemon.setHp(hp);
        pokemon.setTypes(List.of(type));
        pokemon.setRetreatCost(List.of());
        pokemon.setAttacks(List.of());
        pokemon.setWeaknesses(List.of());
        pokemon.setResistances(List.of());
        return pokemon;
    }

    private static class FixedCoinFlipper extends CoinFlipper {
        private final boolean result;

        FixedCoinFlipper(boolean result) {
            this.result = result;
        }

        @Override
        public boolean flip(GameState state) {
            return result;
        }
    }
}
