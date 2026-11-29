package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import java.util.List;

@Entity
@Table(name = "pokemon_cards")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class PokemonCardEntity extends CardEntity {

    @Column
    private Integer hp;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "pokemon_types", joinColumns = @JoinColumn(name = "pokemon_id"))
    @Column(name = "type", length = 100)
    private List<String> types;

    @Column(name = "evolves_from")
    private String evolvesFrom;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "pokemon_subtypes", joinColumns = @JoinColumn(name = "pokemon_id"))
    @Column(name = "subtype", length = 100)
    private List<String> subtypes;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "pokemon_retreat_costs", joinColumns = @JoinColumn(name = "pokemon_id"))
    @Column(name = "cost", length = 100)
    private List<String> retreatCost;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "pokemon_weaknesses", joinColumns = @JoinColumn(name = "pokemon_id"))
    private List<WeaknessResistanceEntity> weaknesses;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "pokemon_resistances", joinColumns = @JoinColumn(name = "pokemon_id"))
    private List<WeaknessResistanceEntity> resistances;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "pokemon_abilities", joinColumns = @JoinColumn(name = "pokemon_id"))
    private List<AbilityEntity> abilities;

    @OneToMany(mappedBy = "pokemonCard", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    private List<AttackEntity> attacks;
}
