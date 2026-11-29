package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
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
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests for OLA 2 Primitives: mill, discardRandomOpponentHand, damageEachBothSidesBenched,
 *  discardSpecialEnergyFromDefender, selfAttackBoostNextTurn. */
class EffectsG12Test {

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
        attacker = pokemon("attacker");
        defender = pokemon("defender");
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);
    }

    // ── millNCards ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("millNCards — moves top N from opponent deck to discard")
    void millNCards_movesTopN() {
        addToDeck(state.getPlayer2(), "d1", "d2", "d3", "d4");
        AttackContext ctx = buildCtx("test", "Mill");
        Primitives.millNCards(ctx, 2);
        assertEquals(2, state.getPlayer2().getDeck().size());
        assertEquals(2, state.getPlayer2().getDiscardPile().size());
    }

    @Test
    @DisplayName("millNCards — mills all if deck has fewer than N")
    void millNCards_decksmallerThanN() {
        addToDeck(state.getPlayer2(), "d1");
        AttackContext ctx = buildCtx("test", "Mill");
        Primitives.millNCards(ctx, 5);
        assertEquals(0, state.getPlayer2().getDeck().size());
        assertEquals(1, state.getPlayer2().getDiscardPile().size());
    }

    @Test
    @DisplayName("millNCards — own deck is unaffected")
    void millNCards_ownDeckUnaffected() {
        addToDeck(state.getPlayer1(), "p1d");
        addToDeck(state.getPlayer2(), "d1", "d2");
        AttackContext ctx = buildCtx("test", "Mill");
        Primitives.millNCards(ctx, 2);
        assertEquals(1, state.getPlayer1().getDeck().size());
    }

    @Test
    @DisplayName("millNCards — 0 cards mills nothing")
    void millNCards_zeroMillsNothing() {
        addToDeck(state.getPlayer2(), "d1", "d2");
        AttackContext ctx = buildCtx("test", "Mill");
        Primitives.millNCards(ctx, 0);
        assertEquals(2, state.getPlayer2().getDeck().size());
        assertTrue(state.getPlayer2().getDiscardPile().isEmpty());
    }

    // ── discardRandomOpponentHand ──────────────────────────────────────────────

    @Test
    @DisplayName("discardRandomOpponentHand — removes 1 card from opponent hand")
    void discardRandomOpponentHand_removes1() {
        addToHand(state.getPlayer2(), "h1", "h2", "h3");
        AttackContext ctx = buildCtx("test", "KnockOff");
        Primitives.discardRandomOpponentHand(ctx);
        assertEquals(2, state.getPlayer2().getHand().size());
        assertEquals(1, state.getPlayer2().getDiscardPile().size());
    }

    @Test
    @DisplayName("discardRandomOpponentHand — no-op if opponent hand is empty")
    void discardRandomOpponentHand_emptyHand_noOp() {
        AttackContext ctx = buildCtx("test", "KnockOff");
        Primitives.discardRandomOpponentHand(ctx);
        assertTrue(state.getPlayer2().getDiscardPile().isEmpty());
    }

    @Test
    @DisplayName("discardRandomOpponentHand — increments rng seed")
    void discardRandomOpponentHand_incrementsSeed() {
        addToHand(state.getPlayer2(), "h1");
        state.setRngSeed(42L);
        AttackContext ctx = buildCtx("test", "KnockOff");
        Primitives.discardRandomOpponentHand(ctx);
        assertEquals(43L, state.getRngSeed());
    }

    // ── damageEachBothSidesBenched ─────────────────────────────────────────────

    @Test
    @DisplayName("damageEachBothSidesBenched — damages all bench on both sides")
    void damageEachBothSidesBenched_damagesBothSides() {
        PokemonInPlay ownBench = pokemon("own-bench");
        PokemonInPlay oppBench = pokemon("opp-bench");
        state.getPlayer1().getBench().add(ownBench);
        state.getPlayer2().getBench().add(oppBench);

        AttackContext ctx = buildCtx("test", "AuraOfTheLand");
        Primitives.damageEachBothSidesBenched(ctx, 30);

        assertEquals(3, ownBench.getDamageCounters());
        assertEquals(3, oppBench.getDamageCounters());
    }

    @Test
    @DisplayName("damageEachBothSidesBenched — active Pokémon unaffected")
    void damageEachBothSidesBenched_activeUnaffected() {
        AttackContext ctx = buildCtx("test", "AuraOfTheLand");
        Primitives.damageEachBothSidesBenched(ctx, 30);
        assertEquals(0, attacker.getDamageCounters());
        assertEquals(0, defender.getDamageCounters());
    }

    // ── discardSpecialEnergyFromDefender ──────────────────────────────────────

    @Test
    @DisplayName("discardSpecialEnergyFromDefender — discards first Special Energy")
    void discardSpecialEnergy_discardFirst() {
        EnergyCard dce = specialEnergy("Double Colorless Energy");
        EnergyCard fire = basicEnergy("Fire Energy");
        defender.getAttachedEnergies().addAll(List.of(dce, fire));

        AttackContext ctx = buildCtx("test", "Derail");
        Primitives.discardSpecialEnergyFromDefender(ctx);

        assertEquals(1, defender.getAttachedEnergies().size());
        assertSame(fire, defender.getAttachedEnergies().get(0));
        assertEquals(1, state.getPlayer2().getDiscardPile().size());
    }

    @Test
    @DisplayName("discardSpecialEnergyFromDefender — no-op if only Basic Energies")
    void discardSpecialEnergy_noSpecial_noOp() {
        defender.getAttachedEnergies().add(basicEnergy("Fire Energy"));

        AttackContext ctx = buildCtx("test", "Derail");
        Primitives.discardSpecialEnergyFromDefender(ctx);

        assertEquals(1, defender.getAttachedEnergies().size());
        assertTrue(state.getPlayer2().getDiscardPile().isEmpty());
    }

    @Test
    @DisplayName("discardSpecialEnergyFromDefender — no-op if no energies")
    void discardSpecialEnergy_noEnergies_noOp() {
        AttackContext ctx = buildCtx("test", "Derail");
        Primitives.discardSpecialEnergyFromDefender(ctx);
        assertTrue(state.getPlayer2().getDiscardPile().isEmpty());
    }

    // ── selfAttackBoostNextTurn ────────────────────────────────────────────────

    @Test
    @DisplayName("selfAttackBoostNextTurn — stores boost on attacker")
    void selfAttackBoostNextTurn_storesBoost() {
        AttackContext ctx = buildCtx("test", "Adrenalash");
        Primitives.selfAttackBoostNextTurn(ctx, 50);
        assertEquals(50, attacker.getNextTurnAttackBoost());
    }

    @Test
    @DisplayName("selfAttackBoostNextTurn — accumulates multiple calls")
    void selfAttackBoostNextTurn_accumulates() {
        AttackContext ctx = buildCtx("test", "Test");
        Primitives.selfAttackBoostNextTurn(ctx, 20);
        Primitives.selfAttackBoostNextTurn(ctx, 30);
        assertEquals(50, attacker.getNextTurnAttackBoost());
    }

    @Test
    @DisplayName("selfAttackBoostNextTurn — defender unaffected")
    void selfAttackBoostNextTurn_defenderUnaffected() {
        AttackContext ctx = buildCtx("test", "Adrenalash");
        Primitives.selfAttackBoostNextTurn(ctx, 50);
        assertEquals(0, defender.getNextTurnAttackBoost());
    }

    // ── Silver Bangle (bw10-88) passive ──────────────────────────────────────

    @Test
    @DisplayName("Silver Bangle — +30 when attacking an EX Pokémon")
    void silverBangle_vsEX_adds30() {
        ((PokemonCard) defender.getCard()).setEx(true);
        ar.edu.utn.frc.tup.piii.models.TrainerCard bangle = new ar.edu.utn.frc.tup.piii.models.TrainerCard();
        bangle.setId("bw10-88");
        attacker.setAttachedTool(bangle);

        AttackContext ctx = buildCtx("attacker", "Punch");
        int bonus = registry.forPassive("bw10-88")
                .map(pe -> pe.modifyAttackerBonus(ctx))
                .orElse(0);
        assertEquals(30, bonus);
    }

    @Test
    @DisplayName("Silver Bangle — no bonus when the Tool-bearer is itself a Pokémon-EX (printedText: \"excluding Pokémon-EX\")")
    void silverBangle_attackerIsEx_noBonusEvenAgainstEX() {
        ((PokemonCard) attacker.getCard()).setEx(true);
        ((PokemonCard) defender.getCard()).setEx(true);
        ar.edu.utn.frc.tup.piii.models.TrainerCard bangle = new ar.edu.utn.frc.tup.piii.models.TrainerCard();
        bangle.setId("bw10-88");
        attacker.setAttachedTool(bangle);

        AttackContext ctx = buildCtx("attacker", "Punch");
        int bonus = registry.forPassive("bw10-88")
                .map(pe -> pe.modifyAttackerBonus(ctx))
                .orElse(0);
        assertEquals(0, bonus, "printedText explicitly excludes Pokémon-EX from being granted this bonus");
    }

    @Test
    @DisplayName("Silver Bangle — 0 bonus against non-EX")
    void silverBangle_vsNonEX_noBonus() {
        ((PokemonCard) defender.getCard()).setEx(false);
        AttackContext ctx = buildCtx("attacker", "Punch");
        int bonus = registry.forPassive("bw10-88")
                .map(pe -> pe.modifyAttackerBonus(ctx))
                .orElse(0);
        assertEquals(0, bonus);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private AttackContext buildCtx(String cardId, String attackName) {
        attacker.getCard().setId(cardId);
        AttackContext ctx = new AttackContext(state, "p1", 0, events::add,
                new DamageCalculator(), statusMgr, flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack(attackName, "0", List.of(), ""));
        return ctx;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g12");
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

    private PokemonInPlay pokemon(String name) {
        PokemonCard card = new PokemonCard();
        card.setId(name);
        card.setName(name);
        card.setHp(100);
        card.setTypes(List.of("Normal"));
        card.setSupertype("Pokémon");
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private void addToDeck(GameState.PlayerState p, String... ids) {
        for (String id : ids) {
            PokemonCard c = new PokemonCard();
            c.setId(id);
            c.setName(id);
            p.getDeck().add(c);
        }
    }

    private void addToHand(GameState.PlayerState p, String... ids) {
        for (String id : ids) {
            PokemonCard c = new PokemonCard();
            c.setId(id);
            c.setName(id);
            p.getHand().add(c);
        }
    }

    private EnergyCard basicEnergy(String name) {
        EnergyCard e = new EnergyCard();
        e.setId(name.toLowerCase().replace(" ", "-"));
        e.setName(name);
        e.setSupertype("Energy");
        e.setSubtypes(List.of("Basic"));
        return e;
    }

    private EnergyCard specialEnergy(String name) {
        EnergyCard e = new EnergyCard();
        e.setId(name.toLowerCase().replace(" ", "-"));
        e.setName(name);
        e.setSupertype("Energy");
        e.setSubtypes(List.of("Special"));
        return e;
    }
}
