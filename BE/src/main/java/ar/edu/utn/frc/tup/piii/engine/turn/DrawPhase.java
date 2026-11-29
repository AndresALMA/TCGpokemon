package ar.edu.utn.frc.tup.piii.engine.turn;

public class DrawPhase implements TurnPhaseState {
    @Override public boolean allowsDraw()        { return true; }
    @Override public boolean allowsMainActions() { return false; }
    @Override public boolean allowsAttack()      { return false; }
}
