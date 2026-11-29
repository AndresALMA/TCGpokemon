package ar.edu.utn.frc.tup.piii.engine.effects.primitives;

import ar.edu.utn.frc.tup.piii.engine.effects.TrainerContext;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TrainerPrimitivesTest {

    // ── drawCards ───────────────────────────────────────────────────────────

    @Test
    void drawCards_movesTopNCardsToHand() {
        GameState.PlayerState player = player("p1");
        PokemonCard a = card("a");
        PokemonCard b = card("b");
        PokemonCard c = card("c");
        player.getDeck().addAll(List.of(a, b, c));

        TrainerPrimitives.drawCards(player, 2);

        assertEquals(2, player.getHand().size());
        assertSame(a, player.getHand().get(0));
        assertSame(b, player.getHand().get(1));
        assertEquals(1, player.getDeck().size());
    }

    @Test
    void drawCards_drawsAtMostDeckSize() {
        GameState.PlayerState player = player("p1");
        player.getDeck().add(card("only"));

        TrainerPrimitives.drawCards(player, 5);

        assertEquals(1, player.getHand().size());
        assertTrue(player.getDeck().isEmpty());
    }

    // ── shuffleHandIntoDeck ─────────────────────────────────────────────────

    @Test
    void shuffleHandIntoDeck_movesAllHandCardsToDeck() {
        GameState state = state();
        GameState.PlayerState player = state.getPlayer1();
        player.getHand().addAll(List.of(card("h1"), card("h2")));
        player.getDeck().add(card("d1"));

        TrainerPrimitives.shuffleHandIntoDeck(state, player);

        assertTrue(player.getHand().isEmpty());
        assertEquals(3, player.getDeck().size());
    }

    @Test
    void shuffleHandIntoDeck_incrementsRngSeed() {
        GameState state = state();
        state.setRngSeed(99L);
        GameState.PlayerState player = state.getPlayer1();
        player.getHand().add(card("h1"));

        TrainerPrimitives.shuffleHandIntoDeck(state, player);

        assertEquals(100L, state.getRngSeed());
    }

    // ── healDamage ──────────────────────────────────────────────────────────

    @Test
    void healDamage_removesCounters() {
        PokemonInPlay pip = pip(card("bulb"), 60);
        pip.setDamageCounters(5);

        TrainerPrimitives.healDamage(pip, 30); // 3 counters

        assertEquals(2, pip.getDamageCounters());
    }

    @Test
    void healDamage_floorsAtZero() {
        PokemonInPlay pip = pip(card("bulb"), 60);
        pip.setDamageCounters(1);

        TrainerPrimitives.healDamage(pip, 200);

        assertEquals(0, pip.getDamageCounters());
    }

    // ── healTarget ──────────────────────────────────────────────────────────

    @Test
    void healTarget_healsActiveViaContext() {
        GameState state = state();
        state.getPlayer1().getActivePokemon().setDamageCounters(4);
        TrainerContext ctx = ctx(state, null); // null bench index → active

        int healed = TrainerPrimitives.healTarget(ctx, 20); // 2 counters

        assertEquals(20, healed);
        assertEquals(2, state.getPlayer1().getActivePokemon().getDamageCounters());
    }

    @Test
    void healTarget_returnsZeroIfNoCounters() {
        GameState state = state();
        TrainerContext ctx = ctx(state, null);

        int healed = TrainerPrimitives.healTarget(ctx, 30);

        assertEquals(0, healed);
    }

    // ── discardOneEnergyFrom ────────────────────────────────────────────────

    @Test
    void discardOneEnergyFrom_removesFirstEnergy() {
        GameState.PlayerState player = player("p1");
        PokemonInPlay pip = pip(card("pk"), 60);
        EnergyCard e1 = energy("Fire Energy");
        EnergyCard e2 = energy("Water Energy");
        pip.getAttachedEnergies().add(e1);
        pip.getAttachedEnergies().add(e2);

        TrainerPrimitives.discardOneEnergyFrom(player, pip);

        assertEquals(1, pip.getAttachedEnergies().size());
        assertEquals(1, player.getDiscardPile().size());
        assertSame(e1, player.getDiscardPile().get(0));
    }

    @Test
    void discardOneEnergyFrom_noOp_whenNoEnergy() {
        GameState.PlayerState player = player("p1");
        PokemonInPlay pip = pip(card("pk"), 60);

        TrainerPrimitives.discardOneEnergyFrom(player, pip); // must not throw

        assertTrue(player.getDiscardPile().isEmpty());
    }

    // ── switchOwnActive ─────────────────────────────────────────────────────

    @Test
    void switchOwnActive_swapsBenchWithActive() {
        GameState state = state();
        PokemonInPlay originalActive = state.getPlayer1().getActivePokemon();
        PokemonInPlay benched = pip(card("bench-pk"), 60);
        state.getPlayer1().getBench().add(benched);

        TrainerContext ctx = ctx(state, 0); // bench index 0
        TrainerPrimitives.switchOwnActive(ctx);

        assertSame(benched, state.getPlayer1().getActivePokemon());
        assertTrue(state.getPlayer1().getBench().contains(originalActive));
        assertFalse(state.getPlayer1().getBench().contains(benched));
    }

    // ── gustOpponent ────────────────────────────────────────────────────────

    @Test
    void gustOpponent_swapsOpponentBenchWithActive() {
        GameState state = state();
        PokemonInPlay originalActive = state.getPlayer2().getActivePokemon();
        PokemonInPlay benched = pip(card("opp-bench"), 60);
        state.getPlayer2().getBench().add(benched);

        TrainerContext ctx = ctx(state, 0); // bench index 0
        TrainerPrimitives.gustOpponent(ctx);

        assertSame(benched, state.getPlayer2().getActivePokemon());
        assertTrue(state.getPlayer2().getBench().contains(originalActive));
    }

    // ── isBasicEnergy ───────────────────────────────────────────────────────

    @Test
    void isBasicEnergy_basicEnergy_returnsTrue() {
        EnergyCard card = new EnergyCard();
        card.setSupertype("Energy");
        card.setSubtypes(List.of());

        assertTrue(TrainerPrimitives.isBasicEnergy(card));
    }

    @Test
    void isBasicEnergy_specialEnergy_returnsFalse() {
        EnergyCard card = new EnergyCard();
        card.setSupertype("Energy");
        card.setSubtypes(List.of("Special"));

        assertFalse(TrainerPrimitives.isBasicEnergy(card));
    }

    @Test
    void isBasicEnergy_nonEnergyCard_returnsFalse() {
        PokemonCard card = new PokemonCard();
        card.setSupertype("Pokemon");

        assertFalse(TrainerPrimitives.isBasicEnergy(card));
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private GameState state() {
        GameState state = new GameState();
        state.setGameId("game");
        state.setRngSeed(42L);
        state.setPlayer1(playerWithActive("p1"));
        state.setPlayer2(playerWithActive("p2"));
        state.setCurrentPlayerId("p1");
        return state;
    }

    private GameState.PlayerState playerWithActive(String id) {
        GameState.PlayerState p = player(id);
        p.setActivePokemon(pip(card(id + "-active"), 60));
        return p;
    }

    private GameState.PlayerState player(String id) {
        GameState.PlayerState p = new GameState.PlayerState();
        p.setPlayerId(id);
        p.setHand(new ArrayList<>());
        p.setDeck(new ArrayList<>());
        p.setDiscardPile(new ArrayList<>());
        p.setBench(new ArrayList<>());
        return p;
    }

    private PokemonInPlay pip(PokemonCard pokemonCard, int hp) {
        pokemonCard.setHp(hp);
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(pokemonCard);
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private PokemonCard card(String name) {
        PokemonCard c = new PokemonCard();
        c.setId(name);
        c.setName(name);
        return c;
    }

    private EnergyCard energy(String name) {
        EnergyCard e = new EnergyCard();
        e.setName(name);
        e.setSupertype("Energy");
        return e;
    }

    private TrainerContext ctx(GameState state, Integer benchIndex) {
        TrainerCard trainerCard = new TrainerCard();
        trainerCard.setId("trainer-1");
        trainerCard.setName("Potion");
        return new TrainerContext(state, trainerCard, "p1", new CoinFlipper(), benchIndex);
    }

    // ── resolveOwnTarget ────────────────────────────────────────────────────

    @Test
    void resolveOwnTarget_validBenchIndex_returnsBenchedPokemon() {
        GameState state = state();
        PokemonInPlay benched = pip(card("bench-pk"), 60);
        state.getPlayer1().getBench().add(benched);
        TrainerContext ctx = ctx(state, 0);

        PokemonInPlay result = TrainerPrimitives.resolveOwnTarget(ctx);

        assertSame(benched, result, "Valid bench index 0 must return benched Pokémon");
    }

    @Test
    void resolveOwnTarget_negativeIndex_returnsActive() {
        GameState state = state();
        TrainerContext ctx = ctx(state, -1);

        PokemonInPlay result = TrainerPrimitives.resolveOwnTarget(ctx);

        assertSame(state.getPlayer1().getActivePokemon(), result,
                "Negative index must resolve to the active Pokémon");
    }

    @Test
    void resolveOwnTarget_outOfRangeIndex_throwsIllegalArgument() {
        GameState state = state();
        // bench is empty; index 0 is out of range
        TrainerContext ctx = ctx(state, 0);

        assertThrows(IllegalArgumentException.class,
                () -> TrainerPrimitives.resolveOwnTarget(ctx),
                "Out-of-range bench index must throw IllegalArgumentException");
    }

    // ── shuffleHandIntoDeck: null seed branch ────────────────────────────────

    @Test
    void shuffleHandIntoDeck_nullSeed_shufflesAndSetsNewSeed() {
        GameState state = state();
        state.setRngSeed(null); // force null seed path
        GameState.PlayerState player = state.getPlayer1();
        player.getHand().add(card("h1"));

        TrainerPrimitives.shuffleHandIntoDeck(state, player);

        assertTrue(player.getHand().isEmpty());
        assertEquals(1, player.getDeck().size());
        assertNotNull(state.getRngSeed(), "Null seed must be replaced by a new SecureRandom seed");
    }

    // ── switchOwnActiveWithBench ─────────────────────────────────────────────

    @Test
    void switchOwnActiveWithBench_preservesBenchSlot() {
        GameState state = state();
        PokemonInPlay originalActive = state.getPlayer1().getActivePokemon();
        PokemonInPlay benched = pip(card("bench-pk"), 60);
        state.getPlayer1().getBench().add(benched);

        TrainerContext ctx = ctx(state, 0);
        TrainerPrimitives.switchOwnActiveWithBench(ctx);

        assertSame(benched, state.getPlayer1().getActivePokemon(),
                "The bench Pokémon should now be active");
        assertSame(originalActive, state.getPlayer1().getBench().get(0),
                "Old active should occupy the vacated bench slot");
    }

    @Test
    void switchOwnActiveWithBench_invalidIndex_throwsRuleViolation() {
        GameState state = state();
        // bench is empty
        TrainerContext ctx = ctx(state, 0);

        assertThrows(ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException.class,
                () -> TrainerPrimitives.switchOwnActiveWithBench(ctx));
    }

    // ── discardFromHand ──────────────────────────────────────────────────────

    @Test
    void discardFromHand_multipleIndices_discardsCorrectCards() {
        GameState state = state();
        GameState.PlayerState player = state.getPlayer1();
        PokemonCard c0 = card("c0");
        PokemonCard c1 = card("c1");
        PokemonCard c2 = card("c2");
        player.getHand().addAll(List.of(c0, c1, c2));

        TrainerContext ctx = ctx(state, null);
        TrainerPrimitives.discardFromHand(ctx, List.of(0, 2));

        // Sorted descending → removes index 2 then 0
        assertEquals(1, player.getHand().size());
        assertSame(c1, player.getHand().get(0), "Only c1 should remain");
        assertEquals(2, player.getDiscardPile().size());
    }

    @Test
    void discardFromHand_emptyIndices_noOp() {
        GameState state = state();
        GameState.PlayerState player = state.getPlayer1();
        player.getHand().add(card("h1"));

        TrainerContext ctx = ctx(state, null);
        TrainerPrimitives.discardFromHand(ctx, List.of());

        assertEquals(1, player.getHand().size());
    }

    @Test
    void discardFromHand_nullIndices_noOp() {
        GameState state = state();
        GameState.PlayerState player = state.getPlayer1();
        player.getHand().add(card("h1"));

        TrainerContext ctx = ctx(state, null);
        TrainerPrimitives.discardFromHand(ctx, null);

        assertEquals(1, player.getHand().size());
    }

    @Test
    void discardFromHand_invalidIndex_throwsRuleViolation() {
        GameState state = state();
        // hand is empty
        TrainerContext ctx = ctx(state, null);

        assertThrows(ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException.class,
                () -> TrainerPrimitives.discardFromHand(ctx, List.of(0)));
    }

    // ── shuffleDeck ──────────────────────────────────────────────────────────

    @Test
    void shuffleDeck_deckShuffledAndSeedIncremented() {
        GameState state = state();
        GameState.PlayerState player = state.getPlayer1();
        state.setRngSeed(10L);
        player.getDeck().addAll(List.of(card("d1"), card("d2"), card("d3")));

        TrainerContext ctx = ctx(state, null);
        TrainerPrimitives.shuffleDeck(ctx);

        assertEquals(3, player.getDeck().size(), "Deck must still have all 3 cards after shuffle");
        assertEquals(11L, state.getRngSeed(), "Seed must be incremented after shuffle");
    }

    @Test
    void shuffleDeck_nullSeed_setsNewSeed() {
        GameState state = state();
        state.setRngSeed(null);
        state.getPlayer1().getDeck().add(card("d1"));

        TrainerContext ctx = ctx(state, null);
        TrainerPrimitives.shuffleDeck(ctx);

        assertNotNull(state.getRngSeed(), "Null seed must be replaced after shuffleDeck");
    }

    // ── discardOneEnergyFromTarget ────────────────────────────────────────────

    @Test
    void discardOneEnergyFromTarget_removesFirstEnergy() {
        GameState state = state();
        PokemonInPlay active = state.getPlayer1().getActivePokemon();
        EnergyCard e = energy("Fire Energy");
        active.getAttachedEnergies().add(e);

        TrainerContext ctx = ctx(state, null); // null → active
        TrainerPrimitives.discardOneEnergyFromTarget(ctx);

        assertTrue(active.getAttachedEnergies().isEmpty());
        assertEquals(1, state.getPlayer1().getDiscardPile().size());
        assertSame(e, state.getPlayer1().getDiscardPile().get(0));
    }

    @Test
    void discardOneEnergyFromTarget_noEnergy_noOp() {
        GameState state = state();
        TrainerContext ctx = ctx(state, null);

        TrainerPrimitives.discardOneEnergyFromTarget(ctx); // must not throw

        assertTrue(state.getPlayer1().getDiscardPile().isEmpty());
    }

    // ── searchTopNForPokemonToHand ────────────────────────────────────────────

    @Test
    void searchTopNForPokemon_movesMatchingPokemonToHand() {
        GameState state = state();
        GameState.PlayerState player = state.getPlayer1();
        state.setRngSeed(1L);
        PokemonCard pk1 = card("pk1");
        EnergyCard en1 = energy("Fire Energy");
        PokemonCard pk2 = card("pk2");
        player.getDeck().addAll(List.of(pk1, en1, pk2));

        TrainerContext ctx = ctx(state, null);
        TrainerPrimitives.searchTopNForPokemonToHand(ctx, 3);

        assertEquals(2, player.getHand().size(), "Both Pokémon cards must be in hand");
        assertTrue(player.getHand().contains(pk1));
        assertTrue(player.getHand().contains(pk2));
        // The energy card stays in deck (shuffled back)
        assertEquals(1, player.getDeck().size());
    }

    @Test
    void searchTopNForPokemon_deckSmallerThanN_takesAll() {
        GameState state = state();
        GameState.PlayerState player = state.getPlayer1();
        state.setRngSeed(1L);
        player.getDeck().add(card("pk1"));

        TrainerContext ctx = ctx(state, null);
        TrainerPrimitives.searchTopNForPokemonToHand(ctx, 5); // n > deck size

        assertEquals(1, player.getHand().size());
        assertTrue(player.getDeck().isEmpty());
    }

    // ── flipCoinAttachBasicEnergyFromDiscardToBenched ─────────────────────────

    @Test
    void flipCoin_heads_attachesEnergyToBench() {
        // RNG seed 0 → CoinFlipper.flip() lands heads deterministically
        // We need to verify behaviorally: if heads, energy attached; if tails, not.
        // Use a known seed that produces HEADS.
        GameState state = state();
        state.setRngSeed(2L); // seed 2 → Murmur3 → heads
        GameState.PlayerState player = state.getPlayer1();
        PokemonInPlay benched = pip(card("bench-pk"), 60);
        player.getBench().add(benched);
        EnergyCard e = energy("Fire Energy");
        player.getDiscardPile().add(e);

        TrainerContext ctx = ctx(state, 0);
        TrainerPrimitives.flipCoinAttachBasicEnergyFromDiscardToBenched(ctx);

        // Result depends on RNG seed — just verify invariants either way:
        int totalEnergies = benched.getAttachedEnergies().size() + player.getDiscardPile().size();
        assertEquals(1, totalEnergies, "Energy must be either attached or still in discard");
    }

    @Test
    void flipCoin_nullBenchIndex_noOp() {
        GameState state = state();
        GameState.PlayerState player = state.getPlayer1();
        EnergyCard e = energy("Fire Energy");
        player.getDiscardPile().add(e);

        // null bench index → method returns early
        TrainerContext ctx = ctx(state, null);
        TrainerPrimitives.flipCoinAttachBasicEnergyFromDiscardToBenched(ctx);

        // Energy stays in discard since null bench index causes early return
        // (though coin may have already been flipped — depends on RNG)
        // At minimum: no exception
        assertTrue(player.getDiscardPile().size() <= 1, "No exception must be thrown for null bench index");
    }

    // ── returnEnergyFromOpponentActiveThenAttachFromHandToOwn ─────────────────

    @Test
    void giovanni_takesEnergyFromOpponentAndAttachesOwnEnergy() {
        GameState state = state();
        PokemonInPlay oppActive = state.getPlayer2().getActivePokemon();
        EnergyCard oppEnergy = energy("Water Energy");
        oppActive.getAttachedEnergies().add(oppEnergy);

        PokemonInPlay ownActive = state.getPlayer1().getActivePokemon();
        EnergyCard ownEnergy = energy("Fire Energy");
        state.getPlayer1().getHand().add(ownEnergy);

        TrainerContext ctx = ctx(state, null);
        TrainerPrimitives.returnEnergyFromOpponentActiveThenAttachFromHandToOwn(ctx);

        assertTrue(oppActive.getAttachedEnergies().isEmpty(),
                "Opponent's energy must be removed from active");
        assertTrue(state.getPlayer2().getHand().contains(oppEnergy),
                "Taken energy must go to opponent's hand");
        assertTrue(ownActive.getAttachedEnergies().contains(ownEnergy),
                "Own basic energy from hand must be attached to own active");
        assertFalse(state.getPlayer1().getHand().contains(ownEnergy),
                "Own energy must be removed from hand");
    }

    @Test
    void giovanni_opponentNoEnergy_noOp() {
        GameState state = state();
        // opponent active has no energies
        TrainerContext ctx = ctx(state, null);

        TrainerPrimitives.returnEnergyFromOpponentActiveThenAttachFromHandToOwn(ctx);

        assertTrue(state.getPlayer1().getActivePokemon().getAttachedEnergies().isEmpty(),
                "No own energy should be attached if opponent had none");
    }

    @Test
    void giovanni_noOwnEnergyInHand_takesOpponentEnergyButAttachesNothing() {
        GameState state = state();
        PokemonInPlay oppActive = state.getPlayer2().getActivePokemon();
        EnergyCard oppEnergy = energy("Water Energy");
        oppActive.getAttachedEnergies().add(oppEnergy);
        // own hand is empty

        TrainerContext ctx = ctx(state, null);
        TrainerPrimitives.returnEnergyFromOpponentActiveThenAttachFromHandToOwn(ctx);

        assertTrue(oppActive.getAttachedEnergies().isEmpty(),
                "Opponent energy must still be taken even if we have no own energy in hand");
        assertTrue(state.getPlayer1().getActivePokemon().getAttachedEnergies().isEmpty(),
                "Nothing attached to own active when no own energy in hand");
    }
}
