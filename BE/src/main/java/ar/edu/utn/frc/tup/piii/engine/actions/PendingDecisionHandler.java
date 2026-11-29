package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;

/** Strategy for resolving a specific {@link PendingDecision} type. */
interface PendingDecisionHandler {

    GameState resolve(ResolveSelectionAction action, GameState state,
                      PendingDecision pending, ActionContext ctx, GameEventPublisher pub);

    /** When false, the single-option validation in SelectionResolver is skipped. */
    default boolean requiresOptionValidation() {
        return true;
    }
}
