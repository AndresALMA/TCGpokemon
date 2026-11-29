package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "cards")
@Inheritance(strategy = InheritanceType.JOINED)
@Data
@NoArgsConstructor
@AllArgsConstructor
public abstract class CardEntity {

    @Id
    private String id; // From pokemontcg.io

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String supertype; // Pokémon, Trainer, Energy

    @Column
    private String rarity;

    @Column(name = "set_name")
    private String setName;

    @Column(name = "set_code", length = 50)
    private String setCode;

    @Column
    private String artist;

    @Column(name = "image_url", length = 512)
    private String imageUrl;
}
