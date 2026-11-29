package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.effects.primitives.TrainerPrimitives;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for G4 trainer effects: Super Potion (T2), Team Flare Grunt, Switch (T3). */
class TrainerG4Test {

    private EffectRegistry registry;
    private GameState state;
    private CoinFlipper flipper;

    @BeforeEach
    void setUp() {
        flipper = new CoinFlipper();
        registry = EffectRegistryFactory.build();
        state = buildState();
    }

    // ── Super Potion (xy1-128) ────────────────────────────────────────────────

    @Test
    @DisplayName("Super Potion — active target: heals 60 damage and discards one attached Energy")
    void superPotion_activeTarget_heals60AndDiscardsOneEnergy() {
        PokemonInPlay active = pokemonInPlay("active", 120);
        EnergyCard energy1 = energy("Water Energy");
        EnergyCard energy2 = energy("Fire Energy");
        active.setDamageCounters(8);
        active.getAttachedEnergies().addAll(List.of(energy1, energy2));
        state.getPlayer1().setActivePokemon(active);

        applyTrainer("xy1-128", "p1", -1);

        assertEquals(2, active.getDamageCounters(), "80 damage - 60 healed = 20 damage remaining");
        assertEquals(List.of(energy2), active.getAttachedEnergies(), "only one Energy is discarded");
        assertEquals(List.of(energy1), state.getPlayer1().getDiscardPile());
    }

    @Test
    @DisplayName("Super Potion — bench target: heals selected own bench Pokémon")
    void superPotion_benchTarget_healsSelectedOwnBenchPokemon() {
        PokemonInPlay active = pokemonInPlay("active", 120);
        active.setDamageCounters(5);
        PokemonInPlay bench0 = pokemonInPlay("bench-0", 90);
        PokemonInPlay bench1 = pokemonInPlay("bench-1", 90);
        EnergyCard energy = energy("Grass Energy");
        bench1.setDamageCounters(7);
        bench1.getAttachedEnergies().add(energy);
        state.getPlayer1().setActivePokemon(active);
        state.getPlayer1().getBench().addAll(List.of(bench0, bench1));

        applyTrainer("xy1-128", "p1", 1);

        assertEquals(5, active.getDamageCounters(), "active should be untouched");
        assertEquals(0, bench0.getDamageCounters(), "unselected bench should be untouched");
        assertEquals(1, bench1.getDamageCounters(), "70 damage - 60 healed = 10 damage remaining");
        assertTrue(bench1.getAttachedEnergies().isEmpty());
        assertEquals(List.of(energy), state.getPlayer1().getDiscardPile());
    }

    @Test
    @DisplayName("Super Potion — target with no damage does not discard Energy")
    void superPotion_noDamage_doesNotDiscardEnergy() {
        PokemonInPlay active = pokemonInPlay("active", 120);
        EnergyCard e = energy("Water Energy");
        active.getAttachedEnergies().add(e);
        state.getPlayer1().setActivePokemon(active);

        applyTrainer("xy1-128", "p1", -1);

        assertEquals(0, active.getDamageCounters());
        assertEquals(List.of(e), active.getAttachedEnergies(), "energy not discarded if nothing was healed");
        assertTrue(state.getPlayer1().getDiscardPile().isEmpty());
    }

    @Test
    @DisplayName("Super Potion — invalid own bench target throws RuleViolationException")
    void superPotion_invalidBenchTarget_throwsRuleViolation() {
        state.getPlayer1().setActivePokemon(pokemonInPlay("active", 120));

        assertThrows(RuleViolationException.class, () -> applyTrainer("xy1-128", "p1", 0));
    }

    // ── Team Flare Grunt (xy1-129) ────────────────────────────────────────────

    @Test
    @DisplayName("Team Flare Grunt — discards 1 energy from opponent's active Pokémon")
    void teamFlareGrunt_discardsOpponentActiveEnergy() {
        PokemonInPlay oppActive = pokemonInPlay("opp", 100);
        EnergyCard e1 = energy("Water Energy");
        EnergyCard e2 = energy("Water Energy 2");
        oppActive.getAttachedEnergies().addAll(List.of(e1, e2));
        state.getPlayer2().setActivePokemon(oppActive);

        applyTrainer("xy1-129", "p1", null);

        assertEquals(1, oppActive.getAttachedEnergies().size(), "one energy removed");
        assertEquals(1, state.getPlayer2().getDiscardPile().size(), "energy in opponent's discard");
    }

    @Test
    @DisplayName("Team Flare Grunt — no effect when opponent active has no energy")
    void teamFlareGrunt_noEnergy_noEffect() {
        PokemonInPlay oppActive = pokemonInPlay("opp", 100);
        state.getPlayer2().setActivePokemon(oppActive);

        assertDoesNotThrow(() -> applyTrainer("xy1-129", "p1", null));
        assertTrue(state.getPlayer2().getDiscardPile().isEmpty());
    }

    // ── TrainerPrimitives.switchOwnActiveWithBench ────────────────────────────

    @Test
    @DisplayName("switchOwnActiveWithBench — swaps active with selected own bench slot")
    void switchOwnActiveWithBench_swapsActiveWithSelectedBenchSlot() {
        PokemonInPlay active = pokemonInPlay("active", 120);
        PokemonInPlay bench0 = pokemonInPlay("bench-0", 90);
        PokemonInPlay bench1 = pokemonInPlay("bench-1", 90);
        state.getPlayer1().setActivePokemon(active);
        state.getPlayer1().getBench().addAll(List.of(bench0, bench1));

        TrainerPrimitives.switchOwnActiveWithBench(ctx("xy1-future-switch", "p1", 1));

        assertSame(bench1, state.getPlayer1().getActivePokemon());
        assertSame(bench0, state.getPlayer1().getBench().get(0));
        assertSame(active, state.getPlayer1().getBench().get(1));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void applyTrainer(String cardId, String playerId, Integer targetBenchIndex) {
        registry.forTrainer(cardId).orElseThrow().apply(ctx(cardId, playerId, targetBenchIndex));
    }

    private TrainerContext ctx(String cardId, String playerId, Integer targetBenchIndex) {
        TrainerCard card = new TrainerCard();
        card.setId(cardId);
        card.setName(cardId);
        return new TrainerContext(state, card, playerId, flipper, targetBenchIndex);
    }

    private PokemonInPlay pokemonInPlay(String id, int hp) {
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName(id);
        card.setHp(hp);
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private EnergyCard energy(String name) {
        EnergyCard e = new EnergyCard();
        e.setId(name.toLowerCase().replace(" ", "-"));
        e.setName(name);
        return e;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g4");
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
}
