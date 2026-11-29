package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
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

/**
 * Batch 12 Cluster C Trainer contract tests: Energy Retrieval (bw10-80), Caitlin (bw10-78),
 * Fossils (bw10-79/82/87) and Rare Candy (bw10-85/105).
 */
class TrainerG19Test {

    private EffectRegistry registry;
    private GameState state;
    private CoinFlipper flipper;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        flipper = new CoinFlipper();
        state = buildState();
    }

    // ── Energy Retrieval (bw10-80) ─────────────────────────────────────────────

    @Test
    @DisplayName("Energy Retrieval (bw10-80) — moves 2 basic Energy from discard to hand")
    void energyRetrieval_moves2BasicEnergy() {
        EnergyCard e1 = basicEnergy("g1", "Grass Energy");
        EnergyCard e2 = basicEnergy("f1", "Fire Energy");
        EnergyCard e3 = basicEnergy("w1", "Water Energy");
        state.getPlayer1().getDiscardPile().addAll(List.of(e1, e2, e3));

        applyTrainer("bw10-80", "p1", null, null);

        assertEquals(2, state.getPlayer1().getHand().size());
        assertEquals(1, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("Energy Retrieval (bw10-80) — skips non-Energy cards")
    void energyRetrieval_skipsNonEnergy() {
        state.getPlayer1().getDiscardPile().add(pokemon("xy1-1", "Bulbasaur"));
        state.getPlayer1().getDiscardPile().add(basicEnergy("g1", "Grass Energy"));

        applyTrainer("bw10-80", "p1", null, null);

        assertEquals(1, state.getPlayer1().getHand().size());
        assertEquals("g1", state.getPlayer1().getHand().get(0).getId());
    }

    // ── Caitlin (bw10-78) ──────────────────────────────────────────────────────

    @Test
    @DisplayName("Caitlin (bw10-78) — puts chosen cards on deck bottom and draws the same number")
    void caitlin_bottomsAndDraws() {
        Card keep = basicEnergy("keep", "Grass Energy");
        Card put1 = basicEnergy("put1", "Fire Energy");
        Card put2 = basicEnergy("put2", "Water Energy");
        state.getPlayer1().getHand().addAll(List.of(keep, put1, put2));
        Card top1 = basicEnergy("top1", "Lightning Energy");
        Card top2 = basicEnergy("top2", "Psychic Energy");
        state.getPlayer1().getDeck().addAll(List.of(top1, top2));

        applyTrainer("bw10-78", "p1", null, List.of(1, 2));

        List<Card> hand = state.getPlayer1().getHand();
        assertEquals(3, hand.size());
        assertTrue(hand.contains(keep));
        assertTrue(hand.contains(top1) && hand.contains(top2), "drew the 2 former top cards");
        List<Card> deck = state.getPlayer1().getDeck();
        assertEquals(2, deck.size());
        assertTrue(deck.contains(put1) && deck.contains(put2), "chosen cards now in deck");
    }

    @Test
    @DisplayName("Caitlin (bw10-78) — no cards chosen: no-op")
    void caitlin_noSelection_noOp() {
        state.getPlayer1().getHand().add(basicEnergy("h1", "Grass Energy"));
        applyTrainer("bw10-78", "p1", null, List.of());
        assertEquals(1, state.getPlayer1().getHand().size());
    }

    @Test
    @DisplayName("Caitlin (bw10-78) — invalid hand index: throws")
    void caitlin_invalidIndex_throws() {
        assertThrows(RuleViolationException.class,
                () -> applyTrainer("bw10-78", "p1", null, List.of(5)));
    }

    // ── Fossils (bw10-79 / bw10-82 / bw10-87) ─────────────────────────────────

    @Test
    @DisplayName("Cover Fossil (bw10-79) — benches Tirtouga found in bottom 7")
    void coverFossil_benchesTirtouga() {
        for (int i = 0; i < 5; i++) {
            state.getPlayer1().getDeck().add(basicEnergy("e" + i, "Water Energy"));
        }
        state.getPlayer1().getDeck().add(pokemon("bw10-26", "Tirtouga"));

        applyTrainer("bw10-79", "p1", null, null);

        assertEquals(1, state.getPlayer1().getBench().size());
        assertEquals("bw10-26", state.getPlayer1().getBench().get(0).getCard().getId());
        assertEquals(5, state.getPlayer1().getDeck().size());
    }

    @Test
    @DisplayName("Cover Fossil (bw10-79) — Tirtouga outside bottom 7: not benched")
    void coverFossil_outsideBottom7_notBenched() {
        state.getPlayer1().getDeck().add(pokemon("bw10-26", "Tirtouga")); // top of deck
        for (int i = 0; i < 7; i++) {
            state.getPlayer1().getDeck().add(basicEnergy("e" + i, "Water Energy"));
        }

        applyTrainer("bw10-79", "p1", null, null);

        assertTrue(state.getPlayer1().getBench().isEmpty());
        assertEquals(8, state.getPlayer1().getDeck().size());
    }

    @Test
    @DisplayName("Plume Fossil (bw10-82) — benches Archen, ignores other Pokémon")
    void plumeFossil_benchesArchenOnly() {
        state.getPlayer1().getDeck().add(pokemon("bw10-26", "Tirtouga"));
        state.getPlayer1().getDeck().add(pokemon("bw10-53", "Archen"));

        applyTrainer("bw10-82", "p1", null, null);

        assertEquals(1, state.getPlayer1().getBench().size());
        assertEquals("bw10-53", state.getPlayer1().getBench().get(0).getCard().getId());
    }

    @Test
    @DisplayName("Root Fossil Lileep (bw10-87) — bench full: nothing benched")
    void rootFossil_benchFull_noOp() {
        for (int i = 0; i < 5; i++) {
            state.getPlayer1().getBench().add(pokemonInPlay("b" + i, "Filler"));
        }
        state.getPlayer1().getDeck().add(pokemon("bw10-2", "Lileep"));

        applyTrainer("bw10-87", "p1", null, null);

        assertEquals(5, state.getPlayer1().getBench().size());
        assertEquals(1, state.getPlayer1().getDeck().size());
    }

    // ── Rare Candy (bw10-85 / bw10-105) ───────────────────────────────────────

    @Test
    @DisplayName("Rare Candy (bw10-85) — evolves a Basic in play directly into a Stage 2 from hand")
    void rareCandy_evolvesBasicToStage2() {
        GameState.PlayerState p = rareCandySetup();
        PokemonCard stage2 = stage2("bw10-16", "Blastoise", "Wartortle");
        p.getHand().add(stage2);

        applyTrainer("bw10-85", "p1", null, List.of(0));

        assertEquals("bw10-16", p.getActivePokemon().getCard().getId());
        assertEquals(0, p.getActivePokemon().getTurnsInPlay());
        assertFalse(p.getHand().contains(stage2));
    }

    @Test
    @DisplayName("Rare Candy (bw10-85) — first turn: throws")
    void rareCandy_firstTurn_throws() {
        GameState.PlayerState p = rareCandySetup();
        p.setHasPlayedFirstTurn(false);
        p.getHand().add(stage2("bw10-16", "Blastoise", "Wartortle"));

        assertThrows(RuleViolationException.class,
                () -> applyTrainer("bw10-85", "p1", null, List.of(0)));
    }

    @Test
    @DisplayName("Rare Candy (bw10-85) — target played this turn: throws")
    void rareCandy_targetJustPlayed_throws() {
        GameState.PlayerState p = rareCandySetup();
        p.getActivePokemon().setTurnsInPlay(0);
        p.getHand().add(stage2("bw10-16", "Blastoise", "Wartortle"));

        assertThrows(RuleViolationException.class,
                () -> applyTrainer("bw10-85", "p1", null, List.of(0)));
    }

    @Test
    @DisplayName("Rare Candy (bw10-105) — Stage 2 from a different line: throws")
    void rareCandy_wrongLine_throws() {
        GameState.PlayerState p = rareCandySetup();
        // Venusaur evolves from Ivysaur (whose chain card is not in the game state)
        p.getHand().add(stage2("xy1-3", "Venusaur", "Ivysaur"));

        assertThrows(RuleViolationException.class,
                () -> applyTrainer("bw10-105", "p1", null, List.of(0)));
    }

    @Test
    @DisplayName("Rare Candy (bw10-85) — selected hand card not Stage 2: throws")
    void rareCandy_notStage2_throws() {
        GameState.PlayerState p = rareCandySetup();
        p.getHand().add(pokemon("xy1-1", "Bulbasaur"));

        assertThrows(RuleViolationException.class,
                () -> applyTrainer("bw10-85", "p1", null, List.of(0)));
    }

    /** Active = Squirtle (Basic, in play since last turn); deck holds the Wartortle chain card. */
    private GameState.PlayerState rareCandySetup() {
        GameState.PlayerState p = state.getPlayer1();
        p.setHasPlayedFirstTurn(true);
        PokemonCard squirtle = pokemon("bw10-14", "Squirtle");
        squirtle.setStage(CardStage.BASIC);
        PokemonInPlay active = new PokemonInPlay();
        active.setCard(squirtle);
        active.setTurnsInPlay(1);
        active.setStatusConditions(new StatusEffectSet());
        active.setAttachedEnergies(new ArrayList<>());
        p.setActivePokemon(active);
        PokemonCard wartortle = pokemon("bw10-15", "Wartortle");
        wartortle.setStage(CardStage.STAGE_1);
        wartortle.setEvolvesFrom("Squirtle");
        p.getDeck().add(wartortle);
        return p;
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private void applyTrainer(String cardId, String playerId, Integer targetBenchIndex,
                              List<Integer> discardIndices) {
        TrainerCard card = new TrainerCard();
        card.setId(cardId);
        card.setName(cardId);
        TrainerContext ctx = new TrainerContext(state, card, playerId, flipper,
                targetBenchIndex, discardIndices);
        registry.forTrainer(cardId).ifPresent(fx -> fx.apply(ctx));
    }

    private PokemonInPlay pokemonInPlay(String cardId, String name) {
        PokemonCard card = pokemon(cardId, name);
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
        c.setSupertype("Pokémon");
        return c;
    }

    private PokemonCard stage2(String id, String name, String evolvesFrom) {
        PokemonCard c = pokemon(id, name);
        c.setStage(CardStage.STAGE_2);
        c.setEvolvesFrom(evolvesFrom);
        return c;
    }

    private EnergyCard basicEnergy(String id, String name) {
        EnergyCard c = new EnergyCard();
        c.setId(id);
        c.setName(name);
        c.setSupertype("Energy");
        c.setSubtypes(List.of("Basic"));
        return c;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g19t");
        s.setTurn(3);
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
        ps.setHasPlayedFirstTurn(true);
        return ps;
    }
}
