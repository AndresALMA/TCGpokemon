# Tasks: Abstract Factory / Module Refactor of EffectRegistryFactory

- **Change:** `abstract-factory-effect-modules`
- **Branch:** `feature/backend-refactor-effect-modules`
- **Status:** tasks
- **Artifact store:** hybrid

---

## Dependency graph

```
T0.1 → T0.2 → T0.3 → T1.1 → T1.2 → T2.01..T2.20 (sequential) → T3.1 → T3.2 → T4.1 → T4.2
```

All Phase 2 module tasks are strictly sequential (one per step, test-gate before next).

---

## Phase 0 — Branch + shared collaborator extraction

> Prerequisite block. ALL tasks here MUST pass before Phase 1 starts.
> Test gate: `cd BE && ./mvnw test -Djacoco.skip=true`

### T0.1 — Create branch
- **Spec:** RNF-02 (continuous green)
- **Parallel:** no — first task
- **Action:**
  - `git checkout develop && git pull`
  - `git checkout -b feature/backend-refactor-effect-modules`
- **Commit:** `chore(engine): open branch for effect-module refactor`
- **Gate:** branch exists, working tree clean

### T0.2 — Extract `DamageConstants` (from inner class `D`)
- **Spec:** RF-02, RNF-03
- **Parallel:** no (depends T0.1)
- **Action:**
  - Create `DamageConstants.java` in `engine.effects.registry` — package-private final class, private constructor, same fields `TEN`…`SIXTY` (and any others in `D`).
  - In `EffectRegistryFactory`: replace inner `D` with `import static …DamageConstants.*`.
  - Grep for residual `D.` qualifier in all method bodies; if found, drop the qualifier (now resolved via static import).
  - Run test suite — must be green.
- **Commit:** `refactor(engine): extract DamageConstants from inner class D`
- **Gate:** suite green; `D` inner class gone from Factory; `DamageConstants.java` exists package-private.

### T0.3 — Extract `EffectBuilders`
- **Spec:** RF-02, RNF-03
- **Parallel:** no (depends T0.2)
- **Action:**
  - Create `EffectBuilders.java` — package-private final class, private constructor, static methods: `rider`, `cost`, `costAndRider`, `modifier`, `both`.
  - Move method bodies verbatim from `EffectRegistryFactory`.
  - Add `import static …EffectBuilders.*` to Factory; remove the moved methods.
  - Grep for `EffectRegistryFactory.rider(` / `.cost(` etc. in bodies — should be zero after step.
  - Run test suite — must be green.
- **Commit:** `refactor(engine): extract EffectBuilders from EffectRegistryFactory`
- **Gate:** suite green; builder statics gone from Factory.

### T0.4 — Extract `EffectHelpers`
- **Spec:** RF-02, RNF-03
- **Parallel:** no (depends T0.3)
- **Action:**
  - Create `EffectHelpers.java` — package-private final class, private constructor, static methods: `shufflePlayerDeck`, `isBasicEnergy`, `findPlayerOf`, `isPokemonNameInPlay`, plus any other private static utilities shared across groups (grep `private static` on Factory to enumerate them).
  - Move bodies verbatim; add `import static …EffectHelpers.*` to Factory.
  - Run test suite — must be green.
- **Commit:** `refactor(engine): extract EffectHelpers from EffectRegistryFactory`
- **Gate:** suite green; helper statics gone from Factory; Factory now contains only `registerGN()` methods + `build()`.

---

## Phase 1 — Introduce abstractions + smoke test

### T1.1 — Add `CardEffectModule` interface
- **Spec:** RF-01, RNF-03
- **Parallel:** no (depends T0.4)
- **Action:**
  - Create `CardEffectModule.java` — package-private interface, single method `void register(EffectRegistry registry)`. Zero annotations, zero Spring imports.
  - Run test suite — must be green (no behavior change).
- **Commit:** `refactor(engine): add CardEffectModule package-private interface`
- **Gate:** suite green; interface compiles; not visible outside package.

### T1.2 — Add `EffectRegistrationCountTest` smoke test
- **Spec:** RF-05, RNF-02
- **Parallel:** no (depends T1.1)
- **Action:**
  - Run `EffectRegistryFactory.build()` in the test and sum all five map sizes. Record the live count as `EXPECTED_TOTAL` (do NOT hardcode 558 — use the actual value returned today).
  - Write `EffectRegistrationCountTest` in BE test source under `engine.effects.registry`, asserting `total == EXPECTED_TOTAL`.
  - Run test suite — must be green.
- **Commit:** `test(engine): add registration-count smoke test (baseline captured)`
- **Gate:** smoke test passes with the live baseline count; baseline value is noted in a comment in the test.

---

## Phase 2 — Extract 20 modules (strictly sequential, one commit each)

> For EVERY task T2.xx below, apply this micro-cycle:
> 1. Create the module class (package-private, `implements CardEffectModule`).
> 2. Add `import static …DamageConstants.*; import static …EffectBuilders.*; import static …EffectHelpers.*;` at the top.
> 3. Copy the corresponding `registerGN()` body(ies) **verbatim** into `register(EffectRegistry registry)` — rename the registry parameter to match the original token (`r` or `registry`) to keep bodies byte-identical.
> 4. In `build()`, replace the `registerGN(r)` call(s) with `new XxxModule().register(r)` at EXACTLY the same position(s). For consolidated modules, place the single call at the position of the FIRST replaced call.
> 5. Delete the now-dead `registerGN` method(s).
> 6. `cd BE && ./mvnw test -Djacoco.skip=true` — MUST be green before proceeding.
> 7. Commit.

### T2.01 — Extract `StatusHealCoinModule` (G1)
- **Spec:** RF-03, RF-04
- **Depends:** T1.2
- **Commit:** `refactor(engine): extract StatusHealCoinModule`

### T2.02 — Extract `CoreAttacksModule` (G2 + G3 + G4)
- **Spec:** RF-03, RF-04
- **Depends:** T2.01
- **Note:** concatenate G2, G3, G4 bodies in build() call order.
- **Commit:** `refactor(engine): extract CoreAttacksModule`

### T2.03 — Extract `EnergyManipulationModule` (G5 + G6)
- **Spec:** RF-03, RF-04
- **Depends:** T2.02
- **Commit:** `refactor(engine): extract EnergyManipulationModule`

### T2.04 — Extract `SelectionResolveModule` (G7 + G8)
- **Spec:** RF-03, RF-04
- **Depends:** T2.03
- **Commit:** `refactor(engine): extract SelectionResolveModule`

### T2.05 — Extract `BenchSpreadModule` (G9 + G12)
- **Spec:** RF-03, RF-04
- **Depends:** T2.04
- **Note:** verify build() call order — G9 then G12 (not numeric order if they differ from call order).
- **Commit:** `refactor(engine): extract BenchSpreadModule`

### T2.06 — Extract `DeckSearchModule` (G10 + G11) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.05
- **Commit:** `refactor(engine): extract DeckSearchModule`

### T2.07 — Extract `ConditionalDamageModule` (G13) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.06
- **Commit:** `refactor(engine): extract ConditionalDamageModule`

### T2.08 — Extract `TrainerSupportModule` (G15) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.07
- **Commit:** `refactor(engine): extract TrainerSupportModule`

### T2.09 — Extract `AbilityPassiveModule` (G16) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.08
- **Commit:** `refactor(engine): extract AbilityPassiveModule`

### T2.10 — Extract `BatchG17Module` (G17) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.09
- **Commit:** `refactor(engine): extract BatchG17Module`

### T2.11 — Extract `BatchG14Module` (G14) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.10
- **Note:** G14 placed at its actual position in build() (before G15/G16/G17 as it appears in current code).
- **Commit:** `refactor(engine): extract BatchG14Module`

### T2.12 — Extract `BatchQ20Module` (Q20) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.11
- **Commit:** `refactor(engine): extract BatchQ20Module`

### T2.13 — Extract `BatchR11Module` (R11) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.12
- **Commit:** `refactor(engine): extract BatchR11Module`

### T2.14 — Extract `BatchS6Module` (S6) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.13
- **Commit:** `refactor(engine): extract BatchS6Module`

### T2.15 — Extract `OverrideG18Module` (G18) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.14
- **Commit:** `refactor(engine): extract OverrideG18Module (load-bearing override after G1)`

### T2.16 — Extract `BatchG19Module` (G19) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.15
- **Commit:** `refactor(engine): extract BatchG19Module`

### T2.17 — Extract `BatchG20Module` (G20 + G20ClusterA + G21) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.16
- **Commit:** `refactor(engine): extract BatchG20Module`

### T2.18 — Extract `BatchG24_26Module` (G24 + G25 + G26) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.17
- **Commit:** `refactor(engine): extract BatchG24_26Module`

### T2.19 — Extract `BatchG27_28Module` (G27 + G28) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.18
- **Commit:** `refactor(engine): extract BatchG27_28Module`

### T2.20 — Extract `BatchG29_31Module` (G29 + G30 + G31) ✅
- **Spec:** RF-03, RF-04
- **Depends:** T2.19
- **Commit:** `refactor(engine): extract BatchG29_31Module`

---

## Phase 3 — Final Factory cleanup

### T3.1 — Replace sequential calls with `MODULES` list + `forEach`
- **Spec:** RF-04, ADR-5
- **Depends:** T2.20
- **Action:**
  - Replace the 20 individual `new XxxModule().register(r)` calls in `build()` with a `private static final List<CardEffectModule> MODULES = List.of(...)` + `MODULES.forEach(m -> m.register(registry))`.
  - Order in `List.of(...)` MUST match the current sequential order exactly (verify by diff against the replaced calls).
  - `EffectRegistryFactory` must contain zero `registerGN` methods at this point.
  - Run test suite — must be green.
- **Commit:** `refactor(engine): replace sequential module calls with MODULES list in EffectRegistryFactory`
- **Gate:** suite green; Factory body = `build()` + `MODULES` only.

### T3.2 — Spring/JPA import guard
- **Spec:** RNF-01, RNF-03
- **Depends:** T3.1
- **Action:**
  - Grep `engine/effects/registry/**/*.java` for `org.springframework`, `javax.persistence`, `jakarta.persistence`, WebSocket imports — must return zero hits.
  - Grep for any `public` class/interface/method introduced by this change — must return zero (only `EffectRegistryFactory` and `EffectRegistry` were already public).
  - No code change if clean; if a violation is found, fix and re-test.
- **Commit:** (only if fixes were needed) `fix(engine): remove Spring/public visibility leak in registry package`
- **Gate:** zero Spring/JPA imports, zero new public surface.

---

## Phase 4 — Final verification

### T4.1 — Full suite + registration count assertion
- **Spec:** RF-05, RNF-02
- **Depends:** T3.2
- **Action:**
  - Run `cd BE && ./mvnw test -Djacoco.skip=true`.
  - `EffectRegistrationCountTest` must pass with the same baseline captured in T1.2.
  - All 440+ existing BE tests must pass.
- **Gate:** exit code 0, zero failures, count test green.

### T4.2 — Open PR to develop
- **Spec:** all RFs / RNFs (delivery)
- **Depends:** T4.1
- **Action:**
  - Push branch `feature/backend-refactor-effect-modules`.
  - Open PR to `develop` with description referencing the change name and the SDD spec.
  - PR title: `refactor(engine): decompose EffectRegistryFactory into CardEffectModule implementations`
- **Gate:** PR open, CI green on PR branch.

---

## Summary table

| Task | Phase | Depends on | Parallel? | Spec refs |
|------|-------|-----------|-----------|-----------|
| T0.1 | 0 | — | first | RNF-02 |
| T0.2 | 0 | T0.1 | no | RF-02, RNF-03 |
| T0.3 | 0 | T0.2 | no | RF-02, RNF-03 |
| T0.4 | 0 | T0.3 | no | RF-02, RNF-03 |
| T1.1 | 1 | T0.4 | no | RF-01, RNF-03 |
| T1.2 | 1 | T1.1 | no | RF-05, RNF-02 |
| T2.01–T2.20 | 2 | previous T2 | strictly sequential | RF-03, RF-04 |
| T3.1 | 3 | T2.20 | no | RF-04 |
| T3.2 | 3 | T3.1 | no | RNF-01, RNF-03 |
| T4.1 | 4 | T3.2 | no | RF-05, RNF-02 |
| T4.2 | 4 | T4.1 | no | delivery |

**Total: 26 tasks** — 4 (Phase 0) + 2 (Phase 1) + 20 (Phase 2) + 2 (Phase 3) + 2 (Phase 4). All sequential by design (each step is a test-gated commit).

---

## Review workload forecast

| Metric | Value |
|--------|-------|
| Estimated files changed | ~25 new files + 1 modified (`EffectRegistryFactory`) |
| Estimated new lines | ~3 500 (moved, not net-new logic) |
| Commits | ~26 fine-grained commits |
| Chained PRs recommended | No (single branch, single PR — purely mechanical move) |
| 400-line budget risk | Low (no logic change, reviewer cost is diff-scan, not reasoning) |
| Decision needed before apply | No |
