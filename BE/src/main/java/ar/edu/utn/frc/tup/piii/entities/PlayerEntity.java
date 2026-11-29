package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "players")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlayerEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", nullable = false, unique = true)
    private String username;

    @Column(unique = true)
    private String email;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "credits", nullable = false)
    private int credits = 5000;

    @Column(name = "avatar", columnDefinition = "TEXT")
    private String avatar;

    @Column(name = "external_user_id", unique = true)
    private String externalUserId;

    @Column(name = "role", nullable = false)
    private String role = "PLAYER";

    public PlayerEntity(Long id, String username, String email, LocalDateTime createdAt) {
        this(id, username, email, createdAt, 5000);
    }

    public PlayerEntity(Long id, String username, String email, LocalDateTime createdAt, int credits) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.createdAt = createdAt;
        this.credits = credits;
        this.avatar = null;
    }
}
