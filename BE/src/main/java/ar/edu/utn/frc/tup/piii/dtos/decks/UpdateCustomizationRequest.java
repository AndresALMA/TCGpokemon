package ar.edu.utn.frc.tup.piii.dtos.decks;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCustomizationRequest {
    private String deckBox;
    private String sleeve;
    private String coin;
}
