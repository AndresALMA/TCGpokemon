package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.clients.ExternalCardDTO;
import ar.edu.utn.frc.tup.piii.clients.PokemonTCGClient;
import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.entities.AbilityEntity;
import ar.edu.utn.frc.tup.piii.entities.AttackEntity;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.entities.TrainerCardEntity;
import ar.edu.utn.frc.tup.piii.entities.WeaknessResistanceEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.mappers.CardEntityMapper;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service implementation for managing the Pokémon TCG card catalog.
 */
@Service
public class CardServiceImpl implements CardService {

    private final PokemonTCGClient pokemonTCGClient;
    private final CardRepository cardRepository;
    private final SupportedSetsProperties supportedSets;
    private final CardCertificationService cardCertificationService;

    public CardServiceImpl(PokemonTCGClient pokemonTCGClient,
                           CardRepository cardRepository,
                           SupportedSetsProperties supportedSets,
                           CardCertificationService cardCertificationService) {
        this.pokemonTCGClient = pokemonTCGClient;
        this.cardRepository = cardRepository;
        this.supportedSets = supportedSets;
        this.cardCertificationService = cardCertificationService;
    }

    /**
     * Retrieves all cached cards matching the specified optional filter criteria.
     * Restricts output to the configured supported sets.
     *
     * @param name     optional substring matching card name
     * @param type     optional Pokemon energy type
     * @param rarity   optional card rarity value
     * @param hp       optional precise Pokemon HP limit
     * @param subtype  optional card subtype constraint
     * @param setId    optional configured supported set code
     * @return list of matching lightweight Card models
     */
    @Override
    @Transactional(readOnly = true)
    public List<Card> getAllCards(String name, String type, String rarity, Integer hp, String subtype, String setId) {
        validateSetFilter(setId);
        // Pre-filter by set code in the DB — avoids loading cards from unsupported sets
        // and reduces the entity count before lazy-collection batch fetching kicks in.
        List<String> targetSets = hasText(setId)
                ? List.of(setId.trim())
                : supportedSets.normalizedSetIds();
        return cardRepository.findBySetCodeIn(targetSets).stream()
                .filter(card -> matchesFilters(card, name, type, rarity, hp, subtype, setId))
                .map(CardEntityMapper::toModel)
                .map(this::applyCertification)
                .collect(Collectors.toList());
    }

    /**
     * Retrieves a card details by its unique identifier.
     * Checks database cache first, falling back to an API request if not cached.
     *
     * @param id unique identifier of the card (e.g. "xy1-1")
     * @return the card domain model
     * @throws ResourceNotFoundException if the card does not exist in cache or API
     */
    @Override
    @Transactional
    public Card getCardById(String id) {
        if (id == null || id.isBlank()) {
            throw new BadRequestException("Card id is required");
        }
        return cardRepository.findById(id)
                .filter(card -> supportedSets.isSupported(card.getSetCode()))
                .map(CardEntityMapper::toModel)
                .map(this::applyCertification)
                .orElseGet(() -> fetchSaveAndMapCard(id));
    }

    @Override
    @Transactional
    public int synchronizeCatalog() {
        List<String> setCodes = supportedSets.normalizedSetIds();
        Set<String> existingIds = new HashSet<>(cardRepository.findIdsBySetCodeIn(setCodes));

        List<ExternalCardDTO> catalog = new ArrayList<>();
        for (String setId : setCodes) {
            catalog.addAll(pokemonTCGClient.searchCards(null, null, null, null, null, setId));
        }

        List<ExternalCardDTO> newCards = catalog.stream()
                .filter(dto -> !existingIds.contains(dto.getId()))
                .toList();
        newCards.forEach(this::saveCard);
        return newCards.size();
    }

    private Card fetchSaveAndMapCard(String id) {
        ExternalCardDTO externalCard = pokemonTCGClient.getCardById(id);
        if (externalCard == null) {
            throw new ResourceNotFoundException("Card not found: " + id);
        }
        Card model;
        try {
            model = applyCertification(CardEntityMapper.fromDto(externalCard));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        }
        saveCard(externalCard);
        return model;
    }

    private void validateSetFilter(String setId) {
        if (!hasText(setId)) {
            return;
        }
        try {
            supportedSets.requireSupported(setId);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        }
    }

    private boolean matchesFilters(
            CardEntity card, String name, String type, String rarity, Integer hp, String subtype, String setId) {
        if (hasText(name) && !card.getName().toLowerCase(Locale.ROOT)
                .contains(name.trim().toLowerCase(Locale.ROOT))) {
            return false;
        }
        if (hasText(rarity) && (card.getRarity() == null || !card.getRarity().equalsIgnoreCase(rarity.trim()))) {
            return false;
        }
        if (hasText(setId) && !setId.trim().equals(card.getSetCode())) {
            return false;
        }
        if (hp != null && (!(card instanceof PokemonCardEntity pokemon) || !hp.equals(pokemon.getHp()))) {
            return false;
        }
        if (hasText(type) && (!(card instanceof PokemonCardEntity pokemon)
                || pokemon.getTypes() == null
                || pokemon.getTypes().stream().noneMatch(value -> value.equalsIgnoreCase(type.trim())))) {
            return false;
        }
        return !hasText(subtype) || cardHasSubtype(card, subtype.trim());
    }

    private boolean cardHasSubtype(CardEntity card, String subtype) {
        List<String> subtypes = null;
        if (card instanceof PokemonCardEntity pokemon) {
            subtypes = pokemon.getSubtypes();
        } else if (card instanceof TrainerCardEntity trainer) {
            subtypes = trainer.getSubtypes();
        } else if (card instanceof EnergyCardEntity energy) {
            subtypes = energy.getSubtypes();
        }
        return subtypes != null && subtypes.stream().anyMatch(value -> value.equalsIgnoreCase(subtype));
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    // -------------------------------------------------------------------------
    // Persistence
    // -------------------------------------------------------------------------

    private void saveCard(ExternalCardDTO dto) {
        String supertype = dto.getSupertype();
        CardEntity entity;

        if ("Pokémon".equals(supertype)) {
            entity = buildPokemonCardEntity(dto);
        } else if ("Trainer".equals(supertype)) {
            TrainerCardEntity trainer = new TrainerCardEntity();
            trainer.setSubtypes(dto.getSubtypes());
            trainer.setRules(dto.getRules());
            entity = trainer;
        } else if ("Energy".equals(supertype)) {
            EnergyCardEntity energy = new EnergyCardEntity();
            energy.setSubtypes(dto.getSubtypes());
            energy.setRules(dto.getRules());
            entity = energy;
        } else {
            throw new BadRequestException("Unsupported card supertype: " + supertype);
        }

        applyCommonEntityFields(dto, entity);
        cardRepository.save(entity);
    }

    private PokemonCardEntity buildPokemonCardEntity(ExternalCardDTO dto) {
        PokemonCardEntity pokemon = new PokemonCardEntity();
        pokemon.setHp(dto.getHp());
        pokemon.setTypes(dto.getTypes());
        pokemon.setEvolvesFrom(dto.getEvolvesFrom());
        pokemon.setSubtypes(dto.getSubtypes());
        pokemon.setRetreatCost(dto.getRetreatCost());
        pokemon.setWeaknesses(mapToWeaknessResistanceEntities(dto.getWeaknesses()));
        pokemon.setResistances(mapToWeaknessResistanceEntities(dto.getResistances()));
        pokemon.setAbilities(mapToAbilityEntities(dto.getAbilities()));
        if (dto.getAttacks() != null) {
            pokemon.setAttacks(dto.getAttacks().stream().map(a -> {
                AttackEntity attack = new AttackEntity();
                attack.setName(a.getName());
                attack.setDamage(a.getDamage());
                attack.setCost(a.getCost());
                attack.setText(a.getText());
                attack.setPokemonCard(pokemon);
                return attack;
            }).collect(Collectors.toList()));
        }
        return pokemon;
    }

    // -------------------------------------------------------------------------
    // Entity → Model mapping (delegates to CardEntityMapper)
    // -------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public List<Card> entitiesToCards(List<CardEntity> entities) {
        return entities.stream()
                .map(CardEntityMapper::toModel)
                .map(this::applyCertification)
                .toList();
    }

    // -------------------------------------------------------------------------
    // Common field helpers
    // -------------------------------------------------------------------------

    private Card applyCertification(Card card) {
        card.setCertificationStatus(
                cardCertificationService.statusOf(card.getId()));
        return card;
    }

    private void applyCommonEntityFields(ExternalCardDTO dto, CardEntity entity) {
        entity.setId(dto.getId());
        entity.setName(dto.getName());
        entity.setSupertype(dto.getSupertype());
        entity.setRarity(dto.getRarity());
        entity.setArtist(dto.getArtist());
        if (dto.getSet() != null) {
            entity.setSetName(dto.getSet().getName());
            entity.setSetCode(dto.getSet().getId());
        }
        if (dto.getImages() != null) {
            entity.setImageUrl(dto.getImages().getLarge());
        }
    }

    // -------------------------------------------------------------------------
    // Collection mapping helpers
    // -------------------------------------------------------------------------

    private List<WeaknessResistanceEntity> mapToWeaknessResistanceEntities(
            List<ExternalCardDTO.ExternalWeaknessResistanceDTO> source) {
        if (source == null) return null;
        return source.stream()
                .map(w -> new WeaknessResistanceEntity(w.getType(), w.getValue()))
                .collect(Collectors.toList());
    }

    private List<AbilityEntity> mapToAbilityEntities(List<ExternalCardDTO.ExternalAbilityDTO> source) {
        if (source == null) return null;
        return source.stream()
                .map(a -> new AbilityEntity(a.getName(), a.getText(), a.getType()))
                .collect(Collectors.toList());
    }
}
