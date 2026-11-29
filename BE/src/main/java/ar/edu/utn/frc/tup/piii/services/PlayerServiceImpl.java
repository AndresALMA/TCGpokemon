package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.players.CreatePlayerRequest;
import ar.edu.utn.frc.tup.piii.dtos.players.IntegrationUserSyncRequestDto;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerInventoryItemEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.models.Player;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerInventoryItemRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Service implementation for managing Player accounts.
 * Coordinates registrations, profile validation, and retrieval mappings.
 */
@Service
public class PlayerServiceImpl implements PlayerService {

    private final PlayerRepository playerRepository;
    private final ModelMapper modelMapper;
    private final DeckService deckService;
    private final WebhookOutboundService webhookOutboundService;
    private final PlayerInventoryItemRepository inventoryRepository;
    private final PlayerCardRepository playerCardRepository;
    private final CardRepository cardRepository;

    private static final int STARTER_CREDITS = 10000;

    /** 60-card Starter Set card IDs (mirrors V41 migration) */
    private static final List<String> STARTER_CARD_IDS = Arrays.asList(
        "xy1-78", "xy1-78",                                          // 2× Yveltal
        "xy1-71",                                                     // 1× Krookodile
        "xy1-70", "xy1-70",                                          // 2× Krokorok
        "xy1-69", "xy1-69", "xy1-69",                               // 3× Sandile
        "xy1-76",                                                     // 1× Malamar
        "xy1-75", "xy1-75",                                          // 2× Inkay
        "xy1-72", "xy1-72",                                          // 2× Zorua
        "xy1-59",                                                     // 1× Dugtrio
        "xy1-58", "xy1-58",                                          // 2× Diglett
        "xy1-66", "xy1-66",                                          // 2× Gurdurr
        "xy1-65", "xy1-65",                                          // 2× Timburr
        "xy1-60", "xy1-60",                                          // 2× Rhyhorn
        "xy1-109", "xy1-109",                                        // 2× Herdier
        "xy1-108", "xy1-108",                                        // 2× Lillipup
        "xy1-102", "xy1-102",                                        // 2× Taillow
        "xy1-101", "xy1-101",                                        // 2× Dunsparce
        // Trainers (12)
        "xy1-127",                                                    // 1× Shauna
        "xy1-122", "xy1-122",                                        // 2× Professor Sycamore
        "xy1-123", "xy1-123",                                        // 2× Professor's Letter
        "xy1-128", "xy1-128",                                        // 2× Super Potion
        "xy1-116",                                                    // 1× Evosoda
        "xy1-118",                                                    // 1× Great Ball
        "xy1-120",                                                    // 1× Max Revive
        "xy1-125",                                                    // 1× Roller Skates
        "xy1-126",                                                    // 1× Shadow Circle
        // Energy (18)
        "xy1-138", "xy1-138", "xy1-138", "xy1-138",
        "xy1-138", "xy1-138", "xy1-138", "xy1-138",
        "xy1-138", "xy1-138", "xy1-138", "xy1-138",                 // 12× Darkness Energy
        "xy1-137", "xy1-137", "xy1-137",
        "xy1-137", "xy1-137", "xy1-137"                             // 6× Fighting Energy
    );

    /** 25 XY Base cards x 4 copies plus all energy cards for deck building. */
    /** 60-card "Water Surge" Starter card IDs (mirrors V57 migration) */
    private static final List<String> WATER_SURGE_CARD_IDS = Arrays.asList(
        "xy1-29", "xy1-29", "xy1-29",                                // 3× Blastoise-EX
        "xy1-31", "xy1-31", "xy1-31", "xy1-31",                     // 4× Shellder
        "xy1-32", "xy1-32",                                          // 2× Cloyster
        "xy1-33", "xy1-33", "xy1-33",                               // 3× Staryu
        "xy1-34", "xy1-34",                                          // 2× Starmie
        "xy1-35", "xy1-35", "xy1-35", "xy1-35",                     // 4× Lapras
        "xy1-36", "xy1-36", "xy1-36",                               // 3× Corsola
        "xy1-37", "xy1-37",                                          // 2× Panpour
        "xy1-38",                                                     // 1× Simipour
        "xy1-39", "xy1-39", "xy1-39",                               // 3× Froakie
        "xy1-40", "xy1-40",                                          // 2× Frogadier
        "xy1-41",                                                     // 1× Greninja
        // Trainers (12)
        "xy1-127",                                                    // 1× Shauna
        "xy1-122", "xy1-122",                                        // 2× Professor Sycamore
        "xy1-123", "xy1-123",                                        // 2× Professor's Letter
        "xy1-128", "xy1-128",                                        // 2× Super Potion
        "xy1-116",                                                    // 1× Evosoda
        "xy1-118",                                                    // 1× Great Ball
        "xy1-120",                                                    // 1× Max Revive
        "xy1-147",                                                    // 1× Switch
        "xy1-121",                                                    // 1× Muscle Band
        // Energy (18)
        "xy1-134", "xy1-134", "xy1-134", "xy1-134",
        "xy1-134", "xy1-134", "xy1-134", "xy1-134",
        "xy1-134", "xy1-134", "xy1-134", "xy1-134",
        "xy1-134", "xy1-134", "xy1-134", "xy1-134",
        "xy1-134", "xy1-134"                                         // 18× Water Energy
    );

    /**
     * Constructs a new PlayerServiceImpl with player repositories and mapping dependencies.
     *
     * @param playerRepository database repository for players
     * @param modelMapper      mapper utility for mapping DTOs to models and entities
     * @param deckService      service used to create the starter deck for new players
     */
    public PlayerServiceImpl(PlayerRepository playerRepository,
                             ModelMapper modelMapper,
                             @Lazy DeckService deckService,
                             WebhookOutboundService webhookOutboundService,
                             PlayerInventoryItemRepository inventoryRepository,
                             PlayerCardRepository playerCardRepository,
                             CardRepository cardRepository) {
        this.playerRepository = playerRepository;
        this.modelMapper = modelMapper;
        this.deckService = deckService;
        this.webhookOutboundService = webhookOutboundService;
        this.inventoryRepository = inventoryRepository;
        this.playerCardRepository = playerCardRepository;
        this.cardRepository = cardRepository;
    }

    /**
     * Registers a new Player account after validating email availability.
     *
     * @param request Player creation details
     * @return the mapped registered Player details
     * @throws BadRequestException if the email is already in use
     */
    @Override
    @Transactional
    public Player createPlayer(CreatePlayerRequest request) {
        if (playerRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email already registered");
        }
        if (playerRepository.existsByUsername(request.getUsername())) {
            throw new BadRequestException("Username already registered");
        }

        PlayerEntity saved = createPlayerEntity(
                request.getUsername(), request.getEmail(), request.getExternalUserId());

        // Registered natively (not launched from the site with ?uid=) — let the site know
        // so it can create/link the counterpart account (Fase 2, Canal "TPI -> sitio").
        if (request.getExternalUserId() == null || request.getExternalUserId().isBlank()) {
            webhookOutboundService.syncNewPlayerAccount(saved.getId(), saved.getUsername(), saved.getEmail(), saved.getCredits());
        }

        return modelMapper.map(saved, Player.class);
    }

    /**
     * Links an existing player to an external account, or creates a new one, when
     * pokemon.lmstores.com reports a registration on its side (Fase 2, Canal "sitio -> TPI").
     */
    @Override
    @Transactional
    public Player linkOrCreateExternalPlayer(IntegrationUserSyncRequestDto request) {
        Optional<PlayerEntity> byExternalId = playerRepository.findByExternalUserId(request.getExternalUserId());
        if (byExternalId.isPresent()) {
            return modelMapper.map(byExternalId.get(), Player.class);
        }

        Optional<PlayerEntity> byEmail = playerRepository.findByEmail(request.getEmail());
        if (byEmail.isPresent()) {
            PlayerEntity entity = byEmail.get();
            entity.setExternalUserId(request.getExternalUserId());
            PlayerEntity linked = playerRepository.save(entity);
            return modelMapper.map(linked, Player.class);
        }

        if (playerRepository.existsByUsername(request.getUsername())) {
            throw new BadRequestException("Username already registered");
        }

        PlayerEntity saved = createPlayerEntity(
                request.getUsername(), request.getEmail(), request.getExternalUserId());
        return modelMapper.map(saved, Player.class);
    }

    /**
     * Built manually instead of modelMapper.map(): ModelMapper's loose token matching maps
     * "externalUserId" onto PlayerEntity.id (both share the "Id" token), throwing
     * NumberFormatException on every registration that sets it.
     */
    private PlayerEntity createPlayerEntity(String username, String email, String externalUserId) {
        PlayerEntity entity = new PlayerEntity();
        entity.setUsername(username);
        entity.setEmail(email);
        entity.setExternalUserId(externalUserId);
        entity.setCreatedAt(LocalDateTime.now());

        PlayerEntity saved = playerRepository.save(entity);

        // Cards must be in the player's collection before deck validation runs
        grantStarterInventory(saved);

        // Assign both Starter decks to every new player (each runs in its own
        // transaction so a failure here does not roll back the player registration)
        deckService.createStarterDeck(saved.getId(), STARTER_CARD_IDS);
        deckService.createStarterDeck(saved.getId(), "Water Surge", WATER_SURGE_CARD_IDS);

        return saved;
    }

    private void grantStarterInventory(PlayerEntity player) {
        PlayerInventoryItemEntity credits = new PlayerInventoryItemEntity();
        credits.setPlayer(player);
        credits.setItemType("CURRENCY");
        credits.setItemKey("credits");
        credits.setQuantity(STARTER_CREDITS);
        credits.setUpdatedAt(Instant.now());
        inventoryRepository.save(credits);

        List<String> xy1Ids = cardRepository.findIdsBySetCodeIn(List.of("xy1"));
        Instant now = Instant.now();
        for (String cardId : xy1Ids) {
            PlayerCardEntity owned = new PlayerCardEntity();
            owned.setPlayer(player);
            owned.setCard(cardRepository.getReferenceById(cardId));
            owned.setQuantity(4);
            owned.setUpdatedAt(now);
            playerCardRepository.save(owned);
        }
    }

    /**
     * Retrieves a Player's details by their database ID.
     *
     * @param id the player's unique database ID
     * @return the player details model
     * @throws ResourceNotFoundException if the player is not found
     */
    @Override
    public Player getPlayerById(Long id) {
        return playerRepository.findById(id)
                .map(entity -> modelMapper.map(entity, Player.class))
                .orElseThrow(() -> new ResourceNotFoundException("Player not found"));
    }

    /**
     * Lists all registered Player accounts.
     *
     * @return a list of player details models
     */
    @Override
    public List<Player> getAllPlayers() {
        return playerRepository.findAll().stream()
                .map(entity -> modelMapper.map(entity, Player.class))
                .toList();
    }

    @Override
    @Transactional
    public void grantCards(Long playerId, Map<String, Integer> cards) {
        PlayerEntity player = playerRepository.findById(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + playerId));
        Instant now = Instant.now();
        for (Map.Entry<String, Integer> entry : cards.entrySet()) {
            int requested = entry.getValue();
            if (requested <= 0) continue;
            cardRepository.findById(entry.getKey()).ifPresent(card -> {
                PlayerCardEntity owned = playerCardRepository
                        .findByPlayerIdAndCardId(playerId, card.getId())
                        .orElseGet(() -> {
                            PlayerCardEntity e = new PlayerCardEntity();
                            e.setPlayer(player);
                            e.setCard(card);
                            e.setQuantity(0);
                            e.setUpdatedAt(now);
                            return e;
                        });
                int toGrant = Math.min(requested, 4 - owned.getQuantity());
                if (toGrant > 0) {
                    owned.setQuantity(owned.getQuantity() + toGrant);
                    owned.setUpdatedAt(now);
                    playerCardRepository.save(owned);
                }
            });
        }
    }

    @Override
    @Transactional
    public Player updateAvatar(Long id, String avatarUrl) {
        PlayerEntity entity = playerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found"));
        entity.setAvatar(avatarUrl);
        PlayerEntity saved = playerRepository.save(entity);
        return modelMapper.map(saved, Player.class);
    }
}
