package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for G2 bench-spread effects (A6).
 * Verifies damage distribution and bench KO resolution.
 */
class EffectsG2Test {

    private EffectRegistry registry;
    private GameState state;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;
    private List<GameEvent> events;
    private CoinFlipper flipper;
    private StatusEffectManager statusMgr;
    private KnockoutResolver knockoutResolver;

    @BeforeEach
    void setUp() {
        flipper = new CoinFlipper();
        statusMgr = new StatusEffectManager(flipper);
        knockoutResolver = new KnockoutResolver(new VictoryConditionChecker());
        registry = EffectRegistryFactory.build();
        events = new ArrayList<>();
        state = buildState();
        attacker = pokemonInPlay("xy1-59", 100);
        defender = pokemonInPlay("xy1-57", 80);
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);
    }

    // ── Eerie Voice (xy1-57): 2 counters on EACH opponent Pokémon ────────────

    @Test
    @DisplayName("Eerie Voice — puts 2 counters on opponent active + each bench Pokémon")
    void eerieVoice_damagesAllOpponentPokemon() {
        PokemonInPlay bench1 = pokemonInPlay("xy1-50", 70);
        PokemonInPlay bench2 = pokemonInPlay("xy1-51", 60);
        state.getPlayer2().getBench().addAll(List.of(bench1, bench2));

        applyAfterDamage("xy1-57", "Eerie Voice", null, "p1");

        assertEquals(2, defender.getDamageCounters(), "active defender: 2 counters");
        assertEquals(2, bench1.getDamageCounters(), "bench1: 2 counters");
        assertEquals(2, bench2.getDamageCounters(), "bench2: 2 counters");
    }

    @Test
    @DisplayName("Eerie Voice — works with empty bench (only harms active)")
    void eerieVoice_emptyBench_onlyHarmsActive() {
        applyAfterDamage("xy1-57", "Eerie Voice", null, "p1");

        assertEquals(2, defender.getDamageCounters());
    }

    @Test
    @DisplayName("Eerie Voice — bench Pokémon KO'd: removed from bench and prize awarded")
    void eerieVoice_benchKo_prizesAwarded() {
        PokemonInPlay weakBench = pokemonInPlay("xy1-50", 20);  // 20 HP → 2 counters = KO
        state.getPlayer2().getBench().add(weakBench);
        state.getPlayer1().getPrizeCards().add(makeCard("prize1"));

        applyAfterDamage("xy1-57", "Eerie Voice", null, "p1");

        assertEquals(0, state.getPlayer2().getBench().size(), "KO'd bench Pokémon removed");
        assertEquals(0, state.getPlayer1().getPrizeCards().size(), "prize taken");
    }

    @Test
    @DisplayName("Eerie Voice — KO'd bench goes to discard pile")
    void eerieVoice_benchKo_discardedCorrectly() {
        PokemonInPlay weakBench = pokemonInPlay("xy1-50", 20);
        state.getPlayer2().getBench().add(weakBench);
        // Need ≥1 prize on each side so victory check doesn't trigger SUDDEN_DEATH
        state.getPlayer1().getPrizeCards().addAll(makeCards("p1a", "p1b"));
        state.getPlayer2().getPrizeCards().addAll(makeCards("p2a", "p2b"));

        applyAfterDamage("xy1-57", "Eerie Voice", null, "p1");

        // KO'd bench card goes to discard; 1 prize taken from p1
        assertEquals(1, state.getPlayer2().getDiscardPile().size());
        assertEquals(1, state.getPlayer1().getPrizeCards().size(), "one prize taken");
    }

    // ── Earthquake (xy1-59): 10 damage to each of OWN bench ─────────────────

    @Test
    @DisplayName("Earthquake — puts 1 counter on each of attacker's bench Pokémon")
    void earthquake_damagesOwnBench() {
        PokemonInPlay ownBench1 = pokemonInPlay("xy1-10", 80);
        PokemonInPlay ownBench2 = pokemonInPlay("xy1-11", 70);
        state.getPlayer1().getBench().addAll(List.of(ownBench1, ownBench2));

        applyAfterDamage("xy1-59", "Earthquake", "60", "p1");

        assertEquals(1, ownBench1.getDamageCounters(), "own bench1: 1 counter");
        assertEquals(1, ownBench2.getDamageCounters(), "own bench2: 1 counter");
    }

    @Test
    @DisplayName("Earthquake — does NOT damage the attacker's active Pokémon")
    void earthquake_doesNotDamageOwnActive() {
        state.getPlayer1().getBench().add(pokemonInPlay("xy1-10", 80));

        applyAfterDamage("xy1-59", "Earthquake", "60", "p1");

        assertEquals(0, attacker.getDamageCounters(), "own active not damaged by Earthquake recoil");
    }

    @Test
    @DisplayName("Earthquake — does NOT damage opponent's Pokémon")
    void earthquake_doesNotDamageOpponent() {
        PokemonInPlay oppBench = pokemonInPlay("xy1-50", 70);
        state.getPlayer2().getBench().add(oppBench);

        applyAfterDamage("xy1-59", "Earthquake", "60", "p1");

        assertEquals(0, defender.getDamageCounters(), "opponent active untouched");
        assertEquals(0, oppBench.getDamageCounters(), "opponent bench untouched");
    }

    @Test
    @DisplayName("Earthquake — own bench KO resolves (prizes awarded to opponent)")
    void earthquake_ownBenchKo_opponentGetsPrize() {
        PokemonInPlay weakOwn = pokemonInPlay("xy1-10", 10);  // 10 HP → 1 counter = KO
        state.getPlayer1().getBench().add(weakOwn);
        // p2 takes 1 prize; p1 needs ≥1 prize so SUDDEN_DEATH is not triggered simultaneously
        state.getPlayer1().getPrizeCards().addAll(makeCards("p1a", "p1b"));
        state.getPlayer2().getPrizeCards().addAll(makeCards("p2a", "p2b"));

        applyAfterDamage("xy1-59", "Earthquake", "60", "p1");

        assertEquals(0, state.getPlayer1().getBench().size(), "own KO'd bench Pokémon removed");
        assertEquals(1, state.getPlayer2().getPrizeCards().size(), "opponent took 1 prize");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void applyAfterDamage(String cardId, String attackName, String damage, String attackingPlayer) {
        state.setRngSeed(2L);
        AttackContext ctx = new AttackContext(state, attackingPlayer, 0, events::add,
                new DamageCalculator(), statusMgr, flipper,
                new EnergyCostMatcher(), knockoutResolver);
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack(attackName, damage, List.of(), ""));
        registry.forAttack(cardId, attackName).ifPresent(e -> e.applyAfterDamage(ctx));
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g2");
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

    private PokemonInPlay pokemonInPlay(String cardId, int hp) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName("Pokémon");
        card.setHp(hp);
        card.setTypes(List.of("Normal"));
        card.setSupertype("Pokémon");
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private List<ar.edu.utn.frc.tup.piii.models.Card> makeCards(String... ids) {
        List<ar.edu.utn.frc.tup.piii.models.Card> cards = new ArrayList<>();
        for (String id : ids) cards.add(makeCard(id));
        return cards;
    }

    private ar.edu.utn.frc.tup.piii.models.Card makeCard(String id) {
        PokemonCard c = new PokemonCard();
        c.setId(id);
        c.setName(id);
        return c;
    }
}
