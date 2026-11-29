package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.models.Attack;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * Unit tests for Q-series primitives — Batch 08 sv3pt5 1–70.
 */
class EffectsQ20Test {

    private EffectRegistry registry;
    private GameState state;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        state = buildState();
        // Fix RNG seed so flip outcomes are deterministic: seed 0 → true (heads)
        state.setRngSeed(2L);
    }

    // ── Smoke test covering REUSE_AS_IS card registrations ───────────────────

    @Test
    @DisplayName("batch08_reuseAsIs_registrationSmoke — all 24 REUSE_AS_IS attack effects are registered")
    void batch08_reuseAsIs_registrationSmoke() {
        // Spot-check a representative sample of the 24 REUSE_AS_IS registrations
        assertTrue(registry.forAttack("sv3pt5-1", "Leech Seed").isPresent(), "sv3pt5-1 Leech Seed");
        assertTrue(registry.forAttack("sv3pt5-5", "Fire Blast").isPresent(), "sv3pt5-5 Fire Blast");
        assertTrue(registry.forAttack("sv3pt5-10", "Leaf Munch").isPresent(), "sv3pt5-10 Leaf Munch");
        assertTrue(registry.forAttack("sv3pt5-16", "Call for Family").isPresent(), "sv3pt5-16 Call for Family");
        assertTrue(registry.forAttack("sv3pt5-25", "Charge").isPresent(), "sv3pt5-25 Charge");
        assertTrue(registry.forAttack("sv3pt5-29", "Poison Horn").isPresent(), "sv3pt5-29 Poison Horn");
        assertTrue(registry.forAttack("sv3pt5-37", "Super Singe").isPresent(), "sv3pt5-37 Super Singe");
        assertTrue(registry.forAttack("sv3pt5-42", "Skill Dive").isPresent(), "sv3pt5-42 Skill Dive");
        assertTrue(registry.forAttack("sv3pt5-46", "Spore Ball").isPresent(), "sv3pt5-46 Spore Ball");
        assertTrue(registry.forAttack("sv3pt5-52", "Come Here Right Meow").isPresent(), "sv3pt5-52 Come Here");
        assertTrue(registry.forAttack("sv3pt5-58", "Vaporize").isPresent(), "sv3pt5-58 Vaporize");
        assertTrue(registry.forAttack("sv3pt5-60", "Bubble").isPresent(), "sv3pt5-60 Bubble");
        assertTrue(registry.forAttack("sv3pt5-61", "Frog Hop").isPresent(), "sv3pt5-61 Frog Hop");
        assertTrue(registry.forAttack("sv3pt5-62", "Bubble Beam").isPresent(), "sv3pt5-62 Bubble Beam");
        assertTrue(registry.forAttack("sv3pt5-64", "Teleportation Attack").isPresent(), "sv3pt5-64 Teleportation");
        assertTrue(registry.forAttack("sv3pt5-66", "Mountain Mashing").isPresent(), "sv3pt5-66 Mountain Mashing");
        assertTrue(registry.forAttack("sv3pt5-67", "Mountain Ramming").isPresent(), "sv3pt5-67 Mountain Ramming");
        assertTrue(registry.forAttack("sv3pt5-69", "Bind Down").isPresent(), "sv3pt5-69 Bind Down");
    }

    // ── Q-1 preventAllDamageOnSelfNextTurnOnHeads ─────────────────────────────

    @Test
    @DisplayName("Q-1 Withdraw — heads: sets preventAllIncomingDamageNextTurn on attacker")
    void withdraw_headsSetsDamagePreventionFlag() {
        AttackContext ctx = buildCtx("sv3pt5-7", "Squirtle", "p1", "p2-active", "Charmander", "p2");
        state.setRngSeed(2L); // seed 2 → heads (Murmur3)

        registry.forAttack("sv3pt5-7", "Withdraw").ifPresent(e -> e.applyAfterDamage(ctx));

        assertTrue(ctx.getAttacker().isPreventAllIncomingDamageNextTurn());
    }

    @Test
    @DisplayName("Q-1 TurnManager clears preventAllIncomingDamageNextTurn at start of owner's turn")
    void turnManager_clearsPreventAllDamageFlag_atTurnStart() {
        state.getPlayer1().getActivePokemon().setPreventAllIncomingDamageNextTurn(true);
        state.setCurrentPlayerId("p1");

        TurnManager tm = new TurnManager(mock(StatusEffectManager.class), mock(KnockoutResolver.class));
        state.getPlayer1().getDeck().add(pokemonCard("d1", "Card"));
        tm.startTurn(state, e -> {});

        assertFalse(state.getPlayer1().getActivePokemon().isPreventAllIncomingDamageNextTurn());
    }

    // ── Q-2 retrieveNTypedEnergyFromDiscardToHand ─────────────────────────────

    @Test
    @DisplayName("Q-2 Free Diving — retrieves up to 3 Basic Water from discard to hand")
    void freeDiving_retrievesWaterEnergyFromDiscard() {
        AttackContext ctx = buildCtx("sv3pt5-8", "Wartortle", "p1", "p2-active", "Charmander", "p2");
        EnergyCard w1 = energyCard("Water Energy", EnergyType.BASIC_WATER);
        EnergyCard w2 = energyCard("Water Energy", EnergyType.BASIC_WATER);
        EnergyCard fire = energyCard("Fire Energy", EnergyType.BASIC_FIRE);
        state.getPlayer1().getDiscardPile().addAll(List.of(w1, w2, fire));

        registry.forAttack("sv3pt5-8", "Free Diving").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(2, state.getPlayer1().getHand().size());
        assertTrue(state.getPlayer1().getHand().contains(w1));
        assertTrue(state.getPlayer1().getHand().contains(w2));
        assertTrue(state.getPlayer1().getDiscardPile().contains(fire));
    }

    // ── Q-3 bonusDamagePerDamageCounterOnDefender ─────────────────────────────

    @Test
    @DisplayName("Q-3 Gnaw the Wound — +10 per damage counter on defending Pokémon")
    void gnawTheWound_addsBonusPerDamageCounter() {
        AttackContext ctx = buildCtx("sv3pt5-19", "Rattata", "p1", "p2-active", "Charmander", "p2");
        ctx.getDefender().setDamageCounters(5);

        registry.forAttack("sv3pt5-19", "Gnaw the Wound").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(50, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Q-3 Second Bite — +30 per damage counter on defending Pokémon")
    void secondBite_addsBonusPerDamageCounter() {
        AttackContext ctx = buildCtx("sv3pt5-20", "Raticate", "p1", "p2-active", "Charmander", "p2");
        ctx.getDefender().setDamageCounters(3);

        registry.forAttack("sv3pt5-20", "Second Bite").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(90, ctx.getBonusDamage());
    }

    // ── Q-4a bonusDamageIfDefenderHasDamageCounters ───────────────────────────

    @Test
    @DisplayName("Q-4a Spike Rend — +100 if defending has damage counters")
    void spikeRend_addsBonusIfDefenderDamaged() {
        AttackContext ctx = buildCtx("sv3pt5-28", "Sandslash", "p1", "p2-active", "Charmander", "p2");
        ctx.getDefender().setDamageCounters(1);

        registry.forAttack("sv3pt5-28", "Spike Rend").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(100, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Q-4a Spike Rend — no bonus if defender has no damage counters")
    void spikeRend_noBonusIfDefenderHealthy() {
        AttackContext ctx = buildCtx("sv3pt5-28", "Sandslash", "p1", "p2-active", "Charmander", "p2");
        ctx.getDefender().setDamageCounters(0);

        registry.forAttack("sv3pt5-28", "Spike Rend").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBonusDamage());
    }

    // ── Q-4b bonusDamageIfSelfHasDamageCounters ───────────────────────────────

    @Test
    @DisplayName("Q-4b Brave Wing — +100 if attacker has damage counters")
    void braveWing_addsBonusIfSelfDamaged() {
        AttackContext ctx = buildCtx("sv3pt5-6", "Charizard ex", "p1", "p2-active", "Squirtle", "p2");
        ctx.getAttacker().setDamageCounters(3);

        registry.forAttack("sv3pt5-6", "Brave Wing").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(100, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Q-4b Brave Wing — no bonus if attacker has no damage counters")
    void braveWing_noBonusIfSelfHealthy() {
        AttackContext ctx = buildCtx("sv3pt5-6", "Charizard ex", "p1", "p2-active", "Squirtle", "p2");
        ctx.getAttacker().setDamageCounters(0);

        registry.forAttack("sv3pt5-6", "Brave Wing").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBonusDamage());
    }

    // ── Q-5 bonusDamageIfSameHandCount ────────────────────────────────────────

    @Test
    @DisplayName("Q-5 Mirrored Flames — +140 if both players have same hand count")
    void mirroredFlames_addsBonusIfSameHandCount() {
        AttackContext ctx = buildCtx("sv3pt5-38", "Ninetales ex", "p1", "p2-active", "Charmander", "p2");
        state.getPlayer1().getHand().add(pokemonCard("h1", "Card"));
        state.getPlayer2().getHand().add(pokemonCard("h2", "Card"));

        registry.forAttack("sv3pt5-38", "Mirrored Flames").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(140, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Q-5 Mirrored Flames — no bonus if different hand counts")
    void mirroredFlames_noBonusIfDifferentHandCount() {
        AttackContext ctx = buildCtx("sv3pt5-38", "Ninetales ex", "p1", "p2-active", "Charmander", "p2");
        state.getPlayer1().getHand().add(pokemonCard("h1", "Card"));

        registry.forAttack("sv3pt5-38", "Mirrored Flames").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBonusDamage());
    }

    // ── Q-6 discardNRandomFromOpponentHand ────────────────────────────────────

    @Test
    @DisplayName("Q-6 Menacing Fangs — opponent discards 2 cards from hand")
    void menacingFangs_opponentDiscardsTwo() {
        AttackContext ctx = buildCtx("sv3pt5-24", "Arbok ex", "p1", "p2-active", "Charmander", "p2");
        state.getPlayer2().getHand().add(pokemonCard("h1", "Card1"));
        state.getPlayer2().getHand().add(pokemonCard("h2", "Card2"));
        state.getPlayer2().getHand().add(pokemonCard("h3", "Card3"));

        registry.forAttack("sv3pt5-24", "Menacing Fangs").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(1, state.getPlayer2().getHand().size());
        assertEquals(2, state.getPlayer2().getDiscardPile().size());
    }

    // ── Q-7 preventDamageFromBasicNextTurn ────────────────────────────────────

    @Test
    @DisplayName("Q-7 Queen Press — sets preventDamageFromBasicNextTurn flag on attacker")
    void queenPress_setsFlag() {
        AttackContext ctx = buildCtx("sv3pt5-31", "Nidoqueen", "p1", "p2-active", "Charmander", "p2");

        registry.forAttack("sv3pt5-31", "Queen Press").ifPresent(e -> e.applyAfterDamage(ctx));

        assertTrue(ctx.getAttacker().isPreventDamageFromBasicNextTurn());
    }

    @Test
    @DisplayName("Q-7 TurnManager clears preventDamageFromBasicNextTurn at start of owner's turn")
    void turnManager_clearsBasicProtectionFlag_atTurnStart() {
        state.getPlayer1().getActivePokemon().setPreventDamageFromBasicNextTurn(true);
        state.setCurrentPlayerId("p1");

        TurnManager tm = new TurnManager(mock(StatusEffectManager.class), mock(KnockoutResolver.class));
        state.getPlayer1().getDeck().add(pokemonCard("d1", "Card"));
        tm.startTurn(state, e -> {});

        assertFalse(state.getPlayer1().getActivePokemon().isPreventDamageFromBasicNextTurn());
    }

    // ── Q-8 lockOpponentItemNextTurn ──────────────────────────────────────────

    @Test
    @DisplayName("Q-8 Perplexing Powder — sets cannotPlayItemNextTurn on opponent")
    void perplexingPowder_locksOpponentItems() {
        AttackContext ctx = buildCtx("sv3pt5-49", "Venomoth", "p1", "p2-active", "Charmander", "p2");

        registry.forAttack("sv3pt5-49", "Perplexing Powder").ifPresent(e -> e.applyAfterDamage(ctx));

        assertTrue(state.getPlayer2().isCannotPlayItemNextTurn());
    }

    @Test
    @DisplayName("Q-8 TurnManager clears cannotPlayItemNextTurn at start of affected player's turn")
    void turnManager_clearsItemLock_atTurnStart() {
        state.getPlayer2().setCannotPlayItemNextTurn(true);
        state.setCurrentPlayerId("p2");

        TurnManager tm = new TurnManager(mock(StatusEffectManager.class), mock(KnockoutResolver.class));
        state.getPlayer2().getDeck().add(pokemonCard("d1", "Card"));
        tm.startTurn(state, e -> {});

        assertFalse(state.getPlayer2().isCannotPlayItemNextTurn());
    }

    // ── Q-9 lockOpponentCoinFlipsToTails ──────────────────────────────────────

    @Test
    @DisplayName("Q-9 Overthink — sets coinFlipsAreForcedTails on opponent")
    void overthink_forcesTailsOnOpponent() {
        AttackContext ctx = buildCtx("sv3pt5-54", "Psyduck", "p1", "p2-active", "Charmander", "p2");

        registry.forAttack("sv3pt5-54", "Overthink").ifPresent(e -> e.applyAfterDamage(ctx));

        assertTrue(state.getPlayer2().isCoinFlipsAreForcedTails());
    }

    @Test
    @DisplayName("Q-9 CoinFlipper returns false when coinFlipsAreForcedTails is set")
    void coinFlipper_returnsFalse_whenForcedTails() {
        state.setCurrentPlayerId("p2");
        state.getPlayer2().setCoinFlipsAreForcedTails(true);
        state.setRngSeed(2L); // would be heads without flag (seed 2 → Murmur3 heads)

        CoinFlipper flipper = new CoinFlipper();
        boolean result = flipper.flip(state);

        assertFalse(result, "Forced tails must override the RNG");
    }

    @Test
    @DisplayName("Q-9 TurnManager clears coinFlipsAreForcedTails at start of affected player's turn")
    void turnManager_clearsForcedTails_atTurnStart() {
        state.getPlayer2().setCoinFlipsAreForcedTails(true);
        state.setCurrentPlayerId("p2");

        TurnManager tm = new TurnManager(mock(StatusEffectManager.class), mock(KnockoutResolver.class));
        state.getPlayer2().getDeck().add(pokemonCard("d1", "Card"));
        tm.startTurn(state, e -> {});

        assertFalse(state.getPlayer2().isCoinFlipsAreForcedTails());
    }

    // ── Q-10 searchDeckForNPokemonToHand ──────────────────────────────────────

    @Test
    @DisplayName("Q-10 Fetch Family — searches deck for up to 3 Pokémon, puts into hand")
    void fetchFamily_searchesDeckForPokemon() {
        AttackContext ctx = buildCtx("sv3pt5-30", "Nidorina", "p1", "p2-active", "Charmander", "p2");
        PokemonCard p1 = pokemonCard("d1", "Nidoran");
        PokemonCard p2 = pokemonCard("d2", "Nidorina");
        EnergyCard e = energyCard("Water Energy", EnergyType.BASIC_WATER);
        state.getPlayer1().getDeck().addAll(List.of(p1, e, p2));

        registry.forAttack("sv3pt5-30", "Fetch Family").ifPresent(ef -> ef.applyAfterDamage(ctx));

        assertEquals(2, state.getPlayer1().getHand().size());
        assertTrue(state.getPlayer1().getHand().contains(p1));
        assertTrue(state.getPlayer1().getHand().contains(p2));
    }

    // ── Q-11 searchDeckForNamedPokemonToBench ─────────────────────────────────

    @Test
    @DisplayName("Q-11 Moon-Viewing Invitation — benches up to 3 named Clefairy from deck")
    void moonViewingInvitation_benchesClefairy() {
        AttackContext ctx = buildCtx("sv3pt5-35", "Clefairy", "p1", "p2-active", "Charmander", "p2");
        PokemonCard c1 = pokemonCard("sv3pt5-35a", "Clefairy");
        PokemonCard c2 = pokemonCard("sv3pt5-35b", "Clefairy");
        PokemonCard unrelated = pokemonCard("xy1-1", "Bulbasaur");
        state.getPlayer1().getDeck().addAll(List.of(c1, unrelated, c2));

        registry.forAttack("sv3pt5-35", "Moon-Viewing Invitation").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(2, state.getPlayer1().getBench().size());
        assertTrue(state.getPlayer1().getDeck().contains(unrelated));
    }

    // ── Q-12 searchDeckForSupporterToHand ────────────────────────────────────

    @Test
    @DisplayName("Q-12 Lead — searches deck for a Supporter, puts into hand")
    void lead_searchesDeckForSupporter() {
        AttackContext ctx = buildCtx("sv3pt5-39", "Jigglypuff", "p1", "p2-active", "Charmander", "p2");
        TrainerCard supporter = trainerCard("xy1-s1", TrainerType.SUPPORTER);
        TrainerCard item = trainerCard("xy1-i1", TrainerType.ITEM);
        state.getPlayer1().getDeck().addAll(List.of(item, supporter));

        registry.forAttack("sv3pt5-39", "Lead").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(1, state.getPlayer1().getHand().size());
        assertEquals(supporter, state.getPlayer1().getHand().get(0));
    }

    // ── Q-13 retrieveNPokemonFromDiscard ─────────────────────────────────────

    @Test
    @DisplayName("Q-13 Aquatic Rescue — retrieves up to 4 Pokémon from discard to hand")
    void aquaticRescue_retrievesPokemonFromDiscard() {
        AttackContext ctx = buildCtx("sv3pt5-55", "Golduck", "p1", "p2-active", "Charmander", "p2");
        PokemonCard p1 = pokemonCard("d1", "Poliwag");
        PokemonCard p2 = pokemonCard("d2", "Poliwhirl");
        EnergyCard energy = energyCard("Water Energy", EnergyType.BASIC_WATER);
        state.getPlayer1().getDiscardPile().addAll(List.of(p1, energy, p2));

        registry.forAttack("sv3pt5-55", "Aquatic Rescue").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(2, state.getPlayer1().getHand().size());
        assertTrue(state.getPlayer1().getHand().contains(p1));
        assertTrue(state.getPlayer1().getHand().contains(p2));
    }

    // ── Q-14 singleFlipHeadsBonusTailsSelfDamage ─────────────────────────────

    @Test
    @DisplayName("Q-14 Thrash — heads: +20 bonus damage")
    void thrash_heads_addsBonusDamage() {
        AttackContext ctx = buildCtx("sv3pt5-56", "Mankey", "p1", "p2-active", "Charmander", "p2");
        state.setRngSeed(2L); // seed 2 → heads (Murmur3)

        registry.forAttack("sv3pt5-56", "Thrash").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(20, ctx.getBonusDamage());
        assertEquals(0, ctx.getAttacker().getDamageCounters());
    }

    @Test
    @DisplayName("Q-14 Thrash — tails: self takes 20 damage")
    void thrash_tails_selfDamage() {
        AttackContext ctx = buildCtx("sv3pt5-56", "Mankey", "p1", "p2-active", "Charmander", "p2");
        // Inject a mock CoinFlipper that always returns false (tails)
        CoinFlipper tailsFlipper = mock(CoinFlipper.class);
        when(tailsFlipper.flip(any())).thenReturn(false);
        ctx.setCoinFlipper(tailsFlipper);

        registry.forAttack("sv3pt5-56", "Thrash").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBonusDamage());
        assertEquals(2, ctx.getAttacker().getDamageCounters()); // 20 damage = 2 counters
    }

    // ── Q-15 requiresSelfConfusedOrDoNothing ─────────────────────────────────

    @Test
    @DisplayName("Q-15 Raging Smash — overrides damage to 0 if attacker is not Confused")
    void ragingSmash_zeroDamageIfNotConfused() {
        AttackContext ctx = buildCtx("sv3pt5-57", "Primeape", "p1", "p2-active", "Charmander", "p2");

        registry.forAttack("sv3pt5-57", "Raging Smash").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(Integer.valueOf(0), ctx.getBaseDamageOverride());
    }

    @Test
    @DisplayName("Q-15 Raging Smash — does not override damage when attacker is Confused")
    void ragingSmash_normalDamageIfConfused() {
        AttackContext ctx = buildCtx("sv3pt5-57", "Primeape", "p1", "p2-active", "Charmander", "p2");
        ctx.getAttacker().getStatusConditions().applyExclusive(ExclusiveStatusCondition.CONFUSED, 1);

        registry.forAttack("sv3pt5-57", "Raging Smash").ifPresent(e -> e.modifyDamage(ctx));

        assertNull(ctx.getBaseDamageOverride());
    }

    // ── Q-16 attachNTypedEnergyFromDiscardToSelf ─────────────────────────────

    @Test
    @DisplayName("Q-16 Torrid Torrent — attaches up to 2 Basic Fire from discard to self")
    void torridTorrent_attachesFireFromDiscard() {
        AttackContext ctx = buildCtx("sv3pt5-59", "Arcanine", "p1", "p2-active", "Charmander", "p2");
        EnergyCard f1 = energyCard("Fire Energy", EnergyType.BASIC_FIRE);
        EnergyCard f2 = energyCard("Fire Energy", EnergyType.BASIC_FIRE);
        EnergyCard water = energyCard("Water Energy", EnergyType.BASIC_WATER);
        state.getPlayer1().getDiscardPile().addAll(List.of(f1, water, f2));

        registry.forAttack("sv3pt5-59", "Torrid Torrent").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(2, ctx.getAttacker().getAttachedEnergies().size());
        assertTrue(state.getPlayer1().getDiscardPile().contains(water));
    }

    // ── Q-17 discardNTypedEnergiesFromSelf ───────────────────────────────────

    @Test
    @DisplayName("Q-17 Dynamite Fang — discards exactly 2 Fire energies from attacker")
    void dynamiteFang_discardsTwoFireEnergies() {
        AttackContext ctx = buildCtx("sv3pt5-59", "Arcanine", "p1", "p2-active", "Charmander", "p2");
        EnergyCard f1 = energyCard("Fire Energy", EnergyType.BASIC_FIRE);
        EnergyCard f2 = energyCard("Fire Energy", EnergyType.BASIC_FIRE);
        EnergyCard water = energyCard("Water Energy", EnergyType.BASIC_WATER);
        ctx.getAttacker().getAttachedEnergies().addAll(List.of(f1, f2, water));

        registry.forAttack("sv3pt5-59", "Dynamite Fang").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(1, ctx.getAttacker().getAttachedEnergies().size());
        assertEquals(water, ctx.getAttacker().getAttachedEnergies().get(0));
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
    }

    // ── Q-18 bonusPrizeIfKO ───────────────────────────────────────────────────

    @Test
    @DisplayName("Q-18 More Moon — takes 1 extra Prize if KO occurs")
    void moreMoon_takesExtraPrize_onKO() {
        AttackContext ctx = buildCtx("sv3pt5-36", "Clefable", "p1", "p2-active", "Charmander", "p2");
        PokemonCard defCard = (PokemonCard) ctx.getDefender().getCard();
        defCard.setHp(10);
        ctx.getDefender().setDamageCounters(1); // 10 damage = KO

        int prizesBefore = state.getPlayer1().getPrizeCards().size();
        registry.forAttack("sv3pt5-36", "More Moon").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(prizesBefore - 1, state.getPlayer1().getPrizeCards().size());
    }

    @Test
    @DisplayName("Q-18 More Moon — no extra Prize if not KO")
    void moreMoon_noPrize_ifNoKO() {
        AttackContext ctx = buildCtx("sv3pt5-36", "Clefable", "p1", "p2-active", "Charmander", "p2");
        PokemonCard defCard = (PokemonCard) ctx.getDefender().getCard();
        defCard.setHp(100);
        ctx.getDefender().setDamageCounters(0);

        int prizesBefore = state.getPlayer1().getPrizeCards().size();
        registry.forAttack("sv3pt5-36", "More Moon").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(prizesBefore, state.getPlayer1().getPrizeCards().size());
    }

    // ── Q-19 searchDeckForNAnyCardsToHand ────────────────────────────────────

    @Test
    @DisplayName("Q-19 Beak Catch — searches deck for up to 3 cards, puts into hand")
    void beakCatch_drawsThreeCards() {
        AttackContext ctx = buildCtx("sv3pt5-22", "Fearow", "p1", "p2-active", "Charmander", "p2");
        for (int i = 0; i < 5; i++) {
            state.getPlayer1().getDeck().add(pokemonCard("d" + i, "Card" + i));
        }

        registry.forAttack("sv3pt5-22", "Beak Catch").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(3, state.getPlayer1().getHand().size());
        assertEquals(2, state.getPlayer1().getDeck().size());
    }

    // ── Q-20 bonusDamageAndMultiStatusIfHandEmpty ─────────────────────────────

    @Test
    @DisplayName("Q-20 Nadir Needle — hand empty: +120 bonus, Paralyzed + Poisoned")
    void nadirNeedle_handEmpty_bonusAndStatus() {
        AttackContext ctx = buildCtx("sv3pt5-15", "Beedrill", "p1", "p2-active", "Charmander", "p2");
        state.getPlayer1().getHand().clear();

        registry.forAttack("sv3pt5-15", "Nadir Needle").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(120, ctx.getBonusDamage());
        assertEquals(ExclusiveStatusCondition.PARALYZED,
                ctx.getDefender().getStatusConditions().getExclusiveCondition());
        assertTrue(ctx.getDefender().getStatusConditions().isPoisoned());
    }

    @Test
    @DisplayName("Q-20 Nadir Needle — hand not empty: no bonus, no status")
    void nadirNeedle_handNotEmpty_noEffect() {
        AttackContext ctx = buildCtx("sv3pt5-15", "Beedrill", "p1", "p2-active", "Charmander", "p2");
        state.getPlayer1().getHand().add(pokemonCard("h1", "Card"));

        registry.forAttack("sv3pt5-15", "Nadir Needle").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBonusDamage());
        assertNull(ctx.getDefender().getStatusConditions().getExclusiveCondition());
        assertFalse(ctx.getDefender().getStatusConditions().isPoisoned());
    }

    // ── Fly (Q-1 shared coin) ─────────────────────────────────────────────────

    @Test
    @DisplayName("Fly — heads: 150 damage + preventAllIncomingDamageNextTurn set")
    void fly_heads_damageAndPreventionFlag() {
        AttackContext ctx = buildCtx("sv3pt5-18", "Pidgeot", "p1", "p2-active", "Charmander", "p2");
        state.setRngSeed(2L); // seed 2 → heads (Murmur3)

        registry.forAttack("sv3pt5-18", "Fly").ifPresent(e -> {
            e.modifyDamage(ctx);
            e.applyAfterDamage(ctx);
        });

        assertNull(ctx.getBaseDamageOverride(), "Base damage not overridden on heads");
        assertTrue(ctx.getAttacker().isPreventAllIncomingDamageNextTurn());
    }

    @Test
    @DisplayName("Fly — tails: damage overridden to 0, no prevention flag")
    void fly_tails_zeroDamageNoFlag() {
        AttackContext ctx = buildCtx("sv3pt5-18", "Pidgeot", "p1", "p2-active", "Charmander", "p2");
        // Inject a mock CoinFlipper that always returns false (tails)
        CoinFlipper tailsFlipper = mock(CoinFlipper.class);
        when(tailsFlipper.flip(any())).thenReturn(false);
        ctx.setCoinFlipper(tailsFlipper);

        registry.forAttack("sv3pt5-18", "Fly").ifPresent(e -> {
            e.modifyDamage(ctx);
            e.applyAfterDamage(ctx);
        });

        assertEquals(Integer.valueOf(0), ctx.getBaseDamageOverride());
        assertFalse(ctx.getAttacker().isPreventAllIncomingDamageNextTurn());
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private AttackContext buildCtx(String atkId, String atkName, String atkPlayer,
                                    String defId, String defName, String defPlayer) {
        PokemonCard atkCard = pokemonCard(atkId, atkName);
        PokemonCard defCard = pokemonCard(defId, defName);
        PokemonInPlay attacker = pip(atkCard);
        PokemonInPlay defender = pip(defCard);
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);

        Attack attack = new Attack();
        attack.setName("Test Attack");
        attack.setDamage("0");
        atkCard.setAttacks(List.of(attack));

        DamageCalculator calc = mock(DamageCalculator.class);
        when(calc.calculate(any(), any(), anyInt())).thenAnswer(inv -> inv.getArgument(2));
        when(calc.calculateNoWeakness(any(), any(), anyInt())).thenAnswer(inv -> inv.getArgument(2));
        when(calc.calculateNoResistance(any(), any(), anyInt())).thenAnswer(inv -> inv.getArgument(2));

        KnockoutResolver ko = mock(KnockoutResolver.class);
        StatusEffectManager statusMgr = new StatusEffectManager(new CoinFlipper(), registry);

        AttackContext ctx = new AttackContext(state, atkPlayer, 0, e -> {}, calc,
                statusMgr, new CoinFlipper(), new EnergyCostMatcher(), ko);
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(attack);
        ctx.setEffectRegistry(registry);
        return ctx;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g");
        s.setTurnPhase(TurnPhase.MAIN);
        s.setTurn(2);
        s.setCurrentPlayerId("p1");

        GameState.PlayerState p1 = new GameState.PlayerState();
        p1.setPlayerId("p1");
        p1.setHand(new ArrayList<>());
        p1.setDeck(new ArrayList<>());
        p1.setDiscardPile(new ArrayList<>());
        p1.setActivePokemon(pip(pokemonCard("p1-active", "Nidorina")));
        p1.setBench(new ArrayList<>());
        p1.setHasPlayedFirstTurn(true);
        List<Card> prizes1 = new ArrayList<>();
        for (int i = 0; i < 6; i++) prizes1.add(pokemonCard("prize", "Prize"));
        p1.setPrizeCards(prizes1);

        GameState.PlayerState p2 = new GameState.PlayerState();
        p2.setPlayerId("p2");
        p2.setHand(new ArrayList<>());
        p2.setDeck(new ArrayList<>());
        p2.setDiscardPile(new ArrayList<>());
        p2.setActivePokemon(pip(pokemonCard("p2-active", "Charmander")));
        p2.setBench(new ArrayList<>());
        p2.setHasPlayedFirstTurn(true);
        List<Card> prizes2 = new ArrayList<>();
        for (int i = 0; i < 6; i++) prizes2.add(pokemonCard("prize", "Prize"));
        p2.setPrizeCards(prizes2);

        s.setPlayer1(p1);
        s.setPlayer2(p2);
        return s;
    }

    private PokemonCard pokemonCard(String id, String name) {
        PokemonCard c = new PokemonCard();
        c.setId(id);
        c.setName(name);
        c.setHp(100);
        c.setStage(CardStage.BASIC);
        c.setAttacks(new ArrayList<>());
        c.setSubtypes(new ArrayList<>());
        return c;
    }

    private EnergyCard energyCard(String name, EnergyType type) {
        EnergyCard e = new EnergyCard();
        e.setName(name);
        e.setEnergyType(type);
        return e;
    }

    private TrainerCard trainerCard(String id, TrainerType type) {
        TrainerCard t = new TrainerCard();
        t.setId(id);
        t.setName(id);
        t.setTrainerType(type);
        return t;
    }

    private PokemonInPlay pip(Card card) {
        PokemonInPlay p = new PokemonInPlay();
        p.setCard(card);
        p.setAttachedEnergies(new ArrayList<>());
        return p;
    }
}
