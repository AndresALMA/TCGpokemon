package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import java.util.List;

@Entity
@Table(name = "energy_cards")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class EnergyCardEntity extends CardEntity {

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "energy_subtypes", joinColumns = @JoinColumn(name = "energy_id"))
    @Column(name = "subtype", length = 100)
    @BatchSize(size = 50)
    private List<String> subtypes;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "energy_rules", joinColumns = @JoinColumn(name = "energy_id"))
    @Column(name = "rule", columnDefinition = "TEXT")
    @BatchSize(size = 50)
    private List<String> rules;
}
