package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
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
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for G24 effects: Batch 17 — sv3pt5 attack-only certifications.
 * Primitives:
 *   G24-P-1: bonusDamagePerOpponentBenchedCount   (Alakazam ex Mind Jack)
 *   G24-P-2: damageBenchTargetIfHasCounters        (Zapdos ex Multishot Lightning)
 *   G24-P-3: confuseAndPoison                      (Venusaur ex Dangerous Toxwhip)
 *   G24-P-4: baseDamageTimesOpponentHandTrainerCount (Gengar Poltergeist)
 */
class EffectsG24Test {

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

    // ── G24-P-1: bonusDamagePerOpponentBenchedCount (Mind Jack) ─────────────

    @Test
    @DisplayName("Mind Jack — no opponent bench: no bonus damage")
    void mindJack_noBench_noBonusDamage() {
        AttackContext ctx = buildCtx("sv3pt5-65", "Mind Jack", "90");
        registry.forAttack("sv3pt5-65", "Mind Jack").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(0, ctx.getBonusDamage(), "No bench → no bonus");
    }

    @Test
    @DisplayName("Mind Jack — 1 benched opponent: +30 bonus damage")
    void mindJack_oneBench_plus30() {
        state.getPlayer2().getBench().add(pokemon("bench-0", "p2", 80));
        AttackContext ctx = buildCtx("sv3pt5-65", "Mind Jack", "90");
        registry.forAttack("sv3pt5-65", "Mind Jack").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(30, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Mind Jack — 3 benched opponents: +90 bonus damage")
    void mindJack_threeBench_plus90() {
        for (int i = 0; i < 3; i++) state.getPlayer2().getBench().add(pokemon("b" + i, "p2", 80));
        AttackContext ctx = buildCtx("sv3pt5-65", "Mind Jack", "90");
        registry.forAttack("sv3pt5-65", "Mind Jack").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(90, ctx.getBonusDamage());
    }

    @Test
    @DisplayName("Mind Jack — full bench (5): +150 bonus damage (90+150=240 total)")
    void mindJack_fullBench_plus150() {
        for (int i = 0; i < 5; i++) state.getPlayer2().getBench().add(pokemon("b" + i, "p2", 80));
        AttackContext ctx = buildCtx("sv3pt5-65", "Mind Jack", "90");
        registry.forAttack("sv3pt5-65", "Mind Jack").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(150, ctx.getBonusDamage(), "5 bench × 30 = 150 bonus");
    }

    @Test
    @DisplayName("Mind Jack (sv3pt5-65) and alternates 188, 201 are registered")
    void mindJack_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-65", "Mind Jack").isPresent());
        assertTrue(registry.forAttack("sv3pt5-188", "Mind Jack").isPresent());
        assertTrue(registry.forAttack("sv3pt5-201", "Mind Jack").isPresent());
    }

    // ── G24-P-2: damageBenchTargetIfHasCounters (Multishot Lightning) ────────

    @Test
    @DisplayName("Multishot Lightning — bench target has counters: 9 counters applied (90 damage)")
    void multishot_benchWithCounters_9countersAdded() {
        PokemonInPlay bench0 = pokemon("bench-0", "p2", 100);
        bench0.setDamageCounters(3); // pre-existing damage
        state.getPlayer2().getBench().add(bench0);

        AttackContext ctx = buildCtx("sv3pt5-145", "Multishot Lightning", "120");
        ctx.setAttackTargetBenchIndex(0);
        registry.forAttack("sv3pt5-145", "Multishot Lightning").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(3 + 9, bench0.getDamageCounters(), "3 pre-existing + 9 new (90 damage) = 12");
    }

    @Test
    @DisplayName("Multishot Lightning — bench target has zero counters: no damage applied")
    void multishot_benchZeroCounters_noDamage() {
        PokemonInPlay bench0 = pokemon("bench-0", "p2", 100);
        // damageCounters = 0 (no pre-existing damage)
        state.getPlayer2().getBench().add(bench0);

        AttackContext ctx = buildCtx("sv3pt5-145", "Multishot Lightning", "120");
        ctx.setAttackTargetBenchIndex(0);
        registry.forAttack("sv3pt5-145", "Multishot Lightning").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(0, bench0.getDamageCounters(), "No counters on target → no bench damage");
    }

    @Test
    @DisplayName("Multishot Lightning — null index: no bench damage")
    void multishot_nullIndex_noDamage() {
        PokemonInPlay bench0 = pokemon("bench-0", "p2", 100);
        bench0.setDamageCounters(5);
        state.getPlayer2().getBench().add(bench0);

        AttackContext ctx = buildCtx("sv3pt5-145", "Multishot Lightning", "120");
        // attackTargetBenchIndex stays null
        assertDoesNotThrow(() ->
                registry.forAttack("sv3pt5-145", "Multishot Lightning").ifPresent(e -> e.applyAfterDamage(ctx)));
        assertEquals(5, bench0.getDamageCounters(), "Null index → no damage");
    }

    @Test
    @DisplayName("Multishot Lightning — out-of-bounds index: no-op, no exception")
    void multishot_outOfBoundsIndex_noOp() {
        AttackContext ctx = buildCtx("sv3pt5-145", "Multishot Lightning", "120");
        ctx.setAttackTargetBenchIndex(99);
        assertDoesNotThrow(() ->
                registry.forAttack("sv3pt5-145", "Multishot Lightning").ifPresent(e -> e.applyAfterDamage(ctx)));
    }

    @Test
    @DisplayName("Multishot Lightning — empty bench: no-op")
    void multishot_emptyBench_noOp() {
        AttackContext ctx = buildCtx("sv3pt5-145", "Multishot Lightning", "120");
        ctx.setAttackTargetBenchIndex(0);
        assertDoesNotThrow(() ->
                registry.forAttack("sv3pt5-145", "Multishot Lightning").ifPresent(e -> e.applyAfterDamage(ctx)));
        assertEquals(0, p2Active.getDamageCounters());
    }

    @Test
    @DisplayName("Multishot Lightning — active is unaffected by bench rider")
    void multishot_activeUnaffectedByRider() {
        PokemonInPlay bench0 = pokemon("bench-0", "p2", 100);
        bench0.setDamageCounters(2);
        state.getPlayer2().getBench().add(bench0);

        AttackContext ctx = buildCtx("sv3pt5-145", "Multishot Lightning", "120");
        ctx.setAttackTargetBenchIndex(0);
        registry.forAttack("sv3pt5-145", "Multishot Lightning").ifPresent(e -> e.applyAfterDamage(ctx));

        assertEquals(0, p2Active.getDamageCounters(), "Active is not touched by bench rider");
    }

    @Test
    @DisplayName("Multishot Lightning (sv3pt5-145/192/202) registered in EffectRegistry")
    void multishot_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-145", "Multishot Lightning").isPresent());
        assertTrue(registry.forAttack("sv3pt5-192", "Multishot Lightning").isPresent());
        assertTrue(registry.forAttack("sv3pt5-202", "Multishot Lightning").isPresent());
    }

    // ── G24-P-3: confuseAndPoison (Dangerous Toxwhip) ────────────────────────

    @Test
    @DisplayName("Dangerous Toxwhip — applies both Confused and Poisoned to defender")
    void toxwhip_appliesBothStatuses() {
        AttackContext ctx = buildCtx("sv3pt5-3", "Dangerous Toxwhip", "150");
        registry.forAttack("sv3pt5-3", "Dangerous Toxwhip").ifPresent(e -> e.applyAfterDamage(ctx));

        assertTrue(p2Active.getStatusConditions().isPoisoned(), "Defender should be Poisoned");
        assertEquals(ExclusiveStatusCondition.CONFUSED,
                p2Active.getStatusConditions().getExclusiveCondition(),
                "Defender should be Confused");
    }

    @Test
    @DisplayName("Dangerous Toxwhip — Poisoned applies independently when Confused is already set")
    void toxwhip_poisonedIndependentOfConfused() {
        statusMgr.applyExclusive(p2Active, ExclusiveStatusCondition.CONFUSED, 1);
        AttackContext ctx = buildCtx("sv3pt5-3", "Dangerous Toxwhip", "150");
        registry.forAttack("sv3pt5-3", "Dangerous Toxwhip").ifPresent(e -> e.applyAfterDamage(ctx));

        assertTrue(p2Active.getStatusConditions().isPoisoned(), "Poisoned regardless of prior Confused");
    }

    @Test
    @DisplayName("Dangerous Toxwhip — attacker is not affected")
    void toxwhip_attackerUnaffected() {
        AttackContext ctx = buildCtx("sv3pt5-3", "Dangerous Toxwhip", "150");
        registry.forAttack("sv3pt5-3", "Dangerous Toxwhip").ifPresent(e -> e.applyAfterDamage(ctx));

        assertFalse(p1Active.getStatusConditions().isPoisoned(), "Attacker should not be Poisoned");
        assertNull(p1Active.getStatusConditions().getExclusiveCondition(), "Attacker should not be Confused");
    }

    @Test
    @DisplayName("Dangerous Toxwhip (sv3pt5-3/182/198) registered in EffectRegistry")
    void toxwhip_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-3", "Dangerous Toxwhip").isPresent());
        assertTrue(registry.forAttack("sv3pt5-182", "Dangerous Toxwhip").isPresent());
        assertTrue(registry.forAttack("sv3pt5-198", "Dangerous Toxwhip").isPresent());
    }

    // ── G24-P-4: baseDamageTimesOpponentHandTrainerCount (Poltergeist) ───────

    @Test
    @DisplayName("Poltergeist — 0 Trainer cards in opponent hand: 0 damage")
    void poltergeist_noTrainersInHand_zeroDamage() {
        state.getPlayer2().getHand().add(pokemon("hand-pokemon", "p2", 60).getCard());

        AttackContext ctx = buildCtx("sv3pt5-94", "Poltergeist", "50");
        registry.forAttack("sv3pt5-94", "Poltergeist").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBaseDamageOverride(), "No trainers → 50×0 = 0 damage");
    }

    @Test
    @DisplayName("Poltergeist — 1 Trainer in hand: override to 50")
    void poltergeist_oneTrainer_50damage() {
        state.getPlayer2().getHand().add(trainerCard("Oak's Research", TrainerType.SUPPORTER));

        AttackContext ctx = buildCtx("sv3pt5-94", "Poltergeist", "50");
        registry.forAttack("sv3pt5-94", "Poltergeist").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(50, ctx.getBaseDamageOverride(), "1 Trainer × 50 = 50");
    }

    @Test
    @DisplayName("Poltergeist — 3 Trainers in hand (mixed types): override to 150")
    void poltergeist_threeTrainers_150damage() {
        state.getPlayer2().getHand().add(trainerCard("Potion", TrainerType.ITEM));
        state.getPlayer2().getHand().add(trainerCard("Professor's Research", TrainerType.SUPPORTER));
        state.getPlayer2().getHand().add(trainerCard("Rocky Helmet", TrainerType.POKEMON_TOOL));

        AttackContext ctx = buildCtx("sv3pt5-94", "Poltergeist", "50");
        registry.forAttack("sv3pt5-94", "Poltergeist").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(150, ctx.getBaseDamageOverride(), "3 Trainers × 50 = 150");
    }

    @Test
    @DisplayName("Poltergeist — mixed hand (Trainers + Pokemon): only Trainers counted")
    void poltergeist_mixedHand_onlyTrainersCounted() {
        state.getPlayer2().getHand().add(trainerCard("Switch", TrainerType.ITEM));
        state.getPlayer2().getHand().add(trainerCard("Arven", TrainerType.SUPPORTER));
        state.getPlayer2().getHand().add(pokemon("hand-pikachu", "p2", 60).getCard()); // not a trainer

        AttackContext ctx = buildCtx("sv3pt5-94", "Poltergeist", "50");
        registry.forAttack("sv3pt5-94", "Poltergeist").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(100, ctx.getBaseDamageOverride(), "2 Trainers × 50 = 100 (Pokemon in hand ignored)");
    }

    @Test
    @DisplayName("Poltergeist — empty opponent hand: override to 0")
    void poltergeist_emptyHand_zeroDamage() {
        AttackContext ctx = buildCtx("sv3pt5-94", "Poltergeist", "50");
        registry.forAttack("sv3pt5-94", "Poltergeist").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBaseDamageOverride(), "Empty hand → 0 × 50 = 0");
    }

    @Test
    @DisplayName("Poltergeist — attacker hand is not inspected, only defender's")
    void poltergeist_attackerHandIgnored() {
        state.getPlayer1().getHand().add(trainerCard("Ultra Ball", TrainerType.ITEM));
        state.getPlayer1().getHand().add(trainerCard("Switch", TrainerType.ITEM));
        // opponent hand empty

        AttackContext ctx = buildCtx("sv3pt5-94", "Poltergeist", "50");
        registry.forAttack("sv3pt5-94", "Poltergeist").ifPresent(e -> e.modifyDamage(ctx));

        assertEquals(0, ctx.getBaseDamageOverride(), "Only opponent's hand is counted");
    }

    @Test
    @DisplayName("Poltergeist (sv3pt5-94) registered in EffectRegistry")
    void poltergeist_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-94", "Poltergeist").isPresent());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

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
        s.setGameId("g24");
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

    private PokemonInPlay pokemon(String cardId, String ownerId, int hp) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName("Pokémon");
        card.setHp(hp);
        card.setTypes(List.of("Psychic"));
        card.setSupertype("Pokémon");
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private TrainerCard trainerCard(String name, TrainerType type) {
        TrainerCard tc = new TrainerCard();
        tc.setId(name.toLowerCase().replace(" ", "-"));
        tc.setName(name);
        tc.setSupertype("Trainer");
        tc.setTrainerType(type);
        return tc;
    }
}
