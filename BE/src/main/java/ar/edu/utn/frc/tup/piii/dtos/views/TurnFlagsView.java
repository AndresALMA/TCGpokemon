package ar.edu.utn.frc.tup.piii.dtos.views;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Per-turn flags. Public game information — visible to every viewer (C5 §5.5 turnFlags row). */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TurnFlagsView {
    private boolean usedSupporterThisTurn;
    private boolean attachedEnergyThisTurn;
    private boolean retreatUsedThisTurn;
    private boolean hasPlayedFirstTurn;
}
