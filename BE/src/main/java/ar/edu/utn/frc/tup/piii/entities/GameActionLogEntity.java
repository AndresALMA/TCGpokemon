package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Immutable append-only log of every action applied to a game (C5 §5.2 / RF-05).
 * One row per applied {@code PlayerAction}, ordered by {@code sequence} within a game.
 * Used for auditing and for reconnection replay (resend actions after a client's last sequence).
 */
@Entity
@Table(name = "game_action_log")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GameActionLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", nullable = false)
    private GameEntity game;

    @Column(nullable = false)
    private int sequence;

    @Column(name = "turn")
    private Integer turn;

    @Column(name = "player_id")
    private Long playerId;

    @Column(name = "action_type")
    private String actionType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", columnDefinition = "jsonb")
    private String payload;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "result", columnDefinition = "jsonb")
    private String result;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
