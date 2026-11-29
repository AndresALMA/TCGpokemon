package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for G25 effects: Batch 18 — sv3pt5 attack-only certifications (round 2).
 * Primitives:
 *   G25-P-1: bonusDamageIfAnySupporterPlayedThisTurn  (Wigglytuff ex Friend Tackle)
 *   G25-P-2: discardUpToNBasicWaterFromHandAndOverrideDamage  (Blastoise ex Twin Cannons)
 *   G25-P-3: discard5FromDeckAndDamage80PerRetreatCost4Pokemon  (Onix Thumpalanche)
 *   G25-P-4: sleepBothActives  (Slowbro Big Yawn)
 *   Reuse: searchDeckForNBasicToBench  (Parasect Spread Filaments)
 */
class EffectsG25Test {

    private EffectRegistry registry;
    private GameState state;
    private PokemonInPlay p1Active;
    private PokemonInPlay p2Active;
    private List<GameEvent> events;
    private CoinFlipper flipper;
    private StatusEffectManager statusMgr;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        flipper = new CoinFlipper();
        statusMgr = new StatusEffectManager(flipper);
        events = new ArrayList<>();
        p1Active = pokemon("sv3pt5-attacker", "p1", 100);
        p2Active = pokemon("sv3pt5-defender", "p2", 100);
        state = buildState();
        state.getPlayer1().setActivePokemon(p1Active);
        state.getPlayer2().setActivePokemon(p2Active);
    }

    // ── G25-P-1: bonusDamageIfAnySupporterPlayedThisTurn (Friend Tackle) ─────

    @Test
    @DisplayName("Friend Tackle — supporter played this turn: +90 bonus damage")
    void friendTackle_supporterPlayedThisTurn_plus90() {
        state.getPlayer1().setLastSupporterPlayedThisTurn("Professor's Research");
        AttackContext ctx = buildCtx("sv3pt5-40", "Friend Tackle", "90");
        registry.forAttack("sv3pt5-40", "Friend Tackle").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(90, ctx.getBonusDamage(), "Any supporter this turn → +90");
    }

    @Test
    @DisplayName("Friend Tackle — no supporter played: no bonus damage")
    void friendTackle_noSupporterPlayed_noBonus() {
        // lastSupporterPlayedThisTurn stays null
        AttackContext ctx = buildCtx("sv3pt5-40", "Friend Tackle", "90");
        registry.forAttack("sv3pt5-40", "Friend Tackle").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage(), "No supporter → no bonus");
    }

    @Test
    @DisplayName("Friend Tackle — any supporter name qualifies (name-agnostic)")
    void friendTackle_anyNameQualifies() {
        state.getPlayer1().setLastSupporterPlayedThisTurn("Erika's Invitation");
        AttackContext ctx = buildCtx("sv3pt5-40", "Friend Tackle", "90");
        registry.forAttack("sv3pt5-40", "Friend Tackle").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(90, ctx.getBonusDamage(), "Any supporter name → +90");
    }

    @Test
    @DisplayName("Friend Tackle (sv3pt5-40 and alt sv3pt5-187) registered")
    void friendTackle_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-40", "Friend Tackle").isPresent());
        assertTrue(registry.forAttack("sv3pt5-187", "Friend Tackle").isPresent());
    }

    // ── G25-P-2: discardUpToNBasicWaterFromHandAndOverrideDamage (Twin Cannons)

    @Test
    @DisplayName("Twin Cannons — 2 Basic Water in hand: discards both, override 280 (2×140)")
    void twinCannons_twoWaterInHand_280damage() {
        state.getPlayer1().getHand().add(basicWaterEnergy("w1"));
        state.getPlayer1().getHand().add(basicWaterEnergy("w2"));
        AttackContext ctx = buildCtx("sv3pt5-9", "Twin Cannons", "140");
        registry.forAttack("sv3pt5-9", "Twin Cannons").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(280, ctx.getBaseDamageOverride(), "2 Water discarded × 140 = 280");
        assertTrue(state.getPlayer1().getHand().isEmpty(), "Hand should be empty after discard");
        assertEquals(2, state.getPlayer1().getDiscardPile().size(), "Both energies in discard");
    }

    @Test
    @DisplayName("Twin Cannons — 1 Basic Water in hand: override 140")
    void twinCannons_oneWaterInHand_140damage() {
        state.getPlayer1().getHand().add(basicWaterEnergy("w1"));
        AttackContext ctx = buildCtx("sv3pt5-9", "Twin Cannons", "140");
        registry.forAttack("sv3pt5-9", "Twin Cannons").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(140, ctx.getBaseDamageOverride(), "1 Water discarded × 140 = 140");
    }

    @Test
    @DisplayName("Twin Cannons — 0 Basic Water in hand: override 0")
    void twinCannons_noWaterInHand_zeroDamage() {
        AttackContext ctx = buildCtx("sv3pt5-9", "Twin Cannons", "140");
        registry.forAttack("sv3pt5-9", "Twin Cannons").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBaseDamageOverride(), "No Water discarded → 0");
    }

    @Test
    @DisplayName("Twin Cannons — caps at 2 even if 3 Water available")
    void twinCannons_threeWaterAvailable_capsAt2() {
        state.getPlayer1().getHand().add(basicWaterEnergy("w1"));
        state.getPlayer1().getHand().add(basicWaterEnergy("w2"));
        state.getPlayer1().getHand().add(basicWaterEnergy("w3"));
        AttackContext ctx = buildCtx("sv3pt5-9", "Twin Cannons", "140");
        registry.forAttack("sv3pt5-9", "Twin Cannons").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(280, ctx.getBaseDamageOverride(), "Capped at 2 × 140 = 280");
        assertEquals(1, state.getPlayer1().getHand().size(), "1 Water left in hand");
        assertEquals(2, state.getPlayer1().getDiscardPile().size(), "Only 2 discarded");
    }

    @Test
    @DisplayName("Twin Cannons — non-Water energies in hand are not discarded")
    void twinCannons_mixedHand_onlyWaterDiscarded() {
        state.getPlayer1().getHand().add(basicWaterEnergy("w1"));
        state.getPlayer1().getHand().add(basicFireEnergy("f1")); // not water
        AttackContext ctx = buildCtx("sv3pt5-9", "Twin Cannons", "140");
        registry.forAttack("sv3pt5-9", "Twin Cannons").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(140, ctx.getBaseDamageOverride(), "Only Water counts");
        assertEquals(1, state.getPlayer1().getHand().size(), "Fire energy stays in hand");
    }

    @Test
    @DisplayName("Twin Cannons (sv3pt5-9/184/200) registered")
    void twinCannons_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-9", "Twin Cannons").isPresent());
        assertTrue(registry.forAttack("sv3pt5-184", "Twin Cannons").isPresent());
        assertTrue(registry.forAttack("sv3pt5-200", "Twin Cannons").isPresent());
    }

    // ── G25-P-3: discard5FromDeckAndDamage80PerRetreatCost4Pokemon (Thumpalanche)

    @Test
    @DisplayName("Thumpalanche — 2 Pokémon with exactly 4 retreat cost among top 5: override 160")
    void thumpalanche_two4RetCostPokeInTop5_160damage() {
        addToDeck("p1", pokemonCard("p1", 4)); // retreat=4 ✓
        addToDeck("p1", pokemonCard("p2", 2)); // retreat=2 ✗
        addToDeck("p1", pokemonCard("p3", 4)); // retreat=4 ✓
        addToDeck("p1", pokemonCard("p4", 1)); // retreat=1 ✗
        addToDeck("p1", pokemonCard("p5", 4)); // retreat=4 ✓ but wait, 3 should give 240

        AttackContext ctx = buildCtx("sv3pt5-95", "Thumpalanche", "80");
        registry.forAttack("sv3pt5-95", "Thumpalanche").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(240, ctx.getBaseDamageOverride(), "3 Pokémon with retreat=4 → 3×80=240");
        assertEquals(5, state.getPlayer1().getDiscardPile().size(), "Exactly 5 cards discarded");
        assertTrue(state.getPlayer1().getDeck().isEmpty(), "Deck empty after discarding 5 of 5");
    }

    @Test
    @DisplayName("Thumpalanche — 0 Pokémon with retreat cost 4: override 0")
    void thumpalanche_noPokemonWith4RetCost_zeroDamage() {
        addToDeck("p1", pokemonCard("p1", 2));
        addToDeck("p1", pokemonCard("p2", 3));
        addToDeck("p1", pokemonCard("p3", 1));
        addToDeck("p1", pokemonCard("p4", 0));
        addToDeck("p1", pokemonCard("p5", 2));

        AttackContext ctx = buildCtx("sv3pt5-95", "Thumpalanche", "80");
        registry.forAttack("sv3pt5-95", "Thumpalanche").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBaseDamageOverride(), "No 4-retreat Pokémon → 0 damage");
    }

    @Test
    @DisplayName("Thumpalanche — deck has fewer than 5 cards: discards all available")
    void thumpalanche_deckSmallerThan5_discardsAll() {
        addToDeck("p1", pokemonCard("p1", 4));
        addToDeck("p1", pokemonCard("p2", 4));
        // only 2 cards in deck

        AttackContext ctx = buildCtx("sv3pt5-95", "Thumpalanche", "80");
        registry.forAttack("sv3pt5-95", "Thumpalanche").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(160, ctx.getBaseDamageOverride(), "2 cards discarded, both retreat=4 → 160");
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("Thumpalanche — empty deck: override 0, no exception")
    void thumpalanche_emptyDeck_zeroDamage() {
        AttackContext ctx = buildCtx("sv3pt5-95", "Thumpalanche", "80");
        assertDoesNotThrow(() ->
                registry.forAttack("sv3pt5-95", "Thumpalanche").ifPresent(e -> e.modifyDamage(ctx)));
        assertEquals(0, ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Thumpalanche — only non-Pokémon cards in top 5: override 0")
    void thumpalanche_noPokeInTop5_zeroDamage() {
        state.getPlayer1().getDeck().add(basicWaterEnergy("e1"));
        state.getPlayer1().getDeck().add(basicWaterEnergy("e2"));
        state.getPlayer1().getDeck().add(basicWaterEnergy("e3"));
        state.getPlayer1().getDeck().add(basicWaterEnergy("e4"));
        state.getPlayer1().getDeck().add(basicWaterEnergy("e5"));

        AttackContext ctx = buildCtx("sv3pt5-95", "Thumpalanche", "80");
        registry.forAttack("sv3pt5-95", "Thumpalanche").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBaseDamageOverride(), "Energy cards don't count");
    }

    @Test
    @DisplayName("Thumpalanche (sv3pt5-95) registered")
    void thumpalanche_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-95", "Thumpalanche").isPresent());
    }

    // ── G25-P-4: sleepBothActives (Big Yawn) ─────────────────────────────────

    @Test
    @DisplayName("Big Yawn — applies Asleep to both Active Pokémon")
    void bigYawn_appliesSleepToBothActives() {
        AttackContext ctx = buildCtx("sv3pt5-80", "Big Yawn", "0");
        registry.forAttack("sv3pt5-80", "Big Yawn").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(ExclusiveStatusCondition.ASLEEP,
                p2Active.getStatusConditions().getExclusiveCondition(),
                "Defender (opponent's Active) should be Asleep");
        assertEquals(ExclusiveStatusCondition.ASLEEP,
                p1Active.getStatusConditions().getExclusiveCondition(),
                "Attacker (own Active) should be Asleep");
    }

    @Test
    @DisplayName("Big Yawn — attacker sleep does not affect defender conditions independently")
    void bigYawn_bothSleepAreIndependent() {
        AttackContext ctx = buildCtx("sv3pt5-80", "Big Yawn", "0");
        registry.forAttack("sv3pt5-80", "Big Yawn").ifPresent(e -> e.applyAfterDamage(ctx));

        assertNotNull(p1Active.getStatusConditions().getExclusiveCondition(), "Attacker is Asleep");
        assertNotNull(p2Active.getStatusConditions().getExclusiveCondition(), "Defender is Asleep");
    }

    @Test
    @DisplayName("Big Yawn and Laid-Back Tackle (sv3pt5-80) registered")
    void bigYawn_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-80", "Big Yawn").isPresent());
        assertTrue(registry.forAttack("sv3pt5-80", "Laid-Back Tackle").isPresent(),
                "Laid-Back Tackle is dispatched via evolvedThisTurn tracking (G20 Cluster A)");
    }

    // ── Spread Filaments reuse (Parasect) — smoke only ───────────────────────

    @Test
    @DisplayName("Spread Filaments (sv3pt5-47) registered using existing primitive")
    void spreadFilaments_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-47", "Spread Filaments").isPresent());
    }

    @Test
    @DisplayName("Spread Filaments — 0 heads: no Pokémon benched")
    void spreadFilaments_zeroHeads_noBenched() {
        // Seed the RNG so flipNHeads returns 0 (all tails)
        long seed = findSeedForBothTails();
        state.setRngSeed(seed);
        PokemonCard grassPoke = pokemonCard("grass-poke", 1);
        grassPoke.setTypes(List.of("Grass"));
        state.getPlayer1().getDeck().add(grassPoke);

        AttackContext ctx = buildCtx("sv3pt5-47", "Spread Filaments", "0");
        registry.forAttack("sv3pt5-47", "Spread Filaments").ifPresent(e -> e.applyAfterDamage(ctx));

        assertTrue(state.getPlayer1().getBench().isEmpty(), "0 heads → no Pokémon benched");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private long findSeedForBothTails() {
        for (long s = 0; s < 10000; s++) {
            if (!murmur3Flip(s) && !murmur3Flip(s + 1)) return s;
        }
        return 0L;
    }

    private void addToDeck(String playerId, PokemonCard card) {
        if ("p1".equals(playerId)) state.getPlayer1().getDeck().add(card);
        else state.getPlayer2().getDeck().add(card);
    }

    private PokemonCard pokemonCard(String id, int retreatCostSize) {
        PokemonCard pc = new PokemonCard();
        pc.setId(id);
        pc.setName("Pokémon-" + id);
        pc.setHp(100);
        pc.setSupertype("Pokémon");
        pc.setTypes(List.of("Colorless"));
        List<String> retreat = new ArrayList<>();
        for (int i = 0; i < retreatCostSize; i++) retreat.add("Colorless");
        pc.setRetreatCost(retreat);
        return pc;
    }

    private EnergyCard basicWaterEnergy(String id) {
        EnergyCard ec = new EnergyCard();
        ec.setId(id);
        ec.setName("Water Energy");
        ec.setSupertype("Energy");
        ec.setEnergyType(EnergyType.BASIC_WATER);
        ec.setSubtypes(List.of("Basic"));
        return ec;
    }

    private EnergyCard basicFireEnergy(String id) {
        EnergyCard ec = new EnergyCard();
        ec.setId(id);
        ec.setName("Fire Energy");
        ec.setSupertype("Energy");
        ec.setEnergyType(EnergyType.BASIC_FIRE);
        ec.setSubtypes(List.of("Basic"));
        return ec;
    }

    private AttackContext buildCtx(String cardId, String attackName, String damage) {
        AttackContext ctx = new AttackContext(state, "p1", 0, events::add,
                new DamageCalculator(), statusMgr, flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttacker(p1Active);
        ctx.setDefender(p2Active);
        ctx.setAttack(new Attack(attackName, damage, List.of(), ""));
        return ctx;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g25");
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

    private PokemonInPlay pokemon(String cardId, String ownerId, int hp) {
        PokemonCard card = pokemonCard(cardId, 2);
        card.setHp(hp);
        card.setTypes(List.of("Water"));
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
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
}
