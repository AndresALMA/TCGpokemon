# Exploration: command-action-dispatcher

## Executive Summary

`ActionDispatcher` is a 1,550-line class with an 11-branch if/instanceof dispatch chain (lines 85–124) and a 446-line string-keyed switch inside `handleResolveSelection` (lines 193–639). Recommended: **GoF Command Map** for the outer dispatch + **`SelectionResolver`** class for pending decisions, following the `EffectRegistry` precedent already in the codebase.

---

## sealed interface PlayerAction — Permits

11 permitted subtypes (all `record`):
`DrawAction, PlayBasicAction, EvolveAction, AttachEnergyAction, RetreatAction, PlayTrainerAction, UseAbilityAction, UseStadiumAction, AttackAction, ResolveSelectionAction, EndTurnAction`

No compiler-enforced exhaustiveness in the current if-chain — new subtypes silently fall to `throw`.

---

## dispatch() if/instanceof Chain — Lines 85–124

| Line | Action | Target |
|------|--------|--------|
| 85 | DrawAction | inline (turnManager.startTurn) |
| 92 | PlayBasicAction | handlePlayBasic() |
| 95 | EvolveAction | handleEvolve() |
| 98 | AttachEnergyAction | handleAttachEnergy() |
| 101 | ResolveSelectionAction | handleResolveSelection() |
| 104 | PlayTrainerAction | handlePlayTrainer() |
| 107 | UseAbilityAction | handleUseAbility() |
| 110 | UseStadiumAction | handleUseStadium() |
| 113 | RetreatAction | handleRetreat() |
| 116 | AttackAction | handleAttack() |
| 119 | EndTurnAction | inline (turnManager.endTurn) |
| 123 | else | throw InvalidTurnException |

---

## handleResolveSelection() Switch — Lines 193–639 (446 lines)

Pre-switch routing (lines 202–214): `CHOOSE_PRIZE_CARD`, `PEEK_PRIZE`, `REVEAL_PRIZE`, `SWAP_PRIZE`, `PLAY_FROM_PRIZE`, `CHOOSE_BENCH_DISCARD`

Main switch: 16 cases — `CHOOSE_FIRST_PLAYER`, `CHOOSE_INITIAL_ACTIVE`, `CHOOSE_INITIAL_BENCH`, `CHOOSE_MULLIGAN_DRAWS`, `SEARCH_POKEMON`, `REVIVE_POKEMON`, `SEARCH_SUPPORTER`, `GRABBER_TO_BOTTOM`, `ERIKA_INVITATION`, `SEARCH_DECK_ANY_CARD`, `SEARCH_STAGE2_TO_BENCH`, `REORDER_TOP_DECK`, `OPPONENT_TOP_REVEAL`, `ATTACH_FROM_DISCARD_TO_BENCH`, `EVOLVE_FROM_DECK`, `CHOOSE_ACTIVE_PROMOTION`

---

## Dependencies Per Handler

All 9 constructor deps: `TurnManager, RuleValidator, EffectRegistry, GameEventPublisher, AttackPipeline, DamageCalculator, StatusEffectManager, CoinFlipper, EnergyCostMatcher, KnockoutResolver`

`AttackCommand` needs all 9. Proposal: group into an `ActionContext` record.

---

## Existing Tests

| File | Focus |
|------|-------|
| `ActionDispatcherTest.java` | All 11 action types + triggerBenchOverLimitDiscard |
| `DispatcherG20Test.java` | G20 edge cases |
| 13 effect/integration/contract tests | Use ActionDispatcher as collaborator |

**strict_tdd: true** — 440 tests must stay green throughout.

---

## Approaches

| Approach | Pros | Effort |
|----------|------|--------|
| **A. Command Map (outer only)** | Eliminates if chain; aligns with EffectRegistry | Medium |
| **B. Sealed switch Java 21** | Compiler exhaustiveness; zero new classes | Low |
| **C. Command Map + SelectionResolver** ✅ | Full decomposition; each type testable in isolation | High |
| **D. Full Command per pending type** | Max decomposition | Very High |

**Recommendation: Approach C**

---

## Risks

1. `ActionDispatcher.DiscardAbilityMarker` nested interface referenced by `EffectRegistryFactory` — must be promoted to top-level before moving handlers
2. `triggerBenchOverLimitDiscard` is public and called from tests — needs careful extraction
3. Setup-flow cases in ResolveSelection share private helpers that must travel with them
4. AttackCommand has 9 deps — may need `ActionContext` grouping record
5. 440 tests at strict TDD — must extract incrementally
