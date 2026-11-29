package ar.edu.utn.frc.tup.piii.engine.attack;

import ar.edu.utn.frc.tup.piii.engine.attack.handlers.AttackPrerequisiteHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AttackPrerequisiteHandlerTest {

    private static final String CARD_ID = "test-card";
    private static final String ATTACK_NAME = "Conditional Strike";

    private GameState state;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;

    @BeforeEach
    void setUp() {
        state = new GameState();
        state.setGameId("game");
        state.setTurn(1);
        state.setRngSeed(1L);
        state.setCurrentPlayerId("p1");

        PokemonCard attackerCard = pokemon(CARD_ID, 100, "Fire");
        attackerCard.setAttacks(List.of(new Attack(ATTACK_NAME, "40", List.of(), "")));
        attacker = pip(attackerCard);

        PokemonCard defenderCard = pokemon("defender", 80, "Water");
        defender = pip(defenderCard);

        state.setPlayer1(playerWith(attacker));
        state.setPlayer2(playerWith(defender));
    }

    @Test
    void prerequisiteFails_pipelineInterruptsAndDealsNoDamage() {
        EffectRegistry registry = new EffectRegistry();
        registry.registerAttack(CARD_ID, ATTACK_NAME, new AttackEffect() {
            @Override
            public boolean prerequisite(AttackContext ctx) { return false; }
        });

        AttackContext result = execute(registry);

        assertTrue(result.isInterrupted());
        assertEquals(0, defender.getDamageCounters());
    }

    @Test
    void prerequisitePasses_pipelineContinuesAndDealsDamage() {
        EffectRegistry registry = new EffectRegistry();
        registry.registerAttack(CARD_ID, ATTACK_NAME, new AttackEffect() {
            @Override
            public boolean prerequisite(AttackContext ctx) { return true; }
        });

        AttackContext result = execute(registry);

        assertFalse(result.isInterrupted());
        assertEquals(4, defender.getDamageCounters());
    }

    @Test
    void noEffectRegistered_prerequisiteDefaultsToTrue() {
        AttackContext result = execute(new EffectRegistry());

        assertFalse(result.isInterrupted());
        assertEquals(4, defender.getDamageCounters());
    }

    @Test
    void prerequisiteCoinFlip_tailsInterrupts_headsProceeds() {
        EffectRegistry registryTails = new EffectRegistry();
        registryTails.registerAttack(CARD_ID, ATTACK_NAME, new AttackEffect() {
            @Override
            public boolean prerequisite(AttackContext ctx) {
                return ctx.getCoinFlipper().flip(ctx.getState());
            }
        });

        AttackContext tails = executeWith(registryTails, false);
        assertTrue(tails.isInterrupted());
        assertEquals(0, defender.getDamageCounters());

        // reset defender
        defender.setDamageCounters(0);

        EffectRegistry registryHeads = new EffectRegistry();
        registryHeads.registerAttack(CARD_ID, ATTACK_NAME, new AttackEffect() {
            @Override
            public boolean prerequisite(AttackContext ctx) {
                return ctx.getCoinFlipper().flip(ctx.getState());
            }
        });

        AttackContext heads = executeWith(registryHeads, true);
        assertFalse(heads.isInterrupted());
        assertEquals(4, defender.getDamageCounters());
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private AttackContext execute(EffectRegistry registry) {
        return executeWith(registry, true);
    }

    private AttackContext executeWith(EffectRegistry registry, boolean coinResult) {
        CoinFlipper flipper = new FixedCoinFlipper(coinResult);
        AttackContext ctx = new AttackContext(state, "p1", 0, e -> {},
                new DamageCalculator(), new StatusEffectManager(flipper), flipper,
                new EnergyCostMatcher(),
                new KnockoutResolver(new VictoryConditionChecker()));
        return new AttackPipeline(registry).execute(ctx);
    }

    private PokemonCard pokemon(String id, int hp, String type) {
        PokemonCard c = new PokemonCard();
        c.setId(id);
        c.setName(id);
        c.setHp(hp);
        c.setTypes(List.of(type));
        c.setAttacks(List.of());
        c.setWeaknesses(List.of());
        c.setResistances(List.of());
        c.setRetreatCost(List.of());
        return c;
    }

    private PokemonInPlay pip(PokemonCard card) {
        PokemonInPlay p = new PokemonInPlay();
        p.setCard(card);
        return p;
    }

    private GameState.PlayerState playerWith(PokemonInPlay active) {
        GameState.PlayerState ps = new GameState.PlayerState();
        ps.setPlayerId(active == attacker ? "p1" : "p2");
        ps.setActivePokemon(active);
        ps.setHand(new ArrayList<>());
        ps.setDeck(new ArrayList<>());
        ps.setDiscardPile(new ArrayList<>());
        ps.setBench(new ArrayList<>());
        ps.setPrizeCards(new ArrayList<>(List.of(
                pokemon("prize", 60, "Colorless"),
                pokemon("prize", 60, "Colorless"),
                pokemon("prize", 60, "Colorless"),
                pokemon("prize", 60, "Colorless"),
                pokemon("prize", 60, "Colorless"),
                pokemon("prize", 60, "Colorless")
        )));
        return ps;
    }

    private static class FixedCoinFlipper extends CoinFlipper {
        private final boolean result;
        FixedCoinFlipper(boolean result) { this.result = result; }
        @Override public boolean flip(GameState state) { return result; }
    }
}
