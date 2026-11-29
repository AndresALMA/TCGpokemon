package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionDispatcher;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayTrainerAction;
import ar.edu.utn.frc.tup.piii.engine.actions.RetreatAction;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.rules.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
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
import static org.mockito.Mockito.*;

/** Unit tests for G8: T7 tools (Muscle Band, Hard Charm), T6 stadiums (Shadow Circle, Fairy Garden), H2 passives (Fur Coat, Forest's Curse). */
class EffectsG8Test {

    private EffectRegistry registry;
    private GameState state;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        state = buildState();
    }

    // ── T7: Muscle Band (xy1-121) ─────────────────────────────────────────────

    @Test
    @DisplayName("Muscle Band — attacker bonus adds 20 to attacker modifier")
    void muscleBand_addsAttackerBonus() {
        PassiveEffect effect = registry.forPassive("xy1-121").orElseThrow();
        int bonus = effect.modifyAttackerBonus(null);
        assertEquals(20, bonus);
    }

    @Test
    @DisplayName("Muscle Band — tool is attached to Pokémon and not discarded")
    void muscleBand_attachedToTarget_notDiscarded() {
        TrainerCard band = toolCard("xy1-121", "Muscle Band");
        state.getPlayer1().getHand().add(band);

        dispatcher().dispatch(new PlayTrainerAction("g", "p1", 0, -1, null), state, e -> {});

        assertSame(band, state.getPlayer1().getActivePokemon().getAttachedTool());
        assertTrue(state.getPlayer1().getDiscardPile().isEmpty(), "tool should not be discarded");
    }

    @Test
    @DisplayName("Muscle Band — attaching second tool to same Pokémon throws RuleViolationException")
    void muscleBand_attachSecondTool_throwsRuleViolation() {
        state.getPlayer1().getActivePokemon().setAttachedTool(toolCard("xy1-121", "Muscle Band"));
        TrainerCard secondBand = toolCard("xy1-121", "Muscle Band");
        state.getPlayer1().getHand().add(secondBand);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new PlayTrainerAction("g", "p1", 0, -1, null), state, e -> {}));
    }

    @Test
    @DisplayName("PlayTrainer — non-Trainer card at hand index is rejected")
    void playTrainer_nonTrainerCard_throwsRuleViolation() {
        state.getPlayer1().getHand().add(pokemonCard("xy1-1", "Pikachu", List.of(), List.of(), List.of()));

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new PlayTrainerAction("g", "p1", 0, null, null), state, e -> {}));
    }

    // ── T7: Hard Charm (xy1-119) ──────────────────────────────────────────────

    @Test
    @DisplayName("Hard Charm — defender modifier reduces damage by 20")
    void hardCharm_reducesIncomingDamage() {
        PassiveEffect effect = registry.forPassive("xy1-119").orElseThrow();
        int reduced = effect.modifyIncomingDamage(80, null);
        assertEquals(60, reduced);
    }

    @Test
    @DisplayName("Hard Charm — damage cannot go below 0")
    void hardCharm_damageFlooredAtZero() {
        PassiveEffect effect = registry.forPassive("xy1-119").orElseThrow();
        assertEquals(0, effect.modifyIncomingDamage(10, null));
        assertEquals(0, effect.modifyIncomingDamage(0, null));
    }

    // ── T6: Shadow Circle (xy1-126) ──────────────────────────────────────────

    @Test
    @DisplayName("Shadow Circle — Darkness-energy defender has ignoreWeakness set before damage calc")
    void shadowCircle_defenderWithDarknessEnergy_ignoresWeakness() {
        TrainerCard stadium = trainerCard("xy1-126", "Shadow Circle");
        state.setStadium(stadium);

        PokemonCard attackerCard = pokemonCard("a", "Attacker", List.of("Fire"), List.of(), List.of());
        PokemonCard defenderCard = pokemonCard("d", "Defender", List.of("Darkness"),
                List.of(weakness("Fire")), List.of());
        PokemonInPlay attacker = pip(attackerCard);
        PokemonInPlay defender = pip(defenderCard);

        EnergyCard darkness = energy("dark-energy", "Darkness Energy");
        defender.getAttachedEnergies().add(darkness);

        AttackContext ctx = buildAttackContext(attacker, defender, 40);

        new ar.edu.utn.frc.tup.piii.engine.attack.handlers.DamageCalculationHandler(registry).handle(ctx);

        // Without Shadow Circle: 40 × 2 (weakness) = 80. With Shadow Circle: 40 (no weakness).
        assertEquals(40, ctx.getFinalDamage(), "weakness should be ignored due to Shadow Circle");
    }

    @Test
    @DisplayName("Shadow Circle — defender without Darkness energy still takes weakness damage")
    void shadowCircle_defenderWithoutDarknessEnergy_weaknessApplies() {
        TrainerCard stadium = trainerCard("xy1-126", "Shadow Circle");
        state.setStadium(stadium);

        PokemonCard attackerCard = pokemonCard("a", "Attacker", List.of("Fire"), List.of(), List.of());
        PokemonCard defenderCard = pokemonCard("d", "Defender", List.of("Grass"),
                List.of(weakness("Fire")), List.of());
        PokemonInPlay attacker = pip(attackerCard);
        PokemonInPlay defender = pip(defenderCard);
        // no darkness energy attached

        AttackContext ctx = buildAttackContext(attacker, defender, 40);

        new ar.edu.utn.frc.tup.piii.engine.attack.handlers.DamageCalculationHandler(registry).handle(ctx);

        assertEquals(80, ctx.getFinalDamage(), "weakness should still apply without Darkness energy");
    }

    // ── T6: Fairy Garden (xy1-117) ────────────────────────────────────────────

    @Test
    @DisplayName("Fairy Garden — Pokémon with Fairy Energy can retreat for free")
    void fairyGarden_fairyEnergyPokemon_retreatCostIsZero() {
        TrainerCard stadium = trainerCard("xy1-117", "Fairy Garden");
        state.setStadium(stadium);

        PokemonCard activeCard = pokemonCard("a", "Sylveon", List.of("Fairy"), List.of(), List.of("Colorless", "Colorless"));
        PokemonInPlay active = pip(activeCard);
        active.getAttachedEnergies().add(energy("fairy-e", "Fairy Energy"));
        state.getPlayer1().setActivePokemon(active);
        state.getPlayer1().getBench().add(pip(pokemonCard("b", "Bench", List.of(), List.of(), List.of())));

        state.setTurnPhase(TurnPhase.MAIN);
        RuleValidator rules = new RuleValidator(new EnergyCostMatcher());
        // canRetreat: active has 1 Fairy Energy and 2-Colorless retreat cost normally — Fairy Garden makes it free
        ValidationResult result = rules.canRetreat(state, "p1");
        assertTrue(result.ok(), "Fairy Garden should grant free retreat for Fairy-energy Pokémon");
    }

    @Test
    @DisplayName("Fairy Garden — Pokémon without Fairy Energy still pays retreat cost")
    void fairyGarden_noFairyEnergy_normalCostApplies() {
        TrainerCard stadium = trainerCard("xy1-117", "Fairy Garden");
        state.setStadium(stadium);

        PokemonCard activeCard = pokemonCard("a", "Mewtwo", List.of("Psychic"), List.of(), List.of("Colorless", "Colorless"));
        PokemonInPlay active = pip(activeCard);
        // no energy attached at all
        state.getPlayer1().setActivePokemon(active);

        state.setTurnPhase(TurnPhase.MAIN);
        RuleValidator rules = new RuleValidator(new EnergyCostMatcher());
        ValidationResult result = rules.canRetreat(state, "p1");
        assertFalse(result.ok(), "retreat should still cost energy when no Fairy Energy is attached");
    }

    // ── H2: Fur Coat (xy1-114) ────────────────────────────────────────────────

    @Test
    @DisplayName("Fur Coat — passive reduces incoming damage by 20")
    void furCoat_reducesIncomingDamage() {
        PassiveEffect effect = registry.forPassive("xy1-114").orElseThrow();
        assertEquals(60, effect.modifyIncomingDamage(80, null));
        assertEquals(0, effect.modifyIncomingDamage(10, null));
    }

    // ── H2: Forest's Curse (xy1-55) ───────────────────────────────────────────

    @Test
    @DisplayName("Forest's Curse — prevents opponent from playing Item cards")
    void forestCurse_blocksOpponentItems() {
        PassiveEffect effect = registry.forPassive("xy1-55").orElseThrow();
        assertTrue(effect.blocksOpponentItems());
    }

    @Test
    @DisplayName("Forest's Curse — opponent's active with Forest's Curse blocks Item play")
    void forestCurse_activeOnOpponent_throwsRuleViolationOnItemPlay() {
        PokemonCard trevenant = pokemonCard("xy1-55", "Trevenant", List.of(), List.of(), List.of());
        state.getPlayer2().setActivePokemon(pip(trevenant));

        TrainerCard potion = itemCard("xy1-128", "Super Potion");
        state.getPlayer1().getHand().add(potion);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new PlayTrainerAction("g", "p1", 0, null, null), state, e -> {}));
    }

    @Test
    @DisplayName("Perplexing Powder lock — prevents Item play")
    void itemLock_preventsItemPlay() {
        state.getPlayer1().setCannotPlayItemNextTurn(true);
        state.getPlayer1().getHand().add(itemCard("xy1-128", "Super Potion"));

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new PlayTrainerAction("g", "p1", 0, null, null), state, e -> {}));
    }

    @Test
    @DisplayName("Forest's Curse — does not block Supporter cards")
    void forestCurse_doesNotBlockSupporters() {
        PokemonCard trevenant = pokemonCard("xy1-55", "Trevenant", List.of(), List.of(), List.of());
        state.getPlayer2().setActivePokemon(pip(trevenant));

        TrainerCard sycamore = supporterCard("xy1-122", "Professor Sycamore");
        state.getPlayer1().getHand().add(sycamore);
        // deck needs cards to draw
        for (int i = 0; i < 7; i++) state.getPlayer1().getDeck().add(energy("e" + i, "Fire Energy"));

        assertDoesNotThrow(
                () -> dispatcher().dispatch(new PlayTrainerAction("g", "p1", 0, null, null), state, e -> {}));
    }

    // ── bw10-86: Reversal Trigger ────────────────────────────────────────────

    @Test
    @DisplayName("Reversal Trigger — Team Plasma holder KO'd by opponent attack triggers deck search")
    void reversalTrigger_teamPlasmaHolder_koByOpponent_triggersSearch() {
        PassiveEffect effect = registry.forPassive("bw10-86").orElseThrow();

        PokemonCard teamPlasmaCard = pokemonCard("bw10-11", "Genesect", List.of("Grass"), List.of(), List.of());
        teamPlasmaCard.setSubtypes(new ArrayList<>(List.of("Basic", "Team Plasma")));
        PokemonInPlay koTarget = pip(teamPlasmaCard);

        // Add cards to loser's (p2's) deck
        state.getPlayer2().getDeck().add(energy("e1", "Fire Energy"));
        state.getPlayer2().getDeck().add(energy("e2", "Water Energy"));

        effect.onKnockoutByOpponentAttack(koTarget, state);

        assertNotNull(state.getPendingDecision(), "should have a pending decision");
        assertEquals("SEARCH_DECK_ANY_CARD", state.getPendingDecision().getType());
        assertEquals(2, state.getPendingDecision().getRevealedOptions().size());
    }

    @Test
    @DisplayName("Reversal Trigger — non-Team-Plasma holder KO'd does not trigger search")
    void reversalTrigger_nonTeamPlasmaHolder_koByOpponent_noSearch() {
        PassiveEffect effect = registry.forPassive("bw10-86").orElseThrow();

        PokemonCard normalCard = pokemonCard("xy1-1", "Bulbasaur", List.of("Grass"), List.of(), List.of());
        normalCard.setSubtypes(new ArrayList<>(List.of("Basic")));
        PokemonInPlay koTarget = pip(normalCard);

        state.getPlayer2().getDeck().add(energy("e1", "Fire Energy"));

        effect.onKnockoutByOpponentAttack(koTarget, state);

        assertNull(state.getPendingDecision(), "no search should be triggered for non-Team-Plasma");
    }

    @Test
    @DisplayName("Reversal Trigger — empty deck produces no pending decision")
    void reversalTrigger_teamPlasmaHolder_emptyDeck_noDecision() {
        PassiveEffect effect = registry.forPassive("bw10-86").orElseThrow();

        PokemonCard teamPlasmaCard = pokemonCard("bw10-11", "Genesect", List.of("Grass"), List.of(), List.of());
        teamPlasmaCard.setSubtypes(new ArrayList<>(List.of("Basic", "Team Plasma")));
        PokemonInPlay koTarget = pip(teamPlasmaCard);
        // p2 deck is empty

        effect.onKnockoutByOpponentAttack(koTarget, state);

        assertNull(state.getPendingDecision(), "no decision when deck is empty");
    }

    // ── bw10-89: Silver Mirror ────────────────────────────────────────────────

    @Test
    @DisplayName("Silver Mirror — non-EX holder attacked by Team Plasma: full immunity (finalDamage=0)")
    void silverMirror_nonExHolder_vsTeamPlasmaAttacker_fullImmunity() {
        PokemonCard teamPlasmaAttacker = pokemonCard("bw10-31", "Plasma Attacker", List.of("Fire"), List.of(), List.of());
        teamPlasmaAttacker.setSubtypes(new ArrayList<>(List.of("Basic", "Team Plasma")));
        PokemonCard nonExHolder = pokemonCard("xy1-1", "Defender", List.of("Grass"),
                List.of(weakness("Fire")), List.of());
        nonExHolder.setEx(false);

        PokemonInPlay attacker = pip(teamPlasmaAttacker);
        PokemonInPlay defender = pip(nonExHolder);
        defender.setAttachedTool(toolCard("bw10-89", "Silver Mirror"));

        AttackContext ctx = buildAttackContext(attacker, defender, 100);

        boolean result = new ar.edu.utn.frc.tup.piii.engine.attack.handlers.DamageCalculationHandler(registry)
                .handle(ctx);

        assertFalse(result, "handler should return false (interrupt) on immunity");
        assertEquals(0, ctx.getFinalDamage(), "damage should be 0 when immune");
    }

    @Test
    @DisplayName("Silver Mirror — EX holder attacked by Team Plasma: no immunity")
    void silverMirror_exHolder_vsTeamPlasmaAttacker_noImmunity() {
        PokemonCard teamPlasmaAttacker = pokemonCard("bw10-31", "Plasma Attacker", List.of("Fire"), List.of(), List.of());
        teamPlasmaAttacker.setSubtypes(new ArrayList<>(List.of("Basic", "Team Plasma")));
        PokemonCard exHolder = pokemonCard("bw10-11", "Genesect-EX", List.of("Grass"),
                List.of(weakness("Fire")), List.of());
        exHolder.setEx(true);

        PokemonInPlay attacker = pip(teamPlasmaAttacker);
        PokemonInPlay defender = pip(exHolder);
        defender.setAttachedTool(toolCard("bw10-89", "Silver Mirror"));

        AttackContext ctx = buildAttackContext(attacker, defender, 40);

        new ar.edu.utn.frc.tup.piii.engine.attack.handlers.DamageCalculationHandler(registry).handle(ctx);

        assertEquals(80, ctx.getFinalDamage(), "EX holder should not be immune (Fire weakness ×2 applied)");
    }

    @Test
    @DisplayName("Silver Mirror — non-EX holder attacked by non-Team-Plasma: no immunity")
    void silverMirror_nonExHolder_vsNonPlasmaAttacker_noImmunity() {
        PokemonCard normalAttacker = pokemonCard("xy1-25", "Normal Attacker", List.of("Fire"), List.of(), List.of());
        PokemonCard nonExHolder = pokemonCard("xy1-1", "Defender", List.of("Grass"),
                List.of(weakness("Fire")), List.of());
        nonExHolder.setEx(false);

        PokemonInPlay attacker = pip(normalAttacker);
        PokemonInPlay defender = pip(nonExHolder);
        defender.setAttachedTool(toolCard("bw10-89", "Silver Mirror"));

        AttackContext ctx = buildAttackContext(attacker, defender, 40);

        new ar.edu.utn.frc.tup.piii.engine.attack.handlers.DamageCalculationHandler(registry).handle(ctx);

        assertEquals(80, ctx.getFinalDamage(), "non-Plasma attacker should deal normal (weakness-boosted) damage");
    }

    // ── bw10-92: G Booster ───────────────────────────────────────────────────

    @Test
    @DisplayName("G Booster — attached to Genesect-EX grants G Booster attack (200 damage)")
    void gBooster_genesectEx_grantsExtraAttack() {
        PassiveEffect effect = registry.forPassive("bw10-92").orElseThrow();

        PokemonCard genesect = pokemonCard("bw10-11", "Genesect-EX", List.of("Grass"), List.of(), List.of());
        PokemonInPlay pip = pip(genesect);

        var attacks = effect.getGrantedAttacks(pip);

        assertEquals(1, attacks.size());
        assertEquals("G Booster", attacks.get(0).getName());
        assertEquals("200", attacks.get(0).getDamage());
    }

    @Test
    @DisplayName("G Booster — attached to non-Genesect Pokémon grants no attacks")
    void gBooster_nonGenesectHolder_grantsNoAttacks() {
        PassiveEffect effect = registry.forPassive("bw10-92").orElseThrow();

        PokemonCard other = pokemonCard("xy1-25", "Arcanine", List.of("Fire"), List.of(), List.of());
        PokemonInPlay pip = pip(other);

        assertTrue(effect.getGrantedAttacks(pip).isEmpty());
    }

    @Test
    @DisplayName("G Booster — piercing=true bypasses defender's Hard Charm (-20)")
    void gBooster_piercing_bypassesDefenderPassive() {
        PokemonCard attackerCard = pokemonCard("bw10-11", "Genesect-EX", List.of("Grass"), List.of(), List.of());
        PokemonCard defenderCard = pokemonCard("xy1-1", "Defender", List.of("Grass"), List.of(), List.of());

        PokemonInPlay attacker = pip(attackerCard);
        PokemonInPlay defender = pip(defenderCard);
        defender.setAttachedTool(toolCard("xy1-119", "Hard Charm"));

        AttackContext ctx = buildAttackContext(attacker, defender, 200);
        ctx.setPiercing(true);

        new ar.edu.utn.frc.tup.piii.engine.attack.handlers.DamageCalculationHandler(registry).handle(ctx);

        assertEquals(200, ctx.getFinalDamage(), "Hard Charm (-20) should be bypassed when piercing=true");
    }

    @Test
    @DisplayName("G Booster — attack effect discards 2 energies from attacker")
    void gBooster_discards2Energies_afterAttack() {
        PokemonCard genesectCard = pokemonCard("bw10-11", "Genesect-EX", List.of("Grass"), List.of(), List.of());
        PokemonInPlay genesect = pip(genesectCard);
        genesect.setAttachedTool(toolCard("bw10-92", "G Booster"));
        genesect.getAttachedEnergies().add(energy("e1", "Grass Energy"));
        genesect.getAttachedEnergies().add(energy("e2", "Grass Energy"));
        genesect.getAttachedEnergies().add(energy("e3", "Colorless Energy"));

        PokemonCard defCard = pokemonCard("xy1-1", "Defender", List.of(), List.of(), List.of());
        PokemonInPlay defender = pip(defCard);

        AttackContext ctx = buildAttackContext(genesect, defender, 200);
        ar.edu.utn.frc.tup.piii.models.Attack gBoosterAttack = new ar.edu.utn.frc.tup.piii.models.Attack(
                "G Booster", "200", List.of("Grass", "Grass", "Colorless"),
                "Discard 2 Energy attached to this Pokémon.");
        ctx.setAttack(gBoosterAttack);
        ctx.setAttacker(genesect);

        // Simulate post-damage effect for G Booster via tool lookup
        registry.forAttack("bw10-92", "G Booster").orElseThrow().applyAfterDamage(ctx);

        assertEquals(1, genesect.getAttachedEnergies().size(), "2 energies should be discarded, leaving 1");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private TrainerCard toolCard(String id, String name) {
        TrainerCard c = new TrainerCard();
        c.setId(id);
        c.setName(name);
        c.setSubtypes(new ArrayList<>(List.of("Pokémon Tool")));
        c.setTrainerType(TrainerType.POKEMON_TOOL);
        return c;
    }

    private TrainerCard itemCard(String id, String name) {
        TrainerCard c = new TrainerCard();
        c.setId(id);
        c.setName(name);
        c.setTrainerType(TrainerType.ITEM);
        return c;
    }

    private TrainerCard supporterCard(String id, String name) {
        TrainerCard c = new TrainerCard();
        c.setId(id);
        c.setName(name);
        c.setTrainerType(TrainerType.SUPPORTER);
        return c;
    }

    private TrainerCard trainerCard(String id, String name) {
        TrainerCard c = new TrainerCard();
        c.setId(id);
        c.setName(name);
        return c;
    }

    private EnergyCard energy(String id, String name) {
        EnergyCard c = new EnergyCard();
        c.setId(id);
        c.setName(name);
        return c;
    }

    private PokemonCard pokemonCard(String id, String name, List<String> types,
                                   List<ar.edu.utn.frc.tup.piii.models.WeaknessResistance> weaknesses,
                                   List<String> retreatCost) {
        PokemonCard c = new PokemonCard();
        c.setId(id);
        c.setName(name);
        c.setHp(120);
        c.setTypes(new ArrayList<>(types));
        c.setWeaknesses(new ArrayList<>(weaknesses));
        c.setRetreatCost(new ArrayList<>(retreatCost));
        return c;
    }

    private ar.edu.utn.frc.tup.piii.models.WeaknessResistance weakness(String type) {
        ar.edu.utn.frc.tup.piii.models.WeaknessResistance w = new ar.edu.utn.frc.tup.piii.models.WeaknessResistance();
        w.setType(type);
        w.setValue("×2");
        return w;
    }

    private PokemonInPlay pip(PokemonCard card) {
        PokemonInPlay p = new PokemonInPlay();
        p.setCard(card);
        p.setAttachedEnergies(new ArrayList<>());
        return p;
    }

    private AttackContext buildAttackContext(PokemonInPlay attacker, PokemonInPlay defender, int baseDamage) {
        AttackContext ctx = new AttackContext(state, "p1", 0, e -> {}, new DamageCalculator(),
                null, null, null, null);
        ctx.setAttacker(attacker);
        ctx.setDefender(defender);
        ar.edu.utn.frc.tup.piii.models.Attack attack = new ar.edu.utn.frc.tup.piii.models.Attack();
        attack.setName("Test Attack");
        attack.setDamage(String.valueOf(baseDamage));
        ctx.setAttack(attack);
        return ctx;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g8");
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
        PokemonInPlay active = pip(pokemonCard("active-" + id, "Active", List.of(), List.of(), List.of()));
        ps.setActivePokemon(active);
        return ps;
    }

    private ActionDispatcher dispatcher() {
        RuleValidator rules = mock(RuleValidator.class);
        when(rules.canUseSupporter(any(), any())).thenReturn(ValidationResult.success());
        when(rules.canRetreat(any(), any())).thenReturn(ValidationResult.success());
        when(rules.effectiveRetreatCost(any(), any(), any())).thenReturn(List.of());
        when(rules.canPlayStadium(any(), any(), any())).thenReturn(ValidationResult.success());
        return new ActionDispatcher(
                rules,
                mock(EnergyCostMatcher.class),
                mock(StatusEffectManager.class),
                mock(TurnManager.class),
                mock(AttackPipeline.class),
                mock(DamageCalculator.class),
                new CoinFlipper(),
                mock(KnockoutResolver.class),
                registry
        );
    }
}
