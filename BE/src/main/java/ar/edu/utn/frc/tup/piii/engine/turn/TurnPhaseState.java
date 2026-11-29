package ar.edu.utn.frc.tup.piii.engine.turn;

public interface TurnPhaseState {
    boolean allowsDraw();
    boolean allowsMainActions();
    boolean allowsAttack();
}
