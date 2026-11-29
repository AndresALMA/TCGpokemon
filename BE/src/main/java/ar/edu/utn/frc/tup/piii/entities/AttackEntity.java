package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Entity
@Table(name = "attacks")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AttackEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 50)
    private String damage;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "attack_costs", joinColumns = @JoinColumn(name = "attack_id"))
    @Column(name = "cost", length = 100)
    private List<String> cost;

    @Column(columnDefinition = "TEXT")
    private String text;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pokemon_id")
    private PokemonCardEntity pokemonCard;
}
