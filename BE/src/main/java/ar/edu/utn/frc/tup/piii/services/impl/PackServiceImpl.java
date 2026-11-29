package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.configs.PackCatalog;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassCardRewardResponse;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackCardResult;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackOpenResponse;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.CreditService;
import ar.edu.utn.frc.tup.piii.services.PackService;
import ar.edu.utn.frc.tup.piii.services.PlayerCardGrantService;
import ar.edu.utn.frc.tup.piii.services.WebhookOutboundService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Atomic pack-opening flow: credit deduction → card roll → persistence.
 *
 * <p>Card distribution mirrors the front-end {@code BoosterShopService.rollCards()} logic:
 * <ul>
 *   <li><strong>Standard pack</strong>: 3 Commons, 2 Uncommons, 1 Rare (80 %) or Ultra-Rare (20 %)</li>
 *   <li><strong>Premium pack</strong>: 2 Uncommons, 2 Rares, 2 Ultra-Rares</li>
 * </ul>
 * Safe fallbacks are applied when a tier is empty (same logic as the FE).
 */
@Service
@Transactional
public class PackServiceImpl implements PackService {

    private static final SecureRandom RNG = new SecureRandom();

    private final PackCatalog packCatalog;
    private final PlayerRepository playerRepository;
    private final CardRepository cardRepository;
    private final CreditService creditService;
    private final PlayerCardGrantService grantService;
    private final WebhookOutboundService webhookOutboundService;

    public PackServiceImpl(
            PackCatalog packCatalog,
            PlayerRepository playerRepository,
            CardRepository cardRepository,
            CreditService creditService,
            PlayerCardGrantService grantService,
            WebhookOutboundService webhookOutboundService
    ) {
        this.packCatalog = packCatalog;
        this.playerRepository = playerRepository;
        this.cardRepository = cardRepository;
        this.creditService = creditService;
        this.grantService = grantService;
        this.webhookOutboundService = webhookOutboundService;
    }

    @Override
    public PackOpenResponse openPack(Long playerId, String packId) {
        PackCatalog.PackDefinition pack = packCatalog.find(packId)
                .orElseThrow(() -> new ResourceNotFoundException("Pack not found: " + packId));

        PlayerEntity player = playerRepository.findById(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + playerId));

        // Atomic credit deduction — throws BadRequestException if balance insufficient
        creditService.spendCredits(playerId, pack.cost());

        List<CardEntity> pool = loadPool(pack);
        List<CardEntity> rolled = rollCards(pool, pack);

        List<BattlePassCardRewardResponse> granted = new ArrayList<>();
        for (CardEntity card : rolled) {
            granted.add(grantService.grantCard(player, card));
        }

        webhookOutboundService.notifyPackOpened(playerId, granted);

        List<PackCardResult> results = granted.stream()
                .map(r -> new PackCardResult(
                        r.id(),
                        r.name(),
                        r.imageUrl(),
                        r.rarity(),
                        r.quantity(),
                        r.duplicateCredits(),
                        r.isNew()
                ))
                .toList();

        return new PackOpenResponse(results, grantService.inventoryResponse(player));
    }

    // ── private helpers ──────────────────────────────────────────────────────

    /**
     * Returns the card pool for the given pack. For the "mixed" set code, all
     * cards from the standard sets are included.
     */
    private List<CardEntity> loadPool(PackCatalog.PackDefinition pack) {
        if ("mixed".equalsIgnoreCase(pack.setCode())) {
            Set<String> allSets = Set.of("xy1", "bw10", "sv3pt5");
            return cardRepository.findBySetCodeIn(allSets);
        }
        return cardRepository.findBySetCodeIn(Set.of(pack.setCode()));
    }

    /**
     * Rolls cards according to the pack's standard/premium distribution.
     * Mirrors the FE {@code rollCards()} logic exactly.
     */
    private List<CardEntity> rollCards(List<CardEntity> pool, PackCatalog.PackDefinition pack) {
        List<CardEntity> commons    = filter(pool, "common");
        List<CardEntity> uncommons  = filter(pool, "uncommon");
        List<CardEntity> rares      = filter(pool, "rare");
        List<CardEntity> ultraRares = filter(pool, "ultra-rare");

        List<CardEntity> safeCommons    = getSafe(commons, pool);
        List<CardEntity> safeUncommons  = getSafe(uncommons, safeCommons);
        List<CardEntity> safeRares      = getSafe(rares, safeUncommons);
        List<CardEntity> safeUltraRares = getSafe(ultraRares, safeRares);

        List<CardEntity> rolled = new ArrayList<>();

        if ("premium".equalsIgnoreCase(pack.type())) {
            // Premium Pack: 2 Uncommons, 2 Rares, 2 Ultra-Rares
            rolled.add(pickRandom(safeUncommons));
            rolled.add(pickRandom(safeUncommons));
            rolled.add(pickRandom(safeRares));
            rolled.add(pickRandom(safeRares));
            rolled.add(pickRandom(safeUltraRares));
            rolled.add(pickRandom(safeUltraRares));
        } else {
            // Standard Pack: 3 Commons, 2 Uncommons, 1 Rare (80%) or Ultra-Rare (20%)
            rolled.add(pickRandom(safeCommons));
            rolled.add(pickRandom(safeCommons));
            rolled.add(pickRandom(safeCommons));
            rolled.add(pickRandom(safeUncommons));
            rolled.add(pickRandom(safeUncommons));
            // 80% Rare, 20% Ultra-Rare (only if ultra-rares exist in the set)
            if (RNG.nextDouble() < 0.20 && !ultraRares.isEmpty()) {
                rolled.add(pickRandom(safeUltraRares));
            } else {
                rolled.add(pickRandom(safeRares));
            }
        }

        return rolled;
    }

    /**
     * Returns the cards in {@code pool} whose tier matches {@code tier}.
     */
    private List<CardEntity> filter(List<CardEntity> pool, String tier) {
        return pool.stream()
                .filter(c -> tier.equals(getCardTier(c)))
                .toList();
    }

    /**
     * Returns {@code primary} if non-empty, otherwise {@code fallback}.
     * Mirrors the FE {@code getSafeCategory()} helper.
     */
    private static List<CardEntity> getSafe(List<CardEntity> primary, List<CardEntity> fallback) {
        return primary.isEmpty() ? fallback : primary;
    }

    /**
     * Picks a single card at random from {@code list}.
     */
    private CardEntity pickRandom(List<CardEntity> list) {
        return list.get(RNG.nextInt(list.size()));
    }

    /**
     * Maps a card's rarity string to one of four tiers.
     * Mirrors the FE {@code getCardTier()} method exactly.
     */
    private String getCardTier(CardEntity card) {
        String rarity = card.getRarity() == null ? "" : card.getRarity().toLowerCase();
        if (rarity.contains("ultra") || rarity.contains("secret") || rarity.contains("promo")
                || rarity.contains("mega") || rarity.contains("ex")) {
            return "ultra-rare";
        }
        if (rarity.contains("rare")) {
            return "rare";
        }
        if (rarity.contains("uncommon") || rarity.contains("infrecuente")) {
            return "uncommon";
        }
        return "common";
    }
}
