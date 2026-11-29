package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TurnPhaseStateTest {

    @Test
    @DisplayName("DRAW phase: allowsDraw=true, allowsMainActions=false, allowsAttack=false")
    void drawPhase_permissions() {
        TurnPhaseState state = TurnPhase.DRAW.toState();
        assertInstanceOf(DrawPhase.class, state);
        assertTrue(state.allowsDraw());
        assertFalse(state.allowsMainActions());
        assertFalse(state.allowsAttack());
    }

    @Test
    @DisplayName("MAIN phase: allowsDraw=false, allowsMainActions=true, allowsAttack=true")
    void mainPhase_permissions() {
        TurnPhaseState state = TurnPhase.MAIN.toState();
        assertInstanceOf(MainPhase.class, state);
        assertFalse(state.allowsDraw());
        assertTrue(state.allowsMainActions());
        assertTrue(state.allowsAttack());
    }

    @Test
    @DisplayName("ATTACK phase: allowsDraw=false, allowsMainActions=false, allowsAttack=true")
    void attackPhase_permissions() {
        TurnPhaseState state = TurnPhase.ATTACK.toState();
        assertInstanceOf(AttackPhase.class, state);
        assertFalse(state.allowsDraw());
        assertFalse(state.allowsMainActions());
        assertTrue(state.allowsAttack());
    }

    @Test
    @DisplayName("BETWEEN_TURNS phase: all permissions false")
    void betweenTurnsPhase_permissions() {
        TurnPhaseState state = TurnPhase.BETWEEN_TURNS.toState();
        assertInstanceOf(BetweenTurnsPhase.class, state);
        assertFalse(state.allowsDraw());
        assertFalse(state.allowsMainActions());
        assertFalse(state.allowsAttack());
    }

    @Test
    @DisplayName("toState returns a new instance each call — no shared mutable state")
    void toState_returnsNewInstance() {
        assertNotSame(TurnPhase.MAIN.toState(), TurnPhase.MAIN.toState());
    }
}
