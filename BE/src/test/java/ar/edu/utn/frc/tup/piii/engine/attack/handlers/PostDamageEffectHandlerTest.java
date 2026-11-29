package ar.edu.utn.frc.tup.piii.engine.attack.handlers;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PostDamageEffectHandlerTest {

    @Test
    void handle_noKnockout_returnsTrue_andFiresRegisteredEffect() {
        EffectRegistry registry = new EffectRegistry();
        boolean[] effectFired = {false};
        registry.registerAttack("card-1", "Ember", new ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect() {
            @Override
            public void applyAfterDamage(AttackContext ctx) {
                effectFired[0] = true;
            }
        });

        AttackContext ctx = ctx(registry, 30, 60); // 30 damage → no KO (defender has 60 HP, 0 counters)

        PostDamageEffectHandler handler = new PostDamageEffectHandler(registry);
        boolean result = handler.handle(ctx);

        assertTrue(result);
        assertTrue(effectFired[0], "Registered attack effect must fire via afterDamage");
    }

    @Test
    void handle_noRegisteredEffect_returnsTrue() {
        EffectRegistry registry = new EffectRegistry();
        AttackContext ctx = ctx(registry, 0, 60);

        boolean result = new PostDamageEffectHandler(registry).handle(ctx);

        assertTrue(result);
    }

    @Test
    void handle_knockout_resolvedAndGameStateMutated() {
        EffectRegistry registry = new EffectRegistry();

        // Defender has 60 HP and 6 counters (60 damage) → KO threshold met
        GameState state = state();
        PokemonInPlay attacker = pip("attacker-card", 60);
        PokemonInPlay defender = pip("defender-card", 60);
        defender.setDamageCounters(6); // 60 damage = KO

        state.getPlayer2().getBench().add(pip("bench-card", 60));

        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack("Tackle", "60", List.of(), ""));
        ctx.setFinalDamage(60);
        ctx.setPub(e -> { });
        KnockoutResolver resolver = new KnockoutResolver(new VictoryConditionChecker());
        ctx.setKnockoutResolver(resolver);
        ctx.setEffectRegistry(registry);

        boolean result = new PostDamageEffectHandler(registry).handle(ctx);

        assertTrue(result);
        // With async prize flow: CHOOSE_PRIZE_CARD is pending; bench promotion is deferred
        ar.edu.utn.frc.tup.piii.engine.state.PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd, "CHOOSE_PRIZE_CARD must be pending after KO");
        assertEquals("CHOOSE_PRIZE_CARD", pd.getType());
        assertNull(state.getPlayer2().getActivePokemon(), "loser active must be null until prize selection resolves");

        // Simulate prize resolution → bench promotion
        state.getPlayer1().getHand().add(state.getPlayer1().getPrizeCards().remove(0));
        state.setPendingDecision(null);
        resolver.promoteOrAsk(state, state.getPlayer2(), e -> { });

        // After prize resolution, bench Pokémon is promoted
        assertEquals("bench-card", state.getPlayer2().getActivePokemon().getCard().getId());
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private AttackContext ctx(EffectRegistry registry, int finalDamage, int defenderHp) {
        GameState state = state();
        PokemonInPlay attacker = pip("card-1", 60);
        PokemonInPlay defender = pip("defender-card", defenderHp);
        // no damage counters → no KO

        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack("Ember", "30", List.of(), ""));
        ctx.setFinalDamage(finalDamage);
        ctx.setPub(e -> { });
        ctx.setKnockoutResolver(new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setEffectRegistry(registry);
        return ctx;
    }

    private GameState state() {
        GameState state = new GameState();
        state.setGameId("game");
        state.setStatus(ar.edu.utn.frc.tup.piii.engine.enums.GameStatus.ACTIVE);
        state.setTurn(1);
        state.setCurrentPlayerId("p1");
        state.setRngSeed(1L);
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
        p.setPrizeCards(new ArrayList<>(List.of(new PokemonCard(), new PokemonCard(),
                new PokemonCard(), new PokemonCard(), new PokemonCard(), new PokemonCard())));
        PokemonInPlay active = pip(id + "-active", 60);
        p.setActivePokemon(active);
        return p;
    }

    private PokemonInPlay pip(String id, int hp) {
        PokemonInPlay pip = new PokemonInPlay();
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName(id);
        card.setHp(hp);
        pip.setCard(card);
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    // ── Attacker tool effect fires ────────────────────────────────────────────

    @Test
    void handle_attackerHasTool_toolEffectFires() {
        EffectRegistry registry = new EffectRegistry();
        boolean[] toolEffectFired = {false};

        String toolId = "g-booster-id";
        String attackName = "G Booster";
        registry.registerAttack(toolId, attackName, new ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect() {
            @Override
            public void applyAfterDamage(AttackContext ctx) {
                toolEffectFired[0] = true;
            }
        });

        GameState state = state();
        PokemonInPlay attacker = pip("attacker-card", 60);
        ar.edu.utn.frc.tup.piii.models.TrainerCard tool = new ar.edu.utn.frc.tup.piii.models.TrainerCard();
        tool.setId(toolId);
        tool.setName("G Booster");
        attacker.setAttachedTool(tool);

        PokemonInPlay defender = pip("defender-card", 120);

        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack(attackName, "200", List.of(), ""));
        ctx.setFinalDamage(50); // no KO
        ctx.setPub(e -> { });
        ctx.setKnockoutResolver(new ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver(
                new ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker()));
        ctx.setEffectRegistry(registry);

        boolean result = new PostDamageEffectHandler(registry).handle(ctx);

        assertTrue(result);
        assertTrue(toolEffectFired[0], "Tool attack effect must fire via afterDamage");
    }

    // ── afterDamagedByAttack passive fires when finalDamage > 0 ──────────────

    @Test
    void handle_finalDamagePositive_defenderPassiveAfterDamagedFires() {
        EffectRegistry registry = new EffectRegistry();
        boolean[] passiveFired = {false};

        String defCardId = "defender-card";
        registry.registerPassive(defCardId, new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public void afterDamagedByAttack(PokemonInPlay defender, AttackContext ctx) {
                passiveFired[0] = true;
            }
        });

        AttackContext ctx = ctx(registry, 30, 120); // damage 30, HP 120 → no KO
        // Override defender card id to match registry key
        ((PokemonCard) ctx.getDefender().getCard()).setId(defCardId);

        boolean result = new PostDamageEffectHandler(registry).handle(ctx);

        assertTrue(result);
        assertTrue(passiveFired[0], "Defender passive afterDamagedByAttack must fire when damage > 0");
    }

    @Test
    void handle_finalDamageZero_defenderPassiveNotFired() {
        EffectRegistry registry = new EffectRegistry();
        boolean[] passiveFired = {false};

        String defCardId = "defender-card";
        registry.registerPassive(defCardId, new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public void afterDamagedByAttack(PokemonInPlay defender, AttackContext ctx) {
                passiveFired[0] = true;
            }
        });

        AttackContext ctx = ctx(registry, 0, 120); // damage = 0
        ((PokemonCard) ctx.getDefender().getCard()).setId(defCardId);

        new PostDamageEffectHandler(registry).handle(ctx);

        assertFalse(passiveFired[0], "Passive must NOT fire when finalDamage == 0");
    }

    // ── interceptFatalDamage: KO intercepted → early return ──────────────────

    @Test
    void handle_koIntercepted_earlyReturn() {
        EffectRegistry registry = new EffectRegistry();
        String defCardId = "guts-card";

        registry.registerPassive(defCardId, new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public boolean interceptFatalDamage(PokemonInPlay holder, AttackContext ctx) {
                // Simulate: reduce damage counters and intercept
                holder.setDamageCounters(5); // below KO threshold (HP=60, 5*10=50 < 60)
                return true;
            }
        });

        GameState state = state();
        PokemonInPlay attacker = pip("attacker-card", 60);
        PokemonInPlay defender = pip(defCardId, 60);
        defender.setDamageCounters(6); // normally KO threshold

        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack("Tackle", "60", List.of(), ""));
        ctx.setFinalDamage(60);
        ctx.setPub(e -> { });
        ctx.setKnockoutResolver(new ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver(
                new ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker()));
        ctx.setEffectRegistry(registry);

        boolean result = new PostDamageEffectHandler(registry).handle(ctx);

        assertTrue(result);
        // The defender's damage counters were set to 5 by interceptFatalDamage hook
        assertEquals(5, defender.getDamageCounters(), "KO was intercepted — defender should survive");
    }

    // ── isInteractiveSetup path with attacker also KO'd ──────────────────────

    @Test
    void handle_interactiveSetup_attackerAlsoKod() {
        EffectRegistry registry = new EffectRegistry();

        GameState state = state();
        state.setInteractiveSetup(true);

        // Attacker: 60 HP, 6 counters → KO'd
        PokemonInPlay attacker = pip("attacker-card", 60);
        attacker.setDamageCounters(6);
        // Need an extra bench for attacker player too
        state.getPlayer1().getBench().add(pip("p1-bench", 60));

        PokemonInPlay defender = pip("defender-card", 60);
        defender.setDamageCounters(6); // KO threshold
        state.getPlayer2().getBench().add(pip("p2-bench", 60));

        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack("Tackle", "60", List.of(), ""));
        ctx.setFinalDamage(60);
        ctx.setPub(e -> { });
        ctx.setKnockoutResolver(new ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver(
                new ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker()));
        ctx.setEffectRegistry(registry);

        boolean result = new PostDamageEffectHandler(registry).handle(ctx);

        assertTrue(result);
    }

    // ── Defender tool passive fires onKnockoutByOpponentAttack ───────────────

    @Test
    void handle_ko_defenderToolPassiveFires() {
        EffectRegistry registry = new EffectRegistry();
        boolean[] toolPassiveFired = {false};

        String toolId = "reversal-trigger-id";
        registry.registerPassive(toolId, new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public void onKnockoutByOpponentAttack(PokemonInPlay holder, GameState gs) {
                toolPassiveFired[0] = true;
            }
        });

        GameState state = state();
        PokemonInPlay attacker = pip("attacker-card", 60);
        PokemonInPlay defender = pip("defender-card", 60);
        defender.setDamageCounters(6);

        ar.edu.utn.frc.tup.piii.models.TrainerCard defTool = new ar.edu.utn.frc.tup.piii.models.TrainerCard();
        defTool.setId(toolId);
        defTool.setName("Reversal Trigger");
        defender.setAttachedTool(defTool);

        state.getPlayer2().getBench().add(pip("p2-bench", 60));

        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack("Tackle", "60", List.of(), ""));
        ctx.setFinalDamage(60);
        ctx.setPub(e -> { });
        ctx.setKnockoutResolver(new ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver(
                new ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker()));
        ctx.setEffectRegistry(registry);

        boolean result = new PostDamageEffectHandler(registry).handle(ctx);

        assertTrue(result);
        assertTrue(toolPassiveFired[0], "Defender tool passive onKnockoutByOpponentAttack must fire on KO");
    }

    // ── p2 as attacker covers defenderPlayerId else-branch (lines 44, 62) ─────

    @Test
    void handle_knockout_p2IsAttacker_defenderIsP1() {
        EffectRegistry registry = new EffectRegistry();

        GameState state = state();
        PokemonInPlay attacker = pip("p2-attacker-card", 60);
        PokemonInPlay defender = pip("p1-defender-card", 60);
        defender.setDamageCounters(6);

        state.getPlayer1().getBench().add(pip("p1-bench", 60));
        state.getPlayer2().setActivePokemon(attacker);
        state.getPlayer1().setActivePokemon(defender);

        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p2");  // p2 attacks → defenderPlayerId = getPlayer1().getPlayerId()
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack("Tackle", "60", List.of(), ""));
        ctx.setFinalDamage(60);
        ctx.setPub(e -> { });
        ctx.setKnockoutResolver(new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setEffectRegistry(registry);

        boolean result = new PostDamageEffectHandler(registry).handle(ctx);

        assertTrue(result);
    }

    // ── isInteractiveSetup + defender tool passive fires (lines 71-72) ────────

    @Test
    void handle_interactiveSetup_defenderToolPassiveFires() {
        EffectRegistry registry = new EffectRegistry();
        boolean[] toolPassiveFired = {false};

        String toolId = "reversal-trigger-interactive";
        registry.registerPassive(toolId, new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public void onKnockoutByOpponentAttack(PokemonInPlay holder, GameState gs) {
                toolPassiveFired[0] = true;
            }
        });

        GameState state = state();
        state.setInteractiveSetup(true);

        PokemonInPlay attacker = pip("attacker-card", 60);
        PokemonInPlay defender = pip("defender-card", 60);
        defender.setDamageCounters(6);

        ar.edu.utn.frc.tup.piii.models.TrainerCard defTool = new ar.edu.utn.frc.tup.piii.models.TrainerCard();
        defTool.setId(toolId);
        defTool.setName("Reversal Trigger");
        defender.setAttachedTool(defTool);

        state.getPlayer2().getBench().add(pip("p2-bench", 60));

        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack("Tackle", "60", List.of(), ""));
        ctx.setFinalDamage(60);
        ctx.setPub(e -> { });
        ctx.setKnockoutResolver(new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setEffectRegistry(registry);

        boolean result = new PostDamageEffectHandler(registry).handle(ctx);

        assertTrue(result);
        assertTrue(toolPassiveFired[0], "Defender tool passive must fire in interactive setup");
    }

    // ── non-interactive: attacker also KO'd (lines 104-105) ──────────────────

    @Test
    void handle_nonInteractive_attackerAlsoKodAfterRecoil_resolvesBoth() {
        EffectRegistry registry = new EffectRegistry();

        GameState state = state();
        // attacker has 60 HP and 6 counters → KO threshold
        PokemonInPlay attacker = pip("recoil-attacker", 60);
        attacker.setDamageCounters(6);
        state.getPlayer1().getBench().add(pip("p1-bench", 60));
        state.getPlayer1().setActivePokemon(attacker);

        PokemonInPlay defender = pip("defender-card", 60);
        defender.setDamageCounters(6);
        state.getPlayer2().getBench().add(pip("p2-bench", 60));

        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack("Tackle", "60", List.of(), ""));
        ctx.setFinalDamage(60);
        ctx.setPub(e -> { });
        ctx.setKnockoutResolver(new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setEffectRegistry(registry);

        boolean result = new PostDamageEffectHandler(registry).handle(ctx);

        assertTrue(result);
    }

    // ── Defender's own card passive fires onKnockoutByOpponentAttack ─────────

    @Test
    void handle_ko_defenderCardPassiveFires() {
        EffectRegistry registry = new EffectRegistry();
        boolean[] cardPassiveFired = {false};

        String defCardId = "guts-card-2";
        registry.registerPassive(defCardId, new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public void onKnockoutByOpponentAttack(PokemonInPlay holder, GameState gs) {
                cardPassiveFired[0] = true;
            }
        });

        GameState state = state();
        PokemonInPlay attacker = pip("attacker-card", 60);
        PokemonInPlay defender = pip(defCardId, 60);
        defender.setDamageCounters(6);

        state.getPlayer2().getBench().add(pip("p2-bench", 60));

        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack("Tackle", "60", List.of(), ""));
        ctx.setFinalDamage(60);
        ctx.setPub(e -> { });
        ctx.setKnockoutResolver(new ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver(
                new ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker()));
        ctx.setEffectRegistry(registry);

        boolean result = new PostDamageEffectHandler(registry).handle(ctx);

        assertTrue(result);
        assertTrue(cardPassiveFired[0], "Defender card passive onKnockoutByOpponentAttack must fire on KO");
    }
}
