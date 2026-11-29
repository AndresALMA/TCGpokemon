package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for G6 active abilities (H1): Mystical Fire (xy1-26) and Water Shuriken (xy1-41).
 */
class AbilityG6Test {

    private EffectRegistry registry;
    private GameState state;
    private CoinFlipper flipper;
    private PokemonInPlay source;

    @BeforeEach
    void setUp() {
        flipper = new CoinFlipper();
        registry = EffectRegistryFactory.build();
        state = buildState();
        source = pokemon("source");
        state.getPlayer1().setActivePokemon(source);
        state.getPlayer2().setActivePokemon(pokemon("opp-active"));
    }

    // ── Mystical Fire (xy1-26) ────────────────────────────────────────────────

    @Test
    @DisplayName("Mystical Fire — draws up to 6 when hand has fewer than 6")
    void mysticalFire_drawsToSix() {
        addCardsToHand(state.getPlayer1(), 4);
        addCardsToDeck(state.getPlayer1(), 5);

        applyAbility("xy1-26", "p1", null);

        assertEquals(6, state.getPlayer1().getHand().size());
    }

    @Test
    @DisplayName("Mystical Fire — draws nothing when hand already has 6")
    void mysticalFire_noDrawWhenHandFull() {
        addCardsToHand(state.getPlayer1(), 6);
        int deckSizeBefore = state.getPlayer1().getDeck().size();

        applyAbility("xy1-26", "p1", null);

        assertEquals(6, state.getPlayer1().getHand().size());
        assertEquals(deckSizeBefore, state.getPlayer1().getDeck().size());
    }

    @Test
    @DisplayName("Mystical Fire — draws only available cards if deck is small")
    void mysticalFire_drawsLimitedByDeck() {
        addCardsToHand(state.getPlayer1(), 3);
        addCardsToDeck(state.getPlayer1(), 2);

        applyAbility("xy1-26", "p1", null);

        assertEquals(5, state.getPlayer1().getHand().size());
        assertTrue(state.getPlayer1().getDeck().isEmpty());
    }

    @Test
    @DisplayName("Mystical Fire — does not draw cards for opponent")
    void mysticalFire_opponentHandUnchanged() {
        addCardsToHand(state.getPlayer2(), 3);
        addCardsToDeck(state.getPlayer1(), 5);
        int oppHandBefore = state.getPlayer2().getHand().size();

        applyAbility("xy1-26", "p1", null);

        assertEquals(oppHandBefore, state.getPlayer2().getHand().size());
    }

    // ── Water Shuriken (xy1-41) ───────────────────────────────────────────────

    @Test
    @DisplayName("Water Shuriken — puts 3 damage counters on opponent's active")
    void waterShuriken_damagesOpponentActive() {
        state.getPlayer1().getHand().add(waterEnergy());
        PokemonInPlay oppActive = state.getPlayer2().getActivePokemon();
        oppActive.setDamageCounters(0);

        applyAbility("xy1-41", "p1", null);

        assertEquals(3, oppActive.getDamageCounters());
    }

    @Test
    @DisplayName("Water Shuriken — puts 3 damage counters on opponent's bench slot")
    void waterShuriken_damagesOpponentBench() {
        state.getPlayer1().getHand().add(waterEnergy());
        PokemonInPlay benchTarget = pokemon("opp-bench0");
        benchTarget.setDamageCounters(1);
        state.getPlayer2().getBench().add(benchTarget);

        applyAbility("xy1-41", "p1", 0);

        assertEquals(4, benchTarget.getDamageCounters());
    }

    @Test
    @DisplayName("Water Shuriken — discards the Water Energy from hand to discard pile")
    void waterShuriken_discardsWaterEnergy() {
        Card water = waterEnergy();
        state.getPlayer1().getHand().add(water);

        applyAbility("xy1-41", "p1", null);

        assertFalse(state.getPlayer1().getHand().contains(water), "Water Energy removed from hand");
        assertTrue(state.getPlayer1().getDiscardPile().contains(water), "Water Energy in discard pile");
    }

    @Test
    @DisplayName("Water Shuriken — throws when no Water Energy in hand")
    void waterShuriken_noWaterInHand_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> applyAbility("xy1-41", "p1", null));
    }

    @Test
    @DisplayName("Water Shuriken — own Pokémon are unaffected")
    void waterShuriken_ownPokemonUnaffected() {
        state.getPlayer1().getHand().add(waterEnergy());
        int ownCounters = source.getDamageCounters();

        applyAbility("xy1-41", "p1", null);

        assertEquals(ownCounters, source.getDamageCounters());
    }

    // ── canUse / once-per-turn gate ───────────────────────────────────────────

    @Test
    @DisplayName("canUse — returns false when abilityUsedThisTurn is set")
    void canUse_returnsFalseWhenAlreadyUsed() {
        source.setAbilityUsedThisTurn(true);

        var strategy = registry.forAbility("xy1-26");
        assertTrue(strategy.isPresent());
        assertFalse(strategy.get().canUse(state, source));
    }

    @Test
    @DisplayName("canUse — returns true when abilityUsedThisTurn is false")
    void canUse_returnsTrueWhenNotYetUsed() {
        source.setAbilityUsedThisTurn(false);

        var strategy = registry.forAbility("xy1-26");
        assertTrue(strategy.isPresent());
        assertTrue(strategy.get().canUse(state, source));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void applyAbility(String cardId, String playerId, Integer targetBenchIndex) {
        AbilityContext ctx = new AbilityContext(state, playerId, source, targetBenchIndex, null, flipper, e -> {});
        registry.forAbility(cardId).ifPresent(s -> s.apply(ctx));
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

    private Card waterEnergy() {
        EnergyCard e = new EnergyCard();
        e.setId("en-water");
        e.setName("Water Energy");
        e.setSupertype("Energy");
        return e;
    }

    private void addCardsToHand(GameState.PlayerState player, int n) {
        for (int i = 0; i < n; i++) {
            EnergyCard c = new EnergyCard();
            c.setId("hand-" + i);
            c.setName("Card " + i);
            c.setSupertype("Energy");
            player.getHand().add(c);
        }
    }

    private void addCardsToDeck(GameState.PlayerState player, int n) {
        for (int i = 0; i < n; i++) {
            EnergyCard c = new EnergyCard();
            c.setId("deck-" + i);
            c.setName("Deck Card " + i);
            c.setSupertype("Energy");
            player.getDeck().add(c);
        }
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g6t");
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
