# Batch 05: Abilities, Prevention, Immunity, and Triggered Effects — Implementation Plan

Date: 2026-06-08
Branch target: `feature/card-certification-batch-05`
Base branch: `feature/card-certification-batch-04`
Program position: item 6 of the Program Sequence in
`docs/superpowers/plans/2026-06-07-card-certification-foundation.md`
(Batch 04 delivered: 6/9 cards CERTIFIED — total certified pool: 116/461).

**Format: Lightweight** — see foundation plan §Batch Execution Formats.

---

## Batch 05 Result

**To be filled after execution.**

---

## Why these cards

All BLOCKED cards in the `xy1` and `bw10` manifests whose primary mechanic is an **Ability**
(including once-per-turn activated abilities, continuous passive abilities, and triggered abilities).
These are the mechanic family explicitly scoped to Batch 05 by the Program Sequence.

Two cards already registered in `registerG6` (`xy1-26` Delphox, `xy1-41` Greninja) are promoted
immediately as REUSE_AS_IS — their registry entries are correct; only tests and manifest evidence
are missing.

Four card families are explicitly deferred out of Batch 05 scope:
- `xy1-85` / `xy1-86` Aegislash (Stance Change) → Batch 06 (rule-box / MEGA Pokémon batch).
- `bw10-35` Drifblim (Drifting Balloon) → Batch 07 (attack cost modification not yet in engine).
- `bw10-41` Sigilyph (Toolbox) → Batch 07 (4-tool-per-Pokémon rule change).

---

## New PassiveEffect Hooks Required

Seven new default-no-op hooks must be added to `PassiveEffect.java` and wired into the call sites
listed below. All have default implementations so existing PassiveEffect implementations do not
break. Naming follows the existing convention in the interface.

| Hook ID | Signature | Call site | Notes |
|---------|-----------|-----------|-------|
| H-A | `void afterDamagedByAttack(PokemonInPlay pip, AttackContext ctx)` | `PostDamageEffectHandler` — after damage counters are applied, before KO check | Pip is the defender. Implementors may add counters to the attacker via `ctx.getAttacker()`. |
| H-B | `boolean preventsSpecialConditionsFor(PokemonInPlay holder, PokemonInPlay target, GameState state)` | `Primitives.applyStatusCondition` (or equivalent) — before applying a status to `target` | Iterate ALL of the target's player's in-play Pokémon passives. If any returns true for this (holder, target, state) pair, cancel the status application. |
| H-C | `boolean blocksOpponentSpecialEnergyAttach()` | Energy-attachment validator (RuleValidator / TurnManager attach-energy action) — checked for Active Pokémon passives of the CURRENT player's opponent | Returns true when this Pokémon's ability prevents the opponent from attaching Special Energy from hand. |
| H-D | `boolean ignoresDefenderResistance(AttackContext ctx)` | `DamageCalculationHandler` — before subtracting resistance | Checked on the **attacker's** Active Pokémon passives. If any returns true, skip resistance reduction entirely. |
| H-E | `boolean suppressesAllyWeakness(PokemonInPlay holder, PokemonInPlay target, GameState state)` | `DamageCalculationHandler` — before applying weakness multiplier | Iterate ALL of the **defender's player's** in-play Pokémon passives. If any returns true for this (holder, target, state), skip weakness multiplication. |
| H-F | `void onBenchPlayed(PokemonInPlay pip, GameState state, GameEventPublisher pub)` | Play-Pokémon-from-hand-to-bench action handler (wherever `playerState.getBench().add(pip)` is called during a "play Basic Pokémon" action) | Called once per Pokémon placement. |
| H-G | `void onEvolvePlayed(PokemonInPlay pip, GameState state, GameEventPublisher pub)` | Evolve-Pokémon action handler (wherever the evolution is applied to the in-play stack) | Called on the newly evolved Pokémon. |

Additionally, `AbilityContext` needs one new field:

| Field | Type | Use |
|-------|------|-----|
| `secondTargetBenchIndex` | `Integer` | Sinister Hand (bw10-104): source and destination Pokémon indices. -1/null = Active Pokémon side. Needed for IN_REVIEW documentation; not required for Batch 05 CERTIFIED cards. |

`AbilityContext` should be updated even though Sinister Hand stays IN_REVIEW, because it is needed
to properly document the blocking gap and will be reused in a future batch.

---

## Inline Card Audit

Pre-implementation verdicts for all 26 named Batch 05 cards plus 8 IN_REVIEW, derived from
`EffectRegistryFactory.java` and manifest JSONs.

### REUSE_AS_IS — registry present, tests and manifest evidence only

| Card | Name | Ability | Basis |
|------|------|---------|-------|
| `xy1-26` | Delphox | Mystical Fire | `registerG6` entry present: draw cards until hand size = 6. No existing test. New tests go in `EffectsG6Test` (or a new `EffectsG15Test`). Manifest evidence: `contractTests` + `integrationTests` pointing to the new test methods. |
| `xy1-41` | Greninja | Water Shuriken | `registerG6` entry present: discard 1 Water Energy from hand → 3 damage counters on 1 opponent Pokémon (`targetBenchIndex` already wired in `AbilityContext`). No existing test. Same test file. |

**2 REUSE_AS_IS.** No engine changes. Tests + manifest updates only.

---

### NEW_TEST_REQUIRED — uses existing PassiveEffect hooks

| Card | Name | Ability | Hook used | Implementation notes |
|------|------|---------|-----------|----------------------|
| `xy1-44` | Voltorb | Destiny Burst | `onKnockoutByOpponentAttack` (Batch 04) | When this Pokémon is KO'd by opponent's attack: flip coin, if heads place 5 damage counters on the Pokémon that KO'd it. Register via `registerG15` as `registerPassive`. Coin-flip via `CoinFlipper` — needs `state` only, not `AttackContext`; the hook receives `pip` and `state` so access the winner's active Pokémon from `state.getCurrentPlayerId()`. |
| `bw10-20` | Suicune | Safeguard | `immuneToAttack` (Batch 04) | Prevent all effects of attacks, including damage, done to this Pokémon by EX Pokémon. Check `ctx.getAttacker().getCard() instanceof PokemonCard pc && pc.isEx()`. Register as `registerPassive("bw10-20", …)`. |

**2 NEW_TEST_REQUIRED (no new hooks).**

---

### NEW_TEST_REQUIRED — new PassiveEffect hooks (prevention / immunity passives)

| Card | Name | Ability | Hook used | Implementation notes |
|------|------|---------|-----------|----------------------|
| `xy1-14` | Chesnaught | Spiky Shield | H-A `afterDamagedByAttack` | If this Pokémon is Active and is damaged by opponent's attack, put 3 damage counters on the attacking Pokémon. Condition: `pip == defender && pip is Active`. Via `ctx.getAttacker().setDamageCounters(+3)`. Register as `registerPassive`. |
| `xy1-95` | Slurpuff | Sweet Veil | H-B `preventsSpecialConditionsFor` | Prevent all special conditions applied to each of YOUR Pokémon that has any **Fairy Energy** attached. The holder (`xy1-95` Slurpuff) must be in play (Active or Bench). Check: `target.getAttachedEnergies()` contains a card with `name.contains("Fairy")`. Register as `registerPassive`. |
| `bw10-9` | Virizion-EX | Verdant Wind | H-B `preventsSpecialConditionsFor` | Same mechanic as Sweet Veil but gates on **Grass Energy**. Register as `registerPassive("bw10-9", …)`. |
| `bw10-96` | Virizion-EX (FA) | Verdant Wind | H-B `preventsSpecialConditionsFor` | Full-art reprint of `bw10-9`. Identical implementation — same anonymous class. Register as `registerPassive("bw10-96", …)`. |
| `bw10-23` | Froslass | Cursed Glare | H-C `blocksOpponentSpecialEnergyAttach` | As long as this Pokémon is your **Active** Pokémon, your opponent can't attach Special Energy from hand. Condition: `pip` must be Active (checked at call site or in the hook: `state.currentPlayerOf(pip).getActivePokemon() == pip`). Register as `registerPassive`. |
| `bw10-49` | Machamp | Badge of Discipline | H-D `ignoresDefenderResistance` | As long as this Pokémon is your Active Pokémon, your Pokémon's attacks are unaffected by the opponent's Resistance. Condition: `ctx.getAttacker().getCard().getId().equals("bw10-49")` or just always return true (it's on the Active attacker, so the call site already gates on Active attacker passives). Register as `registerPassive`. |
| `bw10-37` | Mesprit | Mental Shroud | H-E `suppressesAllyWeakness` | As long as both Uxie **and** Azelf are somewhere in play, all of your Pokémon have no Weakness. Check: both the opponent's AND the current player's in-play Pokémon lists for a card named "Uxie" and a card named "Azelf". "Somewhere in play" means Active or Bench. Register as `registerPassive("bw10-37", …)`. |

**7 NEW_TEST_REQUIRED (hooks H-A through H-E).**

---

### NEW_TEST_REQUIRED — placement-triggered abilities (new hooks H-F, H-G)

| Card | Name | Ability | Hook | Implementation notes |
|------|------|---------|------|----------------------|
| `bw10-60` | Jirachi-EX | Stellar Guidance | H-F `onBenchPlayed` | When you play this Pokémon from hand onto your Bench, you may search your deck for a Supporter card → hand, shuffle. Implementation: filter deck for Supporters (`c.getSupertype().equals("Trainer") && c.getSubtypes().contains("Supporter")`), emit a `PendingDecision("SEARCH_SUPPORTER", ...)` with the list of options. Register as `registerPassive("bw10-60", …)`. |
| `bw10-98` | Jirachi-EX (FA) | Stellar Guidance | H-F `onBenchPlayed` | Full-art reprint of `bw10-60`. Identical implementation. Register as `registerPassive("bw10-98", …)`. |
| `bw10-64` | Salamence | Breakwing | H-G `onEvolvePlayed` | When you play this card to evolve, you may have your opponent discard all Pokémon Tool cards from their Pokémon. Implementation: iterate all opponent Pokémon (Active + Bench), remove any attached Tool and move it to opponent's discard pile. Register as `registerPassive("bw10-64", …)`. |

**3 NEW_TEST_REQUIRED (hooks H-F, H-G).**

---

### NEW_TEST_REQUIRED — once-per-turn activated abilities (new registerG15 entries)

| Card | Name | Ability | Implementation notes |
|------|------|---------|----------------------|
| `bw10-3` | Lileep | Prehistoric Call | Once per turn: put ALL cards from your discard pile on the **bottom** of your deck (in any order). `registerAbility("bw10-3", ctx -> { … shuffle discard to bottom … })`. Exact order is player-chosen — emit a `PendingDecision` of type `"ORDER_DISCARD_TO_DECK_BOTTOM"` with all discard card IDs as options, or implement as a simple shuffle to bottom if player order is not required by the rules. |
| `bw10-27` | Tirtouga | Prehistoric Call | Identical mechanic to `bw10-3`. Reuse the same `AbilityStrategy` lambda. Register as `registerAbility("bw10-27", sameStrategy)`. |
| `bw10-53` | Archen | Prehistoric Call | Identical mechanic. Same strategy. Register as `registerAbility("bw10-53", sameStrategy)`. |
| `bw10-2` | Masquerain | Tool Reversal | Once per turn: return a Pokémon Tool attached to one of YOUR Pokémon to your hand. `targetBenchIndex` in `AbilityContext` identifies which of your Pokémon to strip the Tool from (-1/null = Active). Remove the attached Tool card and add to current player's hand. Throw if target Pokémon has no Tool attached. |

**4 NEW_TEST_REQUIRED (G15 ability registrations).**

All four go into a new `registerG15(EffectRegistry r)` group in `EffectRegistryFactory`, and into a new `EffectsG15Test` class. Prehistoric Call shares one strategy instance; test it once and reference the same instance from all three `registerAbility` calls.

---

### IN_REVIEW — blocked by documented engine gaps

These cards are named in this batch, will be set to `IN_REVIEW` in the manifest, and may not be
promoted to `CERTIFIED` until the blocking gap is resolved in a future batch.

| Card | Name | Ability | Blocking gap |
|------|------|---------|--------------|
| `xy1-103` | Swellow | Drive Off | Opponent's Active switches with a chosen Benched Pokémon. Requires `targetBenchIndex` in `AttackAction` for attack-triggered bench selection — carried from Batch 03. |
| `bw10-11` | Genesect-EX | Red Signal | Attach a Plasma Energy from hand → switch one of opponent's Benched Pokémon with their Active. Requires `targetBenchIndex` in `AttackAction` — carried from Batch 03. |
| `bw10-97` | Genesect-EX (FA) | Red Signal | Full-art reprint of `bw10-11`. Same gap. |
| `bw10-102` | Exeggcute | Propagation | "Once per turn, put this Pokémon from your **discard pile** into your hand." Activating an ability from the discard pile requires a new action type (e.g., `USE_ABILITY_FROM_DISCARD`) that is not yet in the engine. |
| `bw10-104` | Dusknoir | Sinister Hand | "Move 1 damage counter from 1 of your opponent's Pokémon to another of your opponent's Pokémon." Requires two separate target indices (source + destination) in `AbilityContext`. `secondTargetBenchIndex` is being added this batch but the full action-resolution flow for moving damage counters is deferred. |
| `xy1-93` | Aromatisse | Fairy Transfer | "Move any number of Fairy Energy cards attached to your Pokémon to your other Pokémon." Iterative energy reassignment requires either a multi-step `PendingDecision` loop (pick source Pokémon, pick target Pokémon, repeat) or a dedicated energy-reassignment action type — neither is in the engine. |
| `bw10-16` | Blastoise | Deluge | "Attach any number of Water Energy cards from your hand to your Pokémon." Bypasses the one-energy-per-turn rule; requires iterative attachment UI and engine support — same gap as Fairy Transfer. |
| `bw10-74` | Porygon-Z | Plasma Transfer | "Move any number of Plasma Energy cards between your Pokémon." Same iterative energy reassignment gap. |

**8 IN_REVIEW.** After this batch IN_REVIEW total = 4 (prior) + 8 (new) − 0 (none resolved) = **12**.

The `CardCertificationManifestCoverageTest` hardcoded counts must be updated to reflect the new
CERTIFIED / IN_REVIEW / BLOCKED counts when the manifest is committed.

---

## Scope and Completion Boundary

Complete only when, for all 26 named CERTIFIED-target cards:

- every manifest entry is `CERTIFIED` **or** documented as `IN_REVIEW` with the specific
  unresolved gap recorded;
- `evidence.textVerified`, `rulingVerified`, `currentRulesVerified` are `true` for every
  promoted entry;
- `evidence.contractTests` and `evidence.integrationTests` each name at least one real, passing
  test — reused or new;
- the 7 new `PassiveEffect` hooks are present with default no-op implementations and all existing
  `PassiveEffect` implementations still compile and pass;
- `AbilityContext` gains the `secondTargetBenchIndex` field with a null default;
- all new call sites (PostDamageEffectHandler, DamageCalculationHandler, energy-attachment
  validator, play-to-bench handler, evolve handler) are wired and covered by at least one test
  each;
- `EffectsG15Test` exists and all new test methods pass;
- `CardCertificationManifestCoverageTest` passes with updated CERTIFIED/IN_REVIEW/BLOCKED counts;
- the Batch 04 certified pool (116 cards) still starts and plays a full game — this batch must
  not regress it;
- `mvn -f BE/pom.xml clean verify` passes.

Out of scope: Aegislash Stance Change (`xy1-85`, `xy1-86`, Batch 06), Drifting Balloon
(`bw10-35`, Batch 07), Toolbox (`bw10-41`, Batch 07), rule-box Pokémon EX certification
(Batch 06), bench-targeting engine gap resolution (engine work item carried from Batch 03), and
any card not in the 26 named above.

Test count guardrail: if new test methods exceed 30 across all G-test files, switch to full
format retroactively.

---

## Reference: New hook call sites summary

| Hook | File to modify | Where exactly |
|------|---------------|---------------|
| H-A `afterDamagedByAttack` | `PostDamageEffectHandler.java` | After `defender.setDamageCounters(…)` and before the KO-check block. Iterate `registry.forPassive(defenderCardId)` and invoke if present. |
| H-B `preventsSpecialConditionsFor` | `Primitives.java` (or `StatusEffectManager`) | In `applyStatusCondition(target, status, state)`: iterate ALL in-play Pokémon of the target's player; for each that has a passive, check `preventsSpecialConditionsFor(holder, target, state)`; if any returns true, skip. |
| H-C `blocksOpponentSpecialEnergyAttach` | Energy-attach action handler (TurnManager or RuleValidator `canAttachEnergy`) | Check the **current player's** Active Pokémon passive. If any returns true, throw `RuleViolationException` for Special Energy attachments by the OPPONENT. Verify correct player perspective. |
| H-D `ignoresDefenderResistance` | `DamageCalculationHandler.java` | Before the resistance-subtraction step. Check attacker's Active Pokémon passive. If any returns true, skip resistance reduction. |
| H-E `suppressesAllyWeakness` | `DamageCalculationHandler.java` | Before the weakness-multiplication step. Iterate ALL Pokémon of the defender's player; for each passive, call `suppressesAllyWeakness(holder, defender, state)`; if any returns true, skip weakness. Note: the existing Shadow Circle stadium check also suppresses weakness — coordinate so both paths work. |
| H-F `onBenchPlayed` | Play-Basic-Pokémon action handler | Immediately after the new Pokémon is added to the bench. Look up `registry.forPassive(cardId)` and invoke. |
| H-G `onEvolvePlayed` | Evolve-Pokémon action handler | After the evolution is complete (card placed on stack). Look up and invoke. |
