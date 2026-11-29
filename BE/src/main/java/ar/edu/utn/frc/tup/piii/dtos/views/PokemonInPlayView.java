package ar.edu.utn.frc.tup.piii.dtos.views;

import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * A Pokémon in play (active or benched). Fully public for both active and bench per C5 §5.5:
 * card, damage counters, attached energies, tool, status conditions are visible to every viewer.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PokemonInPlayView {
    private Card card;
    private Integer hp;
    private int damageCounters;
    private List<Card> attachedEnergies;
    private TrainerCard attachedTool;
    private StatusEffectSet statusConditions;
    private int turnsInPlay;
}
