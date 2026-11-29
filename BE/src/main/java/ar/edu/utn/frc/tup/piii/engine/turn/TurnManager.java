package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.events.GameFinishedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.TurnEndedEvent;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;

import java.time.Instant;

public class TurnManager {

    private final StatusEffectManager statusMgr;
    private final KnockoutResolver knockoutResolver;

    public TurnManager(StatusEffectManager statusMgr, KnockoutResolver knockoutResolver) {
        this.statusMgr = statusMgr;
        this.knockoutResolver = knockoutResolver;
    }

    public void startTurn(GameState state, GameEventPublisher pub) {
        state.setTurnPhase(TurnPhase.DRAW);
        GameState.PlayerState current = getCurrentPlayer(state);
        resetPerTurnFlags(current, state.getTurn());
        // F-5: clear Chrono Wind stadium-lock at the start of the affected player's turn
        current.setCannotPlayStadiumNextTurn(false);
        // P-10 (Batch 07): clear Supporter lock at the start of the affected player's turn
        current.setCannotPlaySupporterNextTurn(false);
        // Q-8: clear Item lock at the start of the affected player's turn
        current.setCannotPlayItemNextTurn(false);
        // Q-9: clear forced-tails coin flip at the start of the affected player's turn
        current.setCoinFlipsAreForcedTails(false);
        // R-5: clear Supporter-played name at the start of the player's turn
        current.setLastSupporterPlayedThisTurn(null);
        if (current.getDeck() == null || current.getDeck().isEmpty()) {
            String opponentId = opponentOf(state, current.getPlayerId());
            state.setGameOver(true);
            state.setStatus(GameStatus.FINISHED);
            state.setWinnerId(opponentId);
            pub.publish(new GameFinishedEvent(state.getGameId(), opponentId, state.getTurn(),
                    Instant.now(), opponentId, "empty_deck"));
            return;
        }
        Card drawn = current.getDeck().remove(0);
        current.getHand().add(drawn);
        state.setTurnPhase(TurnPhase.MAIN);
    }

    public void endTurn(GameState state, GameEventPublisher pub) {
        state.setTurnPhase(TurnPhase.BETWEEN_TURNS);
        GameState.PlayerState current = getCurrentPlayer(state);
        current.setAttachedEnergyThisTurn(false);
        current.setUsedSupporterThisTurn(false);
        current.setRetreatUsedThisTurn(false);
        current.setPlayedStadiumThisTurn(false);
        // G31 (Cycling Road): the once-per-turn Stadium action resets when the player's turn ends
        current.setUsedStadiumActionThisTurn(false);
        current.setHasPlayedFirstTurn(true);
        // P-8: clear Iris damage bonus at end of turn
        current.setBonusDamagePerOpponentPrizeTaken(0);
        // G20 (Retribution): KO records are readable during the victim's next turn only —
        // clear them once that turn (the victim's own) ends.
        current.getKoedByOpponentAttackLastTurn().clear();
        clearExpiringLocks(current);
        // G21: "at the end of your opponent's next turn" deferred counters land when the affected
        // player's turn ends — before status ticks so the existing knockout resolution below covers them
        applyPendingDamageCounters(current);

        statusMgr.processBetweenTurns(state, state.getTurn(), pub);

        if (state.isInteractiveSetup()) {
            knockoutResolver.resolveKnockoutsSimultaneous(state, pub);
            if (state.getPendingDecision() != null || state.isGameOver() || consumeSuddenDeath(state)) {
                return;
            }
        } else {
            resolveStatusKnockout(state, state.getPlayer1(), pub);
            if (state.isGameOver() || consumeSuddenDeath(state)) {
                return;
            }
            resolveStatusKnockout(state, state.getPlayer2(), pub);
            if (state.isGameOver() || consumeSuddenDeath(state)) {
                return;
            }
        }

        completeEndTurn(state, pub);
    }

    public void completeEndTurn(GameState state, GameEventPublisher pub) {
        incrementTurnsInPlay(state.getPlayer1());
        incrementTurnsInPlay(state.getPlayer2());

        String endingPlayerId = state.getCurrentPlayerId();
        String nextPlayerId = opponentOf(state, endingPlayerId);
        pub.publish(new TurnEndedEvent(state.getGameId(), endingPlayerId, state.getTurn(),
                Instant.now(), nextPlayerId));
        state.setCurrentPlayerId(nextPlayerId);
        state.setTurn(state.getTurn() + 1);
        startTurn(state, pub);
    }

    private void resolveStatusKnockout(GameState state, GameState.PlayerState player, GameEventPublisher pub) {
        if (isKnockedOut(player.getActivePokemon())) {
            knockoutResolver.resolveKnockout(state, player.getPlayerId(), pub);
        }
    }

    private boolean consumeSuddenDeath(GameState state) {
        if (state.isSuddenDeathRestarted()) {
            state.setSuddenDeathRestarted(false);
            return true;
        }
        return false;
    }

    private boolean isKnockedOut(PokemonInPlay pip) {
        if (pip == null || !(pip.getCard() instanceof PokemonCard pokemon) || pokemon.getHp() == null) {
            return false;
        }
        return pip.getDamageCounters() * 10 >= pokemon.getHp();
    }

    private void resetPerTurnFlags(GameState.PlayerState player, int currentTurn) {
        if (player.getActivePokemon() != null) {
            resetPokemonFlags(player.getActivePokemon(), currentTurn);
        }
        player.getBench().forEach(pip -> resetPokemonFlags(pip, currentTurn));
    }

    /**
     * Reset at the start of the owner's turn: they regain their once-per-turn ability, and
     * a self-set "can't use this attack next turn" lock (e.g. X Blast, Slashing Strike) is
     * cleared once its window has elapsed. The lock is set on turn N (the attacker's turn)
     * and must remain active through the attacker's very next turn (N+2); it is only safe
     * to clear once we reach N+4 — the attacker's turn after that.
     */
    private void resetPokemonFlags(PokemonInPlay pip, int currentTurn) {
        pip.setAbilityUsedThisTurn(false);
        // Q-1 / Q-7: damage-prevention flags are cleared at the start of the owner's turn
        pip.setPreventAllIncomingDamageNextTurn(false);
        pip.setPreventDamageFromBasicNextTurn(false);
        // R-2: damage-reduction flag on own slot is also cleared at the start of the owner's turn
        pip.setIncomingDamageReductionNextTurn(0);
        if (pip.getForbiddenAttackNextTurn() != null && pip.getForbiddenAttackSetTurn() != null
                && currentTurn > pip.getForbiddenAttackSetTurn() + 2) {
            pip.setForbiddenAttackNextTurn(null);
            pip.setForbiddenAttackSetTurn(null);
        }
    }

    /**
     * Clears effects scoped to "during your opponent's next turn" (e.g. Poison Ring's can't-retreat,
     * can't-attack locks). They are set by the opponent and must survive into the locked player's turn,
     * so they are cleared only when that player's turn ends — not at startTurn, which would clear them
     * before they ever apply.
     */
    private void clearExpiringLocks(GameState.PlayerState player) {
        if (player.getActivePokemon() != null) {
            clearLocks(player.getActivePokemon());
        }
        player.getBench().forEach(this::clearLocks);
    }

    private void clearLocks(PokemonInPlay pip) {
        pip.setCantRetreat(false);
        pip.setCantAttackNextTurn(false);
        // P-8 (Batch 07): damage reduction is scoped to "opponent's next turn" — clear at end of that turn
        pip.setIncomingDamageReductionNextTurn(0);
        // G20 (Batch 13): cost increases are scoped to "opponent's next turn" — same lifecycle
        pip.setExtraRetreatCostNextTurn(0);
        pip.setExtraAttackCostNextTurn(0);
        // G27 (Blinding Ink): the flip-or-fail check is scoped to "opponent's next turn" — same lifecycle
        pip.setAttackFailCoinFlipsNextTurn(0);
    }

    /**
     * G21 (Slow-Acting Acid): applies deferred damage counters scoped to "at the end of your
     * opponent's next turn". Counters bypass the attack pipeline (no Weakness/Resistance) and
     * any resulting knockout is handled by the status-knockout resolution that follows in endTurn.
     */
    private void applyPendingDamageCounters(GameState.PlayerState player) {
        if (player.getActivePokemon() != null) {
            applyPendingCounters(player.getActivePokemon());
        }
        player.getBench().forEach(this::applyPendingCounters);
    }

    private void applyPendingCounters(PokemonInPlay pip) {
        if (pip.getPendingDamageCountersEndOfTurn() > 0) {
            pip.setDamageCounters(pip.getDamageCounters() + pip.getPendingDamageCountersEndOfTurn());
            pip.setPendingDamageCountersEndOfTurn(0);
        }
    }

    private void incrementTurnsInPlay(GameState.PlayerState player) {
        if (player.getActivePokemon() != null) {
            player.getActivePokemon().setTurnsInPlay(player.getActivePokemon().getTurnsInPlay() + 1);
        }
        player.getBench().forEach(pokemon -> pokemon.setTurnsInPlay(pokemon.getTurnsInPlay() + 1));
    }

    private GameState.PlayerState getCurrentPlayer(GameState state) {
        return state.getCurrentPlayerId().equals(state.getPlayer1().getPlayerId())
                ? state.getPlayer1()
                : state.getPlayer2();
    }

    private String opponentOf(GameState state, String playerId) {
        return playerId.equals(state.getPlayer1().getPlayerId())
                ? state.getPlayer2().getPlayerId()
                : state.getPlayer1().getPlayerId();
    }
}
