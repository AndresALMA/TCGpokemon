package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(
        name = "battle_pass_action_events",
        uniqueConstraints = @UniqueConstraint(columnNames = {"progress_id", "event_key"})
)
@Data
@NoArgsConstructor
public class BattlePassActionEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "progress_id", nullable = false)
    private BattlePassProgressEntity progress;

    @Column(name = "event_key", nullable = false, length = 180)
    private String eventKey;

    @Column(name = "action_type", nullable = false, length = 80)
    private String actionType;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
