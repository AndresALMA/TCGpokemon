# Tasks: GoF Command Pattern — ActionDispatcher Refactor

## Review Workload Forecast

| Field | Value |
|-------|-------|
| Estimated changed lines | 900–1200 |
| 400-line budget risk | High |
| Chained PRs recommended | Yes |
| Suggested split | PR 1 (scaffold + strangler) → PR 2 (leaf commands) → PR 3 (heavy commands + SelectionResolver) → PR 4 (cleanup + tidy) |
| Delivery strategy | ask-on-risk |
| Chain strategy | feature-branch-chain |

Decision needed before apply: Yes
Chained PRs recommended: Yes
Chain strategy: feature-branch-chain
400-line budget risk: High

### Suggested Work Units

| Unit | Goal | Likely PR | Notes |
|------|------|-----------|-------|
| 1 | Scaffold: new types + strangler map | PR 1 | Base = `feature/backend-refactor-command-dispatcher`; no behavior change |
| 2 | Leaf command migrations (7 commands) | PR 2 | Base = PR 1 branch; one commit per command |
| 3 | UseAbilityCommand + PlayTrainerCommand + AttackCommand + SelectionResolver | PR 3 | Base = PR 2 branch; riskiest step |
| 4 | Remove fallback chain + tidy | PR 4 | Base = PR 3 branch; zero net behavior change |

---

## Phase 1: Foundation — New Types & EngineSupport (Migration Step 1)

Branch: `feature/backend-refactor-command-dispatcher`

- [ ] 1.1 Create `engine/actions/commands/ActionCommand.java` — functional interface with `void execute(ActionContext ctx)`
- [ ] 1.2 Create `engine/actions/commands/ActionContext.java` — record holding all ActionDispatcher constructor args + `GameEventPublisher`
- [ ] 1.3 Create `engine/actions/commands/EngineSupport.java` — copy all ~20 private helper methods verbatim from `ActionDispatcher`; keep them package-private
- [ ] 1.4 Create top-level `engine/actions/DiscardAbilityMarker.java` (move/extract from its current location); update all import sites
- [ ] 1.5 Update `EffectRegistryFactory` references to `DiscardAbilityMarker` (new import path)
- [ ] 1.6 Update `EffectsG20Test` references to `DiscardAbilityMarker` (new import path)
- [ ] 1.7 Checkpoint: `cd BE && ./mvnw verify` — all tests green, no behavior change
- [ ] 1.8 Commit: `refactor(engine): scaffold ActionCommand, ActionContext, EngineSupport, DiscardAbilityMarker`

## Phase 2: Strangler Scaffold (Migration Step 2)

- [ ] 2.1 Add `Map<Class<? extends PlayerAction>, ActionCommand> commandMap` field to `ActionDispatcher` (built in constructor, immutable `Map.of`)
- [ ] 2.2 Modify `dispatch()` to consult `commandMap` first; fall through to existing `instanceof` chain for unregistered actions
- [ ] 2.3 Checkpoint: `cd BE && ./mvnw verify` — all tests green
- [ ] 2.4 Commit: `refactor(engine): add strangler commandMap alongside instanceof chain in dispatch()`

## Phase 3: Leaf Command Migration (Migration Step 3)

One sub-task per command; run `./mvnw verify` + commit after EACH command migration.

- [ ] 3.1 Create `DrawCommand.java`; register in map; delete `instanceof DrawAction` branch → verify → commit `refactor(engine): migrate DrawCommand`
- [ ] 3.2 Create `EndTurnCommand.java`; register; delete branch → verify → commit `refactor(engine): migrate EndTurnCommand`
- [ ] 3.3 Create `PlayBasicCommand.java`; register; delete branch → verify → commit `refactor(engine): migrate PlayBasicCommand`
- [ ] 3.4 Create `AttachEnergyCommand.java`; register; delete branch → verify → commit `refactor(engine): migrate AttachEnergyCommand`
- [ ] 3.5 Create `RetreatCommand.java`; register; delete branch → verify → commit `refactor(engine): migrate RetreatCommand`
- [ ] 3.6 Create `EvolveCommand.java`; register; delete branch → verify → commit `refactor(engine): migrate EvolveCommand`
- [ ] 3.7 Create `UseStadiumCommand.java`; register; delete branch → verify → commit `refactor(engine): migrate UseStadiumCommand`

## Phase 4: Heavy Command Migration (Migration Steps 4–6)

- [ ] 4.1 Create `UseAbilityCommand.java` (includes `handleDiscardAbility` + `handleStadiumAction` logic); register; delete branch → verify
- [ ] 4.2 Commit: `refactor(engine): migrate UseAbilityCommand`
- [ ] 4.3 Create `PlayTrainerCommand.java` (fossil / tool-cap / stadium paths); register; delete branch → verify
- [ ] 4.4 Commit: `refactor(engine): migrate PlayTrainerCommand`
- [ ] 4.5 Create `AttackCommand.java` (uses full `ActionContext`); register; delete branch → verify
- [ ] 4.6 Commit: `refactor(engine): migrate AttackCommand`

## Phase 5: SelectionResolver Extraction (Migration Step 7 — Riskiest)

- [ ] 5.1 Create `engine/actions/commands/SelectionResolver.java` — verbatim lift of the 446-line switch + 4 satellite handlers + setup helpers from `ActionDispatcher`
- [ ] 5.2 Create `ResolveSelectionCommand.java` — thin delegate to `SelectionResolver`; register in map; delete old branch
- [ ] 5.3 Checkpoint: `cd BE && ./mvnw verify` — confirm all selection-related scenarios pass (focus on G7 RESOLVE_SELECTION paths)
- [ ] 5.4 Commit: `refactor(engine): extract SelectionResolver, migrate ResolveSelectionCommand`

## Phase 6: Remove Fallback & Tidy (Migration Steps 8–9)

- [ ] 6.1 Delete residual `instanceof` chain and all dead private handler methods from `ActionDispatcher`
- [ ] 6.2 Make `triggerBenchOverLimitDiscard` delegate to `EngineSupport` (keep it `public` on `ActionDispatcher`)
- [ ] 6.3 Verify `ActionDispatcher` body is only: map field, constructor (9 args, FROZEN), `dispatch()`, and `triggerBenchOverLimitDiscard` delegate
- [ ] 6.4 Checkpoint: `cd BE && ./mvnw verify`
- [ ] 6.5 `grep -r "instanceof.*Action" BE/src/main/java/` — must return zero matches inside `ActionDispatcher`
- [ ] 6.6 Commit: `refactor(engine): remove instanceof fallback chain, tidy ActionDispatcher`
- [ ] 6.7 Run full suite including FE: `cd BE && ./mvnw verify` + `cd FE && ng build --configuration=production` — confirm no regressions
- [ ] 6.8 Commit (if FE changes needed): `chore(fe): update imports after DiscardAbilityMarker relocation`
- [ ] 6.9 Open PR 4 → PR 3 branch (feature-branch-chain); final PR in chain merges tracker branch to develop via PR
