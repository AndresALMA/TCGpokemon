# Change Proposal: Abstract Factory / Module pattern for EffectRegistryFactory

- **Change name:** `abstract-factory-effect-modules`
- **Status:** proposed
- **Artifact store:** hybrid (engram + openspec)
- **Author phase:** sdd-propose

---

## 1. Intent

### Problem

`EffectRegistryFactory` is a single 3603-line `final` utility class that wires **558 card-effect
registrations** through **33 private static `registerGN()` methods**, all funneled into one
`build()` method. It has grown into a god-object:

- A single file is the merge-conflict bottleneck for every contributor adding cards.
- Cognitive load is enormous — finding "where is card X registered" means scanning 3.6k lines.
- The grouping is incoherent: a mix of mechanic-based groups (`G1`–`G16`), set/batch groups
  (`Q20`, `R11`, `S6`, `G17`+), and ad-hoc clusters (`G20ClusterA`). There is no contract that
  tells a new contributor where a new card belongs.
- The class mixes three unrelated concerns: shared helper utilities, effect builders, and the
  per-group registration data.

### Why now

C8 is delivered and the engine is feature-complete (440 tests, 11/11 §4.8 scenarios green). This
is the right moment to pay down structural debt **before** the next wave of card additions makes
the file even larger and the merge pain worse. Refactoring now is a pure internal restructure with
zero behavioral change — the safest possible time to do it.

### Success looks like

- `build()` composes a list of small, self-contained modules instead of calling 33 private methods.
- Each module is a separately-openable, separately-reviewable, ~80–250 line file.
- All 558 registrations are byte-for-byte equivalent in content and **identical in application
  order**.
- Full BE test suite stays green after **every** module extraction (strict TDD).
- The engine remains 100% Spring-free.

---

## 2. Scope

### In scope

- Introduce a `CardEffectModule` interface inside the existing `engine.effects.registry` package.
- Extract shared helpers (constants, builders, private utilities) into dedicated package-private
  collaborators **first**, before any group is split out.
- Split the 33 `registerGN()` methods into ~18–20 `CardEffectModule` implementations via
  **verbatim extraction** (Approach A), consolidating tiny groups into logical neighbors.
- Rewrite `build()` to iterate an ordered, explicit module list that **preserves the exact current
  call order**.

### Out of scope

- **Mechanic-based reorganization (Approach B)** — re-bucketing cards by game mechanic rather than
  by their historical `GN` group. This is a meaningful future improvement but is a *content* change
  that breaks verbatim equivalence and must be its own change with its own verification.
- Spring DI / component-scan auto-discovery of modules. The engine stays Spring-free; the module
  list is assembled by plain `new` in `build()`.
- Any change to `EffectRegistry` (stays a pure POJO with its 5 HashMap fields).
- Any change to the strategy interfaces (`AttackEffect`, `TrainerEffectStrategy`,
  `AbilityStrategy`, `PassiveEffect`).
- Any change to the single call site in `GameEngine` — `EffectRegistryFactory.build()` keeps the
  same signature and behavior.
- Renaming cards, changing damage values, or touching certification baselines.

---

## 3. New interface

A minimal functional-style contract, package-private to `engine.effects.registry`:

```java
package ar.edu.utn.frc.tup.piii.engine.effects.registry;

/**
 * A cohesive group of card-effect registrations.
 *
 * <p>Implementations populate the shared {@link EffectRegistry} with their attacks,
 * trainer effects, abilities and passives. Modules are applied in the order declared
 * by {@link EffectRegistryFactory#build()} — that order is load-bearing because later
 * modules may intentionally override registrations from earlier ones.
 */
interface CardEffectModule {
    void register(EffectRegistry registry);
}
```

Notes:

- Package-private, so existing package-private access to helpers/builders is preserved with no
  visibility widening.
- No Spring annotations. No return value. Pure side-effect on the passed registry — identical
  semantics to today's `registerGN(EffectRegistry r)` methods.

---

## 4. Prerequisite step (extract shared helpers FIRST)

Before any group module is moved, the shared machinery the groups depend on must live somewhere the
modules can reach. This is the highest-risk part and must be done as the first, isolated commits.

Helpers/collaborators to extract into the `engine.effects.registry` package (package-private):

1. **`D` constants class** — the inner damage-constants class (`TEN`…`SIXTY`). Promote to a
   package-private top-level class (or a shared `EffectConstants`) so every module references the
   same constants.
2. **`AttackEffect` builders** — `rider()`, `cost()`, `costAndRider()`, `modifier()`, `both()`.
   Move into a package-private `AttackEffects` (or `EffectBuilders`) helper with static factory
   methods.
3. **Private utility helpers** used across groups: `shufflePlayerDeck`, `isBasicEnergy`,
   `findPlayerOf`, `isPokemonNameInPlay` (and any others surfaced during extraction). Move into a
   package-private `EffectHelpers` utility.

Acceptance for the prerequisite: after extraction, `EffectRegistryFactory` still compiles, still
holds all 33 `registerGN()` methods, delegates helper/builder calls to the new collaborators, and
the **full test suite is green**. Only then do group modules start moving.

---

## 5. Module list (~18–20 modules)

Verbatim extraction of the existing groups, consolidating groups under ~40 lines into a logical
neighbor. Line counts are approximate, derived from the current `registerGN()` method spans. **The
declared order below mirrors the current `build()` order and MUST NOT change** (see §6 override
note).

| # | Module (proposed name) | Source group(s) | Approx. lines |
|---|------------------------|-----------------|---------------|
| 1  | `StatusHealCoinModule`        | G1                     | ~180 |
| 2  | `CoreAttacksModule`           | G2 + G3 + G4 (small)   | ~70  |
| 3  | `EnergyManipulationModule`    | G5 + G6 (small)        | ~65  |
| 4  | `SelectionResolveModule`      | G7 + G8 (small)        | ~60  |
| 5  | `BenchSpreadModule`           | G9 + G12               | ~130 |
| 6  | `DeckSearchModule`            | G11 + G10              | ~120 |
| 7  | `ConditionalDamageModule`     | G13                    | ~120 |
| 8  | `TrainerSupportModule`        | G15                    | ~190 |
| 9  | `AbilityPassiveModule`        | G16                    | ~105 |
| 10 | `BatchG17Module`              | G17                    | ~205 |
| 11 | `BatchG14Module`              | G14                    | ~75  |
| 12 | `BatchQ20Module`              | Q20                    | ~210 |
| 13 | `BatchR11Module`              | R11                    | ~180 |
| 14 | `BatchS6Module`               | S6                     | ~135 |
| 15 | `OverrideG18Module`           | G18 (load-bearing)     | ~100 |
| 16 | `BatchG19Module`              | G19                    | ~215 |
| 17 | `BatchG20Module`              | G20 + G20ClusterA + G21 (small) | ~270 |
| 18 | `BatchG24_26Module`           | G24 + G25 + G26 (small) | ~150 |
| 19 | `BatchG27_28Module`           | G27 + G28              | ~460 |
| 20 | `BatchG29_31Module`           | G29 + G30 + G31        | ~290 |

Notes:

- Names are proposals; final names are fixed in `sdd-design`. The **consolidation boundaries** are
  the load-bearing decision here — they must never merge two groups that have an
  override-order dependency between them (e.g. G1 and G18 must remain in separate modules at their
  original positions).
- All modules live in `engine.effects.registry` (package-private). No new public surface.

---

## 6. Migration strategy

Strict TDD, one module at a time. Test command after every step:

```
cd BE && ./mvnw test -Djacoco.skip=true
```

1. **Prerequisite commits** — extract `D`, builders, and utility helpers (§4). Test green.
2. **Introduce `CardEffectModule`** interface. Test green (no behavior change yet).
3. **Extract one module at a time**:
   - Create the module class implementing `CardEffectModule`.
   - Move the corresponding `registerGN()` body **verbatim** into `register(EffectRegistry)`.
   - In `build()`, replace the `registerGN(registry)` call with the module instance call **at the
     exact same position** in the sequence.
   - Run the suite. Must be green before moving to the next module.
4. **Preserve override order (CRITICAL):** `build()`'s module-application order is load-bearing —
   `G18` (`OverrideG18Module`) intentionally overrides a `G1` registration, and the same applies to
   any later batch that re-registers an earlier card. The module list in `build()` must reproduce
   the current call order one-for-one. Reordering = behavioral regression even with all
   registrations present.
5. **Final cleanup** — once all 33 methods are migrated, `EffectRegistryFactory` shrinks to the
   `build()` method + the ordered module list. Confirm registration count is still **558** and the
   full suite is green.

Equivalence guard: a count assertion (558 registrations across the 5 maps) is the cheap invariant
to check after the final step; the existing 440+ effect tests are the behavioral guard after each
step.

---

## 7. Tradeoffs

### Gains

- **Reviewability & merge-friendliness** — contributors touch one small module file instead of one
  3.6k-line god-class; merge conflicts collapse dramatically.
- **Discoverability** — each module is a named, cohesive unit; "where does card X live" becomes a
  file-name question.
- **Open/Closed** — adding a card group means adding a module + one line in `build()`, not editing a
  monolith.
- **Separation of concerns** — helpers, builders, and registration data become distinct
  collaborators.
- **Zero behavioral risk** when done verbatim with per-step testing.

### Costs / complexity added

- More files (~20 modules + 3 helper classes) instead of one. Navigation shifts from "scroll" to
  "open file" — net positive, but it is more files.
- A new (tiny) abstraction (`CardEffectModule`) to understand.
- The consolidation boundaries are a judgment call; getting them wrong (merging override-dependent
  groups) is the main risk — mitigated by §6 step 4 and per-step testing.
- The historical `GN` naming is preserved in module names, so the modules are not yet semantically
  organized (that is deliberately deferred to Approach B).

---

## 8. Out of scope (explicit)

- **Approach B — mechanic-based reorganization.** Re-bucketing cards by game mechanic (status,
  spread, search, trainer, ability…) instead of by historical group. This is a content-level change
  that breaks verbatim equivalence and must be a separate, independently-verified change. This
  proposal deliberately keeps the historical grouping to guarantee a safe, behavior-preserving
  refactor first.
- Spring-managed module discovery, dependency injection, or annotation-driven registration.
- Any change to `EffectRegistry`, the four strategy interfaces, the `GameEngine` call site, card
  values, or certification baselines.

---

## 9. Verification anchor

- All existing BE tests green after **each** module extraction.
- Final registration count across the 5 `EffectRegistry` maps == **558**.
- `build()` module order matches the current `registerGN()` call order one-for-one.
- Engine has no Spring/JPA/WebSocket imports introduced.
