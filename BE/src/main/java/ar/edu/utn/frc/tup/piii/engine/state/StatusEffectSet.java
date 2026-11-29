package ar.edu.utn.frc.tup.piii.engine.state;

import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class StatusEffectSet {

    private boolean burned;
    private boolean poisoned;
    /** Null means no exclusive condition is active. */
    private ExclusiveStatusCondition exclusiveCondition;
    /** Turn number when the exclusive condition was applied. Null if none active. */
    private Integer exclusiveConditionAppliedTurn;

    public void applyExclusive(ExclusiveStatusCondition condition, int currentTurn) {
        this.exclusiveCondition = condition;
        this.exclusiveConditionAppliedTurn = currentTurn;
    }

    public void clearExclusive() {
        this.exclusiveCondition = null;
        this.exclusiveConditionAppliedTurn = null;
    }

    public void clearAll() {
        this.burned = false;
        this.poisoned = false;
        this.exclusiveCondition = null;
        this.exclusiveConditionAppliedTurn = null;
    }

    public boolean hasAnyCondition() {
        return burned || poisoned || exclusiveCondition != null;
    }
}
