package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class PlayerRepositoryTest extends AbstractRepositoryTest {

    @Autowired
    private PlayerRepository playerRepository;

    private PlayerEntity savedPlayer;

    @BeforeEach
    void setUp() {
        PlayerEntity player = new PlayerEntity();
        player.setUsername("ash_ketchum");
        player.setEmail("ash@pokemon.com");
        player.setCreatedAt(LocalDateTime.now());
        player.setExternalUserId("ext-uid-001");
        savedPlayer = playerRepository.save(player);
    }

    // ── existsByEmail ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("existsByEmail - email registrado - devuelve true")
    void existsByEmail_existingEmail_returnsTrue() {
        assertTrue(playerRepository.existsByEmail("ash@pokemon.com"));
    }

    @Test
    @DisplayName("existsByEmail - email no registrado - devuelve false")
    void existsByEmail_unknownEmail_returnsFalse() {
        assertFalse(playerRepository.existsByEmail("misty@pokemon.com"));
    }

    // ── existsByUsername ──────────────────────────────────────────────────────

    @Test
    @DisplayName("existsByUsername - username registrado - devuelve true")
    void existsByUsername_existingUsername_returnsTrue() {
        assertTrue(playerRepository.existsByUsername("ash_ketchum"));
    }

    @Test
    @DisplayName("existsByUsername - username no registrado - devuelve false")
    void existsByUsername_unknownUsername_returnsFalse() {
        assertFalse(playerRepository.existsByUsername("brock_pewter"));
    }

    // ── findByEmail ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("findByEmail - email registrado - devuelve el jugador correcto")
    void findByEmail_existingEmail_returnsPlayer() {
        Optional<PlayerEntity> result = playerRepository.findByEmail("ash@pokemon.com");
        assertTrue(result.isPresent());
        assertEquals("ash_ketchum", result.get().getUsername());
        assertEquals(savedPlayer.getId(), result.get().getId());
    }

    @Test
    @DisplayName("findByEmail - email no registrado - devuelve Optional vacío")
    void findByEmail_unknownEmail_returnsEmpty() {
        Optional<PlayerEntity> result = playerRepository.findByEmail("ghost@pokemon.com");
        assertFalse(result.isPresent());
    }

    // ── findByExternalUserId ──────────────────────────────────────────────────

    @Test
    @DisplayName("findByExternalUserId - uid externo registrado - devuelve el jugador")
    void findByExternalUserId_existingUid_returnsPlayer() {
        Optional<PlayerEntity> result = playerRepository.findByExternalUserId("ext-uid-001");
        assertTrue(result.isPresent());
        assertEquals("ash_ketchum", result.get().getUsername());
    }

    @Test
    @DisplayName("findByExternalUserId - uid externo desconocido - devuelve Optional vacío")
    void findByExternalUserId_unknownUid_returnsEmpty() {
        Optional<PlayerEntity> result = playerRepository.findByExternalUserId("ext-uid-999");
        assertFalse(result.isPresent());
    }

    @Test
    @DisplayName("findByExternalUserId - jugador sin externalUserId - no interfiere con otras búsquedas")
    void findByExternalUserId_playerWithoutUid_notReturnedForOtherUid() {
        PlayerEntity noUid = new PlayerEntity();
        noUid.setUsername("misty");
        noUid.setEmail("misty@pokemon.com");
        noUid.setCreatedAt(LocalDateTime.now());
        playerRepository.save(noUid);

        Optional<PlayerEntity> result = playerRepository.findByExternalUserId("ext-uid-001");
        assertTrue(result.isPresent());
        assertEquals("ash_ketchum", result.get().getUsername());
    }
}
