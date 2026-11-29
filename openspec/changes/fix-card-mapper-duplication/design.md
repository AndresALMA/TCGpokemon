# Design: fix-card-mapper-duplication

**Date:** 2026-06-25
**Status:** ready
**Phase:** design

---

## Package dependency check

| Class | Package |
|---|---|
| `CardEntityMapper` | `ar.edu.utn.frc.tup.piii.mappers` |
| `ExternalCardDTO` | `ar.edu.utn.frc.tup.piii.clients` |
| `CardEnumDeriver` | `ar.edu.utn.frc.tup.piii.engine` |

`ExternalCardDTO` is a plain data class with no imports from `mappers`. The dependency direction
after this change is `mappers → clients`, which is a new edge but introduces no cycle.
`clients` already has no dependency on `mappers`. Safe to proceed.

---

## Method signatures

### New public entry point

```java
// CardEntityMapper.java
public static Card fromDto(ExternalCardDTO dto)
```

- `dto` must not be `null` (caller responsibility; no null guard added — consistent with `toModel`).
- Returns a fully populated `Card` subtype.
- Throws `IllegalArgumentException` for unrecognised supertype.

### New private helpers (all static, all in `CardEntityMapper`)

```java
private static PokemonCard buildPokemonFromDto(ExternalCardDTO dto)

private static void applyCommonFieldsFromDto(ExternalCardDTO dto, Card card)

private static List<WeaknessResistance> mapWeaknessResistances(
        List<ExternalCardDTO.ExternalWeaknessResistanceDTO> source)

private static List<Ability> mapAbilities(
        List<ExternalCardDTO.ExternalAbilityDTO> source)
```

`mapWeaknessResistances` and `mapAbilities` are the exact logic currently in
`CardServiceImpl.mapToWeaknessResistanceModels` / `mapToAbilityModels`. They return `null`
when `source` is `null` (preserve existing null behaviour).

---

## Full body of `fromDto`

```java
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
```

---

## Full body of `buildPokemonFromDto`

```java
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
```

Note: `CardServiceImpl` currently uses `Collectors.toList()` for the attacks stream. The mapper
uses `.toList()` (Java 16+ unmodifiable list) consistent with the existing entity path in
`CardEntityMapper.mapPokemon()`. This is a deliberate minor cleanup; the domain model does not
require mutability on this list.

---

## Full body of `applyCommonFieldsFromDto`

```java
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
```

Verbatim port of `CardServiceImpl.applyCommonModelFields`. Null-guards preserved.

---

## `applyCommonModelFields` — stays in `CardServiceImpl` or moves?

It MOVES to `CardEntityMapper` as `applyCommonFieldsFromDto` (private static). The instance
method in `CardServiceImpl` is deleted entirely. The entity variant
`applyCommonEntityFields(ExternalCardDTO, CardEntity)` stays in `CardServiceImpl` — it writes
to a `CardEntity`, not a `Card` model.

---

## `CardServiceImpl.fetchSaveAndMapCard` after change

```java
// Before
Card model = applyCertification(mapToModel(externalCard));

// After
Card model = applyCertification(CardEntityMapper.fromDto(externalCard));
```

No other changes to `fetchSaveAndMapCard`.

---

## Imports added to `CardEntityMapper`

```java
import ar.edu.utn.frc.tup.piii.clients.ExternalCardDTO;
```

That is the only new import. All other types (`Card`, `PokemonCard`, `TrainerCard`,
`EnergyCard`, `Ability`, `Attack`, `WeaknessResistance`, `CardEnumDeriver`) are already
imported.

---

## Imports removed from `CardServiceImpl`

After deleting the five methods, these imports become unused and must be removed:

```java
import ar.edu.utn.frc.tup.piii.engine.CardEnumDeriver;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import ar.edu.utn.frc.tup.piii.models.WeaknessResistance;
import ar.edu.utn.frc.tup.piii.models.Ability;
import ar.edu.utn.frc.tup.piii.models.Attack;
```

Verify with `javac -Xlint:unused` or compiler warnings before committing.

---

## Unit tests required

Add to `CardEntityMapperTest` (new test class or existing file, whichever already exists):

| Test | Scenario |
|---|---|
| `fromDto_pokemon_returnsFullyPopulatedPokemonCard` | Pokémon DTO with all fields; assert type, hp, stage, ex, weaknesses, common fields |
| `fromDto_trainer_returnsTrainerCard` | Trainer DTO; assert type, trainerType, common fields |
| `fromDto_energy_returnsEnergyCard` | Energy DTO; assert type, energyType, common fields |
| `fromDto_unknownSupertype_throwsIllegalArgumentException` | `supertype = "Item"`; assert `IllegalArgumentException` |
| `fromDto_nullSetAndImages_doesNotThrow` | Trainer DTO with `set = null`, `images = null`; assert no exception, null fields |

These are additive. No existing test is modified.

---

## Files changed

| File | Change |
|---|---|
| `BE/src/main/java/ar/edu/utn/frc/tup/piii/mappers/CardEntityMapper.java` | Add `fromDto`, `buildPokemonFromDto`, `applyCommonFieldsFromDto`, `mapWeaknessResistances`, `mapAbilities`; add one import |
| `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/CardServiceImpl.java` | Delete 5 methods; update `fetchSaveAndMapCard` call site; remove 7+ imports |
| `BE/src/test/java/ar/edu/utn/frc/tup/piii/mappers/CardEntityMapperTest.java` | Add 5 new test cases for `fromDto` |

Total: 3 files. No DB, FE, or engine changes.
