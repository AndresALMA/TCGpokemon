package ar.edu.utn.frc.tup.piii.engine.attack.handlers;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AttackModifierHandlerTest {

    @Test
    void handle_attachedToolModifiesDamage_toolEffectFires() {
        EffectRegistry registry = new EffectRegistry();
        boolean[] fired = {false};

        String toolId = "g-booster";
        String attackName = "G Booster";
        registry.registerAttack(toolId, attackName, new AttackEffect() {
            @Override
            public void modifyDamage(AttackContext ctx) {
                ctx.addBonusDamage(100);
                fired[0] = true;
            }
        });

        AttackContext ctx = ctx(registry, "card-id", attackName);
        TrainerCard tool = new TrainerCard();
        tool.setId(toolId);
        tool.setName("G Booster");
        ctx.getAttacker().setAttachedTool(tool);

        boolean result = new AttackModifierHandler(registry).handle(ctx);

        assertTrue(result);
        assertTrue(fired[0], "Tool attack effect must fire via modifyDamage");
        assertEquals(100, ctx.getBonusDamage());
    }

    @Test
    void handle_attachedToolPassiveBonus_addsBonus() {
        EffectRegistry registry = new EffectRegistry();

        String toolId = "muscle-band";
        registry.registerPassive(toolId, new PassiveEffect() {
            @Override
            public int modifyAttackerBonus(AttackContext ctx) {
                return 20;
            }
        });

        AttackContext ctx = ctx(registry, "card-id", "Tackle");
        TrainerCard tool = new TrainerCard();
        tool.setId(toolId);
        tool.setName("Muscle Band");
        ctx.getAttacker().setAttachedTool(tool);

        new AttackModifierHandler(registry).handle(ctx);

        assertEquals(20, ctx.getBonusDamage(), "Muscle Band passive must add +20 bonus damage");
    }

    @Test
    void handle_nextTurnAttackBoost_consumedAndAdded() {
        EffectRegistry registry = new EffectRegistry();
        AttackContext ctx = ctx(registry, "card-id", "Tackle");
        ctx.getAttacker().setNextTurnAttackBoost(30);

        new AttackModifierHandler(registry).handle(ctx);

        assertEquals(30, ctx.getBonusDamage(), "Next-turn attack boost must be added to bonus");
        assertEquals(0, ctx.getAttacker().getNextTurnAttackBoost(), "Boost must be consumed (reset to 0)");
    }

    @Test
    void handle_benchedAllyWithAllyBonus_bonusAdded() {
        EffectRegistry registry = new EffectRegistry();

        String allyCardId = "cheering-bone-pokemon";
        registry.registerPassive(allyCardId, new PassiveEffect() {
            @Override
            public int allyAttackBonus(PokemonInPlay holder, AttackContext ctx) {
                return 10;
            }
        });

        AttackContext ctx = ctx(registry, "attacker-card", "Tackle");
        // Add a benched ally with the registered card ID
        PokemonInPlay ally = pip(allyCardId, 80);
        ctx.getState().getPlayer1().getBench().add(ally);

        new AttackModifierHandler(registry).handle(ctx);

        assertEquals(10, ctx.getBonusDamage(), "Benched ally with passive must contribute +10");
    }

    @Test
    void handle_noTool_noBoost_noAlly_returnsTrue() {
        EffectRegistry registry = new EffectRegistry();
        AttackContext ctx = ctx(registry, "card-id", "Splash");

        boolean result = new AttackModifierHandler(registry).handle(ctx);

        assertTrue(result);
        assertEquals(0, ctx.getBonusDamage());
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private AttackContext ctx(EffectRegistry registry, String attackerId, String attackName) {
        GameState state = state();
        PokemonInPlay attacker = pip(attackerId, 60);
        PokemonInPlay defender = pip("defender-card", 120);

        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack(attackName, "30", List.of(), ""));
        ctx.setEffectRegistry(registry);
        ctx.setPub(e -> { });
        return ctx;
    }

    private GameState state() {
        GameState state = new GameState();
        state.setGameId("game");
        state.setCurrentPlayerId("p1");
        state.setPlayer1(player("p1"));
        state.setPlayer2(player("p2"));
        return state;
    }

    private GameState.PlayerState player(String id) {
        GameState.PlayerState p = new GameState.PlayerState();
        p.setPlayerId(id);
        p.setHand(new ArrayList<>());
        p.setDeck(new ArrayList<>());
        p.setDiscardPile(new ArrayList<>());
        p.setBench(new ArrayList<>());
        p.setPrizeCards(new ArrayList<>());
        return p;
    }

    private PokemonInPlay pip(String id, int hp) {
        PokemonInPlay pip = new PokemonInPlay();
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName(id);
        card.setHp(hp);
        card.setStage(CardStage.BASIC);
        card.setAttacks(new ArrayList<>());
        card.setWeaknesses(new ArrayList<>());
        card.setResistances(new ArrayList<>());
        pip.setCard(card);
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setAttachedTools(new ArrayList<>());
        return pip;
    }
}
