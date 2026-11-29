package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.configs.PackCatalog;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassCardRewardResponse;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassInventoryResponse;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackOpenResponse;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.impl.PackServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PackServiceImplTest {

    @Mock private PackCatalog packCatalog;
    @Mock private PlayerRepository playerRepository;
    @Mock private CardRepository cardRepository;
    @Mock private CreditService creditService;
    @Mock private PlayerCardGrantService grantService;
    @Mock private WebhookOutboundService webhookOutboundService;

    private PackServiceImpl service;
    private PlayerEntity player;

    @BeforeEach
    void setUp() {
        service = new PackServiceImpl(
                packCatalog, playerRepository, cardRepository,
                creditService, grantService, webhookOutboundService
        );
        player = new PlayerEntity();
        player.setId(1L);
        player.setUsername("Ash");
        player.setCredits(1000);
    }

    @Test
    void openPack_unknownPackId_throwsResourceNotFound() {
        when(packCatalog.find("unknown")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.openPack(1L, "unknown"));

        verify(creditService, never()).spendCredits(anyLong(), anyInt());
    }

    @Test
    void openPack_unknownPlayerId_throwsResourceNotFound() {
        PackCatalog.PackDefinition pack = new PackCatalog.PackDefinition("xy-base", 500, "xy1", "standard");
        when(packCatalog.find("xy-base")).thenReturn(Optional.of(pack));
        when(playerRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.openPack(1L, "xy-base"));

        verify(creditService, never()).spendCredits(anyLong(), anyInt());
    }

    @Test
    void openPack_insufficientCoins_propagatesBadRequestException() {
        PackCatalog.PackDefinition pack = new PackCatalog.PackDefinition("xy-base", 500, "xy1", "standard");
        when(packCatalog.find("xy-base")).thenReturn(Optional.of(pack));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(creditService.spendCredits(1L, 500)).thenThrow(new BadRequestException("Insufficient coins"));

        assertThrows(BadRequestException.class, () -> service.openPack(1L, "xy-base"));

        verify(grantService, never()).grantCard(any(), any());
    }

    @Test
    void openPack_standardPack_rollsSixCards() {
        PackCatalog.PackDefinition pack = new PackCatalog.PackDefinition("xy-base", 500, "xy1", "standard");
        when(packCatalog.find("xy-base")).thenReturn(Optional.of(pack));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(cardRepository.findBySetCodeIn(any())).thenReturn(buildPool());
        stubGrantCard();
        stubInventory();

        PackOpenResponse response = service.openPack(1L, "xy-base");

        assertEquals(6, response.cards().size());
        verify(creditService).spendCredits(1L, 500);
        verify(grantService, times(6)).grantCard(any(), any());
        verify(webhookOutboundService).notifyPackOpened(anyLong(), any());
    }

    @Test
    void openPack_premiumPack_rollsSixCards() {
        PackCatalog.PackDefinition pack = new PackCatalog.PackDefinition("obsidian-premium", 1200, "mixed", "premium");
        when(packCatalog.find("obsidian-premium")).thenReturn(Optional.of(pack));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(cardRepository.findBySetCodeIn(any())).thenReturn(buildPool());
        stubGrantCard();
        stubInventory();

        PackOpenResponse response = service.openPack(1L, "obsidian-premium");

        assertEquals(6, response.cards().size());
        verify(creditService).spendCredits(1L, 1200);
    }

    @Test
    void openPack_inventoryResponseIncludedInResult() {
        PackCatalog.PackDefinition pack = new PackCatalog.PackDefinition("xy-base", 500, "xy1", "standard");
        when(packCatalog.find("xy-base")).thenReturn(Optional.of(pack));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(cardRepository.findBySetCodeIn(any())).thenReturn(buildPool());
        stubGrantCard();
        BattlePassInventoryResponse inv = new BattlePassInventoryResponse(150, Map.of(), Map.of("xy1-1", 1));
        when(grantService.inventoryResponse(any())).thenReturn(inv);

        PackOpenResponse response = service.openPack(1L, "xy-base");

        assertEquals(150, response.inventory().credits());
        assertTrue(response.inventory().cards().containsKey("xy1-1"));
    }

    @Test
    void openPack_newCard_isNewFlagTrue() {
        PackCatalog.PackDefinition pack = new PackCatalog.PackDefinition("xy-base", 500, "xy1", "standard");
        when(packCatalog.find("xy-base")).thenReturn(Optional.of(pack));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(cardRepository.findBySetCodeIn(any())).thenReturn(buildPool());
        when(grantService.grantCard(any(), any())).thenReturn(
                new BattlePassCardRewardResponse("xy1-1", "Card", "/img.png", "Common", 1, 0, true)
        );
        stubInventory();

        PackOpenResponse response = service.openPack(1L, "xy-base");

        assertTrue(response.cards().stream().allMatch(c -> c.isNew()));
    }

    @Test
    void openPack_duplicateCard_isNewFlagFalse() {
        PackCatalog.PackDefinition pack = new PackCatalog.PackDefinition("xy-base", 500, "xy1", "standard");
        when(packCatalog.find("xy-base")).thenReturn(Optional.of(pack));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(cardRepository.findBySetCodeIn(any())).thenReturn(buildPool());
        // duplicateCredits > 0 means cap exceeded
        when(grantService.grantCard(any(), any())).thenReturn(
                new BattlePassCardRewardResponse("xy1-1", "Card", "/img.png", "Common", 4, 50, false)
        );
        stubInventory();

        PackOpenResponse response = service.openPack(1L, "xy-base");

        assertFalse(response.cards().stream().anyMatch(c -> c.isNew()));
    }

    @Test
    void openPack_mixedSetCode_usesMultipleSets() {
        PackCatalog.PackDefinition pack = new PackCatalog.PackDefinition("obsidian-premium", 1200, "mixed", "premium");
        when(packCatalog.find("obsidian-premium")).thenReturn(Optional.of(pack));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(cardRepository.findBySetCodeIn(any())).thenReturn(buildPool());
        stubGrantCard();
        stubInventory();

        service.openPack(1L, "obsidian-premium");

        // "mixed" setCode should query with multiple set codes (not just one)
        verify(cardRepository).findBySetCodeIn(
                org.mockito.ArgumentMatchers.argThat(s -> s.size() > 1)
        );
    }

    @Test
    void openPack_webhookCalledWithGrantedCards() {
        PackCatalog.PackDefinition pack = new PackCatalog.PackDefinition("xy-base", 500, "xy1", "standard");
        when(packCatalog.find("xy-base")).thenReturn(Optional.of(pack));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(cardRepository.findBySetCodeIn(any())).thenReturn(buildPool());
        stubGrantCard();
        stubInventory();

        service.openPack(1L, "xy-base");

        verify(webhookOutboundService).notifyPackOpened(
                org.mockito.ArgumentMatchers.eq(1L),
                org.mockito.ArgumentMatchers.argThat(list -> list.size() == 6)
        );
    }

    @Test
    void openPack_coinsDeductedBeforeCardGrant() {
        PackCatalog.PackDefinition pack = new PackCatalog.PackDefinition("xy-base", 500, "xy1", "standard");
        when(packCatalog.find("xy-base")).thenReturn(Optional.of(pack));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(creditService.spendCredits(1L, 500)).thenThrow(new BadRequestException("Not enough coins"));

        assertThrows(BadRequestException.class, () -> service.openPack(1L, "xy-base"));

        // Card grant must NOT have been called if coins failed
        verify(grantService, never()).grantCard(any(), any());
    }

    @Test
    void openPack_duplicateCreditsRetainedInResult() {
        PackCatalog.PackDefinition pack = new PackCatalog.PackDefinition("xy-base", 500, "xy1", "standard");
        when(packCatalog.find("xy-base")).thenReturn(Optional.of(pack));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(cardRepository.findBySetCodeIn(any())).thenReturn(buildPool());
        when(grantService.grantCard(any(), any())).thenReturn(
                new BattlePassCardRewardResponse("xy1-1", "Pikachu", "/pikachu.png", "Common", 4, 50, false)
        );
        stubInventory();

        PackOpenResponse response = service.openPack(1L, "xy-base");

        assertTrue(response.cards().stream().allMatch(c -> c.duplicateCredits() == 50));
    }

    @Test
    void openPack_standardPack_spendsCostDeclaredInCatalog() {
        PackCatalog.PackDefinition pack = new PackCatalog.PackDefinition("plasma-blast", 500, "bw10", "standard");
        when(packCatalog.find("plasma-blast")).thenReturn(Optional.of(pack));
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(cardRepository.findBySetCodeIn(any())).thenReturn(buildPool());
        stubGrantCard();
        stubInventory();

        service.openPack(1L, "plasma-blast");

        verify(creditService).spendCredits(1L, 500);
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    /**
     * Builds a pool of 20 cards spread across all four tiers so roll logic
     * can pick from any category without hitting the empty-pool edge case.
     */
    private List<CardEntity> buildPool() {
        List<CardEntity> pool = new ArrayList<>();
        // 8 commons
        for (int i = 1; i <= 8; i++) pool.add(card("xy1-" + i, "Common"));
        // 5 uncommons
        for (int i = 9; i <= 13; i++) pool.add(card("xy1-" + i, "Uncommon"));
        // 4 rares
        for (int i = 14; i <= 17; i++) pool.add(card("xy1-" + i, "Rare Holo"));
        // 3 ultra-rares
        for (int i = 18; i <= 20; i++) pool.add(card("xy1-" + i, "Ultra Rare"));
        return pool;
    }

    private CardEntity card(String id, String rarity) {
        PokemonCardEntity card = new PokemonCardEntity();
        card.setId(id);
        card.setName("Card " + id);
        card.setImageUrl("/" + id + ".png");
        card.setRarity(rarity);
        return card;
    }

    private void stubGrantCard() {
        when(grantService.grantCard(any(), any())).thenAnswer(inv -> {
            CardEntity c = inv.getArgument(1, CardEntity.class);
            return new BattlePassCardRewardResponse(c.getId(), c.getName(), c.getImageUrl(), c.getRarity(), 1, 0, true);
        });
    }

    private void stubInventory() {
        when(grantService.inventoryResponse(any())).thenReturn(
                new BattlePassInventoryResponse(500, Map.of(), Map.of())
        );
    }
}
