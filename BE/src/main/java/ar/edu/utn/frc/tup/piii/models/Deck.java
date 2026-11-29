package ar.edu.utn.frc.tup.piii.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Deck {
    private Long id;
    private String name;
    private Long playerId;
    // Lombok's getter for a boolean "isPublic" field makes Jackson emit "public";
    // pin the JSON name to "isPublic" so it matches the API contract and the frontend.
    @JsonProperty("isPublic")
    private boolean isPublic;
    private List<Card> cards;
    private String deckBox;
    private String sleeve;
    private String coin;
}
