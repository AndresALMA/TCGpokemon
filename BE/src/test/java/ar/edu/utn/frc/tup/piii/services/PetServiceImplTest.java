package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.pets.PetCatalogDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PetPurchaseResultDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PlayerPetDto;
import ar.edu.utn.frc.tup.piii.entities.PetCatalogEntity;
import ar.edu.utn.frc.tup.piii.entities.PetRedeemCodeEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerPetEntity;
import ar.edu.utn.frc.tup.piii.entities.enums.PetAcquisitionSource;
import ar.edu.utn.frc.tup.piii.entities.enums.PetRarity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.PetCatalogRepository;
import ar.edu.utn.frc.tup.piii.repositories.PetRedeemCodeRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerPetRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.CreditService;
import ar.edu.utn.frc.tup.piii.services.impl.PetServiceImpl;
import ar.edu.utn.frc.tup.piii.services.impl.RedeemCodeRateLimiter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PetServiceImplTest {

    @Mock private PetCatalogRepository catalogRepository;
    @Mock private PlayerPetRepository playerPetRepository;
    @Mock private PlayerRepository playerRepository;
    @Mock private CreditService creditService;
    @Mock private PetRedeemCodeRepository redeemCodeRepository;
    @Spy private RedeemCodeRateLimiter redeemRateLimiter = new RedeemCodeRateLimiter();
    @InjectMocks private PetServiceImpl petService;

    @Test
    @DisplayName("getCatalog - returns only active entries")
    void getCatalog_returnsActiveCatalog() {
        PetCatalogEntity cat = catalog(1L, "Pikachu", PetRarity.COMMON);
        when(catalogRepository.findAllByActiveTrue()).thenReturn(List.of(cat));

        List<PetCatalogDto> result = petService.getCatalog();

        assertEquals(1, result.size());
        assertEquals("Pikachu", result.get(0).pokemonName());
        assertEquals(PetRarity.COMMON, result.get(0).rarity());
    }

    @Test
    @DisplayName("getPlayerPets - returns pets belonging to player")
    void getPlayerPets_returnsPets() {
        PlayerEntity player = player(1L);
        PetCatalogEntity cat = catalog(1L, "Eevee", PetRarity.COMMON);
        PlayerPetEntity pet = pet(10L, player, cat, false);
        when(playerPetRepository.findAllByPlayer_Id(1L)).thenReturn(List.of(pet));

        List<PlayerPetDto> result = petService.getPlayerPets(1L);

        assertEquals(1, result.size());
        assertEquals("Eevee", result.get(0).pokemonName());
        assertFalse(result.get(0).activePet());
    }

    @Test
    @DisplayName("getActivePet - when active pet exists - returns it")
    void getActivePet_exists_returnsDto() {
        PlayerEntity player = player(1L);
        PetCatalogEntity cat = catalog(2L, "Gengar", PetRarity.RARE);
        PlayerPetEntity pet = pet(20L, player, cat, true);
        when(playerPetRepository.findByPlayer_IdAndActivePetTrue(1L)).thenReturn(Optional.of(pet));

        Optional<PlayerPetDto> result = petService.getActivePet(1L);

        assertTrue(result.isPresent());
        assertEquals("Gengar", result.get().pokemonName());
        assertTrue(result.get().activePet());
    }

    @Test
    @DisplayName("getActivePet - no active pet - returns empty")
    void getActivePet_none_returnsEmpty() {
        when(playerPetRepository.findByPlayer_IdAndActivePetTrue(1L)).thenReturn(Optional.empty());

        assertTrue(petService.getActivePet(1L).isEmpty());
    }

    @Test
    @DisplayName("assignPet - valid player and catalog - creates inactive pet")
    void assignPet_valid_createsInactivePet() {
        PlayerEntity player = player(1L);
        PetCatalogEntity cat = catalog(3L, "Mewtwo", PetRarity.LEGENDARY);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(catalogRepository.findById(3L)).thenReturn(Optional.of(cat));
        when(playerPetRepository.save(any())).thenAnswer(inv -> {
            PlayerPetEntity p = inv.getArgument(0);
            p.setId(99L);
            return p;
        });

        PlayerPetDto result = petService.assignPet(1L, 3L, PetAcquisitionSource.WEBHOOK);

        assertNotNull(result);
        assertEquals("Mewtwo", result.pokemonName());
        assertFalse(result.activePet());
        verify(playerPetRepository).save(any(PlayerPetEntity.class));
    }

    @Test
    @DisplayName("assignPet - player not found - throws")
    void assignPet_playerNotFound_throws() {
        when(playerRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> petService.assignPet(99L, 1L, PetAcquisitionSource.WEBHOOK));
    }

    @Test
    @DisplayName("assignPet - catalog not found - throws")
    void assignPet_catalogNotFound_throws() {
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player(1L)));
        when(catalogRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> petService.assignPet(1L, 99L, PetAcquisitionSource.WEBHOOK));
    }

    @Test
    @DisplayName("setActivePet - deactivates previous and activates new")
    void setActivePet_deactivatesPreviousActivatesNew() {
        PlayerEntity player = player(1L);
        PetCatalogEntity cat = catalog(1L, "Pikachu", PetRarity.COMMON);
        PlayerPetEntity current = pet(10L, player, cat, true);
        PlayerPetEntity target = pet(20L, player, catalog(2L, "Eevee", PetRarity.COMMON), false);

        when(playerPetRepository.findByPlayer_IdAndActivePetTrue(1L)).thenReturn(Optional.of(current));
        when(playerPetRepository.findById(20L)).thenReturn(Optional.of(target));
        when(playerPetRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PlayerPetDto result = petService.setActivePet(1L, 20L);

        assertFalse(current.isActivePet());
        assertTrue(result.activePet());
        assertEquals("Eevee", result.pokemonName());
        verify(playerPetRepository, times(2)).save(any());
    }

    @Test
    @DisplayName("setActivePet - target pet belongs to different player - throws")
    void setActivePet_wrongPlayer_throws() {
        PlayerEntity player = player(1L);
        PlayerEntity other = player(2L);
        PetCatalogEntity cat = catalog(1L, "Pikachu", PetRarity.COMMON);
        PlayerPetEntity target = pet(20L, other, cat, false);

        when(playerPetRepository.findByPlayer_IdAndActivePetTrue(1L)).thenReturn(Optional.empty());
        when(playerPetRepository.findById(20L)).thenReturn(Optional.of(target));

        assertThrows(ResourceNotFoundException.class, () -> petService.setActivePet(1L, 20L));
    }

    @Test
    @DisplayName("deactivatePet - active pet exists - clears it")
    void deactivatePet_activeExists_clearsIt() {
        PlayerEntity player = player(1L);
        PetCatalogEntity cat = catalog(1L, "Pikachu", PetRarity.COMMON);
        PlayerPetEntity current = pet(10L, player, cat, true);
        when(playerPetRepository.findByPlayer_IdAndActivePetTrue(1L)).thenReturn(Optional.of(current));

        petService.deactivatePet(1L);

        assertFalse(current.isActivePet());
        verify(playerPetRepository).save(current);
    }

    @Test
    @DisplayName("deactivatePet - no active pet - does nothing")
    void deactivatePet_noneActive_doesNothing() {
        when(playerPetRepository.findByPlayer_IdAndActivePetTrue(1L)).thenReturn(Optional.empty());

        petService.deactivatePet(1L);

        verify(playerPetRepository, never()).save(any());
    }

    @Test
    @DisplayName("getCatalog - exposes price by rarity")
    void getCatalog_exposesPriceByRarity() {
        when(catalogRepository.findAllByActiveTrue())
                .thenReturn(List.of(catalog(3L, "Mewtwo", PetRarity.LEGENDARY)));

        assertEquals(8000, petService.getCatalog().get(0).price());
    }

    @Test
    @DisplayName("purchasePet - enough coins and not owned - spends and grants PURCHASE pet")
    void purchasePet_valid_spendsAndGrants() {
        PlayerEntity player = player(1L);
        PetCatalogEntity cat = catalog(2L, "Gengar", PetRarity.RARE);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(catalogRepository.findById(2L)).thenReturn(Optional.of(cat));
        when(playerPetRepository.existsByPlayer_IdAndPetCatalog_Id(1L, 2L)).thenReturn(false);
        when(creditService.spendCredits(1L, 3000)).thenReturn(7000);
        when(playerPetRepository.save(any())).thenAnswer(inv -> {
            PlayerPetEntity p = inv.getArgument(0);
            p.setId(50L);
            return p;
        });

        PetPurchaseResultDto result = petService.purchasePet(1L, 2L);

        assertEquals("Gengar", result.pet().pokemonName());
        assertEquals(7000, result.credits());
        verify(creditService).spendCredits(1L, 3000);
        verify(playerPetRepository).save(argThat(p -> p.getSource() == PetAcquisitionSource.PURCHASE));
    }

    @Test
    @DisplayName("purchasePet - already owned - throws and does not spend")
    void purchasePet_alreadyOwned_throws() {
        PlayerEntity player = player(1L);
        PetCatalogEntity cat = catalog(2L, "Gengar", PetRarity.RARE);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(catalogRepository.findById(2L)).thenReturn(Optional.of(cat));
        when(playerPetRepository.existsByPlayer_IdAndPetCatalog_Id(1L, 2L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> petService.purchasePet(1L, 2L));
        verify(creditService, never()).spendCredits(anyLong(), anyInt());
    }

    @Test
    @DisplayName("purchasePet - insufficient credits propagates from CreditService")
    void purchasePet_insufficientCoins_throws() {
        PlayerEntity player = player(1L);
        PetCatalogEntity cat = catalog(3L, "Mewtwo", PetRarity.LEGENDARY);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(catalogRepository.findById(3L)).thenReturn(Optional.of(cat));
        when(playerPetRepository.existsByPlayer_IdAndPetCatalog_Id(1L, 3L)).thenReturn(false);
        when(creditService.spendCredits(1L, 8000)).thenThrow(new BadRequestException("Insufficient coins"));

        assertThrows(BadRequestException.class, () -> petService.purchasePet(1L, 3L));
        verify(playerPetRepository, never()).save(any());
    }

    @Test
    @DisplayName("redeemCode - valid unredeemed code - claims and grants REDEEM pet")
    void redeemCode_valid_grantsPet() {
        PlayerEntity player = player(1L);
        PetCatalogEntity cat = catalog(2L, "Gengar", PetRarity.RARE);
        PetRedeemCodeEntity redeem = redeemCode(1L, "POKE-AAAA-1111", cat, false);

        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(redeemCodeRepository.findByCode("POKE-AAAA-1111")).thenReturn(Optional.of(redeem));
        when(playerPetRepository.existsByPlayer_IdAndPetCatalog_Id(1L, 2L)).thenReturn(false);
        when(redeemCodeRepository.claim("POKE-AAAA-1111", 1L)).thenReturn(1);
        when(catalogRepository.findById(2L)).thenReturn(Optional.of(cat));
        when(playerPetRepository.save(any())).thenAnswer(inv -> {
            PlayerPetEntity p = inv.getArgument(0);
            p.setId(60L);
            return p;
        });

        PlayerPetDto result = petService.redeemCode(1L, " poke-aaaa-1111 ");

        assertEquals("Gengar", result.pokemonName());
        verify(redeemCodeRepository).claim("POKE-AAAA-1111", 1L);
        verify(playerPetRepository).save(argThat(p -> p.getSource() == PetAcquisitionSource.REDEEM));
    }

    @Test
    @DisplayName("redeemCode - code not found - throws and does not claim")
    void redeemCode_notFound_throws() {
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player(1L)));
        when(redeemCodeRepository.findByCode("POKE-ZZZZ-9999")).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class, () -> petService.redeemCode(1L, "POKE-ZZZZ-9999"));
        verify(redeemCodeRepository, never()).claim(any(), any());
    }

    @Test
    @DisplayName("redeemCode - already redeemed - throws")
    void redeemCode_alreadyRedeemed_throws() {
        PetCatalogEntity cat = catalog(2L, "Gengar", PetRarity.RARE);
        PetRedeemCodeEntity redeem = redeemCode(1L, "POKE-AAAA-1111", cat, true);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player(1L)));
        when(redeemCodeRepository.findByCode("POKE-AAAA-1111")).thenReturn(Optional.of(redeem));

        assertThrows(BadRequestException.class, () -> petService.redeemCode(1L, "POKE-AAAA-1111"));
        verify(redeemCodeRepository, never()).claim(any(), any());
    }

    @Test
    @DisplayName("redeemCode - player already owns the pet - throws and does not claim")
    void redeemCode_alreadyOwned_throws() {
        PetCatalogEntity cat = catalog(2L, "Gengar", PetRarity.RARE);
        PetRedeemCodeEntity redeem = redeemCode(1L, "POKE-AAAA-1111", cat, false);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player(1L)));
        when(redeemCodeRepository.findByCode("POKE-AAAA-1111")).thenReturn(Optional.of(redeem));
        when(playerPetRepository.existsByPlayer_IdAndPetCatalog_Id(1L, 2L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> petService.redeemCode(1L, "POKE-AAAA-1111"));
        verify(redeemCodeRepository, never()).claim(any(), any());
    }

    @Test
    @DisplayName("redeemCode - lost race on claim - throws")
    void redeemCode_raceLost_throws() {
        PetCatalogEntity cat = catalog(2L, "Gengar", PetRarity.RARE);
        PetRedeemCodeEntity redeem = redeemCode(1L, "POKE-AAAA-1111", cat, false);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player(1L)));
        when(redeemCodeRepository.findByCode("POKE-AAAA-1111")).thenReturn(Optional.of(redeem));
        when(playerPetRepository.existsByPlayer_IdAndPetCatalog_Id(1L, 2L)).thenReturn(false);
        when(redeemCodeRepository.claim("POKE-AAAA-1111", 1L)).thenReturn(0);

        assertThrows(BadRequestException.class, () -> petService.redeemCode(1L, "POKE-AAAA-1111"));
        verify(playerPetRepository, never()).save(any());
    }

    @Test
    @DisplayName("redeemCode - too many attempts - throws TooManyRequestsException without hitting the repo")
    void redeemCode_rateLimited_throws() {
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player(1L)));
        for (int i = 0; i < 5; i++) {
            assertTrue(redeemRateLimiter.tryAcquire(1L));
        }

        assertThrows(
                ar.edu.utn.frc.tup.piii.exceptions.TooManyRequestsException.class,
                () -> petService.redeemCode(1L, "POKE-AAAA-1111"));
        verify(redeemCodeRepository, never()).findByCode(any());
    }

    // --- helpers ---

    private PlayerEntity player(Long id) {
        return new PlayerEntity(id, "Trainer" + id, "t" + id + "@pokemon.com", LocalDateTime.now(), 0);
    }

    private PetCatalogEntity catalog(Long id, String name, PetRarity rarity) {
        return new PetCatalogEntity(id, name, 25, rarity, "/assets/pets/" + name.toLowerCase() + ".glb", null, true);
    }

    private PlayerPetEntity pet(Long id, PlayerEntity player, PetCatalogEntity cat, boolean active) {
        PlayerPetEntity p = new PlayerPetEntity();
        p.setId(id);
        p.setPlayer(player);
        p.setPetCatalog(cat);
        p.setAcquiredAt(LocalDateTime.now());
        p.setSource(PetAcquisitionSource.WEBHOOK);
        p.setActivePet(active);
        return p;
    }

    private PetRedeemCodeEntity redeemCode(Long id, String code, PetCatalogEntity cat, boolean redeemed) {
        PetRedeemCodeEntity r = new PetRedeemCodeEntity();
        r.setId(id);
        r.setCode(code);
        r.setPetCatalog(cat);
        r.setRedeemed(redeemed);
        r.setCreatedAt(LocalDateTime.now());
        return r;
    }
}
