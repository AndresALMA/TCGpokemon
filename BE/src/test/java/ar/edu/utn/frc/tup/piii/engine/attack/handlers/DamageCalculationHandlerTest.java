package ar.edu.utn.frc.tup.piii.engine.attack.handlers;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import ar.edu.utn.frc.tup.piii.models.WeaknessResistance;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DamageCalculationHandlerTest {

    // ── Basic damage from attack text ─────────────────────────────────────────

    @Test
    void handle_basicDamage_appliesCounters() {
        AttackContext ctx = ctx("30", 100, null, null);
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        assertEquals(3, ctx.getDefender().getDamageCounters());
        assertEquals(30, ctx.getFinalDamage());
    }

    @Test
    void handle_zeroDamage_noCounters() {
        AttackContext ctx = ctx("0", 100, null, null);
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        assertEquals(0, ctx.getDefender().getDamageCounters());
    }

    @Test
    void handle_emptyDamageText_noDamage() {
        AttackContext ctx = ctx("", 100, null, null);
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        assertEquals(0, ctx.getFinalDamage());
    }

    @Test
    void handle_plusSignInDamageText_parsedCorrectly() {
        AttackContext ctx = ctx("30+", 100, null, null);
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        assertEquals(3, ctx.getDefender().getDamageCounters());
    }

    // ── baseDamageOverride ────────────────────────────────────────────────────

    @Test
    void handle_baseDamageOverrideSet_usesOverrideInsteadOfAttackText() {
        AttackContext ctx = ctx("10", 100, null, null);
        ctx.setBaseDamageOverride(50); // override to 50
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        assertEquals(50, ctx.getBaseDamage());
        assertEquals(50, ctx.getFinalDamage());
    }

    // ── bonusDamage ───────────────────────────────────────────────────────────

    @Test
    void handle_bonusDamageAdded_increasesTotal() {
        AttackContext ctx = ctx("20", 100, null, null);
        ctx.addBonusDamage(10);
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        assertEquals(30, ctx.getFinalDamage());
    }

    // ── ignoreWeakness flag ───────────────────────────────────────────────────

    @Test
    void handle_weaknessMatchesButIgnoreWeakness_weaknessNotApplied() {
        // Defender is Fire type with Fire weakness — but ignoreWeakness is true
        AttackContext ctx = ctxWithTypes("Fire", "Fire", null);
        WeaknessResistance wr = new WeaknessResistance("Fire", "x2");
        ((PokemonCard) ctx.getDefender().getCard()).setWeaknesses(List.of(wr));
        ctx.setIgnoreWeakness(true);
        // 10 base damage; without weakness override → should not double
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        // With ignoreWeakness but no ignoreResistance: uses calculateNoWeakness path
        assertEquals(10, ctx.getFinalDamage());
    }

    @Test
    void handle_weaknessMatches_noIgnoreFlags_doublesDamage() {
        // Attacker is Fire type; defender weak to Fire
        AttackContext ctx = ctxWithTypes("Fire", "Fire", null);
        WeaknessResistance wr = new WeaknessResistance("Fire", "x2");
        ((PokemonCard) ctx.getDefender().getCard()).setWeaknesses(List.of(wr));
        // No ignoreWeakness → weakness multiplier applied (×2)
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        // DamageCalculator standard: 10 × 2 = 20
        assertEquals(20, ctx.getFinalDamage());
    }

    // ── ignoreResistance flag ─────────────────────────────────────────────────

    @Test
    void handle_resistanceExistsButIgnoreResistance_resistanceNotApplied() {
        AttackContext ctx = ctxWithTypes("Fire", "Water", "Fire");
        WeaknessResistance res = new WeaknessResistance("Fire", "-20");
        ((PokemonCard) ctx.getDefender().getCard()).setResistances(List.of(res));
        ctx.setIgnoreResistance(true);
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        // base 10 × 2 (weakness to Fire) = 20; resistance ignored
        assertEquals(20, ctx.getFinalDamage());
    }

    // ── preventAllDamageNextTurn ──────────────────────────────────────────────

    @Test
    void handle_preventAllDamageNextTurn_setsZeroDamage() {
        AttackContext ctx = ctx("40", 100, null, null);
        ctx.getDefender().setPreventAllIncomingDamageNextTurn(true);
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        assertEquals(0, ctx.getFinalDamage());
        // Counters should NOT be added when damage is 0
        assertEquals(0, ctx.getDefender().getDamageCounters());
    }

    // ── incomingDamageReductionNextTurn ──────────────────────────────────────

    @Test
    void handle_incomingDamageReduction_reducesDamage() {
        AttackContext ctx = ctx("30", 100, null, null);
        ctx.getDefender().setIncomingDamageReductionNextTurn(20);
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        assertEquals(10, ctx.getFinalDamage());
    }

    @Test
    void handle_incomingDamageReductionExceedsDamage_floorsAtZero() {
        AttackContext ctx = ctx("10", 100, null, null);
        ctx.getDefender().setIncomingDamageReductionNextTurn(30);
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        assertEquals(0, ctx.getFinalDamage());
    }

    // ── preventDamageFromBasicNextTurn ────────────────────────────────────────

    @Test
    void handle_preventDamageFromBasic_basicAttacker_setsZero() {
        AttackContext ctx = ctx("30", 100, null, null);
        // Attacker is BASIC by default in ctx()
        ctx.getDefender().setPreventDamageFromBasicNextTurn(true);
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        assertEquals(0, ctx.getFinalDamage());
    }

    @Test
    void handle_preventDamageFromBasic_stage1Attacker_stillDeals() {
        AttackContext ctx = ctx("30", 100, null, null);
        ((PokemonCard) ctx.getAttacker().getCard()).setStage(CardStage.STAGE_1);
        ctx.getDefender().setPreventDamageFromBasicNextTurn(true);
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        assertEquals(30, ctx.getFinalDamage());
    }

    // ── Tool immunity: Silver Mirror ──────────────────────────────────────────

    @Test
    void handle_defenderToolBlocksAttack_setsZeroDamageAndReturnsFalse() {
        AttackContext ctx = ctx("40", 100, null, null);
        TrainerCard silverMirror = new TrainerCard();
        silverMirror.setId("silver-mirror-id");
        silverMirror.setName("Silver Mirror");

        EffectRegistry registry = new EffectRegistry();
        registry.registerPassive("silver-mirror-id", new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public boolean immuneToAttack(AttackContext c) {
                return true;
            }
        });

        ctx.getDefender().setAttachedTool(silverMirror);
        boolean result = new DamageCalculationHandler(registry).handle(ctx);

        assertFalse(result, "Must return false when tool grants full immunity");
        assertEquals(0, ctx.getFinalDamage());
    }

    @Test
    void handle_defenderToolNoImmunity_proceedsNormally() {
        AttackContext ctx = ctx("30", 100, null, null);
        TrainerCard tool = new TrainerCard();
        tool.setId("no-immunity-tool");
        tool.setName("Hard Charm");

        EffectRegistry registry = new EffectRegistry();
        // No passive registered → immuneToAttack returns false by default

        ctx.getDefender().setAttachedTool(tool);
        boolean result = new DamageCalculationHandler(registry).handle(ctx);

        assertTrue(result);
        assertEquals(30, ctx.getFinalDamage());
    }

    // ── ignoreWeaknessResistance flag ────────────────────────────────────────

    @Test
    void handle_ignoreWeaknessResistanceFlag_skipsWeaknessCalc() {
        AttackContext ctx = ctxWithTypes("Fire", "Fire", null);
        WeaknessResistance wr = new WeaknessResistance("Fire", "x2");
        ((PokemonCard) ctx.getDefender().getCard()).setWeaknesses(List.of(wr));
        ctx.setIgnoreWeaknessResistance(true);
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        // No doubling: raw = 10
        assertEquals(10, ctx.getFinalDamage());
    }

    // ── Piercing flag ─────────────────────────────────────────────────────────

    @Test
    void handle_piercingFlag_skipsToolModifier() {
        AttackContext ctx = ctx("30", 100, null, null);
        TrainerCard hardCharm = new TrainerCard();
        hardCharm.setId("hard-charm-id");
        hardCharm.setName("Hard Charm");

        EffectRegistry registry = new EffectRegistry();
        // Hard Charm reduces incoming damage by 20
        registry.registerPassive("hard-charm-id", new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public int modifyIncomingDamage(int dmg, AttackContext c) {
                return dmg - 20;
            }
        });

        ctx.getDefender().setAttachedTool(hardCharm);
        ctx.setPiercing(true); // piercing bypasses tool modifier
        new DamageCalculationHandler(registry).handle(ctx);

        assertEquals(30, ctx.getFinalDamage(), "Piercing must skip tool damage modifier");
    }

    @Test
    void handle_notPiercingWithToolModifier_reducesIncomingDamage() {
        AttackContext ctx = ctx("30", 100, null, null);
        TrainerCard hardCharm = new TrainerCard();
        hardCharm.setId("hard-charm-id");
        hardCharm.setName("Hard Charm");

        EffectRegistry registry = new EffectRegistry();
        registry.registerPassive("hard-charm-id", new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public int modifyIncomingDamage(int dmg, AttackContext c) {
                return Math.max(0, dmg - 20);
            }
        });

        ctx.getDefender().setAttachedTool(hardCharm);
        // piercing is false by default
        new DamageCalculationHandler(registry).handle(ctx);

        assertEquals(10, ctx.getFinalDamage(), "Tool modifier must reduce damage by 20");
    }

    // ── Defender passive modifyIncomingDamage (Fur Coat) ─────────────────────

    @Test
    void handle_defenderPassiveModifiesDamage_applied() {
        AttackContext ctx = ctx("40", 100, null, null);
        String defCardId = ctx.getDefender().getCard().getId(); // "defender-card"

        EffectRegistry registry = new EffectRegistry();
        registry.registerPassive(defCardId, new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public int modifyIncomingDamage(int dmg, AttackContext c) {
                return Math.max(0, dmg - 20);
            }
        });

        new DamageCalculationHandler(registry).handle(ctx);

        assertEquals(20, ctx.getFinalDamage());
    }

    @Test
    void handle_defenderPassiveModifiesDamage_skippedWhenAbilitiesSuppressed() {
        AttackContext ctx = ctx("40", 100, null, null);
        String defCardId = ctx.getDefender().getCard().getId();
        // Suppress abilities on defender
        ctx.getDefender().setAbilitiesSuppressedUntilTurn(9999);

        EffectRegistry registry = new EffectRegistry();
        registry.registerPassive(defCardId, new ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect() {
            @Override
            public int modifyIncomingDamage(int dmg, AttackContext c) {
                return Math.max(0, dmg - 20);
            }
        });

        new DamageCalculationHandler(registry).handle(ctx);

        // Abilities suppressed → passive modifier skipped → full 40 damage
        assertEquals(40, ctx.getFinalDamage());
    }

    // ── bonusDamagePerOpponentPrizeTaken (Iris) ───────────────────────────────

    @Test
    void handle_bonusDamagePerOpponentPrizeTaken_addsBonus() {
        AttackContext ctx = ctx("10", 100, null, null);
        // Attacking player has Iris bonus configured: 10 per prize taken by opponent
        ctx.getState().getPlayer1().setBonusDamagePerOpponentPrizeTaken(10);
        // Opponent (p2) has 4 prize cards left → 2 prizes taken (from 6)
        ctx.getState().getPlayer2().getPrizeCards().clear();
        ctx.getState().getPlayer2().getPrizeCards().add(new PokemonCard());
        ctx.getState().getPlayer2().getPrizeCards().add(new PokemonCard());
        ctx.getState().getPlayer2().getPrizeCards().add(new PokemonCard());
        ctx.getState().getPlayer2().getPrizeCards().add(new PokemonCard());
        // 4 remaining → 6-4 = 2 prizes taken → bonus = 2×10 = 20
        new DamageCalculationHandler(new EffectRegistry()).handle(ctx);
        assertEquals(30, ctx.getFinalDamage()); // 10 base + 20 bonus
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private AttackContext ctx(String damage, int defHp, List<WeaknessResistance> weaknesses,
                              List<WeaknessResistance> resistances) {
        GameState state = state();
        PokemonInPlay attacker = pip("attacker-card", 60, "Lightning", CardStage.BASIC, null, null);
        PokemonInPlay defender = pip("defender-card", defHp, "Lightning", CardStage.BASIC, weaknesses, resistances);

        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack("TestAttack", damage, List.of(), ""));
        ctx.setDmgCalc(new DamageCalculator());
        ctx.setPub(e -> {});
        return ctx;
    }

    private AttackContext ctxWithTypes(String attackerType, String defenderType, String defenderWeaknessType) {
        GameState state = state();
        List<WeaknessResistance> weaknesses = defenderWeaknessType != null
                ? List.of(new WeaknessResistance(defenderWeaknessType, "x2"))
                : new ArrayList<>();
        PokemonInPlay attacker = pip("attacker-card", 60, attackerType, CardStage.BASIC, null, null);
        PokemonInPlay defender = pip("defender-card", 100, defenderType, CardStage.BASIC, weaknesses, null);

        AttackContext ctx = new AttackContext();
        ctx.setState(state);
        ctx.setAttackingPlayerId("p1");
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack("TestAttack", "10", List.of(), ""));
        ctx.setDmgCalc(new DamageCalculator());
        ctx.setPub(e -> {});
        return ctx;
    }

    private PokemonInPlay pip(String id, int hp, String type, CardStage stage,
                              List<WeaknessResistance> weaknesses, List<WeaknessResistance> resistances) {
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName(id);
        card.setHp(hp);
        card.setStage(stage);
        card.setTypes(type != null ? List.of(type) : new ArrayList<>());
        card.setWeaknesses(weaknesses != null ? weaknesses : new ArrayList<>());
        card.setResistances(resistances != null ? resistances : new ArrayList<>());
        card.setRetreatCost(new ArrayList<>());
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setAttachedTools(new ArrayList<>());
        return pip;
    }

    private GameState state() {
        GameState state = new GameState();
        state.setGameId("test");
        state.setTurn(1);
        state.setCurrentPlayerId("p1");
        state.setRngSeed(1L);
        state.setPlayer1(playerState("p1"));
        state.setPlayer2(playerState("p2"));
        return state;
    }

    private GameState.PlayerState playerState(String id) {
        GameState.PlayerState p = new GameState.PlayerState();
        p.setPlayerId(id);
        p.setHand(new ArrayList<>());
        p.setDeck(new ArrayList<>());
        p.setDiscardPile(new ArrayList<>());
        p.setBench(new ArrayList<>());
        p.setPrizeCards(new ArrayList<>(List.of(
                new PokemonCard(), new PokemonCard(), new PokemonCard(),
                new PokemonCard(), new PokemonCard(), new PokemonCard())));
        return p;
    }
}
