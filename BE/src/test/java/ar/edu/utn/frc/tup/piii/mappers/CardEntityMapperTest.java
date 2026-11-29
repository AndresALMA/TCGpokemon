package ar.edu.utn.frc.tup.piii.mappers;

import ar.edu.utn.frc.tup.piii.clients.ExternalCardDTO;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.entities.AbilityEntity;
import ar.edu.utn.frc.tup.piii.entities.AttackEntity;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.entities.TrainerCardEntity;
import ar.edu.utn.frc.tup.piii.entities.WeaknessResistanceEntity;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CardEntityMapperTest {

    @Test
    @DisplayName("toModel - PokemonCardEntity with full data - maps every field including derived enums")
    void toModel_pokemonCardEntity_mapsAllFields() {
        PokemonCardEntity entity = new PokemonCardEntity();
        applyCommonFields(entity, "xy1-1", "Venusaur-EX", "Pokémon");
        entity.setHp(180);
        entity.setTypes(List.of("Grass"));
        entity.setEvolvesFrom("Ivysaur");
        entity.setSubtypes(List.of("Stage 2", "EX"));
        entity.setRetreatCost(List.of("Colorless", "Colorless", "Colorless"));
        entity.setWeaknesses(List.of(new WeaknessResistanceEntity("Fire", "x2")));
        entity.setResistances(List.of(new WeaknessResistanceEntity("Water", "-20")));
        entity.setAbilities(List.of(new AbilityEntity("Overgrow", "Heals 20.", "Ability")));
        AttackEntity attack = new AttackEntity();
        attack.setName("Vine Whip");
        attack.setDamage("60");
        attack.setCost(List.of("Grass", "Colorless"));
        attack.setText("Standard attack.");
        entity.setAttacks(List.of(attack));

        Card card = CardEntityMapper.toModel(entity);

        assertInstanceOf(PokemonCard.class, card);
        PokemonCard pokemon = (PokemonCard) card;

        // Common fields
        assertEquals("xy1-1", pokemon.getId());
        assertEquals("Venusaur-EX", pokemon.getName());
        assertEquals("Pokémon", pokemon.getSupertype());
        assertEquals("Rare Holo EX", pokemon.getRarity());
        assertEquals("XY", pokemon.getSetName());
        assertEquals("xy1", pokemon.getSetCode());
        assertEquals("Eske Yoshinob", pokemon.getArtist());
        assertEquals("https://example.com/img.png", pokemon.getImageUrl());

        // Pokémon-specific fields
        assertEquals(180, pokemon.getHp());
        assertEquals(List.of("Grass"), pokemon.getTypes());
        assertEquals("Ivysaur", pokemon.getEvolvesFrom());
        assertEquals(List.of("Stage 2", "EX"), pokemon.getSubtypes());
        assertEquals(List.of("Colorless", "Colorless", "Colorless"), pokemon.getRetreatCost());

        // Weakness/resistance mapping
        assertEquals(1, pokemon.getWeaknesses().size());
        assertEquals("Fire", pokemon.getWeaknesses().get(0).getType());
        assertEquals("x2", pokemon.getWeaknesses().get(0).getValue());
        assertEquals(1, pokemon.getResistances().size());
        assertEquals("Water", pokemon.getResistances().get(0).getType());
        assertEquals("-20", pokemon.getResistances().get(0).getValue());

        // Abilities
        assertEquals(1, pokemon.getAbilities().size());
        assertEquals("Overgrow", pokemon.getAbilities().get(0).getName());
        assertEquals("Heals 20.", pokemon.getAbilities().get(0).getText());
        assertEquals("Ability", pokemon.getAbilities().get(0).getType());

        // Attacks
        assertEquals(1, pokemon.getAttacks().size());
        assertEquals("Vine Whip", pokemon.getAttacks().get(0).getName());
        assertEquals("60", pokemon.getAttacks().get(0).getDamage());
        assertEquals(List.of("Grass", "Colorless"), pokemon.getAttacks().get(0).getCost());
        assertEquals("Standard attack.", pokemon.getAttacks().get(0).getText());

        // Derived enums
        assertEquals(CardStage.STAGE_2, pokemon.getStage());
        assertTrue(pokemon.isEx());
    }

    @Test
    @DisplayName("toModel - PokemonCardEntity with null collections - does not throw NPE")
    void toModel_pokemonCardEntityWithNullCollections_doesNotThrow() {
        PokemonCardEntity entity = new PokemonCardEntity();
        applyCommonFields(entity, "xy1-2", "Charmander", "Pokémon");
        entity.setHp(60);
        // weaknesses, resistances, abilities, attacks left null
        // subtypes is null → CardEnumDeriver returns BASIC + ex=false

        Card card = CardEntityMapper.toModel(entity);

        assertInstanceOf(PokemonCard.class, card);
        PokemonCard pokemon = (PokemonCard) card;
        assertNull(pokemon.getWeaknesses());
        assertNull(pokemon.getResistances());
        assertNull(pokemon.getAbilities());
        assertNull(pokemon.getAttacks());
        assertEquals(CardStage.BASIC, pokemon.getStage());
        assertFalse(pokemon.isEx());
    }

    @Test
    @DisplayName("toModel - TrainerCardEntity - maps trainerType from subtypes")
    void toModel_trainerCardEntity_mapsTrainerType() {
        TrainerCardEntity entity = new TrainerCardEntity();
        applyCommonFields(entity, "xy1-100", "Professor Sycamore", "Trainer");
        entity.setSubtypes(List.of("Supporter"));
        entity.setRules(List.of("You may play only 1 Supporter card during your turn."));

        Card card = CardEntityMapper.toModel(entity);

        assertInstanceOf(TrainerCard.class, card);
        TrainerCard trainer = (TrainerCard) card;
        assertEquals("xy1-100", trainer.getId());
        assertEquals("Professor Sycamore", trainer.getName());
        assertEquals(List.of("Supporter"), trainer.getSubtypes());
        assertEquals(1, trainer.getRules().size());
        assertEquals(TrainerType.SUPPORTER, trainer.getTrainerType());
    }

    @Test
    @DisplayName("toModel - TrainerCardEntity with no subtypes - defaults trainerType to ITEM")
    void toModel_trainerCardEntityNoSubtypes_defaultsToItem() {
        TrainerCardEntity entity = new TrainerCardEntity();
        applyCommonFields(entity, "xy1-101", "Potion", "Trainer");
        // subtypes null → derives to ITEM

        Card card = CardEntityMapper.toModel(entity);

        assertInstanceOf(TrainerCard.class, card);
        TrainerCard trainer = (TrainerCard) card;
        assertEquals(TrainerType.ITEM, trainer.getTrainerType());
    }

    @Test
    @DisplayName("toModel - EnergyCardEntity with Special subtype - maps energyType to SPECIAL")
    void toModel_energyCardEntitySpecial_mapsEnergyType() {
        EnergyCardEntity entity = new EnergyCardEntity();
        applyCommonFields(entity, "xy1-200", "Double Colorless Energy", "Energy");
        entity.setSubtypes(List.of("Special"));
        entity.setRules(List.of("Provides 2 Colorless Energy."));

        Card card = CardEntityMapper.toModel(entity);

        assertInstanceOf(EnergyCard.class, card);
        EnergyCard energy = (EnergyCard) card;
        assertEquals("xy1-200", energy.getId());
        assertEquals(List.of("Special"), energy.getSubtypes());
        assertEquals(EnergyType.SPECIAL, energy.getEnergyType());
    }

    @Test
    @DisplayName("toModel - EnergyCardEntity without Special subtype - defaults to BASIC")
    void toModel_energyCardEntityBasic_defaultsToBasic() {
        EnergyCardEntity entity = new EnergyCardEntity();
        applyCommonFields(entity, "xy1-201", "Grass Energy", "Energy");

        Card card = CardEntityMapper.toModel(entity);

        assertInstanceOf(EnergyCard.class, card);
        assertEquals(EnergyType.BASIC, ((EnergyCard) card).getEnergyType());
    }

    @Test
    @DisplayName("toModel - unknown CardEntity subtype - throws IllegalArgumentException")
    void toModel_unknownEntityType_throwsIllegalArgument() {
        CardEntity unknown = new CardEntity() {};
        unknown.setId("xy1-999");
        unknown.setName("Mystery");
        unknown.setSupertype("???");

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> CardEntityMapper.toModel(unknown));
        assertTrue(ex.getMessage().contains("Unknown card entity type"));
    }

    // -------------------------------------------------------------------------
    // fromDto tests
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("fromDto - Pokémon DTO with full data - returns fully populated PokemonCard")
    void fromDto_pokemon_returnsFullyPopulatedPokemonCard() {
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("xy1-1");
        dto.setName("Venusaur-EX");
        dto.setSupertype("Pokémon");
        dto.setSubtypes(List.of("Stage 2", "EX"));
        dto.setHp(180);
        dto.setTypes(List.of("Grass"));
        dto.setEvolvesFrom("Ivysaur");
        dto.setRetreatCost(List.of("Colorless", "Colorless", "Colorless"));
        dto.setRarity("Rare Holo EX");
        dto.setArtist("Eske Yoshinob");

        ExternalCardDTO.ExternalWeaknessResistanceDTO weakness = new ExternalCardDTO.ExternalWeaknessResistanceDTO();
        weakness.setType("Fire");
        weakness.setValue("x2");
        dto.setWeaknesses(List.of(weakness));

        ExternalCardDTO.ExternalAbilityDTO ability = new ExternalCardDTO.ExternalAbilityDTO();
        ability.setName("Overgrow");
        ability.setText("Heals 20.");
        ability.setType("Ability");
        dto.setAbilities(List.of(ability));

        ExternalCardDTO.ExternalAttackDTO attack = new ExternalCardDTO.ExternalAttackDTO();
        attack.setName("Vine Whip");
        attack.setDamage("60");
        attack.setCost(List.of("Grass", "Colorless"));
        attack.setText("Standard attack.");
        dto.setAttacks(List.of(attack));

        ExternalCardDTO.SetInfoDTO set = new ExternalCardDTO.SetInfoDTO();
        set.setId("xy1");
        set.setName("XY");
        dto.setSet(set);

        ExternalCardDTO.ImagesDTO images = new ExternalCardDTO.ImagesDTO();
        images.setLarge("https://example.com/img.png");
        dto.setImages(images);

        Card card = CardEntityMapper.fromDto(dto);

        assertInstanceOf(PokemonCard.class, card);
        PokemonCard pokemon = (PokemonCard) card;
        assertEquals("xy1-1", pokemon.getId());
        assertEquals("Venusaur-EX", pokemon.getName());
        assertEquals("Pokémon", pokemon.getSupertype());
        assertEquals(180, pokemon.getHp());
        assertEquals(CardStage.STAGE_2, pokemon.getStage());
        assertTrue(pokemon.isEx());
        assertEquals(1, pokemon.getWeaknesses().size());
        assertEquals("Fire", pokemon.getWeaknesses().get(0).getType());
        assertEquals("xy1", pokemon.getSetCode());
        assertEquals("XY", pokemon.getSetName());
        assertEquals("https://example.com/img.png", pokemon.getImageUrl());
    }

    @Test
    @DisplayName("fromDto - Trainer DTO - returns TrainerCard with correct trainerType")
    void fromDto_trainer_returnsTrainerCard() {
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("xy1-100");
        dto.setName("Professor Sycamore");
        dto.setSupertype("Trainer");
        dto.setSubtypes(List.of("Supporter"));
        dto.setRules(List.of("You may play only 1 Supporter card during your turn."));

        ExternalCardDTO.SetInfoDTO set = new ExternalCardDTO.SetInfoDTO();
        set.setId("xy1");
        set.setName("XY");
        dto.setSet(set);

        Card card = CardEntityMapper.fromDto(dto);

        assertInstanceOf(TrainerCard.class, card);
        TrainerCard trainer = (TrainerCard) card;
        assertEquals("xy1-100", trainer.getId());
        assertEquals(List.of("Supporter"), trainer.getSubtypes());
        assertEquals(1, trainer.getRules().size());
        assertEquals(TrainerType.SUPPORTER, trainer.getTrainerType());
        assertEquals("xy1", trainer.getSetCode());
    }

    @Test
    @DisplayName("fromDto - Energy DTO - returns EnergyCard with correct energyType")
    void fromDto_energy_returnsEnergyCard() {
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("xy1-200");
        dto.setName("Double Colorless Energy");
        dto.setSupertype("Energy");
        dto.setSubtypes(List.of("Special"));
        dto.setRules(List.of("Provides 2 Colorless Energy."));

        ExternalCardDTO.SetInfoDTO set = new ExternalCardDTO.SetInfoDTO();
        set.setId("xy1");
        set.setName("XY");
        dto.setSet(set);

        Card card = CardEntityMapper.fromDto(dto);

        assertInstanceOf(EnergyCard.class, card);
        EnergyCard energy = (EnergyCard) card;
        assertEquals("xy1-200", energy.getId());
        assertEquals(List.of("Special"), energy.getSubtypes());
        assertEquals(EnergyType.SPECIAL, energy.getEnergyType());
    }

    @Test
    @DisplayName("fromDto - unknown supertype - throws IllegalArgumentException")
    void fromDto_unknownSupertype_throwsIllegalArgumentException() {
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("xx-1");
        dto.setName("Mystery");
        dto.setSupertype("Item");

        assertThrows(IllegalArgumentException.class, () -> CardEntityMapper.fromDto(dto));
    }

    @Test
    @DisplayName("fromDto - null set and images - does not throw; setName/setCode/imageUrl are null")
    void fromDto_nullSetAndImages_doesNotThrow() {
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("xy1-101");
        dto.setName("Potion");
        dto.setSupertype("Trainer");
        // set and images intentionally left null

        assertDoesNotThrow(() -> {
            Card card = CardEntityMapper.fromDto(dto);
            assertNull(card.getSetName());
            assertNull(card.getSetCode());
            assertNull(card.getImageUrl());
        });
    }

    private static void applyCommonFields(CardEntity entity, String id, String name, String supertype) {
        entity.setId(id);
        entity.setName(name);
        entity.setSupertype(supertype);
        entity.setRarity("Rare Holo EX");
        entity.setSetName("XY");
        entity.setSetCode("xy1");
        entity.setArtist("Eske Yoshinob");
        entity.setImageUrl("https://example.com/img.png");
    }
}
