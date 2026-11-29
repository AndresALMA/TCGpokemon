package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassCardRewardResponse;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassClaimResponse;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassInventoryResponse;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassQuestResponse;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassRewardResponse;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassStateResponse;
import ar.edu.utn.frc.tup.piii.entities.BattlePassActionEventEntity;
import ar.edu.utn.frc.tup.piii.entities.BattlePassProgressEntity;
import ar.edu.utn.frc.tup.piii.entities.BattlePassQuestEntity;
import ar.edu.utn.frc.tup.piii.entities.BattlePassRewardClaimEntity;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerInventoryItemEntity;
import ar.edu.utn.frc.tup.piii.exceptions.ConflictException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.BattlePassActionEventRepository;
import ar.edu.utn.frc.tup.piii.repositories.BattlePassProgressRepository;
import ar.edu.utn.frc.tup.piii.repositories.BattlePassQuestRepository;
import ar.edu.utn.frc.tup.piii.repositories.BattlePassRewardClaimRepository;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerInventoryItemRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.BattlePassService;
import ar.edu.utn.frc.tup.piii.services.CreditService;
import ar.edu.utn.frc.tup.piii.services.PlayerCardGrantService;
import ar.edu.utn.frc.tup.piii.services.WebhookOutboundService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional
public class BattlePassServiceImpl implements BattlePassService {

    static final int XP_PER_LEVEL = 500;
    static final String CURRENT_SEASON_ID = "chaos-creciente-2026-01";
    static final Instant CURRENT_SEASON_END = Instant.parse("2026-07-15T02:59:59Z");
    private static final int MAX_LEVEL = 100;
    private static final int NEXT_SEASON_DAYS = 35;
    private static final Set<String> SUPPORTED_SETS = Set.of("xy1", "bw10", "sv3pt5");
    private static final List<RewardDefinition> CARD_REWARDS = List.of(
            cardReward("xy1-42", "Pikachu"),
            cardReward("xy1-14", "Chesnaught"),
            cardReward("xy1-26", "Delphox"),
            cardReward("xy1-29", "Blastoise-EX"),
            cardReward("xy1-1", "Venusaur-EX"),
            cardReward("bw10-20", "Suicune"),
            cardReward("bw10-9", "Virizion-EX"),
            cardReward("bw10-11", "Genesect-EX"),
            cardReward("xy1-79", "Yveltal-EX"),
            cardReward("xy1-146", "Xerneas-EX Ultra")
    );
    private static final List<RewardDefinition> COIN_STYLE_REWARDS = List.of(
            coinReward("Moneda Alcremie", "CN_AlcremieVanillaCreamStrawberry_TCGL-sc"),
            coinReward("Moneda Charizard Gigamax", "CN_CharizardGigantamax_GLDI-t"),
            coinReward("Moneda Charmander", "CN_Charmander_TCGL-sc"),
            coinReward("Moneda Cutiefly", "CN_Cutiefly_TCGL-sc"),
            coinReward("Moneda Deerling Otoño", "CN_DeerlingAutumnForm_TCGL-sc"),
            coinReward("Moneda Deerling Primavera", "CN_DeerlingSpringForm_TCGL-sc"),
            coinReward("Moneda Deerling Verano", "CN_DeerlingSummerForm_TCGL-sc"),
            coinReward("Moneda Deerling Invierno", "CN_DeerlingWinterForm_TCGL-sc"),
            coinReward("Moneda Delibird", "CN_Delibird_TCGL-sc"),
            coinReward("Moneda Mega Diancie", "CN_DiancieMega-02_PNKR-t"),
            coinReward("Moneda Diglett", "CN_Diglett_TCGL-sc"),
            coinReward("Moneda Dondozo y Tatsugiri", "CN_DondozoTatsugiri_TCGL-sc"),
            coinReward("Moneda Drampa", "CN_Drampa_TCGL-sc"),
            coinReward("Moneda Dratini", "CN_Dratini_TCGL-sc"),
            coinReward("Moneda Eevee Pokéween", "CN_EeveePokeween2025_TCGL-event"),
            coinReward("Moneda Gastly", "CN_Gastly_TCGL-sc"),
            coinReward("Moneda Mega Gengar", "CN_GengarMega-02_PRPR-t"),
            coinReward("Moneda Greavard", "CN_Greavard_TCGL-sc"),
            coinReward("Moneda Growlithe", "CN_Growlithe_TCGL-sc"),
            coinReward("Moneda Lechonk", "CN_Lechonk_TCGL-sc"),
            coinReward("Moneda Love Ball", "CN_LoveBall_TCGL-default"),
            coinReward("Moneda Luvdisc", "CN_Luvdisc_TCGL-sc"),
            coinReward("Moneda Meditite", "CN_Meditite_TCGL-sc"),
            coinReward("Moneda Mew", "CN_Mew_PNKR-t"),
            coinReward("Moneda Ninetales de Alola", "CN_NinetalesAlolan_BLUF-t"),
            coinReward("Moneda Pikachu", "CN_Pikachu_TCGL-sc"),
            coinReward("Moneda Pikachu Amarilla", "CN_Pikachu-02_YEL-SLV-t"),
            coinReward("Moneda Riolu", "CN_Riolu_TCGL-sc"),
            coinReward("Moneda Scorbunny", "CN_Scorbunny_TCGL-sc"),
            coinReward("Moneda Smoliv", "CN_Smoliv_TCGL-sc")
    );
    private static final List<RewardDefinition> COSMETIC_REWARDS = List.of(
            cosmeticReward("DECK_BOX", "Caja Bulbasaur", "DB_Bulbasaur_TCGL-sc-t", "cajas"),
            cosmeticReward("SLEEVE", "Funda Bulbasaur", "CS_Bulbasaur_TCGL-sc-t", "fundas"),
            cosmeticReward("COIN", "Moneda Bulbasaur", "CN_Bulbasaur_TCGL-sc", "monedas"),
            cosmeticReward("DECK_BOX", "Caja Mega Charizard", "DB_CharizardXMega_ME2_ETB-t", "cajas"),
            cosmeticReward("SLEEVE", "Funda Mega Charizard", "CS_CharizardXMega_ME2_ETB-t", "fundas"),
            cosmeticReward("COIN", "Moneda Mega Charizard", "CN_CharizardXMega_ME2_ETB_LBLR-t", "monedas"),
            cosmeticReward("DECK_BOX", "Caja Arceus", "DB_Arceus_SWSH9_ETB-t", "cajas"),
            cosmeticReward("SLEEVE", "Funda Arceus", "CS_Arceus_SWSH9_ETB-t", "fundas"),
            cosmeticReward("COIN", "Moneda Alola Partners", "CN_AlolaPartners", "monedas")
    );

    private final BattlePassProgressRepository progressRepository;
    private final BattlePassQuestRepository questRepository;
    private final BattlePassRewardClaimRepository claimRepository;
    private final BattlePassActionEventRepository actionEventRepository;
    private final PlayerInventoryItemRepository inventoryRepository;
    private final PlayerCardRepository playerCardRepository;
    private final PlayerRepository playerRepository;
    private final CardRepository cardRepository;
    private final CreditService creditService;
    private final WebhookOutboundService webhookOutboundService;
    private final PlayerCardGrantService playerCardGrantService;

    public BattlePassServiceImpl(
            BattlePassProgressRepository progressRepository,
            BattlePassQuestRepository questRepository,
            BattlePassRewardClaimRepository claimRepository,
            BattlePassActionEventRepository actionEventRepository,
            PlayerInventoryItemRepository inventoryRepository,
            PlayerCardRepository playerCardRepository,
            PlayerRepository playerRepository,
            CardRepository cardRepository,
            CreditService creditService,
            WebhookOutboundService webhookOutboundService,
            PlayerCardGrantService playerCardGrantService
    ) {
        this.progressRepository = progressRepository;
        this.questRepository = questRepository;
        this.claimRepository = claimRepository;
        this.actionEventRepository = actionEventRepository;
        this.inventoryRepository = inventoryRepository;
        this.playerCardRepository = playerCardRepository;
        this.playerRepository = playerRepository;
        this.cardRepository = cardRepository;
        this.creditService = creditService;
        this.webhookOutboundService = webhookOutboundService;
        this.playerCardGrantService = playerCardGrantService;
    }

    @Override
    public BattlePassStateResponse getState(Long playerId) {
        BattlePassProgressEntity progress = ensureProgress(playerId);
        return toState(progress);
    }

    @Override
    public BattlePassClaimResponse claimReward(Long playerId, int level) {
        if (level < 1 || level > MAX_LEVEL) {
            throw new IllegalArgumentException("Reward level must be between 1 and 100.");
        }

        BattlePassProgressEntity progress = ensureProgress(playerId);
        RewardDefinition reward = rewardFor(level);

        if (level > progress.getLevel()) {
            throw new ConflictException("Reward level " + level + " is still locked.");
        }
        if (reward.premium() && !progress.isPremium()) {
            throw new ConflictException("A premium pass is required for this reward.");
        }
        if (claimRepository.existsByProgressAndSeasonIdAndRewardLevel(
                progress,
                progress.getSeasonId(),
                level
        )) {
            throw new ConflictException("Reward level " + level + " was already claimed.");
        }

        List<BattlePassCardRewardResponse> cards = grantReward(progress.getPlayer(), reward);
        BattlePassRewardClaimEntity claim = new BattlePassRewardClaimEntity();
        claim.setProgress(progress);
        claim.setSeasonId(progress.getSeasonId());
        claim.setRewardLevel(level);
        claim.setRewardType(reward.type());
        claim.setRewardAmount(reward.amount());
        claim.setRewardKey(reward.itemKey());
        claim.setClaimedAt(Instant.now());
        claimRepository.save(claim);

        BattlePassRewardResponse response = rewardResponse(reward, progress, Set.of(level));
        return new BattlePassClaimResponse(response, cards, toState(progress));
    }

    @Override
    public void recordAction(Long playerId, String actionType, String eventKey) {
        if (playerId == null || actionType == null || eventKey == null) {
            return;
        }
        BattlePassProgressEntity progress = ensureProgress(playerId);
        String scopedEventKey = progress.getSeasonId() + ":" + eventKey;
        if (actionEventRepository.existsByEventKey(scopedEventKey)) {
            return;
        }

        BattlePassActionEventEntity event = new BattlePassActionEventEntity();
        event.setProgress(progress);
        event.setEventKey(scopedEventKey);
        event.setActionType(actionType);
        event.setCreatedAt(Instant.now());
        actionEventRepository.save(event);

        List<BattlePassQuestEntity> quests = questRepository.findByProgressOrderByIdAsc(progress);
        boolean progressChanged = false;
        for (BattlePassQuestEntity quest : quests) {
            if (quest.isCompleted() || !quest.getActionType().equals(actionType)) {
                continue;
            }
            int next = Math.min(quest.getTarget(), quest.getCurrentValue() + 1);
            quest.setCurrentValue(next);
            if (next >= quest.getTarget()) {
                quest.setCompleted(true);
                addXp(progress, quest.getXpReward());
            }
            questRepository.save(quest);
            progressChanged = true;
        }

        if (progressChanged) {
            progress.setUpdatedAt(Instant.now());
            progressRepository.save(progress);
        }
    }

    private BattlePassProgressEntity ensureProgress(Long playerId) {
        PlayerEntity player = playerRepository.findById(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + playerId));
        BattlePassProgressEntity progress = progressRepository.findByPlayerId(playerId)
                .orElseGet(() -> createProgress(player));

        Instant now = Instant.now();
        if (!progress.getEndsAt().isAfter(now)) {
            resetSeason(progress, now);
        }
        if (!progress.getDailyResetAt().isAfter(now)) {
            resetDailyQuests(progress, now);
        } else if (questRepository.findByProgressOrderByIdAsc(progress).isEmpty()) {
            createDailyQuests(progress);
        }
        return progress;
    }

    private BattlePassProgressEntity createProgress(PlayerEntity player) {
        Instant now = Instant.now();
        BattlePassProgressEntity progress = new BattlePassProgressEntity();
        progress.setPlayer(player);
        progress.setSeasonId(CURRENT_SEASON_ID);
        progress.setLevel(1);
        progress.setXp(0);
        progress.setPremium(true);
        progress.setEndsAt(CURRENT_SEASON_END.isAfter(now)
                ? CURRENT_SEASON_END
                : now.plus(NEXT_SEASON_DAYS, ChronoUnit.DAYS));
        progress.setDailyResetAt(nextUtcDay(now));
        progress.setUpdatedAt(now);
        BattlePassProgressEntity saved = progressRepository.save(progress);
        createDailyQuests(saved);
        return saved;
    }

    private void resetSeason(BattlePassProgressEntity progress, Instant now) {
        questRepository.deleteByProgress(progress);
        questRepository.flush();
        claimRepository.deleteByProgress(progress);
        progress.setSeasonId("season-" + LocalDate.ofInstant(now, ZoneOffset.UTC));
        progress.setLevel(1);
        progress.setXp(0);
        progress.setEndsAt(now.plus(NEXT_SEASON_DAYS, ChronoUnit.DAYS));
        progress.setDailyResetAt(nextUtcDay(now));
        progress.setUpdatedAt(now);
        progressRepository.save(progress);
        createDailyQuests(progress);
    }

    private void resetDailyQuests(BattlePassProgressEntity progress, Instant now) {
        questRepository.deleteByProgress(progress);
        questRepository.flush();
        progress.setDailyResetAt(nextUtcDay(now));
        progress.setUpdatedAt(now);
        progressRepository.save(progress);
        createDailyQuests(progress);
    }

    private void createDailyQuests(BattlePassProgressEntity progress) {
        List<QuestDefinition> definitions = List.of(
                new QuestDefinition(
                        "daily-evolve",
                        "EVOLVE",
                        "Haz evolucionar 1 Pokemon",
                        1,
                        200
                ),
                new QuestDefinition(
                        "daily-ability",
                        "USE_ABILITY",
                        "Activa 2 habilidades",
                        2,
                        200
                ),
                new QuestDefinition(
                        "daily-energy",
                        "ATTACH_ENERGY",
                        "Une 3 Energias a tus Pokemon",
                        3,
                        200
                )
        );

        for (QuestDefinition definition : definitions) {
            BattlePassQuestEntity quest = new BattlePassQuestEntity();
            quest.setProgress(progress);
            quest.setQuestCode(definition.code());
            quest.setActionType(definition.actionType());
            quest.setDescription(definition.description());
            quest.setTarget(definition.target());
            quest.setCurrentValue(0);
            quest.setXpReward(definition.xpReward());
            quest.setCompleted(false);
            quest.setExpiresAt(progress.getDailyResetAt());
            questRepository.save(quest);
        }
    }

    private void addXp(BattlePassProgressEntity progress, int amount) {
        int xp = progress.getXp() + amount;
        int level = progress.getLevel();
        while (xp >= XP_PER_LEVEL && level < MAX_LEVEL) {
            xp -= XP_PER_LEVEL;
            level++;
        }
        if (level == MAX_LEVEL) {
            xp = Math.min(xp, XP_PER_LEVEL);
        }
        progress.setLevel(level);
        progress.setXp(xp);
    }

    private List<BattlePassCardRewardResponse> grantReward(
            PlayerEntity player,
            RewardDefinition reward
    ) {
        return switch (reward.type()) {
            case "COINS", "CREDITS", "COMPLETE" -> {
                creditService.awardCredits(player.getId(), reward.amount());
                yield List.of();
            }
            case "DECK_BOX", "SLEEVE", "COIN" -> {
                addInventory(player, "UNLOCK", reward.itemKey(), 1);
                yield List.of();
            }
            case "CARD" -> List.of(grantCard(player, reward.itemKey()));
            case "BOOSTER" -> openBooster(player);
            default -> throw new IllegalStateException("Unsupported reward type: " + reward.type());
        };
    }

    private List<BattlePassCardRewardResponse> openBooster(PlayerEntity player) {
        List<CardEntity> pool = new ArrayList<>(cardRepository.findBySetCodeIn(SUPPORTED_SETS));
        if (pool.isEmpty()) {
            throw new ConflictException("The card catalog is empty; the booster cannot be opened.");
        }
        Collections.shuffle(pool);

        List<BattlePassCardRewardResponse> granted = new ArrayList<>();
        for (int index = 0; index < 6; index++) {
            CardEntity card = pool.get(index % pool.size());
            granted.add(grantCard(player, card));
        }
        webhookOutboundService.notifyPackOpened(player.getId(), granted);
        return granted;
    }

    private BattlePassCardRewardResponse grantCard(PlayerEntity player, String cardId) {
        CardEntity card = cardRepository.findById(cardId)
                .orElseThrow(() -> new ConflictException("Reward card not found: " + cardId));
        return grantCard(player, card);
    }

    private BattlePassCardRewardResponse grantCard(PlayerEntity player, CardEntity card) {
        return playerCardGrantService.grantCard(player, card);
    }

    private PlayerCardEntity newPlayerCard(PlayerEntity player, CardEntity card) {
        PlayerCardEntity entity = new PlayerCardEntity();
        entity.setPlayer(player);
        entity.setCard(card);
        entity.setQuantity(0);
        entity.setUpdatedAt(Instant.now());
        return entity;
    }

    private int duplicateValue(String rarity) {
        return playerCardGrantService.duplicateValue(rarity);
    }

    private void addInventory(PlayerEntity player, String type, String key, int amount) {
        PlayerInventoryItemEntity item = inventoryRepository
                .findByPlayerIdAndItemTypeAndItemKey(player.getId(), type, key)
                .orElseGet(() -> newInventoryItem(player, type, key));
        item.setQuantity(item.getQuantity() + amount);
        item.setUpdatedAt(Instant.now());
        inventoryRepository.save(item);
    }

    private PlayerInventoryItemEntity newInventoryItem(
            PlayerEntity player,
            String type,
            String key
    ) {
        PlayerInventoryItemEntity item = new PlayerInventoryItemEntity();
        item.setPlayer(player);
        item.setItemType(type);
        item.setItemKey(key);
        item.setQuantity(0);
        item.setUpdatedAt(Instant.now());
        return item;
    }

    private BattlePassStateResponse toState(BattlePassProgressEntity progress) {
        List<BattlePassQuestResponse> quests = questRepository
                .findByProgressOrderByIdAsc(progress)
                .stream()
                .map(this::questResponse)
                .toList();
        Set<Integer> claimed = claimRepository
                .findByProgressAndSeasonId(progress, progress.getSeasonId())
                .stream()
                .map(BattlePassRewardClaimEntity::getRewardLevel)
                .collect(java.util.stream.Collectors.toSet());
        List<BattlePassRewardResponse> rewards = new ArrayList<>();
        for (int level = 1; level <= MAX_LEVEL; level++) {
            rewards.add(rewardResponse(rewardFor(level), progress, claimed));
        }

        return new BattlePassStateResponse(
                progress.getSeasonId(),
                progress.getLevel(),
                progress.getXp(),
                XP_PER_LEVEL,
                progress.isPremium(),
                progress.getEndsAt(),
                progress.getDailyResetAt(),
                quests,
                rewards,
                inventoryResponse(progress.getPlayer())
        );
    }

    private BattlePassQuestResponse questResponse(BattlePassQuestEntity quest) {
        return new BattlePassQuestResponse(
                quest.getQuestCode(),
                quest.getActionType(),
                quest.getDescription(),
                quest.getCurrentValue(),
                quest.getTarget(),
                quest.getXpReward(),
                quest.isCompleted(),
                quest.getExpiresAt()
        );
    }

    private BattlePassInventoryResponse inventoryResponse(PlayerEntity player) {
        return playerCardGrantService.inventoryResponse(player);
    }

    private BattlePassRewardResponse rewardResponse(
            RewardDefinition reward,
            BattlePassProgressEntity progress,
            Set<Integer> claimed
    ) {
        String status;
        if (claimed.contains(reward.level())) {
            status = "CLAIMED";
        } else if (reward.level() > progress.getLevel()
                || reward.premium() && !progress.isPremium()) {
            status = "LOCKED";
        } else {
            status = "AVAILABLE";
        }
        return new BattlePassRewardResponse(
                reward.level(),
                reward.type(),
                reward.label(),
                reward.amount(),
                reward.itemKey(),
                reward.imageUrl(),
                reward.premium(),
                status
        );
    }

    private RewardDefinition rewardFor(int level) {
        if (level == MAX_LEVEL) {
            return new RewardDefinition(
                    level,
                    "COMPLETE",
                    "Premio Maestro: 2500 monedas",
                    2500,
                    null,
                    "/img/ptcgl/ptcgl/menu_principal/sprites/RewardsChest_Purple.png",
                    false
            );
        }
        int chapter = (level - 1) / 10;
        int position = (level - 1) % 10 + 1;
        return switch (position) {
            case 1, 3, 7 -> new RewardDefinition(
                    level, "BOOSTER", "Sobre de 6 cartas", 1, "mixed", null, false
            );
            case 2 -> coinStyleReward(level, chapter, 0);
            case 4 -> currencyReward(level, "CREDITS", 100 + chapter * 10, "creditos");
            case 5 -> atLevel(CARD_REWARDS.get(chapter), level);
            case 6 -> coinStyleReward(level, chapter, 1);
            case 8 -> currencyReward(level, "CREDITS", 150 + chapter * 15, "creditos");
            case 9 -> coinStyleReward(level, chapter, 2);
            case 10 -> atLevel(COSMETIC_REWARDS.get(chapter), level);
            default -> throw new IllegalStateException("Unsupported battle pass level: " + level);
        };
    }

    private static RewardDefinition cardReward(String cardId, String name) {
        String[] parts = cardId.split("-");
        return new RewardDefinition(
                0,
                "CARD",
                "Carta: " + name,
                1,
                cardId,
                "https://images.pokemontcg.io/" + parts[0] + "/" + parts[1] + ".png",
                false
        );
    }

    private static RewardDefinition cosmeticReward(
            String type,
            String label,
            String key,
            String folder
    ) {
        return new RewardDefinition(
                0,
                type,
                label,
                1,
                key,
                "/img/ptcgl/ptcgl/cosmeticos/" + folder + "/" + key + ".png",
                false
        );
    }

    private static RewardDefinition coinReward(String label, String key) {
        return cosmeticReward("COIN", label, key, "monedas");
    }

    private static RewardDefinition coinStyleReward(int level, int chapter, int position) {
        return atLevel(COIN_STYLE_REWARDS.get(chapter * 3 + position), level);
    }

    private static RewardDefinition currencyReward(
            int level,
            String type,
            int amount,
            String unit
    ) {
        return new RewardDefinition(level, type, amount + " " + unit, amount, null, null, false);
    }

    private static RewardDefinition atLevel(RewardDefinition reward, int level) {
        return new RewardDefinition(
                level,
                reward.type(),
                reward.label(),
                reward.amount(),
                reward.itemKey(),
                reward.imageUrl(),
                false
        );
    }

    private Instant nextUtcDay(Instant now) {
        return LocalDate.ofInstant(now, ZoneOffset.UTC)
                .plusDays(1)
                .atStartOfDay()
                .toInstant(ZoneOffset.UTC);
    }

    private record QuestDefinition(
            String code,
            String actionType,
            String description,
            int target,
            int xpReward
    ) {
    }

    private record RewardDefinition(
            int level,
            String type,
            String label,
            int amount,
            String itemKey,
            String imageUrl,
            boolean premium
    ) {
    }
}
