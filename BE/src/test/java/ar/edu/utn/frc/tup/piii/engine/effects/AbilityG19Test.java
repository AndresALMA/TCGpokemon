package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Batch 12 Cluster D ability contract tests: Deluge (bw10-16), Fairy Transfer (xy1-93),
 * Plasma Transfer (bw10-74) and Sinister Hand (bw10-104).
 */
class AbilityG19Test {

    private EffectRegistry registry;
    private GameState state;
    private CoinFlipper flipper;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        flipper = new CoinFlipper();
        state = buildState();
    }

    // ── Deluge (bw10-16) ───────────────────────────────────────────────────────

    @Test
    @DisplayName("Deluge (bw10-16) — attaches a Water Energy from hand to the chosen Pokémon")
    void deluge_attachesWaterFromHand() {
        EnergyCard water = energy("w1", "Water Energy");
        state.getPlayer1().getHand().add(water);
        PokemonInPlay bench0 = pokemonInPlay("b0", "Benched");
        state.getPlayer1().getBench().add(bench0);

        applyAbility("bw10-16", "p1", 0, null);

        assertTrue(bench0.getAttachedEnergies().contains(water));
        assertTrue(state.getPlayer1().getHand().isEmpty());
    }

    @Test
    @DisplayName("Deluge (bw10-16) — usable repeatedly: canUse true even after abilityUsedThisTurn")
    void deluge_repeatable() {
        PokemonInPlay blastoise = pokemonInPlay("bw10-16", "Blastoise");
        blastoise.setAbilityUsedThisTurn(true);
        assertTrue(registry.forAbility("bw10-16").orElseThrow().canUse(state, blastoise));
    }

    @Test
    @DisplayName("Deluge (bw10-16) — no Water Energy in hand: throws")
    void deluge_noWaterInHand_throws() {
        state.getPlayer1().getHand().add(energy("f1", "Fire Energy"));
        assertThrows(RuleViolationException.class,
                () -> applyAbility("bw10-16", "p1", null, null));
    }

    // ── Fairy Transfer (xy1-93) / Plasma Transfer (bw10-74) ───────────────────

    @Test
    @DisplayName("Fairy Transfer (xy1-93) — moves a Fairy Energy from active to bench target")
    void fairyTransfer_movesFairyEnergy() {
        EnergyCard fairy = energy("fa1", "Fairy Energy");
        state.getPlayer1().getActivePokemon().getAttachedEnergies().add(fairy);
        PokemonInPlay bench0 = pokemonInPlay("b0", "Benched");
        state.getPlayer1().getBench().add(bench0);

        applyAbility("xy1-93", "p1", -1, 0);

        assertTrue(bench0.getAttachedEnergies().contains(fairy));
        assertTrue(state.getPlayer1().getActivePokemon().getAttachedEnergies().isEmpty());
    }

    @Test
    @DisplayName("Fairy Transfer (xy1-93) — non-Fairy energies are not moved")
    void fairyTransfer_ignoresOtherEnergies() {
        state.getPlayer1().getActivePokemon().getAttachedEnergies().add(energy("w1", "Water Energy"));
        state.getPlayer1().getBench().add(pokemonInPlay("b0", "Benched"));

        assertThrows(RuleViolationException.class,
                () -> applyAbility("xy1-93", "p1", -1, 0));
    }

    @Test
    @DisplayName("Plasma Transfer (bw10-74) — moves a Plasma Energy between benched Pokémon")
    void plasmaTransfer_movesPlasmaEnergy() {
        EnergyCard plasma = energy("pl1", "Plasma Energy");
        PokemonInPlay bench0 = pokemonInPlay("b0", "From");
        bench0.getAttachedEnergies().add(plasma);
        PokemonInPlay bench1 = pokemonInPlay("b1", "To");
        state.getPlayer1().getBench().add(bench0);
        state.getPlayer1().getBench().add(bench1);

        applyAbility("bw10-74", "p1", 0, 1);

        assertTrue(bench1.getAttachedEnergies().contains(plasma));
        assertTrue(bench0.getAttachedEnergies().isEmpty());
    }

    @Test
    @DisplayName("Energy transfer — same source and target: throws")
    void energyTransfer_sameTarget_throws() {
        state.getPlayer1().getActivePokemon().getAttachedEnergies()
                .add(energy("fa1", "Fairy Energy"));
        assertThrows(RuleViolationException.class,
                () -> applyAbility("xy1-93", "p1", -1, -1));
    }

    // ── Sinister Hand (bw10-104) ───────────────────────────────────────────────

    @Test
    @DisplayName("Sinister Hand (bw10-104) — moves 1 damage counter between opponent's Pokémon")
    void sinisterHand_movesCounter() {
        state.getPlayer2().getActivePokemon().setDamageCounters(3);
        PokemonInPlay oppBench = pokemonInPlay("ob0", "OppBench");
        state.getPlayer2().getBench().add(oppBench);

        applyAbility("bw10-104", "p1", -1, 0);

        assertEquals(2, state.getPlayer2().getActivePokemon().getDamageCounters());
        assertEquals(1, oppBench.getDamageCounters());
    }

    @Test
    @DisplayName("Sinister Hand (bw10-104) — source without counters: throws")
    void sinisterHand_noCounters_throws() {
        state.getPlayer2().getBench().add(pokemonInPlay("ob0", "OppBench"));
        assertThrows(RuleViolationException.class,
                () -> applyAbility("bw10-104", "p1", -1, 0));
    }

    @Test
    @DisplayName("Sinister Hand (bw10-104) — repeatable: canUse true after abilityUsedThisTurn")
    void sinisterHand_repeatable() {
        PokemonInPlay dusknoir = pokemonInPlay("bw10-104", "Dusknoir");
        dusknoir.setAbilityUsedThisTurn(true);
        assertTrue(registry.forAbility("bw10-104").orElseThrow().canUse(state, dusknoir));
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private void applyAbility(String cardId, String playerId, Integer target, Integer secondTarget) {
        PokemonInPlay source = pokemonInPlay(cardId, cardId);
        AbilityContext ctx = new AbilityContext(state, playerId, source, target, secondTarget,
                flipper, event -> { });
        registry.forAbility(cardId).orElseThrow().apply(ctx);
    }

    private PokemonInPlay pokemonInPlay(String cardId, String name) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName(name);
        card.setHp(100);
        card.setSupertype("Pokémon");
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setStatusConditions(new StatusEffectSet());
        return pip;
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
        s.setGameId("a19t");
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
        ps.setActivePokemon(pokemonInPlay("active-" + id, "Active"));
        return ps;
    }
}
