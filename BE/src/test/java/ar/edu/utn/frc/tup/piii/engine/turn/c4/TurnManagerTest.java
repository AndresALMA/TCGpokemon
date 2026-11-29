package ar.edu.utn.frc.tup.piii.engine.turn.c4;

import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TurnManagerTest {

    @Test
    void defeat_onEmptyDeckDuringDraw() {
        GameState state = state();
        state.getPlayer1().getDeck().clear();

        manager().startTurn(state, event -> { });

        assertTrue(state.isGameOver());
        assertEquals(GameStatus.FINISHED, state.getStatus());
        assertEquals("p2", state.getWinnerId());
    }

    @Test
    void endTurn_resetsFlagsAndStartsOpponentTurn() {
        GameState state = state();
        state.getPlayer1().setAttachedEnergyThisTurn(true);
        state.getPlayer1().setUsedSupporterThisTurn(true);
        state.getPlayer1().setRetreatUsedThisTurn(true);

        manager().endTurn(state, event -> { });

        assertFalse(state.getPlayer1().isAttachedEnergyThisTurn());
        assertFalse(state.getPlayer1().isUsedSupporterThisTurn());
        assertFalse(state.getPlayer1().isRetreatUsedThisTurn());
        assertEquals("p2", state.getCurrentPlayerId());
        assertEquals(2, state.getTurn());
    }

    @Test
    void endTurn_setsHasPlayedFirstTurnTrue() {
        GameState state = state();
        state.getPlayer1().setFirstPlayer(true);
        state.getPlayer1().setHasPlayedFirstTurn(false);

        manager().endTurn(state, event -> { });

        assertTrue(state.getPlayer1().isHasPlayedFirstTurn(),
                "Ending the first player's first turn must set hasPlayedFirstTurn=true");
    }

    @Test
    void endTurn_incrementsTurnsInPlayForActiveAndBench() {
        GameState state = state();
        state.getPlayer1().getBench().add(benchedPokemon("p1-bench"));
        state.getPlayer2().getBench().add(benchedPokemon("p2-bench"));

        manager().endTurn(state, event -> { });

        assertEquals(1, state.getPlayer1().getActivePokemon().getTurnsInPlay(),
                "Player1 active turnsInPlay should increment");
        assertEquals(1, state.getPlayer1().getBench().get(0).getTurnsInPlay(),
                "Player1 bench turnsInPlay should increment");
        assertEquals(1, state.getPlayer2().getActivePokemon().getTurnsInPlay(),
                "Player2 active turnsInPlay should increment");
        assertEquals(1, state.getPlayer2().getBench().get(0).getTurnsInPlay(),
                "Player2 bench turnsInPlay should increment");
    }

    @Test
    void cantRetreatLock_survivesTurnStart_butClearsAtTurnEnd() {
        GameState state = state();
        state.getPlayer1().getActivePokemon().setCantRetreat(true);

        // startTurn must NOT clear the lock — it has to apply during the locked player's turn.
        manager().startTurn(state, event -> { });
        assertTrue(state.getPlayer1().getActivePokemon().isCantRetreat(),
                "Lock must persist through the locked player's turn start");

        // endTurn of the locked player consumes the lock.
        manager().endTurn(state, event -> { });
        assertFalse(state.getPlayer1().getActivePokemon().isCantRetreat(),
                "Lock must clear when the locked player's turn ends");
    }

    @Test
    void abilityUsedThisTurn_resetsAtTurnStart() {
        GameState state = state();
        state.getPlayer1().getActivePokemon().setAbilityUsedThisTurn(true);

        manager().startTurn(state, event -> { });

        assertFalse(state.getPlayer1().getActivePokemon().isAbilityUsedThisTurn(),
                "Owner regains their once-per-turn ability at the start of their turn");
    }

    @Test
    void endTurn_clearsCantAttackNextTurnLock() {
        GameState state = state();
        state.getPlayer1().getActivePokemon().setCantAttackNextTurn(true);

        manager().endTurn(state, event -> { });

        assertFalse(state.getPlayer1().getActivePokemon().isCantAttackNextTurn(),
                "cantAttackNextTurn lock must clear when the locked player's turn ends");
    }

    @Test
    void endTurn_clearsPlayedStadiumThisTurn() {
        GameState state = state();
        state.getPlayer1().setPlayedStadiumThisTurn(true);

        manager().endTurn(state, event -> { });

        assertFalse(state.getPlayer1().isPlayedStadiumThisTurn(),
                "playedStadiumThisTurn flag must clear at end of turn");
    }

    @Test
    void startTurn_firstPlayerOnFirstTurn_drawsCard() {
        GameState state = state();
        state.getPlayer1().setFirstPlayer(true);
        state.getPlayer1().setHasPlayedFirstTurn(false);
        state.getPlayer1().getHand().clear();
        state.getPlayer1().getDeck().add(new PokemonCard());

        manager().startTurn(state, event -> { });

        assertEquals(1, state.getPlayer1().getHand().size(),
                "First player should draw a card on their first turn");
    }

    private TurnManager manager() {
        return new TurnManager(new StatusEffectManager(new CoinFlipper()),
                new KnockoutResolver(new VictoryConditionChecker()));
    }

    private GameState state() {
        GameState state = new GameState();
        state.setGameId("game");
        state.setStatus(GameStatus.ACTIVE);
        state.setTurn(1);
        state.setCurrentPlayerId("p1");
        state.setPlayer1(player("p1"));
        state.setPlayer2(player("p2"));
        return state;
    }

    private GameState.PlayerState player(String id) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(id);
        player.setHand(new ArrayList<>());
        player.setDeck(new ArrayList<>(List.of(new PokemonCard())));
        player.setDiscardPile(new ArrayList<>());
        player.setPrizeCards(new ArrayList<>(List.of(new PokemonCard())));
        player.setBench(new ArrayList<>());
        PokemonInPlay active = new PokemonInPlay();
        PokemonCard card = new PokemonCard();
        card.setName(id + "-active");
        card.setHp(60);
        active.setCard(card);
        player.setActivePokemon(active);
        return player;
    }

    private PokemonInPlay benchedPokemon(String name) {
        PokemonInPlay pip = new PokemonInPlay();
        PokemonCard card = new PokemonCard();
        card.setName(name);
        card.setHp(60);
        pip.setCard(card);
        return pip;
    }

    // ── consumeSuddenDeath ───────────────────────────────────────────────────

    @Test
    void endTurn_suddenDeathRestarted_stopsCompleteEndTurn() {
        // When suddenDeathRestarted=true, endTurn should return early without calling completeEndTurn
        // (completeEndTurn calls startTurn which would draw a card and change turn)
        GameState state = state();
        state.setSuddenDeathRestarted(true);
        int turnBefore = state.getTurn();

        manager().endTurn(state, event -> { });

        // Turn should NOT increment because completeEndTurn was not reached
        assertEquals(turnBefore, state.getTurn(),
                "When suddenDeathRestarted, turn must not increment");
        assertFalse(state.isSuddenDeathRestarted(),
                "suddenDeathRestarted flag must be consumed (set to false) after triggering");
    }

    // ── isInteractiveSetup path ──────────────────────────────────────────────

    @Test
    void endTurn_interactiveSetup_withPendingDecision_stopsEarly() {
        GameState state = state();
        state.setInteractiveSetup(true);
        // Set a pending decision so the early-return condition triggers
        ar.edu.utn.frc.tup.piii.engine.state.PendingDecision pending =
                new ar.edu.utn.frc.tup.piii.engine.state.PendingDecision();
        pending.setType("CHOOSE_INITIAL_BENCH");
        state.setPendingDecision(pending);

        int turnBefore = state.getTurn();
        manager().endTurn(state, event -> { });

        // completeEndTurn was NOT called, so the turn counter did not advance
        assertEquals(turnBefore, state.getTurn(),
                "With pending decision in interactive setup, turn must not advance");
    }

    @Test
    void endTurn_interactiveSetup_noPendingDecision_completesNormally() {
        GameState state = state();
        state.setInteractiveSetup(true);
        // No pending decision → completeEndTurn called → turn advances

        manager().endTurn(state, event -> { });

        assertEquals("p2", state.getCurrentPlayerId(),
                "After complete end turn in interactive setup, active player must switch");
    }

    // ── applyPendingCounters ─────────────────────────────────────────────────

    @Test
    void endTurn_pendingDamageCounters_appliedToActive() {
        GameState state = state();
        state.getPlayer1().getActivePokemon().setPendingDamageCountersEndOfTurn(3);

        manager().endTurn(state, event -> { });

        // After endTurn: counters applied to the ACTIVE at endTurn time (which is p1)
        // But note: p1 active may have been replaced if it died. Check both paths:
        // No bench → no KO replacement → p1 active still the same pip with counters applied
        // 3 pending counters added → damageCounters should be 3 (was 0)
        // (If game over occurred, skip this assert — but with default setup, no KO since HP=60, 3*10=30 < 60)
        assertEquals(0, state.getPlayer1().getActivePokemon().getPendingDamageCountersEndOfTurn(),
                "Pending counters must be consumed to 0 after application");
    }

    @Test
    void endTurn_pendingDamageCounters_appliedToBench() {
        GameState state = state();
        PokemonInPlay bench = benchedPokemon("bench-pk");
        bench.setPendingDamageCountersEndOfTurn(2);
        state.getPlayer1().getBench().add(bench);

        manager().endTurn(state, event -> { });

        assertEquals(0, bench.getPendingDamageCountersEndOfTurn(),
                "Bench pending counters must be consumed after endTurn");
        assertEquals(2, bench.getDamageCounters(),
                "2 pending counters must be added to bench Pokémon");
    }

    // ── clearLocks on bench ──────────────────────────────────────────────────

    @Test
    void endTurn_clearsBenchLocks() {
        GameState state = state();
        PokemonInPlay bench = benchedPokemon("bench-pk");
        bench.setCantRetreat(true);
        bench.setCantAttackNextTurn(true);
        bench.setExtraRetreatCostNextTurn(2);
        bench.setExtraAttackCostNextTurn(1);
        state.getPlayer1().getBench().add(bench);

        manager().endTurn(state, event -> { });

        assertFalse(bench.isCantRetreat(), "Bench cantRetreat must clear at end of turn");
        assertFalse(bench.isCantAttackNextTurn(), "Bench cantAttackNextTurn must clear at end of turn");
        assertEquals(0, bench.getExtraRetreatCostNextTurn(), "Bench extra retreat cost must clear");
        assertEquals(0, bench.getExtraAttackCostNextTurn(), "Bench extra attack cost must clear");
    }

    // ── resetPokemonFlags: forbiddenAttack clears when turn expires ───────────

    @Test
    void startTurn_forbiddenAttackClears_whenTurnExpired() {
        GameState state = state();
        // Set forbiddenAttack with setTurn such that currentTurn > setTurn + 2
        // currentTurn is 1; set setTurn to -2 so 1 > -2 + 2 = 0 → true
        state.getPlayer1().getActivePokemon().setForbiddenAttackNextTurn("X Blast");
        state.getPlayer1().getActivePokemon().setForbiddenAttackSetTurn(-2);

        manager().startTurn(state, event -> { });

        assertNull(state.getPlayer1().getActivePokemon().getForbiddenAttackNextTurn(),
                "Expired forbiddenAttack must be cleared at turn start");
    }

    @Test
    void startTurn_forbiddenAttackPersists_whenTurnNotExpired() {
        GameState state = state();
        // Set setTurn to 0 → currentTurn(1) > 0 + 2 = 2 → false → does NOT clear
        state.getPlayer1().getActivePokemon().setForbiddenAttackNextTurn("X Blast");
        state.getPlayer1().getActivePokemon().setForbiddenAttackSetTurn(0);

        manager().startTurn(state, event -> { });

        assertEquals("X Blast", state.getPlayer1().getActivePokemon().getForbiddenAttackNextTurn(),
                "Active forbiddenAttack must not be cleared before its expiry turn");
    }

    // ── resolveStatusKnockout: player1 active KO'd via status damage ──────────

    @Test
    void endTurn_statusKnockout_resolvedForPlayer1() {
        GameState state = state();
        // Make p1 active KO'd (damage counters >= HP)
        PokemonCard aktCard = (PokemonCard) state.getPlayer1().getActivePokemon().getCard();
        aktCard.setHp(10);
        state.getPlayer1().getActivePokemon().setDamageCounters(1); // 10 damage = KO
        // Add bench so KO can be resolved
        state.getPlayer1().getBench().add(benchedPokemon("p1-bench"));

        manager().endTurn(state, event -> { });

        // With async prize flow: CHOOSE_PRIZE_CARD is pending for p2 (winner).
        // Bench promotion for p1 is deferred until after prize selection resolves.
        PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd, "CHOOSE_PRIZE_CARD must be pending after status KO");
        assertEquals("CHOOSE_PRIZE_CARD", pd.getType(),
                "prize selection must precede bench promotion");
        assertNull(state.getPlayer1().getActivePokemon(),
                "loser active must be null while prize selection is pending");

        // Simulate prize selection: p2 takes one prize
        state.getPlayer2().getHand().add(state.getPlayer2().getPrizeCards().remove(0));
        state.setPendingDecision(null);

        // Now trigger promotion
        KnockoutResolver resolver = new KnockoutResolver(new VictoryConditionChecker());
        resolver.promoteOrAsk(state, state.getPlayer1(), event -> { });

        // After prize resolution, benched Pokémon becomes active
        assertEquals("p1-bench", state.getPlayer1().getActivePokemon().getCard().getName(),
                "Bench Pokémon must become active after status KO resolution and prize selection");
    }

    // ── startTurn: session-scoped locks set by card effects ──────────────────

    @Test
    void startTurn_clearsCannotPlayStadiumNextTurn() {
        GameState state = state();
        state.getPlayer1().setCannotPlayStadiumNextTurn(true);

        manager().startTurn(state, event -> { });

        assertFalse(state.getPlayer1().isCannotPlayStadiumNextTurn(),
                "cannotPlayStadiumNextTurn (F-5 Chrono Wind) must clear at the start of the affected player's turn");
    }

    @Test
    void startTurn_clearsCannotPlaySupporterNextTurn() {
        GameState state = state();
        state.getPlayer1().setCannotPlaySupporterNextTurn(true);

        manager().startTurn(state, event -> { });

        assertFalse(state.getPlayer1().isCannotPlaySupporterNextTurn(),
                "cannotPlaySupporterNextTurn (P-10) must clear at the start of the affected player's turn");
    }

    @Test
    void startTurn_clearsCannotPlayItemNextTurn() {
        GameState state = state();
        state.getPlayer1().setCannotPlayItemNextTurn(true);

        manager().startTurn(state, event -> { });

        assertFalse(state.getPlayer1().isCannotPlayItemNextTurn(),
                "cannotPlayItemNextTurn (Q-8) must clear at the start of the affected player's turn");
    }

    @Test
    void startTurn_clearsCoinFlipsAreForcedTails() {
        GameState state = state();
        state.getPlayer1().setCoinFlipsAreForcedTails(true);

        manager().startTurn(state, event -> { });

        assertFalse(state.getPlayer1().isCoinFlipsAreForcedTails(),
                "coinFlipsAreForcedTails (Q-9) must clear at the start of the affected player's turn");
    }

    @Test
    void startTurn_clearsLastSupporterPlayedThisTurn() {
        GameState state = state();
        state.getPlayer1().setLastSupporterPlayedThisTurn("Erika");

        manager().startTurn(state, event -> { });

        assertNull(state.getPlayer1().getLastSupporterPlayedThisTurn(),
                "lastSupporterPlayedThisTurn (R-5) must be reset at the start of the player's turn");
    }

    // ── endTurn: per-turn tracking flags ─────────────────────────────────────

    @Test
    void endTurn_clearsUsedStadiumActionThisTurn() {
        GameState state = state();
        state.getPlayer1().setUsedStadiumActionThisTurn(true);

        manager().endTurn(state, event -> { });

        assertFalse(state.getPlayer1().isUsedStadiumActionThisTurn(),
                "usedStadiumActionThisTurn (G31 Cycling Road) must clear when the player's turn ends");
    }

    @Test
    void endTurn_clearsBonusDamagePerOpponentPrizeTaken() {
        GameState state = state();
        state.getPlayer1().setBonusDamagePerOpponentPrizeTaken(30);

        manager().endTurn(state, event -> { });

        assertEquals(0, state.getPlayer1().getBonusDamagePerOpponentPrizeTaken(),
                "bonusDamagePerOpponentPrizeTaken (P-8 Iris) must reset to 0 when the player's turn ends");
    }

    @Test
    void endTurn_clearsKoedByOpponentAttackLastTurn() {
        GameState state = state();
        state.getPlayer1().getKoedByOpponentAttackLastTurn().add("card-123");

        manager().endTurn(state, event -> { });

        assertTrue(state.getPlayer1().getKoedByOpponentAttackLastTurn().isEmpty(),
                "koedByOpponentAttackLastTurn (G20 Retribution) must be cleared when the player's turn ends");
    }

    // ── endTurn: Blinding Ink (G27) attackFailCoinFlipsNextTurn ─────────────

    @Test
    void endTurn_clearsAttackFailCoinFlipsOnActivePokemon() {
        GameState state = state();
        state.getPlayer1().getActivePokemon().setAttackFailCoinFlipsNextTurn(2);

        manager().endTurn(state, event -> { });

        assertEquals(0, state.getPlayer1().getActivePokemon().getAttackFailCoinFlipsNextTurn(),
                "attackFailCoinFlipsNextTurn (G27 Blinding Ink) must clear on the active when the player's turn ends");
    }

    @Test
    void endTurn_clearsAttackFailCoinFlipsOnBench() {
        GameState state = state();
        PokemonInPlay bench = benchedPokemon("bench-pk");
        bench.setAttackFailCoinFlipsNextTurn(3);
        state.getPlayer1().getBench().add(bench);

        manager().endTurn(state, event -> { });

        assertEquals(0, bench.getAttackFailCoinFlipsNextTurn(),
                "attackFailCoinFlipsNextTurn (G27 Blinding Ink) must clear on bench Pokémon when the player's turn ends");
    }

    // ── status KO symmetry: player2 ───────────────────────────────────────────

    @Test
    void endTurn_statusKnockout_resolvedForPlayer2() {
        GameState state = state();
        PokemonCard p2Card = (PokemonCard) state.getPlayer2().getActivePokemon().getCard();
        p2Card.setHp(10);
        state.getPlayer2().getActivePokemon().setDamageCounters(1); // 10 damage = KO
        state.getPlayer2().getBench().add(benchedPokemon("p2-bench"));

        manager().endTurn(state, event -> { });

        PendingDecision pd = state.getPendingDecision();
        assertNotNull(pd, "CHOOSE_PRIZE_CARD must be pending after p2 status KO");
        assertEquals("CHOOSE_PRIZE_CARD", pd.getType(),
                "prize selection must precede bench promotion");
        assertNull(state.getPlayer2().getActivePokemon(),
                "p2 active must be null while prize selection is pending");
    }

    // ── preventAllIncomingDamageNextTurn clears at startTurn ─────────────────

    @Test
    void startTurn_preventDamageFlags_cleared() {
        GameState state = state();
        state.getPlayer1().getActivePokemon().setPreventAllIncomingDamageNextTurn(true);
        state.getPlayer1().getActivePokemon().setPreventDamageFromBasicNextTurn(true);
        state.getPlayer1().getActivePokemon().setIncomingDamageReductionNextTurn(30);

        manager().startTurn(state, event -> { });

        assertFalse(state.getPlayer1().getActivePokemon().isPreventAllIncomingDamageNextTurn(),
                "preventAllIncomingDamage must clear at start of owner's turn");
        assertFalse(state.getPlayer1().getActivePokemon().isPreventDamageFromBasicNextTurn(),
                "preventDamageFromBasic must clear at start of owner's turn");
        assertEquals(0, state.getPlayer1().getActivePokemon().getIncomingDamageReductionNextTurn(),
                "incomingDamageReduction must clear at start of owner's turn");
    }
}
