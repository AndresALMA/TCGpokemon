# Delta Spec: command-action-dispatcher

**Change:** `command-action-dispatcher`
**Project:** tpi-pokemon-2w1-04
**Date:** 2026-06-24

---

## ADDED Requirements

### Requirement: RF-01 — ActionCommand Interface

The engine MUST expose an `ActionCommand` interface with a single method
`execute(PlayerAction action, GameState state, ActionContext ctx): GameState`.
Every action handler MUST implement this interface and have no other public methods.

#### Scenario: Command executes and returns mutated state

- GIVEN a valid `ActionCommand` implementation registered in the command map
- WHEN `execute(action, state, ctx)` is called with a matching action type
- THEN the returned `GameState` reflects the mutation produced by that handler
- AND the method does not throw

---

### Requirement: RF-02 — Command Map Dispatch

`ActionDispatcher.dispatch()` MUST resolve action handlers via an O(1) `Map<Class<? extends PlayerAction>, ActionCommand>` lookup.
The method MUST NOT contain any `instanceof` branch for action type resolution after migration is complete.

#### Scenario: Known action type routes to its command

- GIVEN the command map is fully populated (all 11 entries)
- WHEN `dispatch(action, state, pub)` is called with any of the 11 action types
- THEN the corresponding `ActionCommand.execute()` is invoked exactly once
- AND no `instanceof` check is evaluated

#### Scenario: Unknown action type throws InvalidTurnException

- GIVEN a `PlayerAction` subtype not registered in the command map
- WHEN `dispatch(action, state, pub)` is called
- THEN an `InvalidTurnException` is thrown
- AND the message contains the simple class name of the unrecognized action

---

### Requirement: RF-03 — 11 ActionCommand Implementations

The engine MUST contain exactly the following `ActionCommand` classes, each handling one action type:
`DrawCommand`, `PlayBasicCommand`, `EvolveCommand`, `AttachEnergyCommand`, `RetreatCommand`,
`PlayTrainerCommand`, `UseAbilityCommand`, `UseStadiumCommand`, `AttackCommand`,
`ResolveSelectionCommand`, `EndTurnCommand`.

Each class MUST encapsulate only the handler logic previously inlined in `ActionDispatcher` for that action type.

#### Scenario: Each command isolates one action

- GIVEN any single `ActionCommand` class
- WHEN it is instantiated with an `ActionContext`
- THEN it can be tested without instantiating the other 10 command classes

---

### Requirement: RF-04 — SelectionResolver Extraction

The 16-case `handleResolveSelection()` logic MUST be extracted into a dedicated `SelectionResolver` class.
`ResolveSelectionCommand` MUST delegate unconditionally to `SelectionResolver`.
`SelectionResolver` MUST be independently instantiable and testable.

#### Scenario: ResolveSelection action delegates to SelectionResolver

- GIVEN a `ResolveSelectionAction` is dispatched
- WHEN `ResolveSelectionCommand.execute()` runs
- THEN `SelectionResolver` handles the call
- AND the mutated `GameState` returned equals what the original `handleResolveSelection()` would have returned for the same input

#### Scenario: All 16 selection kinds are handled

- GIVEN a `ResolveSelectionAction` for any of the 16 `PendingDecisionType` values
- WHEN `SelectionResolver` processes it
- THEN it resolves without throwing an `UnsupportedOperationException` or falling through to a default no-op

---

### Requirement: RF-05 — ActionContext Record

The engine MUST provide an immutable `ActionContext` record that bundles all 10 engine collaborators:
`RuleValidator`, `EnergyCostMatcher`, `StatusEffectManager`, `TurnManager`, `AttackPipeline`,
`DamageCalculator`, `CoinFlipper`, `KnockoutResolver`, `EffectRegistry`, `GameEventPublisher`.

Each `ActionCommand` MUST receive collaborators exclusively via `ActionContext` (no individual constructor params for collaborators).

#### Scenario: ActionContext is constructed once and shared

- GIVEN `ActionDispatcher` is constructed with 9 collaborators + a `GameEventPublisher`
- WHEN `dispatch()` is called
- THEN a single `ActionContext` instance is reused across all command invocations
- AND no collaborator is accessed outside of `ActionContext`

---

### Requirement: RF-06 — DiscardAbilityMarker Promotion

`DiscardAbilityMarker` MUST be promoted from a nested interface inside `ActionDispatcher`
to a top-level interface in the `ar.edu.utn.frc.tup.piii.engine.actions` package.

`EffectRegistryFactory` MUST update its reference from
`ActionDispatcher.DiscardAbilityMarker` to the new top-level path.

#### Scenario: EffectRegistryFactory compiles after promotion

- GIVEN `DiscardAbilityMarker` is moved to top-level
- WHEN `EffectRegistryFactory` is compiled
- THEN it compiles without errors
- AND the anonymous implementation at line 2624 of `EffectRegistryFactory` still satisfies the interface contract

#### Scenario: Discard-ability runtime behavior is unchanged

- GIVEN a `UseAbilityAction` with `sourceBenchIndex == -2` (discard-pile ability trigger)
- WHEN dispatched through the refactored `ActionDispatcher`
- THEN `DiscardAbilityMarker` instanceof check still holds
- AND behavior matches the pre-refactor result

---

## NON-FUNCTIONAL Requirements

### Requirement: RNF-01 — Zero Regression

All 440 existing engine tests MUST pass without modification after every incremental migration step.
No test may be rewritten to accommodate a structural change; any red test is a regression to fix.

#### Scenario: Full suite stays green during strangler migration

- GIVEN the strangler migration is in progress (map + fallback chain coexist)
- WHEN the full test suite is executed
- THEN all 440 tests pass
- AND no test is skipped or commented out

#### Scenario: Full suite stays green after chain removal

- GIVEN all 11 commands are migrated and the `instanceof` chain is deleted
- WHEN the full test suite is executed
- THEN all 440 tests pass

---

### Requirement: RNF-02 — No Spring in Engine

No class inside `ar.edu.utn.frc.tup.piii.engine.*` MUST NOT import or use any Spring annotation
(`@Component`, `@Service`, `@Autowired`, `@Bean`, etc.) or Spring interfaces.
`ActionCommand` implementations and `SelectionResolver` MUST be plain Java classes.

#### Scenario: Engine compiles without Spring on classpath

- GIVEN the `engine` package is compiled in isolation without `spring-context` on the classpath
- WHEN the compiler runs
- THEN all engine classes compile without errors

---

### Requirement: RNF-03 — Public Helper Preservation

The public methods `triggerBenchOverLimitDiscard` and any setup-flow helpers currently called
by tests MUST remain callable from their existing call sites after the refactor.

#### Scenario: Public helpers are still reachable

- GIVEN `ActionDispatcher` after refactor
- WHEN a test calls `triggerBenchOverLimitDiscard` directly
- THEN the method exists with the same signature and produces the same result

---

### Requirement: RNF-04 — JaCoCo Coverage Maintained

Line and branch coverage for the `engine.actions` package MUST NOT drop below the project-wide
JaCoCo threshold (≥ 80%) after the refactor.

#### Scenario: Coverage report does not regress

- GIVEN the refactored code with all 11 command classes
- WHEN the Maven JaCoCo report is generated
- THEN `engine.actions` coverage meets or exceeds 80%
