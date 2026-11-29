package ar.edu.utn.frc.tup.piii.engine.events;

import java.time.Instant;

/**
 * Sealed marker interface for all game events emitted by the engine.
 * Each event is immutable and carries the full context needed by listeners.
 */
public sealed interface GameEvent
        permits CardPlayedEvent, EnergyAttachedEvent, EvolvedEvent, AttackedEvent,
                DamageDealtEvent, KnockoutEvent, PrizeTakenEvent, StatusAppliedEvent,
                TurnEndedEvent, GameFinishedEvent, MulliganDeclaredEvent,
                OpponentDrewExtraCardEvent, SuddenDeathStartedEvent {

    String gameId();
    String playerId();
    int turn();
    Instant timestamp();
}
