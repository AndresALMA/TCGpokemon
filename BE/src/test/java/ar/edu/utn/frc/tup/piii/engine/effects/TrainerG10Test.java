package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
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
 * Unit tests for G10 trainer effects: Professor Juniper (bw10-84) and Pokémon Catcher (bw10-83).
 */
class TrainerG10Test {

    private EffectRegistry registry;
    private GameState state;
    private CoinFlipper flipper;

    @BeforeEach
    void setUp() {
        flipper = new CoinFlipper();
        registry = EffectRegistryFactory.build();
        state = buildState();
    }

    // ── Professor Juniper (bw10-84) ───────────────────────────────────────────

    @Test
    @DisplayName("Juniper — discards hand and draws 7 cards")
    void juniper_discardsHandDraws7() {
        GameState.PlayerState p1 = state.getPlayer1();
        addCards(p1.getHand(), "h1", "h2", "h3");
        addCards(p1.getDeck(), "d1", "d2", "d3", "d4", "d5", "d6", "d7", "d8");

        applyTrainer("bw10-84", "p1", null);

        assertEquals(7, p1.getHand().size(), "drew 7 cards");
        assertEquals(1, p1.getDeck().size(), "1 card remains in deck");
        assertEquals(3, p1.getDiscardPile().size(), "old hand in discard");
        assertFalse(p1.getHand().stream().anyMatch(c -> List.of("h1", "h2", "h3").contains(c.getId())),
                "old hand cards not in hand");
    }

    @Test
    @DisplayName("Juniper — draws fewer than 7 if deck is small")
    void juniper_smallDeck_drawsAll() {
        GameState.PlayerState p1 = state.getPlayer1();
        addCards(p1.getHand(), "h1");
        addCards(p1.getDeck(), "d1", "d2");

        applyTrainer("bw10-84", "p1", null);

        assertEquals(2, p1.getHand().size());
        assertEquals(0, p1.getDeck().size());
        assertEquals(1, p1.getDiscardPile().size());
    }

    @Test
    @DisplayName("Juniper — empty hand still draws 7 from deck")
    void juniper_emptyHand_draws7() {
        GameState.PlayerState p1 = state.getPlayer1();
        addCards(p1.getDeck(), "d1", "d2", "d3", "d4", "d5", "d6", "d7");

        applyTrainer("bw10-84", "p1", null);

        assertEquals(7, p1.getHand().size());
        assertTrue(p1.getDiscardPile().isEmpty());
    }

    @Test
    @DisplayName("Juniper — opponent's hand and deck are unaffected")
    void juniper_opponentUnaffected() {
        GameState.PlayerState p1 = state.getPlayer1();
        GameState.PlayerState p2 = state.getPlayer2();
        addCards(p1.getDeck(), "d1", "d2", "d3", "d4", "d5", "d6", "d7");
        addCards(p2.getHand(), "oh1", "oh2");
        addCards(p2.getDeck(), "od1");

        applyTrainer("bw10-84", "p1", null);

        assertEquals(2, p2.getHand().size(), "opponent hand unchanged");
        assertEquals(1, p2.getDeck().size(), "opponent deck unchanged");
    }

    // ── Pokémon Catcher (bw10-83) ─────────────────────────────────────────────

    @Test
    @DisplayName("Pokémon Catcher — unconditionally switches opponent's active with chosen bench Pokémon (no coin flip)")
    void pokemonCatcher_gustsOpponent_unconditionally() {
        long seedBefore = state.getRngSeed();
        PokemonInPlay oppActive = pokemon("opp-active");
        PokemonInPlay oppBench  = pokemon("opp-bench0");
        state.getPlayer2().setActivePokemon(oppActive);
        state.getPlayer2().getBench().add(oppBench);

        applyTrainer("bw10-83", "p1", 0);

        assertSame(oppBench, state.getPlayer2().getActivePokemon(), "bench[0] is now active");
        assertTrue(state.getPlayer2().getBench().contains(oppActive), "old active now on bench");
        assertEquals(seedBefore, (long) state.getRngSeed(), "no coin flip — printedText has no randomness, unlike the xy1-149 reprint");
    }

    @Test
    @DisplayName("Pokémon Catcher — current player's board is unaffected")
    void pokemonCatcher_currentPlayerUnaffected() {
        PokemonInPlay ownActive = pokemon("own-active");
        state.getPlayer1().setActivePokemon(ownActive);
        state.getPlayer2().setActivePokemon(pokemon("opp-active"));
        state.getPlayer2().getBench().add(pokemon("opp-bench0"));

        applyTrainer("bw10-83", "p1", 0);

        assertSame(ownActive, state.getPlayer1().getActivePokemon());
    }

    // ── Bicycle (bw10-99) ─────────────────────────────────────────────────────

    @Test
    @DisplayName("Bicycle — hand has 2 cards: draws 2 to reach 4")
    void bicycle_hand2_draws2() {
        GameState.PlayerState p1 = state.getPlayer1();
        addCards(p1.getHand(), "h1", "h2");
        addCards(p1.getDeck(), "d1", "d2", "d3", "d4");

        applyTrainer("bw10-99", "p1", null);

        assertEquals(4, p1.getHand().size());
        assertEquals(2, p1.getDeck().size());
    }

    @Test
    @DisplayName("Bicycle — hand has 3 cards: draws 1 to reach 4")
    void bicycle_hand3_draws1() {
        GameState.PlayerState p1 = state.getPlayer1();
        addCards(p1.getHand(), "h1", "h2", "h3");
        addCards(p1.getDeck(), "d1", "d2");

        applyTrainer("bw10-99", "p1", null);

        assertEquals(4, p1.getHand().size());
        assertEquals(1, p1.getDeck().size());
    }

    @Test
    @DisplayName("Bicycle — hand has 4 cards: no draw")
    void bicycle_hand4_noEffect() {
        GameState.PlayerState p1 = state.getPlayer1();
        addCards(p1.getHand(), "h1", "h2", "h3", "h4");
        addCards(p1.getDeck(), "d1", "d2");

        applyTrainer("bw10-99", "p1", null);

        assertEquals(4, p1.getHand().size());
        assertEquals(2, p1.getDeck().size());
    }

    @Test
    @DisplayName("Bicycle — hand has 5 cards: no draw")
    void bicycle_hand5_noEffect() {
        GameState.PlayerState p1 = state.getPlayer1();
        addCards(p1.getHand(), "h1", "h2", "h3", "h4", "h5");
        addCards(p1.getDeck(), "d1");

        applyTrainer("bw10-99", "p1", null);

        assertEquals(5, p1.getHand().size());
    }

    @Test
    @DisplayName("Bicycle — deck has fewer cards than needed: draws all available")
    void bicycle_deckTooSmall_drawsAll() {
        GameState.PlayerState p1 = state.getPlayer1();
        addCards(p1.getHand(), "h1");
        addCards(p1.getDeck(), "d1");

        applyTrainer("bw10-99", "p1", null);

        assertEquals(2, p1.getHand().size());
        assertEquals(0, p1.getDeck().size());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void applyTrainer(String cardId, String playerId, Integer targetBenchIndex) {
        TrainerCard card = new TrainerCard();
        card.setId(cardId);
        card.setName(cardId);
        TrainerContext ctx = new TrainerContext(state, card, playerId, flipper, targetBenchIndex);
        registry.forTrainer(cardId).ifPresent(fx -> fx.apply(ctx));
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g10t");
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

    private PokemonInPlay pokemon(String id) {
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName(id);
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private void addCards(List<ar.edu.utn.frc.tup.piii.models.Card> list, String... ids) {
        for (String id : ids) {
            PokemonCard c = new PokemonCard();
            c.setId(id);
            c.setName(id);
            list.add(c);
        }
    }

}
