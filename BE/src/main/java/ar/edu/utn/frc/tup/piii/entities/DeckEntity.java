package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Entity
@Table(name = "decks")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeckEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "player_id")
    private Long playerId;

    @Column(name = "is_public", nullable = false)
    private boolean isPublic = false;

    @Column(name = "deck_box")
    private String deckBox;

    @Column(name = "sleeve")
    private String sleeve;

    @Column(name = "coin")
    private String coin;

    @ManyToMany
    @JoinTable(
            name = "deck_cards",
            joinColumns = @JoinColumn(name = "deck_id"),
            inverseJoinColumns = @JoinColumn(name = "card_id")
    )
    @OrderColumn(name = "position")
    private List<CardEntity> cards;
}
