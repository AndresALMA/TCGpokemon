package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "battle_pass_progress")
@Data
@NoArgsConstructor
public class BattlePassProgressEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false, unique = true)
    private PlayerEntity player;

    @Column(name = "season_id", nullable = false, length = 100)
    private String seasonId;

    @Column(nullable = false)
    private int level;

    @Column(nullable = false)
    private int xp;

    @Column(nullable = false)
    private boolean premium;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Column(name = "daily_reset_at", nullable = false)
    private Instant dailyResetAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private long version;
}
