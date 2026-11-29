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
        name = "battle_pass_reward_claims",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"progress_id", "season_id", "reward_level"}
        )
)
@Data
@NoArgsConstructor
public class BattlePassRewardClaimEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "progress_id", nullable = false)
    private BattlePassProgressEntity progress;

    @Column(name = "season_id", nullable = false, length = 100)
    private String seasonId;

    @Column(name = "reward_level", nullable = false)
    private int rewardLevel;

    @Column(name = "reward_type", nullable = false, length = 40)
    private String rewardType;

    @Column(name = "reward_amount")
    private Integer rewardAmount;

    @Column(name = "reward_key", length = 120)
    private String rewardKey;

    @Column(name = "claimed_at", nullable = false)
    private Instant claimedAt;
}
