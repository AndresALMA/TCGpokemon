# Batch 02: OLA 0–2 Reconciliation — Implementation Plan

Date: 2026-06-08
Branch target: `feature/card-certification-batch-02`
Program position: item 3 of the Program Sequence in
`docs/superpowers/plans/2026-06-07-card-certification-foundation.md`
(Batch 01 merged into `feature/docs-modern-set-expansion` as `4d6b16d`).

## Batch 02 Result

Completed on 2026-06-08. 39/40 named cards promoted to `CERTIFIED`; 1 card
(`bw10-50` Machamp) remains `BLOCKED` with the unresolved gap documented.

**Promoted (39):** bw10-7, bw10-12, bw10-14, bw10-15, bw10-18, bw10-21,
bw10-30, bw10-32, bw10-39, bw10-43, bw10-55, bw10-57, bw10-58, bw10-61
(Escavalier, absorbed from bw10-22 reconciliation), bw10-63, bw10-68,
bw10-73, bw10-75, xy1-13, xy1-33, xy1-43, xy1-50, xy1-70, xy1-79, xy1-81,
xy1-97, xy1-100, xy1-114, xy1-115, xy1-116, xy1-118, xy1-120, xy1-121,
xy1-123, xy1-144, xy1-146, bw10-83, bw10-84, bw10-88.

**Stayed BLOCKED (1):** `bw10-50` Machamp — "Knock Off" (`discardRandomOpponentHand`)
registered and evidenced in `EffectsG10Test.knockOff_*`; "Reinforced Lariat"
(+40 if a Pokémon Tool attached) requires a new Tool-attachment-conditional-bonus-damage
primitive not yet in the engine — deferred to Batch 04 (Tools/Stadiums).

**Key bugs fixed this batch:**
- 16 bw10 cards had no seeded `attacks` rows (sync-pipeline dependency in
  test/CI) — resolved by V27–V30 migrations
- 5 bw10 cards had wrong-identity V6 placeholder data — corrected by V26/V28
- 2 registry key typos (`"Thunderwave"` → `"Thunder Wave"`, `"Bubblebeam"` →
  `"Bubble Beam"`) — fixed directly in `EffectRegistryFactory`
- Pokémon Catcher (`bw10-83`): coin-flip gate removed (BW-era printing is
  unconditional; coin-flip is XY-era errata only)
- Silver Bangle (`bw10-88`): bearer-is-EX guard added (bonus excluded when
  attacker itself is Pokémon-EX, per printed text)
- Evosoda (`xy1-116`): replaced `SEARCH_POKEMON` (deck→hand) with new
  `EVOLVE_FROM_DECK` pending-decision that places the evolution directly
  onto a matching in-play Pokémon and counts as evolving

**Manifest counts after this batch:** 78 `CERTIFIED` (39 Batch 01 + 39 Batch 02),
383 `BLOCKED`.

Verification:

- `mvn -f BE/pom.xml clean verify` — all tests pass (see Task 8 run)
- `node scripts/audit-card-certification-baseline.mjs --check`

**Goal:** Reconcile and certify only the cards whose effects were actually
delivered by the three named OLA commits (`b2c0220` "OLA 0", `c4d3f53`
"OLA 1", `f1ccc9f` "OLA 2") — inspect each one against official text, current
rulings, and errata; retain correct work as evidence, fix the approximations
the foundation plan already flagged (e.g. Evosoda), and promote to `CERTIFIED`
only the cards that pass. Cards that fail reconciliation stay `IN_REVIEW` or
revert to `BLOCKED`, never `CERTIFIED` on partial evidence.

## Why 40 cards, not the 121-card baseline pool

`docs/card-certification/2026-06-07-implementation-baseline.json` flags 121
cards as `IMPLEMENTED_NOT_CERTIFIED` or `PARTIALLY_IMPLEMENTED`, but only **41**
of them carry a `sourceCommits` entry pointing at `b2c0220`, `c4d3f53`, or
`f1ccc9f` — the literal definition of "OLA 0-2 work" in the foundation plan's
Program Sequence (item 3). One of those 41, `xy1-31` Shellder, is already
`CERTIFIED` from Batch 01. That leaves **40 named candidates** for this batch.

The other ~81 baseline candidates were implemented by earlier effect groups
(G1–G9, pre-OLA) or have no dedicated mechanic test at all (28 cards, mostly
search/draw/recovery/status candidates). They belong to later Program Sequence
items by mechanic (Batch 03 search/draw/discard/recovery/switching/status,
Batch 04 Tools/Stadiums/continuous effects, Batch 05 Abilities/triggered
effects, etc.) — pulling them into Batch 02 would be PHASEGUARD scope creep
disguised as "finishing the baseline." If reconciliation work here surfaces a
clean opportunity to certify one of them as a side effect of a shared fixture,
flag it for the programmer instead of silently expanding scope.

## Token-budget approach (read before starting any task)

Batch 01 spent a large share of its budget writing one bespoke contract test
and one bespoke integration scenario per card (39× each). Batch 02 must not
repeat that:

1. **Audit once, fix once.** Task 1 is a single consolidated reconciliation
   pass across all 40 cards that produces a written verdict per card
   (`REUSE_AS_IS` / `FIX_REQUIRED` / `REWRITE_REQUIRED` + the specific mismatch
   if any). Later tasks execute against that ledger — they do not re-derive
   "is this correct?" from scratch per card.
2. **Patch, don't rewrite.** `EffectsG10Test`, `EffectsG11Test`, `EffectsG9Test`,
   `EffectsG12Test`, `TrainerG10Test`, `TrainerG12Test`, and
   `EngineExtensionsOla1Test` already cover most of these 40 cards. Where the
   ledger says `REUSE_AS_IS`, name the existing test as evidence in the
   manifest and move on — do not add a parallel test. Where it says
   `FIX_REQUIRED`, edit the specific assertion/fixture in place. Reserve new
   test files for genuine gaps (`REWRITE_REQUIRED` or no prior coverage).
3. **One shared fixture per cluster, not per card.** Group the 40 into the
   four clusters below; each cluster shares deck/turn/board fixtures across its
   cards in a single parameterized test, the same way `EffectsG10Test` already
   parameterizes across its existing cases.
4. **One consolidated integration pass.** Task 6 adds scenarios only for
   mechanics that the existing OLA integration coverage doesn't already
   exercise end-to-end — it does not re-run 40 individual full-game scenarios.

## Scope and completion boundary

Complete only when, for all 40 named cards below:

- the manifest entry status is `CERTIFIED` **or** the card is documented as
  staying `IN_REVIEW`/`BLOCKED` with the specific unresolved mismatch (a card
  that fails reconciliation is a valid batch outcome — silently certifying it
  is not);
- `evidence.textVerified`, `rulingVerified`, `currentRulesVerified` are `true`
  for every promoted entry;
- `evidence.contractTests` and `evidence.integrationTests` each name at least
  one real, passing test — reused or new;
- the Evosoda (`xy1-116`) search-vs-direct-play mismatch named in
  `docs/card-certification/README.md` is corrected (or the card is left
  `IN_REVIEW` with that gap documented — not certified with the bug intact);
- `CardCertificationManifestCoverageTest` and certification CI gates pass with
  these entries updated and no other manifest entry changed as a side effect;
- the existing certified-only legal deck (Batch 01's 12-card pool) still
  starts and plays a full game — this batch must not regress it.

Out of scope: the other ~81 baseline candidates (see above), and any new
primitive not already exercised by OLA 0–2 (those belong to Batches 03–07 by
mechanic).

## Exact Card List (40)

### Cluster A — bw10 OLA 0 vanilla/effect attacks (18)

Implemented by `b2c0220`; covered by `EffectsG10Test`.

| Card ID | Name | Attack(s) / mechanic | Known concern to verify |
|---|---|---|---|
| `bw10-7` | Shelmet | Yawn (sleep-next-turn) | sleep timing vs. printed text |
| `bw10-12` | Larvesta | Ember (self-damage?) | check for burn vs. self-damage confusion |
| `bw10-14` | Squirtle | Bubble (may paralyze, coin flip) | coin-flip + paralysis wiring |
| `bw10-15` | Wartortle | Bubble; Double Spin | dual-attack registry scoping |
| `bw10-18` | Remoraid | Bubblebeam (coin flip) | — |
| `bw10-21` | Snorunt | Powder Snow (coin flip, paralyze) | — |
| `bw10-30` | Kyurem-EX | Outrage; Giga Frost | EX rule-box interactions, scaling damage |
| `bw10-32` | Eelektrik | Thunderwave (paralysis) | — |
| `bw10-39` | Munna | Focused Wish (heal) | heal amount vs. printed text |
| `bw10-43` | Duosion | Focused Wish (heal) | shared registry entry with `bw10-39` — confirm not name-collision-matched |
| `bw10-50` | Machamp | (no registry entry — `PARTIALLY_IMPLEMENTED`) | confirm whether an effect is even printed; may be `NO_SPECIAL_EFFECT_EXPECTED` miscategorized |
| `bw10-55` | Houndour | Ambush (bench damage?) | — |
| `bw10-57` | Aron | Iron Head (coin flip) | — |
| `bw10-58` | Lairon | Iron Head (coin flip) | shared registry entry with `bw10-57` |
| `bw10-63` | Shelgon | Knock Away (switch defending Pokémon) | switch-target selection correctness |
| `bw10-68` | Fraxure | Paralyzing Gaze (coin flip, paralyze) | — |
| `bw10-73` | Porygon2 | Destructive Beam (discard energy) | discard-source correctness (attacker vs. defender) |
| `bw10-75` | Teddiursa | Fury Swipes (multi coin flip) | flip count vs. printed text |

### Cluster B — OLA 1 special-mechanic attacks (7)

Implemented by `c4d3f53` ("new Primitives: burn, ignoreResistance,
bench-scale, cantUseThisAttackNextTurn"); covered by `EffectsG11Test` /
`EngineExtensionsOla1Test` (and `bw10-61`/`bw10-50` overlap with Cluster A's
`EffectsG10Test`).

> **Reconciliation deviation (audited during Task 1, user-approved):** the
> registry entry for "Slashing Strike" (`cantUseThisAttackNextTurn`,
> registered by `c4d3f53`) was mis-attributed to `bw10-22` (Glalie — whose
> real attacks are Powder Snow / Reflect Energy, neither matching). The
> attack "Slashing Strike [Metal, Colorless, Colorless] 80" actually
> belongs to `bw10-61` (Escavalier), which had zero registry entries
> (`assessment: NO_IMPLEMENTATION_EVIDENCE`). Per the user's decision, the
> registry's `cardId` was corrected from `bw10-22` → `bw10-61` (minimal
> fix — move the existing registration to the correct card) in
> `EffectRegistryFactory.java` and `EffectsG11Test.java` (damage value also
> corrected 60 → 80 to match the printed attack). `bw10-22` Glalie is swapped
> out of this batch's certifiable set and **stays BLOCKED** — its real
> attacks (sleep / move-energy mechanics) belong to a later batch per
> PHASEGUARD. The table below reflects the corrected set (`bw10-61` replaces
> `bw10-22`, count remains 7/40).

| Card ID | Name | Attack / primitive exercised | Known concern to verify |
|---|---|---|---|
| `bw10-61` | Escavalier | Slashing Strike (`cantUseThisAttackNextTurn`) | registry mis-attribution corrected from `bw10-22` (Glalie) → `bw10-61` (Escavalier); verify lockout wiring against printed text |
| `xy1-43` | Raichu | Thunderbolt; Circle Circuit | `ignoreResistance` / scaling wiring |
| `xy1-50` | Grumpig | Psybeam (confusion, coin flip) | overlaps `EffectsG1/G2/G9` registrations — verify a single source of truth, no double-registration |
| `xy1-79` | Yveltal-EX | Evil Ball | `bench-scale` damage formula vs. printed text |
| `xy1-144` | Yveltal-EX | Evil Ball | reprint of `xy1-79` — separate manifest entry, same mechanic evidence reusable per design's reprint rule |
| `xy1-97` | Xerneas-EX | X Blast | `cantUseThisAttackNextTurn` lockout wiring |
| `xy1-146` | Xerneas-EX | X Blast | reprint of `xy1-97` |

### Cluster C — xy1 OLA 0 self-damage / coin-flip / passive attacks (6)

Implemented by `b2c0220`; covered by `EffectsG9Test`.

| Card ID | Name | Attack / mechanic | Known concern to verify |
|---|---|---|---|
| `xy1-13` | Quilladin | Wood Hammer (self-damage recoil) | recoil amount vs. printed text |
| `xy1-33` | Staryu | Reckless Charge (self-damage) | shares `Reckless Charge` registration with certified `xy1-31` Shellder — confirm both resolve correctly per-card |
| `xy1-70` | Krokorok | Crunch (coin flip, discard) | — |
| `xy1-81` | Pawniard | Cut Down | mechanic vs. printed text |
| `xy1-100` | Tauros | Seething Anger; Take Down (self-damage) | dual-attack scoping |
| `xy1-114` | Furfrou | Energy Cutoff (attack); passive ability | passive registration correctness — overlaps `EffectsG8Test` |

### Cluster D — Trainers, Tools, and passives (9)

Implemented by `b2c0220` (bw10 Supporters/Items), `f1ccc9f` ("OLA 2 — ...
Trainers G12"), and one Tool from `f1ccc9f`.

| Card ID | Name | Type | Known concern to verify |
|---|---|---|---|
| `bw10-83` | Pokémon Catcher | Item | switch-active-from-bench targeting and coin-flip-to-play rule |
| `bw10-84` | Professor Juniper | Supporter | discard-hand-then-draw count vs. printed text |
| `bw10-88` | Silver Bangle | Tool (passive damage boost vs. EX) | conditional boost trigger |
| `xy1-115` | Cassius | Supporter | search/shuffle effect correctness |
| `xy1-116` | **Evosoda** | Item | **known mismatch — searches Evolution to hand instead of placing it directly onto an in-play Pokémon (per `docs/card-certification/README.md`); must be fixed, not certified as-is** |
| `xy1-118` | Great Ball | Item | search-and-reveal mechanics |
| `xy1-120` | Max Revive | Item | discard-cost + return-from-discard-to-active wiring |
| `xy1-121` | Muscle Band | Tool (passive damage boost) | "Pokémon-EX" conditionality vs. printed text |
| `xy1-123` | Professor's Letter | Item | search-to-hand count and card-type filter |

## Task 0: Create An Isolated Implementation Worktree

```powershell
git worktree add .worktrees/card-certification-batch-02 -b feature/card-certification-batch-02
mvn -f BE/pom.xml test
npm.cmd --prefix FE run build
```

Record the baseline test count before changing anything (must include the 39
Batch 01 certifications and the existing OLA 0–2 effect-group tests).

## Task 1: Build The Reconciliation Ledger (single consolidated audit)

**Files:** Create `docs/card-certification/2026-06-08-batch-02-reconciliation-ledger.md`
(or `.json` if a machine-readable form helps later automation — pick one, do
not produce both).

For each of the 40 cards, in one pass, record:

- the printed text (from `source.printedText` in the manifest — already
  captured verbatim);
- the current ruling / errata status (cite the source, per GAME RULES
  ACCURACY);
- the existing implementation's behavior (read the registry entry + the named
  test's assertions — do not re-run the game manually per card);
- a verdict: `REUSE_AS_IS`, `FIX_REQUIRED` (name the exact mismatch), or
  `REWRITE_REQUIRED` (name why the existing approach can't be patched);
- for `bw10-50` Machamp specifically: resolve whether it has *any* printed
  effect — if not, it should be re-flagged `NO_SPECIAL_EFFECT_EXPECTED` and
  routed toward the fixed-damage path (Batch 01's pattern), not toward
  effect-registry reconciliation.

This ledger is the single source of "what's wrong and where" for every later
task — it replaces re-deriving correctness card-by-card inside Tasks 2–5.
Expected verdict mix based on the foundation plan's own assessment ("retain
correct work, correct approximations, certify only complete cards"): most of
Cluster A/B/C should land `REUSE_AS_IS` or small `FIX_REQUIRED` patches;
`xy1-116` Evosoda is already known to be `FIX_REQUIRED` (or `REWRITE_REQUIRED`
if the search-based architecture can't represent "place directly into play").

## Task 2: Reconcile Cluster A — bw10 OLA 0 Attacks (18 cards)

**Files:** `BE/src/test/java/ar/edu/utn/frc/tup/piii/engine/effects/EffectsG10Test.java`
(extend in place); new shared fixtures only if the existing ones can't cover a
`FIX_REQUIRED` case.

Working from the Task 1 ledger:

- `REUSE_AS_IS` cards: name the existing `EffectsG10Test` case(s) as contract
  evidence in the manifest. No code change.
- `FIX_REQUIRED` cards: patch the specific assertion or registry entry (TDD:
  red against the corrected expectation, then green). Common risk to check
  across this cluster — shared registry entries (`Focused Wish` on
  `bw10-39`/`bw10-43`, `Iron Head` on `bw10-57`/`bw10-58`) must resolve by
  `cardId`/printing, not by name collision.
- `bw10-50` Machamp: route per the Task 1 verdict — either a fixed-damage
  contract case (reuse Batch 01's generic-damage evidence) or a
  `NO_SPECIAL_EFFECT_EXPECTED` manifest correction with a note explaining the
  baseline miscategorization.

## Task 3: Reconcile Cluster B — OLA 1 Special-Mechanic Attacks (7 cards)

**Files:** `BE/src/test/java/ar/edu/utn/frc/tup/piii/engine/effects/EffectsG11Test.java`
and `EngineExtensionsOla1Test.java` (extend in place).

This cluster carries the highest mechanical risk — `burn`, `ignoreResistance`,
`bench-scale`, and `cantUseThisAttackNextTurn` are the newest primitives and
the most likely to have approximation gaps. For each card:

- verify the primitive's exact formula/duration against printed text and
  current rulings (e.g. does `bench-scale` count "Pokémon" or "Benched
  Pokémon," is `cantUseThisAttackNextTurn` cleared at the correct phase);
- `xy1-79`/`xy1-144` (Yveltal-EX Evil Ball reprints) and `xy1-97`/`xy1-146`
  (Xerneas-EX X Blast reprints) share mechanic evidence — one shared primitive
  test plus one identifiable manifest entry per printing, per the design's
  reprint rule; do not write the mechanic test twice;
- `xy1-50` Grumpig: confirm there is exactly one registration backing it
  (the ledger should show it referenced from G1/G2/G9/G11 tests — resolve
  whether that's legitimate layered coverage or duplicate registration before
  certifying).

## Task 4: Reconcile Cluster C — xy1 OLA 0 Self-Damage/Coin-Flip Attacks (6 cards)

**Files:** `BE/src/test/java/ar/edu/utn/frc/tup/piii/engine/effects/EffectsG9Test.java`
(extend in place).

- `xy1-33` Staryu and certified `xy1-31` Shellder share a `Reckless Charge`
  registration — add a regression case proving both cards resolve their own
  printed damage/recoil independently (cardId-scoped, not name-scoped), since
  this is exactly the kind of collision Batch 01's Task 2 warned about;
- `xy1-114` Furfrou mixes an attack and a passive — confirm the passive is
  certified through this card's manifest entry too (don't split evidence
  across an attack-only review).

## Task 5: Reconcile Cluster D — Trainers, Tools, Passives (9 cards)

**Files:** `BE/src/test/java/ar/edu/utn/frc/tup/piii/engine/effects/TrainerG10Test.java`,
`TrainerG12Test.java`, `EffectsG12Test.java` (extend in place); likely new
test code only for the Evosoda fix.

- Fix `xy1-116` Evosoda first (TDD: write the failing "places Evolution
  directly into play" case, then implement it) — this is the named example in
  the foundation plan and must not ship as `CERTIFIED` with the search-based
  approximation;
- `bw10-88` Silver Bangle and `xy1-121` Muscle Band are both conditional
  damage-boost Tools — verify their trigger conditions independently (one
  targets EX broadly, the other a narrower subset per errata, if applicable);
- for the remaining Items/Supporters, confirm search/shuffle/discard/draw
  counts match printed text exactly — these are the mechanics Batch 03
  inherits, so a precise reconciliation here reduces rework there.

## Task 6: Consolidated Integration Coverage

**Files:** new `BE/src/test/java/ar/edu/utn/frc/tup/piii/integration/Batch02IntegrationTest.java`
(or extend an existing OLA integration suite if one already exercises these
mechanics end-to-end — check before creating a new file).

Per the design's "integrated game test" requirement, every promoted card needs
at least one real end-to-end scenario — but group by **mechanic**, not by
card, reusing turn/board fixtures:

- one scenario per primitive family (sleep/paralysis/confusion coin-flip
  attacks, self-damage attacks, bench-scale/ignoreResistance/burn/lockout, the
  Evosoda fix, Pokémon Catcher + Professor Juniper + the Item search/draw
  group, the two Tools);
- each scenario must name every `cardId` it certifies, so the manifest can
  cite one shared scenario as evidence for several cards (same evidentiary bar
  as Batch 01's reprint handling, applied across a cluster instead of within
  one printing).

This is the step most likely to blow the token budget if done per-card —
group aggressively, but never produce a scenario that can't name its certified
`cardId`s individually.

## Task 7: Promote Reconciled Entries

**Files:** `BE/src/main/resources/card-certification/{xy1,bw10,sv3pt5}.json`
manifests (or wherever Batch 01 wrote its promotions — follow that pattern).

- Promote every card whose ledger verdict resolved cleanly (after Tasks 2–5
  fixes) to `CERTIFIED`, with `evidence` naming the reused/patched/new tests;
- leave any card whose mismatch couldn't be resolved within this batch's
  budget at `IN_REVIEW`, with the specific open question recorded — do not
  force a `CERTIFIED` to hit a card-count target;
- run `CardCertificationManifestCoverageTest` and
  `node scripts/audit-card-certification-baseline.mjs --check` to confirm no
  other entry moved as a side effect.

## Task 8: Update The Aggregate Report And Close The Batch

**Files:** wherever Batch 01 published its aggregate report/summary.

- Record the final count (e.g. "N/40 promoted to CERTIFIED, M left IN_REVIEW
  with documented gaps");
- update this plan's header with a "Batch 02 Result" section mirroring Batch
  01's, including the final certified-only deck/legality check if the newly
  certified pool changes what's buildable;
- confirm `mvn -f BE/pom.xml clean verify` and the FE build/test suite pass
  on the full merged state before opening the PR.
