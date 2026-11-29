package ar.edu.utn.frc.tup.piii.engine.turn;

public class BetweenTurnsPhase implements TurnPhaseState {
    @Override public boolean allowsDraw()        { return false; }
    @Override public boolean allowsMainActions() { return false; }
    @Override public boolean allowsAttack()      { return false; }
}
