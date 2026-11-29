package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Link between a game and one of its two participants. Persisted at lobby time so a WAITING game
 * remembers its creator (seat 1) until a second player joins (seat 2), without having to materialize
 * the full {@code GameState} snapshot.
 */
@Entity
@Table(name = "game_players")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GamePlayerEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", nullable = false)
    private GameEntity game;

    @Column(name = "player_id")
    private Long playerId;

    @Column(name = "deck_id")
    private Long deckId;

    @Column(name = "is_first_player")
    private boolean firstPlayer;

    /** 1 = creator, 2 = joiner. */
    @Column(name = "seat")
    private Short seat;
}
