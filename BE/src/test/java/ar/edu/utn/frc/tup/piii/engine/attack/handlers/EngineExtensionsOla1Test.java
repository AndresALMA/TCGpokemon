package ar.edu.utn.frc.tup.piii.engine.attack.handlers;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.WeaknessResistance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for OLA 1 engine extensions:
 * - ignoreResistance flag in DamageCalculationHandler
 * - forbiddenAttackNextTurn check in AttackPrerequisiteHandler
 * - DamageCalculator.calculateNoResistance()
 */
class EngineExtensionsOla1Test {

    private EffectRegistry registry;
    private DamageCalculator dmgCalc;
    private GameState state;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;
    private List<GameEvent> events;
    private CoinFlipper flipper;
    private StatusEffectManager statusMgr;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        dmgCalc = new DamageCalculator();
        flipper = new CoinFlipper();
        statusMgr = new StatusEffectManager(flipper, registry);
        events = new ArrayList<>();
        state = buildState();
        attacker = pokemon("attacker", "Fire", null, null);
        defender = pokemon("defender", "Normal", null, null);
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);
    }

    // ── DamageCalculator.calculateNoResistance ────────────────────────────────

    @Test
    @DisplayName("calculateNoResistance — no weakness, no resistance: returns base damage")
    void calculateNoResistance_noModifiers_returnsBase() {
        int result = dmgCalc.calculateNoResistance(
                (PokemonCard) attacker.getCard(), (PokemonCard) defender.getCard(), 60);
        assertEquals(60, result);
    }

    @Test
    @DisplayName("calculateNoResistance — with weakness: applies weakness ×2")
    void calculateNoResistance_withWeakness_doublesFirst() {
        PokemonCard def = (PokemonCard) defender.getCard();
        def.setWeaknesses(List.of(new WeaknessResistance("Fire", "×2")));
        int result = dmgCalc.calculateNoResistance((PokemonCard) attacker.getCard(), def, 60);
        assertEquals(120, result);
    }

    @Test
    @DisplayName("calculateNoResistance — with resistance: resistance is ignored")
    void calculateNoResistance_withResistance_resistanceSkipped() {
        PokemonCard def = (PokemonCard) defender.getCard();
        def.setResistances(List.of(new WeaknessResistance("Fire", "-20")));
        int result = dmgCalc.calculateNoResistance((PokemonCard) attacker.getCard(), def, 60);
        assertEquals(60, result);
    }

    @Test
    @DisplayName("calculateNoResistance — weakness + resistance: only weakness applied")
    void calculateNoResistance_weaknessAndResistance_onlyWeaknessApplied() {
        PokemonCard def = (PokemonCard) defender.getCard();
        def.setWeaknesses(List.of(new WeaknessResistance("Fire", "×2")));
        def.setResistances(List.of(new WeaknessResistance("Fire", "-20")));
        int result = dmgCalc.calculateNoResistance((PokemonCard) attacker.getCard(), def, 60);
        assertEquals(120, result);
    }

    // ── DamageCalculationHandler — ignoreResistance flag ─────────────────────

    @Test
    @DisplayName("DamageCalculationHandler — ignoreResistance=true: resistance is skipped")
    void damageCalculation_ignoreResistance_resistanceSkipped() {
        PokemonCard def = (PokemonCard) defender.getCard();
        def.setResistances(List.of(new WeaknessResistance("Fire", "-20")));
        AttackContext ctx = buildCtx("any", "Punch", "60");
        ctx.setIgnoreResistance(true);

        DamageCalculationHandler handler = new DamageCalculationHandler(registry);
        handler.handle(ctx);

        assertEquals(60, ctx.getFinalDamage());
    }

    @Test
    @DisplayName("DamageCalculationHandler — ignoreResistance=false: resistance applies normally")
    void damageCalculation_normalMode_resistanceApplies() {
        PokemonCard def = (PokemonCard) defender.getCard();
        def.setResistances(List.of(new WeaknessResistance("Fire", "-20")));
        AttackContext ctx = buildCtx("any", "Punch", "60");

        DamageCalculationHandler handler = new DamageCalculationHandler(registry);
        handler.handle(ctx);

        assertEquals(40, ctx.getFinalDamage());
    }

    @Test
    @DisplayName("DamageCalculationHandler — ignoreResistance=true with weakness: weakness still applies")
    void damageCalculation_ignoreResistanceWithWeakness_weaknessApplies() {
        PokemonCard def = (PokemonCard) defender.getCard();
        def.setWeaknesses(List.of(new WeaknessResistance("Fire", "×2")));
        def.setResistances(List.of(new WeaknessResistance("Fire", "-20")));
        AttackContext ctx = buildCtx("any", "Punch", "60");
        ctx.setIgnoreResistance(true);

        DamageCalculationHandler handler = new DamageCalculationHandler(registry);
        handler.handle(ctx);

        assertEquals(120, ctx.getFinalDamage());
    }

    // ── AttackPrerequisiteHandler — forbiddenAttackNextTurn ───────────────────

    @Test
    @DisplayName("AttackPrerequisiteHandler — no forbidden attack: returns true")
    void prerequisite_noForbiddenAttack_returnsTrue() {
        AttackContext ctx = buildCtx("xy1-43", "Circle Circuit", "20");
        AttackPrerequisiteHandler handler = new AttackPrerequisiteHandler(registry);
        assertTrue(handler.handle(ctx));
    }

    @Test
    @DisplayName("AttackPrerequisiteHandler — forbidden attack matches: returns false")
    void prerequisite_forbiddenAttackMatches_returnsFalse() {
        attacker.setForbiddenAttackNextTurn("X Blast");
        AttackContext ctx = buildCtx("xy1-97", "X Blast", "200");
        AttackPrerequisiteHandler handler = new AttackPrerequisiteHandler(registry);
        assertFalse(handler.handle(ctx));
    }

    @Test
    @DisplayName("AttackPrerequisiteHandler — different attack name: returns true")
    void prerequisite_differentAttackName_returnsTrue() {
        attacker.setForbiddenAttackNextTurn("X Blast");
        AttackContext ctx = buildCtx("xy1-97", "Break Through", "30");
        AttackPrerequisiteHandler handler = new AttackPrerequisiteHandler(registry);
        assertTrue(handler.handle(ctx));
    }

    @Test
    @DisplayName("AttackPrerequisiteHandler — forbidden cleared to null: returns true")
    void prerequisite_forbiddenClearedToNull_returnsTrue() {
        attacker.setForbiddenAttackNextTurn(null);
        AttackContext ctx = buildCtx("xy1-97", "X Blast", "200");
        AttackPrerequisiteHandler handler = new AttackPrerequisiteHandler(registry);
        assertTrue(handler.handle(ctx));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private AttackContext buildCtx(String cardId, String attackName, String damage) {
        attacker.getCard().setId(cardId);
        AttackContext ctx = new AttackContext(state, "p1", 0, events::add,
                dmgCalc, statusMgr, flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack(attackName, damage, List.of(), ""));
        return ctx;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("ola1-engine");
        s.setTurn(1);
        s.setRngSeed(2L);
        s.setCurrentPlayerId("p1");
        s.setPlayer1(playerState("p1"));
        s.setPlayer2(playerState("p2"));
        return s;
    }

    private GameState.PlayerState playerState(String id) {
        GameState.PlayerState ps = new GameState.PlayerState();
        ps.setPlayerId(id);
        ps.setHand(new ArrayList<>());
        ps.setDeck(new ArrayList<>());
        ps.setDiscardPile(new ArrayList<>());
        ps.setPrizeCards(new ArrayList<>());
        ps.setBench(new ArrayList<>());
        return ps;
    }

    private PokemonInPlay pokemon(String name, String type,
                                  List<WeaknessResistance> weaknesses,
                                  List<WeaknessResistance> resistances) {
        PokemonCard card = new PokemonCard();
        card.setId(name);
        card.setName(name);
        card.setHp(100);
        card.setTypes(List.of(type));
        card.setSupertype("Pokémon");
        if (weaknesses != null) card.setWeaknesses(weaknesses);
        if (resistances != null) card.setResistances(resistances);
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }
}
