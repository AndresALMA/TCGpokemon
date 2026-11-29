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
public class AbilityEntity {
    private String name;
    
    @Column(columnDefinition = "TEXT")
    private String text;
    
    @Column(length = 100)
    private String type;
}
