package ar.edu.utn.frc.tup.piii.engine.turn;

public class AttackPhase implements TurnPhaseState {
    @Override public boolean allowsDraw()        { return false; }
    @Override public boolean allowsMainActions() { return false; }
    @Override public boolean allowsAttack()      { return true; }
}
