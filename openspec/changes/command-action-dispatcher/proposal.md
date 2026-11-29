# Proposal: Apply GoF Command Pattern to ActionDispatcher

**Change:** `command-action-dispatcher`
**Project:** tpi-pokemon-2w1-04
**Status:** Proposed
**Date:** 2026-06-24

---

## 1. Intent

### Problem

`ActionDispatcher` has become a 1,550-line God Class that violates Single Responsibility and Open/Closed:

- The `dispatch()` method is an **11-branch `if`/`instanceof` chain** (lines 85–124). Every new action type forces a modification to this central method.
- `handleResolveSelection()` is a **446-line `switch` with 16 cases** (lines 193–639) — a second, nested dispatch engine living inside the first.
- All 11 action handlers, plus 16 selection-resolution branches, plus shared setup helpers, coexist in one file with **9 injected collaborators**.

The result: high cognitive load, fragile change surface, near-impossible isolated unit testing of a single action, and `instanceof` chains that the compiler cannot exhaustively check.

### Why now

The codebase is at a stable checkpoint (C8 delivered, 440 engine tests green, JaCoCo ≥ 80%). This is the safest possible moment to refactor a hot-path class: we have a comprehensive regression net and no in-flight feature work competing for the same file. Delaying means every future action/effect added makes the chain longer and the eventual refactor riskier.

### Success looks like

- `dispatch()` resolves an action to its handler via an **O(1) map lookup**, with zero `instanceof` branches.
- Adding a new `PlayerAction` requires **creating one class + one map registration** — no edit to a central switch.
- `ResolveSelection` is handled by a dedicated, independently testable `SelectionResolver`.
- All **440 existing tests pass unchanged** (behavior-preserving refactor). Public test-facing entry points remain callable.

---

## 2. Scope

### In scope

- Replace the `dispatch()` `if`/`instanceof` chain with a **Command Map** (`Map<Class<? extends PlayerAction>, ActionCommand>`).
- Extract each of the 11 action handlers into its own **`ActionCommand` implementation**.
- Extract `handleResolveSelection()` into a dedicated **`SelectionResolver`** class (the 16-case switch becomes its own concern, optionally its own sub-map in a follow-up).
- Introduce an **`ActionContext`** record to bundle the 9 collaborators so individual commands don't each take 9 constructor params.
- Promote the nested **`DiscardAbilityMarker`** interface to a top-level type.
- Preserve the public, test-called surface: `triggerBenchOverLimitDiscard`, setup-flow shared helpers.

### NOT in scope (behavior must not change)

- **No game-rule changes.** Damage math, status effects, victory conditions, turn structure — all identical. This is a pure structural refactor.
- **No change to `PlayerAction` records** or their fields.
- **No change to `GameState` mutation semantics** — handlers still receive and return `GameState`, mutated in place.
- **No change to the WS / BE mapper / FE contract** — same actions in, same state out.
- **No new persistence, no new migrations.**

---

## 3. Approach

Follow the **existing precedent** already in this codebase: `EffectRegistry` uses a `HashMap`-based registry. We extend the same idiom to action dispatch — consistency over novelty.

### 3a. Command Map for `dispatch()`

```
interface ActionCommand {
    GameState execute(PlayerAction action, GameState state, ActionContext ctx);
}
```

`dispatch()` becomes:

```
ActionCommand command = commandMap.get(action.getClass());
if (command == null) throw new UnsupportedActionException(action);
return command.execute(action, state, ctx);
```

The map is populated once at construction (or via Spring wiring), keyed by concrete `PlayerAction` class.

### 3b. SelectionResolver for `ResolveSelection`

`ResolveSelectionAction` maps to a `ResolveSelectionCommand` that delegates to a dedicated `SelectionResolver`. The 446-line switch moves wholesale into `SelectionResolver` first (lift-and-shift, behavior-identical), and can later be decomposed into per-selection-kind handlers in a follow-up change if desired.

### 3c. ActionContext to tame constructor fan-out

Bundling the 9 collaborators (TurnManager, RuleValidator, EffectRegistry, GameEventPublisher, AttackPipeline, DamageCalculator, StatusEffectManager, CoinFlipper, EnergyCostMatcher, KnockoutResolver) into one immutable `ActionContext` record lets each command declare only what it needs through one parameter, instead of replicating a 9-arg constructor 11 times. `AttackCommand` (the heaviest, needing all deps) is the primary justification.

---

## 4. New structure

New types to create:

| Type | Kind | Responsibility |
|------|------|----------------|
| `ActionCommand` | interface | Single `execute(action, state, ctx)` contract |
| `ActionContext` | record | Immutable bundle of the 10 engine collaborators |
| `DrawCommand` | class | Handles `DrawAction` |
| `PlayBasicCommand` | class | Handles `PlayBasicAction` |
| `EvolveCommand` | class | Handles `EvolveAction` |
| `AttachEnergyCommand` | class | Handles `AttachEnergyAction` |
| `RetreatCommand` | class | Handles `RetreatAction` |
| `PlayTrainerCommand` | class | Handles `PlayTrainerAction` |
| `UseAbilityCommand` | class | Handles `UseAbilityAction` |
| `UseStadiumCommand` | class | Handles `UseStadiumAction` |
| `AttackCommand` | class | Handles `AttackAction` (heaviest, full ctx) |
| `ResolveSelectionCommand` | class | Delegates to `SelectionResolver` |
| `EndTurnCommand` | class | Handles `EndTurnAction` |
| `SelectionResolver` | class | Owns the 16-case selection-resolution logic |
| `DiscardAbilityMarker` | interface | Promoted from nested to top-level |

`ActionDispatcher` itself shrinks to: build the command map, expose `dispatch()`, keep the preserved public helpers (`triggerBenchOverLimitDiscard`, setup helpers) until a later change relocates them.

---

## 5. Migration path (incremental, 440 tests stay green)

Behavior-preserving, one slice at a time. Each step keeps the suite green before the next.

1. **Scaffold without rewiring** — introduce `ActionCommand`, `ActionContext`, promote `DiscardAbilityMarker`. No dispatch change yet. Tests unaffected.
2. **Strangler on dispatch** — build `commandMap`; have `dispatch()` consult the map and fall through to the old `instanceof` chain for any unmigrated action. Migrate commands one by one, deleting each `instanceof` branch as its command lands. Suite stays green throughout.
3. **Extract SelectionResolver** — lift `handleResolveSelection()` into `SelectionResolver` verbatim; `ResolveSelectionCommand` delegates. No logic edits.
4. **Remove the fallback** — once all 11 are migrated, delete the residual `instanceof` chain.
5. **Tidy** — `AttackCommand` adopts full `ActionContext`; verify `triggerBenchOverLimitDiscard` and setup helpers remain callable by tests.

Run the full engine suite after every step. Strict TDD mode applies: no behavior change should produce a single test diff — any red is a regression to fix, not a test to rewrite.

---

## 6. Tradeoffs

### We gain

- **Open/Closed:** new action = new class + one registration; no central edit.
- **Single Responsibility:** one file per action, each independently unit-testable.
- **Compiler clarity:** map lookup replaces brittle `instanceof` chains.
- **Consistency:** mirrors the established `EffectRegistry` registry idiom.
- **Smaller blast radius** for future engine work.

### We add

- **More files** (~13 new types) and one layer of indirection (map → command).
- **`ActionContext` coupling:** all commands receive the full bundle even if they use a subset (acceptable; the alternative is per-command constructor noise).
- **Navigation cost:** logic is spread across files instead of one scrollable class (mitigated by clear naming + the map as an index).

Net: the indirection cost is paid once; the extensibility and testability benefits compound with every future action.

---

## 7. Out of scope (separate future changes)

The other GoF improvements identified for the engine are **independent changes** and must not be bundled here:

- **State pattern** for turn/phase lifecycle.
- **Abstract Factory** for card/deck construction.
- (and the remaining 2 identified GoF refactors)

Keeping each pattern in its own change preserves a small, reviewable diff and an isolated regression surface.

---

## Next phases

- `sdd-spec` and `sdd-design` can run in parallel from this proposal.
