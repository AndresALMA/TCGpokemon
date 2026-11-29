package ar.edu.utn.frc.tup.piii.dtos.views;

import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Player-filtered view of a full {@code GameState} (C5 §5.5).
 * Both players are always present; each {@link PlayerView} is filtered according to {@code viewerId}:
 * the viewer sees their own hand, the opponent's hand is reduced to a count. A {@code viewerId} that
 * matches neither player produces a spectator view (no hands revealed).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GameStateView {
    private String gameId;
    private GameStatus status;
    private TurnPhase turnPhase;
    private int turn;
    private String currentPlayerId;
    private boolean gameOver;
    private String winnerId;
    private String viewerId;
    private TrainerCard stadium;
    private PlayerView player1;
    private PlayerView player2;
    /** Non-null while a player must resolve a deck-search or other multi-step decision. */
    private PendingDecisionView pendingDecision;
}
