package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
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
 * Unit tests for S-series primitives — Batch 10 sv3pt5 141–207.
 */
class EffectsS6Test {

    private EffectRegistry registry;
    private GameState state;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        state = buildState();
        state.setRngSeed(2L);
    }

    // ── Smoke test: REUSE_AS_IS registrations ────────────────────────────────

    @Test
    @DisplayName("batch10_reuseAsIs_registrationSmoke — all REUSE card IDs have registered effects")
    void batch10_reuseAsIs_registrationSmoke() {
        // Pokémon attacks (only attacks with effects — plain attacks are not registered)
        assertTrue(registry.forAttack("sv3pt5-148", "Aqua Slash").isPresent(),     "sv3pt5-148 Aqua Slash");
        assertTrue(registry.forAttack("sv3pt5-166", "Leech Seed").isPresent(),     "sv3pt5-166 Leech Seed");
        assertTrue(registry.forAttack("sv3pt5-167", "Leech Seed").isPresent(),     "sv3pt5-167 Leech Seed");
        assertTrue(registry.forAttack("sv3pt5-168", "Blazing Destruction").isPresent(), "sv3pt5-168 Blazing Destruction");
        assertTrue(registry.forAttack("sv3pt5-169", "Fire Blast").isPresent(),     "sv3pt5-169 Fire Blast");
        assertTrue(registry.forAttack("sv3pt5-170", "Withdraw").isPresent(),       "sv3pt5-170 Withdraw");
        assertTrue(registry.forAttack("sv3pt5-171", "Free Diving").isPresent(),    "sv3pt5-171 Free Diving");
        assertTrue(registry.forAttack("sv3pt5-172", "Leaf Munch").isPresent(),     "sv3pt5-172 Leaf Munch");
        assertTrue(registry.forAttack("sv3pt5-173", "Charge").isPresent(),         "sv3pt5-173 Charge");
        assertTrue(registry.forAttack("sv3pt5-175", "Overthink").isPresent(),      "sv3pt5-175 Overthink");
        assertTrue(registry.forAttack("sv3pt5-176", "Frog Hop").isPresent(),       "sv3pt5-176 Frog Hop");
        assertTrue(registry.forAttack("sv3pt5-177", "Mountain Ramming").isPresent(),"sv3pt5-177 Mountain Ramming");
        assertTrue(registry.forAttack("sv3pt5-178", "Tactful Tangling").isPresent(),"sv3pt5-178 Tactful Tangling");
        assertTrue(registry.forAttack("sv3pt5-180", "Tentacular Return").isPresent(),"sv3pt5-180 Tentacular Return");
        assertTrue(registry.forAttack("sv3pt5-181", "Aqua Slash").isPresent(),     "sv3pt5-181 Aqua Slash");
        assertTrue(registry.forAttack("sv3pt5-183", "Brave Wing").isPresent(),     "sv3pt5-183 Brave Wing");
        assertTrue(registry.forAttack("sv3pt5-183", "Explosive Vortex").isPresent(),"sv3pt5-183 Explosive Vortex");
        assertTrue(registry.forAttack("sv3pt5-185", "Bind Down").isPresent(),      "sv3pt5-185 Bind Down");
        assertTrue(registry.forAttack("sv3pt5-185", "Menacing Fangs").isPresent(), "sv3pt5-185 Menacing Fangs");
        assertTrue(registry.forAttack("sv3pt5-186", "Heat Wave").isPresent(),      "sv3pt5-186 Heat Wave");
        assertTrue(registry.forAttack("sv3pt5-186", "Mirrored Flames").isPresent(),"sv3pt5-186 Mirrored Flames");
        assertTrue(registry.forAttack("sv3pt5-189", "Dynamic Roll").isPresent(),   "sv3pt5-189 Dynamic Roll");
        assertTrue(registry.forAttack("sv3pt5-189", "Rock Blaster").isPresent(),   "sv3pt5-189 Rock Blaster");
        assertTrue(registry.forAttack("sv3pt5-190", "Triple Draw").isPresent(),    "sv3pt5-190 Triple Draw");
        assertTrue(registry.forAttack("sv3pt5-190", "Incessant Punching").isPresent(),"sv3pt5-190 Incessant Punching");
        assertTrue(registry.forAttack("sv3pt5-191", "Heart-Stopping Kiss").isPresent(),"sv3pt5-191 Heart-Stopping Kiss");
        assertTrue(registry.forAttack("sv3pt5-191", "Icy Wind").isPresent(),       "sv3pt5-191 Icy Wind");
        assertTrue(registry.forAttack("sv3pt5-199", "Brave Wing").isPresent(),     "sv3pt5-199 Brave Wing");
        assertTrue(registry.forAttack("sv3pt5-199", "Explosive Vortex").isPresent(),"sv3pt5-199 Explosive Vortex");
        // Trainer alt arts
        assertTrue(registry.forTrainer("sv3pt5-194").isPresent(), "sv3pt5-194 Bill's Transfer alt");
        assertTrue(registry.forTrainer("sv3pt5-195").isPresent(), "sv3pt5-195 Daisy's Help alt");
        assertTrue(registry.forTrainer("sv3pt5-197").isPresent(), "sv3pt5-197 Giovanni's Charisma alt");
        assertTrue(registry.forTrainer("sv3pt5-204").isPresent(), "sv3pt5-204 Giovanni's Charisma alt2");
        assertTrue(registry.forTrainer("sv3pt5-206").isPresent(), "sv3pt5-206 Switch");
    }

    // ── S-4: Bill's Transfer (searchTopNForPokemonToHand) ────────────────────

    @Test
    @DisplayName("S-4 Bill's Transfer: takes all Pokémon from top 8, shuffles rest back")
    void billsTransfer_takesAllPokemonFromTop8() {
        TrainerContext ctx = trainerCtx("sv3pt5-156", "p1");
        PokemonCard poke1 = pokemonCard("pk1", "Bulbasaur");
        PokemonCard poke2 = pokemonCard("pk2", "Charmander");
        EnergyCard energy = basicEnergyCard("Fire Energy", EnergyType.BASIC_FIRE);
        // top 3 of 3: [poke1, energy, poke2]
        state.getPlayer1().getDeck().addAll(List.of(poke1, energy, poke2));

        registry.forTrainer("sv3pt5-156").orElseThrow().apply(ctx);

        List<Card> hand = state.getPlayer1().getHand();
        assertEquals(2, hand.size(), "hand has 2 Pokémon");
        assertTrue(hand.contains(poke1));
        assertTrue(hand.contains(poke2));
        assertEquals(1, state.getPlayer1().getDeck().size(), "non-Pokémon shuffled back");
        assertTrue(state.getPlayer1().getDeck().contains(energy));
    }

    @Test
    @DisplayName("S-4 Bill's Transfer: deck has fewer than 8 cards — handles edge size")
    void billsTransfer_fewerThan8Cards() {
        TrainerContext ctx = trainerCtx("sv3pt5-156", "p1");
        PokemonCard poke = pokemonCard("pk1", "Squirtle");
        state.getPlayer1().getDeck().add(poke);

        registry.forTrainer("sv3pt5-156").orElseThrow().apply(ctx);

        assertEquals(1, state.getPlayer1().getHand().size());
        assertSame(poke, state.getPlayer1().getHand().get(0));
        assertTrue(state.getPlayer1().getDeck().isEmpty());
    }

    @Test
    @DisplayName("S-4 Bill's Transfer: no Pokémon in top 8 — hand unchanged, all shuffled back")
    void billsTransfer_noPokemonInTop8() {
        TrainerContext ctx = trainerCtx("sv3pt5-156", "p1");
        EnergyCard e1 = basicEnergyCard("Water Energy", EnergyType.BASIC_WATER);
        EnergyCard e2 = basicEnergyCard("Fire Energy", EnergyType.BASIC_FIRE);
        state.getPlayer1().getDeck().addAll(List.of(e1, e2));

        registry.forTrainer("sv3pt5-156").orElseThrow().apply(ctx);

        assertTrue(state.getPlayer1().getHand().isEmpty());
        assertEquals(2, state.getPlayer1().getDeck().size());
    }

    // ── Daisy's Help (draw 2) ────────────────────────────────────────────────

    @Test
    @DisplayName("Daisy's Help: draws 2 cards from deck")
    void daisysHelp_draws2Cards() {
        TrainerContext ctx = trainerCtx("sv3pt5-158", "p1");
        PokemonCard c1 = pokemonCard("c1", "Caterpie");
        PokemonCard c2 = pokemonCard("c2", "Metapod");
        PokemonCard c3 = pokemonCard("c3", "Butterfree");
        state.getPlayer1().getDeck().addAll(List.of(c1, c2, c3));

        registry.forTrainer("sv3pt5-158").orElseThrow().apply(ctx);

        assertEquals(2, state.getPlayer1().getHand().size());
        assertSame(c1, state.getPlayer1().getHand().get(0));
        assertSame(c2, state.getPlayer1().getHand().get(1));
        assertEquals(1, state.getPlayer1().getDeck().size());
    }

    // ── S-5: Energy Sticker (flipCoinAttachBasicEnergyFromDiscardToBenched) ──

    @Test
    @DisplayName("S-5 Energy Sticker: heads flip — Basic Energy from discard attached to bench slot 0")
    void energySticker_heads_attachesToBench() {
        CoinFlipper heads = forcedFlipper(true);
        TrainerContext ctx = trainerCtxWithFlipperAndBench("sv3pt5-159", "p1", heads, 0);
        EnergyCard water = basicEnergyCard("Water Energy", EnergyType.BASIC_WATER);
        state.getPlayer1().getDiscardPile().add(water);
        PokemonInPlay benched = pip(pokemonCard("b1", "Squirtle"));
        state.getPlayer1().getBench().add(benched);

        registry.forTrainer("sv3pt5-159").orElseThrow().apply(ctx);

        assertEquals(1, benched.getAttachedEnergies().size());
        assertSame(water, benched.getAttachedEnergies().get(0));
        assertTrue(state.getPlayer1().getDiscardPile().isEmpty());
    }

    @Test
    @DisplayName("S-5 Energy Sticker: tails flip — no attachment")
    void energySticker_tails_noAttach() {
        CoinFlipper tails = forcedFlipper(false);
        TrainerContext ctx = trainerCtxWithFlipperAndBench("sv3pt5-159", "p1", tails, 0);
        EnergyCard water = basicEnergyCard("Water Energy", EnergyType.BASIC_WATER);
        state.getPlayer1().getDiscardPile().add(water);
        PokemonInPlay benched = pip(pokemonCard("b1", "Squirtle"));
        state.getPlayer1().getBench().add(benched);

        registry.forTrainer("sv3pt5-159").orElseThrow().apply(ctx);

        assertTrue(benched.getAttachedEnergies().isEmpty());
        assertEquals(1, state.getPlayer1().getDiscardPile().size());
    }

    @Test
    @DisplayName("S-5 Energy Sticker: heads but no Basic Energy in discard — no-op")
    void energySticker_noEnergyInDiscard_noOp() {
        CoinFlipper heads = forcedFlipper(true);
        TrainerContext ctx = trainerCtxWithFlipperAndBench("sv3pt5-159", "p1", heads, 0);
        PokemonInPlay benched = pip(pokemonCard("b1", "Squirtle"));
        state.getPlayer1().getBench().add(benched);

        assertDoesNotThrow(() -> registry.forTrainer("sv3pt5-159").orElseThrow().apply(ctx));
        assertTrue(benched.getAttachedEnergies().isEmpty());
    }

    // ── S-6: Giovanni's Charisma ─────────────────────────────────────────────

    @Test
    @DisplayName("S-6 Giovanni's Charisma: takes opponent's energy, attaches own energy to own Active")
    void giovanniCharisma_takesOppEnergy_attachesOwn() {
        TrainerContext ctx = trainerCtx("sv3pt5-161", "p1");
        EnergyCard oppEnergy = basicEnergyCard("Fire Energy", EnergyType.BASIC_FIRE);
        state.getPlayer2().getActivePokemon().getAttachedEnergies().add(oppEnergy);
        EnergyCard ownEnergy = basicEnergyCard("Water Energy", EnergyType.BASIC_WATER);
        state.getPlayer1().getHand().add(ownEnergy);

        registry.forTrainer("sv3pt5-161").orElseThrow().apply(ctx);

        // Opponent's energy moved to their hand
        assertTrue(state.getPlayer2().getActivePokemon().getAttachedEnergies().isEmpty());
        assertEquals(1, state.getPlayer2().getHand().size());
        assertSame(oppEnergy, state.getPlayer2().getHand().get(0));
        // Own energy attached to own Active
        assertEquals(1, state.getPlayer1().getActivePokemon().getAttachedEnergies().size());
        assertSame(ownEnergy, state.getPlayer1().getActivePokemon().getAttachedEnergies().get(0));
        assertTrue(state.getPlayer1().getHand().isEmpty());
    }

    @Test
    @DisplayName("S-6 Giovanni's Charisma: opponent Active has no energy — no-op (own energy not taken)")
    void giovanniCharisma_oppNoEnergy_noOp() {
        TrainerContext ctx = trainerCtx("sv3pt5-161", "p1");
        EnergyCard ownEnergy = basicEnergyCard("Water Energy", EnergyType.BASIC_WATER);
        state.getPlayer1().getHand().add(ownEnergy);

        registry.forTrainer("sv3pt5-161").orElseThrow().apply(ctx);

        // Own energy stays in hand (conditional: "If you do")
        assertEquals(1, state.getPlayer1().getHand().size());
        assertTrue(state.getPlayer1().getActivePokemon().getAttachedEnergies().isEmpty());
        assertTrue(state.getPlayer2().getHand().isEmpty());
    }

    @Test
    @DisplayName("S-6 Giovanni's Charisma: opp energy taken but own hand has no Basic Energy — energy not attached")
    void giovanniCharisma_ownNoEnergy_takesOppOnly() {
        TrainerContext ctx = trainerCtx("sv3pt5-161", "p1");
        EnergyCard oppEnergy = basicEnergyCard("Lightning Energy", EnergyType.BASIC_LIGHTNING);
        state.getPlayer2().getActivePokemon().getAttachedEnergies().add(oppEnergy);
        // No energy in p1 hand

        registry.forTrainer("sv3pt5-161").orElseThrow().apply(ctx);

        assertTrue(state.getPlayer2().getActivePokemon().getAttachedEnergies().isEmpty());
        assertSame(oppEnergy, state.getPlayer2().getHand().get(0));
        assertTrue(state.getPlayer1().getActivePokemon().getAttachedEnergies().isEmpty());
    }

    // ── S-3: Protective Goggles (suppressesHolderWeakness) ───────────────────

    @Test
    @DisplayName("S-3 Protective Goggles: passive.suppressesHolderWeakness() returns true")
    void protectiveGoggles_suppressesHolderWeakness() {
        PassiveEffect effect = registry.forPassive("sv3pt5-164").orElseThrow();
        AttackContext ctx = buildCtx("atk", "Attacker", "p1", "def", "Defender", "p2");
        assertTrue(effect.suppressesHolderWeakness(ctx));
    }

    @Test
    @DisplayName("S-3 Protective Goggles: resistanceStillApplied — suppressesAllyWeakness returns false")
    void protectiveGoggles_doesNotSuppressResistance() {
        PassiveEffect effect = registry.forPassive("sv3pt5-164").orElseThrow();
        AttackContext ctx = buildCtx("atk", "Attacker", "p1", "def", "Defender", "p2");
        // Goggles only targets weakness, not resistance
        assertFalse(effect.ignoresDefenderResistance(ctx));
    }

    // ── S-4-P2: Rigid Band (modifyIncomingDamage Stage 1 only) ──────────────

    @Test
    @DisplayName("S-4-P2 Rigid Band: Stage 1 defender takes 30 less damage")
    void rigidBand_stage1_reduces30() {
        PassiveEffect effect = registry.forPassive("sv3pt5-165").orElseThrow();
        AttackContext ctx = buildCtxWithStage("atk", "Attacker", "p1", "def", "Charmeleon", "p2", CardStage.STAGE_1);
        assertEquals(70, effect.modifyIncomingDamage(100, ctx));
    }

    @Test
    @DisplayName("S-4-P2 Rigid Band: Basic Pokémon defender — no reduction")
    void rigidBand_basicPokemon_noReduction() {
        PassiveEffect effect = registry.forPassive("sv3pt5-165").orElseThrow();
        AttackContext ctx = buildCtx("atk", "Attacker", "p1", "def", "Charmander", "p2");
        assertEquals(100, effect.modifyIncomingDamage(100, ctx));
    }

    @Test
    @DisplayName("S-4-P2 Rigid Band: Stage 2 defender — no reduction")
    void rigidBand_stage2_noReduction() {
        PassiveEffect effect = registry.forPassive("sv3pt5-165").orElseThrow();
        AttackContext ctx = buildCtxWithStage("atk", "Attacker", "p1", "def", "Charizard", "p2", CardStage.STAGE_2);
        assertEquals(100, effect.modifyIncomingDamage(100, ctx));
    }

    @Test
    @DisplayName("S-4-P2 Rigid Band: damage reduced, minimum 0 even if reduction exceeds damage")
    void rigidBand_stage1_minimumZero() {
        PassiveEffect effect = registry.forPassive("sv3pt5-165").orElseThrow();
        AttackContext ctx = buildCtxWithStage("atk", "Attacker", "p1", "def", "Charmeleon", "p2", CardStage.STAGE_1);
        assertEquals(0, effect.modifyIncomingDamage(20, ctx));
    }

    // ── sv3pt5-206 Switch ────────────────────────────────────────────────────

    @Test
    @DisplayName("sv3pt5-206 Switch: swaps own active with bench slot 0")
    void switch_swapsActiveWithBench() {
        TrainerContext ctx = trainerCtxWithFlipperAndBench("sv3pt5-206", "p1", new CoinFlipper(), 0);
        PokemonInPlay originalActive = state.getPlayer1().getActivePokemon();
        PokemonInPlay benched = pip(pokemonCard("b1", "Squirtle"));
        state.getPlayer1().getBench().add(benched);

        registry.forTrainer("sv3pt5-206").orElseThrow().apply(ctx);

        assertSame(benched, state.getPlayer1().getActivePokemon());
        assertTrue(state.getPlayer1().getBench().contains(originalActive));
    }

    // ── Dragonair sv3pt5-148: cantAttackOnSelf ───────────────────────────────

    @Test
    @DisplayName("Dragonair sv3pt5-148 Aqua Slash: sets cantAttackNextTurn flag on attacker")
    void dragonair148_aquaSlash_cantAttackNextTurn() {
        AttackContext ctx = buildCtx("sv3pt5-148", "Dragonair", "p1", "def", "Tentacool", "p2");

        registry.forAttack("sv3pt5-148", "Aqua Slash").ifPresent(e -> e.applyAfterDamage(ctx));

        assertTrue(ctx.getAttacker().isCantAttackNextTurn());
    }

    // ── Jynx ex sv3pt5-191: Icy Wind applies sleep ───────────────────────────

    @Test
    @DisplayName("Jynx ex sv3pt5-191 Icy Wind: applies ASLEEP to opponent's Active")
    void jynxEx191_icyWind_sleeps() {
        AttackContext ctx = buildCtx("sv3pt5-191", "Jynx ex", "p1", "def", "Magmar", "p2");

        registry.forAttack("sv3pt5-191", "Icy Wind").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(
                ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition.ASLEEP,
                ctx.getDefender().getStatusConditions().getExclusiveCondition());
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private AttackContext buildCtx(String atkId, String atkName, String atkPlayer,
                                    String defId, String defName, String defPlayer) {
        return buildCtxWithStage(atkId, atkName, atkPlayer, defId, defName, defPlayer, CardStage.BASIC);
    }

    private AttackContext buildCtxWithStage(String atkId, String atkName, String atkPlayer,
                                             String defId, String defName, String defPlayer,
                                             CardStage defStage) {
        PokemonCard atkCard = pokemonCard(atkId, atkName);
        PokemonCard defCard = pokemonCard(defId, defName);
        defCard.setStage(defStage);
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
        CoinFlipper flipper = new CoinFlipper();
        StatusEffectManager statusMgr = new StatusEffectManager(flipper, registry);

        AttackContext ctx = new AttackContext(state, atkPlayer, 0, e -> {}, calc,
                statusMgr, flipper, new EnergyCostMatcher(), ko);
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setAttack(attack);
        ctx.setEffectRegistry(registry);
        return ctx;
    }

    private TrainerContext trainerCtx(String cardId, String playerId) {
        TrainerCard card = trainerCard(cardId, TrainerType.SUPPORTER);
        return new TrainerContext(state, card, playerId, new CoinFlipper());
    }

    private TrainerContext trainerCtxWithFlipperAndBench(String cardId, String playerId,
                                                          CoinFlipper flipper, int benchIndex) {
        TrainerCard card = trainerCard(cardId, TrainerType.ITEM);
        return new TrainerContext(state, card, playerId, flipper, benchIndex);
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
        p1.setPrizeCards(prizeList(6));

        GameState.PlayerState p2 = new GameState.PlayerState();
        p2.setPlayerId("p2");
        p2.setHand(new ArrayList<>());
        p2.setDeck(new ArrayList<>());
        p2.setDiscardPile(new ArrayList<>());
        p2.setActivePokemon(pip(pokemonCard("p2-active", "Charmander")));
        p2.setBench(new ArrayList<>());
        p2.setHasPlayedFirstTurn(true);
        p2.setPrizeCards(prizeList(6));

        s.setPlayer1(p1);
        s.setPlayer2(p2);
        return s;
    }

    private List<Card> prizeList(int n) {
        List<Card> prizes = new ArrayList<>();
        for (int i = 0; i < n; i++) prizes.add(pokemonCard("prize-" + i, "Prize"));
        return prizes;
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

    private EnergyCard basicEnergyCard(String name, EnergyType type) {
        EnergyCard e = new EnergyCard();
        e.setId(name.toLowerCase().replace(" ", "-"));
        e.setName(name);
        e.setSupertype("Energy");
        e.setSubtypes(List.of("Basic"));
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

    private CoinFlipper forcedFlipper(boolean result) {
        CoinFlipper f = mock(CoinFlipper.class);
        when(f.flip(any())).thenReturn(result);
        return f;
    }
}
