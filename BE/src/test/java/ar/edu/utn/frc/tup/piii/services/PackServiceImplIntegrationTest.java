package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.pack.PackOpenResponse;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.support.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration test for {@link PackService#openPack(Long, String)}.
 *
 * <p>Verifies the atomic transaction boundary: coins are deducted and cards are
 * persisted in the same transaction, and the operation rolls back entirely when
 * the player has insufficient coins.
 *
 * <p>Skipped automatically when Docker is not available (via {@link DockerAvailableCondition}).
 */
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=true",
        "pokemon.tcg.sync.enabled=false"
})
class PackServiceImplIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired PackService packService;
    @Autowired PlayerRepository playerRepository;
    @Autowired CardRepository cardRepository;
    @Autowired PlayerCardRepository playerCardRepository;

    private PlayerEntity player;

    @BeforeEach
    void setUp() {
        player = playerRepository.save(
                new PlayerEntity(null, "Ash-pack-test-" + System.nanoTime(),
                        "ash-pack-test-" + System.nanoTime() + "@pokemon.com", LocalDateTime.now(), 2000)
        );
        seedCards();
    }

    @Test
    void openPack_standardPack_deductsCoinsAndGrantsSixCards() {
        PackOpenResponse response = packService.openPack(player.getId(), "xy-base");

        assertNotNull(response);
        assertEquals(6, response.cards().size());
        // Coins deducted: 2000 - 500 = 1500
        assertEquals(1500, response.inventory().credits());
        // All 6 cards persisted
        assertEquals(6, playerCardRepository.findByPlayerId(player.getId()).size());
    }

    @Test
    void openPack_insufficientCoins_rollsBackAndGrantsNoCards() {
        PlayerEntity broke = playerRepository.save(
                new PlayerEntity(null, "Broke-" + System.nanoTime(),
                        "broke@pokemon.com", LocalDateTime.now(), 100)
        );

        assertThrows(BadRequestException.class, () -> packService.openPack(broke.getId(), "xy-base"));

        // Transaction must have rolled back — no cards should be granted
        assertTrue(playerCardRepository.findByPlayerId(broke.getId()).isEmpty());
    }

    @Test
    void openPack_unknownPackId_throwsResourceNotFound() {
        assertThrows(ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException.class,
                () -> packService.openPack(player.getId(), "non-existent-pack"));
    }

    @Test
    void openPack_premiumPack_deductsHigherCostAndGrantsSixCards() {
        // Ensure player has enough for premium pack (1200 coins)
        PackOpenResponse response = packService.openPack(player.getId(), "obsidian-premium");

        assertNotNull(response);
        assertEquals(6, response.cards().size());
        assertEquals(2000 - 1200, response.inventory().credits());
    }

    // ── seed helpers ─────────────────────────────────────────────────────────

    /**
     * Seeds a minimal card pool covering all rarity tiers so the roll logic
     * can always find cards in every category.
     */
    private void seedCards() {
        String[] rarities = {
                "Common", "Common", "Common", "Common", "Common",
                "Uncommon", "Uncommon", "Uncommon",
                "Rare Holo", "Rare Holo",
                "Ultra Rare"
        };
        String[] sets = {"xy1", "bw10", "sv3pt5"};
        for (String set : sets) {
            for (int i = 0; i < rarities.length; i++) {
                String id = set + "-seed-" + i;
                if (!cardRepository.existsById(id)) {
                    PokemonCardEntity card = new PokemonCardEntity();
                    card.setId(id);
                    card.setSupertype("Pokémon");
                    card.setName("Seed Card " + id);
                    card.setImageUrl("/" + id + ".png");
                    card.setRarity(rarities[i]);
                    card.setSetCode(set);
                    cardRepository.save(card);
                }
            }
        }
    }
}
