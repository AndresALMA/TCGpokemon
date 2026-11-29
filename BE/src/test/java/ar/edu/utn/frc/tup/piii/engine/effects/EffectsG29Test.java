package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.attack.handlers.DamageCalculationHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.WeaknessResistance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for G29 effects: Batch 16 — sv3pt5-4 Charmander (manifest-only promotion),
 * sv3pt5-68 Machamp (Guts ability + Mountain Chopping mill), sv3pt5-137 Porygon (Conversion 4
 * dynamic Weakness type override).
 */
class EffectsG29Test {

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
        statusMgr = new StatusEffectManager(flipper, registry);
        events = new ArrayList<>();
        p1Active = pokemon("g29-attacker", 200);
        p2Active = pokemon("g29-defender", 200);
        state = buildState();
        state.getPlayer1().setActivePokemon(p1Active);
        state.getPlayer2().setActivePokemon(p2Active);
    }

    // ── sv3pt5-4 Charmander ───────────────────────────────────────────────────

    @Test
    @DisplayName("Blazing Destruction (sv3pt5-4) — attack is registered")
    void charmander_blazingDestruction_registered() {
        assertTrue(registry.forAttack("sv3pt5-4", "Blazing Destruction").isPresent());
    }

    // ── sv3pt5-68 Machamp ─────────────────────────────────────────────────────

    @Test
    @DisplayName("Mountain Chopping — discards top 2 cards of opponent's deck")
    void mountainChopping_millsTwo() {
        state.getPlayer2().getDeck().add(energyCard("e1"));
        state.getPlayer2().getDeck().add(energyCard("e2"));
        state.getPlayer2().getDeck().add(energyCard("e3"));
        AttackContext ctx = buildCtx("sv3pt5-68", "Mountain Chopping", "100");
        registry.forAttack("sv3pt5-68", "Mountain Chopping").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(1, state.getPlayer2().getDeck().size(), "1 card remains in deck");
        assertEquals(2, state.getPlayer2().getDiscardPile().size(), "2 cards discarded");
    }

    @Test
    @DisplayName("Mountain Chopping — mills only available cards when deck has fewer than 2")
    void mountainChopping_smallDeck() {
        state.getPlayer2().getDeck().add(energyCard("e1"));
        AttackContext ctx = buildCtx("sv3pt5-68", "Mountain Chopping", "100");
        registry.forAttack("sv3pt5-68", "Mountain Chopping").ifPresent(e -> e.applyAfterDamage(ctx));
        assertTrue(state.getPlayer2().getDeck().isEmpty(), "deck emptied");
        assertEquals(1, state.getPlayer2().getDiscardPile().size());
    }

    @Test
    @DisplayName("Guts — heads: Machamp intercepts KO, stays Active at 10 HP, no prize taken")
    void guts_headsKoSurvivesAt10HP() {
        PokemonInPlay machamp = namedPokemon("sv3pt5-68", "Machamp", 180);
        state.getPlayer2().setActivePokemon(machamp);
        state.setRngSeed(2L); // CoinFlipper: Murmur3(2) → true (heads)
        // Simulate lethal hit: set counters to full KO value (180/10 = 18)
        machamp.setDamageCounters(18);
        // Prize cards for P1 — Guts must leave them untouched
        state.getPlayer1().getPrizeCards().add(energyCard("prize1"));
        int prizesBefore = state.getPlayer1().getPrizeCards().size();

        AttackContext ctx = buildCtx("sv3pt5-68-attacker", "Any Attack", "0");
        ctx.setDefender(machamp);

        boolean intercepted = registry.forPassive("sv3pt5-68")
                .map(pe -> pe.interceptFatalDamage(machamp, ctx))
                .orElse(false);

        // heads: KO intercepted
        assertTrue(intercepted, "Guts must intercept the KO on heads");
        assertSame(machamp, state.getPlayer2().getActivePokemon(), "Machamp stays as Active — not discarded");
        assertEquals(17, machamp.getDamageCounters(), "(180-10)/10 = 17 counters = 10 HP remaining");
        assertEquals(prizesBefore, state.getPlayer1().getPrizeCards().size(), "no prize taken");
    }

    @Test
    @DisplayName("Guts — tails: interceptFatalDamage returns false, KO proceeds normally")
    void guts_tailsKoStands() {
        PokemonInPlay machamp = namedPokemon("sv3pt5-68", "Machamp", 180);
        state.getPlayer2().setActivePokemon(machamp);
        state.setRngSeed(0L); // CoinFlipper: Murmur3(0) → false (tails)
        machamp.setDamageCounters(18);

        AttackContext ctx = buildCtx("sv3pt5-68-attacker", "Any Attack", "0");
        ctx.setDefender(machamp);

        boolean intercepted = registry.forPassive("sv3pt5-68")
                .map(pe -> pe.interceptFatalDamage(machamp, ctx))
                .orElse(false);

        // tails: KO not intercepted — engine proceeds with resolveKnockout
        assertFalse(intercepted, "Guts must NOT intercept the KO on tails");
        // damage counters unchanged — normal KO path handles promotion/prizes
        assertEquals(18, machamp.getDamageCounters(), "counters unchanged on tails");
    }

    @Test
    @DisplayName("G29 registrations — Machamp passive and Mountain Chopping attack registered")
    void g29_machamp_registrationSmoke() {
        assertTrue(registry.forPassive("sv3pt5-68").isPresent());
        assertTrue(registry.forAttack("sv3pt5-68", "Mountain Chopping").isPresent());
    }

    // ── sv3pt5-137 Porygon — Conversion 4 ────────────────────────────────────

    @Test
    @DisplayName("Conversion 4 — sets weaknessTypeOverride on the defender")
    void conversion4_setsOverrideOnDefender() {
        AttackContext ctx = buildCtx("sv3pt5-137", "Conversion 4", "0");
        ctx.setSelectedCardIds(List.of("Fire"));
        registry.forAttack("sv3pt5-137", "Conversion 4").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals("Fire", p2Active.getWeaknessTypeOverride());
    }

    @Test
    @DisplayName("Conversion 4 — rejects an invalid type")
    void conversion4_invalidType_throws() {
        AttackContext ctx = buildCtx("sv3pt5-137", "Conversion 4", "0");
        ctx.setSelectedCardIds(List.of("Normal"));
        assertThrows(RuleViolationException.class, () ->
                registry.forAttack("sv3pt5-137", "Conversion 4")
                        .ifPresent(e -> e.applyAfterDamage(ctx)));
    }

    @Test
    @DisplayName("Conversion 4 — rejects missing selection")
    void conversion4_noSelection_throws() {
        AttackContext ctx = buildCtx("sv3pt5-137", "Conversion 4", "0");
        ctx.setSelectedCardIds(List.of());
        assertThrows(RuleViolationException.class, () ->
                registry.forAttack("sv3pt5-137", "Conversion 4")
                        .ifPresent(e -> e.applyAfterDamage(ctx)));
    }

    @Test
    @DisplayName("Conversion 4 — override forces weakness for attacker type matching override")
    void conversion4_forcesWeaknessForMatchingType() {
        // Defender has no weaknesses printed; Conversion 4 sets override to "Fire".
        // Attacker is Fire type. Damage should be doubled.
        PokemonCard defCard = new PokemonCard();
        defCard.setId("sv3pt5-137");
        defCard.setName("Porygon");
        defCard.setHp(60);
        defCard.setSupertype("Pokémon");
        defCard.setTypes(List.of("Colorless"));
        defCard.setWeaknesses(List.of()); // no printed weakness
        PokemonInPlay porygon = new PokemonInPlay();
        porygon.setCard(defCard);
        porygon.setStatusConditions(new StatusEffectSet());
        porygon.setAttachedEnergies(new ArrayList<>());
        porygon.setWeaknessTypeOverride("Fire");

        PokemonCard atkCard = new PokemonCard();
        atkCard.setId("fire-attacker");
        atkCard.setName("Fire Pokémon");
        atkCard.setHp(100);
        atkCard.setSupertype("Pokémon");
        atkCard.setTypes(List.of("Fire"));
        PokemonInPlay fireAttacker = new PokemonInPlay();
        fireAttacker.setCard(atkCard);
        fireAttacker.setStatusConditions(new StatusEffectSet());
        fireAttacker.setAttachedEnergies(new ArrayList<>());

        state.getPlayer1().setActivePokemon(fireAttacker);
        state.getPlayer2().setActivePokemon(porygon);

        AttackContext ctx = buildCtxForPokemon(fireAttacker, porygon, "fire-attacker", "Test Attack", "30");
        DamageCalculationHandler handler = new DamageCalculationHandler(registry);
        handler.handle(ctx);
        // 30 * 2 = 60 expected (weakness applied via override, no resistance)
        assertEquals(60, ctx.getFinalDamage(), "override forces ×2 weakness");
    }

    @Test
    @DisplayName("Conversion 4 — override suppresses printed weakness when attacker type doesn't match override")
    void conversion4_suppressesPrintedWeaknessWhenNotMatchingOverride() {
        // Defender printed weakness is "Fire"; Conversion 4 sets override to "Water".
        // Attacker is Fire type → normally weakness would apply, but override changes it to Water.
        // Since attacker is Fire (not Water), weakness is suppressed.
        PokemonCard defCard = new PokemonCard();
        defCard.setId("sv3pt5-137");
        defCard.setName("Porygon");
        defCard.setHp(60);
        defCard.setSupertype("Pokémon");
        defCard.setTypes(List.of("Colorless"));
        WeaknessResistance fireWeak = new WeaknessResistance();
        fireWeak.setType("Fire");
        fireWeak.setValue("×2");
        defCard.setWeaknesses(List.of(fireWeak));
        PokemonInPlay porygon = new PokemonInPlay();
        porygon.setCard(defCard);
        porygon.setStatusConditions(new StatusEffectSet());
        porygon.setAttachedEnergies(new ArrayList<>());
        porygon.setWeaknessTypeOverride("Water"); // override to Water — fire attacker won't benefit

        PokemonCard atkCard = new PokemonCard();
        atkCard.setId("fire-attacker");
        atkCard.setName("Fire Pokémon");
        atkCard.setHp(100);
        atkCard.setSupertype("Pokémon");
        atkCard.setTypes(List.of("Fire"));
        PokemonInPlay fireAttacker = new PokemonInPlay();
        fireAttacker.setCard(atkCard);
        fireAttacker.setStatusConditions(new StatusEffectSet());
        fireAttacker.setAttachedEnergies(new ArrayList<>());

        state.getPlayer1().setActivePokemon(fireAttacker);
        state.getPlayer2().setActivePokemon(porygon);

        AttackContext ctx = buildCtxForPokemon(fireAttacker, porygon, "fire-attacker", "Test Attack", "30");
        DamageCalculationHandler handler = new DamageCalculationHandler(registry);
        handler.handle(ctx);
        // Printed weakness is Fire but override is Water — fire attacker deals 30 (no weakness)
        assertEquals(30, ctx.getFinalDamage(), "override suppresses printed weakness");
    }

    @Test
    @DisplayName("Conversion 4 — override cleared on retreat via StatusEffectManager.clearOnRetreat")
    void conversion4_overrideClearedOnRetreat() {
        p2Active.setWeaknessTypeOverride("Fire");
        statusMgr.clearOnRetreat(p2Active);
        assertNull(p2Active.getWeaknessTypeOverride(), "override cleared on retreat");
    }

    @Test
    @DisplayName("Conversion 4 — override cleared on evolve via StatusEffectManager.clearOnEvolve")
    void conversion4_overrideClearedOnEvolve() {
        p2Active.setWeaknessTypeOverride("Water");
        statusMgr.clearOnEvolve(p2Active);
        assertNull(p2Active.getWeaknessTypeOverride(), "override cleared on evolve");
    }

    @Test
    @DisplayName("G29 registrations — Porygon Conversion 4 attack registered")
    void g29_porygon_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-137", "Conversion 4").isPresent());
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private AttackContext buildCtx(String cardId, String attackName, String damage) {
        AttackContext ctx = new AttackContext(state, "p1", 0, events::add,
                new DamageCalculator(), statusMgr, flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttacker(p1Active);
        ctx.setDefender(p2Active);
        ctx.setEffectRegistry(registry);
        ctx.setAttack(new Attack(attackName, damage, List.of(), ""));
        if (p1Active.getCard() != null) {
            p1Active.getCard().setId(p1Active.getCard().getId() == null ? cardId : p1Active.getCard().getId());
        }
        return ctx;
    }

    private AttackContext buildCtxForPokemon(PokemonInPlay attacker, PokemonInPlay defender,
                                              String cardId, String attackName, String damage) {
        AttackContext ctx = new AttackContext(state, "p1", 0, events::add,
                new DamageCalculator(), statusMgr, flipper,
                new EnergyCostMatcher(), new KnockoutResolver(new VictoryConditionChecker()));
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ctx.setEffectRegistry(registry);
        ctx.setAttack(new Attack(attackName, damage, List.of(), ""));
        attacker.getCard().setId(cardId);
        return ctx;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g29");
        s.setTurn(1);
        s.setRngSeed(2L);
        s.setTurnPhase(TurnPhase.MAIN);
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

    private PokemonInPlay pokemon(String cardId, int hp) {
        PokemonCard card = new PokemonCard();
        card.setId(cardId);
        card.setName("Pokémon-" + cardId);
        card.setHp(hp);
        card.setSupertype("Pokémon");
        card.setTypes(List.of("Colorless"));
        card.setRetreatCost(List.of("Colorless"));
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private PokemonInPlay namedPokemon(String cardId, String name, int hp) {
        PokemonInPlay pip = pokemon(cardId, hp);
        ((PokemonCard) pip.getCard()).setName(name);
        return pip;
    }

    private EnergyCard energyCard(String id) {
        EnergyCard ec = new EnergyCard();
        ec.setId(id);
        ec.setName("Colorless Energy");
        ec.setSupertype("Energy");
        ec.setEnergyType(EnergyType.BASIC_COLORLESS);
        ec.setSubtypes(List.of("Basic"));
        return ec;
    }
}
