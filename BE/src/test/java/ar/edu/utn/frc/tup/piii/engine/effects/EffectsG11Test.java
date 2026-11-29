package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for OLA 1 primitives: burn, ownBenchCount, totalActiveEnergyCount,
 * ignoreResistance, cantUseThisAttackNextTurn, and their registrations in G11.
 */
class EffectsG11Test {

    private EffectRegistry registry;
    private GameState state;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;
    private List<GameEvent> events;
    private CoinFlipper flipper;
    private StatusEffectManager statusMgr;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        flipper = new CoinFlipper();
        statusMgr = new StatusEffectManager(flipper);
        events = new ArrayList<>();
        state = buildState();
        attacker = pokemon("xy1-43", "p1");
        defender = pokemon("xy1-50", "p2");
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);
    }

    // ── Circle Circuit (xy1-43) — 20 × own bench count ────────────────────────

    @Test
    @DisplayName("Circle Circuit — 0 bench: base damage overridden to 0")
    void circuitCircuit_noBench_zeroDamage() {
        modifyDamage("xy1-43", "Circle Circuit", "20");
        AttackContext ctx = lastCtx;
        assertEquals(0, ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Circle Circuit — 2 bench: base damage overridden to 40")
    void circuitCircuit_twoBench_40Damage() {
        state.getPlayer1().getBench().add(pokemon("b1", "p1"));
        state.getPlayer1().getBench().add(pokemon("b2", "p1"));
        modifyDamage("xy1-43", "Circle Circuit", "20");
        assertEquals(40, lastCtx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Circle Circuit — 4 bench: base damage overridden to 80")
    void circuitCircuit_fourBench_80Damage() {
        for (int i = 0; i < 4; i++) {
            state.getPlayer1().getBench().add(pokemon("b" + i, "p1"));
        }
        modifyDamage("xy1-43", "Circle Circuit", "20");
        assertEquals(80, lastCtx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Circle Circuit — opponent bench does not count")
    void circuitCircuit_opponentBenchDoesNotCount() {
        state.getPlayer2().getBench().add(pokemon("ob1", "p2"));
        state.getPlayer2().getBench().add(pokemon("ob2", "p2"));
        modifyDamage("xy1-43", "Circle Circuit", "20");
        assertEquals(0, lastCtx.getBaseDamageOverride());
    }

    // ── Evil Ball (xy1-79 / xy1-144) — +20 per energy on both actives ─────────

    @Test
    @DisplayName("Evil Ball (xy1-79) — 0 energies on both: bonus 0")
    void evilBall79_noEnergies_noBonus() {
        AttackContext ctx = buildCtx("xy1-79", "Evil Ball", "20");
        registry.forAttack("xy1-79", "Evil Ball").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Evil Ball (xy1-79) — 2 on attacker + 1 on defender: bonus 60")
    void evilBall79_3energiesTotal_bonus60() {
        attacker.getAttachedEnergies().add(energy("Dark Energy"));
        attacker.getAttachedEnergies().add(energy("Dark Energy"));
        defender.getAttachedEnergies().add(energy("Fire Energy"));
        AttackContext ctx = buildCtx("xy1-79", "Evil Ball", "20");
        registry.forAttack("xy1-79", "Evil Ball").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(60, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Evil Ball (xy1-144) — same effect as xy1-79")
    void evilBall144_sameAsRegular() {
        attacker.getAttachedEnergies().add(energy("Dark Energy"));
        defender.getAttachedEnergies().add(energy("Psychic Energy"));
        AttackContext ctx = buildCtx("xy1-144", "Evil Ball", "20");
        registry.forAttack("xy1-144", "Evil Ball").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(40, ctx.getBonusDamage());
    }

    // ── X Blast (xy1-97 / xy1-146) — cantUseThisAttackNextTurn ───────────────

    @Test
    @DisplayName("X Blast (xy1-97) — sets forbiddenAttackNextTurn to 'X Blast'")
    void xBlast97_setsForbiddenAttack() {
        applyAfterDamage("xy1-97", "X Blast", "200");
        assertEquals("X Blast", attacker.getForbiddenAttackNextTurn());
    }

    @Test
    @DisplayName("X Blast (xy1-146) — sets forbiddenAttackNextTurn to 'X Blast'")
    void xBlast146_setsForbiddenAttack() {
        applyAfterDamage("xy1-146", "X Blast", "200");
        assertEquals("X Blast", attacker.getForbiddenAttackNextTurn());
    }

    @Test
    @DisplayName("X Blast — defender and other attacker fields are unaffected")
    void xBlast_defenderUnaffected() {
        applyAfterDamage("xy1-97", "X Blast", "200");
        assertNull(defender.getForbiddenAttackNextTurn());
        assertEquals(0, attacker.getDamageCounters());
    }

    // ── Psybeam (xy1-50 Grumpig) — confuseDefender rider ─────────────────────
    // Found during Batch 02 Cluster B reconciliation: "Psybeam" is registered
    // (EffectRegistryFactory) against the shared `confuseDefender` rider —
    // same Primitives::confuse primitive backing xy1-8 "Signal Beam" (tested
    // generically in EffectsG1Test) — but had no card-specific contract test
    // proving the registry's "xy1-50#Psybeam" lookup key actually resolves at
    // runtime. Same "silently unreachable" risk class as the registry-key
    // mismatches found elsewhere this batch (CLAUDE.md "No silent failures").

    @Test
    @DisplayName("Psybeam (xy1-50 Grumpig) — defender becomes Confused")
    void psybeam_confusesDefender() {
        applyAfterDamage("xy1-50", "Psybeam", "30");
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    // ── Slashing Strike (bw10-61 Escavalier) — cantUseThisAttackNextTurn ──────
    // Corrected during Batch 02 reconciliation: this case previously targeted
    // bw10-22 (Glalie), whose real attacks are Powder Snow/Reflect Energy —
    // "Slashing Strike" belongs to bw10-61 Escavalier.

    @Test
    @DisplayName("Slashing Strike (bw10-61) — sets forbiddenAttackNextTurn to 'Slashing Strike'")
    void slashingStrike_setsForbiddenAttack() {
        applyAfterDamage("bw10-61", "Slashing Strike", "80");
        assertEquals("Slashing Strike", attacker.getForbiddenAttackNextTurn());
    }

    // ── Burn primitive ────────────────────────────────────────────────────────

    @Test
    @DisplayName("burn() — defender gets burned status")
    void burn_defenderGetsBurned() {
        AttackContext ctx = buildCtx("test", "Test", "10");
        ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives.burn(ctx);
        assertTrue(defender.getStatusConditions().isBurned());
    }

    @Test
    @DisplayName("burn() — attacker is not burned")
    void burn_attackerUnaffected() {
        AttackContext ctx = buildCtx("test", "Test", "10");
        ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives.burn(ctx);
        assertFalse(attacker.getStatusConditions().isBurned());
    }

    // ── ignoreResistance primitive ────────────────────────────────────────────

    @Test
    @DisplayName("ignoreResistance() — sets ignoreResistance flag on context")
    void ignoreResistance_setsFlag() {
        AttackContext ctx = buildCtx("test", "Test", "10");
        assertFalse(ctx.isIgnoreResistance());
        ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives.ignoreResistance(ctx);
        assertTrue(ctx.isIgnoreResistance());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private AttackContext lastCtx;

    private void modifyDamage(String cardId, String attackName, String damage) {
        lastCtx = buildCtx(cardId, attackName, damage);
        registry.forAttack(cardId, attackName).ifPresent(e -> e.modifyDamage(lastCtx));
    }

    private void applyAfterDamage(String cardId, String attackName, String damage) {
        AttackContext ctx = buildCtx(cardId, attackName, damage);
        registry.forAttack(cardId, attackName).ifPresent(e -> e.applyAfterDamage(ctx));
    }

    private AttackContext buildCtx(String cardId, String attackName, String damage) {
        AttackContext ctx = new AttackContext(state, "p1", 0, events::add,
                new DamageCalculator(), statusMgr, flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack(attackName, damage, List.of(), ""));
        return ctx;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g11");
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

    private PokemonInPlay pokemon(String cardId, String ownerId) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName("Pokémon");
        card.setHp(100);
        card.setTypes(List.of("Normal"));
        card.setSupertype("Pokémon");
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private EnergyCard energy(String name) {
        EnergyCard e = new EnergyCard();
        e.setId(name.toLowerCase().replace(" ", "-"));
        e.setName(name);
        e.setSupertype("Energy");
        return e;
    }
}
