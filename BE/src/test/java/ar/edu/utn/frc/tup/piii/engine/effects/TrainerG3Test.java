package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for G3 trainer draw/refresh effects.
 * Verifies hand manipulation, deck draw, and shuffle semantics.
 */
class TrainerG3Test {

    private EffectRegistry registry;
    private GameState state;
    private CoinFlipper flipper;

    @BeforeEach
    void setUp() {
        flipper = new CoinFlipper();
        registry = EffectRegistryFactory.build();
        state = buildState();
    }

    // ── Professor Sycamore (xy1-122) ─────────────────────────────────────────

    @Test
    @DisplayName("Sycamore — discards hand and draws 7 cards from deck")
    void sycamore_discardsHandDraws7() {
        GameState.PlayerState p1 = state.getPlayer1();
        p1.getHand().addAll(makeCards("h1", "h2", "h3"));
        p1.getDeck().addAll(makeCards("d1", "d2", "d3", "d4", "d5", "d6", "d7", "d8"));

        applyTrainer("xy1-122", "p1");

        assertEquals(0, p1.getHand().stream().filter(c -> List.of("h1","h2","h3").contains(c.getId())).count(),
                "old hand cards no longer in hand");
        assertEquals(7, p1.getHand().size(), "drew 7 cards");
        assertEquals(1, p1.getDeck().size(), "one card remaining in deck");
        assertEquals(3, p1.getDiscardPile().size(), "old hand in discard");
    }

    @Test
    @DisplayName("Sycamore — draws fewer than 7 if deck has less")
    void sycamore_smallDeck_drawsAll() {
        GameState.PlayerState p1 = state.getPlayer1();
        p1.getHand().add(makeCard("h1"));
        p1.getDeck().addAll(makeCards("d1", "d2", "d3"));

        applyTrainer("xy1-122", "p1");

        assertEquals(3, p1.getHand().size(), "drew all 3 remaining");
        assertEquals(0, p1.getDeck().size());
        assertEquals(1, p1.getDiscardPile().size(), "old hand discarded");
    }

    // ── Shauna (xy1-127) ─────────────────────────────────────────────────────

    @Test
    @DisplayName("Shauna — shuffles hand into deck, draws 5")
    void shauna_shufflesHandDraws5() {
        GameState.PlayerState p1 = state.getPlayer1();
        p1.getHand().addAll(makeCards("h1", "h2"));
        p1.getDeck().addAll(makeCards("d1", "d2", "d3", "d4", "d5", "d6"));
        int deckSizeBefore = p1.getDeck().size() + p1.getHand().size(); // 8

        applyTrainer("xy1-127", "p1");

        assertEquals(5, p1.getHand().size(), "drew 5");
        assertEquals(deckSizeBefore - 5, p1.getDeck().size(), "3 left in deck");
        assertEquals(0, p1.getDiscardPile().size(), "nothing discarded");
    }

    @Test
    @DisplayName("Shauna — old hand cards go into deck (not discard)")
    void shauna_handGoesToDeck_notDiscard() {
        GameState.PlayerState p1 = state.getPlayer1();
        p1.getHand().addAll(makeCards("h1", "h2", "h3"));
        p1.getDeck().addAll(makeCards("d1", "d2", "d3", "d4", "d5"));

        applyTrainer("xy1-127", "p1");

        assertEquals(0, p1.getDiscardPile().size(), "no discard");
        // total cards in hand+deck = 8 (3 hand + 5 deck), drew 5, so 3 remain
        assertEquals(3, p1.getDeck().size());
    }

    // ── Red Card (xy1-124) ───────────────────────────────────────────────────

    @Test
    @DisplayName("Red Card — opponent shuffles hand into deck and draws 4")
    void redCard_opponentShufflesDraws4() {
        GameState.PlayerState p2 = state.getPlayer2();
        p2.getHand().addAll(makeCards("oh1", "oh2", "oh3"));
        p2.getDeck().addAll(makeCards("od1", "od2", "od3", "od4", "od5"));

        applyTrainer("xy1-124", "p1");

        assertEquals(4, p2.getHand().size(), "opponent drew 4");
        assertEquals(4, p2.getDeck().size(), "3 original + 3 shuffled - 4 drawn = 4");
        assertEquals(0, p2.getDiscardPile().size());
    }

    @Test
    @DisplayName("Red Card — does NOT affect the playing player's hand")
    void redCard_doesNotAffectPlayingPlayer() {
        GameState.PlayerState p1 = state.getPlayer1();
        p1.getHand().addAll(makeCards("h1", "h2"));
        state.getPlayer2().getDeck().addAll(makeCards("od1", "od2", "od3", "od4"));

        applyTrainer("xy1-124", "p1");

        assertEquals(2, p1.getHand().size(), "p1 hand unchanged");
    }

    // ── Roller Skates (xy1-125) ──────────────────────────────────────────────

    @Test
    @DisplayName("Roller Skates — heads: draws 3 cards")
    void rollerSkates_heads_draws3() {
        GameState.PlayerState p1 = state.getPlayer1();
        p1.getDeck().addAll(makeCards("d1", "d2", "d3", "d4"));
        state.setRngSeed(seedProducingHeads());

        applyTrainer("xy1-125", "p1");

        assertEquals(3, p1.getHand().size());
    }

    @Test
    @DisplayName("Roller Skates — tails: draws 0 cards")
    void rollerSkates_tails_draws0() {
        GameState.PlayerState p1 = state.getPlayer1();
        p1.getDeck().addAll(makeCards("d1", "d2", "d3"));
        state.setRngSeed(seedProducingTails());

        applyTrainer("xy1-125", "p1");

        assertEquals(0, p1.getHand().size());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void applyTrainer(String cardId, String playerId) {
        TrainerCard card = new TrainerCard();
        card.setId(cardId);
        card.setName(cardId);
        TrainerContext ctx = new TrainerContext(state, card, playerId, flipper, null);
        registry.forTrainer(cardId).ifPresent(fx -> fx.apply(ctx));
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g3");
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

    private ar.edu.utn.frc.tup.piii.models.Card makeCard(String id) {
        PokemonCard c = new PokemonCard();
        c.setId(id);
        c.setName(id);
        return c;
    }

    private List<ar.edu.utn.frc.tup.piii.models.Card> makeCards(String... ids) {
        List<ar.edu.utn.frc.tup.piii.models.Card> cards = new ArrayList<>();
        for (String id : ids) {
            cards.add(makeCard(id));
        }
        return cards;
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
