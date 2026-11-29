# Batch 03: Status Conditions, Search/Draw/Discard/Recovery, and Switching Mechanics — Implementation Plan

Date: 2026-06-08  
Branch target: `feature/card-certification-batch-03`  
Base branch: `feature/card-certification-batch-02`  
Program position: item 4 of the Program Sequence in
`docs/superpowers/plans/2026-06-07-card-certification-foundation.md`
(Batch 02 delivered: 39/40 OLA 0-2 cards CERTIFIED — total certified pool: 78/461).

## Batch 03 Result

Completed: 2026-06-08  
**32/35 cards promoted to CERTIFIED** — total certified pool: **110/461**  
**3/35 cards left IN_REVIEW** with documented engine gaps:

| Card | Issue |
|---|---|
| xy1-8 Volbeat (Luring Glow) | Attack-triggered gust needs `targetBenchIndex` in `AttackAction` record |
| xy1-89 Wigglytuff (Gather Energy) | "Attach to any of your Pokémon" needs bench-targeting from `AttackContext` |
| bw10-1 Surskit (Sweet Scent) | "Heal 1 of your Pokémon" needs bench-targeting from `AttackContext` |

Mechanic families **fully covered** by this batch: Poison, Paralysis (coin-flip gated), Confusion, Sleep, Trainer draw/discard/search, Trainer switching, Scoop Up bounce.  
Mechanic families **with remaining gaps**: attack-triggered gust/targeted effects (requires `AttackAction` extension → deferred to engine work item).

Suite after batch: **757 unit tests, 0 failures, 37 integration tests skipped** (Docker).

**Goal:** Certify the pre-OLA (G1–G9) card implementations that fall under
these mechanic families: status-condition attacks (Poison, Paralysis, Confusion,
Sleep), search/draw/discard/recovery Trainer effects, healing attacks, and
switching Trainers. These are the ~35 candidates left behind by the OLA 0-2
scope guard in Batch 02, which flagged them for this batch by mechanic.

## Why these 35 cards, not the full remaining pool

The ~81 pre-OLA baseline candidates (not sourced from `b2c0220`, `c4d3f53`, or
`f1ccc9f`) span six mechanic families identified in the foundation plan's
Program Sequence. Batch 03 takes exactly the ones that match item 4:
**status conditions, search, draw, discard, recovery, and switching.** The
remainder go to Batches 04–07 by mechanic:

- Tools and Stadiums as attached/continuous effects → Batch 04
  (`xy1-117` Fairy Garden, `xy1-119` Hard Charm, `xy1-126` Shadow Circle,
  `bw10-92` G Booster).
- Abilities, prevention, immunity, triggered effects → Batch 05
  (`xy1-55` Trevenant Forest's Curse, `xy1-95` Slurpuff Sweet Veil,
  `xy1-26` / `xy1-41` AbilityG6 cards).
- Rule-box Pokémon and MEGA evolution → Batch 06
  (`xy1-2` M Venusaur-EX, `bw10-99` Dialga-EX).
- Remaining attack effects not in the above categories → Batch 07.

## Token-budget approach

Follow the same discipline established in Batch 02:

1. **Audit once, fix once.** Task 1 produces a written per-card verdict before
   any code changes. Later tasks execute against that ledger — they do not
   re-derive correctness card-by-card.
2. **Reuse before adding.** `EffectsG1Test`, `EffectsG2Test`, `EffectsG5Test`,
   `TrainerG3Test`, `TrainerG4Test`, `TrainerG5Test`, and `TrainerG7Test`
   already cover many of these cards. Where a card's ledger verdict is
   `REUSE_AS_IS`, name the existing test as evidence and do not add a parallel
   test.
3. **Patch in place, not rewrite.** For `FIX_REQUIRED` verdicts, edit the
   specific assertion or registry entry. Reserve new test files for mechanics
   with no prior coverage (status conditions on cards with `NO_TEST` in the
   baseline).
4. **One shared fixture per cluster.** Each cluster shares board/turn/deck
   setup across its cards in a single parameterized test block.
5. **One consolidated integration pass.** Task 8 adds scenarios only for
   mechanic families not already exercised end-to-end — not one scenario
   per card.

## Scope and completion boundary

Complete only when, for all 35 named cards below:

- every manifest entry is `CERTIFIED` **or** documented as staying `IN_REVIEW`
  / `BLOCKED` with the specific unresolved gap recorded (a card that fails
  reconciliation is a valid batch outcome — silently certifying it is not);
- `evidence.textVerified`, `rulingVerified`, `currentRulesVerified` are `true`
  for every promoted entry;
- `evidence.contractTests` and `evidence.integrationTests` each name at least
  one real, passing test — reused or new;
- `xy1-149` Pokémon Catcher (reprint of `bw10-83`, certified in Batch 02) is
  promoted via the reprint rule with `bw10-83`'s contract evidence reused;
- `CardCertificationManifestCoverageTest` and certification CI gates pass;
- the Batch 02 certified pool (78 cards) still starts and plays a full game —
  this batch must not regress it;
- `mvn -f BE/pom.xml clean verify` and the FE build/test suite pass on the
  final merged state.

Out of scope: Tools/Stadiums (Batch 04), Abilities/triggered effects (Batch 05),
rule-box/MEGA Pokémon (Batch 06), other remaining attacks (Batch 07), and any
new mechanic primitive not exercised by the existing G1–G9 implementations.

## Exact Card List (35)

### Cluster A — Poison attacks (4)

Cards implemented in pre-OLA effect groups G1/G2; covered by
`EffectsG1Test` / `EffectsG2Test`.

| Card ID | Name | Attack(s) / mechanic | Known concern |
|---|---|---|---|
| `xy1-1` | Venusaur-EX | Poison Powder (Poison); Jungle Hammer (damage + heal) | 16 contract entries across G1/G5/TrainerG7 — verify each maps to a specific mechanic; confirm EX rule-box does not block certification of the attack effects |
| `xy1-51` | Venipede | Poison Sting (Poison) | single attack, confirm EffectsG2 test names this `cardId` specifically |
| `xy1-53` | Scolipede | Poison Ring (Poison); Random Peck (multi-coin flip) | Stage 2 evolution — certify attacks independently of evolution mechanics; multi-coin-flip also in Batch 02 Cluster A for reference |
| `xy1-141` | Venusaur-EX (FA) | same attacks as `xy1-1` | reprint — per design's reprint rule, reuse `xy1-1`'s mechanic evidence; one separate manifest entry per printing |

### Cluster B — Paralysis attacks (7)

Some cards covered by `EffectsG1Test`; NO_TEST cards need new contract cases.

| Card ID | Name | Attack(s) / mechanic | Known concern |
|---|---|---|---|
| `xy1-42` | Pikachu | Nuzzle (coin flip → Paralysis); Quick Attack (coin-flip bonus) | 1 contract in EffectsG1; confirm paralysis is applied only on heads |
| `xy1-101` | Dunsparce | Glare (coin flip → Paralysis); Second Bite (scaling damage) | 1 contract in EffectsG1; Second Bite scaling is a different mechanic — verify both |
| `xy1-16` | Spewpa | Paralysis attack | NO_TEST in baseline; `registry: true` — verify registry entry and add a contract case |
| `xy1-32` | Cloyster | Paralysis attack | NO_TEST; `registry: true` |
| `xy1-40` | Frogadier | Paralysis attack | NO_TEST; `registry: true` |
| `xy1-88` | Jigglypuff | Paralysis (Sing?) | NO_TEST; `registry: true`; note: Jigglypuff evolves into Wigglytuff (`xy1-89`, Cluster D) — confirm separate registry entries |
| `xy1-105` | Delcatty | Paralysis attack | NO_TEST; `registry: true`; Stage 1 — certify attack only |

### Cluster C — Confusion and Sleep attacks (8)

Some covered by `EffectsG1Test`; NO_TEST cards need new contract cases.

| Card ID | Name | Attack(s) / mechanic | Known concern |
|---|---|---|---|
| `xy1-8` | Volbeat | Luring Glow (switch opponent's Benched Pokémon); Signal Beam (Confusion) | 1 contract in EffectsG1; this card exercises BOTH switching-as-attack and Confusion — verify each primitive independently; do not conflate with Trainer-based switching in Cluster F |
| `xy1-23` | Simisear | Sleep attack | 3 contracts in EffectsG1; confirm sleep timing (opponent Asleep at end of attacker's turn) |
| `xy1-74` | Inkay | Confusion attack | 1 contract in EffectsG1; evolves into Malamar (`xy1-76`) — separate entries |
| `xy1-56` | Pumpkaboo | Confusion attack | NO_TEST; `registry: true` |
| `xy1-67` | Conkeldurr | Confusion attack | NO_TEST; `registry: true`; Stage 2 — certify attack only |
| `xy1-76` | Malamar | Mental Trash (opponent discards from hand, coin flip); Distortion Beam (Confusion, coin flip) | NO_TEST; `registry: true`; Mental Trash is hand-disruption-as-attack (distinct from Supporter discard in Cluster E) — confirm the mechanic is correctly implemented and name it in evidence |
| `xy1-82` | Bisharp | Confusion attack | NO_TEST; `registry: true`; Stage 2 (Pawniard `xy1-81` was certified in Batch 02) |
| `xy1-107` | Bibarel | Hypno Headbutt (60+ damage; Sleep if extra damage chosen); Double Headbutt (multi-coin) | NO_TEST; `registry: true`; Stage 1; the Sleep here is conditional on the player choosing the extra damage — confirm the opt-in path is implemented |

### Cluster D — Search-based and Healing attacks (4)

Covered by `EffectsG1Test` / `EffectsG5Test`; `bw10-1` not yet in any G-group
(2 contract files present in baseline).

| Card ID | Name | Attack(s) / mechanic | Known concern |
|---|---|---|---|
| `xy1-9` | Illumise | Pheromotion (search deck for Grass Pokémon → hand); Quick Attack (coin-flip bonus) | 1 contract in EffectsG1; confirm search targets Grass-type Pokémon only and shuffles deck after |
| `xy1-89` | Wigglytuff | Gather Energy (search deck for basic Energy → attach to any of your Pokémon); Hocus Pinkus | 1 contract in EffectsG5; confirm energy attaches to any of your Pokémon (not just Wigglytuff) |
| `xy1-104` | Skitty | Heal Bell (heal 10 damage from each of your Pokémon); Tail Whap | 1 contract in EffectsG1; confirm heal applies to ALL your Pokémon including Bench |
| `bw10-1` | Surskit | Sweet Scent (heal 20 damage from 1 of your Pokémon) | 2 contracts in baseline (not a G-group file); locate the actual test class and name it as evidence; confirm heal targets a single Pokémon of your choice |

### Cluster E — Draw, Search, Discard, Recovery Trainers (9)

Covered by `TrainerG3Test`, `TrainerG4Test`, `TrainerG7Test`, and partially
`EffectsG8Test`.

| Card ID | Name | Type | Mechanic | Known concern |
|---|---|---|---|---|
| `xy1-122` | Professor Sycamore | Supporter | Discard entire hand → draw 7 | 5 contracts across G3/G7/G8; confirm discard happens before draw and count is exactly 7 |
| `xy1-124` | Red Card | Item | Opponent shuffles hand → draws 4 | 1 contract in TrainerG3; this affects the opponent's hand — verify targeting is opponent's hand, not own |
| `xy1-125` | Roller Skates | Item | Flip coin; heads → draw 3 | 1 contract in TrainerG3; confirm no draw on tails (not a soft-draw) |
| `xy1-127` | Shauna | Supporter | Shuffle own hand into deck → draw 5 | 2 contracts in TrainerG3; confirm shuffle-before-draw and count is exactly 5 |
| `xy1-128` | Super Potion | Item | Discard 1 Energy attached to Pokémon → heal 60 | 2 contracts in TrainerG4/G8; confirm discard precedes heal and heal is exactly 60 |
| `xy1-129` | Team Flare Grunt | Supporter | Discard 1 Energy from opponent's Active | 1 contract in TrainerG4; confirm targets opponent's Active specifically (not benched) |
| `bw10-90` | Ultra Ball | Item | Discard 2 cards from hand → search deck for any Pokémon → hand | 1 contract in TrainerG7; confirm discard-2 cost is paid before search resolves; confirm any Pokémon (not type-restricted) |
| `bw10-94` | Master Ball | ACE SPEC Item | Search deck for any Pokémon → hand (no discard cost) | 2 contracts in baseline (not a G-group file); locate test class; ACE SPEC one-per-deck rule not an engine concern — confirm search + shuffle only |
| `bw10-95` | Scoop Up Cyclone | ACE SPEC Item | Put 1 of your Pokémon (and all attached cards) into hand | 1 contract in baseline; confirm attached Energies/Tools are returned to hand with the Pokémon, damage counters removed; ACE SPEC rule same as above |

### Cluster F — Switching Trainers (3)

Covered by `TrainerG5Test`. `xy1-149` is a reprint of `bw10-83` (Batch 02
Cluster D, `CERTIFIED`).

| Card ID | Name | Type | Mechanic | Known concern |
|---|---|---|---|---|
| `xy1-147` | Switch | Item | Switch own Active Pokémon with any Benched Pokémon | 2 contracts in TrainerG5; confirm the switch is unconditional (no coin flip); note contrast with bw10-83 Pokémon Catcher's coin-flip requirement |
| `xy1-148` | Lysandre | Supporter | Switch opponent's chosen Benched Pokémon with opponent's Active | 2 contracts in TrainerG5; confirm this targets a Benched Pokémon of the Supporter player's choice (forced switch for opponent) |
| `xy1-149` | Pokémon Catcher | Item | Coin flip → if heads, switch 1 of opponent's Benched Pokémon with opponent's Active | 2 contracts in TrainerG5; **reprint of `bw10-83`** (CERTIFIED Batch 02) — per reprint rule, reuse `bw10-83` mechanic evidence; confirm coin-flip wiring is identical; one separate manifest entry |

## Task 0: Create An Isolated Implementation Worktree

```powershell
git worktree add .worktrees/card-certification-batch-03 -b feature/card-certification-batch-03 feature/card-certification-batch-02
cd .worktrees/card-certification-batch-03
mvn -f BE/pom.xml test
```

Record the baseline test count before changing anything (must include 78 Batch 01+02
certifications and all existing G-group tests). The FE build is optional to run
at task 0 — run it at batch close (Task 9) when there are no FE changes expected
from this batch.

## Task 1: Build The Reconciliation Ledger (single consolidated audit)

**Files:** Create `docs/card-certification/2026-06-08-batch-03-reconciliation-ledger.md`

For each of the 35 cards, in one pass, record:

- the printed text (from `source.printedText` in the manifest);
- the current ruling / errata status (cite the source);
- the existing implementation's behavior (read the registry entry + the named
  test's assertions — do not re-run the game per card);
- a verdict: `REUSE_AS_IS`, `FIX_REQUIRED` (name the exact mismatch), or
  `REWRITE_REQUIRED` (name why patching won't work);
- for Cluster B/C NO_TEST cards: resolve whether the registry entry correctly
  implements the printed effect — the verdict determines whether a new contract
  case is `NEW_TEST_REQUIRED` vs. `REGISTRY_FIX_THEN_TEST`.

This ledger is the single source of "what's wrong and where" for every later
task. Expected mix: most Cluster E/F Trainer cards should land `REUSE_AS_IS`
given their strong TrainerG test coverage; NO_TEST status-attack cards will
mostly land `NEW_TEST_REQUIRED` since they have registry entries but no proof.

## Task 2: Reconcile Cluster A — Poison Attacks (4 cards)

**Files:** `BE/src/test/java/ar/edu/utn/frc/tup/piii/engine/effects/EffectsG1Test.java`,
`EffectsG2Test.java` (extend in place).

Working from the Task 1 ledger:

- `xy1-1` and `xy1-141`: confirm all existing EffectsG1/G5/TrainerG7 cases that
  reference `xy1-1` each prove a specific mechanic (Poison application, heal
  amount, damage scaling). Name each as evidence. For `xy1-141` (reprint), cite
  `xy1-1`'s evidence per the reprint rule — do not duplicate the mechanic test.
- `xy1-51` / `xy1-53`: confirm the EffectsG2 test names these `cardId`s
  specifically (not by attack name only, to avoid name-collision matching).
  `xy1-53` has two attacks: the coin-flip damage (`Random Peck`) shares the
  multi-coin-flip primitive certified in Batch 02 — cite that evidence, verify
  the second attack (`Poison Ring`) independently.

## Task 3: Reconcile Cluster B — Paralysis Attacks (7 cards)

**Files:** `EffectsG1Test.java` (extend for `xy1-42` / `xy1-101` fixes if
needed); new shared fixture file for the 5 NO_TEST cards.

- `xy1-42` and `xy1-101`: verify the EffectsG1 case references these card IDs.
  `xy1-101`'s `Second Bite` (scaling damage based on damage counters) is a
  separate mechanic from paralysis — confirm both are tested.
- `xy1-16`, `xy1-32`, `xy1-40`, `xy1-88`, `xy1-105`: these are
  PARTIALLY_IMPLEMENTED with a registry entry but no contract test. TDD: write
  a failing `paralysisContract_{cardId}` case naming the expected behavior, then
  confirm the existing registry entry makes it pass (or patch the registry entry
  if it does not). Group all 5 into one parameterized block sharing board/turn
  setup to minimize fixture duplication.
- `xy1-88` Jigglypuff: confirm the paralysis attack is distinct from its
  evolve-to Wigglytuff (`xy1-89`) which has a search attack — separate registry
  entries must not cross-resolve.

## Task 4: Reconcile Cluster C — Confusion and Sleep Attacks (8 cards)

**Files:** `EffectsG1Test.java` (extend for `xy1-8` / `xy1-23` / `xy1-74` if
needed); new shared fixture file for the 5 NO_TEST cards.

- `xy1-8` Volbeat: has two separate mechanics — switching-as-attack (Luring
  Glow) and confusion (Signal Beam). Verify each has a named test case. The
  switching primitive here is attack-triggered, distinct from Cluster F's
  Trainer-triggered switch — confirm the engine uses the same switch primitive
  for both but routes correctly.
- `xy1-23` (Sleep) and `xy1-74` (Confusion): verify existing EffectsG1 cases
  name these card IDs and confirm sleep/confusion timing (status applied at end
  of resolution, persists until opponent's flip check).
- `xy1-56`, `xy1-67`, `xy1-82`: NO_TEST confusion attacks — TDD: add contract
  cases, verify registry entries, group into one parameterized block.
- `xy1-76` Malamar: `Mental Trash` is hand-disruption-as-attack (opponent flips
  4 coins, discards for each tails). This is distinct from all previously
  certified mechanics and may need a `NEW_TEST_REQUIRED` verdict. If the
  registry entry is absent or incorrect, write it first, then test. Certify
  `Mental Trash` and `Distortion Beam` (Confusion) independently.
- `xy1-107` Bibarel: `Hypno Headbutt` applies Sleep only when the player chooses
  the +30 optional damage. Confirm the opt-in path triggers Sleep and the
  opt-out path does not.

## Task 5: Reconcile Cluster D — Search-Based and Healing Attacks (4 cards)

**Files:** `EffectsG1Test.java`, `EffectsG5Test.java` (extend in place for
`xy1-9`, `xy1-89`, `xy1-104`); locate the test file for `bw10-1`.

- `xy1-9` Illumise: confirm `Pheromotion` searches only Grass-type Pokémon
  (type-restricted search), puts them into hand (not directly into play), and
  shuffles the deck. Compare to Batch 02's `Evosoda` fix — direct-into-play
  versus search-to-hand is already a certified distinction; confirm this one
  is correctly `search-to-hand`.
- `xy1-89` Wigglytuff: confirm `Gather Energy` attaches the energy to any of
  your Pokémon (not just the attacking Wigglytuff) and shuffles after. The
  attach-to-any pattern is worth a specific assertion.
- `xy1-104` Skitty: confirm `Heal Bell` heals exactly 10 from each of your
  Pokémon (Bench included) in the same action. Not one Pokémon of choice — all.
- `bw10-1` Surskit: locate the two contract test files referenced in the
  baseline (they are not in any G-group output — likely an integration or
  dedicated test class). Confirm the test names `bw10-1` specifically and that
  the heal targets one Pokémon of your choice (not all, contrast with Skitty).

## Task 6: Reconcile Cluster E — Draw, Search, Discard, Recovery Trainers (9 cards)

**Files:** `TrainerG3Test.java`, `TrainerG4Test.java`, `TrainerG7Test.java`,
`EffectsG8Test.java` (extend in place). New cases only for `bw10-94` and
`bw10-95` if their test files lack G-group coverage.

- `xy1-122` Professor Sycamore: 5 contracts across three test files — confirm
  each covers a distinct aspect (discard-before-draw, draw-count = 7, not a
  draw-first card). Cite all five as evidence, do not consolidate into one.
- `xy1-124` Red Card: opponent shuffles their hand; opponent draws 4. Confirm
  the test's board state puts a non-empty hand on the opponent so the shuffle
  is meaningful.
- `xy1-125` Roller Skates: coin-flip conditional draw. Confirm the test covers
  both the heads (draw 3) and tails (no draw) paths.
- `xy1-127` Shauna: shuffle own hand first, then draw 5. Verify the draw count
  is 5 not 7 (contrast with Sycamore) and the shuffle is of the player's own
  hand (contrast with Red Card).
- `xy1-128` Super Potion: discard-then-heal. Confirm you cannot heal without
  discarding — the discard is a cost, not optional. The heal amount is 60.
- `xy1-129` Team Flare Grunt: discards one Energy from opponent's Active only.
  Confirm benched opponent Pokémon are not targeted.
- `bw10-90` Ultra Ball: discard 2 from hand, then search for any Pokémon.
  Confirm the discard-2 cost is a hard requirement (if fewer than 2 cards are
  in hand, the Item cannot be played — if the engine currently allows this,
  flag as `FIX_REQUIRED`).
- `bw10-94` Master Ball: locate the test file (not a TrainerG file per the
  baseline). Confirm the search finds any Pokémon without a discard cost (the
  ACE SPEC designation means one-per-deck, but that is a deck-building rule
  already enforced by the foundation, not an engine behavior to test here).
- `bw10-95` Scoop Up Cyclone: "Put 1 of your Pokémon and all cards attached
  to it into your hand." Confirm damage counters are removed, attached Energy
  cards return to hand, Tools detach and return, and the Pokémon itself is no
  longer in play. If any of these are missing, `FIX_REQUIRED`.

## Task 7: Reconcile Cluster F — Switching Trainers (3 cards)

**Files:** `TrainerG5Test.java` (extend in place).

- `xy1-147` Switch: unconditional — no coin flip. Confirm the test asserts
  exactly this (a common approximation risk is treating Switch like Catcher with
  an always-heads flip). The player chooses which Benched Pokémon to switch in.
- `xy1-148` Lysandre: forced switch for the opponent. Confirm the active player
  (who plays Lysandre) chooses which of the opponent's Benched Pokémon comes up,
  and the opponent's former Active moves to the Bench.
- `xy1-149` Pokémon Catcher (reprint): per the reprint rule, cite `bw10-83`'s
  Batch 02 contract evidence. Confirm the TrainerG5 test names `xy1-149`
  specifically in at least one assertion. Coin-flip wiring must be identical to
  `bw10-83`; if the test reuses the same fixture, confirm `cardId` is
  parameterized, not hardcoded to `bw10-83`.

## Task 8: Consolidated Integration Coverage

**Files:** New `BE/src/test/java/ar/edu/utn/frc/tup/piii/integration/Batch03IntegrationTest.java`
(or extend `Batch02IntegrationTest.java` if it already exercises these
mechanic families end-to-end — check before creating).

Group by mechanic family, not by card. Each scenario must list the `cardId`s
it certifies:

- **Status conditions**: one scenario per family — Poison (xy1-1, xy1-51,
  xy1-53, xy1-141), Paralysis (xy1-42, xy1-101 plus at least one NO_TEST
  card promoted by Task 3), Confusion (xy1-8, xy1-74 plus promoted NO_TEST
  cards from Task 4), Sleep (xy1-23 plus promoted NO_TEST cards from Task 4).
  Each must confirm the status persists to the opponent's next turn and is
  cleared by the correct check rule.
- **Search and heal attacks** (xy1-9, xy1-89, xy1-104, bw10-1): one shared
  scenario exercising a deck with all four. Confirm search correctly modifies
  hand and deck size; confirm heal modifies damage counter state.
- **Trainer draw/discard** (xy1-122, xy1-124, xy1-125, xy1-127, xy1-128,
  xy1-129, bw10-90, bw10-94): one scenario exercising draw, search,
  and discard-cost Items/Supporters in sequence. Confirm hand and deck sizes
  change as expected at each step.
- **Scoop Up Cyclone** (bw10-95): one dedicated scenario confirming the
  bounce-to-hand mechanic (damage counters removed, attachments returned),
  since this has no prior integration coverage.
- **Switching** (xy1-147, xy1-148, xy1-149): extend or reuse the Batch 02
  switching scenario (which already covered `bw10-83` and `xy1-115` Cassius).
  A one-game sequence using Switch, Lysandre, and Pokémon Catcher in order is
  sufficient to certify all three.

## Task 9: Promote Reconciled Entries

**Files:** `BE/src/main/resources/card-certification/{xy1,bw10}.json` manifests.

- Promote every card whose ledger verdict resolved cleanly (after Tasks 2–7
  fixes) to `CERTIFIED`, with `evidence` naming the reused/patched/new tests.
- Leave any card whose mismatch could not be resolved within this batch's budget
  at `IN_REVIEW`, with the specific open question recorded — do not force
  `CERTIFIED` to hit a card-count target.
- Run `CardCertificationManifestCoverageTest` and
  `node scripts/audit-card-certification-baseline.mjs --check` to confirm no
  other entry moved as a side effect.

Expected batch outcome: 25–35 of the 35 candidates promoted to `CERTIFIED`,
with the remainder at `IN_REVIEW` (primarily the NO_TEST Cluster B/C cards
whose registry entries prove incorrect on inspection).

## Task 10: Update The Aggregate Report And Close The Batch

**Files:** `docs/card-certification/README.md`; update this plan's header with
a "Batch 03 Result" section.

- Record the final count (e.g. "N/35 promoted to CERTIFIED, M left IN_REVIEW
  with documented gaps").
- Update the README's "Current Status" block to reflect the new CERTIFIED /
  BLOCKED totals.
- Update this plan's header with the final certified count and a note on which
  mechanic families are now fully covered vs. which had remaining gaps.
- Confirm `mvn -f BE/pom.xml clean verify` and the FE build/test suite pass on
  the full merged state before opening the PR.
- The PR base is `feature/docs-modern-set-expansion` (same as Batches 01 and
  02). After PR approval and merge, the next plan is **Batch 04: Tools,
  Stadiums, attached effects, and continuous effects.**
