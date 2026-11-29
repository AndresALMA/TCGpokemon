package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.requests.ActionRequest;
import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;

/**
 * Applies a player's action to a game (C5 §5.1/§5.2): delegates rule execution to the GameEngine,
 * persists the new snapshot, appends an immutable action-log entry, and broadcasts the updated state.
 */
public interface GameCommandService {

    GameStateView applyAction(String gameId, ActionRequest request);
}
