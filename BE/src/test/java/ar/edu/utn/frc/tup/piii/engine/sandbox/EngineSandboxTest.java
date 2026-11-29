package ar.edu.utn.frc.tup.piii.engine.sandbox;

import ar.edu.utn.frc.tup.piii.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.engine.actions.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.actions.EndTurnAction;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.setup.GameSetup;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.WeaknessResistance;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Exploration harness — not part of the C4 checkpoint test suite.
 * Each @Test runs a full mini-scenario and prints the resulting game state and
 * events to stdout. Run with:
 *
 *   mvnw.cmd -Dtest=EngineSandboxTest test
 *
 * Use it to feel how the engine reacts to real action sequences without
 * standing up Postgres or Swagger.
 */
class EngineSandboxTest {

    @Test
    @DisplayName("1) Setup inspection — createGame and dump board")
    void scenario1_setupInspection() {
        GameEngine engine = new GameEngine();
        List<GameEvent> events = new ArrayList<>();

        GameState state = engine.createGame("sandbox-1", "alice", "bob",
                buildSimpleDeck("alice"), buildSimpleDeck("bob"), events::add);

        section("scenario 1 — initial board after createGame");
        dumpState(state);
        dumpEvents(events);

        assertNotNull(state.getPlayer1().getActivePokemon(), "alice must have an active");
        assertNotNull(state.getPlayer2().getActivePokemon(), "bob must have an active");
        assertEquals(6, state.getPlayer1().getPrizeCards().size());
        assertEquals(6, state.getPlayer2().getPrizeCards().size());
    }

    @Test
    @DisplayName("2) First player cannot attack on their first turn")
    void scenario2_firstPlayerCannotAttackFirstTurn() {
        GameEngine engine = new GameEngine();
        List<GameEvent> events = new ArrayList<>();
        GameState state = engine.createGame("sandbox-2", "alice", "bob",
                buildSimpleDeck("alice"), buildSimpleDeck("bob"), events::add);

        String firstPlayer = state.getCurrentPlayerId();
        section("scenario 2 — first player " + firstPlayer + " attempts to attack on turn 1");

        // Ensure the active has enough energy by attaching it directly (bypass MAIN-phase rules)
        attachEnergyDirectly(state, firstPlayer, "Lightning");

        RuleViolationException ex = assertThrows(RuleViolationException.class,
                () -> engine.applyAction(state, new AttackAction("sandbox-2", firstPlayer, 0, null, null), events::add));

        System.out.println("Rejected as expected: " + ex.getMessage());
    }

    @Test
    @DisplayName("3) Basic attack flow on turn 2 — damage counters land on defender")
    void scenario3_basicAttackOnSecondTurn() {
        GameEngine engine = new GameEngine();
        List<GameEvent> events = new ArrayList<>();
        GameState state = engine.createGame("sandbox-3", "alice", "bob",
                buildSimpleDeck("alice"), buildSimpleDeck("bob"), events::add);

        String firstPlayer = state.getCurrentPlayerId();
        String secondPlayer = opponentOf(state, firstPlayer);

        // First player ends their turn → second player's draw + main phase
        state = engine.applyAction(state, new EndTurnAction("sandbox-3", firstPlayer), events::add);
        assertEquals(secondPlayer, state.getCurrentPlayerId(), "turn should pass to second player");

        // Make sure the active has energy for the cheap attack
        attachEnergyDirectly(state, secondPlayer, "Lightning");

        PokemonInPlay defender = getPlayer(state, firstPlayer).getActivePokemon();
        int defenderCountersBefore = defender.getDamageCounters();

        events.clear();
        state = engine.applyAction(state, new AttackAction("sandbox-3", secondPlayer, 0, null, null), events::add);

        section("scenario 3 — second player attacks, then turn ends");
        dumpState(state);
        dumpEvents(events);

        assertTrue(defender.getDamageCounters() > defenderCountersBefore, "defender should have taken damage");
    }

    @Test
    @DisplayName("4) Knockout flow — defender at 1 HP from KO, attack lands, prize awarded, bench promoted")
    void scenario4_knockoutTriggersPrizeAndPromotion() {
        GameEngine engine = new GameEngine();
        List<GameEvent> events = new ArrayList<>();
        GameState state = engine.createGame("sandbox-4", "alice", "bob",
                buildSimpleDeck("alice"), buildSimpleDeck("bob"), events::add);

        String firstPlayer = state.getCurrentPlayerId();
        String secondPlayer = opponentOf(state, firstPlayer);

        state = engine.applyAction(state, new EndTurnAction("sandbox-4", firstPlayer), events::add);
        attachEnergyDirectly(state, secondPlayer, "Lightning");
        attachEnergyDirectly(state, secondPlayer, "Water"); // cover Squirtle (Water) or Pikachu (Lightning)

        // Pre-damage the defender so the next attack KOs it (60 HP → 5 counters → 10 more damage = KO)
        PokemonInPlay defender = getPlayer(state, firstPlayer).getActivePokemon();
        defender.setDamageCounters(5);
        String benchBeforeName = getPlayer(state, firstPlayer).getBench().isEmpty()
                ? "(none)" : getPlayer(state, firstPlayer).getBench().get(0).getCard().getName();
        int prizesBefore = getPlayer(state, secondPlayer).getPrizeCards().size();

        events.clear();
        state = engine.applyAction(state, new AttackAction("sandbox-4", secondPlayer, 0, null, null), events::add);

        section("scenario 4 — KO landed by " + secondPlayer);
        System.out.println("Bench top before KO: " + benchBeforeName);
        System.out.println("Active after KO:    " +
                (getPlayer(state, firstPlayer).getActivePokemon() == null
                        ? "(none)"
                        : getPlayer(state, firstPlayer).getActivePokemon().getCard().getName()));
        System.out.println("Prizes remaining for attacker: "
                + getPlayer(state, secondPlayer).getPrizeCards().size()
                + " (was " + prizesBefore + ")");
        dumpEvents(events);
    }

    @Test
    @DisplayName("5) Sudden death — KnockoutResolver re-builds the board with 1 prize each")
    void scenario5_suddenDeathRestartsBoard() {
        // Build a state where the next KO causes both players to win simultaneously.
        // alice: 1 prize remaining, will take it via this KO → empties prizes.
        // bob: 0 prizes (already collected), active is KO'd with no bench → field empty.
        GameState state = new GameState();
        state.setStatus(ar.edu.utn.frc.tup.piii.engine.enums.GameStatus.ACTIVE);
        state.setGameId("sandbox-5");
        state.setTurn(5);
        state.setCurrentPlayerId("alice");
        state.setRngSeed(99L);
        state.setPlayer1(suddenDeathPlayer("alice", 1));
        state.setPlayer2(suddenDeathPlayer("bob", 0));

        List<GameEvent> events = new ArrayList<>();
        KnockoutResolver resolver = new KnockoutResolver(
                new VictoryConditionChecker(),
                new GameSetup(new CoinFlipper()));

        section("scenario 5 — sudden death before");
        dumpState(state);

        boolean ended = resolver.resolveKnockout(state, "bob", events::add);

        section("scenario 5 — after KO (prize selection pending)");
        System.out.println("Resolver returned ended=" + ended + " (expected false)");
        System.out.println("state.gameOver=" + state.isGameOver() + " (expected false)");

        // With async prize flow: CHOOSE_PRIZE_CARD pending for alice (1 prize remaining)
        assertFalse(ended, "resolveKnockout returns false while prize selection is pending");
        assertFalse(state.isGameOver(), "game must not be over while prize selection is pending");
        ar.edu.utn.frc.tup.piii.engine.state.PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd, "CHOOSE_PRIZE_CARD must be pending");
        assertEquals("CHOOSE_PRIZE_CARD", pd.getType());

        // Simulate alice selecting her last prize card
        state.getPlayer1().getHand().addAll(state.getPlayer1().getPrizeCards());
        state.getPlayer1().getPrizeCards().clear();
        state.setPendingDecision(null);

        // Now alice has 0 prizes; bob has 0 prizes + no active (was null'd by KO)
        // Call promoteOrAsk for bob → no bench → checkVictoryFinal → sudden death fires
        resolver.promoteOrAsk(state, state.getPlayer2(), events::add);

        section("scenario 5 — sudden death after resetForSuddenDeath");
        System.out.println("state.gameOver=" + state.isGameOver() + " (expected false)");
        System.out.println("state.suddenDeathRestarted=" + state.isSuddenDeathRestarted() + " (expected true)");
        dumpState(state);
        dumpEvents(events);

        assertFalse(state.isGameOver());
        assertEquals(1, state.getPlayer1().getPrizeCards().size());
        assertEquals(1, state.getPlayer2().getPrizeCards().size());
        assertNotNull(state.getPlayer1().getActivePokemon());
        assertNotNull(state.getPlayer2().getActivePokemon());
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private void section(String title) {
        System.out.println();
        System.out.println("══ " + title + " ══");
    }

    private void dumpState(GameState state) {
        System.out.println("turn=" + state.getTurn() + " phase=" + state.getTurnPhase()
                + " current=" + state.getCurrentPlayerId()
                + " rngSeed=" + state.getRngSeed());
        dumpPlayer(state.getPlayer1());
        dumpPlayer(state.getPlayer2());
    }

    private void dumpPlayer(GameState.PlayerState p) {
        String active = p.getActivePokemon() == null
                ? "(none)"
                : p.getActivePokemon().getCard().getName()
                  + " [counters=" + p.getActivePokemon().getDamageCounters()
                  + ", energies=" + p.getActivePokemon().getAttachedEnergies().size() + "]";
        System.out.println("  " + p.getPlayerId()
                + " first=" + p.isFirstPlayer()
                + " hand=" + p.getHand().size()
                + " deck=" + p.getDeck().size()
                + " discard=" + p.getDiscardPile().size()
                + " prizes=" + p.getPrizeCards().size()
                + " bench=" + p.getBench().size()
                + " active=" + active);
    }

    private void dumpEvents(List<GameEvent> events) {
        if (events.isEmpty()) {
            System.out.println("  (no events)");
            return;
        }
        System.out.println("  events:");
        events.forEach(e -> System.out.println("    " + e.getClass().getSimpleName() + " " + e));
    }

    private GameState.PlayerState getPlayer(GameState state, String playerId) {
        return state.getPlayer1().getPlayerId().equals(playerId) ? state.getPlayer1() : state.getPlayer2();
    }

    private String opponentOf(GameState state, String playerId) {
        return state.getPlayer1().getPlayerId().equals(playerId)
                ? state.getPlayer2().getPlayerId()
                : state.getPlayer1().getPlayerId();
    }

    /** Attaches an energy directly to the active without going through MAIN-phase rules. */
    private void attachEnergyDirectly(GameState state, String playerId, String energyType) {
        getPlayer(state, playerId).getActivePokemon()
                .getAttachedEnergies().add(basicEnergy(energyType));
    }

    // ── Card builders ──────────────────────────────────────────────────────

    private List<Card> buildSimpleDeck(String ownerTag) {
        // 24 cards: enough to setup + 6 prizes + small hand without mulligans.
        // All basics so mulligan loop never trips during sandbox runs.
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            deck.add(pikachu(ownerTag + "-pika-" + i));
        }
        for (int i = 0; i < 8; i++) {
            deck.add(squirtle(ownerTag + "-squi-" + i));
        }
        for (int i = 0; i < 8; i++) {
            deck.add(basicEnergy("Lightning"));
        }
        return deck;
    }

    private PokemonCard pikachu(String id) {
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName("Pikachu");
        card.setSupertype("Pokémon");
        card.setHp(60);
        card.setStage(CardStage.BASIC);
        card.setTypes(List.of("Lightning"));
        Attack quickAttack = new Attack("Quick Attack", "20", List.of("Lightning"), "");
        card.setAttacks(List.of(quickAttack));
        WeaknessResistance weak = new WeaknessResistance();
        weak.setType("Fighting");
        weak.setValue("×2");
        card.setWeaknesses(List.of(weak));
        card.setRetreatCost(List.of("Colorless"));
        return card;
    }

    private PokemonCard squirtle(String id) {
        PokemonCard card = new PokemonCard();
        card.setId(id);
        card.setName("Squirtle");
        card.setSupertype("Pokémon");
        card.setHp(50);
        card.setStage(CardStage.BASIC);
        card.setTypes(List.of("Water"));
        Attack bubble = new Attack("Bubble", "10", List.of("Water"), "");
        card.setAttacks(List.of(bubble));
        card.setRetreatCost(List.of("Colorless"));
        return card;
    }

    private EnergyCard basicEnergy(String typeName) {
        EnergyCard energy = new EnergyCard();
        energy.setId("energy-" + typeName.toLowerCase() + "-" + System.nanoTime());
        energy.setName(typeName + " Energy");
        energy.setSupertype("Energy");
        return energy;
    }

    // ── Sudden death builders ──────────────────────────────────────────────

    private GameState.PlayerState suddenDeathPlayer(String id, int prizeCount) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(id);
        player.setHand(new ArrayList<>());
        player.setDiscardPile(new ArrayList<>());
        player.setBench(new ArrayList<>());
        List<Card> prizes = new ArrayList<>();
        for (int i = 0; i < prizeCount; i++) {
            prizes.add(squirtle(id + "-prize-" + i));
        }
        player.setPrizeCards(prizes);
        PokemonInPlay active = new PokemonInPlay();
        active.setCard(squirtle(id + "-active"));
        player.setActivePokemon(active);
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            deck.add(squirtle(id + "-deck-" + i));
        }
        player.setDeck(deck);
        return player;
    }

}
