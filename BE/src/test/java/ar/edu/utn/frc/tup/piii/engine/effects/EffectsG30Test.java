package ar.edu.utn.frc.tup.piii.engine.effects;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionDispatcher;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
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
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayTrainerAction;
import ar.edu.utn.frc.tup.piii.engine.actions.EvolveAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for G30 effects: Batch 16 part 2 — Antique Fossil play path
 * (sv3pt5-152 Dome Fossil, sv3pt5-153 Helix Fossil, sv3pt5-154 Old Amber)
 * and Aerodactyl (sv3pt5-142, evolves from Old Amber, Devolution Ray attack).
 *
 * Card text verified from sv3pt5.json printedText fields (checkedAt 2026-06-09).
 */
class EffectsG30Test {

    private EffectRegistry registry;
    private GameState state;
    private PokemonInPlay p1Active;
    private PokemonInPlay p2Active;
    private List<GameEvent> events;
    private CoinFlipper flipper;
    private StatusEffectManager statusMgr;
    private ActionDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        registry = EffectRegistryFactory.build();
        flipper = new CoinFlipper();
        statusMgr = new StatusEffectManager(flipper, registry);
        events = new ArrayList<>();
        p1Active = pokemon("p1-attacker", 100);
        p2Active = pokemon("p2-defender", 100);
        state = buildState();
        state.getPlayer1().setActivePokemon(p1Active);
        state.getPlayer2().setActivePokemon(p2Active);
        KnockoutResolver knockoutResolver = new KnockoutResolver(new VictoryConditionChecker());
        dispatcher = new ActionDispatcher(
                new RuleValidator(new EnergyCostMatcher(), registry),
                new EnergyCostMatcher(),
                statusMgr,
                new TurnManager(statusMgr, knockoutResolver),
                null, // AttackPipeline not needed for these tests
                new DamageCalculator(),
                flipper,
                knockoutResolver,
                registry
        );
    }

    // ── G30 registration smoke tests ─────────────────────────────────────────

    @Test
    @DisplayName("G30 registrations — all three fossil passives are registered")
    void g30_fossil_passivesRegistered() {
        assertTrue(registry.forPassive("sv3pt5-152").isPresent(), "Dome Fossil passive");
        assertTrue(registry.forPassive("sv3pt5-153").isPresent(), "Helix Fossil passive");
        assertTrue(registry.forPassive("sv3pt5-154").isPresent(), "Old Amber passive");
    }

    @Test
    @DisplayName("Helical Swell — dispatcher rejects opponent Stadium play")
    void helicalSwell_dispatcherRejectsOpponentStadiumPlay() {
        state.getPlayer2().setActivePokemon(fossilPip("sv3pt5-153", "Antique Helix Fossil"));
        TrainerCard stadium = new TrainerCard();
        stadium.setId("xy1-126");
        stadium.setName("Shadow Circle");
        stadium.setSupertype("Trainer");
        stadium.setTrainerType(TrainerType.STADIUM);
        state.getPlayer1().getHand().add(stadium);

        assertThrows(RuleViolationException.class,
                () -> dispatcher.dispatch(new PlayTrainerAction("g30", "p1", 0, null, null), state, events::add));
    }

    @Test
    @DisplayName("G30 registrations — all three fossil voluntary-discard abilities are registered")
    void g30_fossil_abilitiesRegistered() {
        assertTrue(registry.forAbility("sv3pt5-152").isPresent(), "Dome Fossil ability");
        assertTrue(registry.forAbility("sv3pt5-153").isPresent(), "Helix Fossil ability");
        assertTrue(registry.forAbility("sv3pt5-154").isPresent(), "Old Amber ability");
    }

    @Test
    @DisplayName("G30 registrations — Aerodactyl Devolution Ray attack registered")
    void g30_aerodactyl_devolutionRayRegistered() {
        assertTrue(registry.forAttack("sv3pt5-142", "Devolution Ray").isPresent());
    }

    // ── Fossil play path via ActionDispatcher ─────────────────────────────────

    @Test
    @DisplayName("Playing sv3pt5-152 Dome Fossil places it as a PokemonInPlay on the bench")
    void domeFossil_playedToBench() {
        TrainerCard fossil = fossilCard("sv3pt5-152", "Antique Dome Fossil");
        state.getPlayer1().getHand().add(fossil);
        // Active is already set; bench is empty — play the fossil
        dispatcher.dispatch(new PlayTrainerAction("g30", "p1", 0, null, null), state, events::add);
        assertEquals(1, state.getPlayer1().getBench().size(), "fossil placed on bench");
        PokemonInPlay pip = state.getPlayer1().getBench().get(0);
        assertTrue(pip.isFossil(), "PIP marked as fossil");
        assertSame(fossil, pip.getFossilTrainerCard(), "original trainer card stored");
        assertEquals("Antique Dome Fossil", pip.getCard().getName());
        assertEquals(60, ((PokemonCard) pip.getCard()).getHp());
        assertTrue(pip.isCantRetreat(), "fossil can't retreat per card text");
        assertTrue(state.getPlayer1().getHand().isEmpty(), "fossil removed from hand");
    }

    @Test
    @DisplayName("Playing sv3pt5-153 Helix Fossil places it as a PokemonInPlay on the bench")
    void helixFossil_playedToBench() {
        TrainerCard fossil = fossilCard("sv3pt5-153", "Antique Helix Fossil");
        state.getPlayer1().getHand().add(fossil);
        dispatcher.dispatch(new PlayTrainerAction("g30", "p1", 0, null, null), state, events::add);
        assertEquals(1, state.getPlayer1().getBench().size());
        assertTrue(state.getPlayer1().getBench().get(0).isFossil());
    }

    @Test
    @DisplayName("Playing sv3pt5-154 Old Amber places it as a PokemonInPlay on the bench")
    void oldAmber_playedToBench() {
        TrainerCard fossil = fossilCard("sv3pt5-154", "Antique Old Amber");
        state.getPlayer1().getHand().add(fossil);
        dispatcher.dispatch(new PlayTrainerAction("g30", "p1", 0, null, null), state, events::add);
        assertEquals(1, state.getPlayer1().getBench().size());
        PokemonInPlay pip = state.getPlayer1().getBench().get(0);
        assertTrue(pip.isFossil());
        assertEquals("Antique Old Amber", pip.getCard().getName());
    }

    @Test
    @DisplayName("Fossil play fails when bench is full (max 5)")
    void fossil_benchFull_throws() {
        TrainerCard fossil = fossilCard("sv3pt5-152", "Antique Dome Fossil");
        state.getPlayer1().getHand().add(fossil);
        for (int i = 0; i < 5; i++) {
            state.getPlayer1().getBench().add(pokemon("bench-" + i, 60));
        }
        assertThrows(RuleViolationException.class, () ->
                dispatcher.dispatch(new PlayTrainerAction("g30", "p1", 0, null, null), state, events::add));
    }

    // ── Fossil KO — no prizes awarded ────────────────────────────────────────

    @Test
    @DisplayName("When a fossil is KO'd as Active, no prizes are awarded to the opponent")
    void fossil_knockedOutAsActive_noPrizesAwarded() {
        PokemonInPlay fossilPip = fossilPip("sv3pt5-152", "Antique Dome Fossil");
        fossilPip.setDamageCounters(6); // 60 HP / 10 = 6 counters = KO
        state.getPlayer1().setActivePokemon(fossilPip);

        // Give P2 6 prize cards
        for (int i = 0; i < 6; i++) {
            state.getPlayer2().getPrizeCards().add(energyCard("prize-" + i));
        }
        KnockoutResolver ko = new KnockoutResolver(new VictoryConditionChecker());
        ko.resolveKnockout(state, "p1", events::add);

        assertEquals(6, state.getPlayer2().getPrizeCards().size(), "no prizes taken for fossil KO");
        // fossil trainer card should be in p1 discard
        assertTrue(state.getPlayer1().getDiscardPile().contains(fossilPip.getFossilTrainerCard()),
                "original trainer card discarded");
    }

    @Test
    @DisplayName("When a fossil is KO'd on bench, no prizes are awarded")
    void fossil_knockedOutOnBench_noPrizesAwarded() {
        PokemonInPlay fossilPip = fossilPip("sv3pt5-153", "Antique Helix Fossil");
        fossilPip.setDamageCounters(6);
        state.getPlayer1().getBench().add(fossilPip);

        for (int i = 0; i < 6; i++) {
            state.getPlayer2().getPrizeCards().add(energyCard("prize-" + i));
        }
        KnockoutResolver ko = new KnockoutResolver(new VictoryConditionChecker());
        ko.resolveBenchKnockouts(state, "p1", events::add);

        assertEquals(6, state.getPlayer2().getPrizeCards().size(), "no prizes for bench fossil KO");
        assertTrue(state.getPlayer1().getBench().isEmpty(), "fossil removed from bench");
        assertTrue(state.getPlayer1().getDiscardPile().contains(fossilPip.getFossilTrainerCard()));
    }

    // ── Domed Armor (sv3pt5-152) — reduces damage by 30 ─────────────────────

    @Test
    @DisplayName("Domed Armor — reduces incoming attack damage by 30")
    void domedArmor_reducesDamageBy30() {
        int reduced = registry.forPassive("sv3pt5-152")
                .map(pe -> pe.modifyIncomingDamage(80, buildCtx("sv3pt5-152", "any", "0")))
                .orElse(80);
        assertEquals(50, reduced);
    }

    @Test
    @DisplayName("Domed Armor — damage cannot go below 0")
    void domedArmor_minimumZero() {
        int reduced = registry.forPassive("sv3pt5-152")
                .map(pe -> pe.modifyIncomingDamage(20, buildCtx("sv3pt5-152", "any", "0")))
                .orElse(20);
        assertEquals(0, reduced);
    }

    // ── Special Conditions immunity (all three fossils) ───────────────────────

    @Test
    @DisplayName("Dome Fossil — preventsSpecialConditionsFor returns true for self")
    void domeFossil_immuneToSpecialConditions_self() {
        PokemonInPlay fossilPip = fossilPip("sv3pt5-152", "Antique Dome Fossil");
        boolean prevented = registry.forPassive("sv3pt5-152")
                .map(pe -> pe.preventsSpecialConditionsFor(fossilPip, fossilPip, state))
                .orElse(false);
        assertTrue(prevented, "fossil is immune to special conditions");
    }

    @Test
    @DisplayName("Dome Fossil — preventsSpecialConditionsFor returns false for other Pokémon")
    void domeFossil_doesNotProtectOthers() {
        PokemonInPlay fossilPip = fossilPip("sv3pt5-152", "Antique Dome Fossil");
        PokemonInPlay other = pokemon("other", 60);
        boolean prevented = registry.forPassive("sv3pt5-152")
                .map(pe -> pe.preventsSpecialConditionsFor(fossilPip, other, state))
                .orElse(false);
        assertFalse(prevented);
    }

    @Test
    @DisplayName("Old Amber — preventsSpecialConditionsFor returns true for self")
    void oldAmber_immuneToSpecialConditions() {
        PokemonInPlay fossilPip = fossilPip("sv3pt5-154", "Antique Old Amber");
        boolean prevented = registry.forPassive("sv3pt5-154")
                .map(pe -> pe.preventsSpecialConditionsFor(fossilPip, fossilPip, state))
                .orElse(false);
        assertTrue(prevented);
    }

    // ── Helical Swell (sv3pt5-153) — blocks opponent's Stadium play ──────────

    @Test
    @DisplayName("Helical Swell — blocks opponent's Stadium when Helix Fossil is Active")
    void helixFossil_blocksOpponentStadium_whenActive() {
        PokemonInPlay fossilPip = fossilPip("sv3pt5-153", "Antique Helix Fossil");
        state.getPlayer1().setActivePokemon(fossilPip);
        boolean blocked = registry.forPassive("sv3pt5-153")
                .map(pe -> pe.blocksOpponentStadiumPlay(fossilPip, state))
                .orElse(false);
        assertTrue(blocked, "Helical Swell blocks opponent Stadium when Active");
    }

    @Test
    @DisplayName("Helical Swell — does NOT block when Helix Fossil is on bench")
    void helixFossil_doesNotBlockStadium_whenOnBench() {
        PokemonInPlay fossilPip = fossilPip("sv3pt5-153", "Antique Helix Fossil");
        state.getPlayer1().setActivePokemon(pokemon("some-active", 80));
        state.getPlayer1().getBench().add(fossilPip);
        boolean blocked = registry.forPassive("sv3pt5-153")
                .map(pe -> pe.blocksOpponentStadiumPlay(fossilPip, state))
                .orElse(false);
        assertFalse(blocked, "Helical Swell only applies when Active");
    }

    // ── Voluntary self-discard ability ────────────────────────────────────────

    @Test
    @DisplayName("Dome Fossil voluntary-discard ability: removes fossil from bench, adds to discard")
    void domeFossil_voluntaryDiscard_fromBench() {
        PokemonInPlay fossilPip = fossilPip("sv3pt5-152", "Antique Dome Fossil");
        state.getPlayer1().getBench().add(fossilPip);

        AbilityContext ctx = new AbilityContext(state, "p1", fossilPip, 0, null, flipper, events::add);
        registry.forAbility("sv3pt5-152").ifPresent(a -> a.apply(ctx));

        assertTrue(state.getPlayer1().getBench().isEmpty(), "fossil removed from bench");
        assertTrue(state.getPlayer1().getDiscardPile().contains(fossilPip.getFossilTrainerCard()),
                "original trainer card in discard pile");
    }

    // ── Aerodactyl evolution from Old Amber ───────────────────────────────────

    @Test
    @DisplayName("Aerodactyl can evolve from Antique Old Amber fossil stub via RuleValidator")
    void aerodactyl_evolvesFromOldAmber() {
        // Old Amber fossil stub has name "Antique Old Amber" and turnsInPlay > 0
        PokemonInPlay oldAmberPip = fossilPip("sv3pt5-154", "Antique Old Amber");
        oldAmberPip.setTurnsInPlay(1);
        state.getPlayer1().getBench().add(oldAmberPip);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        PokemonCard aerodactyl = aerodactylCard();
        RuleValidator rules = new RuleValidator(new EnergyCostMatcher(), registry);
        // targetBenchIndex = 0 (first bench slot)
        var result = rules.canEvolve(state, "p1", 0, aerodactyl);
        assertTrue(result.ok(), "Aerodactyl should be able to evolve from Old Amber stub: " + result.reason());
    }

    @Test
    @DisplayName("Aerodactyl cannot evolve from Dome Fossil (wrong name)")
    void aerodactyl_cannotEvolveFromDomeFossil() {
        PokemonInPlay domePip = fossilPip("sv3pt5-152", "Antique Dome Fossil");
        domePip.setTurnsInPlay(1);
        state.getPlayer1().getBench().add(domePip);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        PokemonCard aerodactyl = aerodactylCard();
        RuleValidator rules = new RuleValidator(new EnergyCostMatcher(), registry);
        var result = rules.canEvolve(state, "p1", 0, aerodactyl);
        assertFalse(result.ok(), "Aerodactyl should not evolve from Dome Fossil");
    }

    // ── Devolution Ray (sv3pt5-142) ───────────────────────────────────────────

    @Test
    @DisplayName("Devolution Ray — devolves opponent's evolved Active by removing current card to hand")
    void devolutionRay_devolvesEvolvedOpponent() {
        // Defender went through one evolution: base → stage1
        PokemonCard base = pokemonCard("base-pokemon", "Magikarp", 30);
        PokemonCard stage1 = pokemonCard("stage1-pokemon", "Gyarados", 130);
        p2Active.getEvolutionStack().add(base);    // base is in stack (was previous)
        p2Active.setCard(stage1);                   // current card is the evolved stage1

        AttackContext ctx = buildCtx("sv3pt5-142", "Devolution Ray", "100");
        registry.forAttack("sv3pt5-142", "Devolution Ray").ifPresent(e -> e.applyAfterDamage(ctx));

        // After Devolution Ray: stage1 (Gyarados) goes to P2's hand (the opponent of P1)
        // P2's defender regresses to base (Magikarp)
        assertSame(base, p2Active.getCard(), "defender regressed to base card");
        assertTrue(state.getPlayer2().getHand().contains(stage1), "stage1 card moved to P2's hand");
        assertTrue(p2Active.getEvolutionStack().isEmpty(), "evolution stack cleared of previous card");
    }

    @Test
    @DisplayName("Devolution Ray — no devolve effect if opponent's Active is not evolved")
    void devolutionRay_noEffectOnBasePokemon() {
        // p2Active has no evolution stack (was never evolved)
        PokemonCard originalCard = (PokemonCard) p2Active.getCard();
        assertTrue(p2Active.getEvolutionStack().isEmpty());

        AttackContext ctx = buildCtx("sv3pt5-142", "Devolution Ray", "100");
        registry.forAttack("sv3pt5-142", "Devolution Ray").ifPresent(e -> e.applyAfterDamage(ctx));

        assertSame(originalCard, p2Active.getCard(), "defender card unchanged (not evolved)");
        assertTrue(state.getPlayer2().getHand().isEmpty(), "no card added to hand");
    }

    @Test
    @DisplayName("Evolution tracking — evolving pushes previous card to evolutionStack")
    void evolveAction_pushesPreviousToEvolutionStack() {
        PokemonCard base = pokemonCard("sv3pt5-base", "Kabuto", 40);
        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setCard(base);
        benchPip.setStatusConditions(new StatusEffectSet());
        benchPip.setAttachedEnergies(new ArrayList<>());
        benchPip.setTurnsInPlay(2);
        state.getPlayer1().getBench().add(benchPip);

        PokemonCard kabutops = pokemonCard("sv3pt5-stage1", "Kabutops", 120);
        kabutops.setEvolvesFrom("Kabuto");
        kabutops.setStage(ar.edu.utn.frc.tup.piii.engine.enums.CardStage.STAGE_1);
        state.getPlayer1().getHand().add(kabutops);
        state.getPlayer1().setFirstPlayer(false);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        dispatcher.dispatch(new EvolveAction("g30", "p1", 0, 0), state, events::add);

        assertEquals(1, benchPip.getEvolutionStack().size(), "base pushed to stack on evolve");
        assertSame(base, benchPip.getEvolutionStack().get(0));
        assertSame(kabutops, benchPip.getCard());
    }

    // ── Evolved-fossil edge cases ─────────────────────────────────────────────

    @Test
    @DisplayName("Evolved fossil (Aerodactyl over Old Amber) KO awards prizes normally")
    void evolvedFossil_knockedOut_awardsPrizes() {
        PokemonInPlay pip = fossilPip("sv3pt5-154", "Antique Old Amber");
        PokemonCard stub = (PokemonCard) pip.getCard();
        pip.getEvolutionStack().add(stub);
        pip.setCard(aerodactylCard());
        assertFalse(pip.isFossil(), "evolved fossil no longer has fossil semantics");

        pip.setDamageCounters(13); // 130 HP KO
        state.getPlayer1().setActivePokemon(pip);
        for (int i = 0; i < 6; i++) {
            state.getPlayer2().getPrizeCards().add(energyCard("prize-" + i));
        }
        KnockoutResolver ko = new KnockoutResolver(new VictoryConditionChecker());
        ko.resolveKnockout(state, "p1", events::add);

        // With async prize flow: CHOOSE_PRIZE_CARD pending — prize not yet taken
        ar.edu.utn.frc.tup.piii.engine.state.PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd, "CHOOSE_PRIZE_CARD must be pending after Aerodactyl KO");
        assertEquals("CHOOSE_PRIZE_CARD", pd.getType());
        assertEquals(6, state.getPlayer2().getPrizeCards().size(),
                "prize stays in zone until CHOOSE_PRIZE_CARD decision resolves");

        // Simulate prize selection: take 1 prize (Aerodactyl = 1 prize)
        state.getPlayer2().getHand().add(state.getPlayer2().getPrizeCards().remove(0));
        state.setPendingDecision(null);

        assertEquals(5, state.getPlayer2().getPrizeCards().size(), "1 prize taken for Aerodactyl KO after selection");
        assertTrue(state.getPlayer1().getDiscardPile().contains(pip.getFossilTrainerCard()),
                "underlying fossil trainer card discarded");
        assertFalse(state.getPlayer1().getDiscardPile().contains(stub),
                "synthetic fossil stub is not discarded as a real card");
    }

    @Test
    @DisplayName("Devolution Ray on evolved fossil restores fossil semantics (stub back in play)")
    void devolutionRay_restoresFossilSemantics() {
        PokemonInPlay pip = fossilPip("sv3pt5-154", "Antique Old Amber");
        PokemonCard stub = (PokemonCard) pip.getCard();
        PokemonCard aero = aerodactylCard();
        pip.getEvolutionStack().add(stub);
        pip.setCard(aero);
        state.getPlayer2().setActivePokemon(pip);

        AttackContext ctx = buildCtx("sv3pt5-142", "Devolution Ray", "100");
        ctx.setDefender(pip);
        registry.forAttack("sv3pt5-142", "Devolution Ray").ifPresent(e -> e.applyAfterDamage(ctx));

        assertSame(stub, pip.getCard(), "defender regressed to the fossil stub");
        assertTrue(pip.isFossil(), "fossil semantics restored after devolve");
        assertTrue(state.getPlayer2().getHand().contains(aero), "Aerodactyl card returned to hand");
    }

    @Test
    @DisplayName("KO discards evolution-history cards along with the Pokémon")
    void knockout_discardsEvolutionHistory() {
        PokemonCard base = pokemonCard("base-x", "Kabuto", 40);
        PokemonCard stage1 = pokemonCard("stage1-x", "Kabutops", 120);
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(stage1);
        pip.getEvolutionStack().add(base);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setDamageCounters(12); // 120 HP KO
        state.getPlayer1().setActivePokemon(pip);
        for (int i = 0; i < 6; i++) {
            state.getPlayer2().getPrizeCards().add(energyCard("prize-" + i));
        }
        KnockoutResolver ko = new KnockoutResolver(new VictoryConditionChecker());
        ko.resolveKnockout(state, "p1", events::add);

        assertTrue(state.getPlayer1().getDiscardPile().contains(stage1), "current card discarded");
        assertTrue(state.getPlayer1().getDiscardPile().contains(base), "evolution-history card discarded");
        assertTrue(pip.getEvolutionStack().isEmpty(), "stack cleared on KO");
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
        p1Active.getCard().setId(cardId);
        return ctx;
    }

    private GameState buildState() {
        GameState s = new GameState();
        s.setGameId("g30");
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

    private PokemonCard pokemonCard(String id, String name, int hp) {
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName(name);
        card.setHp(hp);
        card.setSupertype("Pokémon");
        card.setTypes(List.of("Colorless"));
        card.setStage(ar.edu.utn.frc.tup.piii.engine.enums.CardStage.BASIC);
        return card;
    }

    /**
     * Builds a PokemonInPlay representing an Antique Fossil played as a Pokémon — the same
     * structure ActionDispatcher.handlePlayTrainer creates when playing a fossil item.
     */
    private PokemonInPlay fossilPip(String cardId, String fossilName) {
        TrainerCard trainer = fossilCard(cardId, fossilName);
        PokemonCard stub = new PokemonCard();
        stub.setId(cardId);
        stub.setName(fossilName);
        stub.setHp(60);
        stub.setTypes(List.of("Colorless"));
        stub.setStage(ar.edu.utn.frc.tup.piii.engine.enums.CardStage.BASIC);
        stub.setRetreatCost(List.of());
        stub.setAttacks(List.of());
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(stub);
        pip.setFossilTrainerCard(trainer);
        pip.setCantRetreat(true);
        pip.setStatusConditions(new StatusEffectSet());
        pip.setAttachedEnergies(new ArrayList<>());
        return pip;
    }

    private TrainerCard fossilCard(String id, String name) {
        TrainerCard tc = new TrainerCard();
        tc.setId(id);
        tc.setName(name);
        tc.setSupertype("Trainer");
        tc.setTrainerType(TrainerType.ITEM);
        return tc;
    }

    private PokemonCard aerodactylCard() {
        PokemonCard card = new PokemonCard();
        card.setId("sv3pt5-142");
        card.setName("Aerodactyl");
        card.setHp(130);
        card.setSupertype("Pokémon");
        card.setEvolvesFrom("Antique Old Amber");
        card.setTypes(List.of("Colorless"));
        card.setStage(ar.edu.utn.frc.tup.piii.engine.enums.CardStage.STAGE_1);
        return card;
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
