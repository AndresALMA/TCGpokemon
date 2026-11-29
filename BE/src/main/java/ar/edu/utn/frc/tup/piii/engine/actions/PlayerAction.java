package ar.edu.utn.frc.tup.piii.engine.actions;

/**
 * Sealed marker interface for all player actions.
 * Every subtype must be explicitly listed in the permits clause.
 */
public sealed interface PlayerAction
        permits DrawAction, PlayBasicAction, EvolveAction, AttachEnergyAction,
                RetreatAction, PlayTrainerAction, UseAbilityAction, UseStadiumAction,
                AttackAction, ResolveSelectionAction, EndTurnAction {

    String gameId();
    String playerId();
}
