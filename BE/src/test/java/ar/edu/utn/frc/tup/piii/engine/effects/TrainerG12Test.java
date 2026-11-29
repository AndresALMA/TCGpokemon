package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests for OLA 2 trainer registrations: Professor's Letter, Great Ball, Evosoda, Cassius, Max Revive. */
class TrainerG12Test {

    private EffectRegistry registry;
    private GameState state;
    private CoinFlipper flipper;

    @BeforeEach
    void setUp() {
        flipper = new CoinFlipper();
        registry = EffectRegistryFactory.build();
        state = buildState();
    }

    // ── Professor's Letter (xy1-123) ───────────────────────────────────────────

    @Test
    @DisplayName("Professor's Letter — takes up to 2 Basic Energies from deck to hand")
    void profLetter_takes2BasicEnergies() {
        GameState.PlayerState p = state.getPlayer1();
        addToHand(p, card("h1"));
        p.getDeck().add(basicEnergy("Fire Energy"));
        p.getDeck().add(basicEnergy("Water Energy"));
        p.getDeck().add(pokemonCard("Char"));

        apply("xy1-123", "p1", null);

        assertEquals(3, p.getHand().size(), "hand has 2 energies + original card");
        assertEquals(1, p.getDeck().size(), "only Pokémon left");
    }

    @Test
    @DisplayName("Professor's Letter — does not take Special Energies")
    void profLetter_ignoresSpecialEnergy() {
        GameState.PlayerState p = state.getPlayer1();
        p.getDeck().add(specialEnergy("Double Colorless Energy"));
        p.getDeck().add(basicEnergy("Fire Energy"));

        apply("xy1-123", "p1", null);

        assertEquals(1, p.getHand().size(), "only Fire Energy taken");
    }

    @Test
    @DisplayName("Professor's Letter — takes at most 2 even if deck has more Basic Energies")
    void profLetter_takesAtMost2() {
        GameState.PlayerState p = state.getPlayer1();
        for (int i = 0; i < 5; i++) p.getDeck().add(basicEnergy("Fire Energy"));

        apply("xy1-123", "p1", null);

        assertEquals(2, p.getHand().size());
        assertEquals(3, p.getDeck().size());
    }

    @Test
    @DisplayName("Professor's Letter — shuffles deck after taking energies")
    void profLetter_shufflesDeck() {
        GameState.PlayerState p = state.getPlayer1();
        p.getDeck().add(basicEnergy("Fire Energy"));
        long seedBefore = state.getRngSeed();

        apply("xy1-123", "p1", null);

        assertNotEquals(seedBefore, (long) state.getRngSeed(), "seed incremented by shuffle");
    }

    // ── Great Ball (xy1-118) ────────────────────────────────────────────────────

    @Test
    @DisplayName("Great Ball — sets PendingDecision with Pokémon from top 7")
    void greatBall_setsPendingDecision() {
        GameState.PlayerState p = state.getPlayer1();
        p.getDeck().add(pokemonCard("p1"));
        p.getDeck().add(pokemonCard("p2"));
        p.getDeck().add(card("non-pokemon"));

        apply("xy1-118", "p1", null);

        PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd);
        assertEquals("SEARCH_POKEMON", pd.getType());
        assertTrue(pd.getRevealedOptions().contains("p1"));
        assertTrue(pd.getRevealedOptions().contains("p2"));
        assertFalse(pd.getRevealedOptions().contains("non-pokemon"));
    }

    @Test
    @DisplayName("Great Ball — only looks at top 7, ignores beyond")
    void greatBall_top7Only() {
        GameState.PlayerState p = state.getPlayer1();
        for (int i = 0; i < 7; i++) p.getDeck().add(card("non-" + i));
        p.getDeck().add(pokemonCard("p-beyond-7"));

        apply("xy1-118", "p1", null);

        PendingDecision pd = state.getPendingDecision();
        if (pd != null) {
            assertFalse(pd.getRevealedOptions().contains("p-beyond-7"));
        }
    }

    @Test
    @DisplayName("Great Ball — no PendingDecision if no Pokémon in top 7")
    void greatBall_noPokemon_noPending() {
        GameState.PlayerState p = state.getPlayer1();
        p.getDeck().add(card("energy1"));

        apply("xy1-118", "p1", null);

        assertNull(state.getPendingDecision());
    }

    // ── Evosoda (xy1-116) ──────────────────────────────────────────────────────

    @Test
    @DisplayName("Evosoda — sets EVOLVE_FROM_DECK pending only for evolutions of Pokémon in play")
    void evosoda_setsPendingOnlyForInPlayEvolutions() {
        GameState.PlayerState p = state.getPlayer1();
        PokemonInPlay active = pip(pokemonCard("Charmander"));
        active.setTurnsInPlay(1);
        p.setActivePokemon(active);

        PokemonCard evolution = pokemonCard("charmeleon");
        evolution.setEvolvesFrom("Charmander");
        PokemonCard orphan = pokemonCard("ivysaur");
        orphan.setEvolvesFrom("Bulbasaur");
        p.getDeck().add(evolution);
        p.getDeck().add(orphan);
        p.getDeck().add(pokemonCard("basic-no-evolvesFrom"));

        apply("xy1-116", "p1", null);

        PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd);
        assertEquals("EVOLVE_FROM_DECK", pd.getType());
        assertTrue(pd.getRevealedOptions().contains("charmeleon"));
        assertFalse(pd.getRevealedOptions().contains("ivysaur"), "Bulbasaur is not in play — its evolution must not be offered");
        assertFalse(pd.getRevealedOptions().contains("basic-no-evolvesFrom"));
    }

    @Test
    @DisplayName("Evosoda — no PendingDecision if no evolutions in deck")
    void evosoda_noEvolutions_noPending() {
        GameState.PlayerState p = state.getPlayer1();
        p.getDeck().add(pokemonCard("basic"));

        apply("xy1-116", "p1", null);

        assertNull(state.getPendingDecision());
    }

    @Test
    @DisplayName("Evosoda — no PendingDecision when matching Pokémon was put into play this turn")
    void evosoda_pokemonPlayedThisTurn_noPending() {
        GameState.PlayerState p = state.getPlayer1();
        PokemonInPlay active = pip(pokemonCard("Charmander"));
        active.setTurnsInPlay(0);
        p.setActivePokemon(active);

        PokemonCard evolution = pokemonCard("charmeleon");
        evolution.setEvolvesFrom("Charmander");
        p.getDeck().add(evolution);

        apply("xy1-116", "p1", null);

        assertNull(state.getPendingDecision());
    }

    // ── Cassius (xy1-115) ──────────────────────────────────────────────────────

    @Test
    @DisplayName("Cassius — returns bench Pokémon card to deck and shuffles")
    void cassius_returnsBenchToDeck() {
        GameState.PlayerState p = state.getPlayer1();
        PokemonInPlay benchMon = pip(pokemonCard("squirtle"));
        EnergyCard water = basicEnergy("Water Energy");
        benchMon.getAttachedEnergies().add(water);
        p.getBench().add(benchMon);
        p.setActivePokemon(pip(pokemonCard("active")));

        apply("xy1-115", "p1", 0);

        assertTrue(p.getBench().isEmpty(), "bench emptied");
        assertTrue(p.getDeck().stream().anyMatch(c -> "squirtle".equals(c.getId())), "pokemon in deck");
        assertTrue(p.getDeck().stream().anyMatch(c -> water == c), "energy in deck");
    }

    @Test
    @DisplayName("Cassius — attached tool also goes to deck")
    void cassius_attachedToolInDeck() {
        GameState.PlayerState p = state.getPlayer1();
        PokemonInPlay benchMon = pip(pokemonCard("squirtle"));
        TrainerCard tool = new TrainerCard();
        tool.setId("xy1-121");
        benchMon.setAttachedTool(tool);
        p.getBench().add(benchMon);
        p.setActivePokemon(pip(pokemonCard("active")));

        apply("xy1-115", "p1", 0);

        assertTrue(p.getDeck().stream().anyMatch(c -> "xy1-121".equals(c.getId())));
    }

    @Test
    @DisplayName("Cassius — throws when no valid bench target")
    void cassius_noBenchTarget_throws() {
        state.getPlayer1().setActivePokemon(pip(pokemonCard("active")));
        assertThrows(ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException.class,
                () -> apply("xy1-115", "p1", null));
    }

    // ── Max Revive (xy1-120) ───────────────────────────────────────────────────

    @Test
    @DisplayName("Max Revive — sets PendingDecision with Pokémon from discard")
    void maxRevive_setsPendingFromDiscard() {
        GameState.PlayerState p = state.getPlayer1();
        p.getDiscardPile().add(pokemonCard("charmander"));
        p.getDiscardPile().add(basicEnergy("Fire Energy"));

        apply("xy1-120", "p1", null);

        PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd);
        assertEquals("REVIVE_POKEMON", pd.getType());
        assertTrue(pd.getRevealedOptions().contains("charmander"));
        assertFalse(pd.getRevealedOptions().stream().anyMatch(id -> id.contains("fire")));
    }

    @Test
    @DisplayName("Max Revive — no PendingDecision if no Pokémon in discard")
    void maxRevive_noDiscard_noPending() {
        state.getPlayer1().getDiscardPile().add(basicEnergy("Fire Energy"));
        apply("xy1-120", "p1", null);
        assertNull(state.getPendingDecision());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void apply(String cardId, String playerId, Integer targetBenchIndex) {
        TrainerCard tc = new TrainerCard();
        tc.setId(cardId);
        tc.setName(cardId);
        TrainerContext ctx = new TrainerContext(state, tc, playerId, flipper, targetBenchIndex);
        registry.forTrainer(cardId).ifPresent(fx -> fx.apply(ctx));
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g12t");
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

    private PokemonCard pokemonCard(String id) {
        PokemonCard c = new PokemonCard();
        c.setId(id);
        c.setName(id);
        c.setSupertype("Pokémon");
        return c;
    }

    private PokemonInPlay pip(PokemonCard card) {
        PokemonInPlay p = new PokemonInPlay();
        p.setCard(card);
        p.setAttachedEnergies(new ArrayList<>());
        return p;
    }

    private Card card(String id) {
        EnergyCard e = new EnergyCard();
        e.setId(id);
        e.setName(id);
        e.setSupertype("Energy");
        e.setSubtypes(List.of("Special"));
        return e;
    }

    private void addToHand(GameState.PlayerState p, Card c) {
        p.getHand().add(c);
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
