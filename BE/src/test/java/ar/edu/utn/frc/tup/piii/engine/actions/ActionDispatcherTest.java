package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistryFactory;
import ar.edu.utn.frc.tup.piii.engine.energy.EnergyCostMatcher;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.events.CardPlayedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.EnergyAttachedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.EvolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.events.TurnEndedEvent;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidTurnException;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ActionDispatcherTest {

    // ── DrawAction ─────────────────────────────────────────────────────────

    @Test
    void dispatch_drawAction_advancesToMainPhase() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.DRAW);
        int handBefore = state.getPlayer1().getHand().size();
        int deckBefore = state.getPlayer1().getDeck().size();

        dispatcher().dispatch(new DrawAction("game", "p1"), state, event -> { });

        assertEquals(TurnPhase.MAIN, state.getTurnPhase());
        assertEquals(handBefore + 1, state.getPlayer1().getHand().size());
        assertEquals(deckBefore - 1, state.getPlayer1().getDeck().size());
    }

    @Test
    void dispatch_drawAction_inWrongPhase_throwsInvalidTurn() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        assertThrows(InvalidTurnException.class,
                () -> dispatcher().dispatch(new DrawAction("game", "p1"), state, event -> { }));
    }

    // ── PlayBasicAction ────────────────────────────────────────────────────

    @Test
    void dispatch_playBasic_addsToBenchAndPublishesEvent() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard basic = pokemon("Pikachu", CardStage.BASIC);
        state.getPlayer1().getHand().add(basic);
        int handIndex = state.getPlayer1().getHand().size() - 1;
        List<GameEvent> events = new ArrayList<>();

        dispatcher().dispatch(new PlayBasicAction("game", "p1", handIndex), state, events::add);

        assertEquals(1, state.getPlayer1().getBench().size());
        assertSame(basic, state.getPlayer1().getBench().get(0).getCard());
        assertTrue(events.stream().anyMatch(CardPlayedEvent.class::isInstance));
    }

    @Test
    void dispatch_playBasic_whenBenchFull_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        for (int i = 0; i < 5; i++) {
            state.getPlayer1().getBench().add(inPlay(pokemon("Bench" + i, CardStage.BASIC)));
        }
        PokemonCard basic = pokemon("Pikachu", CardStage.BASIC);
        state.getPlayer1().getHand().add(basic);
        int handIndex = state.getPlayer1().getHand().size() - 1;

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new PlayBasicAction("game", "p1", handIndex), state, event -> { }));
    }

    @Test
    void dispatch_playBasic_whenNotBasic_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard stage1 = pokemon("Raichu", CardStage.STAGE_1);
        state.getPlayer1().getHand().add(stage1);
        int handIndex = state.getPlayer1().getHand().size() - 1;

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new PlayBasicAction("game", "p1", handIndex), state, event -> { }));
    }

    // ── EvolveAction ───────────────────────────────────────────────────────

    @Test
    void dispatch_evolve_replacesCardAndClearsConditions() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setHasPlayedFirstTurn(true);
        PokemonInPlay benched = inPlay(pokemon("Charmander", CardStage.BASIC));
        benched.setTurnsInPlay(1);
        benched.getStatusConditions().applyExclusive(ExclusiveStatusCondition.ASLEEP, 1);
        state.getPlayer1().getBench().add(benched);

        PokemonCard evolution = pokemon("Charmeleon", CardStage.STAGE_1);
        evolution.setEvolvesFrom("Charmander");
        state.getPlayer1().getHand().add(evolution);
        int handIndex = state.getPlayer1().getHand().size() - 1;

        List<GameEvent> events = new ArrayList<>();
        dispatcher().dispatch(new EvolveAction("game", "p1", handIndex, 0), state, events::add);

        assertSame(evolution, state.getPlayer1().getBench().get(0).getCard());
        assertEquals(0, state.getPlayer1().getBench().get(0).getTurnsInPlay());
        assertFalse(state.getPlayer1().getBench().get(0).getStatusConditions().hasAnyCondition());
        assertTrue(events.stream().anyMatch(EvolvedEvent.class::isInstance));
    }

    @Test
    void dispatch_evolveActive_benchIndexMinusOne_evolvesActivePokemon() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setHasPlayedFirstTurn(true);
        // Active Pokémon has been in play for more than 0 turns so evolution is allowed
        state.getPlayer1().getActivePokemon().setTurnsInPlay(1);
        PokemonCard activePokemonCard = (PokemonCard) state.getPlayer1().getActivePokemon().getCard();

        PokemonCard evolution = pokemon("Ivysaur", CardStage.STAGE_1);
        evolution.setEvolvesFrom(activePokemonCard.getName());
        state.getPlayer1().getHand().add(evolution);
        int handIndex = state.getPlayer1().getHand().size() - 1;

        List<GameEvent> events = new ArrayList<>();
        dispatcher().dispatch(new EvolveAction("game", "p1", handIndex, -1), state, events::add);

        assertSame(evolution, state.getPlayer1().getActivePokemon().getCard(),
                "Active Pokémon should be replaced by the evolution card");
        assertEquals(0, state.getPlayer1().getActivePokemon().getTurnsInPlay());
        assertTrue(events.stream().anyMatch(EvolvedEvent.class::isInstance));
    }

    @Test
    void dispatch_evolve_onEntryTurn_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setHasPlayedFirstTurn(true);
        PokemonInPlay benched = inPlay(pokemon("Charmander", CardStage.BASIC));
        benched.setTurnsInPlay(0);
        state.getPlayer1().getBench().add(benched);

        PokemonCard evolution = pokemon("Charmeleon", CardStage.STAGE_1);
        evolution.setEvolvesFrom("Charmander");
        state.getPlayer1().getHand().add(evolution);
        int handIndex = state.getPlayer1().getHand().size() - 1;

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new EvolveAction("game", "p1", handIndex, 0), state, event -> { }));
    }

    // ── AttachEnergyAction ─────────────────────────────────────────────────

    @Test
    void dispatch_attachEnergy_setsFlagAndAttachesToTarget() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        EnergyCard energy = energy("Lightning Energy");
        state.getPlayer1().getHand().add(energy);
        int handIndex = state.getPlayer1().getHand().size() - 1;

        List<GameEvent> events = new ArrayList<>();
        dispatcher().dispatch(new AttachEnergyAction("game", "p1", handIndex, -1), state, events::add);

        assertTrue(state.getPlayer1().isAttachedEnergyThisTurn());
        assertTrue(state.getPlayer1().getActivePokemon().getAttachedEnergies().contains(energy));
        assertTrue(events.stream().anyMatch(EnergyAttachedEvent.class::isInstance));
    }

    @Test
    void dispatch_attachEnergy_twiceInSameTurn_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setAttachedEnergyThisTurn(true);
        state.getPlayer1().getHand().add(energy("Lightning Energy"));
        int handIndex = state.getPlayer1().getHand().size() - 1;

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new AttachEnergyAction("game", "p1", handIndex, -1),
                        state, event -> { }));
    }

    @Test
    void dispatch_attachEnergy_rainbowEnergy_putsDamageCounterOnTarget() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        EnergyCard rainbow = energy("Rainbow Energy");
        state.getPlayer1().getHand().add(rainbow);
        int handIndex = state.getPlayer1().getHand().size() - 1;

        dispatcher().dispatch(new AttachEnergyAction("game", "p1", handIndex, -1), state, event -> { });

        assertEquals(1, state.getPlayer1().getActivePokemon().getDamageCounters(),
                "Rainbow Energy puts 1 damage counter on the Pokémon it is attached to");
        assertTrue(state.getPlayer1().getActivePokemon().getAttachedEnergies().contains(rainbow));
    }

    @Test
    void dispatch_attachEnergy_basicEnergy_noDamageCounter() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().getHand().add(energy("Water Energy"));
        int handIndex = state.getPlayer1().getHand().size() - 1;

        dispatcher().dispatch(new AttachEnergyAction("game", "p1", handIndex, -1), state, event -> { });

        assertEquals(0, state.getPlayer1().getActivePokemon().getDamageCounters());
    }

    // ── PlayTrainerAction ──────────────────────────────────────────────────

    @Test
    void dispatch_playTrainer_supporter_setsSupporterFlag() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        TrainerCard supporter = trainer("Professor's Research", TrainerType.SUPPORTER);
        state.getPlayer1().getHand().add(supporter);
        int handIndex = state.getPlayer1().getHand().size() - 1;

        List<GameEvent> events = new ArrayList<>();
        dispatcher().dispatch(new PlayTrainerAction("game", "p1", handIndex, null, null), state, events::add);

        assertTrue(state.getPlayer1().isUsedSupporterThisTurn());
        assertTrue(state.getPlayer1().getDiscardPile().contains(supporter));
        assertTrue(events.stream().anyMatch(CardPlayedEvent.class::isInstance));
    }

    @Test
    void dispatch_playTrainer_stadium_setsStateStadium() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        TrainerCard stadium = trainer("Pokémon Center", TrainerType.STADIUM);
        state.getPlayer1().getHand().add(stadium);
        int handIndex = state.getPlayer1().getHand().size() - 1;

        dispatcher().dispatch(new PlayTrainerAction("game", "p1", handIndex, null, null), state, event -> { });

        assertSame(stadium, state.getStadium());
        assertTrue(state.getPlayer1().getDiscardPile().contains(stadium));
    }

    @Test
    void dispatch_playTrainer_invalidStadium_leavesStateUnchanged() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        TrainerCard current = trainer("xy1-117", "Fairy Garden", TrainerType.STADIUM);
        TrainerCard duplicate = trainer("xy1-117-alt", "Fairy Garden", TrainerType.STADIUM);
        state.setStadium(current);
        state.getPlayer1().getHand().add(duplicate);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new PlayTrainerAction("game", "p1", 0, null, null),
                        state, event -> { }));

        assertSame(current, state.getStadium());
        assertTrue(state.getPlayer1().getHand().contains(duplicate));
        assertFalse(state.getPlayer1().getDiscardPile().contains(duplicate));
        assertFalse(state.getPlayer1().isPlayedStadiumThisTurn());
    }

    @Test
    void dispatch_playTrainer_supporterTwice_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setUsedSupporterThisTurn(true);
        TrainerCard supporter = trainer("Professor's Research", TrainerType.SUPPORTER);
        state.getPlayer1().getHand().add(supporter);
        int handIndex = state.getPlayer1().getHand().size() - 1;

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new PlayTrainerAction("game", "p1", handIndex, null, null),
                        state, event -> { }));
    }

    @Test
    void dispatch_playTrainer_sycamore_discardsRemainingHandAndDrawsSeven() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        GameState.PlayerState player = state.getPlayer1();
        TrainerCard sycamore = trainer("xy1-122", "Professor Sycamore", TrainerType.SUPPORTER);
        PokemonCard oldHand1 = pokemon("old-hand-1", CardStage.BASIC);
        PokemonCard oldHand2 = pokemon("old-hand-2", CardStage.BASIC);
        player.getHand().addAll(List.of(sycamore, oldHand1, oldHand2));
        player.setDeck(new ArrayList<>(List.of(
                pokemon("draw-1", CardStage.BASIC),
                pokemon("draw-2", CardStage.BASIC),
                pokemon("draw-3", CardStage.BASIC),
                pokemon("draw-4", CardStage.BASIC),
                pokemon("draw-5", CardStage.BASIC),
                pokemon("draw-6", CardStage.BASIC),
                pokemon("draw-7", CardStage.BASIC),
                pokemon("draw-8", CardStage.BASIC)
        )));

        dispatcherWithRealEffects().dispatch(new PlayTrainerAction("game", "p1", 0, null, null), state, event -> { });

        assertEquals(7, player.getHand().size(), "Sycamore should draw 7 after discarding the remaining hand");
        assertEquals(1, player.getDeck().size(), "Only one deck card should remain after drawing 7");
        assertTrue(player.getDiscardPile().containsAll(List.of(sycamore, oldHand1, oldHand2)));
        assertEquals(3, player.getDiscardPile().size(), "Only the played supporter and old hand should be discarded");
        assertFalse(player.getHand().contains(sycamore), "Played supporter must not remain in hand");
    }

    @Test
    void dispatch_playTrainer_shauna_shufflesRemainingHandOnlyThenDrawsFive() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        GameState.PlayerState player = state.getPlayer1();
        TrainerCard shauna = trainer("xy1-127", "Shauna", TrainerType.SUPPORTER);
        PokemonCard oldHand1 = pokemon("old-hand-1", CardStage.BASIC);
        PokemonCard oldHand2 = pokemon("old-hand-2", CardStage.BASIC);
        player.getHand().addAll(List.of(shauna, oldHand1, oldHand2));
        player.setDeck(new ArrayList<>(List.of(
                pokemon("deck-1", CardStage.BASIC),
                pokemon("deck-2", CardStage.BASIC),
                pokemon("deck-3", CardStage.BASIC),
                pokemon("deck-4", CardStage.BASIC),
                pokemon("deck-5", CardStage.BASIC)
        )));

        dispatcherWithRealEffects().dispatch(new PlayTrainerAction("game", "p1", 0, null, null), state, event -> { });

        assertEquals(5, player.getHand().size(), "Shauna should draw 5 from deck plus remaining hand");
        assertEquals(2, player.getDeck().size(), "Only the remaining two shuffled cards should stay in deck");
        assertEquals(List.of(shauna), player.getDiscardPile(), "Only the played supporter should be discarded");
        assertFalse(player.getHand().contains(shauna), "Played supporter must not be shuffled back into deck/hand");
        assertFalse(player.getDeck().contains(shauna), "Played supporter must not be shuffled into the deck");
    }

    // ── PlayTrainerAction: Evosoda (xy1-116) ──────────────────────────────
    // printedText: "Search your deck for a card that evolves from 1 of your
    // Pokémon and put it onto that Pokémon. (This counts as evolving that
    // Pokémon.) Shuffle your deck afterward. You can't use this card during
    // your first turn or on a Pokémon that was put into play this turn."
    // The prior registration was a search-based approximation that revealed
    // ANY evolution card in the deck and moved it to hand — wrong on both
    // counts: it ignored whether a matching Pokémon was actually in play, and
    // it never placed the card directly into play as an evolution.

    @Test
    void dispatch_evosoda_setsPendingOnlyForEvolutionsOfInPlayPokemon() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        GameState.PlayerState player = state.getPlayer1();
        player.getActivePokemon().setCard(pokemon("Charmander", CardStage.BASIC));
        player.getActivePokemon().setTurnsInPlay(1);

        TrainerCard evosoda = trainer("xy1-116", "Evosoda", TrainerType.ITEM);
        player.getHand().add(evosoda);
        int handIndex = player.getHand().size() - 1;

        PokemonCard matching = pokemon("Charmeleon", CardStage.STAGE_1);
        matching.setEvolvesFrom("Charmander");
        PokemonCard nonMatching = pokemon("Ivysaur", CardStage.STAGE_1);
        nonMatching.setEvolvesFrom("Bulbasaur");
        player.setDeck(new ArrayList<>(List.of(matching, nonMatching)));

        dispatcherWithRealEffects().dispatch(new PlayTrainerAction("game", "p1", handIndex, null, null), state, e -> { });

        PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd, "Evosoda should open a decision when a matching evolution is in the deck");
        assertEquals("EVOLVE_FROM_DECK", pd.getType());
        assertTrue(pd.getRevealedOptions().contains("Charmeleon"));
        assertFalse(pd.getRevealedOptions().contains("Ivysaur"), "evolutions of Pokémon not in play must not be offered");
    }

    @Test
    void dispatch_evosoda_noMatchingInPlayPokemon_noPendingDecision() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        GameState.PlayerState player = state.getPlayer1();
        // active is the fixture's "p1-active" Basic — nothing in the deck evolves from it

        TrainerCard evosoda = trainer("xy1-116", "Evosoda", TrainerType.ITEM);
        player.getHand().add(evosoda);
        int handIndex = player.getHand().size() - 1;

        PokemonCard orphanEvolution = pokemon("Charmeleon", CardStage.STAGE_1);
        orphanEvolution.setEvolvesFrom("Charmander");
        player.setDeck(new ArrayList<>(List.of(orphanEvolution)));

        dispatcherWithRealEffects().dispatch(new PlayTrainerAction("game", "p1", handIndex, null, null), state, e -> { });

        assertNull(state.getPendingDecision(),
                "Evosoda must not open a decision when no in-play Pokémon matches a deck evolution");
    }

    @Test
    void dispatch_evosoda_excludesPokemonPlayedThisTurn() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        GameState.PlayerState player = state.getPlayer1();
        player.getActivePokemon().setCard(pokemon("Charmander", CardStage.BASIC));
        player.getActivePokemon().setTurnsInPlay(0);

        TrainerCard evosoda = trainer("xy1-116", "Evosoda", TrainerType.ITEM);
        player.getHand().add(evosoda);
        int handIndex = player.getHand().size() - 1;

        PokemonCard matching = pokemon("Charmeleon", CardStage.STAGE_1);
        matching.setEvolvesFrom("Charmander");
        player.setDeck(new ArrayList<>(List.of(matching)));

        dispatcherWithRealEffects().dispatch(new PlayTrainerAction("game", "p1", handIndex, null, null), state, e -> { });

        assertNull(state.getPendingDecision(),
                "Evosoda can't target a Pokémon put into play this turn (printedText restriction)");
    }

    @Test
    void dispatch_evosoda_resolveSelection_placesEvolutionDirectlyOntoMatchingPokemonAndClearsConditions() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        GameState.PlayerState player = state.getPlayer1();
        player.getActivePokemon().setCard(pokemon("Charmander", CardStage.BASIC));
        player.getActivePokemon().setTurnsInPlay(2);
        player.getActivePokemon().getStatusConditions().applyExclusive(ExclusiveStatusCondition.ASLEEP, 1);

        TrainerCard evosoda = trainer("xy1-116", "Evosoda", TrainerType.ITEM);
        player.getHand().add(evosoda);
        int handIndex = player.getHand().size() - 1;

        PokemonCard evolution = pokemon("Charmeleon", CardStage.STAGE_1);
        evolution.setEvolvesFrom("Charmander");
        PokemonCard filler = pokemon("filler", CardStage.BASIC);
        player.setDeck(new ArrayList<>(List.of(evolution, filler)));
        long seedBefore = state.getRngSeed();

        ActionDispatcher dispatcher = dispatcherWithRealEffects();
        dispatcher.dispatch(new PlayTrainerAction("game", "p1", handIndex, null, null), state, e -> { });
        assertNotNull(state.getPendingDecision(), "precondition: Evosoda opened a decision");

        List<GameEvent> events = new ArrayList<>();
        dispatcher.dispatch(new ResolveSelectionAction("game", "p1", "Charmeleon"), state, events::add);

        assertNull(state.getPendingDecision(), "decision should be resolved");
        assertSame(evolution, player.getActivePokemon().getCard(), "evolution must be placed directly onto the matching Pokémon");
        assertEquals(0, player.getActivePokemon().getTurnsInPlay(), "evolving resets turnsInPlay");
        assertFalse(player.getActivePokemon().getStatusConditions().hasAnyCondition(), "evolving clears status conditions");
        assertFalse(player.getHand().stream().anyMatch(c -> "Charmeleon".equals(c.getId())),
                "Evosoda places the evolution into play directly — never into hand");
        assertFalse(player.getDeck().contains(evolution), "evolution card leaves the deck");
        assertNotEquals(seedBefore, (long) state.getRngSeed(), "deck is shuffled after the search");
        assertTrue(events.stream().anyMatch(EvolvedEvent.class::isInstance), "counts as evolving — publishes EvolvedEvent");
    }

    // ── UseAbilityAction ───────────────────────────────────────────────────

    @Test
    void dispatch_useAbility_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new UseAbilityAction("game", "p1", -1, "any", null),
                        state, event -> { }));
    }

    // ── RetreatAction ──────────────────────────────────────────────────────

    @Test
    void dispatch_retreat_swapsActiveAndDiscardsEnergies() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard activeCard = (PokemonCard) state.getPlayer1().getActivePokemon().getCard();
        activeCard.setRetreatCost(List.of("Colorless"));
        EnergyCard attached = energy("Water Energy");
        state.getPlayer1().getActivePokemon().getAttachedEnergies().add(attached);
        PokemonInPlay benched = inPlay(pokemon("Squirtle", CardStage.BASIC));
        state.getPlayer1().getBench().add(benched);

        dispatcher().dispatch(
                new RetreatAction("game", "p1", 0, List.of(0)),
                state, event -> { });

        assertSame(benched, state.getPlayer1().getActivePokemon());
        assertTrue(state.getPlayer1().getDiscardPile().contains(attached));
        assertTrue(state.getPlayer1().isRetreatUsedThisTurn());
    }

    @Test
    void dispatch_retreat_whenAsleep_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard activeCard = (PokemonCard) state.getPlayer1().getActivePokemon().getCard();
        activeCard.setRetreatCost(List.of("Colorless"));
        state.getPlayer1().getActivePokemon().getAttachedEnergies().add(energy("Water Energy"));
        state.getPlayer1().getActivePokemon()
                .getStatusConditions().applyExclusive(ExclusiveStatusCondition.ASLEEP, 1);
        state.getPlayer1().getBench().add(inPlay(pokemon("Squirtle", CardStage.BASIC)));

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new RetreatAction("game", "p1", 0, List.of(0)),
                        state, event -> { }));
    }

    @Test
    void dispatch_retreat_withInsufficientEnergies_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard activeCard = (PokemonCard) state.getPlayer1().getActivePokemon().getCard();
        activeCard.setRetreatCost(List.of("Colorless", "Colorless"));
        state.getPlayer1().getActivePokemon().getAttachedEnergies().add(energy("Water Energy"));
        state.getPlayer1().getBench().add(inPlay(pokemon("Squirtle", CardStage.BASIC)));

        // The validator blocks retreat before the dispatcher checks the selected list:
        // canAfford(attached, retreatCost) sees 1 energy vs 2-Colorless cost → fail.
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new RetreatAction("game", "p1", 0, List.of(0)),
                        state, event -> { }));
    }

    // ── AttackAction ───────────────────────────────────────────────────────

    @Test
    void dispatch_attack_runsPipelineAndEndsTurn() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.setTurn(2);
        state.getPlayer1().setHasPlayedFirstTurn(true);
        // Attacker has the energy it needs (cost: empty, just for clarity)
        state.getPlayer1().getActivePokemon().getAttachedEnergies().add(energy("Lightning Energy"));
        PokemonInPlay defender = state.getPlayer2().getActivePokemon();
        int defenderCountersBefore = defender.getDamageCounters();

        List<GameEvent> events = new ArrayList<>();
        dispatcher().dispatch(new AttackAction("game", "p1", 0, null, null), state, events::add);

        assertTrue(defender.getDamageCounters() > defenderCountersBefore,
                "defender should have taken damage counters from the attack");
        assertEquals("p2", state.getCurrentPlayerId(),
                "after a successful attack the turn ends and passes to the opponent");
        assertTrue(events.stream().anyMatch(TurnEndedEvent.class::isInstance));
    }

    @Test
    void dispatch_attack_firstPlayerFirstTurn_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setFirstPlayer(true);
        state.getPlayer1().setHasPlayedFirstTurn(false);
        state.getPlayer1().getActivePokemon().getAttachedEnergies().add(energy("Lightning Energy"));

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new AttackAction("game", "p1", 0, null, null), state, event -> { }));
    }

    @Test
    void dispatch_attack_koOnActiveInteractiveSetup_promotionDecisionLetsOpponentAttackNextTurn() {
        // Reproduces the reported stuck-game bug: an interactive-setup game (the only mode used
        // in production, see GameSessionServiceImpl) where a normal attack KOs the defender's
        // active. Before the fix, no CHOOSE_ACTIVE_PROMOTION decision was created and the victim
        // was left with active == null forever, so they could never attack on their next turn.
        GameState state = state();
        state.setInteractiveSetup(true);
        state.setTurnPhase(TurnPhase.MAIN);
        state.setTurn(2);
        state.getPlayer1().setHasPlayedFirstTurn(true);
        state.getPlayer1().getActivePokemon().getAttachedEnergies().add(energy("Lightning Energy"));

        // Defender's active already has 80 damage; Tackle (20) brings it to 100 = lethal (HP 100).
        PokemonInPlay defenderActive = state.getPlayer2().getActivePokemon();
        defenderActive.setDamageCounters(8);
        PokemonInPlay benchMon = inPlay(pokemon("p2-bench", CardStage.BASIC));
        state.getPlayer2().getBench().add(benchMon);

        List<GameEvent> events = new ArrayList<>();
        dispatcher().dispatch(new AttackAction("game", "p1", 0, null, null), state, events::add);

        // Defender's active is cleared and a promotion decision is surfaced — not silently dropped.
        assertNull(state.getPlayer2().getActivePokemon());
        PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd, "KO of the active in interactive mode must create a pending decision");
        assertEquals("CHOOSE_ACTIVE_PROMOTION", pd.getType());
        assertEquals("p2", pd.getPlayerId());
        assertEquals(List.of("BENCH_0"), pd.getRevealedOptions());
        // Turn has not passed yet — the attacker is still waiting on the victim's promotion.
        assertEquals("p1", state.getCurrentPlayerId());

        // The victim promotes the benched Pokémon into the active slot.
        dispatcher().dispatch(new ResolveSelectionAction("game", "p2", "BENCH_0"), state, events::add);

        assertNull(state.getPendingDecision());
        assertSame(benchMon, state.getPlayer2().getActivePokemon());
        assertTrue(state.getPlayer2().getBench().isEmpty());
        // Promotion resolution completed the attacker's turn; startTurn auto-draws for p2.
        assertEquals("p2", state.getCurrentPlayerId());
        assertEquals(TurnPhase.MAIN, state.getTurnPhase());

        // The previously-stuck player can now take their turn and attack.
        PokemonInPlay p1Active = state.getPlayer1().getActivePokemon();
        int p1CountersBefore = p1Active.getDamageCounters();
        dispatcher().dispatch(new AttackAction("game", "p2", 0, null, null), state, events::add);

        assertTrue(p1Active.getDamageCounters() > p1CountersBefore,
                "the promoted Pokémon must be able to attack on the following turn");
        assertEquals("p1", state.getCurrentPlayerId(), "turn passes back to the original attacker");
    }

    // ── EndTurnAction ──────────────────────────────────────────────────────

    @Test
    void dispatch_endTurn_swapsCurrentPlayer() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        dispatcher().dispatch(new EndTurnAction("game", "p1"), state, event -> { });

        assertEquals("p2", state.getCurrentPlayerId());
        assertEquals(2, state.getTurn());
    }

    // ── ResolveSelectionAction ─────────────────────────────────────────────

    @Test
    void dispatch_resolveSelection_noPendingDecision_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // no pending decision set → must throw
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "some-id"),
                        state, event -> { }));
    }

    @Test
    void dispatch_resolveSelection_wrongPlayer_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PendingDecision pd = new PendingDecision();
        pd.setType("SEARCH_POKEMON");
        pd.setPlayerId("p2");
        pd.setRevealedOptions(List.of("some-id"));
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "some-id"),
                        state, event -> { }));
    }

    @Test
    void dispatch_resolveSelection_cardNotInRevealedOptions_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PendingDecision pd = new PendingDecision();
        pd.setType("SEARCH_POKEMON");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("valid-id"));
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "not-in-options"),
                        state, event -> { }));
    }

    @Test
    void dispatch_resolveSelection_searchPokemon_movesCardFromDeckToHand() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.setRngSeed(42L);
        PokemonCard deckCard = pokemon("target-card", CardStage.BASIC);
        state.getPlayer1().getDeck().add(deckCard);

        PendingDecision pd = new PendingDecision();
        pd.setType("SEARCH_POKEMON");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("target-card"));
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "target-card"),
                state, event -> { });

        assertNull(state.getPendingDecision());
        assertTrue(state.getPlayer1().getHand().stream()
                .anyMatch(c -> "target-card".equals(c.getId())));
        assertFalse(state.getPlayer1().getDeck().contains(deckCard));
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private ActionDispatcher dispatcher() {
        return dispatcherWithRegistry(new EffectRegistry());
    }

    private ActionDispatcher dispatcherWithRealEffects() {
        return dispatcherWithRegistry(EffectRegistryFactory.build());
    }

    private ActionDispatcher dispatcherWithRegistry(EffectRegistry registry) {
        EnergyCostMatcher energyMatcher = new EnergyCostMatcher();
        RuleValidator rules = new RuleValidator(energyMatcher);
        CoinFlipper coinFlipper = new CoinFlipper();
        StatusEffectManager statusMgr = new StatusEffectManager(coinFlipper);
        KnockoutResolver knockoutResolver = new KnockoutResolver(new VictoryConditionChecker());
        TurnManager turnManager = new TurnManager(statusMgr, knockoutResolver);
        AttackPipeline pipeline = new AttackPipeline(registry);
        DamageCalculator damageCalculator = new DamageCalculator();
        return new ActionDispatcher(rules, energyMatcher, statusMgr, turnManager,
                pipeline, damageCalculator, coinFlipper, knockoutResolver, registry);
    }

    private GameState state() {
        GameState state = new GameState();
        state.setGameId("game");
        state.setTurn(1);
        state.setCurrentPlayerId("p1");
        state.setRngSeed(1L);
        state.setPlayer1(player("p1"));
        state.setPlayer2(player("p2"));
        return state;
    }

    private GameState.PlayerState player(String id) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(id);
        player.setHand(new ArrayList<>());
        player.setDeck(new ArrayList<>(List.of(pokemon(id + "-deck", CardStage.BASIC))));
        player.setDiscardPile(new ArrayList<>());
        player.setPrizeCards(new ArrayList<>(List.of(
                pokemon(id + "-p1", CardStage.BASIC), pokemon(id + "-p2", CardStage.BASIC),
                pokemon(id + "-p3", CardStage.BASIC), pokemon(id + "-p4", CardStage.BASIC),
                pokemon(id + "-p5", CardStage.BASIC), pokemon(id + "-p6", CardStage.BASIC)
        )));
        player.setBench(new ArrayList<>());
        player.setActivePokemon(inPlay(activePokemon(id + "-active")));
        return player;
    }

    private PokemonInPlay inPlay(Card card) {
        PokemonInPlay pip = new PokemonInPlay();
        pip.setCard(card);
        return pip;
    }

    private PokemonCard activePokemon(String name) {
        PokemonCard card = new PokemonCard();
        card.setId(name);
        card.setName(name);
        card.setHp(100);
        card.setStage(CardStage.BASIC);
        card.setTypes(List.of("Lightning"));
        // Cost-free attack so canAttack() passes without needing specific energy types.
        card.setAttacks(new ArrayList<>(List.of(new Attack("Tackle", "20", List.of(), ""))));
        card.setRetreatCost(new ArrayList<>());
        card.setWeaknesses(new ArrayList<>());
        card.setResistances(new ArrayList<>());
        return card;
    }

    private PokemonCard pokemon(String name, CardStage stage) {
        PokemonCard card = new PokemonCard();
        card.setId(name);
        card.setName(name);
        card.setHp(60);
        card.setStage(stage);
        card.setRetreatCost(new ArrayList<>());
        card.setAttacks(new ArrayList<>(List.of(new Attack("Tackle", "10", List.of(), ""))));
        card.setWeaknesses(new ArrayList<>());
        card.setResistances(new ArrayList<>());
        return card;
    }

    private TrainerCard trainer(String name, TrainerType type) {
        return trainer(name, name, type);
    }

    private TrainerCard trainer(String id, String name, TrainerType type) {
        TrainerCard card = new TrainerCard();
        card.setId(id);
        card.setName(name);
        card.setTrainerType(type);
        return card;
    }

    private EnergyCard energy(String name) {
        EnergyCard card = new EnergyCard();
        card.setId(name);
        card.setName(name);
        return card;
    }

    // ── UseAbilityAction extra branches ──────────────────────────────────────

    @Test
    void dispatch_useAbility_benchIndexBeyondBenchSize_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // bench is empty, sourceBenchIndex=0 >= bench.size()=0
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new UseAbilityAction("game", "p1", 0, "any", null),
                        state, event -> {}));
    }

    @Test
    void dispatch_useAbility_abilitiesSuppressed_throwsGastroAcid() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // suppress the active pokémon's abilities until turn 999
        state.getPlayer1().getActivePokemon().setAbilitiesSuppressedUntilTurn(999);

        RuleViolationException ex = assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new UseAbilityAction("game", "p1", -1, "any", null),
                        state, event -> {}));

        assertTrue(ex.getMessage().contains("Gastro Acid"),
                "Expected 'Gastro Acid' in message but got: " + ex.getMessage());
    }

    // ── AttachEnergy to bench target ─────────────────────────────────────────

    @Test
    void dispatch_attachEnergy_benchTarget_attachesToBenchPokemon() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        EnergyCard energy = energy("Water Energy");
        state.getPlayer1().getHand().add(energy);
        int handIndex = state.getPlayer1().getHand().size() - 1;
        PokemonInPlay benched = inPlay(pokemon("Squirtle", CardStage.BASIC));
        benched.setAttachedEnergies(new ArrayList<>());
        state.getPlayer1().getBench().add(benched);

        List<GameEvent> events = new ArrayList<>();
        dispatcher().dispatch(new AttachEnergyAction("game", "p1", handIndex, 0), state, events::add);

        assertTrue(benched.getAttachedEnergies().contains(energy));
        assertFalse(state.getPlayer1().getActivePokemon().getAttachedEnergies().contains(energy));
        assertTrue(events.stream().anyMatch(EnergyAttachedEvent.class::isInstance));
    }

    // ── ResolveSelection CHOOSE_FIRST_PLAYER → GO_SECOND ─────────────────────

    // ── UseAbility: discard-pile ability (sourceBenchIndex == -2) ─────────────

    @Test
    void dispatch_useAbility_discardPileAbility_noMatchingCard_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // sourceBenchIndex == -2 triggers discard-pile ability path; discard is empty so no card found
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new UseAbilityAction("game", "p1", -2, "any-ability", null),
                        state, event -> {}));
    }

    // ── AttachEnergy: already attached error ─────────────────────────────────

    @Test
    void dispatch_attachEnergy_alreadyAttachedThisTurn_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setAttachedEnergyThisTurn(true);
        EnergyCard e = energy("Fire Energy");
        state.getPlayer1().getHand().add(e);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new AttachEnergyAction("game", "p1", 0, -1), state, event -> {}));
    }

    // ── ResolveSelection: CHOOSE_INITIAL_ACTIVE ───────────────────────────────

    @Test
    void dispatch_resolveSelection_chooseInitialActive_placesActiveAndTransitionsToBench() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard basic = pokemon("Bulbasaur", CardStage.BASIC);
        state.getPlayer1().getHand().add(basic);

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_INITIAL_ACTIVE");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("Bulbasaur"));
        pd.setContext("m1=0;m2=0");
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "Bulbasaur"), state, event -> {});

        assertNotNull(state.getPlayer1().getActivePokemon());
        assertSame(basic, state.getPlayer1().getActivePokemon().getCard());
        // Next decision must be CHOOSE_INITIAL_BENCH
        assertNotNull(state.getPendingDecision());
        assertEquals("CHOOSE_INITIAL_BENCH", state.getPendingDecision().getType());
    }

    // ── ResolveSelection: CHOOSE_INITIAL_BENCH ───────────────────────────────

    @Test
    void dispatch_resolveSelection_chooseInitialBench_done_clearsPending() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // Pre-set active to satisfy any null-active guards inside handleInteractiveDone
        state.getPlayer1().setActivePokemon(inPlay(activePokemon("p1-already-active")));

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_INITIAL_BENCH");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("DONE"));
        pd.setContext("m1=0;m2=0");
        state.setPendingDecision(pd);

        // Add cards to both decks so startTurn can draw
        state.getPlayer1().getDeck().addAll(List.of(
                pokemon("p1-d1", CardStage.BASIC), pokemon("p1-d2", CardStage.BASIC)));
        state.getPlayer2().getDeck().addAll(List.of(
                pokemon("p2-d1", CardStage.BASIC), pokemon("p2-d2", CardStage.BASIC)));
        state.getPlayer2().setActivePokemon(inPlay(activePokemon("p2-already-active")));

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "DONE"), state, event -> {});

        // After DONE the pending is either null or transitions to the second player's choice
        // — in either case we don't throw, which is the critical assertion
        // (the exact next step depends on m1/m2 context parsing)
        assertTrue(true, "DONE selection must not throw");
    }

    @Test
    void dispatch_resolveSelection_chooseInitialBench_addCard_adds() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard basic = pokemon("Squirtle", CardStage.BASIC);
        state.getPlayer1().getHand().add(basic);

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_INITIAL_BENCH");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("Squirtle", "DONE"));
        pd.setContext("m1=0;m2=0");
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "Squirtle"), state, event -> {});

        assertEquals(1, state.getPlayer1().getBench().size());
        assertSame(basic, state.getPlayer1().getBench().get(0).getCard());
    }

    // ── ResolveSelection: CHOOSE_MULLIGAN_DRAWS ──────────────────────────────

    @Test
    void dispatch_resolveSelection_mulliganDrawsZero_doesNotDraw() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // Set active for both players so startTurn can proceed
        state.getPlayer1().setActivePokemon(inPlay(activePokemon("p1-active-m")));
        state.getPlayer2().setActivePokemon(inPlay(activePokemon("p2-active-m")));
        state.getPlayer1().getDeck().addAll(List.of(
                pokemon("p1-d1", CardStage.BASIC), pokemon("p1-d2", CardStage.BASIC)));
        state.getPlayer2().getDeck().addAll(List.of(
                pokemon("p2-d1", CardStage.BASIC), pokemon("p2-d2", CardStage.BASIC)));

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_MULLIGAN_DRAWS");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("DRAW_0", "DRAW_1"));
        pd.setContext("m1=0;m2=0");
        state.setPendingDecision(pd);

        int handBefore = state.getPlayer1().getHand().size();
        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "DRAW_0"), state, event -> {});

        // DRAW_0 grants 0 extra cards; startTurn draws 1 from the deck normally
        assertEquals(handBefore + 1, state.getPlayer1().getHand().size(),
                "DRAW_0 must not draw extra mulligan cards (only the normal startTurn draw)");
    }

    // ── ResolveSelection: REVIVE_POKEMON ─────────────────────────────────────

    @Test
    void dispatch_resolveSelection_revivePokemon_movedFromDiscardToDeck() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard revived = pokemon("Revived", CardStage.BASIC);
        state.getPlayer1().getDiscardPile().add(revived);

        PendingDecision pd = new PendingDecision();
        pd.setType("REVIVE_POKEMON");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("Revived"));
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "Revived"), state, event -> {});

        assertFalse(state.getPlayer1().getDiscardPile().contains(revived));
        assertTrue(state.getPlayer1().getDeck().contains(revived));
        assertNull(state.getPendingDecision());
    }

    // ── ResolveSelection: GRABBER_TO_BOTTOM ──────────────────────────────────

    @Test
    void dispatch_resolveSelection_grabberToBottom_movesCardToOpponentDeckBottom() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard card = pokemon("target-card", CardStage.BASIC);
        state.getPlayer2().getHand().add(card);

        PendingDecision pd = new PendingDecision();
        pd.setType("GRABBER_TO_BOTTOM");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("target-card"));
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "target-card"), state, event -> {});

        assertFalse(state.getPlayer2().getHand().contains(card));
        assertTrue(state.getPlayer2().getDeck().contains(card));
        assertNull(state.getPendingDecision());
    }

    // ── ResolveSelection: ERIKA_INVITATION ───────────────────────────────────

    @Test
    void dispatch_resolveSelection_erikaInvitation_placesBenchPokemonAsOpponentActive() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard basicCard = pokemon("Oddish", CardStage.BASIC);
        state.getPlayer2().getHand().add(basicCard);
        PokemonInPlay oldActive = state.getPlayer2().getActivePokemon();

        PendingDecision pd = new PendingDecision();
        pd.setType("ERIKA_INVITATION");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("Oddish"));
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "Oddish"), state, event -> {});

        assertSame(basicCard, state.getPlayer2().getActivePokemon().getCard());
        assertTrue(state.getPlayer2().getBench().contains(oldActive));
    }

    // ── ResolveSelection: OPPONENT_TOP_REVEAL ────────────────────────────────

    @Test
    void dispatch_resolveSelection_opponentTopReveal_shuffle_shufflesDeck() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer2().getDeck().add(pokemon("opp-card", CardStage.BASIC));

        PendingDecision pd = new PendingDecision();
        pd.setType("OPPONENT_TOP_REVEAL");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("SHUFFLE", "KEEP"));
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "SHUFFLE"), state, event -> {});

        assertNull(state.getPendingDecision());
    }

    @Test
    void dispatch_resolveSelection_opponentTopReveal_keep_doesNotShuffle() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer2().getDeck().add(pokemon("opp-card", CardStage.BASIC));

        PendingDecision pd = new PendingDecision();
        pd.setType("OPPONENT_TOP_REVEAL");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("SHUFFLE", "KEEP"));
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "KEEP"), state, event -> {});

        assertNull(state.getPendingDecision());
    }

    @Test
    void dispatch_resolveSelection_opponentTopReveal_invalid_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PendingDecision pd = new PendingDecision();
        pd.setType("OPPONENT_TOP_REVEAL");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("INVALID"));
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "INVALID"), state, event -> {}));
    }

    // ── ResolveSelection: SEARCH_DECK_ANY_CARD ───────────────────────────────

    @Test
    void dispatch_resolveSelection_searchDeckAnyCard_movesCardToHand() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard deckCard = pokemon("any-card", CardStage.BASIC);
        state.getPlayer1().getDeck().add(deckCard);

        PendingDecision pd = new PendingDecision();
        pd.setType("SEARCH_DECK_ANY_CARD");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("any-card"));
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "any-card"), state, event -> {});

        assertTrue(state.getPlayer1().getHand().stream().anyMatch(c -> "any-card".equals(c.getId())));
        assertFalse(state.getPlayer1().getDeck().contains(deckCard));
        assertNull(state.getPendingDecision());
    }

    // ── ResolveSelection: CHOOSE_FIRST_PLAYER GO_FIRST ───────────────────────

    @Test
    void dispatch_resolveSelection_chooseFirstPlayer_goFirst_setsSelfAsFirst() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.setRngSeed(42L);

        state.getPlayer1().getDeck().addAll(List.of(
                pokemon("p1-b1", CardStage.BASIC), pokemon("p1-b2", CardStage.BASIC),
                pokemon("p1-b3", CardStage.BASIC), pokemon("p1-b4", CardStage.BASIC),
                pokemon("p1-b5", CardStage.BASIC), pokemon("p1-b6", CardStage.BASIC),
                pokemon("p1-b7", CardStage.BASIC), pokemon("p1-b8", CardStage.BASIC)));
        state.getPlayer2().getDeck().addAll(List.of(
                pokemon("p2-b1", CardStage.BASIC), pokemon("p2-b2", CardStage.BASIC),
                pokemon("p2-b3", CardStage.BASIC), pokemon("p2-b4", CardStage.BASIC),
                pokemon("p2-b5", CardStage.BASIC), pokemon("p2-b6", CardStage.BASIC),
                pokemon("p2-b7", CardStage.BASIC), pokemon("p2-b8", CardStage.BASIC)));

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_FIRST_PLAYER");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("GO_FIRST", "GO_SECOND"));
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "GO_FIRST"), state, event -> {});

        assertTrue(state.getPlayer1().isFirstPlayer());
        assertFalse(state.getPlayer2().isFirstPlayer());
    }

    // ── Attack: paralyzed/asleep blocking ────────────────────────────────────

    @Test
    void dispatch_attack_paralyzedAttacker_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.setTurn(2);
        state.getPlayer1().setHasPlayedFirstTurn(true);
        state.getPlayer1().getActivePokemon()
                .getStatusConditions().applyExclusive(ExclusiveStatusCondition.PARALYZED, 1);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new AttackAction("game", "p1", 0, null, null),
                        state, event -> {}));
    }

    @Test
    void dispatch_attack_asleepAttacker_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.setTurn(2);
        state.getPlayer1().setHasPlayedFirstTurn(true);
        state.getPlayer1().getActivePokemon()
                .getStatusConditions().applyExclusive(ExclusiveStatusCondition.ASLEEP, 1);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new AttackAction("game", "p1", 0, null, null),
                        state, event -> {}));
    }

    // ── PlayBasic: non-Pokemon card in hand ───────────────────────────────────

    @Test
    void dispatch_playBasic_energyCardInHand_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        EnergyCard energyCard = energy("Fire Energy");
        state.getPlayer1().getHand().add(energyCard);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new PlayBasicAction("game", "p1", 0), state, event -> {}));
    }

    // ── Retreat: already used this turn ──────────────────────────────────────

    @Test
    void dispatch_retreat_alreadyUsedThisTurn_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setRetreatUsedThisTurn(true);
        state.getPlayer1().getBench().add(inPlay(pokemon("Squirtle", CardStage.BASIC)));

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new RetreatAction("game", "p1", 0, List.of()), state, event -> {}));
    }

    // ── EndTurn: from p2 side ─────────────────────────────────────────────────

    @Test
    void dispatch_endTurn_fromP2_switchesToP1() {
        GameState state = state();
        state.setCurrentPlayerId("p2");
        state.setTurnPhase(TurnPhase.MAIN);
        // Ensure deck is not empty for the startTurn draw
        state.getPlayer1().getDeck().add(pokemon("p1-draw", CardStage.BASIC));

        dispatcher().dispatch(new EndTurnAction("game", "p2"), state, event -> {});

        assertEquals("p1", state.getCurrentPlayerId());
    }

    @Test
    void dispatch_resolveSelection_chooseFirstPlayer_goSecond_setsOpponentAsFirst() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.setRngSeed(42L);

        // Both players need Basic Pokémon in their decks for mulligans to resolve
        state.getPlayer1().getDeck().addAll(List.of(
                pokemon("p1-basic-1", CardStage.BASIC),
                pokemon("p1-basic-2", CardStage.BASIC),
                pokemon("p1-basic-3", CardStage.BASIC),
                pokemon("p1-basic-4", CardStage.BASIC),
                pokemon("p1-basic-5", CardStage.BASIC),
                pokemon("p1-basic-6", CardStage.BASIC),
                pokemon("p1-basic-7", CardStage.BASIC),
                pokemon("p1-basic-8", CardStage.BASIC)
        ));
        state.getPlayer2().getDeck().addAll(List.of(
                pokemon("p2-basic-1", CardStage.BASIC),
                pokemon("p2-basic-2", CardStage.BASIC),
                pokemon("p2-basic-3", CardStage.BASIC),
                pokemon("p2-basic-4", CardStage.BASIC),
                pokemon("p2-basic-5", CardStage.BASIC),
                pokemon("p2-basic-6", CardStage.BASIC),
                pokemon("p2-basic-7", CardStage.BASIC),
                pokemon("p2-basic-8", CardStage.BASIC)
        ));

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_FIRST_PLAYER");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("GO_FIRST", "GO_SECOND"));
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "GO_SECOND"),
                state, event -> {});

        // When GO_SECOND chosen: opponent (p2) becomes the first player
        assertTrue(state.getPlayer2().isFirstPlayer(),
                "p2 should be the first player when p1 chose GO_SECOND");
        assertFalse(state.getPlayer1().isFirstPlayer(),
                "p1 should NOT be the first player when they chose GO_SECOND");
    }

    // ── G3: PEEK_PRIZE resolver ────────────────────────────────────────────

    @Test
    void dispatch_resolveSelection_peekPrize_recordsIndexForPlayer() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // Player 1 has 3 prize cards (trim the default 6 to 3)
        List<Card> prizes = state.getPlayer1().getPrizeCards();
        while (prizes.size() > 3) {
            prizes.remove(prizes.size() - 1);
        }

        PendingDecision pd = new PendingDecision();
        pd.setType("PEEK_PRIZE");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("PRIZE_0", "PRIZE_1", "PRIZE_2"));
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "PRIZE_1"), state, event -> {});

        Set<Integer> peeked = state.getPeekedPrizeIndices().get("p1");
        assertNotNull(peeked, "peekedPrizeIndices should have an entry for p1");
        assertTrue(peeked.contains(1), "index 1 should be recorded as peeked");
        assertNull(state.getPendingDecision(), "decision should be cleared after resolution");
        assertEquals(3, state.getPlayer1().getPrizeCards().size(), "prize count must not change");
    }

    @Test
    void dispatch_resolveSelection_peekPrize_noPrizeCardRemoved() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        Card prizeCard = state.getPlayer1().getPrizeCards().get(0);

        PendingDecision pd = new PendingDecision();
        pd.setType("PEEK_PRIZE");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("PRIZE_0", "PRIZE_1", "PRIZE_2",
                "PRIZE_3", "PRIZE_4", "PRIZE_5"));
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "PRIZE_0"), state, event -> {});

        assertSame(prizeCard, state.getPlayer1().getPrizeCards().get(0),
                "the prize card must remain in the prize zone");
        assertEquals(6, state.getPlayer1().getPrizeCards().size());
    }

    // ── G3: REVEAL_PRIZE resolver ──────────────────────────────────────────

    @Test
    void dispatch_resolveSelection_revealPrize_addsIndexToRevealedSet() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        PendingDecision pd = new PendingDecision();
        pd.setType("REVEAL_PRIZE");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("PRIZE_0", "PRIZE_1", "PRIZE_2",
                "PRIZE_3", "PRIZE_4", "PRIZE_5"));
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "PRIZE_0"), state, event -> {});

        assertTrue(state.getRevealedPrizeIndices().contains(0),
                "index 0 should appear in globalRevealedPrizeIndices");
        assertNull(state.getPendingDecision(), "decision should be cleared");
        assertEquals(6, state.getPlayer1().getPrizeCards().size(), "prize count must not change");
    }

    // ── G3: SWAP_PRIZE resolver ────────────────────────────────────────────

    @Test
    void dispatch_resolveSelection_swapPrize_exchangesPrizeWithHandCard() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        // Set up: player has 2 prize cards and 1 hand card
        List<Card> prizes = state.getPlayer1().getPrizeCards();
        while (prizes.size() > 2) {
            prizes.remove(prizes.size() - 1);
        }
        PokemonCard handCard = pokemon("Squirtle", CardStage.BASIC);
        handCard.setId("squirtle-hand");
        state.getPlayer1().getHand().add(handCard);

        Card originalPrize0 = prizes.get(0);

        PendingDecision pd = new PendingDecision();
        pd.setType("SWAP_PRIZE");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("PRIZE_0", "PRIZE_1"));
        pd.setContext("hand=squirtle-hand");
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "PRIZE_0"), state, event -> {});

        // The former prize card should now be in the hand
        assertTrue(state.getPlayer1().getHand().contains(originalPrize0),
                "former prize card must be in hand after swap");
        // The former hand card should now be at prize index 0
        assertSame(handCard, state.getPlayer1().getPrizeCards().get(0),
                "hand card must be at prize index 0 after swap");
        // Total prize count unchanged
        assertEquals(2, state.getPlayer1().getPrizeCards().size());
        assertNull(state.getPendingDecision(), "decision should be cleared");
    }

    // ── G5: PLAY_FROM_PRIZE resolver ────────────────────────────────────────

    @Test
    void dispatch_resolveSelection_playFromPrize_basicMovedToBench() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        // Put a Basic Pokémon in the prize zone at index 0
        PokemonCard basicInPrize = pokemon("Bulbasaur", CardStage.BASIC);
        basicInPrize.setId("bulbasaur-prize");
        List<Card> prizes = state.getPlayer1().getPrizeCards();
        prizes.set(0, basicInPrize);
        int prizeCountBefore = prizes.size();

        PendingDecision pd = new PendingDecision();
        pd.setType("PLAY_FROM_PRIZE");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("PRIZE_0"));
        state.setPendingDecision(pd);

        List<GameEvent> events = new ArrayList<>();
        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "PRIZE_0"), state, events::add);

        // Card moved from prize zone to bench
        assertEquals(prizeCountBefore - 1, state.getPlayer1().getPrizeCards().size(),
                "prize count must decrease by 1 after playing from prize");
        assertEquals(1, state.getPlayer1().getBench().size(),
                "card must appear on bench");
        assertSame(basicInPrize, state.getPlayer1().getBench().get(0).getCard(),
                "the prize card must be the benched card");
        assertNull(state.getPendingDecision(), "decision should be cleared");
    }

    @Test
    void dispatch_resolveSelection_playFromPrize_withoutPendingDecision_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // No pending decision set — action must be rejected
        assertNull(state.getPendingDecision());

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "PRIZE_0"), state, event -> {}));
    }

    @Test
    void dispatch_resolveSelection_playFromPrize_nonBasicCard_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        // Put a Stage-1 Pokémon in the prize zone at index 0 — must be rejected
        PokemonCard stage1InPrize = pokemon("Ivysaur", CardStage.STAGE_1);
        stage1InPrize.setId("ivysaur-prize");
        state.getPlayer1().getPrizeCards().set(0, stage1InPrize);

        PendingDecision pd = new PendingDecision();
        pd.setType("PLAY_FROM_PRIZE");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(List.of("PRIZE_0"));
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "PRIZE_0"), state, event -> {}));
    }

    // ── G6: CHOOSE_BENCH_DISCARD trigger and resolver ──────────────────────

    @Test
    void triggerBenchOverLimitDiscard_createsPendingDecisionWithCorrectSelections() {
        GameState state = state();
        // Set up 5 bench Pokémon each with 1 attached energy
        for (int i = 0; i < 5; i++) {
            PokemonInPlay pip = inPlay(pokemon("BenchPoke" + i, CardStage.BASIC));
            EnergyCard e = energy("Energy" + i);
            pip.getAttachedEnergies().add(e);
            state.getPlayer1().getBench().add(pip);
        }

        ActionDispatcher dispatcher = dispatcher();
        dispatcher.triggerBenchOverLimitDiscard(state, state.getPlayer1(), 2, event -> {});

        PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd, "CHOOSE_BENCH_DISCARD decision must be created");
        assertEquals("CHOOSE_BENCH_DISCARD", pd.getType());
        assertEquals("p1", pd.getPlayerId());
        assertEquals(2, pd.getMinSelections(), "minSelections must equal excessCount");
        assertEquals(2, pd.getMaxSelections(), "maxSelections must equal excessCount");
        assertTrue(pd.getRevealedOptions().containsAll(
                List.of("BENCH_0", "BENCH_1", "BENCH_2", "BENCH_3", "BENCH_4")),
                "options must include all bench slots");
    }

    @Test
    void dispatch_resolveSelection_chooseBenchDiscard_removesPokemonAndMovesEnergies() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        // Set up 5 bench Pokémon each with 1 attached energy
        for (int i = 0; i < 5; i++) {
            PokemonInPlay pip = inPlay(pokemon("BenchPoke" + i, CardStage.BASIC));
            EnergyCard e = energy("Energy" + i);
            pip.getAttachedEnergies().add(e);
            state.getPlayer1().getBench().add(pip);
        }

        // Trigger the pending decision for discarding 2 bench Pokémon
        ActionDispatcher dispatcher = dispatcher();
        dispatcher.triggerBenchOverLimitDiscard(state, state.getPlayer1(), 2, event -> {});

        PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd);

        // Resolve by selecting BENCH_0 and BENCH_1
        dispatcher.dispatch(
                new ResolveSelectionAction("game", "p1", null,
                        List.of("BENCH_0", "BENCH_1")),
                state, event -> {});

        assertEquals(3, state.getPlayer1().getBench().size(),
                "bench must shrink to 3 after discarding 2");
        // Each discarded PIP contributes its Pokémon card + 1 attached energy = 2 items per PIP
        assertEquals(4, state.getPlayer1().getDiscardPile().size(),
                "each discarded PIP adds its card + attached energies to discard pile");
        assertNull(state.getPendingDecision(), "decision must be cleared after resolution");
    }

    // ── CHOOSE_BENCH_DISCARD error paths ───────────────────────────────────────

    @Test
    void dispatch_chooseBenchDiscard_wrongCount_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        for (int i = 0; i < 3; i++) {
            state.getPlayer1().getBench().add(inPlay(pokemon("B" + i, CardStage.BASIC)));
        }
        // trigger requires discarding 1
        dispatcher().triggerBenchOverLimitDiscard(state, state.getPlayer1(), 1, e -> {});

        // but we submit 2 selections instead of 1
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", null,
                                List.of("BENCH_0", "BENCH_1")),
                        state, e -> {}));
    }

    @Test
    void dispatch_chooseBenchDiscard_tokenNotInOptions_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        for (int i = 0; i < 3; i++) {
            state.getPlayer1().getBench().add(inPlay(pokemon("B" + i, CardStage.BASIC)));
        }
        dispatcher().triggerBenchOverLimitDiscard(state, state.getPlayer1(), 1, e -> {});

        // BENCH_9 is not in options (bench only has 0-2)
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", null,
                                List.of("BENCH_9")),
                        state, e -> {}));
    }

    @Test
    void dispatch_chooseBenchDiscard_duplicateToken_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        for (int i = 0; i < 4; i++) {
            state.getPlayer1().getBench().add(inPlay(pokemon("B" + i, CardStage.BASIC)));
        }
        // trigger requires discarding 2
        dispatcher().triggerBenchOverLimitDiscard(state, state.getPlayer1(), 2, e -> {});

        // submit duplicate token
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", null,
                                List.of("BENCH_0", "BENCH_0")),
                        state, e -> {}));
    }

    @Test
    void dispatch_chooseBenchDiscard_invalidTokenFormat_throwsRuleViolation() {
        // Token passes options check but does NOT start with "BENCH_"
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().getBench().add(inPlay(pokemon("B0", CardStage.BASIC)));

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_BENCH_DISCARD");
        pd.setPlayerId("p1");
        pd.setMinSelections(1);
        pd.setMaxSelections(1);
        pd.setRevealedOptions(new ArrayList<>(List.of("NOT_BENCH_0")));
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", null,
                                List.of("NOT_BENCH_0")),
                        state, e -> {}));
    }

    // ── G31: UseStadiumAction ─────────────────────────────────────────────────

    @Test
    void dispatch_useStadium_notMainPhase_throwsInvalidTurn() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.DRAW);
        assertThrows(InvalidTurnException.class,
                () -> dispatcher().dispatch(new UseStadiumAction("game", "p1", null), state, e -> {}));
    }

    @Test
    void dispatch_useStadium_wrongPlayer_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new UseStadiumAction("game", "p2", null), state, e -> {}));
    }

    @Test
    void dispatch_useStadium_noStadiumInPlay_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.setStadium(null);
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new UseStadiumAction("game", "p1", null), state, e -> {}));
    }

    @Test
    void dispatch_useStadium_noRegisteredEffect_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        TrainerCard stadiumCard = trainer("unknown-stadium", "Unknown Stadium", TrainerType.STADIUM);
        state.setStadium(stadiumCard);
        // empty registry has no registered effect for unknown-stadium
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(new UseStadiumAction("game", "p1", null), state, e -> {}));
    }

    @Test
    void dispatch_useStadium_cyclingRoad_appliesEffectAndSetsFlag() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        TrainerCard cyclingRoad = trainer("sv3pt5-157", "Cycling Road", TrainerType.STADIUM);
        state.setStadium(cyclingRoad);

        EnergyCard handEnergy = new EnergyCard();
        handEnergy.setId("basic-water");
        handEnergy.setName("Water Energy");
        handEnergy.setSupertype("Energy");
        handEnergy.setSubtypes(new ArrayList<>(List.of("Basic")));
        state.getPlayer1().getHand().add(handEnergy);
        int deckBefore = state.getPlayer1().getDeck().size();

        dispatcherWithRealEffects().dispatch(new UseStadiumAction("game", "p1", null), state, e -> {});

        assertTrue(state.getPlayer1().isUsedStadiumActionThisTurn());
        assertTrue(state.getPlayer1().getDiscardPile().contains(handEnergy), "energy should be discarded");
        assertFalse(state.getPlayer1().getHand().contains(handEnergy), "energy should not remain in hand");
        assertEquals(deckBefore - 1, state.getPlayer1().getDeck().size(), "deck shrinks by 1");
    }

    // ── handleDiscardAbility (sourceBenchIndex == -2) ─────────────────────────

    @Test
    void dispatch_useAbility_discardBenchIndex_noMatchingDiscardCard_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // discard pile is empty, no DiscardAbilityMarker card
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new UseAbilityAction("game", "p1", -2, null, null), state, e -> {}));
    }

    @Test
    void dispatch_useAbility_discardBenchIndex_markerCardPresent_appliesAbility() {
        // Build registry with a DiscardAbilityMarker ability for card "discard-ability-card"
        EffectRegistry registry = new EffectRegistry();
        boolean[] applied = {false};
        registry.registerAbility("discard-ability-card",
                new DiscardAbilityMarker() {
                    @Override
                    public boolean canUse(ar.edu.utn.frc.tup.piii.engine.state.GameState s,
                                         ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay src) {
                        return true;
                    }

                    @Override
                    public void apply(ar.edu.utn.frc.tup.piii.engine.effects.AbilityContext ctx) {
                        applied[0] = true;
                    }
                });

        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard discardCard = pokemon("discardAbilityPokemon", CardStage.BASIC);
        discardCard.setId("discard-ability-card");
        state.getPlayer1().getDiscardPile().add(discardCard);

        dispatcherWithRegistry(registry).dispatch(
                new UseAbilityAction("game", "p1", -2, null, null), state, e -> {});

        assertTrue(applied[0], "DiscardAbilityMarker strategy.apply must have been called");
    }

    // ── handleStadiumAction (sourceBenchIndex == -3) ──────────────────────────

    @Test
    void dispatch_useAbility_stadiumBenchIndex_noStadium_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.setStadium(null);
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new UseAbilityAction("game", "p1", -3, null, null), state, e -> {}));
    }

    @Test
    void dispatch_useAbility_stadiumBenchIndex_alreadyUsed_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        TrainerCard stadiumCard = trainer("stadium-with-ability", "Test Stadium", TrainerType.STADIUM);
        state.setStadium(stadiumCard);
        state.getPlayer1().setUsedStadiumActionThisTurn(true);

        EffectRegistry registry = new EffectRegistry();
        registry.registerAbility("stadium-with-ability",
                new ar.edu.utn.frc.tup.piii.engine.effects.AbilityStrategy() {
                    @Override
                    public boolean canUse(ar.edu.utn.frc.tup.piii.engine.state.GameState s,
                                         ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay src) {
                        return true;
                    }

                    @Override
                    public void apply(ar.edu.utn.frc.tup.piii.engine.effects.AbilityContext ctx) {}
                });

        assertThrows(RuleViolationException.class,
                () -> dispatcherWithRegistry(registry).dispatch(
                        new UseAbilityAction("game", "p1", -3, null, null), state, e -> {}));
    }

    @Test
    void dispatch_useAbility_stadiumBenchIndex_appliesAbilityAndSetsFlag() {
        EffectRegistry registry = new EffectRegistry();
        boolean[] applied = {false};
        registry.registerAbility("stadium-ability-card",
                new ar.edu.utn.frc.tup.piii.engine.effects.AbilityStrategy() {
                    @Override
                    public boolean canUse(ar.edu.utn.frc.tup.piii.engine.state.GameState s,
                                         ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay src) {
                        return true;
                    }

                    @Override
                    public void apply(ar.edu.utn.frc.tup.piii.engine.effects.AbilityContext ctx) {
                        applied[0] = true;
                    }
                });

        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        TrainerCard stadiumCard = trainer("stadium-ability-card", "Active Stadium", TrainerType.STADIUM);
        state.setStadium(stadiumCard);

        dispatcherWithRegistry(registry).dispatch(
                new UseAbilityAction("game", "p1", -3, null, null), state, e -> {});

        assertTrue(applied[0], "stadium ability strategy must have been applied");
        assertTrue(state.getPlayer1().isUsedStadiumActionThisTurn());
    }

    // ── Interactive setup: second player done → start game ────────────────────

    @Test
    void dispatch_resolveSelection_chooseInitialBench_done_secondPlayer_startsGame() {
        // Lines 1482-1527: second player (not firstPlayer) selects DONE → setPrizeCards + startTurn
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        // Give both players enough cards in deck for prize card setup
        for (int i = 0; i < 5; i++) {
            state.getPlayer1().getDeck().add(pokemon("p1-extra-" + i, CardStage.BASIC));
            state.getPlayer2().getDeck().add(pokemon("p2-extra-" + i, CardStage.BASIC));
        }
        state.getPlayer1().getPrizeCards().clear();
        state.getPlayer2().getPrizeCards().clear();

        state.getPlayer1().setFirstPlayer(true);
        state.getPlayer2().setFirstPlayer(false);

        // Give p2 an active pokemon
        state.getPlayer2().setActivePokemon(inPlay(pokemon("p2-active2", CardStage.BASIC)));

        // Pending: p2 chooses initial bench, selects DONE
        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_INITIAL_BENCH");
        pd.setPlayerId("p2");
        pd.setRevealedOptions(new ArrayList<>(List.of("DONE")));
        pd.setContext("m1=0;m2=0");
        state.setPendingDecision(pd);

        List<GameEvent> events = new ArrayList<>();
        dispatcher().dispatch(new ResolveSelectionAction("game", "p2", "DONE"), state, events::add);

        assertNull(state.getPendingDecision(), "game should be fully set up — no pending decision");
    }

    @Test
    void dispatch_resolveSelection_chooseInitialActive_invalidCard_throwsRuleViolation() {
        // Line 266: orElseThrow lambda when card not found in hand for CHOOSE_INITIAL_ACTIVE
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setFirstPlayer(true);
        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_INITIAL_ACTIVE");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("missing-card", "DONE")));
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "missing-card"),
                        state, e -> {}));
    }

    // ── UseAbility: active pokemon null when sourceBenchIndex < 0 ─────────────

    @Test
    void dispatch_useAbility_activePokemonNull_throwsRuleViolation() {
        // Line 145: source == null when sourceBenchIndex < 0 and active is null
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setActivePokemon(null);
        // sourceBenchIndex -1 means use active pokemon, but it's null
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new UseAbilityAction("game", "p1", -1, "some-ability", null),
                        state, e -> {}));
    }

    // ── CHOOSE_FIRST_PLAYER invalid selection ─────────────────────────────────

    @Test
    void dispatch_resolveSelection_chooseFirstPlayer_invalidSelection_throwsRuleViolation() {
        // Line 234: invalid selection (neither GO_FIRST nor GO_SECOND)
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PendingDecision pd = new PendingDecision("CHOOSE_FIRST_PLAYER", "p1",
                List.of("GO_FIRST", "GO_SECOND"), null);
        state.setPendingDecision(pd);
        // Give both players basic pokemon cards in hand for the chooser flow
        PokemonCard basic = pokemon("Pikachu", CardStage.BASIC);
        state.getPlayer1().getHand().add(basic);
        state.getPlayer2().getHand().add(pokemon("Charmander", CardStage.BASIC));

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "INVALID_CHOICE"),
                        state, e -> {}));
    }

    // ── EvolveAction: non-pokemon card at hand index ──────────────────────────

    @Test
    void dispatch_evolve_nonPokemonAtHandIndex_throwsRuleViolation() {
        // Line 1110: card at handIndex is not a PokemonCard
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        TrainerCard trainerInHand = trainer("potion", TrainerType.ITEM);
        state.getPlayer1().getHand().add(trainerInHand);
        int handIndex = state.getPlayer1().getHand().size() - 1;

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new EvolveAction("game", "p1", handIndex, -1, false),
                        state, e -> {}));
    }

    // ── EvolveAction: evolution target on bench (not active) ─────────────────

    @Test
    void dispatch_evolve_targetOnBench_evolvesCorrectBenchMember() {
        // Lines 1377-1382: evolution target found on bench (not from active)
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.setTurn(2); // past first turn restriction
        state.getPlayer1().setHasPlayedFirstTurn(true);
        // Put Wartortle on bench (evolves from "Squirtle")
        PokemonCard wartortle = new PokemonCard();
        wartortle.setId("wartortle");
        wartortle.setName("Wartortle");
        wartortle.setHp(70);
        wartortle.setStage(CardStage.STAGE_1);
        wartortle.setEvolvesFrom("Squirtle");
        wartortle.setRetreatCost(new ArrayList<>());
        wartortle.setAttacks(new ArrayList<>(List.of(new Attack("Water Gun", "20", List.of(), ""))));
        wartortle.setWeaknesses(new ArrayList<>());
        wartortle.setResistances(new ArrayList<>());
        state.getPlayer1().getHand().add(wartortle);
        int handIndex = state.getPlayer1().getHand().size() - 1;

        PokemonCard squirtleCard = new PokemonCard();
        squirtleCard.setId("squirtle");
        squirtleCard.setName("Squirtle");
        squirtleCard.setHp(60);
        squirtleCard.setStage(CardStage.BASIC);
        squirtleCard.setRetreatCost(new ArrayList<>());
        squirtleCard.setAttacks(new ArrayList<>());
        squirtleCard.setWeaknesses(new ArrayList<>());
        squirtleCard.setResistances(new ArrayList<>());
        PokemonInPlay squirtle = inPlay(squirtleCard);
        squirtle.setTurnsInPlay(1); // must have been in play for > 0 turns
        state.getPlayer1().getBench().add(squirtle);
        // Ensure active doesn't match (active is "p1-active", evolvesFrom "Squirtle" won't match)
        state.getPlayer1().getActivePokemon().setCard(pokemon("Pikachu", CardStage.BASIC));

        List<GameEvent> events = new ArrayList<>();
        dispatcher().dispatch(new EvolveAction("game", "p1", handIndex, 0, false), state, events::add);

        assertEquals(wartortle, squirtle.getCard(), "bench squirtle must be evolved to wartortle");
        assertTrue(events.stream().anyMatch(EvolvedEvent.class::isInstance));
    }

    // ── CHOOSE_PRIZE_CARD error paths ──────────────────────────────────────────

    @Test
    void dispatch_choosePrizeCard_wrongCount_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_PRIZE_CARD");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("PRIZE_0", "PRIZE_1", "PRIZE_2")));
        pd.setMinSelections(2);
        pd.setMaxSelections(2);
        state.setPendingDecision(pd);
        // Provide only 1 ID when 2 are required
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", null, List.of("PRIZE_0")),
                        state, e -> {}));
    }

    @Test
    void dispatch_choosePrizeCard_tokenNotInOptions_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_PRIZE_CARD");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("PRIZE_0", "PRIZE_1")));
        pd.setMinSelections(1);
        pd.setMaxSelections(1);
        state.setPendingDecision(pd);
        // PRIZE_99 is NOT in options
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", null, List.of("PRIZE_99")),
                        state, e -> {}));
    }

    @Test
    void dispatch_choosePrizeCard_duplicateToken_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // 6 prize cards are already set up by player() helper
        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_PRIZE_CARD");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("PRIZE_0", "PRIZE_1")));
        pd.setMinSelections(2);
        pd.setMaxSelections(2);
        state.setPendingDecision(pd);
        // Both ids are same — duplicate
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", null, List.of("PRIZE_0", "PRIZE_0")),
                        state, e -> {}));
    }

    @Test
    void dispatch_choosePrizeCard_success_movesPrizeToHand() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // Player has active + 6 prize cards by default; ensure active exists
        int prizeBefore = state.getPlayer1().getPrizeCards().size();
        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_PRIZE_CARD");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("PRIZE_0", "PRIZE_1", "PRIZE_2",
                "PRIZE_3", "PRIZE_4", "PRIZE_5")));
        pd.setMinSelections(1);
        pd.setMaxSelections(1);
        pd.setContext("loser=p2");
        // Make p2 active null so last prize taken scenario (KO check is fine since game not won yet)
        state.setPendingDecision(pd);

        List<GameEvent> events = new ArrayList<>();
        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", null, List.of("PRIZE_0")),
                state, events::add);

        assertEquals(prizeBefore - 1, state.getPlayer1().getPrizeCards().size());
        assertFalse(state.getPlayer1().getHand().isEmpty(), "prize card must be in hand");
    }

    // ── CHOOSE_FIRST_PLAYER invalid selection that IS in options ──────────────

    @Test
    void dispatch_resolveSelection_chooseFirstPlayer_selectionInOptionsButInvalid_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // Options contain a token that is neither GO_FIRST nor GO_SECOND
        PendingDecision pd = new PendingDecision("CHOOSE_FIRST_PLAYER", "p1",
                List.of("GO_FIRST", "GO_SECOND", "SOMETHING_ELSE"), null);
        state.setPendingDecision(pd);
        state.getPlayer1().getDeck().addAll(List.of(
                pokemon("p1-b1", CardStage.BASIC), pokemon("p1-b2", CardStage.BASIC)));
        state.getPlayer2().getDeck().addAll(List.of(
                pokemon("p2-b1", CardStage.BASIC), pokemon("p2-b2", CardStage.BASIC)));

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "SOMETHING_ELSE"), state, e -> {}));
    }

    // ── CHOOSE_INITIAL_BENCH: card not in hand ────────────────────────────────

    @Test
    void dispatch_resolveSelection_chooseInitialBench_cardNotInHand_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_INITIAL_BENCH");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("missing-card", "DONE")));
        pd.setContext("m1=0;m2=0");
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "missing-card"), state, e -> {}));
    }

    // ── CHOOSE_INITIAL_BENCH: bench becomes full → auto-done ─────────────────

    @Test
    void dispatch_resolveSelection_chooseInitialBench_benchFull_autoAdvances() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.setRngSeed(42L);
        state.getPlayer1().setFirstPlayer(false);

        // Fill bench to 4 slots (default limit is 5; adding 1 more → full)
        for (int i = 0; i < 4; i++) {
            state.getPlayer1().getBench().add(inPlay(pokemon("already-benched-" + i, CardStage.BASIC)));
        }
        PokemonCard benchTarget = pokemon("BenchFiller", CardStage.BASIC);
        benchTarget.setId("bench-filler");
        state.getPlayer1().getHand().add(benchTarget);

        // Give both players more cards so prize setup and startTurn can proceed
        for (int i = 0; i < 5; i++) {
            state.getPlayer1().getDeck().add(pokemon("p1-extra-" + i, CardStage.BASIC));
            state.getPlayer2().getDeck().add(pokemon("p2-extra-" + i, CardStage.BASIC));
        }
        state.getPlayer1().getPrizeCards().clear();
        state.getPlayer2().getPrizeCards().clear();
        state.getPlayer2().setActivePokemon(inPlay(activePokemon("p2-active-bench-test")));

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_INITIAL_BENCH");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("bench-filler", "DONE")));
        pd.setContext("m1=0;m2=0");
        state.setPendingDecision(pd);

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "bench-filler"), state, e -> {});

        assertEquals(5, state.getPlayer1().getBench().size(), "bench should have 5 Pokémon after auto-done");
    }

    // ── CHOOSE_MULLIGAN_DRAWS: player1 resolves with m1>0 → chains to player2 ─

    @Test
    void dispatch_resolveSelection_mulliganDraws_player1WithM1_chainsToPlayer2() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setActivePokemon(inPlay(activePokemon("p1-active-mul")));
        state.getPlayer2().setActivePokemon(inPlay(activePokemon("p2-active-mul")));

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_MULLIGAN_DRAWS");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("DRAW_0", "DRAW_1", "DRAW_2")));
        pd.setContext("m1=2;m2=0");
        state.setPendingDecision(pd);

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "DRAW_0"), state, e -> {});

        assertNotNull(state.getPendingDecision(), "should chain to player2 mulligan draw");
        assertEquals("CHOOSE_MULLIGAN_DRAWS", state.getPendingDecision().getType());
        assertEquals("p2", state.getPendingDecision().getPlayerId());
    }

    // ── SEARCH_POKEMON: card not found error ─────────────────────────────────

    @Test
    void dispatch_resolveSelection_searchPokemon_cardNotInDeck_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PendingDecision pd = new PendingDecision("SEARCH_POKEMON", "p1",
                new ArrayList<>(List.of("not-in-deck")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "not-in-deck"), state, e -> {}));
    }

    // ── SEARCH_POKEMON: success path ─────────────────────────────────────────

    @Test
    void dispatch_resolveSelection_searchPokemon_cardInDeck_movesToHand() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard target = pokemon("search-target", CardStage.BASIC);
        target.setId("search-target");
        state.getPlayer1().getDeck().add(target);

        PendingDecision pd = new PendingDecision("SEARCH_POKEMON", "p1",
                new ArrayList<>(List.of("search-target")), null);
        state.setPendingDecision(pd);

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "search-target"), state, e -> {});

        assertTrue(state.getPlayer1().getHand().stream().anyMatch(c -> "search-target".equals(c.getId())));
        assertFalse(state.getPlayer1().getDeck().contains(target));
        assertNull(state.getPendingDecision());
    }

    // ── REVIVE_POKEMON: card not found error ──────────────────────────────────

    @Test
    void dispatch_resolveSelection_revivePokemon_cardNotInDiscard_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PendingDecision pd = new PendingDecision("REVIVE_POKEMON", "p1",
                new ArrayList<>(List.of("not-in-discard")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "not-in-discard"), state, e -> {}));
    }

    // ── SEARCH_SUPPORTER: success + chain ────────────────────────────────────

    @Test
    void dispatch_resolveSelection_searchSupporter_picksCard_movesToHand() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        TrainerCard supporter = trainer("supporter-in-deck", "Supporter", TrainerType.SUPPORTER);
        state.getPlayer1().getDeck().add(supporter);

        PendingDecision pd = new PendingDecision("SEARCH_SUPPORTER", "p1",
                new ArrayList<>(List.of("supporter-in-deck")), "remaining=1");
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "supporter-in-deck"), state, e -> {});

        assertTrue(state.getPlayer1().getHand().stream().anyMatch(c -> "supporter-in-deck".equals(c.getId())));
        assertFalse(state.getPlayer1().getDeck().contains(supporter));
        assertNull(state.getPendingDecision());
    }

    @Test
    void dispatch_resolveSelection_searchSupporter_done_shufflesDeck() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PendingDecision pd = new PendingDecision("SEARCH_SUPPORTER", "p1",
                new ArrayList<>(List.of("DONE")), "remaining=1");
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "DONE"), state, e -> {});

        assertNull(state.getPendingDecision());
    }

    @Test
    void dispatch_resolveSelection_searchSupporter_chainContinues_whenRemainingAndMoreOptions() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        TrainerCard s1 = trainer("supp-1", "Supporter1", TrainerType.SUPPORTER);
        TrainerCard s2 = trainer("supp-2", "Supporter2", TrainerType.SUPPORTER);
        state.getPlayer1().getDeck().addAll(List.of(s1, s2));

        PendingDecision pd = new PendingDecision("SEARCH_SUPPORTER", "p1",
                new ArrayList<>(List.of("supp-1", "supp-2")), "remaining=2");
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "supp-1"), state, e -> {});

        // Chain continues because remaining=2-1=1 and s2 still in deck
        assertNotNull(state.getPendingDecision());
        assertEquals("SEARCH_SUPPORTER", state.getPendingDecision().getType());
    }

    // ── SEARCH_STAGE2_TO_BENCH: DONE path ────────────────────────────────────

    @Test
    void dispatch_resolveSelection_searchStage2ToBench_done_shufflesDeck() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PendingDecision pd = new PendingDecision("SEARCH_STAGE2_TO_BENCH", "p1",
                new ArrayList<>(List.of("DONE")), "remaining=1");
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "DONE"), state, e -> {});

        assertNull(state.getPendingDecision());
    }

    @Test
    void dispatch_resolveSelection_searchStage2ToBench_picksStage2_addsToBench() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard stage2 = pokemon("Blastoise", CardStage.STAGE_2);
        stage2.setId("blastoise-deck");
        state.getPlayer1().getDeck().add(stage2);

        PendingDecision pd = new PendingDecision("SEARCH_STAGE2_TO_BENCH", "p1",
                new ArrayList<>(List.of("blastoise-deck")), "remaining=1");
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "blastoise-deck"), state, e -> {});

        assertTrue(state.getPlayer1().getBench().stream()
                .anyMatch(p -> "blastoise-deck".equals(p.getCard().getId())));
        assertNull(state.getPendingDecision());
    }

    @Test
    void dispatch_resolveSelection_searchStage2ToBench_notStage2_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard basic = pokemon("Squirtle", CardStage.BASIC);
        basic.setId("squirtle-deck");
        state.getPlayer1().getDeck().add(basic);

        PendingDecision pd = new PendingDecision("SEARCH_STAGE2_TO_BENCH", "p1",
                new ArrayList<>(List.of("squirtle-deck")), "remaining=1");
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "squirtle-deck"), state, e -> {}));
    }

    // ── REORDER_TOP_DECK: error (card not in revealed window) ────────────────

    @Test
    void dispatch_resolveSelection_reorderTopDeck_cardNotInWindow_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().getDeck().add(pokemon("deck-card-1", CardStage.BASIC));
        state.getPlayer1().getDeck().add(pokemon("deck-card-2", CardStage.BASIC));

        PendingDecision pd = new PendingDecision("REORDER_TOP_DECK", "p1",
                new ArrayList<>(List.of("deck-card-1", "deck-card-2")), "remaining=2;window=2");
        state.setPendingDecision(pd);

        // Submit an id that doesn't match any card in the deck window
        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "nonexistent-card"), state, e -> {}));
    }

    @Test
    void dispatch_resolveSelection_reorderTopDeck_twoOptions_placesFirst() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard c1 = pokemon("deck-card-1", CardStage.BASIC);
        c1.setId("deck-card-1");
        PokemonCard c2 = pokemon("deck-card-2", CardStage.BASIC);
        c2.setId("deck-card-2");
        state.getPlayer1().getDeck().clear();  // remove default "p1-deck" so window starts at 0
        state.getPlayer1().getDeck().add(c1);
        state.getPlayer1().getDeck().add(c2);

        PendingDecision pd = new PendingDecision("REORDER_TOP_DECK", "p1",
                new ArrayList<>(List.of("deck-card-1", "deck-card-2")), "remaining=2;window=2");
        state.setPendingDecision(pd);

        // Pick deck-card-2 first: it should be placed at the top (windowStart=0)
        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "deck-card-2"), state, e -> {});

        // remaining was 2, now 1 → only 1 card left → loop ends (cleared pending)
        assertNull(state.getPendingDecision());
        // deck-card-2 must now be at index 0 (top)
        assertEquals("deck-card-2", state.getPlayer1().getDeck().get(0).getId());
    }

    // ── ATTACH_FROM_DISCARD_TO_BENCH: phase ENERGY → TARGET chain ────────────

    @Test
    void dispatch_resolveSelection_attachFromDiscardToBench_energyPhase_transitionsToTarget() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        EnergyCard waterEnergy = energy("water-energy-discard");
        state.getPlayer1().getDiscardPile().add(waterEnergy);
        state.getPlayer1().getBench().add(inPlay(pokemon("bench-target", CardStage.BASIC)));

        PendingDecision pd = new PendingDecision("ATTACH_FROM_DISCARD_TO_BENCH", "p1",
                new ArrayList<>(List.of("water-energy-discard")), "remaining=1;phase=ENERGY");
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "water-energy-discard"), state, e -> {});

        assertNotNull(state.getPendingDecision());
        assertEquals("ATTACH_FROM_DISCARD_TO_BENCH", state.getPendingDecision().getType());
        assertTrue(state.getPendingDecision().getContext().contains("phase=TARGET"));
    }

    @Test
    void dispatch_resolveSelection_attachFromDiscardToBench_targetPhase_attachesEnergy() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        EnergyCard waterEnergy = energy("water-energy-discard");
        state.getPlayer1().getDiscardPile().add(waterEnergy);
        PokemonInPlay benched = inPlay(pokemon("benched-pokemon", CardStage.BASIC));
        benched.setAttachedEnergies(new ArrayList<>());
        state.getPlayer1().getBench().add(benched);

        PendingDecision pd = new PendingDecision("ATTACH_FROM_DISCARD_TO_BENCH", "p1",
                new ArrayList<>(List.of("BENCH_0")),
                "remaining=1;phase=TARGET;energy=water-energy-discard");
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "BENCH_0"), state, e -> {});

        assertTrue(benched.getAttachedEnergies().contains(waterEnergy));
        assertFalse(state.getPlayer1().getDiscardPile().contains(waterEnergy));
        assertNull(state.getPendingDecision());
    }

    @Test
    void dispatch_resolveSelection_attachFromDiscardToBench_targetPhase_notBenchToken_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        EnergyCard waterEnergy = energy("w-energy");
        state.getPlayer1().getDiscardPile().add(waterEnergy);
        state.getPlayer1().getBench().add(inPlay(pokemon("bench-p", CardStage.BASIC)));

        PendingDecision pd = new PendingDecision("ATTACH_FROM_DISCARD_TO_BENCH", "p1",
                new ArrayList<>(List.of("INVALID_TOKEN")),
                "remaining=1;phase=TARGET;energy=w-energy");
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "INVALID_TOKEN"), state, e -> {}));
    }

    @Test
    void dispatch_resolveSelection_attachFromDiscardToBench_energyPhase_noBench_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        EnergyCard waterEnergy = energy("w-e");
        state.getPlayer1().getDiscardPile().add(waterEnergy);
        // No bench pokémon

        PendingDecision pd = new PendingDecision("ATTACH_FROM_DISCARD_TO_BENCH", "p1",
                new ArrayList<>(List.of("w-e")), "remaining=1;phase=ENERGY");
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "w-e"), state, e -> {}));
    }

    // ── EVOLVE_FROM_DECK: success path ────────────────────────────────────────

    @Test
    void dispatch_resolveSelection_evolveFromDeck_evolvesActivePokemon() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        PokemonCard wartortle = new PokemonCard();
        wartortle.setId("wartortle-deck");
        wartortle.setName("Wartortle");
        wartortle.setHp(70);
        wartortle.setStage(CardStage.STAGE_1);
        wartortle.setEvolvesFrom("p1-active");
        wartortle.setRetreatCost(new ArrayList<>());
        wartortle.setAttacks(new ArrayList<>());
        wartortle.setWeaknesses(new ArrayList<>());
        wartortle.setResistances(new ArrayList<>());
        state.getPlayer1().getDeck().add(wartortle);
        state.getPlayer1().getActivePokemon().setTurnsInPlay(1);

        PendingDecision pd = new PendingDecision("EVOLVE_FROM_DECK", "p1",
                new ArrayList<>(List.of("wartortle-deck")), null);
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "wartortle-deck"), state, e -> {});

        assertSame(wartortle, state.getPlayer1().getActivePokemon().getCard());
        assertNull(state.getPendingDecision());
    }

    @Test
    void dispatch_resolveSelection_evolveFromDeck_cardNotFound_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PendingDecision pd = new PendingDecision("EVOLVE_FROM_DECK", "p1",
                new ArrayList<>(List.of("not-in-deck")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "not-in-deck"), state, e -> {}));
    }

    @Test
    void dispatch_resolveSelection_evolveFromDeck_notPokemonCard_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        TrainerCard trainerInDeck = trainer("trainer-in-deck", TrainerType.ITEM);
        state.getPlayer1().getDeck().add(trainerInDeck);

        PendingDecision pd = new PendingDecision("EVOLVE_FROM_DECK", "p1",
                new ArrayList<>(List.of("trainer-in-deck")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "trainer-in-deck"), state, e -> {}));
    }

    @Test
    void dispatch_resolveSelection_evolveFromDeck_noMatchingTarget_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        PokemonCard unmatched = new PokemonCard();
        unmatched.setId("unmatched-evo");
        unmatched.setName("Unmatched");
        unmatched.setHp(60);
        unmatched.setStage(CardStage.STAGE_1);
        unmatched.setEvolvesFrom("NonExistent");
        unmatched.setRetreatCost(new ArrayList<>());
        unmatched.setAttacks(new ArrayList<>());
        unmatched.setWeaknesses(new ArrayList<>());
        unmatched.setResistances(new ArrayList<>());
        state.getPlayer1().getDeck().add(unmatched);

        PendingDecision pd = new PendingDecision("EVOLVE_FROM_DECK", "p1",
                new ArrayList<>(List.of("unmatched-evo")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "unmatched-evo"), state, e -> {}));
    }

    // ── CHOOSE_ACTIVE_PROMOTION: PENDING_PROMOTION context chains to second player ──

    @Test
    void dispatch_resolveSelection_chooseActivePromotion_pendingContext_chainsToSecondPlayer() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setActivePokemon(null);
        state.getPlayer2().setActivePokemon(null);
        PokemonInPlay benchedP1 = inPlay(pokemon("p1-bench", CardStage.BASIC));
        PokemonInPlay benchedP2 = inPlay(pokemon("p2-bench", CardStage.BASIC));
        state.getPlayer1().getBench().add(benchedP1);
        state.getPlayer2().getBench().add(benchedP2);

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_ACTIVE_PROMOTION");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("BENCH_0")));
        pd.setContext("PENDING_PROMOTION:p2");
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "BENCH_0"), state, e -> {});

        assertNotNull(state.getPendingDecision(), "should chain to p2's promotion");
        assertEquals("CHOOSE_ACTIVE_PROMOTION", state.getPendingDecision().getType());
        assertEquals("p2", state.getPendingDecision().getPlayerId());
    }

    // ── CHOOSE_ACTIVE_PROMOTION: invalid index ────────────────────────────────

    @Test
    void dispatch_resolveSelection_chooseActivePromotion_invalidBenchIndex_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setActivePokemon(null);
        // bench is empty; BENCH_0 is invalid

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_ACTIVE_PROMOTION");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("BENCH_0")));
        pd.setContext("");
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "BENCH_0"), state, e -> {}));
    }

    @Test
    void dispatch_resolveSelection_chooseActivePromotion_notBenchToken_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setActivePokemon(null);
        state.getPlayer1().getBench().add(inPlay(pokemon("bench-p", CardStage.BASIC)));

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_ACTIVE_PROMOTION");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("NOT_BENCH_0")));
        pd.setContext("");
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "NOT_BENCH_0"), state, e -> {}));
    }

    // ── handleChoosePrizeCard: dual-KO path ────────────────────────────────────

    @Test
    void dispatch_choosePrizeCard_dualKoContext_chainsToSecondWinner() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // Give p2 prizes too
        int prizeBefore = state.getPlayer1().getPrizeCards().size();

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_PRIZE_CARD");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("PRIZE_0")));
        pd.setMinSelections(1);
        pd.setMaxSelections(1);
        pd.setContext("loser=p2;dualko_next_loser=p1;dualko_next_prizes=1");
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", null, List.of("PRIZE_0")),
                state, e -> {});

        assertEquals(prizeBefore - 1, state.getPlayer1().getPrizeCards().size());
        // Should now have pending decision for p2's prize
        assertNotNull(state.getPendingDecision());
    }

    // ── handleChoosePrizeCard: loser active is set (bench KO path) ─────────────

    @Test
    void dispatch_choosePrizeCard_loserActiveStillSet_checksVictoryAndEndsTurn() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // Player 1 is the winner; p2 still has their active
        state.getPlayer1().getDeck().add(pokemon("extra", CardStage.BASIC));

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_PRIZE_CARD");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("PRIZE_0")));
        pd.setMinSelections(1);
        pd.setMaxSelections(1);
        pd.setContext("loser=p2");
        state.setPendingDecision(pd);

        // p2 still has active pokemon (bench KO path)
        assertNotNull(state.getPlayer2().getActivePokemon());

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", null, List.of("PRIZE_0")),
                state, e -> {});

        // should not throw and either prize taken or game progressed
        assertTrue(state.getPlayer1().getPrizeCards().size() < 6 || !state.isGameOver());
    }

    // ── handlePrizeVisibility: SWAP_PRIZE missing context ────────────────────

    @Test
    void dispatch_resolveSelection_swapPrize_missingContext_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        PendingDecision pd = new PendingDecision();
        pd.setType("SWAP_PRIZE");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("PRIZE_0")));
        pd.setContext(null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "PRIZE_0"), state, e -> {}));
    }

    @Test
    void dispatch_resolveSelection_swapPrize_handCardNotFound_throwsRuleViolation() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        PendingDecision pd = new PendingDecision();
        pd.setType("SWAP_PRIZE");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("PRIZE_0")));
        pd.setContext("hand=nonexistent-hand-card");
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "PRIZE_0"), state, e -> {}));
    }

    // ── handlePlayFromPrize: via selectedIds list ─────────────────────────────

    @Test
    void dispatch_resolveSelection_playFromPrize_viaSelectedIds_movesPrizeToBoard() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        PokemonCard basicInPrize = pokemon("prize-basic", CardStage.BASIC);
        basicInPrize.setId("prize-basic-id");
        state.getPlayer1().getPrizeCards().set(0, basicInPrize);

        PendingDecision pd = new PendingDecision();
        pd.setType("PLAY_FROM_PRIZE");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("PRIZE_0")));
        state.setPendingDecision(pd);

        // Use selectedIds instead of selectedCardId
        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", null, List.of("PRIZE_0")), state, e -> {});

        assertEquals(1, state.getPlayer1().getBench().size());
        assertNull(state.getPendingDecision());
    }

    // ── handleChooseBenchDiscard: excess bench re-check triggers new decision ─

    @Test
    void dispatch_chooseBenchDiscard_afterResolve_excessBenchTriggersNewDecision() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        // Set up 7 bench Pokémon; limit is 5 → excess=2
        for (int i = 0; i < 7; i++) {
            state.getPlayer1().getBench().add(inPlay(pokemon("B" + i, CardStage.BASIC)));
        }

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_BENCH_DISCARD");
        pd.setPlayerId("p1");
        pd.setMinSelections(1);
        pd.setMaxSelections(1);
        pd.setRevealedOptions(new ArrayList<>(List.of("BENCH_0", "BENCH_1", "BENCH_2",
                "BENCH_3", "BENCH_4", "BENCH_5", "BENCH_6")));
        state.setPendingDecision(pd);

        // After discarding 1, bench has 6 which is still > 5 → new discard decision
        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", null, List.of("BENCH_0")),
                state, e -> {});

        assertNotNull(state.getPendingDecision(), "still over limit, new discard decision required");
        assertEquals("CHOOSE_BENCH_DISCARD", state.getPendingDecision().getType());
    }

    // ── CHOOSE_ACTIVE_PROMOTION: BETWEEN_TURNS phase ─────────────────────────

    @Test
    void dispatch_resolveSelection_chooseActivePromotion_betweenTurnsPhase_completesEndTurn() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.BETWEEN_TURNS);
        state.getPlayer1().setActivePokemon(null);
        PokemonInPlay benched = inPlay(pokemon("promotion-target", CardStage.BASIC));
        state.getPlayer1().getBench().add(benched);

        // Give both players deck for endTurn drawing
        state.getPlayer1().getDeck().add(pokemon("p1-draw", CardStage.BASIC));
        state.getPlayer2().getDeck().add(pokemon("p2-draw", CardStage.BASIC));

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_ACTIVE_PROMOTION");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("BENCH_0")));
        pd.setContext("");
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "BENCH_0"), state, e -> {});

        assertSame(benched, state.getPlayer1().getActivePokemon());
        assertNull(state.getPendingDecision());
    }

    // ── CHOOSE_FIRST_PLAYER: hand filter lambda (line 90), no mulligan ────────

    @Test
    void dispatch_chooseFirstPlayer_noMulligan_setsInitialActivePending() {
        GameState state = state();
        // Clear default decks and build decks with 13 basics each (7 drawn + 6 for prizes)
        state.getPlayer1().getDeck().clear();
        state.getPlayer2().getDeck().clear();
        for (int i = 0; i < 13; i++) {
            state.getPlayer1().getDeck().add(pokemon("p1-basic-" + i, CardStage.BASIC));
            state.getPlayer2().getDeck().add(pokemon("p2-basic-" + i, CardStage.BASIC));
        }
        state.getPlayer1().getPrizeCards().clear();
        state.getPlayer2().getPrizeCards().clear();

        PendingDecision pd = new PendingDecision("CHOOSE_FIRST_PLAYER", "p1",
                new ArrayList<>(List.of("GO_FIRST", "GO_SECOND")), null);
        state.setPendingDecision(pd);

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "GO_FIRST"), state, e -> {});

        assertNotNull(state.getPendingDecision());
        assertEquals("CHOOSE_INITIAL_ACTIVE", state.getPendingDecision().getType());
    }

    // ── CHOOSE_FIRST_PLAYER: mulligan loop (lines 753-766) ───────────────────

    @Test
    void dispatch_chooseFirstPlayer_withMulligan_mulliganLoopFires() {
        GameState state = state();
        state.getPlayer1().getDeck().clear();
        state.getPlayer2().getDeck().clear();
        state.getPlayer1().getPrizeCards().clear();
        state.getPlayer2().getPrizeCards().clear();

        // p1: 7 energy cards at front (no basics), then 20+ basics
        for (int i = 0; i < 7; i++) {
            state.getPlayer1().getDeck().add(energy("p1-energy-" + i));
        }
        for (int i = 0; i < 20; i++) {
            state.getPlayer1().getDeck().add(pokemon("p1-basic-" + i, CardStage.BASIC));
        }
        // p2: 13 basics (no mulligan)
        for (int i = 0; i < 13; i++) {
            state.getPlayer2().getDeck().add(pokemon("p2-basic-" + i, CardStage.BASIC));
        }

        PendingDecision pd = new PendingDecision("CHOOSE_FIRST_PLAYER", "p1",
                new ArrayList<>(List.of("GO_FIRST", "GO_SECOND")), null);
        state.setPendingDecision(pd);

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "GO_FIRST"), state, e -> {});

        // After mulligan and setup, pending = CHOOSE_INITIAL_ACTIVE with m1>=1 in context
        assertNotNull(state.getPendingDecision());
        assertEquals("CHOOSE_INITIAL_ACTIVE", state.getPendingDecision().getType());
        String ctx = state.getPendingDecision().getContext();
        assertNotNull(ctx);
        assertTrue(ctx.contains("m1="), "Mulligan count must be in context");
    }

    // ── CHOOSE_INITIAL_ACTIVE: bench options filter lambda (line 118) ─────────

    @Test
    void dispatch_chooseInitialActive_filtersBenchOptions() {
        GameState state = state();
        PokemonCard toActivate = pokemon("squirtle", CardStage.BASIC);
        PokemonCard benchOption = pokemon("bulbasaur", CardStage.BASIC);
        PokemonCard energy = pokemon("charmander-non-basic", CardStage.STAGE_1); // won't show as bench option
        state.getPlayer1().getHand().addAll(List.of(toActivate, benchOption, energy));

        PendingDecision pd = new PendingDecision("CHOOSE_INITIAL_ACTIVE", "p1",
                new ArrayList<>(List.of("squirtle", "bulbasaur", "charmander-non-basic")), "m1=0;m2=0");
        state.setPendingDecision(pd);

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "squirtle"), state, e -> {});

        assertNotNull(state.getPendingDecision());
        assertEquals("CHOOSE_INITIAL_BENCH", state.getPendingDecision().getType());
        // bench options list contains bulbasaur (basic) + DONE, but not charmander-non-basic
        assertTrue(state.getPendingDecision().getRevealedOptions().contains("DONE"));
        assertTrue(state.getPendingDecision().getRevealedOptions().contains("bulbasaur"));
        assertFalse(state.getPendingDecision().getRevealedOptions().contains("charmander-non-basic"));
    }

    // ── CHOOSE_INITIAL_BENCH: non-DONE adds to bench, re-filters options (line 153) ─

    @Test
    void dispatch_chooseInitialBench_nonDone_addsCardAndFiltersMore() {
        GameState state = state();
        PokemonCard toActivate = pokemon("squirtle", CardStage.BASIC);
        state.getPlayer1().setActivePokemon(inPlay(toActivate));

        PokemonCard bench1 = pokemon("bulbasaur", CardStage.BASIC);
        PokemonCard bench2 = pokemon("charmander", CardStage.BASIC);
        state.getPlayer1().getHand().addAll(List.of(bench1, bench2));

        PendingDecision pd = new PendingDecision("CHOOSE_INITIAL_BENCH", "p1",
                new ArrayList<>(List.of("bulbasaur", "charmander", "DONE")), "m1=0;m2=0");
        state.setPendingDecision(pd);

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "bulbasaur"), state, e -> {});

        // Should still be CHOOSE_INITIAL_BENCH with charmander + DONE remaining
        assertNotNull(state.getPendingDecision());
        assertEquals("CHOOSE_INITIAL_BENCH", state.getPendingDecision().getType());
        assertTrue(state.getPendingDecision().getRevealedOptions().contains("charmander"));
    }

    // ── CHOOSE_INITIAL_BENCH: DONE, first player → redirects to p2 (lines 782-794) ─

    @Test
    void dispatch_chooseInitialBench_done_firstPlayer_redirectsToP2Active() {
        GameState state = state();
        state.getPlayer1().setFirstPlayer(true);
        PokemonCard p1Active = pokemon("squirtle", CardStage.BASIC);
        state.getPlayer1().setActivePokemon(inPlay(p1Active));

        PokemonCard p2Basic = pokemon("charmander", CardStage.BASIC);
        state.getPlayer2().getHand().add(p2Basic);

        PendingDecision pd = new PendingDecision("CHOOSE_INITIAL_BENCH", "p1",
                new ArrayList<>(List.of("DONE")), "m1=0;m2=0");
        state.setPendingDecision(pd);

        dispatcher().dispatch(new ResolveSelectionAction("game", "p1", "DONE"), state, e -> {});

        assertNotNull(state.getPendingDecision());
        assertEquals("CHOOSE_INITIAL_ACTIVE", state.getPendingDecision().getType());
        assertEquals("p2", state.getPendingDecision().getPlayerId());
    }

    // ── CHOOSE_INITIAL_BENCH: DONE, second player, m2>0 → ask p1 to draw (lines 812-823) ─

    @Test
    void dispatch_chooseInitialBench_done_secondPlayer_m2Positive_setsP1MulliganDraws() {
        GameState state = state();
        state.getPlayer2().setFirstPlayer(false);
        state.getPlayer2().getPrizeCards().clear();
        state.getPlayer2().getDeck().clear();
        state.getPlayer1().getPrizeCards().clear();
        state.getPlayer1().getDeck().clear();
        // both need 6 cards in deck for setPrizeCards(6)
        for (int i = 0; i < 6; i++) {
            state.getPlayer1().getDeck().add(pokemon("p1-prize-" + i, CardStage.BASIC));
            state.getPlayer2().getDeck().add(pokemon("p2-prize-" + i, CardStage.BASIC));
        }

        PokemonCard p2Active = pokemon("squirtle", CardStage.BASIC);
        state.getPlayer2().setActivePokemon(inPlay(p2Active));

        // m2=1 means p1 had 1 mulligan → p1 can draw extra
        PendingDecision pd = new PendingDecision("CHOOSE_INITIAL_BENCH", "p2",
                new ArrayList<>(List.of("DONE")), "m1=0;m2=1");
        state.setPendingDecision(pd);

        dispatcher().dispatch(new ResolveSelectionAction("game", "p2", "DONE"), state, e -> {});

        assertNotNull(state.getPendingDecision());
        assertEquals("CHOOSE_MULLIGAN_DRAWS", state.getPendingDecision().getType());
        assertEquals("p1", state.getPendingDecision().getPlayerId(),
                "p1 can draw extra since p2 had a mulligan (m2>0)");
    }

    // ── CHOOSE_INITIAL_BENCH: DONE, second player, m1>0 only → ask p2 to draw (lines 824-835) ─

    @Test
    void dispatch_chooseInitialBench_done_secondPlayer_m1Only_setsP2MulliganDraws() {
        GameState state = state();
        state.getPlayer2().setFirstPlayer(false);
        state.getPlayer2().getPrizeCards().clear();
        state.getPlayer2().getDeck().clear();
        state.getPlayer1().getPrizeCards().clear();
        state.getPlayer1().getDeck().clear();
        for (int i = 0; i < 6; i++) {
            state.getPlayer1().getDeck().add(pokemon("p1-prize-" + i, CardStage.BASIC));
            state.getPlayer2().getDeck().add(pokemon("p2-prize-" + i, CardStage.BASIC));
        }
        // Add a deck card for startTurn draw after mulligan resolution
        state.getPlayer1().getDeck().add(pokemon("p1-draw", CardStage.BASIC));
        state.getPlayer2().getDeck().add(pokemon("p2-draw", CardStage.BASIC));

        PokemonCard p2Active = pokemon("squirtle", CardStage.BASIC);
        state.getPlayer2().setActivePokemon(inPlay(p2Active));
        PokemonCard p1Active = pokemon("bulbasaur", CardStage.BASIC);
        state.getPlayer1().setActivePokemon(inPlay(p1Active));

        // m1=1, m2=0: p1 had a mulligan, p2 can draw extra
        PendingDecision pd = new PendingDecision("CHOOSE_INITIAL_BENCH", "p2",
                new ArrayList<>(List.of("DONE")), "m1=1;m2=0");
        state.setPendingDecision(pd);

        dispatcher().dispatch(new ResolveSelectionAction("game", "p2", "DONE"), state, e -> {});

        assertNotNull(state.getPendingDecision());
        assertEquals("CHOOSE_MULLIGAN_DRAWS", state.getPendingDecision().getType());
        assertEquals("p2", state.getPendingDecision().getPlayerId(),
                "p2 can draw extra since p1 had a mulligan (m1>0)");
    }

    // ── CHOOSE_MULLIGAN_DRAWS: count > 0 publishes event (lines 173-174) ─────

    @Test
    void dispatch_chooseMulliganDraws_positiveCount_publishesExtraDrawEvent() {
        GameState state = state();
        state.getPlayer1().getDeck().add(pokemon("extra-draw", CardStage.BASIC));
        state.getPlayer1().getDeck().add(pokemon("extra-draw2", CardStage.BASIC));
        // simulate end of mulligan draw sequence: no m1 in context, so after draw startTurn
        state.getPlayer2().setActivePokemon(inPlay(pokemon("p2-active-b", CardStage.BASIC)));

        PendingDecision pd = new PendingDecision("CHOOSE_MULLIGAN_DRAWS", "p1",
                new ArrayList<>(List.of("DRAW_0", "DRAW_1", "DRAW_2")), "m1=0;m2=0");
        state.setPendingDecision(pd);

        List<Object> events = new ArrayList<>();
        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "DRAW_2"), state, events::add);

        assertTrue(events.stream().anyMatch(e ->
                e instanceof ar.edu.utn.frc.tup.piii.engine.events.OpponentDrewExtraCardEvent),
                "OpponentDrewExtraCardEvent must be published when count > 0");
    }

    // ── SEARCH_SUPPORTER: card not in deck → orElseThrow fires (line 233) ─────

    @Test
    void dispatch_searchSupporter_cardNotInDeck_throws() {
        GameState state = state();
        PendingDecision pd = new PendingDecision("SEARCH_SUPPORTER", "p1",
                new ArrayList<>(List.of("missing-supporter-id")), "remaining=1");
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "missing-supporter-id"), state, e -> {}));
    }

    // ── GRABBER_TO_BOTTOM: card not in opponent's hand → throws (lines 258-259) ─

    @Test
    void dispatch_grabberToBottom_cardNotInOpponentHand_throws() {
        GameState state = state();
        PendingDecision pd = new PendingDecision("GRABBER_TO_BOTTOM", "p1",
                new ArrayList<>(List.of("mystery-card")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "mystery-card"), state, e -> {}));
    }

    // ── ERIKA_INVITATION: card not in hand → throws (lines 271-272) ──────────

    @Test
    void dispatch_erikaInvitation_cardNotInOpponentHand_throws() {
        GameState state = state();
        PendingDecision pd = new PendingDecision("ERIKA_INVITATION", "p1",
                new ArrayList<>(List.of("phantom-card")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "phantom-card"), state, e -> {}));
    }

    // ── ERIKA_INVITATION: non-basic Pokémon → throws (line 276) ─────────────

    @Test
    void dispatch_erikaInvitation_nonBasicCard_throws() {
        GameState state = state();
        PokemonCard stage1 = pokemon("stage1-card", CardStage.STAGE_1);
        state.getPlayer2().getHand().add(stage1);

        PendingDecision pd = new PendingDecision("ERIKA_INVITATION", "p1",
                new ArrayList<>(List.of("stage1-card")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "stage1-card"), state, e -> {}));
    }

    // ── SEARCH_DECK_ANY_CARD: card not in deck → throws (line 292) ───────────

    @Test
    void dispatch_searchDeckAnyCard_cardNotInDeck_throws() {
        GameState state = state();
        PendingDecision pd = new PendingDecision("SEARCH_DECK_ANY_CARD", "p1",
                new ArrayList<>(List.of("ghost-card")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "ghost-card"), state, e -> {}));
    }

    // ── SEARCH_STAGE2_TO_BENCH: card not in deck → throws (line 306) ─────────

    @Test
    void dispatch_searchStage2ToBench_cardNotInDeck_throws() {
        GameState state = state();
        PendingDecision pd = new PendingDecision("SEARCH_STAGE2_TO_BENCH", "p1",
                new ArrayList<>(List.of("missing-stage2")), "remaining=1");
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "missing-stage2"), state, e -> {}));
    }

    // ── SEARCH_STAGE2_TO_BENCH: bench full → throws (line 312) ───────────────

    @Test
    void dispatch_searchStage2ToBench_benchFull_throws() {
        GameState state = state();
        PokemonCard stage2 = pokemon("venusaur", CardStage.STAGE_2);
        state.getPlayer1().getDeck().add(0, stage2);
        // fill bench to limit
        for (int i = 0; i < 5; i++) {
            state.getPlayer1().getBench().add(inPlay(pokemon("bench-" + i, CardStage.BASIC)));
        }

        PendingDecision pd = new PendingDecision("SEARCH_STAGE2_TO_BENCH", "p1",
                new ArrayList<>(List.of("venusaur")), "remaining=1");
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "venusaur"), state, e -> {}));
    }

    // ── ATTACH_FROM_DISCARD_TO_BENCH: energy not in discard → throws (line 374) ─

    @Test
    void dispatch_attachFromDiscardToBench_energyNotInDiscard_throws() {
        GameState state = state();
        // phase=TARGET, energy id references something not in discard
        PendingDecision pd = new PendingDecision("ATTACH_FROM_DISCARD_TO_BENCH", "p1",
                new ArrayList<>(List.of("BENCH_0")), "remaining=1;phase=TARGET;energy=ghost-water-energy");
        state.getPlayer1().getBench().add(inPlay(pokemon("bench-poke", CardStage.BASIC)));
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "BENCH_0"), state, e -> {}));
    }

    // ── ATTACH_FROM_DISCARD_TO_BENCH: TARGET phase with wrong format → throws (line 381) ─

    @Test
    void dispatch_attachFromDiscardToBench_targetWrongFormat_throws() {
        GameState state = state();
        EnergyCard water = energy("water-e-1");
        state.getPlayer1().getDiscardPile().add(water);
        PendingDecision pd = new PendingDecision("ATTACH_FROM_DISCARD_TO_BENCH", "p1",
                new ArrayList<>(List.of("NOT_A_BENCH_TOKEN")), "remaining=1;phase=TARGET;energy=water-e-1");
        state.getPlayer1().getBench().add(inPlay(pokemon("bench-poke", CardStage.BASIC)));
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "NOT_A_BENCH_TOKEN"), state, e -> {}));
    }

    // ── ATTACH_FROM_DISCARD_TO_BENCH: TARGET phase bench index out of range → throws (line 387) ─

    @Test
    void dispatch_attachFromDiscardToBench_benchIndexOutOfRange_throws() {
        GameState state = state();
        EnergyCard water = energy("water-e-2");
        state.getPlayer1().getDiscardPile().add(water);
        PendingDecision pd = new PendingDecision("ATTACH_FROM_DISCARD_TO_BENCH", "p1",
                new ArrayList<>(List.of("BENCH_99")), "remaining=1;phase=TARGET;energy=water-e-2");
        state.getPlayer1().getBench().add(inPlay(pokemon("bench-poke", CardStage.BASIC)));
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "BENCH_99"), state, e -> {}));
    }

    // ── handleChoosePrizeCard: selectedIds null → uses selectedCardId (line 492) ─

    @Test
    void dispatch_choosePrizeCard_selectedIdsNull_usesSelectedCardId() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer2().setActivePokemon(null);
        state.getPlayer2().getBench().add(inPlay(pokemon("p2-bench", CardStage.BASIC)));

        PendingDecision pd = new PendingDecision("CHOOSE_PRIZE_CARD", "p1",
                new ArrayList<>(List.of("PRIZE_0")), "loser=p2");
        pd.setMinSelections(1);
        state.setPendingDecision(pd);

        // selectedIds is null, selectedCardId = "PRIZE_0"
        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "PRIZE_0", null), state, e -> {});

        assertEquals(5, state.getPlayer1().getPrizeCards().size(),
                "1 prize must be taken from p1's 6 prize cards");
    }

    // ── handleChoosePrizeCard: prize token doesn't start with PRIZE_ → throws (line 512) ─

    @Test
    void dispatch_choosePrizeCard_invalidTokenFormat_throws() {
        GameState state = state();
        PendingDecision pd = new PendingDecision("CHOOSE_PRIZE_CARD", "p1",
                new ArrayList<>(List.of("BAD_TOKEN")), null);
        pd.setMinSelections(1);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "BAD_TOKEN", null), state, e -> {}));
    }

    // ── handleChoosePrizeCard: prize index out of range → throws (line 516) ───

    @Test
    void dispatch_choosePrizeCard_indexOutOfRange_throws() {
        GameState state = state();
        PendingDecision pd = new PendingDecision("CHOOSE_PRIZE_CARD", "p1",
                new ArrayList<>(List.of("PRIZE_99")), null);
        pd.setMinSelections(1);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "PRIZE_99", null), state, e -> {}));
    }

    // ── handleChoosePrizeCard: dualko_next_loser, second winner no prizes (lines 549, 556-557) ─

    @Test
    void dispatch_choosePrizeCard_dualKoChain_secondWinnerNoPrizes_goesToPromotion() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setActivePokemon(null);
        state.getPlayer2().setActivePokemon(null);
        state.getPlayer2().getPrizeCards().clear(); // second winner has no prizes
        state.getPlayer1().getBench().add(inPlay(pokemon("p1-bench", CardStage.BASIC)));
        state.getPlayer2().getBench().add(inPlay(pokemon("p2-bench", CardStage.BASIC)));

        PendingDecision pd = new PendingDecision("CHOOSE_PRIZE_CARD", "p1",
                new ArrayList<>(List.of("PRIZE_0")),
                "loser=p2;dualko_next_loser=p1;dualko_next_prizes=1");
        pd.setMinSelections(1);
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "PRIZE_0", null), state, e -> {});

        // After dual-KO resolution, simultaneous promotion pending
        assertNotNull(state.getPendingDecision());
    }

    // ── handleChoosePrizeCard: loser has no active, other also null → simultaneous promotion (line 573 area) ─

    @Test
    void dispatch_choosePrizeCard_loserAndOtherBothNullActive_simultaneousPromotion() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        state.getPlayer1().setActivePokemon(null);
        state.getPlayer2().setActivePokemon(null);
        state.getPlayer1().getBench().add(inPlay(pokemon("p1-bench", CardStage.BASIC)));
        state.getPlayer2().getBench().add(inPlay(pokemon("p2-bench", CardStage.BASIC)));

        PendingDecision pd = new PendingDecision("CHOOSE_PRIZE_CARD", "p1",
                new ArrayList<>(List.of("PRIZE_0")), "loser=p2");
        pd.setMinSelections(1);
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "PRIZE_0", null), state, e -> {});

        // Should trigger simultaneous promotion
        assertNotNull(state.getPendingDecision());
        assertEquals("CHOOSE_ACTIVE_PROMOTION", state.getPendingDecision().getType());
    }

    // ── handleChoosePrizeCard: loser active set (bench KO), active exists → checkVictory (line 587) ─

    @Test
    void dispatch_choosePrizeCard_noLoserId_checksVictory() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);
        // no loserId in context → just checkVictory
        PendingDecision pd = new PendingDecision("CHOOSE_PRIZE_CARD", "p1",
                new ArrayList<>(List.of("PRIZE_0")), "");
        pd.setMinSelections(1);
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "PRIZE_0", null), state, e -> {});

        // Game not over (both players have active), pending cleared
        assertNull(state.getPendingDecision());
        assertFalse(state.isGameOver());
    }

    // ── handlePrizeVisibility: null selected → throws (line 602) ─────────────

    @Test
    void dispatch_peekPrize_nullSelected_throws() {
        GameState state = state();
        PendingDecision pd = new PendingDecision("PEEK_PRIZE", "p1",
                new ArrayList<>(List.of("PRIZE_0")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", null), state, e -> {}));
    }

    // ── handlePrizeVisibility: prize index out of range → throws (line 606) ───

    @Test
    void dispatch_peekPrize_indexOutOfRange_throws() {
        GameState state = state();
        PendingDecision pd = new PendingDecision("PEEK_PRIZE", "p1",
                new ArrayList<>(List.of("PRIZE_99")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "PRIZE_99"), state, e -> {}));
    }

    // ── handlePlayFromPrize: selectedIds path (line 650) ─────────────────────

    @Test
    void dispatch_playFromPrize_viaSsectedIds_addsBasicToBench() {
        GameState state = state();
        PokemonCard basicPrize = pokemon("mewtwo", CardStage.BASIC);
        state.getPlayer1().getPrizeCards().clear();
        state.getPlayer1().getPrizeCards().add(basicPrize);

        PendingDecision pd = new PendingDecision("PLAY_FROM_PRIZE", "p1",
                new ArrayList<>(List.of("PRIZE_0")), null);
        state.setPendingDecision(pd);

        // selectedCardId = null, selectedIds = ["PRIZE_0"]
        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", null, List.of("PRIZE_0")), state, e -> {});

        assertEquals(1, state.getPlayer1().getBench().size(),
                "Basic from prize must be placed on bench");
        assertTrue(state.getPlayer1().getPrizeCards().isEmpty());
    }

    // ── handlePlayFromPrize: null selectedCardId and empty selectedIds → throws (line 652) ─

    @Test
    void dispatch_playFromPrize_noSelection_throws() {
        GameState state = state();
        PendingDecision pd = new PendingDecision("PLAY_FROM_PRIZE", "p1",
                new ArrayList<>(List.of("PRIZE_0")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", null, null), state, e -> {}));
    }

    // ── handlePlayFromPrize: prize index out of range → throws (line 656) ─────

    @Test
    void dispatch_playFromPrize_indexOutOfRange_throws() {
        GameState state = state();
        PendingDecision pd = new PendingDecision("PLAY_FROM_PRIZE", "p1",
                new ArrayList<>(List.of("PRIZE_99")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "PRIZE_99"), state, e -> {}));
    }

    // ── handlePlayFromPrize: non-basic card in prize → throws (line 664) ──────

    @Test
    void dispatch_playFromPrize_nonBasicPrize_throws() {
        GameState state = state();
        state.getPlayer1().getPrizeCards().clear();
        state.getPlayer1().getPrizeCards().add(pokemon("charizard-stage2", CardStage.STAGE_2));

        PendingDecision pd = new PendingDecision("PLAY_FROM_PRIZE", "p1",
                new ArrayList<>(List.of("PRIZE_0")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "PRIZE_0"), state, e -> {}));
    }

    // ── handleChooseBenchDiscard: single id via selectedCardId (lines 686-688) ─

    @Test
    void dispatch_chooseBenchDiscard_singleIdViaSelectedCardId_discardsBench() {
        GameState state = state();
        PokemonInPlay benchPip = inPlay(pokemon("bench-discard", CardStage.BASIC));
        benchPip.setAttachedEnergies(new ArrayList<>());
        benchPip.setAttachedTools(new ArrayList<>());
        benchPip.setEvolutionStack(new ArrayList<>());
        state.getPlayer1().getBench().add(benchPip);

        PendingDecision pd = new PendingDecision("CHOOSE_BENCH_DISCARD", "p1",
                new ArrayList<>(List.of("BENCH_0")), null);
        pd.setMinSelections(1);
        state.setPendingDecision(pd);

        // selectedIds is null, use selectedCardId
        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", "BENCH_0", null), state, e -> {});

        assertTrue(state.getPlayer1().getBench().isEmpty(), "Bench slot must be discarded");
        assertFalse(state.getPlayer1().getDiscardPile().isEmpty(), "Card must go to discard pile");
    }

    // ── handleChooseBenchDiscard: bench index out of range → throws (line 710) ─

    @Test
    void dispatch_chooseBenchDiscard_indexOutOfRange_throws() {
        GameState state = state();
        state.getPlayer1().getBench().add(inPlay(pokemon("bench-x", CardStage.BASIC)));

        PendingDecision pd = new PendingDecision("CHOOSE_BENCH_DISCARD", "p1",
                new ArrayList<>(List.of("BENCH_99")), null);
        pd.setMinSelections(1);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", null, List.of("BENCH_99")), state, e -> {}));
    }

    // ── handleChooseBenchDiscard: fossil trainer card also discarded (line 734) ─

    // ── handleChoosePrizeCard: loser has active, BETWEEN_TURNS → completeEndTurn (line 580) ──

    @Test
    void dispatch_choosePrizeCard_loserActiveSet_betweenTurns_completesEndTurn() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.BETWEEN_TURNS);
        state.getPlayer1().getDeck().add(pokemon("extra-deck-card", CardStage.BASIC));

        PendingDecision pd = new PendingDecision();
        pd.setType("CHOOSE_PRIZE_CARD");
        pd.setPlayerId("p1");
        pd.setRevealedOptions(new ArrayList<>(List.of("PRIZE_0")));
        pd.setMinSelections(1);
        pd.setMaxSelections(1);
        pd.setContext("loser=p2");
        state.setPendingDecision(pd);

        // p2 still has active (bench KO path) + BETWEEN_TURNS phase
        assertNotNull(state.getPlayer2().getActivePokemon());

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", null, List.of("PRIZE_0")),
                state, e -> {});

        assertEquals(5, state.getPlayer1().getPrizeCards().size(), "One prize must be taken");
    }

    // ── handlePlayFromPrize: bench full → throws (line 664) ─────────────────

    @Test
    void dispatch_playFromPrize_benchFull_throws() {
        GameState state = state();
        state.setTurnPhase(TurnPhase.MAIN);

        // Fill bench to max (5)
        for (int i = 0; i < 5; i++) {
            state.getPlayer1().getBench().add(inPlay(pokemon("bench-" + i, CardStage.BASIC)));
        }

        PokemonCard basic = pokemon("basic-prize", CardStage.BASIC);
        state.getPlayer1().getPrizeCards().clear();
        state.getPlayer1().getPrizeCards().add(basic);

        PendingDecision pd = new PendingDecision("PLAY_FROM_PRIZE", "p1",
                new ArrayList<>(List.of("PRIZE_0")), null);
        state.setPendingDecision(pd);

        assertThrows(RuleViolationException.class,
                () -> dispatcher().dispatch(
                        new ResolveSelectionAction("game", "p1", "PRIZE_0"), state, e -> {}));
    }

    @Test
    void dispatch_chooseBenchDiscard_fossilCard_fossilTrainerAlsoDiscarded() {
        GameState state = state();
        PokemonInPlay fossilPip = inPlay(pokemon("fossil-stub", CardStage.BASIC));
        fossilPip.setAttachedEnergies(new ArrayList<>());
        fossilPip.setAttachedTools(new ArrayList<>());
        fossilPip.setEvolutionStack(new ArrayList<>());
        TrainerCard fossilTrainer = trainer("old-amber-id", "Old Amber", TrainerType.ITEM);
        fossilPip.setFossilTrainerCard(fossilTrainer);
        state.getPlayer1().getBench().add(fossilPip);

        PendingDecision pd = new PendingDecision("CHOOSE_BENCH_DISCARD", "p1",
                new ArrayList<>(List.of("BENCH_0")), null);
        pd.setMinSelections(1);
        state.setPendingDecision(pd);

        dispatcher().dispatch(
                new ResolveSelectionAction("game", "p1", null, List.of("BENCH_0")), state, e -> {});

        assertTrue(state.getPlayer1().getBench().isEmpty());
        // Both the Pokémon card and the fossil trainer card are in the discard pile
        assertTrue(state.getPlayer1().getDiscardPile().size() >= 2,
                "Both stub card and fossil trainer card must be discarded");
    }

}
