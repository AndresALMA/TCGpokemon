package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EngineSupportTest {

    private EngineSupport support;
    private GameState state;

    @BeforeEach
    void setUp() {
        support = new EngineSupport(new RuleValidator(new EnergyCostMatcher()));
        state = new GameState();
        state.setGameId("test");

        GameState.PlayerState p1 = new GameState.PlayerState();
        p1.setPlayerId("p1");
        p1.setHand(new ArrayList<>());
        p1.setDeck(new ArrayList<>());
        p1.setBench(new ArrayList<>());
        p1.setDiscardPile(new ArrayList<>());
        p1.setPrizeCards(new ArrayList<>());
        state.setPlayer1(p1);

        GameState.PlayerState p2 = new GameState.PlayerState();
        p2.setPlayerId("p2");
        p2.setHand(new ArrayList<>());
        p2.setDeck(new ArrayList<>());
        p2.setBench(new ArrayList<>());
        p2.setDiscardPile(new ArrayList<>());
        p2.setPrizeCards(new ArrayList<>());
        state.setPlayer2(p2);
    }

    // ── getPlayer ──────────────────────────────────────────────────────────────

    @Test
    void getPlayer_p1_returnsPlayer1() {
        assertSame(state.getPlayer1(), support.getPlayer(state, "p1"));
    }

    @Test
    void getPlayer_p2_returnsPlayer2() {
        assertSame(state.getPlayer2(), support.getPlayer(state, "p2"));
    }

    @Test
    void getPlayer_unknown_throws() {
        assertThrows(RuleViolationException.class,
                () -> support.getPlayer(state, "unknown"));
    }

    // ── opponentIdOf ──────────────────────────────────────────────────────────

    @Test
    void opponentIdOf_p1_returnsP2() {
        assertEquals("p2", support.opponentIdOf(state, "p1"));
    }

    @Test
    void opponentIdOf_p2_returnsP1() {
        assertEquals("p1", support.opponentIdOf(state, "p2"));
    }

    // ── handCard ──────────────────────────────────────────────────────────────

    @Test
    void handCard_negativeIndex_throws() {
        assertThrows(RuleViolationException.class,
                () -> support.handCard(state.getPlayer1(), -1));
    }

    @Test
    void handCard_indexBeyondSize_throws() {
        assertThrows(RuleViolationException.class,
                () -> support.handCard(state.getPlayer1(), 0));
    }

    @Test
    void handCard_validIndex_returnsCard() {
        PokemonCard card = makeBasic("squirtle");
        state.getPlayer1().getHand().add(card);
        assertSame(card, support.handCard(state.getPlayer1(), 0));
    }

    // ── targetPokemon ─────────────────────────────────────────────────────────

    @Test
    void targetPokemon_negativeIndex_returnsActive() {
        PokemonInPlay active = new PokemonInPlay();
        active.setCard(makeBasic("active"));
        active.setAttachedEnergies(new ArrayList<>());
        state.getPlayer1().setActivePokemon(active);
        assertSame(active, support.targetPokemon(state.getPlayer1(), -1));
    }

    @Test
    void targetPokemon_beyondBenchSize_throws() {
        assertThrows(RuleViolationException.class,
                () -> support.targetPokemon(state.getPlayer1(), 0));
    }

    @Test
    void targetPokemon_validBenchIndex_returnsBenched() {
        PokemonInPlay benched = new PokemonInPlay();
        benched.setCard(makeBasic("benched"));
        benched.setAttachedEnergies(new ArrayList<>());
        state.getPlayer1().getBench().add(benched);
        assertSame(benched, support.targetPokemon(state.getPlayer1(), 0));
    }

    // ── cardId ────────────────────────────────────────────────────────────────

    @Test
    void cardId_withId_returnsId() {
        PokemonCard card = makeBasic("bulbasaur");
        card.setId("xy1-1");
        assertEquals("xy1-1", support.cardId(card));
    }

    @Test
    void cardId_nullId_returnsName() {
        PokemonCard card = makeBasic("bulbasaur");
        card.setId(null);
        assertEquals("bulbasaur", support.cardId(card));
    }

    // ── selectedEnergies ──────────────────────────────────────────────────────

    @Test
    void selectedEnergies_validIndex_returnsEnergy() {
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(makeBasic("squirtle"));
        EnergyCard energy = makeEnergy("water-1");
        pip.setAttachedEnergies(new ArrayList<>(List.of(energy)));
        List<Card> result = support.selectedEnergies(pip, List.of(0));
        assertEquals(1, result.size());
        assertSame(energy, result.get(0));
    }

    @Test
    void selectedEnergies_invalidIndex_throws() {
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(makeBasic("squirtle"));
        pip.setAttachedEnergies(new ArrayList<>());
        assertThrows(RuleViolationException.class,
                () -> support.selectedEnergies(pip, List.of(5)));
    }

    // ── evolutionTarget ───────────────────────────────────────────────────────

    @Test
    void evolutionTarget_activeMatches_returnsActive() {
        PokemonCard base = makeBasic("squirtle");
        base.setName("Squirtle");
        PokemonInPlay active = inPlay(base, 1);
        state.getPlayer1().setActivePokemon(active);

        PokemonCard wartortle = makeStage1("wartortle", "Squirtle");
        PokemonInPlay result = support.evolutionTarget(state.getPlayer1(), wartortle);
        assertSame(active, result);
    }

    @Test
    void evolutionTarget_benchMatches_returnsBenched() {
        PokemonCard base = makeBasic("squirtle");
        base.setName("Squirtle");
        PokemonInPlay benched = inPlay(base, 1);
        state.getPlayer1().getBench().add(benched);

        PokemonCard wartortle = makeStage1("wartortle", "Squirtle");
        PokemonInPlay result = support.evolutionTarget(state.getPlayer1(), wartortle);
        assertSame(benched, result);
    }

    @Test
    void evolutionTarget_noneMatch_returnsNull() {
        PokemonCard wartortle = makeStage1("wartortle", "Squirtle");
        assertNull(support.evolutionTarget(state.getPlayer1(), wartortle));
    }

    // ── reorderWindowFromContext ──────────────────────────────────────────────

    @Test
    void reorderWindowFromContext_withWindow_parsesWindow() {
        assertEquals(3, support.reorderWindowFromContext("window=3;remaining=5"));
    }

    @Test
    void reorderWindowFromContext_noWindow_fallsBackToRemaining() {
        assertEquals(2, support.reorderWindowFromContext("remaining=2"));
    }

    // ── waterEnergyIdsInDiscard ───────────────────────────────────────────────

    @Test
    void waterEnergyIdsInDiscard_returnsOnlyWaterIds() {
        EnergyCard water = makeEnergy("w-1");
        water.setName("Water Energy");
        water.setId("w-1");
        EnergyCard fire = makeEnergy("f-1");
        fire.setName("Fire Energy");
        fire.setId("f-1");
        state.getPlayer1().getDiscardPile().addAll(List.of(water, fire));

        List<String> result = support.waterEnergyIdsInDiscard(state.getPlayer1());
        assertEquals(List.of("w-1"), result);
    }

    // ── parseContext ──────────────────────────────────────────────────────────

    @Test
    void parseContext_null_returnsEmptyMap() {
        assertTrue(EngineSupport.parseContext(null).isEmpty());
    }

    @Test
    void parseContext_emptyString_returnsEmptyMap() {
        assertTrue(EngineSupport.parseContext("").isEmpty());
    }

    @Test
    void parseContext_validContext_parsesKeyValues() {
        Map<String, String> result = EngineSupport.parseContext("m1=2;m2=3");
        assertEquals("2", result.get("m1"));
        assertEquals("3", result.get("m2"));
    }

    // ── triggerBenchOverLimitDiscard ──────────────────────────────────────────

    @Test
    void triggerBenchOverLimitDiscard_excessZero_doesNothing() {
        support.triggerBenchOverLimitDiscard(state, state.getPlayer1(), 0, e -> {});
        assertNull(state.getPendingDecision());
    }

    @Test
    void triggerBenchOverLimitDiscard_emptyBench_doesNothing() {
        support.triggerBenchOverLimitDiscard(state, state.getPlayer1(), 2, e -> {});
        assertNull(state.getPendingDecision());
    }

    @Test
    void triggerBenchOverLimitDiscard_excessBench_setsPendingDecision() {
        for (int i = 0; i < 6; i++) {
            PokemonInPlay p = new PokemonInPlay();
            p.setCard(makeBasic("bench" + i));
            p.setAttachedEnergies(new ArrayList<>());
            state.getPlayer1().getBench().add(p);
        }
        support.triggerBenchOverLimitDiscard(state, state.getPlayer1(), 1, e -> {});
        assertNotNull(state.getPendingDecision());
        assertEquals("CHOOSE_BENCH_DISCARD", state.getPendingDecision().getType());
    }

    // ── hasNoBasic / isBasic ──────────────────────────────────────────────────

    @Test
    void isBasic_basicPokemon_returnsTrue() {
        assertTrue(support.isBasic(makeBasic("squirtle")));
    }

    @Test
    void isBasic_stage1_returnsFalse() {
        assertFalse(support.isBasic(makeStage1("wartortle", "Squirtle")));
    }

    @Test
    void isBasic_energyCard_returnsFalse() {
        assertFalse(support.isBasic(makeEnergy("water")));
    }

    @Test
    void hasNoBasic_handWithBasic_returnsFalse() {
        assertFalse(support.hasNoBasic(List.of(makeBasic("squirtle"))));
    }

    @Test
    void hasNoBasic_emptyHand_returnsTrue() {
        assertTrue(support.hasNoBasic(List.of()));
    }

    // ── buildFossilStub ───────────────────────────────────────────────────────

    @Test
    void buildFossilStub_buildsCorrectStub() {
        TrainerCard fossil = new TrainerCard();
        fossil.setId("xy1-fossil");
        fossil.setName("Mysterious Fossil");
        fossil.setTrainerType(TrainerType.ITEM);
        Map<String, String> map = Map.of("xy1-fossil", "Aerodactyl");
        PokemonCard stub = EngineSupport.buildFossilStub(fossil, map);
        assertEquals("xy1-fossil", stub.getId());
        assertEquals("Aerodactyl", stub.getName());
        assertEquals(60, stub.getHp());
        assertEquals(CardStage.BASIC, stub.getStage());
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private PokemonCard makeBasic(String name) {
        PokemonCard c = new PokemonCard();
        c.setId(name);
        c.setName(name);
        c.setHp(50);
        c.setStage(CardStage.BASIC);
        c.setAttacks(new ArrayList<>());
        c.setWeaknesses(new ArrayList<>());
        c.setResistances(new ArrayList<>());
        c.setRetreatCost(new ArrayList<>());
        return c;
    }

    private PokemonCard makeStage1(String name, String evolvesFrom) {
        PokemonCard c = makeBasic(name);
        c.setStage(CardStage.STAGE_1);
        c.setEvolvesFrom(evolvesFrom);
        return c;
    }

    private EnergyCard makeEnergy(String name) {
        EnergyCard e = new EnergyCard();
        e.setId(name);
        e.setName(name);
        return e;
    }

    private PokemonInPlay inPlay(PokemonCard card, int turnsInPlay) {
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setTurnsInPlay(turnsInPlay);
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }
}
