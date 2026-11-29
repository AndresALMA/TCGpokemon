package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import ar.edu.utn.frc.tup.piii.certification.CardCertificationStatus;
import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.entities.AttackEntity;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.entities.TrainerCardEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.mappers.CardEntityMapper;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.Deck;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * Implementation of the {@link DeckService} interface.
 * Handles the creation, retrieval, updates, and deletion of player decks,
 * including validations for standard game rules such as size limits, duplicate card limits,
 * ACE SPEC constraints, and special energy restrictions.
 */
@Service
public class DeckServiceImpl implements DeckService {

    private static final String DECK_NOT_FOUND = "Deck not found.";

    private final DeckRepository deckRepository;
    private final CardRepository cardRepository;
    private final PlayerRepository playerRepository;
    private final PlayerCardRepository playerCardRepository;
    private final SupportedSetsProperties supportedSets;
    private final CardCertificationService cardCertificationService;

    public DeckServiceImpl(DeckRepository deckRepository,
                           CardRepository cardRepository,
                           PlayerRepository playerRepository,
                           PlayerCardRepository playerCardRepository,
                           SupportedSetsProperties supportedSets,
                           CardCertificationService cardCertificationService) {
        this.deckRepository = deckRepository;
        this.cardRepository = cardRepository;
        this.playerRepository = playerRepository;
        this.playerCardRepository = playerCardRepository;
        this.supportedSets = supportedSets;
        this.cardCertificationService = cardCertificationService;
    }

    /**
     * Creates a new player deck after loading and validating all referenced card IDs.
     *
     * @param name     the descriptive name for the deck
     * @param playerId the owner's player ID
     * @param cardIds  the list of 60 card IDs that make up the deck
     * @return the mapped Deck model representing the persisted entity
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void createStarterDeck(Long playerId, List<String> cardIds) {
        createStarterDeck(playerId, "Starter Set", cardIds);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void createStarterDeck(Long playerId, String deckName, List<String> cardIds) {
        try {
            createDeck(deckName, playerId, cardIds);
        } catch (Exception e) {
            System.err.println("[DeckServiceImpl] Could not create starter deck '" + deckName
                + "' for player " + playerId + ": " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Deck createDeck(String name, Long playerId, List<String> cardIds) {
        return createDeck(name, playerId, cardIds, null, null, null);
    }

    @Override
    @Transactional
    public Deck createDeck(String name, Long playerId, List<String> cardIds, String deckBox, String sleeve, String coin) {
        validatePlayerExists(playerId);
        List<CardEntity> cards = loadAndValidateCards(cardIds);
        validateOwnedCards(playerId, cards);

        DeckEntity deck = new DeckEntity();
        deck.setName(name);
        deck.setPlayerId(playerId);
        deck.setCards(cards);
        deck.setDeckBox(deckBox);
        deck.setSleeve(sleeve);
        deck.setCoin(coin);

        return mapDeckEntityToModel(deckRepository.save(deck));
    }

    /**
     * Generates a random valid deck for a player containing basic Pokemons, basic energies,
     * and exactly one random ACE SPEC trainer card from the catalog.
     *
     * @param name     the descriptive name for the deck
     * @param playerId the owner's player ID
     * @return the mapped Deck model representing the persisted random deck
     */
    @Override
    @Transactional
    public Deck createRandomDeck(String name, Long playerId) {
        List<CardEntity> availableCards = cardRepository.findAll().stream()
                .filter(card -> cardCertificationService.statusOf(card.getId())
                        == CardCertificationStatus.CERTIFIED)
                .toList();
        if (availableCards.isEmpty()) {
            throw new BadRequestException(
                    "The certified card pool cannot build a legal deck.");
        }
        List<CardEntity> basicPokemons = availableCards.stream().filter(this::isBasicPokemon).toList();
        List<CardEntity> basicEnergies = availableCards.stream().filter(this::isBasicEnergy).toList();
        List<CardEntity> aceSpecs     = availableCards.stream().filter(this::isAceSpec).toList();

        if (basicPokemons.isEmpty()) throw new BadRequestException("No Basic Pokémon available.");
        if (basicEnergies.isEmpty()) throw new BadRequestException("No Basic Energy available.");

        List<String> cardIds = new ArrayList<>();

        // Up to 20 random Basic Pokémon (up to 4 copies of the same name)
        Map<String, Integer> pokemonCopies = new HashMap<>();
        List<CardEntity> pokemonPool = new ArrayList<>(basicPokemons);
        Collections.shuffle(pokemonPool);
        for (CardEntity p : pokemonPool) {
            if (cardIds.size() >= 20) break;
            int nameCount = pokemonCopies.getOrDefault(p.getName(), 0);
            if (nameCount >= 4) continue;
            cardIds.add(p.getId());
            pokemonCopies.put(p.getName(), nameCount + 1);
        }

        // 1 ACE SPEC (optional — only included when a certified one exists)
        if (!aceSpecs.isEmpty()) {
            cardIds.add(pickRandomCard(aceSpecs, "").getId());
        }

        // Fill remaining slots with energies (round-robin — basic energies have no copy limit)
        List<CardEntity> energyPool = new ArrayList<>(basicEnergies);
        Collections.shuffle(energyPool);
        int target = 60;
        int energyIndex = 0;
        while (cardIds.size() < target) {
            cardIds.add(energyPool.get(energyIndex % energyPool.size()).getId());
            energyIndex++;
        }

        return createDeck(name, playerId, cardIds);
    }

    /**
     * Updates an existing player deck with a new name and/or set of card IDs.
     *
     * @param id      the unique database identifier of the deck
     * @param name    the new name for the deck
     * @param cardIds the new list of 60 card IDs
     * @return the updated mapped Deck model
     * @throws ResourceNotFoundException if the deck does not exist
     */
    @Override
    @Transactional
    public Deck updateDeck(Long id, String name, List<String> cardIds) {
        return updateDeck(id, name, cardIds, null, null, null);
    }

    @Override
    @Transactional
    public Deck updateDeck(Long id, String name, List<String> cardIds, String deckBox, String sleeve, String coin) {
        DeckEntity existing = deckRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(DECK_NOT_FOUND));

        List<CardEntity> cards = loadAndValidateCards(cardIds);
        validateOwnedCards(existing.getPlayerId(), cards);

        existing.setName(name);
        if (existing.getCards() == null) {
            existing.setCards(new ArrayList<>());
        } else {
            existing.getCards().clear();
        }
        existing.getCards().addAll(cards);
        existing.setDeckBox(deckBox);
        existing.setSleeve(sleeve);
        existing.setCoin(coin);

        return mapDeckEntityToModel(deckRepository.save(existing));
    }

    /**
     * Internal helper to load card entities by ID, check catalog existence, and run validators.
     */
    private List<CardEntity> loadAndValidateCards(List<String> cardIds) {
        validateCardIds(cardIds);

        List<String> distinctIds = cardIds.stream().distinct().toList();
        List<CardEntity> uniqueEntities = cardRepository.findAllById(distinctIds);
        if (uniqueEntities.size() != distinctIds.size()) {
            throw new BadRequestException("Some cards do not exist. Search for them in the catalog first.");
        }

        Map<String, CardEntity> entityMap = uniqueEntities.stream()
                 .collect(Collectors.toMap(CardEntity::getId, card -> card));

        List<CardEntity> allCards = cardIds.stream()
                .map(entityMap::get)
                .toList();

        validateDeckRules(allCards);
        validateCertifiedCards(allCards);
        return allCards;
    }

    private void validateCertifiedCards(List<CardEntity> cards) {
        List<String> blockedIds = cardCertificationService.uncertifiedCardIds(
                cards.stream().map(CardEntity::getId).toList());
        if (!blockedIds.isEmpty()) {
            throw new BadRequestException(
                    "Deck contains cards that are not certified for play: "
                            + String.join(", ", blockedIds));
        }
    }

    private void validateOwnedCards(Long playerId, List<CardEntity> cards) {
        if (playerId == null) {
            throw new BadRequestException("Deck must belong to a player before validating collection cards.");
        }

        Map<String, Long> required = cards.stream()
                .filter(card -> !isBasicEnergy(card))
                .map(CardEntity::getId)
                .collect(Collectors.groupingBy(id -> id, Collectors.counting()));
        Map<String, Integer> owned = playerCardRepository.findByPlayerId(playerId).stream()
                .collect(Collectors.toMap(
                        playerCard -> playerCard.getCard().getId(),
                        PlayerCardEntity::getQuantity,
                        Integer::sum));

        List<String> missing = required.entrySet().stream()
                .filter(entry -> entry.getValue() > owned.getOrDefault(entry.getKey(), 0))
                .map(entry -> entry.getKey() + " (" + entry.getValue()
                        + "/" + owned.getOrDefault(entry.getKey(), 0) + ")")
                .sorted()
                .toList();

        if (!missing.isEmpty()) {
            throw new BadRequestException(
                    "Deck contains cards outside the player's collection: "
                            + String.join(", ", missing));
        }
    }

    private CardEntity pickRandomCard(List<CardEntity> cards, String emptyMessage) {
        if (cards.isEmpty()) {
            throw new BadRequestException(emptyMessage);
        }
        return cards.get(ThreadLocalRandom.current().nextInt(cards.size()));
    }

    /**
     * Rule: a deck must belong to an existing player. Without this guard a missing
     * player_id only surfaces as a cryptic foreign-key violation (mapped to 409),
     * which hides the real cause from the client.
     */
    private void validatePlayerExists(Long playerId) {
        if (playerId == null || !playerRepository.existsById(playerId)) {
            throw new ResourceNotFoundException("Player not found: " + playerId);
        }
    }

    /** Runs all core deck building game rules. */
    private void validateDeckRules(List<CardEntity> cards) {
        validateSupportedCatalog(cards);
        validateMaxCopiesByName(cards);
        validateBasicPokemonPresent(cards);
        validateAceSpecLimit(cards);
        validateSpecialEnergyLimit(cards);
        // Energy-type compatibility is a house rule enforced by the frontend only.
        // The official TCG does not require energy types to match Pokémon attack costs.
    }

    private void validateSupportedCatalog(List<CardEntity> cards) {
        boolean hasUnsupportedCard = cards.stream()
                .anyMatch(card -> !supportedSets.isSupported(card.getSetCode()));

        if (hasUnsupportedCard) {
            throw new BadRequestException(
                    "Deck cards must be from the supported sets. Allowed sets: "
                            + String.join(", ", supportedSets.normalizedSetIds()) + ".");
        }
    }

    /** Rule: A deck must contain exactly 60 cards and no blank card IDs. */
    private void validateCardIds(List<String> cardIds) {
        if (cardIds == null || cardIds.size() != 60) {
            throw new BadRequestException("A deck must have exactly 60 cards.");
        }

        boolean hasInvalidId = cardIds.stream()
                .anyMatch(id -> id == null || id.isBlank());

        if (hasInvalidId) {
            throw new BadRequestException("All card IDs are required.");
        }
    }

    /** Rule: Max 4 copies of cards with the same name, excluding basic energy cards. */
    private void validateMaxCopiesByName(List<CardEntity> cards) {
        Map<String, Long> nameCounts = cards.stream()
                .filter(card -> !isBasicEnergy(card))
                .collect(Collectors.groupingBy(CardEntity::getName, Collectors.counting()));

        for (Map.Entry<String, Long> entry : nameCounts.entrySet()) {
            if (entry.getValue() > 4) {
                throw new BadRequestException(
                        "Only 4 copies of \"" + entry.getKey() + "\" are allowed per deck.");
            }
        }
    }

    /** Rule: The deck must contain at least 1 basic Pokemon card. */
    private void validateBasicPokemonPresent(List<CardEntity> cards) {
        boolean hasBasicPokemon = cards.stream()
                .anyMatch(this::isBasicPokemon);

        if (!hasBasicPokemon) {
            throw new BadRequestException("The deck must include at least 1 Basic Pokémon.");
        }
    }

    /** Rule: Max 1 ACE SPEC trainer card in the entire deck. */
    private void validateAceSpecLimit(List<CardEntity> cards) {
        long aceSpecCount = cards.stream()
                .filter(this::isAceSpec)
                .count();

        if (aceSpecCount > 1) {
            throw new BadRequestException("Only 1 ACE SPEC card is allowed per deck.");
        }
    }

    /** Rule: Max 4 Special Energy cards in the entire deck. */
    private void validateSpecialEnergyLimit(List<CardEntity> cards) {
        long specialEnergyCount = cards.stream()
                .filter(this::isSpecialEnergy)
                .count();

        if (specialEnergyCount > 4) {
            throw new BadRequestException("Only 4 Special Energy cards are allowed per deck.");
        }
    }

    private boolean isBasicEnergy(CardEntity card) {
        if (card instanceof EnergyCardEntity energy) {
            return energy.getSubtypes() != null && energy.getSubtypes().contains("Basic");
        }
        return false;
    }

    private boolean isSpecialEnergy(CardEntity card) {
        if (card instanceof EnergyCardEntity energy) {
            return energy.getSubtypes() != null && energy.getSubtypes().contains("Special");
        }
        return false;
    }

    private boolean isBasicPokemon(CardEntity card) {
        if (card instanceof PokemonCardEntity pokemon) {
            return pokemon.getSubtypes() != null && pokemon.getSubtypes().contains("Basic");
        }
        return false;
    }

    private boolean isAceSpec(CardEntity card) {
        if (card instanceof TrainerCardEntity trainer) {
            return trainer.getSubtypes() != null && trainer.getSubtypes().contains("ACE SPEC");
        }
        return false;
    }

    /**
     * Rule: every Pokémon in the deck must have at least one attack payable with
     * the energy types present. Colorless costs accept any energy; Rainbow Energy
     * covers any typed cost; Double Colorless Energy provides no typed coverage.
     */
    private void validateEnergyCompatibility(List<CardEntity> cards) {
        Set<String> availableTypes = new HashSet<>();
        boolean hasRainbow = false;
        boolean hasAnyEnergy = false;

        for (CardEntity card : cards) {
            if (!(card instanceof EnergyCardEntity)) continue;
            hasAnyEnergy = true;
            String name = card.getName();
            if ("Rainbow Energy".equals(name)) {
                hasRainbow = true;
            } else if (!"Double Colorless Energy".equals(name)) {
                availableTypes.add(energyTypeFromName(name));
            }
        }

        List<String> uncoverable = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (CardEntity card : cards) {
            if (!(card instanceof PokemonCardEntity pokemon)) continue;
            if (!seen.add(card.getName())) continue;
            List<AttackEntity> attacks = pokemon.getAttacks();
            if (attacks == null || attacks.isEmpty()) continue;

            boolean hasPlayable = false;
            for (AttackEntity attack : attacks) {
                List<String> cost = attack.getCost();
                if (cost == null || cost.isEmpty()) { hasPlayable = true; break; }
                boolean covered = true;
                for (String unit : cost) {
                    if ("Colorless".equals(unit)) {
                        if (!hasAnyEnergy) { covered = false; break; }
                    } else if (!availableTypes.contains(unit) && !hasRainbow) {
                        covered = false;
                        break;
                    }
                }
                if (covered) { hasPlayable = true; break; }
            }

            if (!hasPlayable) uncoverable.add(card.getName());
        }

        if (!uncoverable.isEmpty()) {
            throw new BadRequestException(
                    "El mazo contiene Pokémon que no pueden atacar con las energías incluidas: "
                            + String.join(", ", uncoverable));
        }
    }

    private String energyTypeFromName(String name) {
        if (name == null) return "";
        String n = name;
        if (n.startsWith("Basic ")) n = n.substring("Basic ".length());
        if (n.endsWith(" Energy")) n = n.substring(0, n.length() - " Energy".length());
        return n;
    }

    /** Retrieves all decks belonging to a specific player ID. */
    @Override
    @Transactional(readOnly = true)
    public List<Deck> getAllDecksByPlayerId(Long playerId) {
        return deckRepository.findByPlayerId(playerId).stream()
                .map(this::mapDeckEntityToModel)
                .toList();
    }

    /** Retrieves all decks marked as public. */
    @Override
    @Transactional(readOnly = true)
    public List<Deck> getPublicDecks() {
        return deckRepository.findByIsPublicTrue().stream()
                .map(this::mapDeckEntityToModel)
                .toList();
    }

    /** Sets the public/private visibility of a deck. */
    @Override
    @Transactional
    public Deck setVisibility(Long id, boolean isPublic) {
        DeckEntity entity = deckRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(DECK_NOT_FOUND));
        entity.setPublic(isPublic);
        return mapDeckEntityToModel(deckRepository.save(entity));
    }

    /** Retrieves a deck by its unique database ID. */
    @Override
    @Transactional(readOnly = true)
    public Deck getDeckById(Long id) {
        return deckRepository.findById(id)
                .map(this::mapDeckEntityToModel)
                .orElseThrow(() -> new ResourceNotFoundException(DECK_NOT_FOUND));
    }

    /** Deletes a deck by its unique database ID. */
    @Override
    @Transactional
    public void deleteDeck(Long id) {
        if (!deckRepository.existsById(id)) {
            throw new ResourceNotFoundException(DECK_NOT_FOUND);
        }
        deckRepository.deleteById(id);
    }

    @Override
    @Transactional
    public Deck updateCustomization(Long id, String deckBox, String sleeve, String coin) {
        DeckEntity existing = deckRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(DECK_NOT_FOUND));
        existing.setDeckBox(deckBox);
        existing.setSleeve(sleeve);
        existing.setCoin(coin);
        return mapDeckEntityToModel(deckRepository.save(existing));
    }

    /** Converts database entity representation to lightweight domain model Deck. */
    private Deck mapDeckEntityToModel(DeckEntity entity) {
        Deck deck = new Deck();
        deck.setId(entity.getId());
        deck.setName(entity.getName());
        deck.setPlayerId(entity.getPlayerId());
        deck.setPublic(entity.isPublic());
        deck.setDeckBox(entity.getDeckBox());
        deck.setSleeve(entity.getSleeve());
        deck.setCoin(entity.getCoin());
        if (entity.getCards() != null) {
            deck.setCards(entity.getCards().stream()
                    .map(this::mapCardEntityToModel)
                    .toList());
        }
        return deck;
    }

    private Card mapCardEntityToModel(CardEntity entity) {
        Card card = CardEntityMapper.toModel(entity);
        card.setCertificationStatus(cardCertificationService.statusOf(entity.getId()));
        return card;
    }
}
