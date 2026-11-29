package ar.edu.utn.frc.tup.piii.engine.rules;

import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleValidatorTest {

    private RuleValidator rules;
    private GameState state;

    @BeforeEach
    void setUp() {
        rules = new RuleValidator(new EnergyCostMatcher());
        state = new GameState();
        state.setTurnPhase(TurnPhase.MAIN);
        state.setPlayer1(player("p1"));
        state.setPlayer2(player("p2"));
    }

    @Test
    void evolution_blocked_onEntryTurnAndFirstPlayerTurn() {
        PokemonCard basic = pokemon("Charmander", CardStage.BASIC);
        PokemonCard evolution = pokemon("Charmeleon", CardStage.STAGE_1);
        evolution.setEvolvesFrom("Charmander");
        PokemonInPlay bench = inPlay(basic);
        bench.setTurnsInPlay(0);
        state.getPlayer1().getBench().add(bench);

        assertFalse(rules.canEvolve(state, "p1", 0, evolution).ok());

        bench.setTurnsInPlay(1);
        state.getPlayer1().setFirstPlayer(true);
        state.getPlayer1().setHasPlayedFirstTurn(false);
        assertFalse(rules.canEvolve(state, "p1", 0, evolution).ok());
    }

    @Test
    void evolution_allowed_afterEntryTurn() {
        PokemonCard basic = pokemon("Charmander", CardStage.BASIC);
        PokemonCard evolution = pokemon("Charmeleon", CardStage.STAGE_1);
        evolution.setEvolvesFrom("Charmander");
        PokemonInPlay bench = inPlay(basic);
        bench.setTurnsInPlay(1);
        state.getPlayer1().getBench().add(bench);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertTrue(rules.canEvolve(state, "p1", 0, evolution).ok());
    }

    @Test
    void attack_blocked_firstPlayerFirstTurn() {
        state.getPlayer1().setFirstPlayer(true);
        state.getPlayer1().setHasPlayedFirstTurn(false);
        assertFalse(rules.canAttack(state, "p1", 0).ok());
    }

    @Test
    void attack_blocked_withoutEnergy() {
        activeCard("p1").getAttacks().set(0, new Attack("Ember", "30", List.of("Fire"), ""));
        assertFalse(rules.canAttack(state, "p1", 0).ok());
    }

    @Test
    void attack_allowed_inMainWithEnergy() {
        activeCard("p1").getAttacks().set(0, new Attack("Ember", "30", List.of("Fire"), ""));
        state.getPlayer1().getActivePokemon().getAttachedEnergies().add(energy("Fire Energy"));
        assertTrue(rules.canAttack(state, "p1", 0).ok());
    }

    @Test
    void retreat_blockedAsleepAndParalyzedAndByEnergy() {
        activeCard("p1").setRetreatCost(List.of("Colorless"));
        assertFalse(rules.canRetreat(state, "p1").ok());

        state.getPlayer1().getActivePokemon().getAttachedEnergies().add(energy("Water Energy"));
        state.getPlayer1().getActivePokemon().getStatusConditions().applyExclusive(ExclusiveStatusCondition.ASLEEP, 1);
        assertFalse(rules.canRetreat(state, "p1").ok());

        state.getPlayer1().getActivePokemon().getStatusConditions().applyExclusive(ExclusiveStatusCondition.PARALYZED, 1);
        assertFalse(rules.canRetreat(state, "p1").ok());
    }

    @Test
    void retreat_blocked_byCantRetreatLock() {
        activeCard("p1").setRetreatCost(List.of());
        assertTrue(rules.canRetreat(state, "p1").ok(), "sanity: retreat allowed before lock");

        state.getPlayer1().getActivePokemon().setCantRetreat(true);
        assertFalse(rules.canRetreat(state, "p1").ok(),
                "cantRetreat lock must block retreating");
    }

    @Test
    void attack_blocked_byCantAttackNextTurnLock() {
        activeCard("p1").getAttacks().set(0, new Attack("Ember", "30", List.of("Fire"), ""));
        state.getPlayer1().getActivePokemon().getAttachedEnergies().add(energy("Fire Energy"));
        assertTrue(rules.canAttack(state, "p1", 0).ok(), "sanity: attack allowed before lock");

        state.getPlayer1().getActivePokemon().setCantAttackNextTurn(true);
        assertFalse(rules.canAttack(state, "p1", 0).ok(),
                "cantAttackNextTurn lock must block attacking");
    }

    @Test
    void attack_blockedAsleepAndParalyzed() {
        activeCard("p1").getAttacks().set(0, new Attack("Ember", "30", List.of("Fire"), ""));
        state.getPlayer1().getActivePokemon().getAttachedEnergies().add(energy("Fire Energy"));
        assertTrue(rules.canAttack(state, "p1", 0).ok(), "sanity: attack allowed before status");

        state.getPlayer1().getActivePokemon().getStatusConditions().applyExclusive(ExclusiveStatusCondition.ASLEEP, 1);
        assertFalse(rules.canAttack(state, "p1", 0).ok(), "ASLEEP Pokémon cannot attack");

        state.getPlayer1().getActivePokemon().getStatusConditions().applyExclusive(ExclusiveStatusCondition.PARALYZED, 1);
        assertFalse(rules.canAttack(state, "p1", 0).ok(), "PARALYZED Pokémon cannot attack");
    }

    @Test
    void turnFlags_blockEnergyAndSupporter() {
        state.getPlayer1().setAttachedEnergyThisTurn(true);
        state.getPlayer1().setUsedSupporterThisTurn(true);
        assertFalse(rules.canAttachEnergy(state, "p1").ok());
        assertFalse(rules.canUseSupporter(state, "p1").ok());
    }

    @Test
    void supporter_blocked_firstPlayerFirstTurn() {
        state.getPlayer1().setFirstPlayer(true);
        state.getPlayer1().setHasPlayedFirstTurn(false);
        assertFalse(rules.canUseSupporter(state, "p1").ok(),
                "First player should not be allowed to use a Supporter on their first turn");
    }

    @Test
    void evolution_blocked_secondPlayerFirstTurn() {
        PokemonCard basic = pokemon("Charmander", CardStage.BASIC);
        PokemonCard evolution = pokemon("Charmeleon", CardStage.STAGE_1);
        evolution.setEvolvesFrom("Charmander");
        PokemonInPlay bench = inPlay(basic);
        // Even if turnsInPlay is > 0, if the player hasn't played their first turn, evolution should be blocked
        bench.setTurnsInPlay(1);
        state.getPlayer2().getBench().add(bench);
        state.getPlayer2().setFirstPlayer(false);
        state.getPlayer2().setHasPlayedFirstTurn(false);

        assertFalse(rules.canEvolve(state, "p2", 0, evolution).ok(),
                "Second player should not be allowed to evolve on their first turn");
    }

    @Test
    void attack_allowed_secondPlayerOnFirstTurn() {
        // §18-6: The restriction on attacking on the first turn applies only to the first player.
        // The second player (firstPlayer=false) must be allowed to attack on their opening turn
        // even when hasPlayedFirstTurn=false, provided they have a valid attack with matching energy.
        // The default player() helper gives p2 an active with Attack("Tackle","10",List.of(),"")
        // which has no energy cost, so no attachment is needed.
        state.setCurrentPlayerId("p2");
        state.getPlayer2().setFirstPlayer(false);
        state.getPlayer2().setHasPlayedFirstTurn(false);
        assertTrue(rules.canAttack(state, "p2", 0).ok(),
                "Second player must be allowed to attack on their first turn");
    }

    @Test
    void playBasic_requiresMainBasicAndBenchSpace() {
        assertFalse(rules.canPlayBasicToBench(state, "p1", pokemon("Stage", CardStage.STAGE_1)).ok());
        assertTrue(rules.canPlayBasicToBench(state, "p1", pokemon("Basic", CardStage.BASIC)).ok());
    }

    @Test
    void invalidPhase_blocksMainActions() {
        state.setTurnPhase(TurnPhase.DRAW);

        assertFalse(rules.canPlayBasicToBench(state, "p1", pokemon("Basic", CardStage.BASIC)).ok());
        assertFalse(rules.canEvolve(state, "p1", 0, pokemon("Stage", CardStage.STAGE_1)).ok());
        assertFalse(rules.canAttachEnergy(state, "p1").ok());
        assertFalse(rules.canUseSupporter(state, "p1").ok());
        assertFalse(rules.canRetreat(state, "p1").ok());
        assertFalse(rules.canAttack(state, "p1", 0).ok());
    }

    @Test
    void evolution_rejectsInvalidIndexNonPokemonAndMismatch() {
        assertFalse(rules.canEvolve(state, "p1", 0, pokemon("Stage", CardStage.STAGE_1)).ok());

        PokemonInPlay nonPokemon = inPlay(energy("Fire Energy"));
        nonPokemon.setTurnsInPlay(1);
        state.getPlayer1().getBench().add(nonPokemon);
        assertFalse(rules.canEvolve(state, "p1", 0, pokemon("Stage", CardStage.STAGE_1)).ok());

        state.getPlayer1().getBench().clear();
        PokemonInPlay basic = inPlay(pokemon("Squirtle", CardStage.BASIC));
        basic.setTurnsInPlay(1);
        state.getPlayer1().getBench().add(basic);
        PokemonCard evolution = pokemon("Charmeleon", CardStage.STAGE_1);
        evolution.setEvolvesFrom("Charmander");
        assertFalse(rules.canEvolve(state, "p1", 0, evolution).ok());
    }

    @Test
    void retreat_rejectsUsedFlagNoActiveAndAllowsPaidCost() {
        state.getPlayer1().setRetreatUsedThisTurn(true);
        assertFalse(rules.canRetreat(state, "p1").ok());

        state.getPlayer1().setRetreatUsedThisTurn(false);
        state.getPlayer1().setActivePokemon(null);
        assertFalse(rules.canRetreat(state, "p1").ok());

        state.getPlayer1().setActivePokemon(inPlay(pokemon("active", CardStage.BASIC)));
        activeCard("p1").setRetreatCost(List.of("Colorless"));
        state.getPlayer1().getActivePokemon().getAttachedEnergies().add(energy("Water Energy"));
        assertTrue(rules.canRetreat(state, "p1").ok());
    }

    @Test
    void attack_rejectsNoActiveAndInvalidIndex() {
        state.getPlayer1().setActivePokemon(null);
        assertFalse(rules.canAttack(state, "p1", 0).ok());

        state.getPlayer1().setActivePokemon(inPlay(pokemon("active", CardStage.BASIC)));
        assertFalse(rules.canAttack(state, "p1", 99).ok());
    }

    @Test
    void stadium_blocked_byDuplicateName() {
        TrainerCard inPlayStadium = new TrainerCard();
        inPlayStadium.setName("Fairy Garden");
        inPlayStadium.setId("xy1-117");
        state.setStadium(inPlayStadium);

        TrainerCard handStadium = new TrainerCard();
        handStadium.setName("Fairy Garden");
        handStadium.setId("xy1-117-dup");

        assertFalse(rules.canPlayStadium(state, "p1", handStadium).ok(),
                "Should block playing a Stadium card with the exact same name as the active one");
    }

    @Test
    void stadium_blocked_byAlreadyPlayedThisTurn() {
        state.getPlayer1().setPlayedStadiumThisTurn(true);

        TrainerCard handStadium = new TrainerCard();
        handStadium.setName("Shadow Circle");
        handStadium.setId("xy1-126");

        assertFalse(rules.canPlayStadium(state, "p1", handStadium).ok(),
                "Should block playing a Stadium card if the player already played one this turn");
    }

    @Test
    void stadium_allowed_ifDifferentNameAndNotPlayed() {
        TrainerCard inPlayStadium = new TrainerCard();
        inPlayStadium.setName("Fairy Garden");
        inPlayStadium.setId("xy1-117");
        state.setStadium(inPlayStadium);

        state.getPlayer1().setPlayedStadiumThisTurn(false);

        TrainerCard handStadium = new TrainerCard();
        handStadium.setName("Shadow Circle");
        handStadium.setId("xy1-126");

        assertTrue(rules.canPlayStadium(state, "p1", handStadium).ok(),
                "Should allow playing a Stadium with a different name if none has been played this turn");
    }

    private GameState.PlayerState player(String id) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(id);
        player.setHand(new ArrayList<>());
        player.setDeck(new ArrayList<>());
        player.setDiscardPile(new ArrayList<>());
        player.setPrizeCards(new ArrayList<>(List.of(new PokemonCard())));
        player.setBench(new ArrayList<>());
        player.setActivePokemon(inPlay(pokemon(id + "-active", CardStage.BASIC)));
        return player;
    }

    private PokemonCard activeCard(String playerId) {
        return (PokemonCard) (playerId.equals("p1") ? state.getPlayer1() : state.getPlayer2())
                .getActivePokemon().getCard();
    }

    private PokemonInPlay inPlay(Card card) {
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        return pip;
    }

    private PokemonCard pokemon(String name, CardStage stage) {
        PokemonCard card = new PokemonCard();
        card.setId(name);
        card.setName(name);
        card.setStage(stage);
        card.setRetreatCost(List.of());
        card.setAttacks(new ArrayList<>(List.of(new Attack("Tackle", "10", List.of(), ""))));
        return card;
    }

    private EnergyCard energy(String name) {
        EnergyCard card = new EnergyCard();
        card.setName(name);
        return card;
    }

    // ── canPlayBasicToBench: bench full ───────────────────────────────────────

    @Test
    void playBasic_benchFull_rejected() {
        PokemonCard basic = pokemon("Pikachu", CardStage.BASIC);
        for (int i = 0; i < 5; i++) {
            state.getPlayer1().getBench().add(inPlay(pokemon("Bench" + i, CardStage.BASIC)));
        }
        assertFalse(rules.canPlayBasicToBench(state, "p1", basic).ok(),
                "Bench full (5): must reject basic play");
    }

    @Test
    void playBasic_nullCard_rejected() {
        assertFalse(rules.canPlayBasicToBench(state, "p1", null).ok());
    }

    // ── canEvolve: active target (benchIndex < 0) ─────────────────────────────

    @Test
    void evolution_active_allowed_afterEntryTurn() {
        PokemonCard basic = pokemon("Charmander", CardStage.BASIC);
        PokemonCard evolution = pokemon("Charmeleon", CardStage.STAGE_1);
        evolution.setEvolvesFrom("Charmander");
        state.getPlayer1().setActivePokemon(inPlay(basic));
        state.getPlayer1().getActivePokemon().setTurnsInPlay(1);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertTrue(rules.canEvolve(state, "p1", -1, evolution).ok());
    }

    @Test
    void evolution_active_null_rejected() {
        PokemonCard evolution = pokemon("Charmeleon", CardStage.STAGE_1);
        evolution.setEvolvesFrom("Charmander");
        state.getPlayer1().setActivePokemon(null);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertFalse(rules.canEvolve(state, "p1", -1, evolution).ok(),
                "No active Pokémon: evolution must be rejected");
    }

    @Test
    void evolution_nullEvolution_rejected() {
        PokemonInPlay bench = inPlay(pokemon("Charmander", CardStage.BASIC));
        bench.setTurnsInPlay(1);
        state.getPlayer1().getBench().add(bench);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertFalse(rules.canEvolve(state, "p1", 0, null).ok());
    }

    @Test
    void evolution_evolvesFromNull_rejected() {
        PokemonInPlay bench = inPlay(pokemon("Charmander", CardStage.BASIC));
        bench.setTurnsInPlay(1);
        state.getPlayer1().getBench().add(bench);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        PokemonCard evolution = pokemon("Charmeleon", CardStage.STAGE_1);
        // evolvesFrom not set → null
        assertFalse(rules.canEvolve(state, "p1", 0, evolution).ok());
    }

    // ── canRetreat: null active with non-null card guard ──────────────────────

    @Test
    void retreat_allowed_freeCost() {
        // Active has zero retreat cost → can always retreat (energy wise)
        state.getPlayer1().getActivePokemon().getAttachedEnergies().clear();
        activeCard("p1").setRetreatCost(List.of()); // free retreat
        assertTrue(rules.canRetreat(state, "p1").ok());
    }

    // ── attackCostDiscount: null registry returns zero ────────────────────────

    @Test
    void attackCostDiscount_nullRegistry_returnsZero() {
        // RuleValidator constructed without registry
        RuleValidator rulesNoRegistry = new RuleValidator(new ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher());
        assertEquals(0, rulesNoRegistry.attackCostDiscount(state, state.getPlayer1().getActivePokemon()));
    }

    @Test
    void attackCostDiscount_nullActive_returnsZero() {
        RuleValidator rulesNoRegistry = new RuleValidator(new ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher());
        assertEquals(0, rulesNoRegistry.attackCostDiscount(state, null));
    }

    // ── canPlayStadium: Chrono Wind lock ──────────────────────────────────────

    @Test
    void stadium_blocked_byChronoWindLock() {
        state.getPlayer1().setCannotPlayStadiumNextTurn(true);
        TrainerCard s = new TrainerCard();
        s.setName("Any Stadium");
        s.setId("any-stadium");
        assertFalse(rules.canPlayStadium(state, "p1", s).ok(),
                "Chrono Wind must block stadium play");
    }

    // ── canAttack: confused check is not in validator but covered via other paths
    // canRetreat: confused is not blocked by validator (only ASLEEP/PARALYZED)

    @Test
    void attack_notBlockedByConfused() {
        activeCard("p1").getAttacks().set(0, new Attack("Ember", "30", List.of("Fire"), ""));
        state.getPlayer1().getActivePokemon().getAttachedEnergies().add(energy("Fire Energy"));
        state.getPlayer1().getActivePokemon().getStatusConditions()
                .applyExclusive(ExclusiveStatusCondition.CONFUSED, 1);
        // Confused does NOT block attack in RuleValidator — the attack pipeline handles it
        assertTrue(rules.canAttack(state, "p1", 0).ok(),
                "CONFUSED must not block attack at RuleValidator level");
    }

    // ── canEvolve: bench invalid index ───────────────────────────────────────

    @Test
    void evolution_benchIndexTooLarge_rejected() {
        state.getPlayer1().setHasPlayedFirstTurn(true);
        PokemonCard evolution = pokemon("Charmeleon", CardStage.STAGE_1);
        evolution.setEvolvesFrom("Charmander");
        // bench is empty, index 0 is invalid
        assertFalse(rules.canEvolve(state, "p1", 0, evolution).ok());
    }

    // ── canRareCandyEvolve ────────────────────────────────────────────────────

    /** T4.3 — valid path: Basic in play since last turn, Stage-2 with matching chain. */
    @Test
    void rareCandy_allowed_basicInPlaySinceLastTurn() {
        PokemonCard basicCard = pokemon("Bulbasaur", CardStage.BASIC);
        PokemonCard stage2Card = pokemon("Venusaur", CardStage.STAGE_2);
        stage2Card.setEvolvesFrom("Ivysaur"); // Stage-1 name

        PokemonInPlay target = inPlay(basicCard);
        target.setTurnsInPlay(1); // was in play before this turn
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertTrue(rules.canRareCandyEvolve(state, "p1", target, stage2Card).ok(),
                "Rare Candy must be allowed for a Basic in play since last turn with a valid Stage-2");
    }

    /** T4.4 (a) — blocked when the target Basic was put into play this turn. */
    @Test
    void rareCandy_blocked_basicPlayedThisTurn() {
        PokemonCard basicCard = pokemon("Bulbasaur", CardStage.BASIC);
        PokemonCard stage2Card = pokemon("Venusaur", CardStage.STAGE_2);
        stage2Card.setEvolvesFrom("Ivysaur");

        PokemonInPlay target = inPlay(basicCard);
        target.setTurnsInPlay(0); // played this turn
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertFalse(rules.canRareCandyEvolve(state, "p1", target, stage2Card).ok(),
                "Rare Candy must be blocked when the Basic was played this turn");
    }

    /** T4.4 (b) — blocked on the player's first turn. */
    @Test
    void rareCandy_blocked_firstTurn() {
        PokemonCard basicCard = pokemon("Bulbasaur", CardStage.BASIC);
        PokemonCard stage2Card = pokemon("Venusaur", CardStage.STAGE_2);
        stage2Card.setEvolvesFrom("Ivysaur");

        PokemonInPlay target = inPlay(basicCard);
        target.setTurnsInPlay(1);
        state.getPlayer1().setHasPlayedFirstTurn(false); // first turn

        assertFalse(rules.canRareCandyEvolve(state, "p1", target, stage2Card).ok(),
                "Rare Candy must be blocked on the player's first turn");
    }

    /** T4.4 (c) — normal canEvolve() must reject Basic → Stage-2 directly (without Rare Candy). */
    @Test
    void normalEvolve_rejectsBasicToStage2() {
        PokemonCard basicCard = pokemon("Bulbasaur", CardStage.BASIC);
        PokemonCard stage2Card = pokemon("Venusaur", CardStage.STAGE_2);
        // Normal canEvolve checks evolvesFrom against current card name
        stage2Card.setEvolvesFrom("Ivysaur"); // "Ivysaur" != "Bulbasaur"

        PokemonInPlay bench = inPlay(basicCard);
        bench.setTurnsInPlay(1);
        state.getPlayer1().getBench().add(bench);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertFalse(rules.canEvolve(state, "p1", 0, stage2Card).ok(),
                "canEvolve must reject Stage-2 directly on a Basic without Rare Candy");
    }

    /** T4.4 (d) — Rare Candy blocked if stage2Card is null. */
    @Test
    void rareCandy_blocked_nullStage2Card() {
        PokemonInPlay target = inPlay(pokemon("Bulbasaur", CardStage.BASIC));
        target.setTurnsInPlay(1);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertFalse(rules.canRareCandyEvolve(state, "p1", target, null).ok(),
                "Rare Candy must be blocked when stage2Card is null");
    }

    @Test
    void rareCandy_blocked_nullTarget() {
        PokemonCard stage2 = pokemon("Venusaur", CardStage.STAGE_2);
        stage2.setEvolvesFrom("Ivysaur");
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertFalse(rules.canRareCandyEvolve(state, "p1", null, stage2).ok(),
                "Rare Candy must be blocked when target is null");
    }

    @Test
    void rareCandy_blocked_stage2HasNullEvolvesFrom() {
        PokemonCard basicCard = pokemon("Bulbasaur", CardStage.BASIC);
        PokemonCard stage2 = pokemon("Venusaur", CardStage.STAGE_2);
        stage2.setEvolvesFrom(null); // no evolvesFrom

        PokemonInPlay target = inPlay(basicCard);
        target.setTurnsInPlay(1);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertFalse(rules.canRareCandyEvolve(state, "p1", target, stage2).ok(),
                "Rare Candy must be blocked when stage2Card has no evolvesFrom");
    }

    @Test
    void rareCandy_blocked_targetIsStage1NotBasic() {
        PokemonCard stage1 = pokemon("Ivysaur", CardStage.STAGE_1);
        PokemonCard stage2 = pokemon("Venusaur", CardStage.STAGE_2);
        stage2.setEvolvesFrom("Ivysaur");

        PokemonInPlay target = inPlay(stage1);
        target.setTurnsInPlay(1);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertFalse(rules.canRareCandyEvolve(state, "p1", target, stage2).ok(),
                "Rare Candy must be blocked when target is not BASIC");
    }

    // ── effectiveRetreatCost: extra retreat cost surcharge ────────────────────

    @Test
    void effectiveRetreatCost_noExtra_returnsBaseOnly() {
        PokemonInPlay pip = inPlay(pokemon("pip", CardStage.BASIC));
        activeCard("p1").setRetreatCost(List.of("Colorless"));
        List<String> cost = rules.effectiveRetreatCost(state, pip, (PokemonCard) pip.getCard());
        assertEquals(List.of(), cost); // pip's card has no retreat cost (separate object)
    }

    @Test
    void effectiveRetreatCost_withExtra_appendsColorless() {
        PokemonCard card = pokemon("pip", CardStage.BASIC);
        card.setRetreatCost(List.of("Colorless"));
        PokemonInPlay pip = inPlay(card);
        pip.setExtraRetreatCostNextTurn(2);
        List<String> cost = rules.effectiveRetreatCost(state, pip, card);
        assertEquals(3, cost.size(), "1 base + 2 extra = 3 Colorless");
    }

    // ── attackCostDiscount: with effectRegistry + registered passive ─────────

    @Test
    void attackCostDiscount_withRegistry_registeredPassive_returnsDiscount() {
        EffectRegistry reg = new EffectRegistry();
        reg.registerPassive("discount-card", new PassiveEffect() {
            @Override
            public int attackCostColorlessDiscount(PokemonInPlay self, GameState s) { return 2; }
        });
        RuleValidator rv = new RuleValidator(new EnergyCostMatcher(), reg);
        PokemonCard card = pokemon("discount-card", CardStage.BASIC);
        PokemonInPlay pip = inPlay(card);
        assertEquals(2, rv.attackCostDiscount(state, pip));
    }

    @Test
    void attackCostDiscount_withRegistry_noPassiveRegistered_returnsZero() {
        EffectRegistry reg = new EffectRegistry();
        RuleValidator rv = new RuleValidator(new EnergyCostMatcher(), reg);
        PokemonCard card = pokemon("no-passive-card", CardStage.BASIC);
        PokemonInPlay pip = inPlay(card);
        assertEquals(0, rv.attackCostDiscount(state, pip));
    }

    // ── canRetreat: opponent active blocks retreat via registry passive ───────

    @Test
    void canRetreat_opponentPassiveBlocksRetreat() {
        EffectRegistry reg = new EffectRegistry();
        reg.registerPassive("blocker-card", new PassiveEffect() {
            @Override
            public boolean blocksOpponentActiveRetreat(PokemonInPlay holder, GameState s) { return true; }
        });
        RuleValidator rv = new RuleValidator(new EnergyCostMatcher(), reg);

        // p1 wants to retreat (active has free retreat cost)
        PokemonCard p1Card = pokemon("Squirtle", CardStage.BASIC);
        p1Card.setRetreatCost(List.of());
        PokemonInPlay p1Active = inPlay(p1Card);
        state.getPlayer1().setActivePokemon(p1Active);

        // p2 active has the blocking passive
        PokemonCard blocker = pokemon("blocker-card", CardStage.BASIC);
        PokemonInPlay p2Active = inPlay(blocker);
        state.getPlayer2().setActivePokemon(p2Active);

        assertFalse(rv.canRetreat(state, "p1").ok(), "Opponent passive must block retreat");
    }

    // ── hasPassiveFreeRetreat: card-level passive grants free retreat ─────────

    @Test
    void hasPassiveFreeRetreat_cardPassive_grantsFreeCost() {
        EffectRegistry reg = new EffectRegistry();
        reg.registerPassive("ice-float-card", new PassiveEffect() {
            @Override
            public boolean grantsHolderFreeRetreat(PokemonInPlay holder, GameState s) { return true; }
        });
        RuleValidator rv = new RuleValidator(new EnergyCostMatcher(), reg);

        PokemonCard card = pokemon("ice-float-card", CardStage.BASIC);
        card.setRetreatCost(List.of("Colorless", "Colorless"));  // normally expensive
        PokemonInPlay active = inPlay(card);
        state.getPlayer1().setActivePokemon(active);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertTrue(rv.canRetreat(state, "p1").ok(), "Card passive granting free retreat must allow 0-cost retreat");
    }

    // ── hasPassiveFreeRetreat: tool passive grants free retreat ──────────────

    @Test
    void hasPassiveFreeRetreat_toolPassive_grantsFreeCost() {
        EffectRegistry reg = new EffectRegistry();
        reg.registerPassive("big-balloon-tool", new PassiveEffect() {
            @Override
            public boolean grantsHolderFreeRetreat(PokemonInPlay holder, GameState s) { return true; }
        });
        RuleValidator rv = new RuleValidator(new EnergyCostMatcher(), reg);

        PokemonCard card = pokemon("no-passive-card", CardStage.BASIC);
        card.setRetreatCost(List.of("Colorless", "Colorless"));
        PokemonInPlay active = inPlay(card);
        TrainerCard tool = new TrainerCard();
        tool.setId("big-balloon-tool");
        tool.setName("Big Air Balloon");
        active.setAttachedTool(tool);
        state.getPlayer1().setActivePokemon(active);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertTrue(rv.canRetreat(state, "p1").ok(), "Tool passive granting free retreat must allow 0-cost retreat");
    }

    // ── hasPassiveFreeRetreat: ally passive grants free retreat ──────────────

    @Test
    void hasPassiveFreeRetreat_allyPassive_grantsFreeCost() {
        EffectRegistry reg = new EffectRegistry();
        reg.registerPassive("jet-cruise-card", new PassiveEffect() {
            @Override
            public boolean grantsAllyFreeRetreat(PokemonInPlay holder, PokemonInPlay target, GameState s) { return true; }
        });
        RuleValidator rv = new RuleValidator(new EnergyCostMatcher(), reg);

        PokemonCard card = pokemon("retreater", CardStage.BASIC);
        card.setRetreatCost(List.of("Colorless", "Colorless"));
        PokemonInPlay active = inPlay(card);
        state.getPlayer1().setActivePokemon(active);
        state.getPlayer1().setHasPlayedFirstTurn(true);

        PokemonCard allyCard = pokemon("jet-cruise-card", CardStage.BASIC);
        PokemonInPlay ally = inPlay(allyCard);
        state.getPlayer1().getBench().add(ally);

        assertTrue(rv.canRetreat(state, "p1").ok(), "Benched ally passive granting free retreat must allow 0-cost retreat");
    }

    // ── ownerOf: pip not in either player returns null (effectiveRetreatCost handles gracefully)

    @Test
    void effectiveRetreatCost_ownerNotFound_noFreeRetreat() {
        EffectRegistry reg = new EffectRegistry();
        RuleValidator rv = new RuleValidator(new EnergyCostMatcher(), reg);

        PokemonCard card = pokemon("orphan-card", CardStage.BASIC);
        card.setRetreatCost(List.of("Colorless"));
        PokemonInPlay orphan = inPlay(card);
        // orphan is NOT added to any player's active or bench

        List<String> cost = rv.effectiveRetreatCost(state, orphan, card);
        assertEquals(List.of("Colorless"), cost, "Orphan pip should have normal retreat cost (ownerOf returns null)");
    }

    @Test
    void evolution_targetCardIsNotPokemon_rejected() {
        TrainerCard trainer = new TrainerCard();
        state.getPlayer1().getBench().add(inPlay(trainer));
        PokemonCard evolution = pokemon("Charmeleon", CardStage.STAGE_1);
        evolution.setEvolvesFrom("Charmander");
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertFalse(rules.canEvolve(state, "p1", 0, evolution).ok());
    }

    @Test
    void rareCandy_wrongPhase_rejected() {
        state.setTurnPhase(TurnPhase.DRAW);
        PokemonInPlay target = inPlay(pokemon("Bulbasaur", CardStage.BASIC));
        target.setTurnsInPlay(1);
        PokemonCard stage2 = pokemon("Venusaur", CardStage.STAGE_2);
        stage2.setEvolvesFrom("Ivysaur");
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertFalse(rules.canRareCandyEvolve(state, "p1", target, stage2).ok());
    }

    @Test
    void rareCandy_targetCardIsNotPokemon_rejected() {
        PokemonInPlay target = inPlay(new TrainerCard());
        target.setTurnsInPlay(1);
        PokemonCard stage2 = pokemon("Venusaur", CardStage.STAGE_2);
        stage2.setEvolvesFrom("Ivysaur");
        state.getPlayer1().setHasPlayedFirstTurn(true);

        assertFalse(rules.canRareCandyEvolve(state, "p1", target, stage2).ok());
    }

    @Test
    void playStadium_wrongPhase_rejected() {
        state.setTurnPhase(TurnPhase.DRAW);
        TrainerCard stadium = new TrainerCard();
        stadium.setName("Test Stadium");

        assertFalse(rules.canPlayStadium(state, "p1", stadium).ok());
    }

    @Test
    void unknownPlayer_throwsRuleViolation() {
        assertThrows(ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException.class,
                () -> rules.canPlayBasicToBench(state, "missing", pokemon("Pikachu", CardStage.BASIC)));
    }
}
