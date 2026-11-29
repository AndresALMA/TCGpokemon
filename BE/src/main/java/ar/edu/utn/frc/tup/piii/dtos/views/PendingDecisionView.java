package ar.edu.utn.frc.tup.piii.dtos.views;

import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Player-filtered view of a {@code PendingDecision}.
 * The owning player receives the full {@code options} list; all other viewers receive null options.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PendingDecisionView {
    private String type;
    private String playerId;
    /** Card IDs the owning player may choose from. Null for non-owning viewers. */
    private List<String> options;
    private Integer minSelections;
    private Integer maxSelections;
    private List<String> allowedValues;
    private List<String> allowedActions;
    private PendingDecision.SelectionKind selectionKind;
    private Boolean may;
}
