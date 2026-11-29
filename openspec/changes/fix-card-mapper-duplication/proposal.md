# Proposal: fix-card-mapper-duplication

**Date:** 2026-06-25
**Status:** proposed
**Author:** sdd-propose agent

---

## 1. Intent

### Problem

`CardServiceImpl` contains a private `mapToModel(ExternalCardDTO)` method that independently
re-implements the same supertype-dispatch logic and Pokémon field mapping already owned by
`CardEntityMapper`. The duplication spans:

- The `if ("Pokémon" / "Trainer" / "Energy")` dispatch block (lines 235–254 in CardServiceImpl)
- `buildPokemonCardModel()` — mirrors every field assignment in `CardEntityMapper.mapPokemon()`
  including `CardEnumDeriver` calls for `stage` and `ex`
- `applyCommonModelFields()` — mirrors `CardEntityMapper.applyCommonFields()`, differing only
  because it reads from `ExternalCardDTO` (with nested `set` and `images` objects) rather than
  `CardEntity`
- `mapToWeaknessResistanceModels()` and `mapToAbilityModels()` — build the same domain objects
  as the entity mapper's inline stream lambdas

Any change to `Card` subtype construction (a new field, a rename, a rule change in
`CardEnumDeriver`) must be applied in both places, making divergence inevitable.

### Why now

C8 is delivered and the codebase is in a clean post-checkpoint state. The next features
(deck validation, advanced game rules) are likely to touch card model fields. The duplication
becomes a maintenance liability the moment any field-level change is required.

### Success criteria

- `CardServiceImpl.mapToModel()`, `buildPokemonCardModel()`, and `applyCommonModelFields()` are
  deleted from `CardServiceImpl`
- `CardEntityMapper` gains a `fromDto(ExternalCardDTO)` static method that is the sole authority
  for constructing a `Card` model from an external DTO
- All existing tests pass without modification
- `CardServiceImpl` retains exclusive ownership of `saveCard()` / entity-building logic
  (DTO → entity path is NOT moved)

---

## 2. Scope

### In scope

| Item | Action |
|---|---|
| `CardEntityMapper.fromDto(ExternalCardDTO dto)` | Add — new public static method |
| `CardEntityMapper` private helper `buildPokemonFromDto(ExternalCardDTO)` | Add — private helper called by `fromDto` |
| `CardEntityMapper` private helper `applyCommonFieldsFromDto(ExternalCardDTO, Card)` | Add — handles nested `set` + `images` objects |
| `CardServiceImpl.mapToModel(ExternalCardDTO)` | Delete — replaced by delegation to `CardEntityMapper.fromDto()` |
| `CardServiceImpl.buildPokemonCardModel(ExternalCardDTO)` | Delete |
| `CardServiceImpl.applyCommonModelFields(ExternalCardDTO, Card)` | Delete |
| `CardServiceImpl.mapToWeaknessResistanceModels()` | Delete — inline in `buildPokemonFromDto` or extracted as private static in `CardEntityMapper` |
| `CardServiceImpl.mapToAbilityModels()` | Delete — same rationale |
| `CardServiceImpl.fetchSaveAndMapCard()` | Update call site: `mapToModel(dto)` → `CardEntityMapper.fromDto(dto)` |

### Out of scope

| Item | Reason |
|---|---|
| `CardEntityMapper` class rename | ~10 test files import it; no functional gain |
| DTO → entity path (`saveCard`, `buildPokemonCardEntity`, `mapToWeaknessResistanceEntities`, `mapToAbilityEntities`, `applyCommonEntityFields`) | Stays in `CardServiceImpl` — entity construction has Spring/JPA concerns (e.g. `attack.setPokemonCard(pokemon)`) not appropriate for a pure mapper |
| `EngineSupport.buildFossilStub()` | Has game-rule-specific knowledge (`CardStage`, bench rules, `FOSSIL_ITEM_TO_NAME`); belongs engine-side |
| New class hierarchy (Factory, AbstractCardMapper, etc.) | Over-engineering for a targeted dedup |
| Frontend or DB changes | Backend-only change |

---

## 3. Approach

### Unified method signature

```java
// CardEntityMapper.java — new public entry point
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

The exception type changes from `BadRequestException` (Spring-layer concern) to
`IllegalArgumentException` (pure Java) because `CardEntityMapper` must stay dependency-free
from Spring. `CardServiceImpl` can catch and re-wrap if needed, but in practice `saveCard()`
already validates supertype before reaching this path.

### Private helpers added to CardEntityMapper

`buildPokemonFromDto(ExternalCardDTO dto)` — exact port of `buildPokemonCardModel()`, using
the existing `mapToWeaknessResistanceModels` / `mapToAbilityModels` logic inlined as private
statics (or extracted as `mapWeaknesses(List<...>)` / `mapAbilities(List<...>)`).

`applyCommonFieldsFromDto(ExternalCardDTO dto, Card card)` — exact port of
`applyCommonModelFields()` including the null-guards for `dto.getSet()` and `dto.getImages()`.

### Delegation in CardServiceImpl

`fetchSaveAndMapCard()` currently calls:
```java
Card model = applyCertification(mapToModel(externalCard));
```
becomes:
```java
Card model = applyCertification(CardEntityMapper.fromDto(externalCard));
```

All three deleted methods and their imports (`CardEnumDeriver`, duplicated model constructors
imported twice) are removed from `CardServiceImpl`.

### Rationale

`CardEntityMapper` is already the declared owner of "external representation → Card model"
concerns. It is a `final` utility class with only static methods — adding `fromDto` is a
natural extension. The DTO is not a JPA entity and carries no Hibernate session dependency,
so the existing Javadoc transaction warning does not apply to the new method.

Keeping entity-building in `CardServiceImpl` is deliberate: `buildPokemonCardEntity` wires
`attack.setPokemonCard(pokemon)` (an ORM back-reference) — that coupling is appropriate in
a `@Service` and wrong in a pure mapper.

---

## 4. Migration — exact duplicate blocks

### Blocks deleted from CardServiceImpl

**Block A — supertype dispatch + model construction** (`mapToModel`, lines 231–255)
Replaced 1:1 by `CardEntityMapper.fromDto()`.

**Block B — Pokémon model builder** (`buildPokemonCardModel`, lines 257–280)
Field-for-field identical to `CardEntityMapper.mapPokemon()` except source is `ExternalCardDTO`
instead of `PokemonCardEntity`. Ported as `CardEntityMapper.buildPokemonFromDto()`.

**Block C — common DTO→model fields** (`applyCommonModelFields`, lines 299–312)
Ported as `CardEntityMapper.applyCommonFieldsFromDto()`. Null-guards for `dto.getSet()` and
`dto.getImages()` are preserved verbatim.

**Block D — collection helpers** (`mapToWeaknessResistanceModels`, lines 339–344;
`mapToAbilityModels`, lines 355–360)
These become private static methods on `CardEntityMapper` (same logic, same return types).
The entity variants (`mapToWeaknessResistanceEntities`, `mapToAbilityEntities`) stay in
`CardServiceImpl` — they produce JPA entities, not domain models.

---

## 5. Test impact

No test files are expected to require modification:

- Tests that import `CardEntityMapper` test `toModel(CardEntity)` — untouched.
- Tests for `CardServiceImpl` mock `PokemonTCGClient`, `CardRepository`, and
  `CardCertificationService`. The internal `mapToModel` is private and tested only
  indirectly via `getCardById` / `synchronizeCatalog`. After the change the behavior
  is identical; only the implementation delegate changes.
- `CardEntityMapper` gains a new method (`fromDto`) which should be covered by a new
  unit test verifying all three supertypes. This is additive — no existing test breaks.

Estimated new tests: 3–5 unit tests in `CardEntityMapperTest` (one per supertype for
`fromDto`, one for unknown supertype guard).

---

## 6. Risks and open questions

| Risk | Severity | Notes |
|---|---|---|
| `BadRequestException` → `IllegalArgumentException` for unknown supertype in `fromDto` | Low | `saveCard()` already validates supertype before calling `mapToModel`; the exception is unreachable in normal flow. Change is safe but reviewers should confirm no caller depends on `BadRequestException` specifically. |
| Certification service not called in `fromDto` | None — by design | `applyCertification` is a `CardServiceImpl` concern; it wraps the result of `fromDto`. The mapper returns a plain `Card`. |
| Import cleanup in `CardServiceImpl` | Low | Several imports become unused after deletion: `CardEnumDeriver`, `EnergyCard`, `PokemonCard`, `TrainerCard`, `WeaknessResistance`, `Ability`, `Attack`. Compiler will flag them — trivial to remove. |
| `ExternalCardDTO` dependency in `CardEntityMapper` | Medium | `CardEntityMapper` currently has zero dependency on `clients.*`. Adding `ExternalCardDTO` creates a cross-package coupling. Acceptable because the mapper already imports engine, entity, and model packages. Reviewers should confirm no circular dependency is introduced. |
