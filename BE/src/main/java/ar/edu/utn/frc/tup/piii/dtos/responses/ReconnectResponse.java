package ar.edu.utn.frc.tup.piii.dtos.responses;

import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;

import java.util.List;

/**
 * Reconnection payload (C5 §5.4): the current player-filtered state plus every action logged after
 * the client's last received {@code sequence}, so the client can replay what it missed.
 */
public record ReconnectResponse(
        GameStateView state,
        List<ActionLogEntryResponse> missedActions
) {}
