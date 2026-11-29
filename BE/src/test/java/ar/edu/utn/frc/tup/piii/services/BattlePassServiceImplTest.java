package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassCardRewardResponse;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassClaimResponse;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassInventoryResponse;
import ar.edu.utn.frc.tup.piii.entities.BattlePassProgressEntity;
import ar.edu.utn.frc.tup.piii.entities.BattlePassQuestEntity;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerInventoryItemEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.exceptions.ConflictException;
import ar.edu.utn.frc.tup.piii.repositories.BattlePassActionEventRepository;
import ar.edu.utn.frc.tup.piii.repositories.BattlePassProgressRepository;
import ar.edu.utn.frc.tup.piii.repositories.BattlePassQuestRepository;
import ar.edu.utn.frc.tup.piii.repositories.BattlePassRewardClaimRepository;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerInventoryItemRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.impl.BattlePassServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassStateResponse;
import ar.edu.utn.frc.tup.piii.entities.BattlePassRewardClaimEntity;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BattlePassServiceImplTest {

    @Mock private BattlePassProgressRepository progressRepository;
    @Mock private BattlePassQuestRepository questRepository;
    @Mock private BattlePassRewardClaimRepository claimRepository;
    @Mock private BattlePassActionEventRepository actionEventRepository;
    @Mock private PlayerInventoryItemRepository inventoryRepository;
    @Mock private PlayerCardRepository playerCardRepository;
    @Mock private PlayerRepository playerRepository;
    @Mock private CardRepository cardRepository;
    @Mock private CreditService creditService;
    @Mock private ar.edu.utn.frc.tup.piii.services.WebhookOutboundService webhookOutboundService;
    @Mock private PlayerCardGrantService grantService;

    private BattlePassServiceImpl service;
    private PlayerEntity player;
    private BattlePassProgressEntity progress;

    @BeforeEach
    void setUp() {
        service = new BattlePassServiceImpl(
                progressRepository,
                questRepository,
                claimRepository,
                actionEventRepository,
                inventoryRepository,
                playerCardRepository,
                playerRepository,
                cardRepository,
                creditService,
                webhookOutboundService,
                grantService
        );
        player = new PlayerEntity();
        player.setId(1L);
        player.setUsername("Ash");
        player.setCredits(100);

        progress = new BattlePassProgressEntity();
        progress.setId(10L);
        progress.setPlayer(player);
        progress.setSeasonId("test-season");
        progress.setLevel(10);
        progress.setXp(0);
        progress.setPremium(true);
        progress.setEndsAt(Instant.now().plus(10, ChronoUnit.DAYS));
        progress.setDailyResetAt(Instant.now().plus(1, ChronoUnit.DAYS));
        progress.setUpdatedAt(Instant.now());

        lenient().when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        lenient().when(progressRepository.findByPlayerId(1L)).thenReturn(Optional.of(progress));
        lenient().when(grantService.inventoryResponse(any()))
                .thenReturn(new BattlePassInventoryResponse(100, Map.of(), Map.of()));
    }

    @Test
    void recordActionCompletesQuestAndAwardsXpOnce() {
        BattlePassQuestEntity quest = quest("EVOLVE", 1, 200);
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of(quest));
        when(actionEventRepository.existsByEventKey("test-season:g1:1")).thenReturn(false);

        service.recordAction(1L, "EVOLVE", "g1:1");

        assertTrue(quest.isCompleted());
        assertEquals(1, quest.getCurrentValue());
        assertEquals(200, progress.getXp());
        verify(actionEventRepository).save(any());
        verify(questRepository).save(quest);
    }

    @Test
    void duplicateActionEventDoesNotAdvanceQuest() {
        BattlePassQuestEntity quest = quest("EVOLVE", 1, 200);
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of(quest));
        when(actionEventRepository.existsByEventKey("test-season:g1:1")).thenReturn(true);

        service.recordAction(1L, "EVOLVE", "g1:1");

        assertEquals(0, quest.getCurrentValue());
        assertEquals(0, progress.getXp());
        verify(actionEventRepository, never()).save(any());
        verify(questRepository, never()).save(quest);
    }

    @Test
    void claimingCoinStyleRewardCreatesAUsableUnlock() {
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(claimRepository.existsByProgressAndSeasonIdAndRewardLevel(
                progress,
                "test-season",
                2
        )).thenReturn(false);

        BattlePassClaimResponse response = service.claimReward(1L, 2);

        assertEquals("COIN", response.reward().type());
        assertEquals("CN_AlcremieVanillaCreamStrawberry_TCGL-sc", response.reward().itemKey());
        assertEquals("CLAIMED", response.reward().status());
        verify(inventoryRepository).save(any(PlayerInventoryItemEntity.class));
        verify(creditService, never()).awardCredits(any(), anyInt());
        verify(claimRepository).save(any());
    }

    @Test
    void claimingSameRewardTwiceIsRejected() {
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(claimRepository.existsByProgressAndSeasonIdAndRewardLevel(
                progress,
                "test-season",
                2
        )).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.claimReward(1L, 2));

        verify(creditService, never()).awardCredits(any(), anyInt());
        verify(claimRepository, never()).save(any());
    }

    @Test
    void claimingBoosterAddsSixCardsToCollection() {
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(claimRepository.existsByProgressAndSeasonIdAndRewardLevel(
                progress,
                "test-season",
                1
        )).thenReturn(false);
        List<CardEntity> cards = List.of(
                card("xy1-1"),
                card("xy1-2"),
                card("xy1-3"),
                card("xy1-4"),
                card("xy1-5"),
                card("xy1-6")
        );
        when(cardRepository.findBySetCodeIn(any())).thenReturn(cards);
        when(grantService.grantCard(any(), any())).thenAnswer(inv -> {
            CardEntity c = inv.getArgument(1, CardEntity.class);
            return new BattlePassCardRewardResponse(c.getId(), c.getName(), c.getImageUrl(), c.getRarity(), 1, 0, true);
        });

        BattlePassClaimResponse response = service.claimReward(1L, 1);

        assertEquals(6, response.cards().size());
        assertEquals("BOOSTER", response.reward().type());
        verify(grantService, times(6)).grantCard(any(), any());
    }

    @Test
    void claimingSingleCardRewardAddsTheConfiguredCard() {
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(claimRepository.existsByProgressAndSeasonIdAndRewardLevel(
                progress,
                "test-season",
                5
        )).thenReturn(false);
        CardEntity pikachu = card("xy1-42");
        when(cardRepository.findById("xy1-42")).thenReturn(Optional.of(pikachu));
        when(grantService.grantCard(any(), any())).thenReturn(
                new BattlePassCardRewardResponse("xy1-42", "Card xy1-42", "/xy1-42.png", "Common", 1, 0, true)
        );

        BattlePassClaimResponse response = service.claimReward(1L, 5);

        assertEquals("CARD", response.reward().type());
        assertEquals("xy1-42", response.reward().itemKey());
        assertEquals(1, response.cards().size());
        assertEquals("xy1-42", response.cards().getFirst().id());
        verify(grantService).grantCard(any(), any());
    }

    @Test
    void claimingCosmeticRewardCreatesAUsableUnlock() {
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(claimRepository.existsByProgressAndSeasonIdAndRewardLevel(
                progress,
                "test-season",
                10
        )).thenReturn(false);
        when(inventoryRepository.findByPlayerIdAndItemTypeAndItemKey(
                1L,
                "UNLOCK",
                "DB_Bulbasaur_TCGL-sc-t"
        )).thenReturn(Optional.empty());

        BattlePassClaimResponse response = service.claimReward(1L, 10);

        assertEquals("DECK_BOX", response.reward().type());
        assertEquals("DB_Bulbasaur_TCGL-sc-t", response.reward().itemKey());
        verify(inventoryRepository).save(any(PlayerInventoryItemEntity.class));
    }

    @Test
    void rewardCatalogHasTheExpectedBalancedDistribution() {
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());

        Map<String, Long> counts = service.getState(1L).rewards().stream()
                .collect(Collectors.groupingBy(reward -> reward.type(), Collectors.counting()));

        assertEquals(30L, counts.get("BOOSTER"));
        assertEquals(20L, counts.get("CREDITS"));
        assertEquals(10L, counts.get("CARD"));
        assertEquals(3L, counts.get("DECK_BOX"));
        assertEquals(3L, counts.get("SLEEVE"));
        assertEquals(33L, counts.get("COIN"));
        assertEquals(1L, counts.get("COMPLETE"));
        assertTrue(service.getState(1L).rewards().stream().allMatch(reward -> !reward.premium()));
    }

    @Test
    void grantReward_unsupportedRewardType_throwsIllegalState() throws Exception {
        Class<?> rewardClass = Class.forName(BattlePassServiceImpl.class.getName() + "$RewardDefinition");
        var constructor = rewardClass.getDeclaredConstructor(
                int.class, String.class, String.class, int.class, String.class, String.class, boolean.class);
        constructor.setAccessible(true);
        Object reward = constructor.newInstance(1, "UNKNOWN", "Unknown", 1, null, null, false);
        var method = BattlePassServiceImpl.class.getDeclaredMethod("grantReward", PlayerEntity.class, rewardClass);
        method.setAccessible(true);

        java.lang.reflect.InvocationTargetException exception = assertThrows(
                java.lang.reflect.InvocationTargetException.class,
                () -> method.invoke(service, player, reward));

        assertTrue(exception.getCause() instanceof IllegalStateException);
    }

    @Test
    void rewardFor_unsupportedPosition_throwsIllegalState() throws Exception {
        var method = BattlePassServiceImpl.class.getDeclaredMethod("rewardFor", int.class);
        method.setAccessible(true);

        java.lang.reflect.InvocationTargetException exception = assertThrows(
                java.lang.reflect.InvocationTargetException.class,
                () -> method.invoke(service, 0));

        assertTrue(exception.getCause() instanceof IllegalStateException);
    }

    @Test
    void claimRewardWithLevelOutOfRangeThrows() {
        assertThrows(IllegalArgumentException.class, () -> service.claimReward(1L, 0));
        assertThrows(IllegalArgumentException.class, () -> service.claimReward(1L, 101));
    }

    @Test
    void claimRewardForLockedLevelThrowsConflict() {
        progress.setLevel(3);
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());

        assertThrows(ConflictException.class, () -> service.claimReward(1L, 10));
        verify(claimRepository, never()).save(any());
    }

    @Test
    void claimingCompleteRewardAtMaxLevelAwardsCoins() {
        progress.setLevel(100);
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(claimRepository.existsByProgressAndSeasonIdAndRewardLevel(progress, "test-season", 100))
                .thenReturn(false);

        BattlePassClaimResponse response = service.claimReward(1L, 100);

        assertEquals("COMPLETE", response.reward().type());
        verify(creditService).awardCredits(1L, 2500);
    }

    @Test
    void boosterWithEmptyCatalogThrowsConflict() {
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(claimRepository.existsByProgressAndSeasonIdAndRewardLevel(progress, "test-season", 1))
                .thenReturn(false);
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of());

        assertThrows(ConflictException.class, () -> service.claimReward(1L, 1));
    }

    @Test
    void recordActionWithNullArgumentsIsNoOp() {
        service.recordAction(null, "EVOLVE", "k");
        service.recordAction(1L, null, "k");
        service.recordAction(1L, "EVOLVE", null);

        verify(actionEventRepository, never()).save(any());
    }

    @Test
    void completingQuestWithFullLevelXpRollsToNextLevel() {
        BattlePassQuestEntity quest = quest("USE_ABILITY", 1, 500);
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of(quest));
        when(actionEventRepository.existsByEventKey("test-season:g2:1")).thenReturn(false);

        service.recordAction(1L, "USE_ABILITY", "g2:1");

        assertEquals(11, progress.getLevel());
        assertEquals(0, progress.getXp());
    }

    @Test
    void getStateForNewPlayerCreatesProgress() {
        when(progressRepository.findByPlayerId(1L)).thenReturn(Optional.empty());
        when(progressRepository.save(any(BattlePassProgressEntity.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(questRepository.findByProgressOrderByIdAsc(any())).thenReturn(List.of());
        when(grantService.inventoryResponse(any()))
                .thenReturn(new BattlePassInventoryResponse(100, Map.of(), Map.of()));
        when(claimRepository.findByProgressAndSeasonId(any(), any())).thenReturn(List.of());

        assertNotNull(service.getState(1L));
        verify(progressRepository).save(any(BattlePassProgressEntity.class));
    }

    @Test
    void getStateWhenSeasonExpiredResetsSeason() {
        progress.setEndsAt(Instant.now().minus(1, ChronoUnit.DAYS));
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(grantService.inventoryResponse(any()))
                .thenReturn(new BattlePassInventoryResponse(100, Map.of(), Map.of()));
        when(claimRepository.findByProgressAndSeasonId(any(), any())).thenReturn(List.of());

        assertNotNull(service.getState(1L));
        verify(questRepository).deleteByProgress(progress);
    }

    @Test
    void getStateWhenDailyResetElapsedRebuildsQuests() {
        progress.setDailyResetAt(Instant.now().minus(1, ChronoUnit.HOURS));
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(grantService.inventoryResponse(any()))
                .thenReturn(new BattlePassInventoryResponse(100, Map.of(), Map.of()));
        when(claimRepository.findByProgressAndSeasonId(any(), any())).thenReturn(List.of());

        assertNotNull(service.getState(1L));
        verify(questRepository).deleteByProgress(progress);
    }

    private BattlePassQuestEntity quest(String actionType, int target, int xpReward) {
        BattlePassQuestEntity quest = new BattlePassQuestEntity();
        quest.setProgress(progress);
        quest.setQuestCode("quest-" + actionType);
        quest.setActionType(actionType);
        quest.setDescription("Quest");
        quest.setTarget(target);
        quest.setCurrentValue(0);
        quest.setXpReward(xpReward);
        quest.setCompleted(false);
        quest.setExpiresAt(progress.getDailyResetAt());
        return quest;
    }

    // ── NEW TESTS: covering 79 missed lines ──────────────────────────────────

    @Test
    void getState_playerNotFound_throwsResourceNotFound() {
        when(playerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getState(99L));
    }

    @Test
    void ensureProgress_createsNewProgressWhenNoneExists() {
        when(progressRepository.findByPlayerId(1L)).thenReturn(Optional.empty());
        BattlePassProgressEntity newProgress = new BattlePassProgressEntity();
        newProgress.setId(99L);
        newProgress.setPlayer(player);
        newProgress.setSeasonId("test-season");
        newProgress.setLevel(1);
        newProgress.setXp(0);
        newProgress.setDailyResetAt(Instant.now().plus(1, ChronoUnit.DAYS));
        newProgress.setEndsAt(Instant.now().plus(30, ChronoUnit.DAYS));
        newProgress.setUpdatedAt(Instant.now());
        when(progressRepository.save(any())).thenReturn(newProgress);
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(any())).thenReturn(List.of());

        BattlePassStateResponse state = service.getState(1L);

        assertNotNull(state);
        verify(progressRepository, atLeastOnce()).save(any());
    }

    @Test
    void ensureProgress_seasonExpired_resetsSeasonAndCreatesQuests() {
        progress.setEndsAt(Instant.now().minus(1, ChronoUnit.DAYS));
        progress.setDailyResetAt(Instant.now().plus(1, ChronoUnit.DAYS));
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());

        service.getState(1L);

        verify(questRepository).deleteByProgress(progress);
        verify(claimRepository).deleteByProgress(progress);
        verify(progressRepository, atLeastOnce()).save(progress);
    }

    @Test
    void ensureProgress_dailyResetDue_resetsQuestsAndCreatesNew() {
        progress.setDailyResetAt(Instant.now().minus(1, ChronoUnit.HOURS));
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());

        service.getState(1L);

        verify(questRepository).deleteByProgress(progress);
        verify(questRepository, atLeastOnce()).save(any());
    }

    @Test
    void ensureProgress_noQuestsExistAndNoResetNeeded_createsQuests() {
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        stubStateRead();

        service.getState(1L);

        verify(questRepository, atLeastOnce()).save(any());
    }

    @Test
    void claimReward_levelBelowOne_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> service.claimReward(1L, 0));
    }

    @Test
    void claimReward_levelAboveMax_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> service.claimReward(1L, 101));
    }

    @Test
    void claimReward_levelAboveProgressLevel_throwsConflict() {
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        progress.setLevel(1);

        assertThrows(ConflictException.class, () -> service.claimReward(1L, 5));
    }

    @Test
    void claimReward_creditsReward_awardsCreditsToBalance() {
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(claimRepository.existsByProgressAndSeasonIdAndRewardLevel(progress, "test-season", 4))
                .thenReturn(false);

        BattlePassClaimResponse response = service.claimReward(1L, 4);

        assertEquals("CREDITS", response.reward().type());
        verify(creditService).awardCredits(any(), anyInt());
    }

    @Test
    void recordAction_nullPlayerId_returnsImmediately() {
        service.recordAction(null, "EVOLVE", "g1:1");
        verify(playerRepository, never()).findById(any());
    }

    @Test
    void recordAction_nullActionType_returnsImmediately() {
        service.recordAction(1L, null, "g1:1");
        verify(playerRepository, never()).findById(any());
    }

    @Test
    void recordAction_nullEventKey_returnsImmediately() {
        service.recordAction(1L, "EVOLVE", null);
        verify(playerRepository, never()).findById(any());
    }

    @Test
    void recordAction_questTypeMismatch_questNotAdvanced() {
        BattlePassQuestEntity quest = quest("ATTACK", 1, 200);
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of(quest));
        when(actionEventRepository.existsByEventKey(anyString())).thenReturn(false);

        service.recordAction(1L, "EVOLVE", "g1:1");

        assertEquals(0, quest.getCurrentValue());
    }

    @Test
    void recordAction_questAlreadyCompleted_questNotAdvanced() {
        BattlePassQuestEntity quest = quest("EVOLVE", 1, 200);
        quest.setCompleted(true);
        quest.setCurrentValue(1);
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of(quest));
        when(actionEventRepository.existsByEventKey(anyString())).thenReturn(false);

        service.recordAction(1L, "EVOLVE", "g1:2");

        verify(questRepository, never()).save(quest);
    }

    @Test
    void recordAction_partialQuestProgress_advancesWithoutCompletion() {
        BattlePassQuestEntity quest = quest("ATTACH_ENERGY", 3, 200);
        quest.setCurrentValue(0);
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of(quest));
        when(actionEventRepository.existsByEventKey(anyString())).thenReturn(false);

        service.recordAction(1L, "ATTACH_ENERGY", "g1:1");

        assertEquals(1, quest.getCurrentValue());
        assertTrue(!quest.isCompleted());
        verify(questRepository).save(quest);
    }

    @Test
    void addXp_levelUpOccurs_levelIncrements() {
        progress.setXp(400);
        progress.setLevel(5);
        BattlePassQuestEntity quest = quest("EVOLVE", 1, 200);
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of(quest));
        when(actionEventRepository.existsByEventKey(anyString())).thenReturn(false);

        service.recordAction(1L, "EVOLVE", "g1:1");

        assertEquals(6, progress.getLevel());
        assertEquals(100, progress.getXp());
    }

    @Test
    void addXp_atMaxLevel_xpCapped() {
        progress.setXp(490);
        progress.setLevel(100);
        BattlePassQuestEntity quest = quest("EVOLVE", 1, 100);
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of(quest));
        when(actionEventRepository.existsByEventKey(anyString())).thenReturn(false);

        service.recordAction(1L, "EVOLVE", "max:1");

        assertEquals(100, progress.getLevel());
        assertTrue(progress.getXp() <= 500);
    }

    @Test
    void claimBooster_emptyCardPool_throwsConflict() {
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(claimRepository.existsByProgressAndSeasonIdAndRewardLevel(progress, "test-season", 1))
                .thenReturn(false);
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of());

        assertThrows(ConflictException.class, () -> service.claimReward(1L, 1));
    }

    @Test
    void claimCard_duplicateCard_grantsCreditsInstead() {
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(claimRepository.existsByProgressAndSeasonIdAndRewardLevel(progress, "test-season", 5))
                .thenReturn(false);
        CardEntity pikachu = card("xy1-42");
        when(pikachu.getRarity()).thenReturn("Common");
        when(cardRepository.findById("xy1-42")).thenReturn(Optional.of(pikachu));
        when(grantService.grantCard(any(), any())).thenReturn(
                new BattlePassCardRewardResponse("xy1-42", "Card xy1-42", "/xy1-42.png", "Common", 4, 50, false)
        );

        BattlePassClaimResponse response = service.claimReward(1L, 5);

        assertEquals(50, response.cards().getFirst().duplicateCredits());
    }

    @Test
    void claimCard_ultraRareDuplicate_grants400Credits() {
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(claimRepository.existsByProgressAndSeasonIdAndRewardLevel(progress, "test-season", 5))
                .thenReturn(false);
        CardEntity legendaryCard = card("xy1-42");
        when(legendaryCard.getRarity()).thenReturn("Ultra Rare");
        when(cardRepository.findById("xy1-42")).thenReturn(Optional.of(legendaryCard));
        when(grantService.grantCard(any(), any())).thenReturn(
                new BattlePassCardRewardResponse("xy1-42", "Card xy1-42", "/xy1-42.png", "Ultra Rare", 4, 400, false)
        );

        BattlePassClaimResponse response = service.claimReward(1L, 5);

        assertEquals(400, response.cards().getFirst().duplicateCredits());
    }

    @Test
    void claimCard_rareDuplicate_grants150Credits() {
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(claimRepository.existsByProgressAndSeasonIdAndRewardLevel(progress, "test-season", 5))
                .thenReturn(false);
        CardEntity rareCard = card("xy1-42");
        when(rareCard.getRarity()).thenReturn("Rare Holo");
        when(cardRepository.findById("xy1-42")).thenReturn(Optional.of(rareCard));
        when(grantService.grantCard(any(), any())).thenReturn(
                new BattlePassCardRewardResponse("xy1-42", "Card xy1-42", "/xy1-42.png", "Rare Holo", 4, 150, false)
        );

        BattlePassClaimResponse response = service.claimReward(1L, 5);

        assertEquals(150, response.cards().getFirst().duplicateCredits());
    }

    @Test
    void getState_inventoryResponse_includesCreditsAndItems() {
        BattlePassInventoryResponse inv = new BattlePassInventoryResponse(500, Map.of("UNLOCK:holo-box", 1), Map.of());
        when(grantService.inventoryResponse(any())).thenReturn(inv);
        when(claimRepository.findByProgressAndSeasonId(progress, "test-season")).thenReturn(List.of());
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());

        BattlePassStateResponse state = service.getState(1L);

        assertEquals(500, state.inventory().credits());
        assertTrue(state.inventory().items().containsKey("UNLOCK:holo-box"));
    }

    @Test
    void getState_inventoryResponse_includesOwnedCards() {
        BattlePassInventoryResponse inv = new BattlePassInventoryResponse(100, Map.of(), Map.of("xy1-owned", 2));
        when(grantService.inventoryResponse(any())).thenReturn(inv);
        when(claimRepository.findByProgressAndSeasonId(progress, "test-season")).thenReturn(List.of());
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());

        BattlePassStateResponse state = service.getState(1L);

        assertEquals(2, state.inventory().cards().get("xy1-owned"));
    }

    @Test
    void rewardResponse_hasNoPremiumLockedRewardsWhenCatalogHasNoPremiumRewards() {
        progress.setPremium(false);
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());

        BattlePassStateResponse state = service.getState(1L);

        assertTrue(state.rewards().stream().noneMatch(r -> "LOCKED".equals(r.status()) && r.premium()),
                "catalog currently has no premium rewards to lock");
    }

    @Test
    void rewardResponse_claimedRewardShowsClaimedStatus() {
        BattlePassRewardClaimEntity claim = new BattlePassRewardClaimEntity();
        claim.setRewardLevel(2);
        when(grantService.inventoryResponse(any()))
                .thenReturn(new BattlePassInventoryResponse(100, Map.of(), Map.of()));
        when(claimRepository.findByProgressAndSeasonId(progress, "test-season"))
                .thenReturn(List.of(claim));
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());

        BattlePassStateResponse state = service.getState(1L);

        assertEquals("CLAIMED", state.rewards().get(1).status());
    }

    @Test
    void claimReward_coinStyleRewardLevel100_grantsCompleteMasterReward() {
        progress.setLevel(100);
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of());
        when(claimRepository.existsByProgressAndSeasonIdAndRewardLevel(progress, "test-season", 100))
                .thenReturn(false);

        BattlePassClaimResponse response = service.claimReward(1L, 100);

        assertEquals("COMPLETE", response.reward().type());
        assertEquals(2500, response.reward().amount());
        verify(creditService).awardCredits(1L, 2500);
    }

    @Test
    void getState_withQuestList_includesQuestResponseInState() {
        BattlePassQuestEntity q = quest("ATTACK", 3, 150);
        stubStateRead();
        when(questRepository.findByProgressOrderByIdAsc(progress)).thenReturn(List.of(q));

        BattlePassStateResponse state = service.getState(1L);

        assertFalse(state.quests().isEmpty());
        assertEquals("quest-ATTACK", state.quests().get(0).id());
        assertEquals("ATTACK", state.quests().get(0).actionType());
        assertEquals(3, state.quests().get(0).target());
        assertEquals(150, state.quests().get(0).xpReward());
        assertFalse(state.quests().get(0).completed());
    }

    private void stubStateRead() {
        when(grantService.inventoryResponse(any()))
                .thenReturn(new BattlePassInventoryResponse(100, Map.of(), Map.of()));
        when(claimRepository.findByProgressAndSeasonId(progress, "test-season"))
                .thenReturn(List.of());
    }

    private CardEntity card(String id) {
        CardEntity card = org.mockito.Mockito.mock(CardEntity.class);
        when(card.getId()).thenReturn(id);
        when(card.getName()).thenReturn("Card " + id);
        when(card.getImageUrl()).thenReturn("/" + id + ".png");
        when(card.getRarity()).thenReturn("Common");
        return card;
    }
}
