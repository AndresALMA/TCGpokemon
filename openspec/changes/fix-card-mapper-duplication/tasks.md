# Tasks: fix-card-mapper-duplication

**Date:** 2026-06-25
**Status:** ready
**Phase:** tasks
**Branch:** `feature/backend-fix-card-mapper-duplication`

---

## Execution order

Tasks are strictly sequential — each step validates the codebase before the next modification.

---

## T-01 — Create feature branch

**Depends on:** nothing  
**Parallel with:** nothing  
**Satisfies:** prerequisite for all tasks

```
git checkout develop
git pull origin develop
git checkout -b feature/backend-fix-card-mapper-duplication
```

---

## T-02 — Verify `Attack.java` constructor signature

**Depends on:** T-01  
**Parallel with:** nothing  
**Satisfies:** RF-01 (prerequisite — confirms `buildPokemonFromDto` constructor call is valid)

Read `BE/src/main/java/ar/edu/utn/frc/tup/piii/models/Attack.java` and confirm the constructor accepts `(String name, String damage, List<String> cost, String text)` in that order. If the signature differs, update `buildPokemonFromDto` accordingly before proceeding. Do not write any code until this check is done.

---

## T-03 — Verify `ExternalCardDTO` has no import of `CardEntityMapper`

**Depends on:** T-01  
**Parallel with:** T-02  
**Satisfies:** RNF-01 (circular dependency check — if violated, change is blocked)

Read `BE/src/main/java/ar/edu/utn/frc/tup/piii/clients/ExternalCardDTO.java` and confirm no import from `ar.edu.utn.frc.tup.piii.mappers` exists. If a circular dependency is found, stop and report before proceeding.

---

## T-04 — Add `fromDto` and private helpers to `CardEntityMapper`

**Depends on:** T-02, T-03  
**Parallel with:** nothing  
**Satisfies:** RF-01, RNF-02, RNF-03, S-01, S-02, S-03, S-04, S-05, S-08, S-09

Add to `BE/src/main/java/ar/edu/utn/frc/tup/piii/mappers/CardEntityMapper.java`:

1. One new import: `import ar.edu.utn.frc.tup.piii.clients.ExternalCardDTO;`
2. Public static method `fromDto(ExternalCardDTO dto)` — exact body from design.md §"Full body of fromDto"
3. Private static method `buildPokemonFromDto(ExternalCardDTO dto)` — exact body from design.md §"Full body of buildPokemonFromDto"
4. Private static method `applyCommonFieldsFromDto(ExternalCardDTO dto, Card card)` — exact body from design.md §"Full body of applyCommonFieldsFromDto"
5. Private static method `mapWeaknessResistances(List<ExternalCardDTO.ExternalWeaknessResistanceDTO> source)` — port logic from `CardServiceImpl.mapToWeaknessResistanceModels`; return `null` when `source == null`
6. Private static method `mapAbilities(List<ExternalCardDTO.ExternalAbilityDTO> source)` — port logic from `CardServiceImpl.mapToAbilityModels`; return `null` when `source == null`

Constraints:
- No `org.springframework.*` imports
- No `BadRequestException` or any HTTP exception type
- `certificationStatus` MUST NOT be set inside `fromDto`

Run after editing:
```
cd BE && ./mvnw test -Djacoco.skip=true
```
All tests must stay green before proceeding.

---

## T-05 — Update `CardServiceImpl.fetchSaveAndMapCard` call site

**Depends on:** T-04  
**Parallel with:** nothing  
**Satisfies:** RF-02, S-07

In `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/CardServiceImpl.java`, replace:

```java
Card model = applyCertification(mapToModel(externalCard));
```

with:

```java
Card model = applyCertification(CardEntityMapper.fromDto(externalCard));
```

No other changes to `fetchSaveAndMapCard`.

Run after editing:
```
cd BE && ./mvnw test -Djacoco.skip=true
```

---

## T-06 — Delete five model-mapping methods from `CardServiceImpl`

**Depends on:** T-05  
**Parallel with:** nothing  
**Satisfies:** RF-02, S-06

Delete from `CardServiceImpl`:
- `mapToModel(ExternalCardDTO)`
- `buildPokemonCardModel(ExternalCardDTO)`
- `applyCommonModelFields(ExternalCardDTO, Card)`
- `mapToWeaknessResistanceModels(...)`
- `mapToAbilityModels(...)`

Then remove the now-unused imports:
```java
import ar.edu.utn.frc.tup.piii.engine.CardEnumDeriver;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import ar.edu.utn.frc.tup.piii.models.WeaknessResistance;
import ar.edu.utn.frc.tup.piii.models.Ability;
import ar.edu.utn.frc.tup.piii.models.Attack;
```

Verify with compiler warnings (`-Xlint:unused`) that no orphaned import remains.

Run after editing:
```
cd BE && ./mvnw test -Djacoco.skip=true
```
All tests must pass. RF-03 (entity path) must be untouched — do not modify `saveCard`, `buildPokemonCardEntity`, `applyCommonEntityFields`, `mapToWeaknessResistanceEntities`, or `mapToAbilityEntities`.

---

## T-07 — Add unit tests for `fromDto` in `CardEntityMapperTest`

**Depends on:** T-06  
**Parallel with:** nothing  
**Satisfies:** RNF-02, S-01, S-02, S-03, S-04, S-05

Add to `BE/src/test/java/ar/edu/utn/frc/tup/piii/mappers/CardEntityMapperTest.java` (do NOT modify any existing test):

| Test method | Scenario | Key assertions |
|---|---|---|
| `fromDto_pokemon_returnsFullyPopulatedPokemonCard` | S-01 | result is `PokemonCard`, hp, stage, ex, weaknesses, common fields all set |
| `fromDto_trainer_returnsTrainerCard` | S-02 | result is `TrainerCard`, trainerType, subtypes, rules, common fields |
| `fromDto_energy_returnsEnergyCard` | S-03 | result is `EnergyCard`, energyType, subtypes, rules, common fields |
| `fromDto_unknownSupertype_throwsIllegalArgumentException` | S-04 | `assertThrows(IllegalArgumentException.class, ...)` with supertype `"Item"` |
| `fromDto_nullSetAndImages_doesNotThrow` | S-05 | no exception thrown; `setName`, `setCode`, `imageUrl` are `null` |

Run after editing:
```
cd BE && ./mvnw test -Djacoco.skip=true
```
All 5 new tests must pass.

---

## T-08 — Run full test suite (including JaCoCo)

**Depends on:** T-07  
**Parallel with:** nothing  
**Satisfies:** RNF-02 (final gate — all existing tests green, no regressions)

```
cd BE && ./mvnw verify
```

All tests must pass. JaCoCo must not drop below the project threshold. If coverage drops, add missing test coverage in `CardEntityMapperTest` before proceeding.

---

## T-09 — Commit and push

**Depends on:** T-08  
**Parallel with:** nothing  
**Satisfies:** delivery

```
git add BE/src/main/java/ar/edu/utn/frc/tup/piii/mappers/CardEntityMapper.java
git add BE/src/main/java/ar/edu/utn/frc/tup/piii/services/CardServiceImpl.java
git add BE/src/test/java/ar/edu/utn/frc/tup/piii/mappers/CardEntityMapperTest.java
git commit -m "refactor(be): move DTO-to-model mapping to CardEntityMapper.fromDto"
git push -u origin feature/backend-fix-card-mapper-duplication
```

---

## T-10 — Open PR against `develop`

**Depends on:** T-09  
**Parallel with:** nothing  
**Satisfies:** delivery / team review

PR title: `refactor(be): move DTO-to-model mapping to CardEntityMapper.fromDto`

PR description must reference:
- Files changed: `CardEntityMapper.java`, `CardServiceImpl.java`, `CardEntityMapperTest.java`
- Methods deleted from `CardServiceImpl` (list all 5)
- New `fromDto` entry point and 4 private helpers
- 5 new unit tests added

---

## Summary

| Task | Type | Sequential after |
|---|---|---|
| T-01 | setup | — |
| T-02 | verify | T-01 |
| T-03 | verify | T-01 (parallel with T-02) |
| T-04 | implement | T-02, T-03 |
| T-05 | implement | T-04 |
| T-06 | delete / clean | T-05 |
| T-07 | test | T-06 |
| T-08 | validate | T-07 |
| T-09 | commit | T-08 |
| T-10 | PR | T-09 |

**Files touched:** 3  
**New methods:** 5 (1 public + 4 private in `CardEntityMapper`)  
**Methods deleted:** 5 from `CardServiceImpl`  
**New tests:** 5

---

## Review Workload Forecast

- Estimated changed lines: ~120 (add) + ~80 (delete) = ~200 lines net
- Chained PRs recommended: No (single PR, well within 400-line budget)
- Decision needed before apply: No
