# Technical Design: Abstract Factory / Module pattern for EffectRegistryFactory

- **Change name:** `abstract-factory-effect-modules`
- **Phase:** sdd-design
- **Depends on:** `proposal.md`
- **Artifact store:** hybrid (engram + openspec)

---

## 1. Architecture approach

**Pattern:** lightweight *Builder-of-Modules* (a degenerate Abstract Factory). `EffectRegistryFactory.build()`
becomes the **director** that instantiates an ordered list of `CardEffectModule` implementations and applies
each one to a single shared `EffectRegistry`. Each module is a self-contained registration unit — the same
side-effect contract as today's `registerGN(EffectRegistry)` methods, just promoted to its own class.

**Why not Spring component-scan:** explicitly rejected (proposal §2 out-of-scope). The engine MUST stay
Spring-free (`CLAUDE.md` — "Engine is isolated"). Auto-discovery also loses the *deterministic, load-bearing
order* that G18-over-G1 overriding depends on. Plain `new` in an ordered `List` is both Spring-free and
order-explicit.

**Layering / boundaries — all inside `engine.effects.registry`, package-private:**

```
engine.effects.registry/
├── EffectRegistry.java            (unchanged POJO — 5 HashMaps)
├── EffectRegistryFactory.java     (public; shrinks to build() + module list)
├── CardEffectModule.java          (NEW, package-private interface)
├── DamageConstants.java           (NEW, was inner class D)
├── EffectBuilders.java            (NEW, was rider/cost/costAndRider/modifier/both)
├── EffectHelpers.java             (NEW, was shufflePlayerDeck/isBasicEnergy/findPlayerOf/isPokemonNameInPlay)
└── <20 module classes>.java       (NEW, package-private CardEffectModule impls)
```

No sub-package. **This is load-bearing**: helpers and builders are package-private statics, so modules in the
same package call them with no visibility widening and no new public surface (constraint honored).

---

## 2. Design decisions (ADR-style)

### ADR-1 — Interface location & shape

**Decision:** `CardEffectModule` is a package-private interface in `engine.effects.registry`, one method
`void register(EffectRegistry registry)`. Exactly as proposal §3.

**Rationale:** package-private preserves access to package-private helpers; identical semantics to the existing
`registerGN(r)` methods means each migration is a pure cut-paste of a method body into `register(...)`.

**Rejected:** public interface (widens API surface for zero benefit, invites external misuse);
`@FunctionalInterface` with lambdas in a list (loses the one-file-per-module reviewability that is the entire
point of the change).

### ADR-2 — Shared utilities: dedicated classes, not statics-on-Factory

**Decision (chosen Option b):** three new package-private final classes with private constructors:
- `EffectBuilders` — static `rider`, `cost`, `costAndRider`, `modifier`, `both` (returning `AttackEffect`).
- `EffectHelpers` — static `shufflePlayerDeck`, `isBasicEnergy`, `findPlayerOf`, `isPokemonNameInPlay`, plus
  any other private static utility surfaced during extraction.

**Rationale for moving them OUT of the Factory (vs Option a — leave as statics on `EffectRegistryFactory`):**
the proposal's success criterion is that `EffectRegistryFactory` shrinks to `build()` + the module list. If the
helpers stay on the Factory, the Factory remains a multi-concern god-class (helpers + builders + director) and
the "separation of concerns" gain (proposal §7) is not realized. Modules calling
`EffectRegistryFactory.rider(...)` would also create a circular conceptual dependency (modules → factory →
modules). Dedicated collaborators give a clean one-way dependency: modules → builders/helpers/constants.

**Call-site change:** today these are called unqualified inside the class. After extraction, callers use
`EffectBuilders.rider(...)`, `EffectHelpers.shufflePlayerDeck(...)`, etc. Use a **`static import`** in each
module (`import static ...EffectBuilders.*; import static ...EffectHelpers.*; import static ...DamageConstants.*;`)
so the *body text stays byte-for-byte identical* to the original `registerGN` body — this keeps the verbatim
guarantee literal and makes diffs trivial to review.

**Tradeoff accepted:** three extra files. Net positive per proposal §7.

### ADR-3 — `D` constants → `DamageConstants` top-level class

**Decision:** promote the inner `static final class D` to a package-private top-level `DamageConstants` (same
fields `TEN`…`SIXTY`, same Javadoc).

**Rationale:** an inner class on the Factory can't be referenced cleanly from sibling module files without the
`EffectRegistryFactory.D.*` qualifier, which breaks the verbatim body. A top-level class with `static import
DamageConstants.*` keeps every `TEN`/`TWENTY`/… token unchanged in module bodies.

**Naming note:** chose `DamageConstants` over the proposal's alternative `EffectConstants` because every field
is a damage/counter value; the name documents intent. (The original symbol `D` is dropped — but via `static
import` the *bodies* still read `TEN`, `D.` was never used as a qualifier inside bodies. **Verify during apply:**
if any body references `D.TEN`, replace the import strategy with a class alias or sd the `D.` prefix in that
step.)

### ADR-4 — Module list & consolidation boundaries (the load-bearing decision)

**Decision:** 20 modules, names finalized below. Build order **identical** to current `build()` (proposal §5
table is accepted verbatim with names fixed). Consolidation only merges adjacent, override-independent groups.

| # | Module (final name)            | Source group(s)                  | Approx. lines |
|---|--------------------------------|----------------------------------|---------------|
| 1  | `StatusHealCoinModule`        | G1                               | ~180 |
| 2  | `CoreAttacksModule`           | G2 + G3 + G4                     | ~70  |
| 3  | `EnergyManipulationModule`    | G5 + G6                          | ~65  |
| 4  | `SelectionResolveModule`      | G7 + G8                          | ~60  |
| 5  | `BenchSpreadModule`           | G9 + G12                         | ~130 |
| 6  | `DeckSearchModule`            | G10 + G11                       | ~120 |
| 7  | `ConditionalDamageModule`     | G13                              | ~120 |
| 8  | `TrainerSupportModule`        | G15                              | ~190 |
| 9  | `AbilityPassiveModule`        | G16                              | ~105 |
| 10 | `BatchG17Module`              | G17                              | ~205 |
| 11 | `BatchG14Module`              | G14                              | ~75  |
| 12 | `BatchQ20Module`              | Q20                              | ~210 |
| 13 | `BatchR11Module`              | R11                              | ~180 |
| 14 | `BatchS6Module`               | S6                               | ~135 |
| 15 | `OverrideG18Module`           | G18 (load-bearing override)     | ~100 |
| 16 | `BatchG19Module`              | G19                              | ~215 |
| 17 | `BatchG20Module`              | G20 + G20ClusterA + G21         | ~270 |
| 18 | `BatchG24_26Module`           | G24 + G25 + G26                 | ~150 |
| 19 | `BatchG27_28Module`           | G27 + G28                       | ~460 |
| 20 | `BatchG29_31Module`           | G29 + G30 + G31                 | ~290 |

**CRITICAL ordering invariants (must hold in `build()`'s list):**
- Module 1 (`StatusHealCoinModule` / G1) runs **before** module 15 (`OverrideG18Module` / G18). G18 overrides a
  G1 registration; reordering = silent behavioral regression.
- Modules 10–14 reproduce the exact current sequence `G17, Q20, R11, S6` then `G18` — note **G14 is registered
  AFTER G17** in the current `build()` (line 76 vs 79). Module 11 (`BatchG14Module`) MUST keep G14 at its
  original position (after G17), NOT at numeric "G14" position. This is the single most error-prone spot.
- Within a consolidated module, sub-group bodies are concatenated **in their current `build()` call order**
  (e.g. module 6 = G10 then G11 — line 71 then 73; module 17 = G20, G20ClusterA, G21 — lines 85–87).

**Rejected:** Approach B (mechanic-based re-bucketing) — content change, breaks verbatim equivalence, deferred
to its own change (proposal §8).

### ADR-5 — `EffectRegistryFactory` post-refactor shape

**Decision:** the Factory keeps its public `build()` signature and its `final` + private-constructor utility
shape. After migration its entire body is:

```java
public final class EffectRegistryFactory {
    private EffectRegistryFactory() {}

    private static final List<CardEffectModule> MODULES = List.of(
        new StatusHealCoinModule(),
        new CoreAttacksModule(),
        // ... 20 entries in EXACT current call order ...
        new BatchG29_31Module()
    );

    public static EffectRegistry build() {
        EffectRegistry registry = new EffectRegistry();
        MODULES.forEach(m -> m.register(registry));
        return registry;
    }
}
```

All `registerGN` methods, the `D` inner class, builders and helpers are gone from this file. The
`GameEngine` call site (`EffectRegistryFactory.build()`) is unchanged (constraint honored).

---

## 3. Data flow & integration points

```
GameEngine ──build()──▶ EffectRegistryFactory
                              │  new EffectRegistry()
                              ▼
                        for each CardEffectModule in MODULES (ordered):
                              module.register(registry)
                                    │ calls EffectBuilders.* / EffectHelpers.* / DamageConstants.*
                                    ▼ mutates registry's 5 HashMaps
                        return registry ──▶ GameEngine
```

- **Single integration point:** `GameEngine` → `EffectRegistryFactory.build()`. Untouched.
- **Internal dependencies:** modules → `EffectBuilders`, `EffectHelpers`, `DamageConstants`, `EffectRegistry`,
  and the existing `Primitives`/`TrainerPrimitives`/strategy interfaces (all unchanged).
- **No new imports of Spring/JPA/WebSocket** anywhere (constraint honored; verify in §6).

---

## 4. Migration sequence (strict TDD — test after EVERY step)

Test command after each step: `cd BE && ./mvnw test -Djacoco.skip=true`

**Phase 0 — prerequisite helper extraction (highest risk, isolated commits):**
1. Extract `DamageConstants` (from inner `D`). Replace `D.` qualifiers in bodies if any exist; add `static
   import DamageConstants.*` to the Factory. Test green.
2. Extract `EffectBuilders` (`rider`, `cost`, `costAndRider`, `modifier`, `both`). Factory uses `static import
   EffectBuilders.*`. Test green.
3. Extract `EffectHelpers` (`shufflePlayerDeck`, `isBasicEnergy`, `findPlayerOf`, `isPokemonNameInPlay` + any
   other private static utility the groups call). Factory uses `static import EffectHelpers.*`. Test green.

   *Acceptance:* Factory still holds all 33 `registerGN` methods, compiles, delegates to the 3 collaborators,
   full suite green. **No module moves until this passes.**

**Phase 1 — introduce abstraction:**
4. Add `CardEffectModule` interface. Test green (no behavior change).
5. Add the registration-count smoke test (§5). Record the baseline count it asserts (proposal says 558 —
   **the apply step must read the actual current count and assert exactly that**, not a hardcoded 558 if the
   live number differs).

**Phase 2 — extract one module at a time (20 iterations):**
For each module in `build()` order:
6a. Create the module class implementing `CardEffectModule` with the static imports.
6b. Move the corresponding `registerGN()` body(ies) **verbatim** into `register(EffectRegistry registry)`
    (rename the parameter to match the original `r`/`registry` token used in that body to keep bytes identical;
    if the original param was `r`, name it `r`).
6c. In `build()`, replace the `registerGN(registry)` call(s) with `new XxxModule().register(registry)` **at the
    exact same position(s)**. For consolidated modules, the single module call replaces the contiguous group
    calls at the position of the FIRST of those calls.
6d. Delete the now-dead `registerGN` method(s).
6e. Run the suite. **Must be green before the next module.** Commit per module.

**Phase 3 — final cleanup:**
7. Replace the residual sequential calls with the `MODULES` `List.of(...)` + `forEach` (ADR-5).
8. Confirm count smoke test green and full suite green.

---

## 5. Registration-count smoke test (safety net)

Add `EffectRegistrationCountTest` (BE test source, `engine.effects.registry` package so it can read package
internals if needed — though it only needs the public `build()`):

```java
@Test
void buildRegistersExpectedTotalAcrossAllMaps() {
    EffectRegistry r = EffectRegistryFactory.build();
    int total = r.attackCount() + r.trainerCount() + r.abilityCount()
              + r.passiveCount() + /* 5th map */ r.<fifthMap>Count();
    assertThat(total).isEqualTo(EXPECTED_TOTAL);
}
```

**Apply-step responsibility:** `EffectRegistry` may not expose count accessors today. Two options, decided at
apply time by reading `EffectRegistry`:
- (a) If the 5 maps are package-accessible/exposed, sum their `.size()` directly.
- (b) If not, add package-private `int totalRegistrations()` (or per-map size getters) to `EffectRegistry` —
  this is a *test-support read accessor*, not a behavioral change, and stays within the "EffectRegistry stays a
  pure POJO" spirit (no logic, just sizes). Prefer (a) if possible to honor "no change to EffectRegistry".

**`EXPECTED_TOTAL`:** captured from the FIRST run of this test against the *pre-refactor* `build()` (Phase 1
step 5). That captured number — not the documented 558 — is the invariant guarded through all 20 extractions.
If the live number is 558, perfect; if it differs, the doc was stale and the test uses the real number.

---

## 6. Verification anchors

- Full BE suite (`./mvnw test -Djacoco.skip=true`) green after **every** step.
- `EffectRegistrationCountTest` green from Phase 1 onward (count invariant across all 20 extractions).
- `build()` module order matches the pre-refactor `registerGN` call order one-for-one (manual diff of the
  `MODULES` list against the original `build()` body — special attention: G14 after G17).
- No Spring/JPA/WebSocket import introduced in `engine.effects.registry` (grep guard).
- `EffectRegistryFactory` final state = `build()` + `MODULES` list only; zero `registerGN` methods remain.

---

## 7. Risks & assumptions

- **R1 (highest):** consolidation reorders an override-dependent pair. Mitigated by ADR-4 invariants + per-step
  testing + manual order diff. The G14-after-G17 quirk is the sharpest edge.
- **R2:** a `registerGN` body references a helper via a qualifier (`D.TEN`, `EffectRegistryFactory.rider`) that
  breaks the verbatim-via-static-import assumption. Mitigated: apply step greps for such qualifiers before
  extraction; if found, normalize that one token in the same commit and re-test.
- **R3:** `EffectRegistry` has no count accessors → need option (b) in §5. Assumption: a size-only read
  accessor is acceptable test support; confirm none of the 5 maps' sizes change semantics.
- **A1:** the 33 `registerGN` methods are self-contained (no cross-method shared mutable state beyond the passed
  registry). Verify during extraction; if a method reads a static field on the Factory, that field must move to
  a collaborator first.
- **A2:** documented count 558 may be stale; the test captures the live baseline rather than trusting the doc.
