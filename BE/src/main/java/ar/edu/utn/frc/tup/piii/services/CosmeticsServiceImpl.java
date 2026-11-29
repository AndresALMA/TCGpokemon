package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerInventoryItemEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.PlayerInventoryItemRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class CosmeticsServiceImpl implements CosmeticsService {

    private final PlayerInventoryItemRepository inventoryRepository;
    private final PlayerRepository playerRepository;
    private final CreditService creditService;

    public CosmeticsServiceImpl(PlayerInventoryItemRepository inventoryRepository,
                                PlayerRepository playerRepository,
                                CreditService creditService) {
        this.inventoryRepository = inventoryRepository;
        this.playerRepository = playerRepository;
        this.creditService = creditService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getUnlockedCosmetics(Long playerId) {
        if (!playerRepository.existsById(playerId)) {
            throw new ResourceNotFoundException("Player not found: " + playerId);
        }
        return inventoryRepository.findByPlayerId(playerId).stream()
                .filter(item -> "UNLOCK".equals(item.getItemType()))
                .map(PlayerInventoryItemEntity::getItemKey)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void unlockCosmetic(Long playerId, String cosmeticKey, int price) {
        PlayerEntity player = playerRepository.findById(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + playerId));

        // Check if already unlocked
        Optional<PlayerInventoryItemEntity> existing = inventoryRepository
                .findByPlayerIdAndItemTypeAndItemKey(playerId, "UNLOCK", cosmeticKey);

        if (existing.isPresent()) {
            return; // Already unlocked
        }

        // Check credits
        if (player.getCredits() < price) {
            throw new BadRequestException("No tenés suficientes créditos.");
        }

        // Deduct credits (via CreditService so the spend mirrors to the linked external account)
        creditService.spendCredits(playerId, price);

        // Add to inventory
        PlayerInventoryItemEntity item = new PlayerInventoryItemEntity();
        item.setPlayer(player);
        item.setItemType("UNLOCK");
        item.setItemKey(cosmeticKey);
        item.setQuantity(1);
        item.setUpdatedAt(Instant.now());
        inventoryRepository.save(item);
    }
}
