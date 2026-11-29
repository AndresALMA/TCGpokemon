package ar.edu.utn.frc.tup.piii.dtos.decks;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PUBLIC)
public class CreateDeckRequest {

    @NotBlank(message = "Deck name is required")
    private String name;

    @NotNull(message = "Player ID is required")
    private Long playerId;

    @NotNull(message = "Card IDs are required")
    @Size(min = 60, max = 60, message = "A deck must have exactly 60 cards")
    private List<@NotBlank(message = "Card ID is required") String> cardIds;

    private String deckBox;
    private String sleeve;
    private String coin;

    public CreateDeckRequest(String name, Long playerId, List<String> cardIds) {
        this.name = name;
        this.playerId = playerId;
        this.cardIds = cardIds;
        this.deckBox = null;
        this.sleeve = null;
        this.coin = null;
    }
}
