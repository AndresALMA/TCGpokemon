package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.TrainerContext;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertNull;

class BenchSpreadModuleTest {

    @Test
    void evosoda_scansEligibleBenchPokemonWithoutDeckEvolution() {
        EffectRegistry registry = new EffectRegistry();
        new BenchSpreadModule().register(registry);
        GameState state = state();
        PokemonInPlay benched = pip("Bulbasaur");
        benched.setTurnsInPlay(1);
        state.getPlayer1().getBench().add(benched);
        TrainerContext ctx = new TrainerContext(state, new TrainerCard(), "p1", new CoinFlipper());

        registry.forTrainer("xy1-116").orElseThrow().apply(ctx);

        assertNull(state.getPendingDecision());
    }

    private GameState state() {
        GameState state = new GameState();
        state.setPlayer1(player("p1"));
        state.setPlayer2(player("p2"));
        return state;
    }

    private GameState.PlayerState player(String id) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(id);
        player.setActivePokemon(pip(id + "-active"));
        player.setBench(new ArrayList<>());
        player.setHand(new ArrayList<>());
        player.setDeck(new ArrayList<>());
        player.setDiscardPile(new ArrayList<>());
        player.setPrizeCards(new ArrayList<>());
        return player;
    }

    private PokemonInPlay pip(String name) {
        PokemonCard card = new PokemonCard();
        card.setId(name);
        card.setName(name);
        card.setHp(60);
        card.setStage(CardStage.BASIC);
        card.setAttacks(new ArrayList<>());
        card.setWeaknesses(new ArrayList<>());
        card.setResistances(new ArrayList<>());
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setAttachedTools(new ArrayList<>());
        return pip;
    }
}
