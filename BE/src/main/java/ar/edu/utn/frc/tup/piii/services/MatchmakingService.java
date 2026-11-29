package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.requests.QuickMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;

/** Pairs players (C5 §5.1): join the oldest open WAITING game, or create one when none is available. */
public interface MatchmakingService {

    GameStateView quickMatch(QuickMatchRequest request);
}
