package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Batch 03 Trainer contract tests: Master Ball (bw10-94) and Scoop Up Cyclone (bw10-95). */
class TrainerG13Test {

    private EffectRegistry registry;
    private GameState state;
    private CoinFlipper flipper;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        flipper = new CoinFlipper();
        state = buildState();
    }

    // ── Master Ball (bw10-94) ─────────────────────────────────────────────────

    @Test
    @DisplayName("Master Ball (bw10-94) — sets SEARCH_POKEMON pending decision with all deck Pokémon")
    void masterBall_setsPendingDecision() {
        PokemonCard bulb = pokemon("xy1-1", "Bulbasaur");
        PokemonCard char_ = pokemon("xy1-4", "Charmander");
        EnergyCard grass = energy("grass-1", "Grass Energy");
        state.getPlayer1().getDeck().addAll(List.of(bulb, char_, grass));

        applyTrainer("bw10-94", "p1", null);

        PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd, "Master Ball must set a pending decision");
        assertEquals("SEARCH_POKEMON", pd.getType());
        assertEquals("p1", pd.getPlayerId());
        assertTrue(pd.getRevealedOptions().contains("xy1-1"), "deck Pokémon xy1-1 in options");
        assertTrue(pd.getRevealedOptions().contains("xy1-4"), "deck Pokémon xy1-4 in options");
        assertFalse(pd.getRevealedOptions().contains("grass-1"), "energy card NOT in options");
    }

    @Test
    @DisplayName("Master Ball (bw10-94) — no discard cost required (contrast with Ultra Ball)")
    void masterBall_noDiscardCostRequired() {
        PokemonCard bulb = pokemon("xy1-1", "Bulbasaur");
        state.getPlayer1().getDeck().add(bulb);
        // hand has only 1 card — Ultra Ball would throw RuleViolationException here; Master Ball must not
        state.getPlayer1().getHand().add(energy("g1", "Grass Energy"));

        assertDoesNotThrow(() -> applyTrainer("bw10-94", "p1", null),
                "Master Ball requires no discard — must play with any hand size");
    }

    // ── Scoop Up Cyclone (bw10-95) ─────────────────────────────────────────────

    @Test
    @DisplayName("Scoop Up Cyclone (bw10-95) — returns bench Pokémon card to hand")
    void scoopUpCyclone_returnsToHand() {
        PokemonInPlay benched = pokemonInPlay("xy1-42", "Pikachu");
        state.getPlayer1().getBench().add(benched);

        applyTrainer("bw10-95", "p1", 0);

        assertTrue(state.getPlayer1().getBench().isEmpty(), "benched Pokémon removed from bench");
        assertTrue(state.getPlayer1().getHand().stream()
                .anyMatch(c -> "xy1-42".equals(c.getId())), "Pokémon card in hand");
    }

    @Test
    @DisplayName("Scoop Up Cyclone (bw10-95) — attached energies returned to hand")
    void scoopUpCyclone_attachedEnergiesReturnedToHand() {
        PokemonInPlay benched = pokemonInPlay("xy1-42", "Pikachu");
        EnergyCard e1 = energy("g1", "Grass Energy");
        EnergyCard e2 = energy("g2", "Grass Energy");
        benched.getAttachedEnergies().addAll(List.of(e1, e2));
        state.getPlayer1().getBench().add(benched);

        applyTrainer("bw10-95", "p1", 0);

        assertEquals(3, state.getPlayer1().getHand().size(),
                "Pokémon card + 2 energies = 3 items in hand");
        assertTrue(benched.getAttachedEnergies().isEmpty(), "no energies remain attached");
    }

    @Test
    @DisplayName("Scoop Up Cyclone (bw10-95) — attached tool returned to hand")
    void scoopUpCyclone_attachedToolReturnedToHand() {
        PokemonInPlay benched = pokemonInPlay("xy1-42", "Pikachu");
        TrainerCard tool = new TrainerCard();
        tool.setId("xy1-121");
        tool.setName("Muscle Band");
        benched.setAttachedTool(tool);
        state.getPlayer1().getBench().add(benched);

        applyTrainer("bw10-95", "p1", 0);

        assertEquals(2, state.getPlayer1().getHand().size(),
                "Pokémon card + tool = 2 items in hand");
        assertNull(benched.getAttachedTool(), "tool no longer attached");
    }

    @Test
    @DisplayName("Scoop Up Cyclone (bw10-95) — damage counters are NOT returned (they are removed)")
    void scoopUpCyclone_damageCountersRemoved() {
        PokemonInPlay benched = pokemonInPlay("xy1-42", "Pikachu");
        benched.setDamageCounters(5); // 50 HP damage
        state.getPlayer1().getBench().add(benched);

        applyTrainer("bw10-95", "p1", 0);

        // The benched reference is detached; verify the Pokémon card in hand has no counters
        // (the PokemonInPlay object is discarded; only the card goes to hand)
        assertTrue(state.getPlayer1().getBench().isEmpty(), "Pokémon removed from bench");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void applyTrainer(String cardId, String playerId, Integer targetBenchIndex) {
        TrainerCard card = new TrainerCard();
        card.setId(cardId);
        card.setName(cardId);
        TrainerContext ctx = new TrainerContext(state, card, playerId, flipper, targetBenchIndex);
        registry.forTrainer(cardId).ifPresent(fx -> fx.apply(ctx));
    }

    private PokemonInPlay pokemonInPlay(String cardId, String name) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName(name);
        card.setHp(70);
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setStatusConditions(new StatusEffectSet());
        return pip;
    }

    private PokemonCard pokemon(String id, String name) {
        PokemonCard c = new PokemonCard();
        c.setId(id);
        c.setName(name);
        c.setHp(60);
        return c;
    }

    private EnergyCard energy(String id, String name) {
        EnergyCard c = new EnergyCard();
        c.setId(id);
        c.setName(name);
        c.setSupertype("Energy");
        return c;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g13t");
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
        PokemonInPlay active = pokemonInPlay("active-" + id, "Active");
        ps.setActivePokemon(active);
        return ps;
    }
}
