package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.pets.PetCatalogDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PetPurchaseResultDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PlayerPetDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.RedeemCodeBatchDto;
import ar.edu.utn.frc.tup.piii.entities.PetCatalogEntity;
import ar.edu.utn.frc.tup.piii.entities.PetRedeemCodeEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerPetEntity;
import ar.edu.utn.frc.tup.piii.entities.enums.PetAcquisitionSource;
import ar.edu.utn.frc.tup.piii.entities.enums.PetRarity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.TooManyRequestsException;
import ar.edu.utn.frc.tup.piii.repositories.PetCatalogRepository;
import ar.edu.utn.frc.tup.piii.repositories.PetRedeemCodeRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerPetRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.CreditService;
import ar.edu.utn.frc.tup.piii.services.PetService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class PetServiceImpl implements PetService {

    private final PetCatalogRepository catalogRepository;
    private final PlayerPetRepository playerPetRepository;
    private final PlayerRepository playerRepository;
    private final CreditService creditService;
    private final PetRedeemCodeRepository redeemCodeRepository;
    private final RedeemCodeRateLimiter redeemRateLimiter;

    public PetServiceImpl(PetCatalogRepository catalogRepository,
                          PlayerPetRepository playerPetRepository,
                          PlayerRepository playerRepository,
                          CreditService creditService,
                          PetRedeemCodeRepository redeemCodeRepository,
                          RedeemCodeRateLimiter redeemRateLimiter) {
        this.catalogRepository = catalogRepository;
        this.playerPetRepository = playerPetRepository;
        this.playerRepository = playerRepository;
        this.creditService = creditService;
        this.redeemCodeRepository = redeemCodeRepository;
        this.redeemRateLimiter = redeemRateLimiter;
    }

    /** Pet store prices by rarity (in-game credits). */
    public static int priceFor(PetRarity rarity) {
        return switch (rarity) {
            case COMMON -> 1000;
            case RARE -> 3000;
            case LEGENDARY -> 8000;
        };
    }

    @Override
    @Transactional(readOnly = true)
    public List<PetCatalogDto> getCatalog() {
        return catalogRepository.findAllByActiveTrue().stream()
                .map(this::toCatalogDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerPetDto> getPlayerPets(Long playerId) {
        return playerPetRepository.findAllByPlayer_Id(playerId).stream()
                .map(this::toPlayerPetDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PlayerPetDto> getActivePet(Long playerId) {
        return playerPetRepository.findByPlayer_IdAndActivePetTrue(playerId)
                .map(this::toPlayerPetDto);
    }

    @Override
    public PlayerPetDto assignPet(Long playerId, Long petCatalogId, PetAcquisitionSource source) {
        PlayerEntity player = playerRepository.findById(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + playerId));
        PetCatalogEntity catalog = catalogRepository.findById(petCatalogId)
                .orElseThrow(() -> new ResourceNotFoundException("Pet not found in catalog: " + petCatalogId));

        PlayerPetEntity pet = new PlayerPetEntity();
        pet.setPlayer(player);
        pet.setPetCatalog(catalog);
        pet.setAcquiredAt(LocalDateTime.now());
        pet.setSource(source);
        pet.setActivePet(false);

        PlayerPetEntity saved = playerPetRepository.save(pet);
        return toPlayerPetDto(saved);
    }

    @Override
    public PlayerPetDto setActivePet(Long playerId, Long playerPetId) {
        // Deactivate current active pet
        playerPetRepository.findByPlayer_IdAndActivePetTrue(playerId)
                .ifPresent(current -> {
                    current.setActivePet(false);
                    playerPetRepository.save(current);
                });

        PlayerPetEntity target = playerPetRepository.findById(playerPetId)
                .filter(p -> p.getPlayer().getId().equals(playerId))
                .orElseThrow(() -> new ResourceNotFoundException("Pet not found for player: " + playerPetId));

        target.setActivePet(true);
        return toPlayerPetDto(playerPetRepository.save(target));
    }

    @Override
    public void deactivatePet(Long playerId) {
        playerPetRepository.findByPlayer_IdAndActivePetTrue(playerId)
                .ifPresent(current -> {
                    current.setActivePet(false);
                    playerPetRepository.save(current);
                });
    }

    @Override
    public PetPurchaseResultDto purchasePet(Long playerId, Long petCatalogId) {
        playerRepository.findById(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + playerId));
        PetCatalogEntity catalog = catalogRepository.findById(petCatalogId)
                .orElseThrow(() -> new ResourceNotFoundException("Pet not found in catalog: " + petCatalogId));

        if (playerPetRepository.existsByPlayer_IdAndPetCatalog_Id(playerId, petCatalogId)) {
            throw new BadRequestException("You already own " + catalog.getPokemonName() + ".");
        }

        int price = priceFor(catalog.getRarity());
        int remaining = creditService.spendCredits(playerId, price);
        PlayerPetDto pet = assignPet(playerId, petCatalogId, PetAcquisitionSource.PURCHASE);
        return new PetPurchaseResultDto(pet, remaining);
    }

    @Override
    public PlayerPetDto redeemCode(Long playerId, String code) {
        playerRepository.findById(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + playerId));

        if (!redeemRateLimiter.tryAcquire(playerId)) {
            throw new TooManyRequestsException("Too many redeem attempts. Try again in a minute.");
        }

        if (code == null || code.isBlank()) {
            throw new BadRequestException("Invalid code.");
        }
        String normalized = code.trim().toUpperCase();

        PetRedeemCodeEntity redeemCode = redeemCodeRepository.findByCode(normalized)
                .orElseThrow(() -> new BadRequestException("Invalid code."));

        if (redeemCode.isRedeemed()) {
            throw new BadRequestException("This code was already redeemed.");
        }

        PetCatalogEntity catalog = redeemCode.getPetCatalog();
        if (playerPetRepository.existsByPlayer_IdAndPetCatalog_Id(playerId, catalog.getId())) {
            throw new BadRequestException("You already own " + catalog.getPokemonName() + ".");
        }

        int claimed = redeemCodeRepository.claim(normalized, playerId);
        if (claimed == 0) {
            throw new BadRequestException("This code was already redeemed.");
        }

        return assignPet(playerId, catalog.getId(), PetAcquisitionSource.REDEEM);
    }

    @Override
    public RedeemCodeBatchDto generateRedeemCodes(Long petCatalogId, int count, String batch) {
        if (count < 1 || count > 500) {
            throw new BadRequestException("count must be between 1 and 500.");
        }
        PetCatalogEntity catalog = catalogRepository.findById(petCatalogId)
                .orElseThrow(() -> new ResourceNotFoundException("Pet not found in catalog: " + petCatalogId));

        SecureRandom rng = new SecureRandom();
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // no 0/O/1/I to avoid confusion
        List<String> generated = new ArrayList<>(count);

        int attempts = 0;
        while (generated.size() < count) {
            if (++attempts > count * 10) {
                throw new IllegalStateException("Could not generate enough unique codes after many attempts.");
            }
            char[] chars = new char[12];
            for (int i = 0; i < 12; i++) {
                chars[i] = alphabet.charAt(rng.nextInt(alphabet.length()));
            }
            // Format: XXXX-XXXX-XXXX
            String code = new String(chars, 0, 4) + "-" + new String(chars, 4, 4) + "-" + new String(chars, 8, 4);

            if (redeemCodeRepository.findByCode(code).isPresent()) {
                continue;
            }

            PetRedeemCodeEntity entity = new PetRedeemCodeEntity();
            entity.setCode(code);
            entity.setPetCatalog(catalog);
            entity.setBatch(batch);
            entity.setRedeemed(false);
            entity.setCreatedAt(LocalDateTime.now());
            redeemCodeRepository.save(entity);
            generated.add(code);
        }

        return new RedeemCodeBatchDto(petCatalogId, catalog.getPokemonName(), batch, count, generated);
    }

    private PetCatalogDto toCatalogDto(PetCatalogEntity e) {
        return new PetCatalogDto(e.getId(), e.getPokemonName(), e.getPokemonNumber(),
                e.getRarity(), e.getGlbAssetPath(), e.getThumbnailUrl(), priceFor(e.getRarity()));
    }

    private PlayerPetDto toPlayerPetDto(PlayerPetEntity e) {
        PetCatalogEntity c = e.getPetCatalog();
        return new PlayerPetDto(e.getId(), c.getId(), c.getPokemonName(), c.getPokemonNumber(),
                c.getRarity(), c.getGlbAssetPath(), c.getThumbnailUrl(), e.getAcquiredAt(), e.isActivePet());
    }
}
