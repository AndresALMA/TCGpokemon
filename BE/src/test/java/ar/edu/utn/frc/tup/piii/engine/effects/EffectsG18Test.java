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
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for G18 effects: Batch 11 — xy1 BLOCKED card resolution.
 */
class EffectsG18Test {

    private EffectRegistry registry;
    private GameState state;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;
    private List<GameEvent> events;
    private CoinFlipper flipper;
    private StatusEffectManager statusMgr;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        flipper = new CoinFlipper();
        statusMgr = new StatusEffectManager(flipper);
        events = new ArrayList<>();
        state = buildState();
        attacker = pokemon("xy1-attacker", "p1");
        defender = pokemon("xy1-defender", "p2");
        state.getPlayer1().setActivePokemon(attacker);
        state.getPlayer2().setActivePokemon(defender);
    }

    // ── xy1-4 Kakuna: Harden ────────────────────────────────────────────────

    @Test
    @DisplayName("Harden (xy1-4) — sets preventAllIncomingDamageNextTurn on attacker")
    void harden_setsPreventAllDamageFlag() {
        applyAfterDamage("xy1-4", "Harden", "0", 0L);
        assertTrue(attacker.isPreventAllIncomingDamageNextTurn());
    }

    @Test
    @DisplayName("Harden (xy1-4) — defender unaffected")
    void harden_defenderUnaffected() {
        applyAfterDamage("xy1-4", "Harden", "0", 0L);
        assertFalse(defender.isPreventAllIncomingDamageNextTurn());
    }

    // ── xy1-5 Beedrill: Flash Needle ────────────────────────────────────────

    @Test
    @DisplayName("Flash Needle (xy1-5) — all 3 heads: damage = 120, defender Burned and Confused")
    void flashNeedle_allHeads_burnAndConfuse() {
        long seed = seedForNConsecutiveHeads(3);
        state.setRngSeed(seed);
        AttackContext ctx = buildCtx("xy1-5", "Flash Needle", "40×");
        registry.forAttack("xy1-5", "Flash Needle").ifPresent(e -> {
            e.modifyDamage(ctx);
            e.applyAfterDamage(ctx);
        });
        assertEquals(120, ctx.getBaseDamageOverride());
        assertTrue(defender.getStatusConditions().isBurned());
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Flash Needle (xy1-5) — 1 head: damage = 40, no status applied")
    void flashNeedle_oneHead_noBurnNoConfuse() {
        long seed = seedForExactly1HeadIn3();
        state.setRngSeed(seed);
        AttackContext ctx = buildCtx("xy1-5", "Flash Needle", "40×");
        registry.forAttack("xy1-5", "Flash Needle").ifPresent(e -> {
            e.modifyDamage(ctx);
            e.applyAfterDamage(ctx);
        });
        assertEquals(40, ctx.getBaseDamageOverride());
        assertFalse(defender.getStatusConditions().isBurned());
        assertNull(defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Flash Needle (xy1-5) — 0 heads: damage = 0, no status")
    void flashNeedle_noHeads_zeroDamage() {
        long seed = seedForZeroHeadsIn3();
        state.setRngSeed(seed);
        AttackContext ctx = buildCtx("xy1-5", "Flash Needle", "40×");
        registry.forAttack("xy1-5", "Flash Needle").ifPresent(e -> {
            e.modifyDamage(ctx);
            e.applyAfterDamage(ctx);
        });
        assertEquals(0, ctx.getBaseDamageOverride());
        assertFalse(defender.getStatusConditions().isBurned());
    }

    // ── xy1-18 Skiddo: Lead ─────────────────────────────────────────────────

    @Test
    @DisplayName("Lead (xy1-18) — heads: Supporter moved from deck to hand")
    void lead_heads_supporterInHand() {
        TrainerCard supporter = supporter("Professor Sycamore");
        state.getPlayer1().getDeck().add(supporter);
        applyAfterDamage("xy1-18", "Lead", "0", seedProducingHeads());
        assertTrue(state.getPlayer1().getHand().contains(supporter));
        assertFalse(state.getPlayer1().getDeck().contains(supporter));
    }

    @Test
    @DisplayName("Lead (xy1-18) — tails: hand unchanged")
    void lead_tails_handUnchanged() {
        TrainerCard supporter = supporter("Professor Sycamore");
        state.getPlayer1().getDeck().add(supporter);
        applyAfterDamage("xy1-18", "Lead", "0", seedProducingTails());
        assertFalse(state.getPlayer1().getHand().contains(supporter));
    }

    @Test
    @DisplayName("Lead (xy1-18) — heads, no Supporter in deck: no-op")
    void lead_heads_noSupporterInDeck_noOp() {
        applyAfterDamage("xy1-18", "Lead", "0", seedProducingHeads());
        assertTrue(state.getPlayer1().getHand().isEmpty());
    }

    // ── xy1-21 Magcargo: Magma Mantle ───────────────────────────────────────

    @Test
    @DisplayName("Magma Mantle (xy1-21) — top card is Fire Energy: attached to attacker")
    void magmaMantle_fireEnergyOnTop_attachedToSelf() {
        EnergyCard fire = energy("Fire Energy", EnergyType.BASIC_FIRE);
        state.getPlayer1().getDeck().add(0, fire);
        applyAfterDamage("xy1-21", "Magma Mantle", "30", 0L);
        assertTrue(attacker.getAttachedEnergies().contains(fire));
        assertFalse(state.getPlayer1().getDiscardPile().contains(fire));
    }

    @Test
    @DisplayName("Magma Mantle (xy1-21) — top card is non-Fire: discarded")
    void magmaMantle_nonFireOnTop_discarded() {
        PokemonCard nonEnergy = pokemonCard("Slugma");
        state.getPlayer1().getDeck().add(0, nonEnergy);
        applyAfterDamage("xy1-21", "Magma Mantle", "30", 0L);
        assertTrue(attacker.getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer1().getDiscardPile().contains(nonEnergy));
    }

    @Test
    @DisplayName("Magma Mantle (xy1-21) — empty deck: no-op")
    void magmaMantle_emptyDeck_noOp() {
        applyAfterDamage("xy1-21", "Magma Mantle", "30", 0L);
        assertTrue(attacker.getAttachedEnergies().isEmpty());
    }

    // ── xy1-28 Talonflame: Devastating Wind ─────────────────────────────────

    @Test
    @DisplayName("Devastating Wind (xy1-28) — opponent hand cleared and receives 4 cards")
    void devastatingWind_opponentHandClearedAndDraws4() {
        for (int i = 0; i < 5; i++) state.getPlayer2().getHand().add(pokemonCard("Hand" + i));
        for (int i = 0; i < 10; i++) state.getPlayer2().getDeck().add(pokemonCard("Deck" + i));
        applyAfterDamage("xy1-28", "Devastating Wind", "0", 0L);
        assertEquals(4, state.getPlayer2().getHand().size());
    }

    @Test
    @DisplayName("Devastating Wind (xy1-28) — old hand cards are in deck after shuffle")
    void devastatingWind_oldHandCardsInDeck() {
        PokemonCard handCard = pokemonCard("HandPokemon");
        state.getPlayer2().getHand().add(handCard);
        for (int i = 0; i < 10; i++) state.getPlayer2().getDeck().add(pokemonCard("Deck" + i));
        applyAfterDamage("xy1-28", "Devastating Wind", "0", 0L);
        // hand card is now either in deck or in new hand (drawn back)
        boolean inDeckOrHand = state.getPlayer2().getDeck().contains(handCard)
                || state.getPlayer2().getHand().contains(handCard);
        assertTrue(inDeckOrHand);
    }

    @Test
    @DisplayName("Devastating Wind (xy1-28) — draws fewer if deck has < 4 cards total")
    void devastatingWind_smallDeck_drawsWhatAvailable() {
        state.getPlayer2().getHand().add(pokemonCard("OldCard"));
        state.getPlayer2().getDeck().add(pokemonCard("Deck1"));
        applyAfterDamage("xy1-28", "Devastating Wind", "0", 0L);
        // total pool = 2 cards (1 old hand + 1 deck), draws min(4, pool)
        assertTrue(state.getPlayer2().getHand().size() <= 2);
    }

    // ── xy1-34 Starmie: Core Splash ─────────────────────────────────────────

    @Test
    @DisplayName("Core Splash (xy1-34) — Psychic Energy attached: +20 bonus damage")
    void coreSplash_psychicEnergyAttached_plus20() {
        attacker.setAttachedEnergies(new ArrayList<>(List.of(energy("Psychic Energy", EnergyType.BASIC_PSYCHIC))));
        AttackContext ctx = buildCtx("xy1-34", "Core Splash", "60");
        registry.forAttack("xy1-34", "Core Splash").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(20, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Core Splash (xy1-34) — no Psychic Energy: no bonus")
    void coreSplash_noPsychicEnergy_noBonus() {
        attacker.setAttachedEnergies(new ArrayList<>(List.of(energy("Water Energy", EnergyType.BASIC_WATER))));
        AttackContext ctx = buildCtx("xy1-34", "Core Splash", "60");
        registry.forAttack("xy1-34", "Core Splash").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
    }

    // ── xy1-60 Rhyhorn: Dig Out ─────────────────────────────────────────────

    @Test
    @DisplayName("Dig Out (xy1-60) — top card is Fighting Energy: attached to attacker")
    void digOut_fightingEnergyOnTop_attachedToSelf() {
        EnergyCard fighting = energy("Fighting Energy", EnergyType.BASIC_FIGHTING);
        state.getPlayer1().getDeck().add(0, fighting);
        applyAfterDamage("xy1-60", "Dig Out", "10", 0L);
        assertTrue(attacker.getAttachedEnergies().contains(fighting));
        assertFalse(state.getPlayer1().getDiscardPile().contains(fighting));
    }

    @Test
    @DisplayName("Dig Out (xy1-60) — top card is non-Fighting: discarded")
    void digOut_nonFightingOnTop_discarded() {
        EnergyCard waterEnergy = energy("Water Energy", EnergyType.BASIC_WATER);
        state.getPlayer1().getDeck().add(0, waterEnergy);
        applyAfterDamage("xy1-60", "Dig Out", "10", 0L);
        assertTrue(attacker.getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer1().getDiscardPile().contains(waterEnergy));
    }

    // ── xy1-61 Rhydon: Mad Mountain ─────────────────────────────────────────

    @Test
    @DisplayName("Mad Mountain (xy1-61) — both heads: 5 cards milled from opponent's deck")
    void madMountain_bothHeads_mill5() {
        for (int i = 0; i < 8; i++) state.getPlayer2().getDeck().add(pokemonCard("D" + i));
        long seed = seedForNConsecutiveHeads(2);
        applyAfterDamage("xy1-61", "Mad Mountain", "0", seed);
        assertEquals(5, state.getPlayer2().getDiscardPile().size());
        assertEquals(3, state.getPlayer2().getDeck().size());
    }

    @Test
    @DisplayName("Mad Mountain (xy1-61) — not both heads: no mill")
    void madMountain_notBothHeads_noMill() {
        for (int i = 0; i < 8; i++) state.getPlayer2().getDeck().add(pokemonCard("D" + i));
        long seed = seedForAtLeastOneTailsIn2();
        applyAfterDamage("xy1-61", "Mad Mountain", "0", seed);
        assertEquals(0, state.getPlayer2().getDiscardPile().size());
    }

    // ── xy1-64 Solrock: Cosmic Spin ─────────────────────────────────────────

    @Test
    @DisplayName("Cosmic Spin (xy1-64) — Lunatone on bench: +30 bonus damage")
    void cosmicSpin_lunatoneOnBench_plus30() {
        PokemonInPlay lunatone = pokemon("lunatone", "p1");
        lunatone.getCard().setName("Lunatone");
        state.getPlayer1().getBench().add(lunatone);
        AttackContext ctx = buildCtx("xy1-64", "Cosmic Spin", "10");
        registry.forAttack("xy1-64", "Cosmic Spin").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(30, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Cosmic Spin (xy1-64) — no Lunatone on bench: no bonus")
    void cosmicSpin_noLunatone_noBonus() {
        AttackContext ctx = buildCtx("xy1-64", "Cosmic Spin", "10");
        registry.forAttack("xy1-64", "Cosmic Spin").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage());
    }

    // ── xy1-72 Zorua: Nasty Plot ─────────────────────────────────────────────

    @Test
    @DisplayName("Nasty Plot (xy1-72) — moves 1 card from deck to hand")
    void nastyPlot_movesOneCardFromDeckToHand() {
        PokemonCard card = pokemonCard("SomeCard");
        state.getPlayer1().getDeck().add(card);
        applyAfterDamage("xy1-72", "Nasty Plot", "0", 0L);
        assertTrue(state.getPlayer1().getHand().contains(card));
        assertFalse(state.getPlayer1().getDeck().contains(card));
    }

    @Test
    @DisplayName("Nasty Plot (xy1-72) — empty deck: hand unchanged")
    void nastyPlot_emptyDeck_noOp() {
        applyAfterDamage("xy1-72", "Nasty Plot", "0", 0L);
        assertTrue(state.getPlayer1().getHand().isEmpty());
    }

    // ── xy1-77 Malamar: Mental Panic and Puncture ────────────────────────────

    @Test
    @DisplayName("Mental Panic (xy1-77) — defender becomes Confused")
    void mentalPanic_defenderConfused() {
        applyAfterDamage("xy1-77", "Mental Panic", "30", 0L);
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                defender.getStatusConditions().getExclusiveCondition());
    }

    @Test
    @DisplayName("Puncture (xy1-77) — sets ignoreResistance flag on ctx")
    void puncture_setsIgnoreResistance() {
        AttackContext ctx = buildCtx("xy1-77", "Puncture", "70");
        registry.forAttack("xy1-77", "Puncture").ifPresent(e -> e.modifyDamage(ctx));
        assertTrue(ctx.isIgnoreResistance());
    }

    // ── xy1-78 Yveltal: Oblivion Wing ────────────────────────────────────────

    @Test
    @DisplayName("Oblivion Wing (xy1-78) — attaches Darkness Energy from discard to bench Pokémon")
    void oblivionWing_attachesDarknessEnergyToBench() {
        EnergyCard dark = energy("Darkness Energy", EnergyType.BASIC_DARKNESS);
        state.getPlayer1().getDiscardPile().add(dark);
        PokemonInPlay benched = pokemon("xy1-bench", "p1");
        state.getPlayer1().getBench().add(benched);
        AttackContext ctx = buildCtx("xy1-78", "Oblivion Wing", "30");
        ctx.setAttackTargetBenchIndex(0);
        registry.forAttack("xy1-78", "Oblivion Wing").ifPresent(e -> e.applyAfterDamage(ctx));
        assertTrue(benched.getAttachedEnergies().contains(dark));
        assertFalse(state.getPlayer1().getDiscardPile().contains(dark));
    }

    @Test
    @DisplayName("Oblivion Wing (xy1-78) — no Darkness Energy in discard: no-op")
    void oblivionWing_noEnergyInDiscard_noOp() {
        PokemonInPlay benched = pokemon("xy1-bench", "p1");
        state.getPlayer1().getBench().add(benched);
        AttackContext ctx = buildCtx("xy1-78", "Oblivion Wing", "30");
        ctx.setAttackTargetBenchIndex(0);
        registry.forAttack("xy1-78", "Oblivion Wing").ifPresent(e -> e.applyAfterDamage(ctx));
        assertTrue(benched.getAttachedEnergies().isEmpty());
    }

    // ── xy1-96 Xerneas: Geomancy ─────────────────────────────────────────────

    @Test
    @DisplayName("Geomancy (xy1-96) — attaches Fairy Energy from deck to first bench target")
    void geomancy_attachesFairyToFirstTarget() {
        EnergyCard fairy = energy("Fairy Energy", EnergyType.BASIC_FAIRY);
        state.getPlayer1().getDeck().add(fairy);
        PokemonInPlay bench0 = pokemon("bench0", "p1");
        state.getPlayer1().getBench().add(bench0);
        AttackContext ctx = buildCtx("xy1-96", "Geomancy", "0");
        ctx.setAttackTargetBenchIndex(0);
        registry.forAttack("xy1-96", "Geomancy").ifPresent(e -> e.applyAfterDamage(ctx));
        assertTrue(bench0.getAttachedEnergies().contains(fairy));
        assertFalse(state.getPlayer1().getDeck().contains(fairy));
    }

    @Test
    @DisplayName("Geomancy (xy1-96) — attaches Fairy Energy to both targets from deck")
    void geomancy_attachesFairyToBothTargets() {
        EnergyCard fairy1 = energy("Fairy Energy", EnergyType.BASIC_FAIRY);
        EnergyCard fairy2 = energy("Fairy Energy", EnergyType.BASIC_FAIRY);
        state.getPlayer1().getDeck().addAll(List.of(fairy1, fairy2));
        PokemonInPlay bench0 = pokemon("bench0", "p1");
        PokemonInPlay bench1 = pokemon("bench1", "p1");
        state.getPlayer1().getBench().addAll(List.of(bench0, bench1));
        AttackContext ctx = buildCtx("xy1-96", "Geomancy", "0");
        ctx.setAttackTargetBenchIndex(0);
        ctx.setAttackSecondTargetBenchIndex(1);
        registry.forAttack("xy1-96", "Geomancy").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(1, bench0.getAttachedEnergies().size());
        assertEquals(1, bench1.getAttachedEnergies().size());
        assertTrue(state.getPlayer1().getDeck().isEmpty());
    }

    @Test
    @DisplayName("Geomancy (xy1-96) — no Fairy Energy in deck: no-op")
    void geomancy_noFairyInDeck_noOp() {
        PokemonInPlay bench0 = pokemon("bench0", "p1");
        state.getPlayer1().getBench().add(bench0);
        AttackContext ctx = buildCtx("xy1-96", "Geomancy", "0");
        ctx.setAttackTargetBenchIndex(0);
        registry.forAttack("xy1-96", "Geomancy").ifPresent(e -> e.applyAfterDamage(ctx));
        assertTrue(bench0.getAttachedEnergies().isEmpty());
    }

    // ── xy1-111 Bunnelby: Dig ────────────────────────────────────────────────

    @Test
    @DisplayName("Dig (xy1-111) — heads: sets preventAllIncomingDamageNextTurn on attacker")
    void dig111_heads_setsPreventFlag() {
        applyAfterDamage("xy1-111", "Dig", "10", seedProducingHeads());
        assertTrue(attacker.isPreventAllIncomingDamageNextTurn());
    }

    @Test
    @DisplayName("Dig (xy1-111) — tails: flag not set")
    void dig111_tails_noFlag() {
        applyAfterDamage("xy1-111", "Dig", "10", seedProducingTails());
        assertFalse(attacker.isPreventAllIncomingDamageNextTurn());
    }

    // ── xy1-112 Diggersby: Pickup and Dig ────────────────────────────────────

    @Test
    @DisplayName("Pickup (xy1-112) — moves up to 2 Item cards from discard to hand")
    void pickup_moves2ItemsToHand() {
        TrainerCard item1 = item("Poké Ball");
        TrainerCard item2 = item("Potion");
        TrainerCard supporter = supporter("Professor Sycamore");
        state.getPlayer1().getDiscardPile().addAll(List.of(item1, item2, supporter));
        applyAfterDamage("xy1-112", "Pickup", "0", 0L);
        assertTrue(state.getPlayer1().getHand().contains(item1));
        assertTrue(state.getPlayer1().getHand().contains(item2));
        assertFalse(state.getPlayer1().getHand().contains(supporter));
    }

    @Test
    @DisplayName("Pickup (xy1-112) — fewer than 2 Items in discard: moves what is available")
    void pickup_fewerThan2Items_movesAll() {
        TrainerCard item1 = item("Potion");
        state.getPlayer1().getDiscardPile().add(item1);
        applyAfterDamage("xy1-112", "Pickup", "0", 0L);
        assertTrue(state.getPlayer1().getHand().contains(item1));
    }

    @Test
    @DisplayName("Dig (xy1-112) — heads: sets preventAllIncomingDamageNextTurn")
    void dig112_heads_setsPreventFlag() {
        applyAfterDamage("xy1-112", "Dig", "50", seedProducingHeads());
        assertTrue(attacker.isPreventAllIncomingDamageNextTurn());
    }

    @Test
    @DisplayName("Dig (xy1-112) — tails: flag not set")
    void dig112_tails_noFlag() {
        applyAfterDamage("xy1-112", "Dig", "50", seedProducingTails());
        assertFalse(attacker.isPreventAllIncomingDamageNextTurn());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void applyAfterDamage(String cardId, String attackName, String damage, long seed) {
        state.setRngSeed(seed);
        AttackContext ctx = buildCtx(cardId, attackName, damage);
        registry.forAttack(cardId, attackName).ifPresent(e -> e.applyAfterDamage(ctx));
    }

    private AttackContext buildCtx(String cardId, String attackName, String damage) {
        AttackContext ctx = new AttackContext(state, "p1", 0, events::add,
                new DamageCalculator(), statusMgr, flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(new Attack(attackName, damage, List.of(), ""));
        return ctx;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g18");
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

    private PokemonInPlay pokemon(String cardId, String ownerId) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName("Pokémon");
        card.setHp(100);
        card.setTypes(List.of("Normal"));
        card.setSupertype("Pokémon");
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private PokemonCard pokemonCard(String name) {
        PokemonCard pc = new PokemonCard();
        pc.setId(name.toLowerCase().replace(" ", "-"));
        pc.setName(name);
        pc.setSupertype("Pokémon");
        return pc;
    }

    private EnergyCard energy(String name, EnergyType type) {
        EnergyCard e = new EnergyCard();
        e.setId(name.toLowerCase().replace(" ", "-") + "-" + type.name());
        e.setName(name);
        e.setSupertype("Energy");
        e.setEnergyType(type);
        return e;
    }

    private TrainerCard supporter(String name) {
        TrainerCard tc = new TrainerCard();
        tc.setId(name.toLowerCase().replace(" ", "-"));
        tc.setName(name);
        tc.setSupertype("Trainer");
        tc.setTrainerType(TrainerType.SUPPORTER);
        return tc;
    }

    private TrainerCard item(String name) {
        TrainerCard tc = new TrainerCard();
        tc.setId(name.toLowerCase().replace(" ", "-"));
        tc.setName(name);
        tc.setSupertype("Trainer");
        tc.setTrainerType(TrainerType.ITEM);
        return tc;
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

    /** Returns a seed where the first n consecutive flips are all heads. */
    private long seedForNConsecutiveHeads(int n) {
        outer:
        for (long s = 0L; s < 1_000_000L; s++) {
            for (int i = 0; i < n; i++) {
                if (!murmur3Flip(s + i)) continue outer;
            }
            return s;
        }
        throw new IllegalStateException("No all-heads seed found for n=" + n);
    }

    /** Returns a seed where exactly 1 of the first 3 flips is heads. */
    private long seedForExactly1HeadIn3() {
        for (long s = 0L; s < 1_000_000L; s++) {
            boolean f1 = murmur3Flip(s);
            boolean f2 = murmur3Flip(s + 1);
            boolean f3 = murmur3Flip(s + 2);
            if ((!f1 && !f2 && f3) || (!f1 && f2 && !f3) || (f1 && !f2 && !f3)) return s;
        }
        throw new IllegalStateException("No exactly-1-head-in-3 seed found");
    }

    /** Returns a seed where all 3 of the first flips are tails. */
    private long seedForZeroHeadsIn3() {
        for (long s = 0L; s < 1_000_000L; s++) {
            if (!murmur3Flip(s) && !murmur3Flip(s + 1) && !murmur3Flip(s + 2)) return s;
        }
        throw new IllegalStateException("No all-tails-in-3 seed found");
    }

    /** Returns a seed where at least one of the first 2 flips is tails. */
    private long seedForAtLeastOneTailsIn2() {
        for (long s = 0L; s < 1_000_000L; s++) {
            if (!murmur3Flip(s) || !murmur3Flip(s + 1)) return s;
        }
        throw new IllegalStateException("No at-least-one-tails-in-2 seed found");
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
