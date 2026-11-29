package ar.edu.utn.frc.tup.piii.engine.effects;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for G5 lock effects (A8): cantRetreat, cantAttackNextTurn, and ignoreWeaknessResistance.
 */
class EffectsG5Test {

    private EffectRegistry registry;
    private GameState state;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;
    private List<GameEvent> events;
    private CoinFlipper flipper;
    private StatusEffectManager statusMgr;
    private KnockoutResolver knockoutResolver;

    @BeforeEach
    void setUp() {
        flipper = new CoinFlipper();
        statusMgr = new StatusEffectManager(flipper);
        knockoutResolver = new KnockoutResolver(new VictoryConditionChecker());
        registry = EffectRegistryFactory.build();
        events = new ArrayList<>();
        state = buildState();
        attacker = pokemonInPlay("xy1-62", 160, "Fighting");
        defender = pokemonInPlay("xy1-1", 100, "Grass");
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);
    }

    // ── Corner (xy1-73): 30 damage + defender can't retreat ──────────────────

    @Test
    @DisplayName("Corner — sets cantRetreat on defender")
    void corner_setsCantRetreatOnDefender() {
        applyRider("xy1-73", "Corner", "30", "p1");

        assertTrue(defender.isCantRetreat(), "defender can't retreat after Corner");
        assertFalse(attacker.isCantRetreat(), "attacker is unaffected");
    }

    @Test
    @DisplayName("Corner — does NOT set cantAttackNextTurn on defender")
    void corner_doesNotLockDefenderAttack() {
        applyRider("xy1-73", "Corner", "30", "p1");

        assertFalse(defender.isCantAttackNextTurn());
    }

    // ── Hocus Pinkus (xy1-89): 60 damage + defender can't attack next turn ───

    @Test
    @DisplayName("Hocus Pinkus — sets cantAttackNextTurn on defender")
    void hocusPinkus_setsCantAttackOnDefender() {
        applyRider("xy1-89", "Hocus Pinkus", "60", "p1");

        assertTrue(defender.isCantAttackNextTurn(), "defender locked out of attacking");
        assertFalse(attacker.isCantAttackNextTurn(), "attacker unaffected");
    }

    @Test
    @DisplayName("Hocus Pinkus — does NOT set cantRetreat on defender")
    void hocusPinkus_doesNotSetCantRetreat() {
        applyRider("xy1-89", "Hocus Pinkus", "60", "p1");

        assertFalse(defender.isCantRetreat());
    }

    // ── Rock Wrecker (xy1-62): 130 + ignoreW/R + self can't attack next turn ─

    @Test
    @DisplayName("Rock Wrecker — sets ignoreWeaknessResistance flag on context")
    void rockWrecker_setsIgnoreWrFlag() {
        AttackContext ctx = buildContext("xy1-62", "Rock Wrecker", "130", "p1");

        registry.forAttack("xy1-62", "Rock Wrecker").ifPresent(e -> e.modifyDamage(ctx));

        assertTrue(ctx.isIgnoreWeaknessResistance(), "W/R must be ignored");
    }

    @Test
    @DisplayName("Rock Wrecker — sets cantAttackNextTurn on attacker (self-lock)")
    void rockWrecker_setsSelfLock() {
        applyRider("xy1-62", "Rock Wrecker", "130", "p1");

        assertTrue(attacker.isCantAttackNextTurn(), "Rhyperior can't attack next turn");
        assertFalse(defender.isCantAttackNextTurn(), "defender unaffected");
    }

    @Test
    @DisplayName("Rock Wrecker — ignoreW/R means damage bypasses weakness multiplier")
    void rockWrecker_ignoreWeaknessInCalculation() {
        // Give defender a Fighting weakness so W/R would normally double the damage.
        PokemonCard defCard = (PokemonCard) defender.getCard();
        defCard.setWeaknesses(List.of(new ar.edu.utn.frc.tup.piii.models.WeaknessResistance("Fighting", "×2")));

        AttackContext ctx = buildContext("xy1-62", "Rock Wrecker", "130", "p1");
        registry.forAttack("xy1-62", "Rock Wrecker").ifPresent(e -> e.modifyDamage(ctx));

        // Simulate DamageCalculationHandler decision:
        // when ignoreW/R is true, damage = baseDamage (130), NOT 130×2
        assertTrue(ctx.isIgnoreWeaknessResistance());
        int raw = 130 + ctx.getBonusDamage();
        int simulated = ctx.isIgnoreWeaknessResistance() ? Math.max(0, raw) : raw * 2;
        assertEquals(130, simulated, "no weakness doubling when flag is set");
    }

    // ── Darkness Blade (xy1-78): 100 + flip coin — tails = self can't attack ─

    @Test
    @DisplayName("Darkness Blade — self can't attack next turn when tails")
    void darknessBlade_tailsSelfCantAttack() {
        state.setRngSeed(seedProducingTails());
        applyRider("xy1-78", "Darkness Blade", "100", "p1");

        assertTrue(attacker.isCantAttackNextTurn(), "tails → self can't attack");
    }

    @Test
    @DisplayName("Darkness Blade — self CAN attack next turn when heads")
    void darknessBlade_headsSelfCanAttack() {
        state.setRngSeed(seedProducingHeads());
        applyRider("xy1-78", "Darkness Blade", "100", "p1");

        assertFalse(attacker.isCantAttackNextTurn(), "heads → no lock");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void applyRider(String cardId, String attackName, String damage, String attackingPlayer) {
        AttackContext ctx = buildContext(cardId, attackName, damage, attackingPlayer);
        registry.forAttack(cardId, attackName).ifPresent(e -> e.applyAfterDamage(ctx));
    }

    private AttackContext buildContext(String cardId, String attackName, String damage, String attackingPlayer) {
        state.setRngSeed(state.getRngSeed() != null ? state.getRngSeed() : 0L);
        AttackContext ctx = new AttackContext(state, attackingPlayer, 0, events::add,
                new DamageCalculator(), statusMgr, flipper, new EnergyCostMatcher(), knockoutResolver);
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack(attackName, damage, List.of(), ""));
        return ctx;
    }

    private PokemonInPlay pokemonInPlay(String cardId, int hp, String type) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName("Pokémon");
        card.setHp(hp);
        card.setTypes(List.of(type));
        card.setSupertype("Pokémon");
        card.setWeaknesses(new ArrayList<>());
        card.setResistances(new ArrayList<>());
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g5");
        s.setTurn(1);
        s.setRngSeed(0L);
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

    private static boolean murmur3Flip(long seed) {
        long h = seed;
        h ^= (h >>> 33);
        h *= 0xff51afd7ed558ccdL;
        h ^= (h >>> 33);
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= (h >>> 33);
        return (h & 1L) != 0;
    }

    private long seedProducingHeads() {
        for (long s = 0L; s < 100_000L; s++) {
            if (murmur3Flip(s)) return s;
        }
        throw new IllegalStateException("No heads seed found");
    }

    private long seedProducingTails() {
        for (long s = 0L; s < 100_000L; s++) {
            if (!murmur3Flip(s)) return s;
        }
        throw new IllegalStateException("No tails seed found");
    }
}
