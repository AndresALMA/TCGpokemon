# Spec: fix-card-mapper-duplication

**Date:** 2026-06-25
**Status:** ready
**Phase:** spec

---

## Requirements

### Functional

**RF-01 — `CardEntityMapper.fromDto(ExternalCardDTO)`**
`CardEntityMapper` MUST expose a `public static Card fromDto(ExternalCardDTO dto)` method that is
the sole authority for constructing a `Card` domain model from an `ExternalCardDTO`. The method
MUST handle all three supertypes (`"Pokémon"`, `"Trainer"`, `"Energy"`) and MUST throw
`IllegalArgumentException` for any unrecognised supertype string.

**RF-02 — `CardServiceImpl` delegates, does not dispatch**
`CardServiceImpl` MUST NOT contain supertype-dispatch logic for constructing `Card` models from
`ExternalCardDTO`. The methods `mapToModel`, `buildPokemonCardModel`, and `applyCommonModelFields`
MUST be deleted. The private helpers `mapToWeaknessResistanceModels` and `mapToAbilityModels`
MUST be deleted from `CardServiceImpl`. The call site in `fetchSaveAndMapCard` MUST become
`CardEntityMapper.fromDto(externalCard)`.

**RF-03 — Entity path unchanged**
The DTO → entity path (`saveCard`, `buildPokemonCardEntity`, `applyCommonEntityFields`,
`mapToWeaknessResistanceEntities`, `mapToAbilityEntities`) MUST remain in `CardServiceImpl`
without modification.

**RF-04 — `EngineSupport.buildFossilStub()` unchanged**
`buildFossilStub` is out of scope and MUST NOT be touched.

### Non-Functional

**RNF-01 — No circular dependency**
`CardEntityMapper` is in package `ar.edu.utn.frc.tup.piii.mappers`. `ExternalCardDTO` is in
`ar.edu.utn.frc.tup.piii.clients`. The `clients` package MUST NOT import from `mappers`.
Verify: `ExternalCardDTO.java` has no import of `CardEntityMapper`. If it does, this change
is blocked until that coupling is resolved first.

**RNF-02 — All existing tests stay green**
No existing test file may be modified as a result of this change. Any modification to an
existing test is a regression and must be reported as a spec violation.

**RNF-03 — `CardEntityMapper` remains Spring-free**
`CardEntityMapper` MUST NOT import any class from `org.springframework.*`. The `fromDto` method
MUST NOT throw `BadRequestException` or any Spring/HTTP exception type.

---

## Acceptance Scenarios

### S-01: fromDto routes Pokémon supertype
**Given** an `ExternalCardDTO` with `supertype = "Pokémon"`, `hp = 120`, valid subtypes, weaknesses, resistances, abilities, attacks, set, and images  
**When** `CardEntityMapper.fromDto(dto)` is called  
**Then** the returned object is a `PokemonCard` with all Pokémon fields populated, `stage` and `ex` derived via `CardEnumDeriver`, and common fields (id, name, supertype, rarity, setName, setCode, artist, imageUrl) set from the DTO

### S-02: fromDto routes Trainer supertype
**Given** an `ExternalCardDTO` with `supertype = "Trainer"`, valid subtypes and rules  
**When** `CardEntityMapper.fromDto(dto)` is called  
**Then** the returned object is a `TrainerCard` with `subtypes`, `rules`, and `trainerType` (derived via `CardEnumDeriver`) set, and common fields populated

### S-03: fromDto routes Energy supertype
**Given** an `ExternalCardDTO` with `supertype = "Energy"`, valid subtypes and rules  
**When** `CardEntityMapper.fromDto(dto)` is called  
**Then** the returned object is an `EnergyCard` with `subtypes`, `rules`, and `energyType` (derived via `CardEnumDeriver`) set, and common fields populated

### S-04: fromDto rejects unknown supertype
**Given** an `ExternalCardDTO` with `supertype = "Unknown"`  
**When** `CardEntityMapper.fromDto(dto)` is called  
**Then** `IllegalArgumentException` is thrown (NOT `BadRequestException`)

### S-05: fromDto handles null set and images without throwing
**Given** an `ExternalCardDTO` with `supertype = "Trainer"`, `set = null`, and `images = null`  
**When** `CardEntityMapper.fromDto(dto)` is called  
**Then** no `NullPointerException` is thrown; `setName`, `setCode`, and `imageUrl` on the returned card are `null`

### S-06: CardServiceImpl no longer dispatches supertypes
**Given** the compiled `CardServiceImpl` class  
**When** it is inspected  
**Then** no method named `mapToModel`, `buildPokemonCardModel`, `applyCommonModelFields`, `mapToWeaknessResistanceModels`, or `mapToAbilityModels` exists in `CardServiceImpl`

### S-07: fetchSaveAndMapCard delegates to mapper
**Given** `fetchSaveAndMapCard(String id)` in `CardServiceImpl`  
**When** it resolves the external card  
**Then** it calls `CardEntityMapper.fromDto(externalCard)` (not a private `mapToModel` call)

### S-08: toModel(CardEntity) is unaffected
**Given** existing calls to `CardEntityMapper.toModel(CardEntity)`  
**When** those paths execute  
**Then** behaviour is identical to pre-change; all existing `CardEntityMapperTest` test cases pass

### S-09: Certification is applied after fromDto, not inside it
**Given** `fetchSaveAndMapCard` calls `CardEntityMapper.fromDto(externalCard)`  
**When** the result is wrapped  
**Then** `applyCertification(card)` is called on the result of `fromDto`, not inside `fromDto` itself; the returned `Card` from `fromDto` has no `certificationStatus` set
