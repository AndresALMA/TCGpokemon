package ar.edu.utn.frc.tup.piii.engine.status;

import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatusEffectManagerPassiveTest {

    private static final String POKEMON_ID = "pokemon-with-passive";
    private static final String TOOL_ID = "tool-with-passive";

    private GameState state;
    private PokemonInPlay active;

    @BeforeEach
    void setUp() {
        state = new GameState();
        state.setGameId("game");
        state.setTurn(2);
        state.setRngSeed(2L);

        PokemonCard card = new PokemonCard();
        card.setId(POKEMON_ID);
        card.setName(POKEMON_ID);
        card.setHp(100);

        active = new PokemonInPlay();
        active.setCard(card);

        GameState.PlayerState p1 = new GameState.PlayerState();
        p1.setPlayerId("p1");
        p1.setActivePokemon(active);
        p1.setHand(new ArrayList<>());
        p1.setDeck(new ArrayList<>());
        p1.setDiscardPile(new ArrayList<>());
        p1.setBench(new ArrayList<>());
        p1.setPrizeCards(new ArrayList<>());

        GameState.PlayerState p2 = new GameState.PlayerState();
        p2.setPlayerId("p2");
        p2.setHand(new ArrayList<>());
        p2.setDeck(new ArrayList<>());
        p2.setDiscardPile(new ArrayList<>());
        p2.setBench(new ArrayList<>());
        p2.setPrizeCards(new ArrayList<>());

        state.setPlayer1(p1);
        state.setPlayer2(p2);
    }

    @Test
    void pokemonPassive_processBetweenTurns_addsCounter() {
        EffectRegistry registry = new EffectRegistry();
        registry.registerPassive(POKEMON_ID, new PassiveEffect() {
            @Override
            public void processBetweenTurns(PokemonInPlay pip, GameState s) {
                pip.setDamageCounters(pip.getDamageCounters() + 1);
            }
        });

        StatusEffectManager mgr = new StatusEffectManager(new CoinFlipper(), registry);
        mgr.processBetweenTurns(state, 2, e -> {});

        assertEquals(1, active.getDamageCounters());
    }

    @Test
    void toolPassive_processBetweenTurns_addsCounter() {
        TrainerCard tool = new TrainerCard();
        tool.setId(TOOL_ID);
        active.setAttachedTool(tool);

        EffectRegistry registry = new EffectRegistry();
        registry.registerPassive(TOOL_ID, new PassiveEffect() {
            @Override
            public void processBetweenTurns(PokemonInPlay pip, GameState s) {
                pip.setDamageCounters(pip.getDamageCounters() + 2);
            }
        });

        StatusEffectManager mgr = new StatusEffectManager(new CoinFlipper(), registry);
        mgr.processBetweenTurns(state, 2, e -> {});

        assertEquals(2, active.getDamageCounters());
    }

    @Test
    void noRegistry_processBetweenTurns_noSideEffects() {
        StatusEffectManager mgr = new StatusEffectManager(new CoinFlipper());
        mgr.processBetweenTurns(state, 2, e -> {});

        assertEquals(0, active.getDamageCounters());
    }

    @Test
    void noPassiveRegistered_countersUnchanged() {
        StatusEffectManager mgr = new StatusEffectManager(new CoinFlipper(), new EffectRegistry());
        mgr.processBetweenTurns(state, 2, e -> {});

        assertEquals(0, active.getDamageCounters());
    }
}
