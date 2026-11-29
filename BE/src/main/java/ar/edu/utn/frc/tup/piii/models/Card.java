package ar.edu.utn.frc.tup.piii.models;

import ar.edu.utn.frc.tup.piii.certification.CardCertificationStatus;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "supertype",
        include = JsonTypeInfo.As.EXISTING_PROPERTY,
        visible = true,
        defaultImpl = PokemonCard.class
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = PokemonCard.class,  name = "Pokémon"),
        @JsonSubTypes.Type(value = TrainerCard.class,  name = "Trainer"),
        @JsonSubTypes.Type(value = EnergyCard.class,   name = "Energy")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public abstract class Card {
    private String id;
    private String name;
    private String supertype;
    private String rarity;
    private String setName;
    private String setCode;
    private String artist;
    private String imageUrl;
    private CardCertificationStatus certificationStatus =
            CardCertificationStatus.BLOCKED;
}
