# Design: GoF Command Pattern for ActionDispatcher

**Change:** `command-action-dispatcher`
**Project:** tpi-pokemon-2w1-04
**Status:** Designed
**Date:** 2026-06-25
**Inputs:** `proposal.md`, `explore.md`, ground-truth read of `ActionDispatcher.java` (1550 lines), `PlayerAction.java`, `EffectRegistryFactory.java`, `GameEngine.java`, test wiring.

---

## 0. Architecture summary

Replace the `if/instanceof` chain in `dispatch()` with a **Command Map** (`Map<Class<? extends PlayerAction>, ActionCommand>`), one `ActionCommand` per action type, sharing collaborators through an immutable **`ActionContext`** record. The 446-line `handleResolveSelection` switch lifts wholesale into a dedicated **`SelectionResolver`**. The pattern mirrors the established `EffectRegistry` HashMap idiom — consistency over novelty.

Engine stays **Spring-free**: the map is built in `ActionDispatcher`'s constructor with plain `new XxxCommand()`. No annotations, no DI container in the engine package.

### Critical discovery driving the design

`dispatch()` and `handleResolveSelection()` are NOT self-contained. They lean on a large set of **shared private helpers** living in `ActionDispatcher`:

`getPlayer`, `opponentOf`, `opponentIdOf`, `handCard`, `targetPokemon`, `cardId`, `require`, `shuffleDeck`, `drawCards`, `selectedEnergies`, `evolutionTarget`, `remainingFromContext`, `reorderWindowFromContext`, `stage2OptionsInDeck`, `waterEnergyIdsInDiscard`, `parseContext`, `buildFossilStub`, `FOSSIL_ITEM_TO_NAME`, plus the setup-flow helpers `runInteractiveMulligans`, `setPrizeCards`, `handleInteractiveDone`, `hasNoBasic`, `isBasic`.

If each command duplicates these, we get copy-paste rot — the exact "wrong abstraction vs. three similar lines" failure mode the project warns against, but at scale (20+ helpers across 12 files). **Decision ADR-4 below** addresses this with a shared `EngineSupport` utility. This is the single most important design call and the highest risk if mishandled.

---

## 1. Package structure

New subpackage `engine/actions/commands/`:

```
engine/actions/
  ActionDispatcher.java         (shrinks: map + dispatch + preserved public helpers)
  ActionCommand.java            (interface)
  ActionContext.java            (record)
  EngineSupport.java            (shared stateless helpers — see ADR-4)
  SelectionResolver.java        (the 16-case switch, lifted verbatim)
  commands/
    DrawCommand.java
    PlayBasicCommand.java
    EvolveCommand.java
    AttachEnergyCommand.java
    RetreatCommand.java
    PlayTrainerCommand.java
    UseAbilityCommand.java
    UseStadiumCommand.java
    AttackCommand.java
    ResolveSelectionCommand.java
    EndTurnCommand.java
  DiscardAbilityMarker.java     (promoted top-level; see ADR-3)
```

`ActionCommand`, `ActionContext`, `EngineSupport`, `SelectionResolver`, `DiscardAbilityMarker` stay in `engine.actions` (not `commands/`) because they are the contract/shared layer, while concrete commands are implementations. This keeps the public test-facing surface (`ActionDispatcher`, `DiscardAbilityMarker`) in its current package path with minimal import churn.

---

## 2. `ActionCommand` interface

```java
package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;

/**
 * GoF Command. One implementation per concrete PlayerAction type.
 * Implementations cast the action to their concrete subtype; the map guarantees
 * the runtime type matches the registration key, so the cast is always safe.
 */
public interface ActionCommand {
    GameState execute(PlayerAction action, GameState state, ActionContext ctx);
}
```

**Generics decision (ADR-1):** the interface is NON-generic (`PlayerAction`, not `<A extends PlayerAction>`). A generic `ActionCommand<A>` cannot be stored in a homogeneous `Map<Class<?>, ActionCommand<?>>` without unchecked casts at the call site anyway. The single unchecked detail (each command casts its arg) is hidden inside the command body and guarded by the map key invariant. This matches how `dispatch()` already does `instanceof a` casts today — equivalent safety, less type ceremony. `pub` is reached via `ctx.publisher()` (the publisher is per-call, so it is a field of `ActionContext`, see ADR-2).

---

## 3. `ActionContext` record

The current 9 constructor deps + the per-call `GameEventPublisher` + the shared `EngineSupport`. `pub` varies per `dispatch()` call, so `ActionContext` is built **once per dispatch**, not once at construction.

```java
package ar.edu.utn.frc.tup.piii.engine.actions;

public record ActionContext(
        RuleValidator rules,
        EnergyCostMatcher energyMatcher,
        StatusEffectManager statusMgr,
        TurnManager turnManager,
        AttackPipeline pipeline,
        DamageCalculator damageCalculator,
        CoinFlipper coinFlipper,
        KnockoutResolver knockoutResolver,
        EffectRegistry effectRegistry,
        GameEventPublisher publisher,   // per-call
        EngineSupport support           // stateless shared helpers
) {
    /** Convenience: resolve a player by id (delegates to support). */
    public GameState.PlayerState player(GameState state, String playerId) {
        return support.getPlayer(state, playerId);
    }
    /** Convenience: throw on failed validation (delegates to support). */
    public void require(ValidationResult r) { support.require(r); }
}
```

**ADR-2 (publisher in context):** Two options were considered — (a) keep `pub` as a separate `execute(action, state, ctx, pub)` param, (b) fold `pub` into `ctx`. Chose (b): every command needs `pub`, and a 4-arg method that always passes the same companion is noise. The cost — rebuilding the record per call — is one cheap object allocation on a path that already allocates `AttackContext`/`AbilityContext`/`TrainerContext` per call. Records make this trivial and immutable.

Convenience accessors are kept minimal (`player`, `require`) — only the two helpers used in nearly every command. The rest stay on `EngineSupport` to avoid bloating the record's API.

---

## 4. Per-command dependency map and return contract

Every command returns the same `GameState` instance (mutated in place) — identical to today. Below, "deps used" = which `ActionContext` fields each command actually touches (drives future per-command unit testing).

| Command | Source lines | Deps used | Notes |
|---|---|---|---|
| `DrawCommand` | 85–91 | turnManager | Phase guard + `startTurn`. Simplest. |
| `EndTurnCommand` | 119–122 | turnManager | `endTurn`. Trivial. |
| `PlayBasicCommand` | 1085–1104 | rules, effectRegistry, support, publisher | `canPlayBasicToBench`, bench add, `onBenchPlayed` passive. |
| `EvolveCommand` | 1106–1140 | rules, statusMgr, turnManager, effectRegistry, support, publisher | Rare Candy branch, MEGA ends turn, `onEvolvePlayed`. |
| `AttachEnergyCommand` | 1142–1179 | rules, effectRegistry, support, publisher | Special-energy block check, Rainbow Energy counter. |
| `RetreatCommand` | 1307–1331 | rules, energyMatcher, statusMgr, support | `effectiveRetreatCost`, energy discard, promotion swap. |
| `PlayTrainerCommand` | 1181–1305 | rules, effectRegistry, coinFlipper, support, publisher | Heaviest non-attack: supporter/item locks, tool cap, fossil-as-Pokémon, stadium. Uses `FOSSIL_ITEM_TO_NAME` + `buildFossilStub` (move to EngineSupport). |
| `UseAbilityCommand` | 126–162 (+ 984–1032 sub-handlers) | effectRegistry, coinFlipper, support, publisher | `-2` discard-ability and `-3` stadium-action branches. Uses `DiscardAbilityMarker`. |
| `UseStadiumCommand` | 169–191 | effectRegistry, support, publisher | Stadium player-activated effect. |
| `AttackCommand` | 1333–1351 | **all 10** | Builds `AttackContext` with damageCalculator, statusMgr, coinFlipper, energyMatcher, knockoutResolver, effectRegistry; runs pipeline; turnManager.endTurn. Primary justification for `ActionContext`. |
| `ResolveSelectionCommand` | 193–977 | delegates entirely | Thin: `ctx → new SelectionResolver(ctx).resolve(action, state)` (resolver built per call or cached, see §6). |

The `handleDiscardAbility` (984–1001) and `handleStadiumAction` (1010–1032) private methods move **into** `UseAbilityCommand` (they are only called from `handleUseAbility`).

---

## 5. `DiscardAbilityMarker` promotion (ADR-3)

Current: nested `public interface ActionDispatcher.DiscardAbilityMarker extends AbilityStrategy` (line 1035). Referenced by:
- `ActionDispatcher` line 989 (`instanceof DiscardAbilityMarker`)
- `EffectRegistryFactory` line 2624 (anonymous `new ActionDispatcher.DiscardAbilityMarker() {...}`)
- `EffectsG20Test` line 754 (`assertInstanceOf(...DiscardAbilityMarker.class, ...)`)

**Decision:** Promote to top-level `ar.edu.utn.frc.tup.piii.engine.actions.DiscardAbilityMarker`. Update the two production references (`EffectRegistryFactory`, the new `UseAbilityCommand`). The **test** `EffectsG20Test` line 754 must also update its import/reference — this is an allowed mechanical edit (changing a type reference, not changing asserted behavior), permitted under strict-TDD because the assertion semantics are unchanged.

To keep the migration's "tests stay green at every step" invariant during Step 1 (scaffold), the new top-level interface is created first; the old nested one can temporarily `extends` the new one (`interface DiscardAbilityMarker extends actions.DiscardAbilityMarker` would be circular — instead) — simpler: do the promotion + reference updates atomically in Step 1 and run tests. Because it is a pure type move with reference updates, the suite is green immediately after. No transitional shim needed.

---

## 6. `SelectionResolver` skeleton

Lift-and-shift of `handleResolveSelection` + its 4 satellite handlers (`handleChoosePrizeCard`, `handlePrizeVisibility`, `handlePlayFromPrize`, `handleChooseBenchDiscard`) + `triggerBenchOverLimitDiscard` callees. The 16-case switch stays verbatim; only `this.rules`/`this.turnManager`/etc. references rewrite to `ctx.rules()` etc., and helper calls rewrite to `support.xxx(...)`.

```java
package ar.edu.utn.frc.tup.piii.engine.actions;

public class SelectionResolver {
    private final ActionContext ctx;

    public SelectionResolver(ActionContext ctx) { this.ctx = ctx; }

    /** Entry point — was ActionDispatcher.handleResolveSelection. */
    public GameState resolve(ResolveSelectionAction action, GameState state) {
        PendingDecision pending = state.getPendingDecision();
        // ... identical guards ...
        // multi-select routing (CHOOSE_PRIZE_CARD, PEEK/REVEAL/SWAP_PRIZE,
        //   PLAY_FROM_PRIZE, CHOOSE_BENCH_DISCARD) -> private methods below
        // then: switch(pending.getType()) { 16 cases, verbatim }
    }

    private GameState handleChoosePrizeCard(...) { /* verbatim, ctx-rewired */ }
    private GameState handlePrizeVisibility(...) { /* verbatim */ }
    private GameState handlePlayFromPrize(...) { /* verbatim */ }
    private GameState handleChooseBenchDiscard(...) { /* verbatim */ }
}
```

**Construction:** `ResolveSelectionCommand.execute` does `new SelectionResolver(ctx).resolve(a, state)`. A fresh resolver per call is fine (stateless beyond `ctx`); no caching needed. Deps arrive purely through `ctx` — no separate constructor params.

`triggerBenchOverLimitDiscard` (874–890) is PUBLIC and called by tests AND by `handleChooseBenchDiscard`. **It stays on `ActionDispatcher`** (preserved public surface, ADR-5) and `SelectionResolver` calls it via a reference passed in `ctx` OR — cleaner — the trigger logic moves to `EngineSupport` and `ActionDispatcher.triggerBenchOverLimitDiscard` becomes a thin delegate to keep the test-facing signature. Chosen: **move impl to `EngineSupport.triggerBenchOverLimitDiscard`, keep `ActionDispatcher` public method as a 1-line delegate.** Both `SelectionResolver` and external tests stay satisfied.

---

## 7. `ActionDispatcher` post-refactor

Shrinks from 1550 lines to roughly:

```java
public class ActionDispatcher {
    private final Map<Class<? extends PlayerAction>, ActionCommand> commandMap;
    // the 9 collaborator fields stay (used to build ActionContext per call)
    private final EngineSupport support;

    public ActionDispatcher(/* same 9-arg constructor — UNCHANGED for test compat */) {
        // assign fields ...
        this.support = new EngineSupport();
        this.commandMap = Map.of(
            DrawAction.class,            new DrawCommand(),
            PlayBasicAction.class,       new PlayBasicCommand(),
            EvolveAction.class,          new EvolveCommand(),
            AttachEnergyAction.class,    new AttachEnergyCommand(),
            RetreatAction.class,         new RetreatCommand(),
            PlayTrainerAction.class,     new PlayTrainerCommand(),
            UseAbilityAction.class,      new UseAbilityCommand(),
            UseStadiumAction.class,      new UseStadiumCommand(),
            AttackAction.class,          new AttackCommand(),
            ResolveSelectionAction.class,new ResolveSelectionCommand(),
            EndTurnAction.class,         new EndTurnCommand()
        );
    }

    public GameState dispatch(PlayerAction action, GameState state, GameEventPublisher pub) {
        ActionContext ctx = new ActionContext(rules, energyMatcher, statusMgr, turnManager,
            pipeline, damageCalculator, coinFlipper, knockoutResolver, effectRegistry, pub, support);
        ActionCommand command = commandMap.get(action.getClass());
        if (command == null) {
            throw new InvalidTurnException("Unknown action type: " + action.getClass().getSimpleName());
        }
        return command.execute(action, state, ctx);
    }

    /** Preserved public surface — delegates to EngineSupport. */
    public void triggerBenchOverLimitDiscard(GameState state, GameState.PlayerState owner,
                                             int excessCount, GameEventPublisher pub) {
        support.triggerBenchOverLimitDiscard(state, owner, excessCount, pub);
    }
}
```

**The constructor signature is unchanged** — 19 test files and `GameEngine` line 52 call `new ActionDispatcher(rules, energyMatcher, statusMgr, turnManager, pipeline, damageCalculator, coinFlipper, knockoutResolver, effectRegistry)`. Preserving it is mandatory (ADR-5) to keep all wiring green with zero edits.

**Map.of vs HashMap:** `Map.of` (immutable, 11 entries OK) preferred over `EffectRegistry`'s mutable HashMap because the action set is sealed/fixed at construction. Note the original throws `InvalidTurnException` for unknown action — preserved verbatim (proposal mentioned `UnsupportedActionException` but that type does not exist; keeping `InvalidTurnException` avoids a behavior/exception-type change. **Correction to proposal noted.**)

---

## 8. EngineSupport (ADR-4 detail)

Stateless utility holding every shared private helper, made package-visible methods. No fields except the static `FOSSIL_ITEM_TO_NAME` map. Methods moved verbatim:

`getPlayer, opponentOf, opponentIdOf, handCard, targetPokemon, cardId, require, shuffleDeck, drawCards, selectedEnergies, evolutionTarget, remainingFromContext, reorderWindowFromContext, stage2OptionsInDeck, waterEnergyIdsInDiscard, parseContext, buildFossilStub, triggerBenchOverLimitDiscard`.

Setup-flow helpers `runInteractiveMulligans, setPrizeCards, handleInteractiveDone, hasNoBasic, isBasic` are ONLY used by `SelectionResolver`'s setup cases — they move into `SelectionResolver` as private methods (not `EngineSupport`), since no command outside selection touches them. This keeps `EngineSupport` to genuinely-shared helpers and avoids a dumping-ground anti-pattern.

`shuffleDeck` mutates `state.getRngSeed()` — it is stateless w.r.t. the helper object (state is a param). Safe to move.

---

## 9. Strangler migration steps (tests green at every checkpoint)

> Strict TDD: run the **full engine suite** after each step. Any red = regression to fix, never a test to rewrite (except the single mechanical `DiscardAbilityMarker` import in `EffectsG20Test`, Step 1).

1. **Scaffold.** Create `ActionCommand`, `ActionContext`, `EngineSupport` (copy helpers, keep originals in place too for now), top-level `DiscardAbilityMarker`. Update `EffectRegistryFactory` + `EffectsG20Test` references to the promoted marker. Old nested marker removed in same step. No `dispatch()` change. **Checkpoint: run tests.**
2. **Strangler scaffold on dispatch.** Build `commandMap` empty/partial; `dispatch()` consults map first, falls back to the existing `instanceof` chain for any class not in the map. **Checkpoint: run tests** (chain still handles everything).
3. **Migrate leaf commands.** `DrawCommand`, `EndTurnCommand`, `PlayBasicCommand`, `AttachEnergyCommand`, `RetreatCommand`, `EvolveCommand`, `UseStadiumCommand` — one at a time, each: create command (move handler body, rewire `this.x`→`ctx.x()`, helpers→`ctx.support()`), register in map, delete its `instanceof` branch. **Checkpoint: run tests after EACH command.**
4. **Migrate `UseAbilityCommand`** (pull in `handleDiscardAbility` + `handleStadiumAction`). **Checkpoint: run tests.**
5. **Migrate `PlayTrainerCommand`** (heaviest non-attack; verify fossil + tool-cap + stadium paths). **Checkpoint: run tests.**
6. **Migrate `AttackCommand`** (full ctx). **Checkpoint: run tests.**
7. **Extract `SelectionResolver`.** Lift `handleResolveSelection` + 4 satellites + setup helpers verbatim; `ResolveSelectionCommand` delegates; register; delete the `instanceof` branch. **Checkpoint: run tests** (this is the riskiest single step — 446 lines moving).
8. **Remove fallback.** Delete the residual `instanceof` chain and now-dead private handlers from `ActionDispatcher`. Make `triggerBenchOverLimitDiscard` a delegate to `EngineSupport`. Remove duplicated helpers left from Step 1. **Checkpoint: run tests.**
9. **Tidy.** Confirm `ActionDispatcher` is just map + dispatch + the preserved public delegate. Confirm no command imports Spring/JPA. **Checkpoint: full suite + a quick grep for stray `instanceof XxxAction`.**

---

## 10. Risk mitigations

| Risk (from proposal) | Mitigation |
|---|---|
| Helper duplication across 12 files (the big one) | `EngineSupport` single owner; commands call `ctx.support()`. Setup helpers stay private in `SelectionResolver`. No copy-paste. |
| 446-line switch move introduces a typo/regression | Step 7 is **verbatim lift** — no logic edits, only mechanical `this.x`→`ctx.x()` rewrites. Isolated checkpoint immediately after. Diff reviewable as pure move. |
| Test wiring breakage (19 files call 9-arg ctor) | Constructor signature **frozen** (ADR-5). Zero test-wiring edits. |
| `DiscardAbilityMarker` move breaks `EffectRegistryFactory` + test | Atomic promotion in Step 1 with both references updated; single mechanical test edit, semantics unchanged. |
| Exception-type drift (`UnsupportedActionException`) | Keep `InvalidTurnException` for unknown action — exact current behavior. Proposal corrected. |
| Behavior change hidden in MEGA-ends-turn / fossil / Rainbow edge cases | These live inside their command bodies unchanged; covered by existing G4/G30/energy tests; per-command checkpoint catches any drift. |
| `publisher` lifecycle (per-call vs construction) | `ActionContext` rebuilt per `dispatch()` (ADR-2) — `pub` always fresh, matches today's per-call param. |
| Engine Spring-purity regression | Step 9 grep: no `org.springframework`/`jakarta.persistence` imports in `commands/`. Commands are plain `new`-ed in constructor. |

---

## 11. ADR index

- **ADR-1:** `ActionCommand` is non-generic; map-key invariant guards the in-body cast. Less ceremony, equal safety to today's `instanceof`.
- **ADR-2:** `GameEventPublisher` folded into `ActionContext`, record rebuilt per dispatch call.
- **ADR-3:** `DiscardAbilityMarker` promoted to top-level `engine.actions` package; atomic reference updates.
- **ADR-4:** Shared helpers → stateless `EngineSupport`; setup-only helpers stay private in `SelectionResolver`. Rejected: duplicating helpers per command (rot), or a static util class (harder to fake in future unit tests).
- **ADR-5:** `ActionDispatcher` 9-arg constructor and `triggerBenchOverLimitDiscard` public signature frozen for test/wiring compatibility; the latter becomes a delegate.
- **ADR-6:** `Map.of` (immutable) over `EffectRegistry`'s mutable `HashMap` — action set is sealed/fixed at construction.
