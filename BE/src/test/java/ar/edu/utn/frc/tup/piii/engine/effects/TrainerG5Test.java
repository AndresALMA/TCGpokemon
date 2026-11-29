package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for G5 trainer effects: Switch (T3), Lysandre (T4), Pokémon Catcher (T4).
 */
class TrainerG5Test {

    private EffectRegistry registry;
    private GameState state;
    private CoinFlipper flipper;

    @BeforeEach
    void setUp() {
        flipper = new CoinFlipper();
        registry = EffectRegistryFactory.build();
        state = buildState();
    }

    // ── Switch (xy1-147) ─────────────────────────────────────────────────────

    @Test
    @DisplayName("Switch — bench[0] becomes new active; old active goes to bench")
    void switch_swapsActiveBench() {
        PokemonInPlay oldActive = pokemon("active");
        PokemonInPlay benchPoke = pokemon("bench0");
        state.getPlayer1().setActivePokemon(oldActive);
        state.getPlayer1().getBench().add(benchPoke);

        applyTrainer("xy1-147", "p1", 0);

        assertSame(benchPoke, state.getPlayer1().getActivePokemon(), "bench[0] is now active");
        assertTrue(state.getPlayer1().getBench().contains(oldActive), "old active is now on bench");
        assertFalse(state.getPlayer1().getBench().contains(benchPoke), "bench[0] no longer on bench");
    }

    @Test
    @DisplayName("Switch — bench size stays the same (1 out, 1 in)")
    void switch_benchSizeUnchanged() {
        state.getPlayer1().setActivePokemon(pokemon("active"));
        state.getPlayer1().getBench().add(pokemon("b0"));
        state.getPlayer1().getBench().add(pokemon("b1"));

        applyTrainer("xy1-147", "p1", 1);

        assertEquals(2, state.getPlayer1().getBench().size());
    }

    @Test
    @DisplayName("Switch — throws when no bench target provided")
    void switch_nullTarget_throws() {
        state.getPlayer1().setActivePokemon(pokemon("active"));
        state.getPlayer1().getBench().add(pokemon("b0"));

        assertThrows(IllegalArgumentException.class,
                () -> applyTrainer("xy1-147", "p1", null));
    }

    @Test
    @DisplayName("Switch — opponent is unaffected")
    void switch_opponentUnaffected() {
        PokemonInPlay oppActive = pokemon("opp-active");
        state.getPlayer1().setActivePokemon(pokemon("active"));
        state.getPlayer1().getBench().add(pokemon("b0"));
        state.getPlayer2().setActivePokemon(oppActive);

        applyTrainer("xy1-147", "p1", 0);

        assertSame(oppActive, state.getPlayer2().getActivePokemon(), "opponent active unchanged");
    }

    // ── Lysandre (xy1-148) ───────────────────────────────────────────────────

    @Test
    @DisplayName("Lysandre — opponent bench[0] becomes their new active")
    void lysandre_gustsOpponentBench() {
        PokemonInPlay oppActive  = pokemon("opp-active");
        PokemonInPlay oppBench   = pokemon("opp-bench0");
        state.getPlayer2().setActivePokemon(oppActive);
        state.getPlayer2().getBench().add(oppBench);

        applyTrainer("xy1-148", "p1", 0);

        assertSame(oppBench, state.getPlayer2().getActivePokemon(), "bench[0] is now opponent's active");
        assertTrue(state.getPlayer2().getBench().contains(oppActive), "old active now on bench");
    }

    @Test
    @DisplayName("Lysandre — current player's board is unaffected")
    void lysandre_ownBoardUnaffected() {
        PokemonInPlay ownActive = pokemon("own-active");
        state.getPlayer1().setActivePokemon(ownActive);
        state.getPlayer2().setActivePokemon(pokemon("opp-active"));
        state.getPlayer2().getBench().add(pokemon("opp-bench0"));

        applyTrainer("xy1-148", "p1", 0);

        assertSame(ownActive, state.getPlayer1().getActivePokemon(), "own active unchanged");
    }

    @Test
    @DisplayName("Lysandre — selects bench[1] when targetBenchIndex=1")
    void lysandre_selectsCorrectBenchSlot() {
        PokemonInPlay slot0 = pokemon("opp-b0");
        PokemonInPlay slot1 = pokemon("opp-b1");
        state.getPlayer2().setActivePokemon(pokemon("opp-active"));
        state.getPlayer2().getBench().add(slot0);
        state.getPlayer2().getBench().add(slot1);

        applyTrainer("xy1-148", "p1", 1);

        assertSame(slot1, state.getPlayer2().getActivePokemon());
    }

    // ── Pokémon Catcher (xy1-149) ─────────────────────────────────────────────

    @Test
    @DisplayName("Pokémon Catcher — heads: gusts opponent bench (same as Lysandre)")
    void pokemonCatcher_heads_gusts() {
        state.setRngSeed(seedProducingHeads());
        PokemonInPlay oppActive = pokemon("opp-active");
        PokemonInPlay oppBench  = pokemon("opp-bench0");
        state.getPlayer2().setActivePokemon(oppActive);
        state.getPlayer2().getBench().add(oppBench);

        applyTrainer("xy1-149", "p1", 0);

        assertSame(oppBench, state.getPlayer2().getActivePokemon(), "heads → gust succeeded");
    }

    @Test
    @DisplayName("Pokémon Catcher — tails: no effect, opponent active unchanged")
    void pokemonCatcher_tails_noEffect() {
        state.setRngSeed(seedProducingTails());
        PokemonInPlay oppActive = pokemon("opp-active");
        PokemonInPlay oppBench  = pokemon("opp-bench0");
        state.getPlayer2().setActivePokemon(oppActive);
        state.getPlayer2().getBench().add(oppBench);

        applyTrainer("xy1-149", "p1", 0);

        assertSame(oppActive, state.getPlayer2().getActivePokemon(), "tails → no gust");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void applyTrainer(String cardId, String playerId, Integer targetBenchIndex) {
        TrainerCard card = new TrainerCard();
        card.setId(cardId);
        card.setName(cardId);
        TrainerContext ctx = new TrainerContext(state, card, playerId, flipper, targetBenchIndex);
        registry.forTrainer(cardId).ifPresent(fx -> fx.apply(ctx));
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

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g5t");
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
