package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerInventoryItemEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.PlayerInventoryItemRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CosmeticsServiceImplTest {

    @Mock
    private PlayerInventoryItemRepository inventoryRepository;

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private CreditService creditService;

    @InjectMocks
    private CosmeticsServiceImpl cosmeticsService;

    private PlayerEntity player;

    @BeforeEach
    void setUp() {
        player = new PlayerEntity();
        player.setId(1L);
        player.setCredits(500);
    }

    // ── getUnlockedCosmetics ────────────────────────────────────────────────────

    @Nested
    @DisplayName("getUnlockedCosmetics")
    class GetUnlockedCosmeticsTests {

        @Test
        @DisplayName("player not found throws ResourceNotFoundException")
        void playerNotFound_throwsResourceNotFound() {
            when(playerRepository.existsById(99L)).thenReturn(false);

            assertThrows(ResourceNotFoundException.class,
                    () -> cosmeticsService.getUnlockedCosmetics(99L));
        }

        @Test
        @DisplayName("returns only UNLOCK-type items for player")
        void returnsOnlyUnlockTypeItems() {
            when(playerRepository.existsById(1L)).thenReturn(true);

            PlayerInventoryItemEntity unlock = new PlayerInventoryItemEntity();
            unlock.setItemType("UNLOCK");
            unlock.setItemKey("holo-pikachu");

            PlayerInventoryItemEntity other = new PlayerInventoryItemEntity();
            other.setItemType("CONSUMABLE");
            other.setItemKey("potion");

            when(inventoryRepository.findByPlayerId(1L)).thenReturn(List.of(unlock, other));

            List<String> result = cosmeticsService.getUnlockedCosmetics(1L);

            assertEquals(1, result.size());
            assertEquals("holo-pikachu", result.get(0));
        }

        @Test
        @DisplayName("returns empty list when player has no UNLOCK items")
        void noUnlockItems_returnsEmptyList() {
            when(playerRepository.existsById(1L)).thenReturn(true);
            when(inventoryRepository.findByPlayerId(1L)).thenReturn(List.of());

            List<String> result = cosmeticsService.getUnlockedCosmetics(1L);

            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("returns all UNLOCK keys when multiple items exist")
        void multipleUnlockItems_returnsAllKeys() {
            when(playerRepository.existsById(1L)).thenReturn(true);

            PlayerInventoryItemEntity item1 = new PlayerInventoryItemEntity();
            item1.setItemType("UNLOCK");
            item1.setItemKey("holo-pikachu");

            PlayerInventoryItemEntity item2 = new PlayerInventoryItemEntity();
            item2.setItemType("UNLOCK");
            item2.setItemKey("dark-sleeve");

            when(inventoryRepository.findByPlayerId(1L)).thenReturn(List.of(item1, item2));

            List<String> result = cosmeticsService.getUnlockedCosmetics(1L);

            assertEquals(2, result.size());
            assertTrue(result.contains("holo-pikachu"));
            assertTrue(result.contains("dark-sleeve"));
        }
    }

    // ── unlockCosmetic ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("unlockCosmetic")
    class UnlockCosmeticTests {

        @Test
        @DisplayName("player not found throws ResourceNotFoundException")
        void playerNotFound_throwsResourceNotFound() {
            when(playerRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                    () -> cosmeticsService.unlockCosmetic(99L, "holo-pikachu", 250));
        }

        @Test
        @DisplayName("already unlocked: returns immediately without deducting coins")
        void alreadyUnlocked_returnsImmediately() {
            when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
            PlayerInventoryItemEntity existing = new PlayerInventoryItemEntity();
            existing.setItemType("UNLOCK");
            existing.setItemKey("holo-pikachu");
            when(inventoryRepository.findByPlayerIdAndItemTypeAndItemKey(1L, "UNLOCK", "holo-pikachu"))
                    .thenReturn(Optional.of(existing));

            cosmeticsService.unlockCosmetic(1L, "holo-pikachu", 250);

            verify(creditService, never()).spendCredits(any(), anyInt());
            verify(inventoryRepository, never()).save(any());
        }

        @Test
        @DisplayName("insufficient coins throws BadRequestException")
        void insufficientCoins_throwsBadRequest() {
            player.setCredits(100);
            when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
            when(inventoryRepository.findByPlayerIdAndItemTypeAndItemKey(1L, "UNLOCK", "legendary-box"))
                    .thenReturn(Optional.empty());

            assertThrows(BadRequestException.class,
                    () -> cosmeticsService.unlockCosmetic(1L, "legendary-box", 500));

            verify(creditService, never()).spendCredits(any(), anyInt());
        }

        @Test
        @DisplayName("successful unlock deducts credits and saves inventory item")
        void successfulUnlock_deductsCoinsAndSavesItem() {
            when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
            when(inventoryRepository.findByPlayerIdAndItemTypeAndItemKey(1L, "UNLOCK", "holo-pikachu"))
                    .thenReturn(Optional.empty());

            cosmeticsService.unlockCosmetic(1L, "holo-pikachu", 250);

            verify(creditService).spendCredits(1L, 250);

            ArgumentCaptor<PlayerInventoryItemEntity> itemCaptor =
                    ArgumentCaptor.forClass(PlayerInventoryItemEntity.class);
            verify(inventoryRepository).save(itemCaptor.capture());
            PlayerInventoryItemEntity saved = itemCaptor.getValue();
            assertEquals("UNLOCK", saved.getItemType());
            assertEquals("holo-pikachu", saved.getItemKey());
            assertEquals(1, saved.getQuantity());
            assertEquals(player, saved.getPlayer());
        }

        @Test
        @DisplayName("exact coins match succeeds — boundary value")
        void exactCoinsMatch_unlockSucceeds() {
            player.setCredits(250);
            when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
            when(inventoryRepository.findByPlayerIdAndItemTypeAndItemKey(1L, "UNLOCK", "holo-pikachu"))
                    .thenReturn(Optional.empty());

            cosmeticsService.unlockCosmetic(1L, "holo-pikachu", 250);

            verify(creditService).spendCredits(1L, 250);
        }
    }
}
