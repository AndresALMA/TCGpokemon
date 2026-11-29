package ar.edu.utn.frc.tup.piii.models;

import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class PokemonCard extends Card {
    private Integer hp;
    private List<String> types;
    private String evolvesFrom;
    private List<String> subtypes;
    private List<String> retreatCost;
    private List<WeaknessResistance> weaknesses;
    private List<WeaknessResistance> resistances;
    private List<Ability> abilities;
    private List<Attack> attacks;
    /** Evolution stage derived from subtypes (BASIC, STAGE_1, STAGE_2, MEGA). */
    private CardStage stage;
    /** True if name ends with "-EX" or subtypes contain "EX". */
    private boolean ex;

    /**
     * Returns the number of prize cards awarded when this Pokémon is Knocked Out.
     * VMAX / TAG TEAM → 3 prizes; ex / V / GX / VSTAR → 2 prizes; normal → 1 prize.
     */
    public int prizeCount() {
        if (subtypes != null) {
            for (String s : subtypes) {
                String up = s.toUpperCase();
                if (up.equals("VMAX") || up.equals("TAG TEAM")) return 3;
            }
            for (String s : subtypes) {
                String up = s.toUpperCase();
                if (up.equals("V") || up.equals("GX") || up.equals("VSTAR")) return 2;
            }
        }
        return ex ? 2 : 1;
    }
}
