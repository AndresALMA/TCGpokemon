package ar.edu.utn.frc.tup.piii.models;

import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class EnergyCard extends Card {
    private List<String> subtypes;
    private List<String> rules;
    /** BASIC or SPECIAL, derived from subtypes. */
    private EnergyType energyType;
}
