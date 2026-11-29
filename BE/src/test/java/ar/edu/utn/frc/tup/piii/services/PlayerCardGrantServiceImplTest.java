package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassCardRewardResponse;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassInventoryResponse;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerInventoryItemEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerInventoryItemRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.impl.PlayerCardGrantServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlayerCardGrantServiceImplTest {

    @Mock private PlayerCardRepository playerCardRepository;
    @Mock private PlayerInventoryItemRepository inventoryRepository;
    @Mock private PlayerRepository playerRepository;

    private PlayerCardGrantServiceImpl service;
    private PlayerEntity player;

    @BeforeEach
    void setUp() {
        service = new PlayerCardGrantServiceImpl(playerCardRepository, inventoryRepository, playerRepository);

        player = new PlayerEntity();
        player.setId(1L);
        player.setCredits(500);
    }

    // ── grantCard ──────────────────────────────────────────────────────────

    @Test
    void grantCard_newCard_savesWithQuantityOne() {
        CardEntity card = card("xy1-1", "Common");
        when(playerCardRepository.findByPlayerIdAndCardId(1L, "xy1-1")).thenReturn(Optional.empty());

        BattlePassCardRewardResponse result = service.grantCard(player, card);

        assertEquals("xy1-1", result.id());
        assertEquals("Common", result.rarity());
        assertEquals(1, result.quantity());
        assertEquals(0, result.duplicateCredits());
        assertTrue(result.isNew());
        verify(playerCardRepository).save(any(PlayerCardEntity.class));
    }

    @Test
    void grantCard_existingCardBelowCap_incrementsQuantity() {
        CardEntity card = card("xy1-2", "Rare Holo");
        PlayerCardEntity existing = playerCard(player, card, 2);
        when(playerCardRepository.findByPlayerIdAndCardId(1L, "xy1-2")).thenReturn(Optional.of(existing));

        BattlePassCardRewardResponse result = service.grantCard(player, card);

        assertEquals(3, result.quantity());
        assertEquals(0, result.duplicateCredits());
        assertFalse(result.isNew());
        verify(playerCardRepository).save(existing);
    }

    @Test
    void grantCard_atMaxCopies_grantsDuplicateCreditsToBalanceAndDoesNotSaveCard() {
        CardEntity card = card("xy1-3", "Common");
        PlayerCardEntity existing = playerCard(player, card, 4);
        when(playerCardRepository.findByPlayerIdAndCardId(1L, "xy1-3")).thenReturn(Optional.of(existing));

        BattlePassCardRewardResponse result = service.grantCard(player, card);

        assertEquals(4, result.quantity());
        assertEquals(50, result.duplicateCredits());
        // Duplicate credits fold into the spendable balance: 500 + 50 = 550
        assertEquals(550, player.getCredits());
        verify(playerCardRepository, never()).save(existing);
        verify(playerRepository).save(player);
    }

    @Test
    void grantCard_ultraRareDuplicate_grants400Credits() {
        CardEntity card = card("xy1-4", "Ultra Rare");
        PlayerCardEntity existing = playerCard(player, card, 4);
        when(playerCardRepository.findByPlayerIdAndCardId(1L, "xy1-4")).thenReturn(Optional.of(existing));

        BattlePassCardRewardResponse result = service.grantCard(player, card);

        assertEquals(400, result.duplicateCredits());
        assertEquals(900, player.getCredits());
    }

    @Test
    void grantCard_rareDuplicate_grants150Credits() {
        CardEntity card = card("xy1-5", "Rare Holo");
        PlayerCardEntity existing = playerCard(player, card, 4);
        when(playerCardRepository.findByPlayerIdAndCardId(1L, "xy1-5")).thenReturn(Optional.of(existing));

        BattlePassCardRewardResponse result = service.grantCard(player, card);

        assertEquals(150, result.duplicateCredits());
    }

    @Test
    void grantCard_exRarityCountsAsUltraRare() {
        CardEntity card = card("xy1-6", "Pokémon EX");
        PlayerCardEntity existing = playerCard(player, card, 4);
        when(playerCardRepository.findByPlayerIdAndCardId(1L, "xy1-6")).thenReturn(Optional.of(existing));

        BattlePassCardRewardResponse result = service.grantCard(player, card);

        assertEquals(400, result.duplicateCredits());
    }

    @Test
    void grantCard_megaRarityCountsAsUltraRare() {
        CardEntity card = card("xy1-7", "Mega Rare");
        PlayerCardEntity existing = playerCard(player, card, 4);
        when(playerCardRepository.findByPlayerIdAndCardId(1L, "xy1-7")).thenReturn(Optional.of(existing));

        BattlePassCardRewardResponse result = service.grantCard(player, card);

        assertEquals(400, result.duplicateCredits());
    }

    @Test
    void grantCard_capExceeded_accumulatesCreditsOnBalance() {
        CardEntity card = card("xy1-8", "Common");
        PlayerCardEntity existing = playerCard(player, card, 4);
        when(playerCardRepository.findByPlayerIdAndCardId(1L, "xy1-8")).thenReturn(Optional.of(existing));

        service.grantCard(player, card);

        // 500 existing balance + 50 for a common duplicate = 550
        assertEquals(550, player.getCredits());
        verify(playerRepository).save(player);
    }

    @Test
    void grantCard_newCard_updatedAtSet() {
        CardEntity card = card("xy1-9", "Common");
        when(playerCardRepository.findByPlayerIdAndCardId(1L, "xy1-9")).thenReturn(Optional.empty());

        ArgumentCaptor<PlayerCardEntity> captor = ArgumentCaptor.forClass(PlayerCardEntity.class);
        service.grantCard(player, card);

        verify(playerCardRepository).save(captor.capture());
        assertNotNull(captor.getValue().getUpdatedAt());
        assertTrue(captor.getValue().getUpdatedAt().isBefore(Instant.now().plusSeconds(1)));
    }

    // ── duplicateValue ────────────────────────────────────────────────────

    @Test
    void duplicateValue_null_returns50() {
        assertEquals(50, service.duplicateValue(null));
    }

    @Test
    void duplicateValue_common_returns50() {
        assertEquals(50, service.duplicateValue("Common"));
    }

    @Test
    void duplicateValue_uncommon_returns50() {
        assertEquals(50, service.duplicateValue("Uncommon"));
    }

    @Test
    void duplicateValue_rare_returns150() {
        assertEquals(150, service.duplicateValue("Rare Holo"));
    }

    @Test
    void duplicateValue_ultraRare_returns400() {
        assertEquals(400, service.duplicateValue("Ultra Rare"));
    }

    @Test
    void duplicateValue_secretRare_returns400() {
        assertEquals(400, service.duplicateValue("Secret Rare"));
    }

    @Test
    void duplicateValue_promoCard_returns400() {
        assertEquals(400, service.duplicateValue("Promo"));
    }

    @Test
    void duplicateValue_exCard_returns400() {
        assertEquals(400, service.duplicateValue("Pokémon EX"));
    }

    @Test
    void duplicateValue_megaCard_returns400() {
        assertEquals(400, service.duplicateValue("MEGA"));
    }

    // ── inventoryResponse ─────────────────────────────────────────────────

    @Test
    void inventoryResponse_emptyInventory_returnsCreditsBalanceAndEmptyMaps() {
        when(inventoryRepository.findByPlayerId(1L)).thenReturn(List.of());
        when(playerCardRepository.findByPlayerId(1L)).thenReturn(List.of());

        BattlePassInventoryResponse response = service.inventoryResponse(player);

        assertEquals(500, response.credits());
        assertTrue(response.items().isEmpty());
        assertTrue(response.cards().isEmpty());
    }

    @Test
    void inventoryResponse_creditsComeFromPlayerBalance() {
        player.setCredits(750);
        when(inventoryRepository.findByPlayerId(1L)).thenReturn(List.of());
        when(playerCardRepository.findByPlayerId(1L)).thenReturn(List.of());

        BattlePassInventoryResponse response = service.inventoryResponse(player);

        assertEquals(750, response.credits());
    }

    @Test
    void inventoryResponse_withCosmetics_includesInItemsMap() {
        PlayerInventoryItemEntity sleeve = inventoryItem(player, "UNLOCK", "sleeve-pikachu", 1);
        when(inventoryRepository.findByPlayerId(1L)).thenReturn(List.of(sleeve));
        when(playerCardRepository.findByPlayerId(1L)).thenReturn(List.of());

        BattlePassInventoryResponse response = service.inventoryResponse(player);

        assertTrue(response.items().containsKey("UNLOCK:sleeve-pikachu"));
        assertEquals(1, response.items().get("UNLOCK:sleeve-pikachu"));
    }

    @Test
    void inventoryResponse_withOwnedCards_includesInCardsMap() {
        CardEntity card = card("xy1-1", "Common");
        PlayerCardEntity owned = playerCard(player, card, 2);
        when(inventoryRepository.findByPlayerId(1L)).thenReturn(List.of());
        when(playerCardRepository.findByPlayerId(1L)).thenReturn(List.of(owned));

        BattlePassInventoryResponse response = service.inventoryResponse(player);

        assertTrue(response.cards().containsKey("xy1-1"));
        assertEquals(2, response.cards().get("xy1-1"));
    }

    // ── helpers ───────────────────────────────────────────────────────────

    private CardEntity card(String id, String rarity) {
        PokemonCardEntity card = new PokemonCardEntity();
        card.setId(id);
        card.setName("Card " + id);
        card.setImageUrl("/" + id + ".png");
        card.setRarity(rarity);
        return card;
    }

    private PlayerCardEntity playerCard(PlayerEntity player, CardEntity card, int quantity) {
        PlayerCardEntity entity = new PlayerCardEntity();
        entity.setPlayer(player);
        entity.setCard(card);
        entity.setQuantity(quantity);
        entity.setUpdatedAt(Instant.now());
        return entity;
    }

    private PlayerInventoryItemEntity inventoryItem(
            PlayerEntity player, String type, String key, int quantity
    ) {
        PlayerInventoryItemEntity item = new PlayerInventoryItemEntity();
        item.setPlayer(player);
        item.setItemType(type);
        item.setItemKey(key);
        item.setQuantity(quantity);
        item.setUpdatedAt(Instant.now());
        return item;
    }
}
