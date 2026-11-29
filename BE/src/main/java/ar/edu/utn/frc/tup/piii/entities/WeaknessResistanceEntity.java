package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WeaknessResistanceEntity {
    @Column(length = 100)
    private String type;
    
    @Column(name = "amount", length = 50)
    private String value;
}
