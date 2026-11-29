package ar.edu.utn.frc.tup.piii.engine.enums;

import ar.edu.utn.frc.tup.piii.engine.turn.AttackPhase;
import ar.edu.utn.frc.tup.piii.engine.turn.BetweenTurnsPhase;
import ar.edu.utn.frc.tup.piii.engine.turn.DrawPhase;
import ar.edu.utn.frc.tup.piii.engine.turn.MainPhase;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnPhaseState;

public enum TurnPhase {
    DRAW,
    MAIN,
    ATTACK,
    BETWEEN_TURNS;

    public TurnPhaseState toState() {
        return switch (this) {
            case DRAW          -> new DrawPhase();
            case MAIN          -> new MainPhase();
            case ATTACK        -> new AttackPhase();
            case BETWEEN_TURNS -> new BetweenTurnsPhase();
        };
    }
}
