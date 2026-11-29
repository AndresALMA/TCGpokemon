# Spec: Abstract Factory / Module Refactor of EffectRegistryFactory

- **Change:** `abstract-factory-effect-modules`
- **Status:** spec
- **Artifact store:** hybrid

---

## Purpose

Define what MUST be true after `EffectRegistryFactory` is decomposed into a
`CardEffectModule` interface + ~20 module implementations + shared helper
collaborators, with zero behavioral change to the engine.

---

## Requirements

### RF-01 — CardEffectModule Interface

The system MUST introduce a `CardEffectModule` interface in package
`ar.edu.utn.frc.tup.piii.engine.effects.registry` with the single method
`void register(EffectRegistry registry)`.

The interface MUST be package-private (no `public` modifier).

The interface MUST NOT carry Spring annotations or any framework dependency.

#### Scenario: Interface is visible within the package

- GIVEN the `engine.effects.registry` package
- WHEN a new class in that package declares `implements CardEffectModule`
- THEN it compiles without widening any existing type's visibility

#### Scenario: Interface is invisible outside the package

- GIVEN a class outside `engine.effects.registry`
- WHEN it attempts to reference `CardEffectModule`
- THEN the compiler rejects the reference with a visibility error

---

### RF-02 — Shared Helper Extraction (Prerequisite)

Before any group module is extracted, the system MUST extract the following
shared collaborators as package-private types in `engine.effects.registry`:

| Collaborator | What it holds |
|---|---|
| `D` / `EffectConstants` | Damage constants (`TEN`…`SIXTY`) |
| `AttackEffects` / `EffectBuilders` | Static builder methods (`rider`, `cost`, `costAndRider`, `modifier`, `both`) |
| `EffectHelpers` | Utility methods (`shufflePlayerDeck`, `isBasicEnergy`, `findPlayerOf`, `isPokemonNameInPlay`, plus any others shared across groups) |

After this step: `EffectRegistryFactory` MUST still compile, MUST still hold
all 33 `registerGN()` methods, and the full BE test suite MUST be green.

#### Scenario: Helper extraction leaves behavior unchanged

- GIVEN `EffectRegistryFactory` delegates helper/builder calls to the extracted collaborators
- WHEN `EffectRegistryFactory.build()` is called
- THEN the returned `EffectRegistry` is functionally identical to the pre-extraction baseline
- AND all 440+ BE tests pass

---

### RF-03 — Module Registration Contract

Each `CardEffectModule` implementation MUST populate the shared `EffectRegistry`
with exactly the registrations that were previously in the corresponding
`registerGN()` method body, copied verbatim.

A module MUST NOT duplicate, skip, or reorder registrations relative to the
source `registerGN()` block it replaces.

#### Scenario: Module registers its assigned cards correctly

- GIVEN a `CardEffectModule` implementation (e.g. `StatusHealCoinModule`) is instantiated
- WHEN `module.register(registry)` is called on an empty `EffectRegistry`
- THEN all card entries previously registered by the corresponding `registerGN()` method are present in `registry`
- AND no additional entries are present beyond those in the source block

#### Scenario: Missing module drops registrations (negative)

- GIVEN `build()` is called with one module omitted from the list
- WHEN the resulting `EffectRegistry` is inspected
- THEN the entries that belonged to the omitted module's source group are absent
- AND at least one existing BE test that exercises those cards fails

---

### RF-04 — build() Order Is Preserved

`EffectRegistryFactory.build()` MUST apply modules in the exact same sequence
as the current `registerGN()` call order. The module list is the authoritative
ordered declaration of that sequence.

Later modules MAY override registrations made by earlier modules (e.g.
`OverrideG18Module` overrides a `G1` registration). This is intentional and
load-bearing; reordering modules is a behavioral regression.

#### Scenario: Override module takes effect when applied last

- GIVEN `StatusHealCoinModule` (G1) is applied first
- AND `OverrideG18Module` (G18) is applied after it in the same `build()` call
- WHEN the key overridden by G18 is looked up in the returned `EffectRegistry`
- THEN the value is the one registered by `OverrideG18Module`, not the G1 value

#### Scenario: Reordering override module causes regression

- GIVEN `OverrideG18Module` is placed BEFORE `StatusHealCoinModule` in the module list
- WHEN `build()` is called
- THEN the overridden key resolves to the G1 value (G18's registration is clobbered)
- AND at least one existing BE test that depends on the G18 override fails

---

### RF-05 — Registration Count Invariant

After all modules are extracted and `build()` is rewritten to iterate the
module list, the total number of entries across all five maps of the returned
`EffectRegistry` MUST equal **558**.

#### Scenario: Final registration count matches baseline

- GIVEN all ~20 modules are applied via `build()`
- WHEN the five registry maps are summed
- THEN the total entry count is exactly 558

#### Scenario: Count is verified after each module extraction

- GIVEN one new module has just been extracted
- WHEN the BE test suite runs
- THEN the suite is green (behavioral guard = all 440+ tests pass)

---

### RNF-01 — Spring-Free Engine

The engine package `ar.edu.utn.frc.tup.piii.engine` (including all sub-packages)
MUST NOT import or reference any class from `org.springframework`, `javax.persistence`,
`jakarta.persistence`, or any WebSocket framework after this change.

Module instantiation in `build()` MUST use plain `new` — no DI container.

#### Scenario: No Spring imports introduced

- GIVEN the refactored `engine.effects.registry` package
- WHEN all Java files in the package are scanned for Spring/JPA/WebSocket imports
- THEN zero occurrences are found

---

### RNF-02 — Continuous Test-Suite Green

The full BE test suite (`cd BE && ./mvnw test -Djacoco.skip=true`) MUST be
green after EVERY individual step: helper extraction, interface introduction,
and each module extraction. A failing step MUST be fixed before proceeding to
the next module.

#### Scenario: Suite stays green mid-refactor

- GIVEN one module has been extracted and `build()` delegates that group to the module
- WHEN the test command is executed
- THEN exit code is 0 and no test failures are reported

---

### RNF-03 — No New Public Surface

All new types (`CardEffectModule`, module classes, helper collaborators) MUST be
package-private. No `public` class, interface, or method is added by this change.

#### Scenario: No public type leaks out of the package

- GIVEN the refactored `engine.effects.registry` package
- WHEN the compiled bytecode is inspected for public types introduced by this change
- THEN zero new public types are found

---

## Assumptions

1. The five `EffectRegistry` maps referred to in RF-05 are the ones already present in `EffectRegistry`; their names are confirmed in design.
2. The exact override key(s) that G18 overrides will be identified during design/apply; the spec treats it as "at least one key is overridden."
3. Consolidation boundaries (which small groups merge into which neighbors) are a design decision — this spec only requires that no two groups with an override-order dependency between them are merged into a single module.
