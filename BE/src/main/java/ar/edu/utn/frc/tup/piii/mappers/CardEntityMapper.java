package ar.edu.utn.frc.tup.piii.mappers;

import ar.edu.utn.frc.tup.piii.clients.ExternalCardDTO;
import ar.edu.utn.frc.tup.piii.engine.CardEnumDeriver;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.entities.TrainerCardEntity;
import ar.edu.utn.frc.tup.piii.models.Ability;
import ar.edu.utn.frc.tup.piii.models.Attack;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import ar.edu.utn.frc.tup.piii.models.WeaknessResistance;

import java.util.List;

/**
 * Stateless mapper from JPA card entities to domain model objects.
 *
 * <p>Handles all three card hierarchies: Pokémon, Trainer, and Energy.
 * Derived enum fields ({@code stage}, {@code ex}, {@code trainerType},
 * {@code energyType}) are computed via {@link CardEnumDeriver} from the raw
 * subtype strings stored in the database.
 *
 * <p><strong>Transaction requirement:</strong> this mapper accesses lazy-loaded
 * {@code @ElementCollection} fields. It must be called within an active Hibernate
 * session / JPA transaction, or the collections must have been eagerly initialised
 * by the caller before this mapper is invoked.
 */
public final class CardEntityMapper {

    private CardEntityMapper() {}

    /**
     * Converts an {@link ExternalCardDTO} (from the external TCG API) to its
     * corresponding domain model. Does NOT set {@code certificationStatus} —
     * that is the caller's responsibility.
     *
     * @param dto the external card data; must not be {@code null}
     * @return a fully populated {@link Card} subtype
     * @throws IllegalArgumentException if the supertype is not recognised
     */
    public static Card fromDto(ExternalCardDTO dto) {
        String supertype = dto.getSupertype();
        Card model;
        if ("Pokémon".equals(supertype)) {
            model = buildPokemonFromDto(dto);
        } else if ("Trainer".equals(supertype)) {
            TrainerCard trainer = new TrainerCard();
            trainer.setSubtypes(dto.getSubtypes());
            trainer.setRules(dto.getRules());
            trainer.setTrainerType(CardEnumDeriver.deriveTrainerType(dto.getSubtypes()));
            model = trainer;
        } else if ("Energy".equals(supertype)) {
            EnergyCard energy = new EnergyCard();
            energy.setSubtypes(dto.getSubtypes());
            energy.setRules(dto.getRules());
            energy.setEnergyType(CardEnumDeriver.deriveEnergyType(dto.getSubtypes()));
            model = energy;
        } else {
            throw new IllegalArgumentException("Unsupported card supertype: " + supertype);
        }
        applyCommonFieldsFromDto(dto, model);
        return model;
    }

    private static PokemonCard buildPokemonFromDto(ExternalCardDTO dto) {
        PokemonCard pokemon = new PokemonCard();
        pokemon.setHp(dto.getHp());
        pokemon.setTypes(dto.getTypes());
        pokemon.setEvolvesFrom(dto.getEvolvesFrom());
        pokemon.setSubtypes(dto.getSubtypes());
        pokemon.setRetreatCost(dto.getRetreatCost());
        pokemon.setWeaknesses(mapWeaknessResistances(dto.getWeaknesses()));
        pokemon.setResistances(mapWeaknessResistances(dto.getResistances()));
        pokemon.setAbilities(mapAbilities(dto.getAbilities()));
        if (dto.getAttacks() != null) {
            pokemon.setAttacks(dto.getAttacks().stream()
                    .map(a -> new Attack(a.getName(), a.getDamage(), a.getCost(), a.getText()))
                    .toList());
        }
        pokemon.setStage(CardEnumDeriver.deriveStage(dto.getSubtypes()));
        pokemon.setEx(CardEnumDeriver.deriveEx(dto.getName(), dto.getSubtypes()));
        return pokemon;
    }

    private static void applyCommonFieldsFromDto(ExternalCardDTO dto, Card card) {
        card.setId(dto.getId());
        card.setName(dto.getName());
        card.setSupertype(dto.getSupertype());
        card.setRarity(dto.getRarity());
        card.setArtist(dto.getArtist());
        if (dto.getSet() != null) {
            card.setSetName(dto.getSet().getName());
            card.setSetCode(dto.getSet().getId());
        }
        if (dto.getImages() != null) {
            card.setImageUrl(dto.getImages().getLarge());
        }
    }

    private static List<WeaknessResistance> mapWeaknessResistances(
            List<ExternalCardDTO.ExternalWeaknessResistanceDTO> source) {
        if (source == null) return null;
        return source.stream()
                .map(w -> new WeaknessResistance(w.getType(), w.getValue()))
                .toList();
    }

    private static List<Ability> mapAbilities(List<ExternalCardDTO.ExternalAbilityDTO> source) {
        if (source == null) return null;
        return source.stream()
                .map(a -> new Ability(a.getName(), a.getText(), a.getType()))
                .toList();
    }

    /**
     * Converts a {@link CardEntity} to its corresponding domain model.
     *
     * @param entity the persisted card entity; must not be {@code null}
     * @return a fully populated {@link Card} subtype ({@link PokemonCard},
     *         {@link TrainerCard}, or {@link EnergyCard})
     * @throws IllegalArgumentException if {@code entity} is an unrecognised subclass
     */
    public static Card toModel(CardEntity entity) {
        Card card;
        if (entity instanceof PokemonCardEntity p) {
            card = mapPokemon(p);
        } else if (entity instanceof TrainerCardEntity t) {
            card = mapTrainer(t);
        } else if (entity instanceof EnergyCardEntity e) {
            card = mapEnergy(e);
        } else {
            throw new IllegalArgumentException("Unknown card entity type: " + entity.getClass().getSimpleName());
        }
        applyCommonFields(entity, card);
        return card;
    }

    private static PokemonCard mapPokemon(PokemonCardEntity p) {
        PokemonCard pokemon = new PokemonCard();
        pokemon.setHp(p.getHp());
        pokemon.setTypes(p.getTypes());
        pokemon.setEvolvesFrom(p.getEvolvesFrom());
        pokemon.setSubtypes(p.getSubtypes());
        pokemon.setRetreatCost(p.getRetreatCost());
        if (p.getWeaknesses() != null) {
            pokemon.setWeaknesses(p.getWeaknesses().stream()
                    .map(w -> new WeaknessResistance(w.getType(), w.getValue())).toList());
        }
        if (p.getResistances() != null) {
            pokemon.setResistances(p.getResistances().stream()
                    .map(r -> new WeaknessResistance(r.getType(), r.getValue())).toList());
        }
        if (p.getAbilities() != null) {
            pokemon.setAbilities(p.getAbilities().stream()
                    .map(a -> new Ability(a.getName(), a.getText(), a.getType())).toList());
        }
        if (p.getAttacks() != null) {
            pokemon.setAttacks(p.getAttacks().stream()
                    .map(a -> new Attack(a.getName(), a.getDamage(), a.getCost(), a.getText())).toList());
        }
        pokemon.setStage(CardEnumDeriver.deriveStage(p.getSubtypes()));
        pokemon.setEx(CardEnumDeriver.deriveEx(p.getName(), p.getSubtypes()));
        return pokemon;
    }

    private static TrainerCard mapTrainer(TrainerCardEntity t) {
        TrainerCard trainer = new TrainerCard();
        trainer.setSubtypes(t.getSubtypes());
        trainer.setRules(t.getRules());
        trainer.setTrainerType(CardEnumDeriver.deriveTrainerType(t.getSubtypes()));
        return trainer;
    }

    private static EnergyCard mapEnergy(EnergyCardEntity e) {
        EnergyCard energy = new EnergyCard();
        energy.setSubtypes(e.getSubtypes());
        energy.setRules(e.getRules());
        energy.setEnergyType(CardEnumDeriver.deriveEnergyType(e.getSubtypes()));
        return energy;
    }

    private static void applyCommonFields(CardEntity entity, Card card) {
        card.setId(entity.getId());
        card.setName(entity.getName());
        card.setSupertype(entity.getSupertype());
        card.setRarity(entity.getRarity());
        card.setSetName(entity.getSetName());
        card.setSetCode(entity.getSetCode());
        card.setArtist(entity.getArtist());
        card.setImageUrl(entity.getImageUrl());
    }
}
