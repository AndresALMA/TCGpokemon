package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import ar.edu.utn.frc.tup.piii.dtos.pets.PetCatalogDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PetPurchaseResultDto;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerPetEntity;
import ar.edu.utn.frc.tup.piii.entities.enums.PetAcquisitionSource;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.repositories.PlayerPetRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.support.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test for pet purchase against a real PostgreSQL with Flyway migrations applied.
 * Catches DB-level constraints (e.g. the player_pets.source CHECK) that the mock-based
 * {@code PetServiceImplTest} cannot. Skipped automatically when Docker is unavailable.
 */
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=true",
        "pokemon.tcg.sync.enabled=false"
})
class PetServiceIntegrationTest extends AbstractPostgresIntegrationTest {

    @MockitoBean
    CardCertificationService cardCertificationService;

    @Autowired PetService petService;
    @Autowired PlayerRepository playerRepository;
    @Autowired PlayerPetRepository playerPetRepository;

    private Long newPlayerWithCoins(int coins) {
        PlayerEntity player = new PlayerEntity();
        player.setUsername("buyer-" + System.nanoTime());
        player.setEmail("buyer-" + System.nanoTime() + "@pokemon.com");
        player.setCreatedAt(LocalDateTime.now());
        player.setCredits(coins);
        return playerRepository.save(player).getId();
    }

    @Test
    void purchasePet_persistsPurchaseSource_andDeductsCoins() {
        Long playerId = newPlayerWithCoins(10_000);
        PetCatalogDto pet = petService.getCatalog().get(0);

        PetPurchaseResultDto result = petService.purchasePet(playerId, pet.id());

        assertEquals(10_000 - pet.price(), result.credits());
        List<PlayerPetEntity> owned = playerPetRepository.findAllByPlayer_Id(playerId);
        assertEquals(1, owned.size());
        // The DB CHECK on player_pets.source must permit PURCHASE (regression: V51).
        assertEquals(PetAcquisitionSource.PURCHASE, owned.get(0).getSource());
    }

    @Test
    void purchasePet_alreadyOwned_throwsAndDoesNotChargeAgain() {
        Long playerId = newPlayerWithCoins(20_000);
        PetCatalogDto pet = petService.getCatalog().get(0);

        petService.purchasePet(playerId, pet.id());
        assertThrows(BadRequestException.class, () -> petService.purchasePet(playerId, pet.id()));

        assertEquals(20_000 - pet.price(), playerRepository.findById(playerId).orElseThrow().getCredits());
    }
}
