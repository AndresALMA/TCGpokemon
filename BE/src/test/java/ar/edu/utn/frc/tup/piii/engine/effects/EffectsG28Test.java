package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionDispatcher;
import ar.edu.utn.frc.tup.piii.engine.actions.ResolveSelectionAction;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.attack.handlers.DamageCalculationHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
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
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import ar.edu.utn.frc.tup.piii.models.WeaknessResistance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for G28 effects: Batch 15 — sv3pt5 legendaries, retreat-cost passives and
 * hand-disruption trainers.
 * Certified: sv3pt5-139 Omastar, 141 Kabutops, 144 Articuno, 146 Moltres, 149 Dragonite,
 *            150 Mewtwo, 151/193/205 Mew ex, 155 Big Air Balloon, 160/196/203 Erika's Invitation,
 *            162 Grabber, 163 Leftovers, 174 Nidoking (reprint alternate).
 * Deferred (IN_REVIEW): sv3pt5-132 Ditto, 142 Aerodactyl, 152/153/154 Antique Fossils,
 *            157 Cycling Road — see registerG28 deferral notes.
 */
class EffectsG28Test {

    private EffectRegistry registry;
    private GameState state;
    private PokemonInPlay p1Active;
    private PokemonInPlay p2Active;
    private List<GameEvent> events;
    private CoinFlipper flipper;
    private StatusEffectManager statusMgr;
    private RuleValidator rules;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        flipper = new CoinFlipper();
        statusMgr = new StatusEffectManager(flipper, registry);
        events = new ArrayList<>();
        p1Active = pokemon("g28-attacker", 200);
        p2Active = pokemon("g28-defender", 200);
        state = buildState();
        state.getPlayer1().setActivePokemon(p1Active);
        state.getPlayer2().setActivePokemon(p2Active);
        rules = new RuleValidator(new EnergyCostMatcher(), registry);
    }

    // ── Omastar (sv3pt5-139) ──────────────────────────────────────────────────

    @Test
    @DisplayName("Primordial Tentacles — opponent's Active can't retreat while Omastar is Active")
    void primordialTentacles_blocksOpponentRetreat() {
        state.getPlayer2().setActivePokemon(namedPokemon("sv3pt5-139", "Omastar", 150));
        state.getPlayer1().getBench().add(pokemon("p1-bench", 100));
        p1Active.getAttachedEnergies().add(waterEnergy("e1"));
        p1Active.getAttachedEnergies().add(waterEnergy("e2"));
        assertFalse(rules.canRetreat(state, "p1").ok(),
                "retreat blocked by Primordial Tentacles");
    }

    @Test
    @DisplayName("Primordial Tentacles — no block when Omastar is on the Bench")
    void primordialTentacles_benchedOmastar_doesNotBlock() {
        state.getPlayer2().getBench().add(namedPokemon("sv3pt5-139", "Omastar", 150));
        state.getPlayer1().getBench().add(pokemon("p1-bench", 100));
        p1Active.getAttachedEnergies().add(waterEnergy("e1"));
        p1Active.getAttachedEnergies().add(waterEnergy("e2"));
        assertTrue(rules.canRetreat(state, "p1").ok(),
                "Primordial Tentacles only applies from the Active Spot");
    }

    @Test
    @DisplayName("Aqua Split — 30 damage to 2 of the opponent's Benched Pokémon")
    void aquaSplit_damagesTwoBenched() {
        PokemonInPlay b0 = pokemon("opp-b0", 100);
        PokemonInPlay b1 = pokemon("opp-b1", 100);
        state.getPlayer2().getBench().add(b0);
        state.getPlayer2().getBench().add(b1);
        AttackContext ctx = buildCtx("sv3pt5-139", "Aqua Split", "90");
        ctx.setAttackTargetBenchIndex(0);
        ctx.setAttackSecondTargetBenchIndex(1);
        registry.forAttack("sv3pt5-139", "Aqua Split").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(3, b0.getDamageCounters());
        assertEquals(3, b1.getDamageCounters());
    }

    // ── Kabutops (sv3pt5-141) ─────────────────────────────────────────────────

    @Test
    @DisplayName("Ancient Way — Weakness applied as ×4 while Kabutops is in play")
    void ancientWay_weaknessTimesFour() {
        state.getPlayer1().getBench().add(namedPokemon("sv3pt5-141", "Kabutops", 160));
        makeDefenderWeakToAttacker();
        AttackContext ctx = buildCtx("g28-attacker", "Plain Hit", "30");
        new DamageCalculationHandler(registry).handle(ctx);
        assertEquals(120, ctx.getFinalDamage(), "30 × 4 with Ancient Way");
    }

    @Test
    @DisplayName("Weakness stays ×2 without Kabutops in play")
    void weakness_defaultTimesTwo() {
        makeDefenderWeakToAttacker();
        AttackContext ctx = buildCtx("g28-attacker", "Plain Hit", "30");
        new DamageCalculationHandler(registry).handle(ctx);
        assertEquals(60, ctx.getFinalDamage(), "standard ×2 weakness");
    }

    @Test
    @DisplayName("Draining Blade — heals 30 damage from Kabutops")
    void drainingBlade_healsSelf() {
        p1Active.setDamageCounters(5);
        AttackContext ctx = buildCtx("sv3pt5-141", "Draining Blade", "100");
        registry.forAttack("sv3pt5-141", "Draining Blade").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(2, p1Active.getDamageCounters(), "5 - 3 counters after healing 30");
    }

    // ── Articuno (sv3pt5-144) ────────────────────────────────────────────────

    @Test
    @DisplayName("Ice Float — no Retreat Cost with Water Energy attached")
    void iceFloat_freeRetreatWithWater() {
        PokemonInPlay articuno = namedPokemon("sv3pt5-144", "Articuno", 120);
        articuno.getAttachedEnergies().add(waterEnergy("w1"));
        state.getPlayer1().setActivePokemon(articuno);
        assertTrue(rules.effectiveRetreatCost(state, articuno,
                (PokemonCard) articuno.getCard()).isEmpty());
    }

    @Test
    @DisplayName("Ice Float — full Retreat Cost without Water Energy")
    void iceFloat_normalCostWithoutWater() {
        PokemonInPlay articuno = namedPokemon("sv3pt5-144", "Articuno", 120);
        state.getPlayer1().setActivePokemon(articuno);
        assertEquals(2, rules.effectiveRetreatCost(state, articuno,
                (PokemonCard) articuno.getCard()).size());
    }

    @Test
    @DisplayName("Blizzard — 10 damage to each of the opponent's Benched Pokémon")
    void blizzard_spreadsToOpponentBench() {
        PokemonInPlay b0 = pokemon("opp-b0", 100);
        PokemonInPlay b1 = pokemon("opp-b1", 100);
        state.getPlayer2().getBench().add(b0);
        state.getPlayer2().getBench().add(b1);
        AttackContext ctx = buildCtx("sv3pt5-144", "Blizzard", "110");
        registry.forAttack("sv3pt5-144", "Blizzard").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(1, b0.getDamageCounters());
        assertEquals(1, b1.getDamageCounters());
    }

    // ── Moltres (sv3pt5-146) ─────────────────────────────────────────────────

    @Test
    @DisplayName("Flare Float — no Retreat Cost with Fire Energy attached")
    void flareFloat_freeRetreatWithFire() {
        PokemonInPlay moltres = namedPokemon("sv3pt5-146", "Moltres", 120);
        moltres.getAttachedEnergies().add(fireEnergy("f1"));
        state.getPlayer1().setActivePokemon(moltres);
        assertTrue(rules.effectiveRetreatCost(state, moltres,
                (PokemonCard) moltres.getCard()).isEmpty());
    }

    @Test
    @DisplayName("Blazing Flight — discards 2 Fire from self and does 120 to a Benched Pokémon")
    void blazingFlight_discardsAndSnipes() {
        p1Active.getAttachedEnergies().add(fireEnergy("f1"));
        p1Active.getAttachedEnergies().add(fireEnergy("f2"));
        p1Active.getAttachedEnergies().add(fireEnergy("f3"));
        PokemonInPlay target = pokemon("opp-b0", 200);
        state.getPlayer2().getBench().add(target);
        AttackContext ctx = buildCtx("sv3pt5-146", "Blazing Flight", "");
        ctx.setAttackTargetBenchIndex(0);
        registry.forAttack("sv3pt5-146", "Blazing Flight").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(1, p1Active.getAttachedEnergies().size(), "2 of 3 Fire Energy discarded");
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
        assertEquals(12, target.getDamageCounters(), "120 damage to the bench target");
        assertEquals(0, p2Active.getDamageCounters(), "no damage to the Active");
    }

    // ── Dragonite (sv3pt5-149) ───────────────────────────────────────────────

    @Test
    @DisplayName("Jet Cruise — own Active has no Retreat Cost while Dragonite is in play")
    void jetCruise_allyFreeRetreat() {
        state.getPlayer1().getBench().add(namedPokemon("sv3pt5-149", "Dragonite", 180));
        assertTrue(rules.effectiveRetreatCost(state, p1Active,
                (PokemonCard) p1Active.getCard()).isEmpty());
    }

    @Test
    @DisplayName("Jet Cruise — does not remove the opponent's Retreat Cost")
    void jetCruise_doesNotAffectOpponent() {
        state.getPlayer1().getBench().add(namedPokemon("sv3pt5-149", "Dragonite", 180));
        assertEquals(2, rules.effectiveRetreatCost(state, p2Active,
                (PokemonCard) p2Active.getCard()).size());
    }

    @Test
    @DisplayName("Dragon Pulse — discards the top 2 cards of the ATTACKER's own deck")
    void dragonPulse_discardsOwnDeckTop2() {
        state.getPlayer1().getDeck().add(waterEnergy("d1"));
        state.getPlayer1().getDeck().add(waterEnergy("d2"));
        state.getPlayer1().getDeck().add(waterEnergy("d3"));
        AttackContext ctx = buildCtx("sv3pt5-149", "Dragon Pulse", "180");
        registry.forAttack("sv3pt5-149", "Dragon Pulse").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(1, state.getPlayer1().getDeck().size());
        assertEquals(2, state.getPlayer1().getDiscardPile().size());
        assertEquals(0, state.getPlayer2().getDiscardPile().size(), "opponent's deck untouched");
    }

    // ── Mewtwo (sv3pt5-150) ──────────────────────────────────────────────────

    @Test
    @DisplayName("Reflective Barrier — counters equal to damage land on the attacker next turn")
    void reflectiveBarrier_reflectsDamageNextTurn() {
        PokemonInPlay mewtwo = namedPokemon("sv3pt5-150", "Mewtwo", 130);
        state.getPlayer1().setActivePokemon(mewtwo);
        AttackContext setCtx = buildCtx("sv3pt5-150", "Reflective Barrier", "20");
        setCtx.setAttacker(mewtwo);
        registry.forAttack("sv3pt5-150", "Reflective Barrier")
                .ifPresent(e -> e.applyAfterDamage(setCtx));
        assertEquals(Integer.valueOf(2), mewtwo.getReflectiveBarrierUntilTurn());

        // Opponent's next turn (turn 2): Mewtwo takes 60 damage.
        state.setTurn(2);
        AttackContext oppCtx = buildCtx("g28-defender", "Hit", "60");
        oppCtx.setAttackingPlayerId("p2");
        oppCtx.setAttacker(p2Active);
        oppCtx.setDefender(mewtwo);
        oppCtx.setFinalDamage(60);
        registry.forPassive("sv3pt5-150").ifPresent(pe -> pe.afterDamagedByAttack(mewtwo, oppCtx));
        assertEquals(6, p2Active.getDamageCounters(), "60 damage reflected as 6 counters");
    }

    @Test
    @DisplayName("Reflective Barrier — expired window does not reflect")
    void reflectiveBarrier_expired_noReflection() {
        PokemonInPlay mewtwo = namedPokemon("sv3pt5-150", "Mewtwo", 130);
        mewtwo.setReflectiveBarrierUntilTurn(2);
        state.setTurn(3);
        AttackContext oppCtx = buildCtx("g28-defender", "Hit", "60");
        oppCtx.setAttackingPlayerId("p2");
        oppCtx.setAttacker(p2Active);
        oppCtx.setDefender(mewtwo);
        oppCtx.setFinalDamage(60);
        registry.forPassive("sv3pt5-150").ifPresent(pe -> pe.afterDamagedByAttack(mewtwo, oppCtx));
        assertEquals(0, p2Active.getDamageCounters(), "barrier expired — nothing reflected");
    }

    @Test
    @DisplayName("Psyslash — discards 2 Energy from Mewtwo")
    void psyslash_discardsTwoEnergies() {
        p1Active.getAttachedEnergies().add(waterEnergy("e1"));
        p1Active.getAttachedEnergies().add(waterEnergy("e2"));
        p1Active.getAttachedEnergies().add(waterEnergy("e3"));
        AttackContext ctx = buildCtx("sv3pt5-150", "Psyslash", "130");
        registry.forAttack("sv3pt5-150", "Psyslash").ifPresent(e -> e.applyAfterDamage(ctx));
        assertEquals(1, p1Active.getAttachedEnergies().size());
    }

    // ── Mew ex (sv3pt5-151 / 193 / 205) ──────────────────────────────────────

    @Test
    @DisplayName("Restart — draws cards until the hand has 3")
    void restart_drawsToThree() {
        state.getPlayer1().getHand().add(waterEnergy("h1"));
        state.getPlayer1().getDeck().add(waterEnergy("d1"));
        state.getPlayer1().getDeck().add(waterEnergy("d2"));
        state.getPlayer1().getDeck().add(waterEnergy("d3"));
        registry.forAbility("sv3pt5-151").ifPresent(a -> a.apply(abilityCtx(p1Active, null)));
        assertEquals(3, state.getPlayer1().getHand().size());
        assertEquals(1, state.getPlayer1().getDeck().size());
    }

    @Test
    @DisplayName("Restart — rejected with 3 or more cards in hand")
    void restart_handAlreadyThree_rejected() {
        state.getPlayer1().getHand().add(waterEnergy("h1"));
        state.getPlayer1().getHand().add(waterEnergy("h2"));
        state.getPlayer1().getHand().add(waterEnergy("h3"));
        assertThrows(RuleViolationException.class, () -> registry.forAbility("sv3pt5-151")
                .ifPresent(a -> a.apply(abilityCtx(p1Active, null))));
    }

    @Test
    @DisplayName("Genome Hacking — copies the chosen attack's damage and rider (Venomous Impact)")
    void genomeHacking_copiesChosenAttack() {
        PokemonCard nidoking = (PokemonCard) namedPokemon("sv3pt5-174", "Nidoking", 170).getCard();
        nidoking.setAttacks(List.of(new Attack("Venomous Impact", "190", List.of(), "")));
        p2Active.setCard(nidoking);
        AttackContext ctx = buildCtx("sv3pt5-151", "Genome Hacking", "");
        ctx.setSelectedCardIds(List.of("Venomous Impact"));
        registry.forAttack("sv3pt5-151", "Genome Hacking").ifPresent(e -> e.modifyDamage(ctx));
        assertEquals(Integer.valueOf(190), ctx.getBaseDamageOverride(),
                "copied attack's printed damage adopted");
        registry.forAttack("sv3pt5-151", "Genome Hacking").ifPresent(e -> e.applyAfterDamage(ctx));
        assertTrue(p2Active.getStatusConditions().isPoisoned(),
                "copied Venomous Impact rider applied");
    }

    @Test
    @DisplayName("Genome Hacking — copying Genome Hacking itself is rejected")
    void genomeHacking_cannotCopyItself() {
        AttackContext ctx = buildCtx("sv3pt5-151", "Genome Hacking", "");
        ctx.setSelectedCardIds(List.of("Genome Hacking"));
        assertThrows(RuleViolationException.class, () -> registry
                .forAttack("sv3pt5-151", "Genome Hacking").ifPresent(e -> e.modifyDamage(ctx)));
    }

    @Test
    @DisplayName("Genome Hacking — unknown attack name is rejected")
    void genomeHacking_unknownAttack_rejected() {
        AttackContext ctx = buildCtx("sv3pt5-151", "Genome Hacking", "");
        ctx.setSelectedCardIds(List.of("Nonexistent Attack"));
        assertThrows(RuleViolationException.class, () -> registry
                .forAttack("sv3pt5-151", "Genome Hacking").ifPresent(e -> e.modifyDamage(ctx)));
    }

    @Test
    @DisplayName("Mew ex alternates (sv3pt5-193 / sv3pt5-205) registered")
    void mewExAlternates_registrationSmoke() {
        assertTrue(registry.forAttack("sv3pt5-193", "Genome Hacking").isPresent());
        assertTrue(registry.forAttack("sv3pt5-205", "Genome Hacking").isPresent());
        assertTrue(registry.forAbility("sv3pt5-193").isPresent());
        assertTrue(registry.forAbility("sv3pt5-205").isPresent());
    }

    // ── Big Air Balloon (sv3pt5-155) ─────────────────────────────────────────

    @Test
    @DisplayName("Big Air Balloon — Stage 2 holder has no Retreat Cost")
    void bigAirBalloon_stage2HolderFreeRetreat() {
        PokemonInPlay holder = pokemon("stage2-holder", 150);
        ((PokemonCard) holder.getCard()).setStage(CardStage.STAGE_2);
        holder.setAttachedTool(tool("sv3pt5-155", "Big Air Balloon"));
        state.getPlayer1().setActivePokemon(holder);
        assertTrue(rules.effectiveRetreatCost(state, holder,
                (PokemonCard) holder.getCard()).isEmpty());
    }

    @Test
    @DisplayName("Big Air Balloon — Basic holder keeps its Retreat Cost")
    void bigAirBalloon_basicHolder_normalCost() {
        PokemonInPlay holder = pokemon("basic-holder", 100);
        ((PokemonCard) holder.getCard()).setStage(CardStage.BASIC);
        holder.setAttachedTool(tool("sv3pt5-155", "Big Air Balloon"));
        state.getPlayer1().setActivePokemon(holder);
        assertEquals(2, rules.effectiveRetreatCost(state, holder,
                (PokemonCard) holder.getCard()).size());
    }

    // ── Erika's Invitation (sv3pt5-160 / 196 / 203) ──────────────────────────

    @Test
    @DisplayName("Erika's Invitation — opens a decision over the opponent's Basic Pokémon in hand")
    void erikasInvitation_opensDecision() {
        PokemonCard basic = basicCard("opp-basic");
        state.getPlayer2().getHand().add(basic);
        state.getPlayer2().getHand().add(waterEnergy("opp-energy"));
        registry.forTrainer("sv3pt5-160").ifPresent(t -> t.apply(trainerCtx("sv3pt5-160")));
        PendingDecision pending = state.getPendingDecision();
        assertNotNull(pending);
        assertEquals("ERIKA_INVITATION", pending.getType());
        assertEquals(List.of("opp-basic"), pending.getRevealedOptions(),
                "only Basic Pokémon are selectable");
    }

    @Test
    @DisplayName("Erika's Invitation — no Basic in the opponent's hand: reveal only")
    void erikasInvitation_noBasic_noDecision() {
        state.getPlayer2().getHand().add(waterEnergy("opp-energy"));
        registry.forTrainer("sv3pt5-160").ifPresent(t -> t.apply(trainerCtx("sv3pt5-160")));
        assertNull(state.getPendingDecision());
    }

    @Test
    @DisplayName("Erika's Invitation — full opponent Bench: reveal only")
    void erikasInvitation_benchFull_noDecision() {
        state.getPlayer2().getHand().add(basicCard("opp-basic"));
        for (int i = 0; i < 5; i++) {
            state.getPlayer2().getBench().add(pokemon("opp-b" + i, 100));
        }
        registry.forTrainer("sv3pt5-160").ifPresent(t -> t.apply(trainerCtx("sv3pt5-160")));
        assertNull(state.getPendingDecision());
    }

    @Test
    @DisplayName("ERIKA_INVITATION resolution — chosen Basic switched into the opponent's Active Spot")
    void erikaResolution_switchesChosenBasicToActive() {
        PokemonCard basic = basicCard("opp-basic");
        state.getPlayer2().getHand().add(basic);
        state.setPendingDecision(new PendingDecision("ERIKA_INVITATION", "p1",
                List.of("opp-basic"), null));
        dispatcher().dispatch(new ResolveSelectionAction("g28", "p1", "opp-basic"), state, e -> { });
        assertSame(basic, state.getPlayer2().getActivePokemon().getCard(),
                "chosen Basic is now the opponent's Active");
        assertTrue(state.getPlayer2().getBench().contains(p2Active),
                "previous Active moved to the Bench");
        assertFalse(state.getPlayer2().getHand().contains(basic));
        assertNull(state.getPendingDecision());
    }

    @Test
    @DisplayName("Erika's Invitation alternates (sv3pt5-196 / sv3pt5-203) registered")
    void erikaAlternates_registrationSmoke() {
        assertTrue(registry.forTrainer("sv3pt5-196").isPresent());
        assertTrue(registry.forTrainer("sv3pt5-203").isPresent());
    }

    // ── Grabber (sv3pt5-162) ─────────────────────────────────────────────────

    @Test
    @DisplayName("Grabber — opens a decision over the Pokémon in the opponent's hand")
    void grabber_opensDecision() {
        state.getPlayer2().getHand().add(basicCard("opp-poke"));
        state.getPlayer2().getHand().add(waterEnergy("opp-energy"));
        registry.forTrainer("sv3pt5-162").ifPresent(t -> t.apply(trainerCtx("sv3pt5-162")));
        PendingDecision pending = state.getPendingDecision();
        assertNotNull(pending);
        assertEquals("GRABBER_TO_BOTTOM", pending.getType());
        assertEquals(List.of("opp-poke"), pending.getRevealedOptions());
    }

    @Test
    @DisplayName("Grabber — no Pokémon in the opponent's hand: reveal only")
    void grabber_noPokemon_noDecision() {
        state.getPlayer2().getHand().add(waterEnergy("opp-energy"));
        registry.forTrainer("sv3pt5-162").ifPresent(t -> t.apply(trainerCtx("sv3pt5-162")));
        assertNull(state.getPendingDecision());
    }

    @Test
    @DisplayName("GRABBER_TO_BOTTOM resolution — chosen Pokémon goes to the bottom of the opponent's deck")
    void grabberResolution_movesPokemonToDeckBottom() {
        PokemonCard chosen = basicCard("opp-poke");
        state.getPlayer2().getHand().add(chosen);
        state.getPlayer2().getDeck().add(waterEnergy("opp-deck-top"));
        state.setPendingDecision(new PendingDecision("GRABBER_TO_BOTTOM", "p1",
                List.of("opp-poke"), null));
        dispatcher().dispatch(new ResolveSelectionAction("g28", "p1", "opp-poke"), state, e -> { });
        assertFalse(state.getPlayer2().getHand().contains(chosen));
        List<?> deck = state.getPlayer2().getDeck();
        assertSame(chosen, deck.get(deck.size() - 1), "card placed at the bottom (end of list)");
        assertNull(state.getPendingDecision());
    }

    // ── Leftovers (sv3pt5-163) ───────────────────────────────────────────────

    @Test
    @DisplayName("Leftovers — heals 20 from the Active holder at the end of its owner's turn")
    void leftovers_healsAtEndOfOwnTurn() {
        p1Active.setAttachedTool(tool("sv3pt5-163", "Leftovers"));
        p1Active.setDamageCounters(5);
        state.setCurrentPlayerId("p1"); // p1's turn is ending
        statusMgr.processBetweenTurns(state, state.getTurn(), events::add);
        assertEquals(3, p1Active.getDamageCounters(), "healed 20 (2 counters)");
    }

    @Test
    @DisplayName("Leftovers — no heal when the opponent's turn ends")
    void leftovers_noHealOnOpponentTurnEnd() {
        p1Active.setAttachedTool(tool("sv3pt5-163", "Leftovers"));
        p1Active.setDamageCounters(5);
        state.setCurrentPlayerId("p2"); // p2's turn is ending
        statusMgr.processBetweenTurns(state, state.getTurn(), events::add);
        assertEquals(5, p1Active.getDamageCounters(), "Leftovers only triggers on the owner's turn");
    }

    // ── Nidoking reprint alternate (sv3pt5-174) ──────────────────────────────

    @Test
    @DisplayName("Venomous Impact (sv3pt5-174) — defender is Poisoned")
    void venomousImpactAlternate_poisons() {
        AttackContext ctx = buildCtx("sv3pt5-174", "Venomous Impact", "190");
        registry.forAttack("sv3pt5-174", "Venomous Impact").ifPresent(e -> e.applyAfterDamage(ctx));
        assertTrue(p2Active.getStatusConditions().isPoisoned());
    }

    // ── Registration smoke for the whole group ───────────────────────────────

    @Test
    @DisplayName("G28 registrations present")
    void g28_registrationSmoke() {
        assertTrue(registry.forPassive("sv3pt5-139").isPresent());
        assertTrue(registry.forAttack("sv3pt5-139", "Aqua Split").isPresent());
        assertTrue(registry.forPassive("sv3pt5-141").isPresent());
        assertTrue(registry.forAttack("sv3pt5-141", "Draining Blade").isPresent());
        assertTrue(registry.forPassive("sv3pt5-144").isPresent());
        assertTrue(registry.forAttack("sv3pt5-144", "Blizzard").isPresent());
        assertTrue(registry.forPassive("sv3pt5-146").isPresent());
        assertTrue(registry.forAttack("sv3pt5-146", "Blazing Flight").isPresent());
        assertTrue(registry.forPassive("sv3pt5-149").isPresent());
        assertTrue(registry.forAttack("sv3pt5-149", "Dragon Pulse").isPresent());
        assertTrue(registry.forAttack("sv3pt5-150", "Reflective Barrier").isPresent());
        assertTrue(registry.forAttack("sv3pt5-150", "Psyslash").isPresent());
        assertTrue(registry.forPassive("sv3pt5-150").isPresent());
        assertTrue(registry.forAbility("sv3pt5-151").isPresent());
        assertTrue(registry.forPassive("sv3pt5-155").isPresent());
        assertTrue(registry.forTrainer("sv3pt5-160").isPresent());
        assertTrue(registry.forTrainer("sv3pt5-162").isPresent());
        assertTrue(registry.forPassive("sv3pt5-163").isPresent());
        assertTrue(registry.forAttack("sv3pt5-174", "Venomous Impact").isPresent());
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private ActionDispatcher dispatcher() {
        EnergyCostMatcher energyMatcher = new EnergyCostMatcher();
        RuleValidator validator = new RuleValidator(energyMatcher, registry);
        KnockoutResolver knockoutResolver = new KnockoutResolver(new VictoryConditionChecker());
        TurnManager turnManager = new TurnManager(statusMgr, knockoutResolver);
        AttackPipeline pipeline = new AttackPipeline(registry);
        return new ActionDispatcher(validator, energyMatcher, statusMgr, turnManager,
                pipeline, new DamageCalculator(), flipper, knockoutResolver, registry);
    }

    private TrainerContext trainerCtx(String trainerCardId) {
        TrainerCard card = new TrainerCard();
        card.setId(trainerCardId);
        card.setSupertype("Trainer");
        return new TrainerContext(state, card, "p1", flipper);
    }

    private AbilityContext abilityCtx(PokemonInPlay source, Integer targetBenchIndex) {
        return new AbilityContext(state, "p1", source, targetBenchIndex, null, flipper, events::add);
    }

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

    private void makeDefenderWeakToAttacker() {
        PokemonCard atk = (PokemonCard) p1Active.getCard();
        atk.setTypes(List.of("Grass"));
        PokemonCard def = (PokemonCard) p2Active.getCard();
        WeaknessResistance weakness = new WeaknessResistance();
        weakness.setType("Grass");
        weakness.setValue("×2");
        def.setWeaknesses(List.of(weakness));
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g28");
        s.setTurn(1);
        s.setRngSeed(2L);
        s.setTurnPhase(ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase.MAIN);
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
        card.setRetreatCost(List.of("Colorless", "Colorless"));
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

    private PokemonCard basicCard(String id) {
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName("Basic-" + id);
        card.setHp(60);
        card.setStage(CardStage.BASIC);
        card.setSupertype("Pokémon");
        card.setTypes(List.of("Colorless"));
        return card;
    }

    private EnergyCard waterEnergy(String id) {
        EnergyCard ec = new EnergyCard();
        ec.setId(id);
        ec.setName("Water Energy");
        ec.setSupertype("Energy");
        ec.setEnergyType(EnergyType.BASIC_WATER);
        ec.setSubtypes(List.of("Basic"));
        return ec;
    }

    private EnergyCard fireEnergy(String id) {
        EnergyCard ec = new EnergyCard();
        ec.setId(id);
        ec.setName("Fire Energy");
        ec.setSupertype("Energy");
        ec.setEnergyType(EnergyType.BASIC_FIRE);
        ec.setSubtypes(List.of("Basic"));
        return ec;
    }

    private TrainerCard tool(String id, String name) {
        TrainerCard t = new TrainerCard();
        t.setId(id);
        t.setName(name);
        t.setSupertype("Trainer");
        t.setTrainerType(TrainerType.POKEMON_TOOL);
        return t;
    }
}
