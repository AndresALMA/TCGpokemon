# Batch 06: Rule-Box EX, MEGA Evolution, and Bench Targeting — Implementation Plan

Date: 2026-06-08
Branch target: `feature/card-certification-batch-06`
Base branch: `feature/card-certification-batch-05`
Program position: item 7 of the Program Sequence in
`docs/superpowers/plans/2026-06-07-card-certification-foundation.md`
(Batch 05 delivered: 18 cards CERTIFIED — total certified pool: 134/461).

**Format: Lightweight** — see foundation plan §Batch Execution Formats.

---

## Batch 06 Result

**Completed: 2026-06-09**

- 19 new CERTIFIED cards (16 new + 3 promoted from IN_REVIEW)
- Engine features F-1 through F-5 and primitives P-1 through P-8 implemented
- All coverage gates pass: 834 tests, 0 failures
- Totals: **CERTIFIED 153 / BLOCKED 299 / IN_REVIEW 9** (out of 461)
- Branch pushed: `feature/card-certification-batch-06`

---

## Why these cards

All remaining BLOCKED cards in `xy1` and `bw10` whose primary mechanic belongs to one of:

- **Rule-box EX Pokémon**: cards with `subtypes: EX` whose attacks use only existing primitives.
  The 2-prize KO rule is already handled generically by `KnockoutResolver`. Certification only
  requires evidence that the attacks and rule-box are correctly wired.
- **MEGA Evolution**: cards with `stage: MEGA`. The MEGA Evolution rule ("your turn ends when
  you MEGA evolve") is not yet enforced — it requires one new wire in `ActionDispatcher.handleEvolve`.
- **Bench-targeting attacks**: attacks that deal damage to one or more **specific** opponent Bench
  slots chosen by the attacker. `AttackAction` currently has no field for this — adding
  `attackTargetBenchIndex` and `attackSecondTargetBenchIndex` (both nullable `Integer`) resolves
  the gap flagged as IN_REVIEW in Batches 03 and 05. This also promotes the 3 Batch-03 IN_REVIEW
  cards (`xy1-103` Swellow, `bw10-11` Genesect-EX, `bw10-97` Genesect-EX FA).
- **Aegislash Stance Change**: explicitly deferred from Batch 05.

Three card families are explicitly deferred out of Batch 06 scope:
- `bw10-35` Drifblim (Drifting Balloon) → Batch 07 (attack cost modification).
- `bw10-41` Sigilyph (Toolbox) → Batch 07 (4-tool-per-Pokémon rule change).
- Fossil Item cards (`bw10-79`, `bw10-82`, `bw10-87`) → Batch 07 (Fossil reveal-from-deck mechanic).

---

## New Engine Features Required

### F-1  MEGA end-turn rule

**Where:** `ActionDispatcher.handleEvolve`, immediately after `onEvolvePlayed` hook (H-G).

```java
if (evolution.getStage() == CardStage.MEGA) {
    turnManager.endTurn(state, pub);
}
```

`PokemonCard.stage` is already set from subtypes. `CardStage.MEGA` already exists.
No new field needed — the existing `endTurn` path is sufficient.
Only called if the evolution succeeds (validation passes first).

### F-2  Attack bench targeting in `AttackAction`

Add two nullable fields to the record:

```java
public record AttackAction(
    String gameId,
    String playerId,
    int attackIndex,
    Integer attackTargetBenchIndex,   // null = Active; ≥0 = opponent bench slot
    Integer attackSecondTargetBenchIndex  // null when unused (single-target attacks)
) implements PlayerAction {}
```

Wire both into `AttackContext` as `attackTargetBenchIndex` / `attackSecondTargetBenchIndex`
(add fields + Lombok getters, set from the action in `ActionDispatcher.handleAttack`).
Attack effects read them via `ctx.getAttackTargetBenchIndex()`.

**Backward compat:** All existing `AttackAction` construction sites pass `null` for both new
fields. The existing 26 `ActionDispatcherTest` tests construct `AttackAction` directly —
update each call site to pass `null, null`.

### F-3  Stance Change ability (Aegislash)

`UseAbilityAction` handling in `ActionDispatcher`:

1. Find the Aegislash on the Bench (same player, card name `"Aegislash"`, any index).
2. Swap the Active Pokémon slot with that Bench slot.
3. Emit a `PokemonSwitchedEvent` (or reuse `SwitchedEvent` if one exists).
4. Mark ability used for this turn (`AbilityContext.pip.setAbilityUsedThisTurn(true)` or equivalent guard).

Implementation lives in `EffectRegistryFactory.registerG16` as an `AbilityStrategy`.

### F-4  "Next-turn attack lock" flag in `GameState`

For Dialga-EX's Full Metal Impact ("this Pokémon can't use Full Metal Impact next turn"):

Add to `GameState`:
```java
/** cardId → set of locked attack names for the upcoming turn. Cleared at start of each turn. */
private Map<String, Set<String>> lockedAttacksForNextTurn = new HashMap<>();
```

Check in `ActionDispatcher.handleAttack` (or a new `AttackLockHandler`) before executing:
if `lockedAttacksForNextTurn.getOrDefault(attackerCardId, Set.of()).contains(attackName)`,
throw `RuleViolationException`.

Cleared by `TurnManager.endTurn` (or `startTurn`).

### F-5  "Opponent can't play Stadiums next turn" flag in `GameState.PlayerState`

For Dialga-EX's Chrono Wind:

Add to `GameState.PlayerState`:
```java
private boolean cannotPlayStadiumNextTurn;
```

Check in `ActionDispatcher.handlePlayTrainer` when the trainer is a Stadium and
the PLAYING player's flag is set → throw `RuleViolationException`.

Cleared by `TurnManager.startTurn` (the player whose flag was set).

### New attack primitives (all in `Primitives.java` or inlined in `EffectRegistryFactory`)

| ID | Description | Used by |
|----|-------------|---------|
| P-1 | `damagePerExcessEnergyOfType(ctx, EnergyType, bonus)` — count energies of type attached to attacker beyond attack cost; add `count × bonus` to `ctx.setBonusDamage` | Blastoise-EX Hydro Pump |
| P-2 | `damageSingleBenchTarget(ctx, dmg)` — deal `dmg` to opponent's bench slot `ctx.getAttackTargetBenchIndex()`; no W/R for bench | Aggron Knock Back, Genesect-EX Red Signal, etc. |
| P-3 | `damageTwoBenchTargets(ctx, dmg)` — deal `dmg` to bench slots `attackTargetBenchIndex` and `attackSecondTargetBenchIndex`; no W/R | M Blastoise-EX Hydro Bombard, Emolga-EX |
| P-4 | `forceOpponentBenchSwitch(ctx)` — swap opponent's Active with bench slot `attackTargetBenchIndex` | Palkia-EX Suction Cup, Aggron Knock Back |
| P-5 | `returnEnergiesOfTypeToHand(ctx, EnergyType, int count)` — remove `count` energies of given type from attacker, add to attacker's hand | Palkia-EX Space Beacon |
| P-6 | `lockOpponentStadiumNextTurn(ctx)` — set `ctx.getState().getDefendingPlayer().setCannotPlayStadiumNextTurn(true)` | Dialga-EX Chrono Wind |
| P-7 | `lockThisAttackNextTurn(ctx)` — add `attackerCardId → attackName` to `lockedAttacksForNextTurn` | Dialga-EX Full Metal Impact |

---

## Inline Card Audit

### REUSE_AS_IS — rule-box only, attacks use existing primitives

These cards' attacks are already covered by registered primitives. No new attack effect code.
Only tests + manifest updates required.

| Card | Name | Attacks | Basis |
|------|------|---------|-------|
| `xy1-80` | Skarmory-EX | Sharp Wing: `coinFlip ? +40 : 0` (existing). Dual Wing Slash: `flip2Coins × 60` (existing). | EX rule via `KnockoutResolver`. |
| `xy1-145` | Skarmory-EX (FA) | Same as `xy1-80`. | Same. |

**2 REUSE_AS_IS.**

---

### NEW_TEST_REQUIRED — uses new F-1 (MEGA end-turn) only

| Card | Name | Attacks | Notes |
|------|------|---------|-------|
| `xy1-2` | M Venusaur-EX | Crisis Vine [Grass, Grass, Colorless] 120: Paralyzed + Poisoned. | Both status conditions already in engine. New: verify `handleEvolve` triggers `endTurn` when MEGA. |
| `xy1-104` | M Venusaur-EX (FA) | Same as `xy1-2`. | Same. |

**2 REUSE_AS_IS attacks, 1 new engine wire (F-1).**

Note: `xy1-104` is the Full-Art reprint — check whether it appears in the manifest; promote together.

---

### NEW_TEST_REQUIRED — F-1 + F-2 (MEGA end-turn + bench targeting)

| Card | Name | Attacks | Notes |
|------|------|---------|-------|
| `xy1-30` | M Blastoise-EX | Hydro Bombard [Water, Water, Colorless] 120: 30 to each of 2 chosen Benched Pokémon. | Needs P-3 (damageTwoBenchTargets). |

**1 card.**

---

### NEW_TEST_REQUIRED — F-2 + P-1 (bench targeting + excess-energy bonus)

| Card | Name | Attacks | Notes |
|------|------|---------|-------|
| `xy1-29` | Blastoise-EX | Surf [Water, Colorless, Colorless] 40 (simple). Hydro Pump [Water, Water, Water] 60+: +30 per excess Water Energy. | Needs P-1. |
| `xy1-142` | Blastoise-EX (FA) | Same as `xy1-29`. | Same. |

**2 cards, 1 new primitive (P-1).**

---

### NEW_TEST_REQUIRED — F-2 + P-3 (bench targeting, 2 targets)

| Card | Name | Attacks | Notes |
|------|------|---------|-------|
| `xy1-46` | Emolga-EX | Make a Big Splash [Lightning]: 20 to each of 2 chosen Benched Pokémon. (No W/R for Bench.) | Needs P-3. No Active attack. |
| `xy1-143` | Emolga-EX (FA) | Same as `xy1-46`. | Same. |

**2 cards.**

---

### NEW_TEST_REQUIRED — F-3 (Stance Change) + bench-targeting attack

| Card | Name | Ability | Attack | Notes |
|------|------|---------|--------|-------|
| `xy1-85` | Aegislash | Stance Change: swap this with Benched Aegislash. | Shadow Bullet [Metal, Colorless] 60 + 30 to 1 Benched Pokémon. | Ability needs F-3. Attack needs P-2. |
| `xy1-86` | Aegislash | Stance Change (same). | Phantom Force [Metal, Metal] 70: ignore W/R/effects (`ignoreWeaknessResistance = true`, already in ctx). | Ability needs F-3. Attack: `ctx.setIgnoreWeaknessResistance(true)` before pipeline — reuse existing flag. |

**2 cards, 1 new ability mechanic (F-3).**

---

### NEW_TEST_REQUIRED — F-4 + F-5 + P-6 + P-7 (Dialga-EX, multi-primitive)

| Card | Name | Attacks | Notes |
|------|------|---------|-------|
| `bw10-65` | Dialga-EX | Chrono Wind [Water, Metal] 100: opponent can't play Stadiums next turn (P-6, F-5). Full Metal Impact [Metal×3, Colorless] 150: can't use this attack next turn (P-7, F-4). | Two new state flags. |
| `bw10-99` | Dialga-EX (FA) | Same as `bw10-65`. | Same. |

**2 cards, 2 new state flags (F-4, F-5), 2 new primitives (P-6, P-7).**

---

### NEW_TEST_REQUIRED — F-2 + P-4 + P-5 (Palkia-EX, bench switch + energy return)

| Card | Name | Attacks | Notes |
|------|------|---------|-------|
| `bw10-66` | Palkia-EX | Suction Cup [Water, Colorless] 60: force opponent's chosen Benched to switch with Active (P-4). Space Beacon [Water, Water, Metal] 130: return 2 Water Energy to hand (P-5). | |
| `bw10-100` | Palkia-EX (FA) | Same as `bw10-66`. | Same. |

**2 cards, 2 new primitives (P-4, P-5).**

---

### IN_REVIEW RESOLVED — Batch 03 deferred cards now certifiable via F-2

| Card | Name | Previously blocked by | Resolution |
|------|------|----------------------|------------|
| `xy1-103` | Swellow | Drive Off: switch opponent's Benched with Active (attack-triggered) | P-4 |
| `bw10-11` | Genesect-EX | Red Signal: attach Plasma Energy → switch opponent's Benched with Active | P-4. Also needs Plasma Energy recognition (`EnergyType.SPECIAL` with Plasma subtype). |
| `bw10-97` | Genesect-EX (FA) | Same gap as `bw10-11`. | Same resolution. |

These three move from IN_REVIEW → CERTIFIED as a side-effect of implementing F-2 + P-4.

**3 IN_REVIEW → CERTIFIED.**

---

### Trainers/Items certifiable in this batch

Two Trainer cards in the BLOCKED list use attack-mechanics already available or new to this batch:

| Card | Name | Type | Mechanic | Notes |
|------|------|------|---------|-------|
| `bw10-81` | Iris | Supporter | +10 damage per Prize opponent has taken. | `ctx.getState().getOpponentPlayer().getPrizeTaken()` × 10 bonus. New primitive: `bonusDamagePerOpponentPrize(ctx, 10)`. |
| `bw10-101` | Iris (FA) | Supporter | Same as `bw10-81`. | Same. |

**2 Trainer cards, 1 new primitive (P-8 `bonusDamagePerOpponentPrize`).**
This is Iris's effect on attacks for the turn she's played — must be implemented as a `TrainerEffectStrategy` that sets a per-turn damage bonus flag in `GameState.PlayerState` (e.g., `bonusDamagePerPrizeTaken`), read by the damage calculation step.

Add to `GameState.PlayerState`:
```java
private int bonusDamagePerOpponentPrizeTaken; // cleared at end of turn
```

---

### IN_REVIEW (remains) — not resolvable this batch

| Card | Name | Blocking gap |
|------|------|--------------|
| `bw10-104` | Dusknoir | Sinister Hand: dual-target damage counter move. `secondTargetBenchIndex` in `AbilityContext` exists but the full move-counters flow is deferred. |
| `bw10-16` | Blastoise | Deluge: iterative energy attach. |
| `bw10-74` | Porygon-Z | Plasma Transfer: iterative energy reassignment. |
| `bw10-102` | Exeggcute | Propagation: ability from discard pile. |
| `xy1-93` | Aromatisse | Fairy Transfer: iterative energy reassignment. |

---

## Scope and Completion Boundary

Complete only when, for all named CERTIFIED-target cards:

- every promoted manifest entry is `CERTIFIED` with `textVerified`, `rulingVerified`,
  `currentRulesVerified` all `true`, and at least one `contractTest` and one `integrationTest`
  each naming a real, passing test method;
- `AttackAction` has `attackTargetBenchIndex` and `attackSecondTargetBenchIndex` fields,
  wired through `AttackContext`;
- all 26 existing `ActionDispatcherTest` call sites updated (null, null for new fields);
- F-1 (MEGA end-turn) wired and covered by test;
- F-3 (Stance Change) ability registered in `registerG16` and covered by test;
- F-4 (`lockedAttacksForNextTurn`) and F-5 (`cannotPlayStadiumNextTurn`) added to `GameState`,
  wired in `ActionDispatcher` and cleared by `TurnManager`;
- all 8 new primitives (P-1 through P-8) covered by at least one test each;
- a new `EffectsG16Test` class exists and all test methods pass;
- `CardCertificationManifestCoverageTest` passes with updated counts:
  - CERTIFIED: 134 + 17 (16 new + 3 IN_REVIEW resolved) = **151**
  - IN_REVIEW: 12 − 3 (resolved) = **9**
  - BLOCKED: 315 − 17 + 0 = **298**
- `mvn -f BE/pom.xml clean verify` passes.

Out of scope: Drifblim (Batch 07), Sigilyph (Batch 07), Fossil Items (Batch 07),
all `sv3pt5` cards (Batches 08–11), any card not named in this plan.

---

## Reference: New call sites summary

| Feature | File to modify | Where exactly |
|---------|---------------|---------------|
| F-1 MEGA end-turn | `ActionDispatcher.handleEvolve` | After `onEvolvePlayed` hook (H-G); before method return. |
| F-2 attack bench fields | `AttackAction.java` | Add 2 nullable `Integer` fields to record. |
| F-2 wiring | `ActionDispatcher.handleAttack` | Set `ctx.setAttackTargetBenchIndex(action.attackTargetBenchIndex())` etc. |
| F-3 Stance Change | `EffectRegistryFactory.registerG16` | New `AbilityStrategy` for `xy1-85` and `xy1-86`. |
| F-4 attack lock | `GameState` + `TurnManager` + `ActionDispatcher.handleAttack` | New map field; cleared at turn start; checked before attack pipeline. |
| F-5 stadium lock | `GameState.PlayerState` + `TurnManager` + `ActionDispatcher.handlePlayTrainer` | New boolean; cleared at turn start; checked for Stadium subtypes. |
| P-8 Iris | `GameState.PlayerState` + `TurnManager` + `DamageCalculationHandler` | New int field; set by `TrainerEffectStrategy` for Iris; read in damage calc. |
