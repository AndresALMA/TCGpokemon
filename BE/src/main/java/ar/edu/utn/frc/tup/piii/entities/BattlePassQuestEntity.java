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
        name = "battle_pass_quests",
        uniqueConstraints = @UniqueConstraint(columnNames = {"progress_id", "quest_code"})
)
@Data
@NoArgsConstructor
public class BattlePassQuestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "progress_id", nullable = false)
    private BattlePassProgressEntity progress;

    @Column(name = "quest_code", nullable = false, length = 80)
    private String questCode;

    @Column(name = "action_type", nullable = false, length = 80)
    private String actionType;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private int target;

    @Column(name = "current_value", nullable = false)
    private int currentValue;

    @Column(name = "xp_reward", nullable = false)
    private int xpReward;

    @Column(nullable = false)
    private boolean completed;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
}
