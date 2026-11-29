package ar.edu.utn.frc.tup.piii.models;

import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class TrainerCard extends Card {
    private List<String> subtypes;
    private List<String> rules;
    /** Derived from subtypes: ITEM, ITEM_ACE_SPEC, SUPPORTER, STADIUM, or POKEMON_TOOL. */
    private TrainerType trainerType;
}
