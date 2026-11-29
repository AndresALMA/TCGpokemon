# Batch 01: Minimum Playable Core — Implementation Plan

Date: 2026-06-07
Branch target: `feature/card-certification-batch-01`
Status: Completed in `feature/card-certification-batch-01`
Program position: item 2 of the Program Sequence in
`docs/superpowers/plans/2026-06-07-card-certification-foundation.md`
(foundation merged into `feature/docs-modern-set-expansion`).

## Batch 01 Result

Completed on 2026-06-08. The 39 named cards were promoted to `CERTIFIED` and
the remaining 422 manifest entries stayed `BLOCKED`.

Verified legal certified-only deck composition:

- 4x `xy1-6`
- 4x `xy1-15`
- 4x `xy1-24`
- 4x `xy1-31`
- 4x `xy1-47`
- 4x `bw10-6`
- 4x `bw10-25`
- 4x `sv3pt5-13`
- 4x `sv3pt5-32`
- 4x `sv3pt5-43`
- 10x `xy1-132`
- 10x `xy1-133`

Verification:

- `mvn -f BE/pom.xml clean verify`
- `node scripts/audit-card-certification-baseline.mjs --check`

**Goal:** Move a named, minimal set of 39 cards from `BLOCKED` to `CERTIFIED`
so that, for the first time under the new certification contract, the catalog
contains a legal, fully-evidenced, fully-playable card pool. No card may be
marked `CERTIFIED` without complete source, contract, integration, and
interaction evidence — partial work stays `IN_REVIEW`.

**Why these 39 and not others:** every candidate is a Basic-stage Pokémon with
no Ability and attacks whose printed text is *only* a fixed damage number (no
colon, no coin flip, no status effect, no self-damage, no scaling), or a Basic
Energy card with no attached rule text. This is the smallest mechanic surface
in the three manifests: general rules (weakness/resistance/retreat, Energy
attachment, KO, prizes) plus literal fixed-damage attacks. It deliberately
excludes every card that needs a new or reused primitive (coin flips, status
conditions, search, scaling damage, self-damage, Abilities, evolution,
rule-box).

## Scope And Completion Boundary

This batch is complete only when, for all 39 named cards below:

- the manifest entry status is `CERTIFIED`;
- `evidence.textVerified`, `rulingVerified`, `currentRulesVerified` are `true`;
- `evidence.contractTests` and `evidence.integrationTests` each name at least
  one real, passing test;
- `CardCertificationManifestCoverageTest` and the certification CI gates pass
  with these 39 entries promoted and the remaining 422 still `BLOCKED`;
- `DeckServiceIntegrationTest`-level coverage proves at least one legal 60-card
  deck can be created, validated, and started in a game using **only**
  `CERTIFIED` cards;
- no other manifest entry changes status as a side effect.

Out of scope for this batch (left `BLOCKED`, to be picked up by later batches
per the Program Sequence): coin-flip attacks, status conditions, search/draw/
discard effects, scaling/self-damage attacks, Abilities, Stage 1/2 evolutions,
Trainers, Stadiums, Tools, Special Energy, and every `EX`/`GX`/`BREAK`/`Mega`
rule-box card.

## Exact Card List (39)

### Basic Energy (10) — no printed rule text

| Card ID | Name |
|---|---|
| `xy1-132` | Grass Energy |
| `xy1-133` | Fire Energy |
| `xy1-134` | Water Energy |
| `xy1-135` | Lightning Energy |
| `xy1-136` | Psychic Energy |
| `xy1-137` | Fighting Energy |
| `xy1-138` | Darkness Energy |
| `xy1-139` | Metal Energy |
| `xy1-140` | Fairy Energy |
| `sv3pt5-207` | Basic Psychic Energy |

### Vanilla Basic Pokémon (29) — no Ability, fixed-damage-only attacks

| Card ID | Name | HP | Attacks (cost → damage, no effect text) | Weak / Resist / Retreat |
|---|---|---|---|---|
| `xy1-6` | Ledyba | 60 | Spinning Attack [G,G]→30 | Fire ×2 / — / C |
| `xy1-15` | Scatterbug | 40 | Bug Bite [C]→10 | Fire ×2 / — / C |
| `xy1-24` | Fennekin | 50 | Will-O-Wisp [R]→20 | Water ×2 / — / C |
| `xy1-31` | Shellder | 60 | Rain Splash [W,C]→20 | Grass ×2 / — / C |
| `xy1-47` | Ekans | 70 | Bite [C,C]→20 | Psychic ×2 / — / C,C |
| `xy1-49` | Spoink | 60 | Splash [P]→10 | Psychic ×2 / — / C |
| `xy1-69` | Sandile | 70 | Ram [C,C]→20; Darkness Fang [D,D,C]→50 | Fighting ×2 / Psychic −20 / C,C,C |
| `xy1-83` | Honedge | 60 | Pierce [M]→10 | Fire ×2 / Psychic −20 / C,C |
| `xy1-94` | Swirlix | 60 | Tackle [C]→10; Fairy Wind [Y,C]→20 | Metal ×2 / Darkness −20 / C |
| `xy1-108` | Lillipup | 50 | Tackle [C]→10; Bite [C,C]→20 | Fighting ×2 / — / C |
| `bw10-6` | Karrablast | 60 | Peck [C,C]→20 | Fire ×2 / — / C |
| `bw10-25` | Snover | 70 | Beat [C,C]→20; Razor Leaf [G,G,C]→40 | Metal ×2 / — / C,C |
| `bw10-31` | Tynamo | 30 | Razor Fin [L]→20 | Fighting ×2 / — / C |
| `bw10-45` | Golett | 80 | Beat [C]→10; Mega Punch [P,P,C]→50 | Darkness ×2 / — / C,C,C |
| `bw10-47` | Machop | 60 | Low Kick [F,C]→30 | Psychic ×2 / — / C,C,C |
| `bw10-62` | Bagon | 50 | Headbutt [C]→10; Dragon Claw [R,W]→20 | Dragon ×2 / — / C |
| `bw10-72` | Porygon | 60 | Tackle [C]→10 | Fighting ×2 / — / C |
| `sv3pt5-13` | Weedle | 50 | Ram [G]→10; Bug Bite [C,C]→20 | Fire ×2 / — / C |
| `sv3pt5-32` | Nidoran ♂ | 60 | Horn Attack [D]→20 | Fighting ×2 / — / C |
| `sv3pt5-43` | Oddish | 60 | Razor Leaf [C,C]→20 | Fire ×2 / — / C |
| `sv3pt5-48` | Venonat | 70 | Gnaw [C]→10; Beam [G,C,C]→40 | Fire ×2 / — / C,C |
| `sv3pt5-50` | Diglett | 50 | Headbutt Bounce [F]→10; Mud-Slap [F,F]→30 | Grass ×2 / — / C |
| `sv3pt5-63` | Abra | 50 | Psyshot [P]→20 | Darkness ×2 / Fighting −30 / C |
| `sv3pt5-72` | Tentacool | 60 | Tingle [W]→10; Watering [C,C]→20 | Lightning ×2 / — / C |
| `sv3pt5-86` | Seel | 80 | Chilly [W]→20 | Lightning ×2 / — / C,C |
| `sv3pt5-92` | Gastly | 50 | Suffocating Gas [P]→20 | Darkness ×2 / Fighting −30 / C |
| `sv3pt5-96` | Drowzee | 80 | Zen Headbutt [P,C]→30 | Darkness ×2 / Fighting −30 / C,C |
| `sv3pt5-116` | Horsea | 60 | Rain Splash [W]→10; Sharp Fin [W,C,C]→40 | Lightning ×2 / — / C |
| `sv3pt5-147` | Dratini | 60 | Beat [W]→10; Draconic Whip [W,L]→40 | none / — / C |

Cost letters: G=Grass, R=Fire, W=Water, L=Lightning, P=Psychic, F=Fighting,
D=Darkness, M=Metal, Y=Fairy, C=Colorless. Source `printedText` for each card
is already captured verbatim in
`BE/src/main/resources/card-certification/{xy1,bw10,sv3pt5}.json`.

**Deck legality check:** 29 unique Pokémon names (≤4 copies each = up to 116
slots) plus 10 unbounded-copy Basic Energy types is more than enough to build
several distinct legal 60-card decks (≥1 Basic Pokémon, exactly 60 cards, ≤4
non-basic-energy copies by name) using only this pool.

## Task 0: Create An Isolated Implementation Worktree

```powershell
git worktree add .worktrees/card-certification-batch-01 -b feature/card-certification-batch-01
mvn -f BE/pom.xml test
npm.cmd --prefix FE run build
```

Record the baseline (test counts) before changing anything — it must include
the 70 certification-related tests added by the foundation merge.

## Task 1: Verify Catalog Data Integrity For All 39 Cards

**Files:** new test
`BE/src/test/java/ar/edu/utn/frc/tup/piii/certification/Batch01CardDataIntegrityTest.java`

For each of the 39 IDs, assert against the live `CardRepository`/`CardService`
projection (not the manifest copy):

- `id`, `name`, `setCode`, `supertype`, and `subtypes` exactly match the
  printed text recorded in the manifest `source.printedText`;
- Pokémon entries: `hp`, `types`, `weaknesses`, `resistances`, and
  `retreatCost` match the table above exactly (including the cards with no
  resistance and `xy1-140`'s sibling `sv3pt5-147 Dratini`'s "no weakness");
- every attack's `name`, `cost`, `damage`, and `text` match — and `text` must
  be empty/absent, proving these are genuinely vanilla;
- Energy entries: `subtypes` contains `Basic` and no `rules` text is present.

This test is the data-integrity evidence required by the certification design
(`## Evidencia por Carta` → `Test de integridad de datos`). One assertion
group per `cardId`, individually identifiable in JUnit output (use
`@ParameterizedTest` with a named `MethodSource`, not a loop that hides
per-card failures).

**If `sv3pt5` cards are not present in the local catalog** (the foundation
report noted the local test catalog only had `xy1`+`bw10` with sync disabled),
this task must first confirm — and if needed fix — that
`POKEMON_TCG_SYNC_ENABLED=true` test fixtures or a local seed make the 19
`sv3pt5` candidates resolvable. Do not certify a card whose catalog row cannot
be loaded in the test environment; that is a `BLOCKED` condition, not a
shortcut to skip the assertion.

## Task 2: Confirm Or Implement Fixed-Damage Attack Resolution

**Files:**
- Inspect: `BE/src/main/java/ar/edu/utn/frc/tup/piii/engine/**` (effect
  registry, attack resolution pipeline)
- Likely touch: wherever attacks with no registered effect fall back to plain
  damage application

Every attack in this batch has **no special effect** — printed damage only,
modified solely by general rules (weakness ×2, resistance −20/−30, and any
damage reduction/increase already proven generic). Confirm the engine already
resolves an attack with empty `effect`/`text` as "apply base damage with
weakness/resistance," with no entry needed in the per-card effect registry.

- If this generic path exists and is covered by existing generic-damage tests,
  record those tests as reusable contract evidence (per the design's
  `## Reutilización del Trabajo Existente`) — do not duplicate them.
- If any of the 39 cards is incorrectly intercepted by an OLA 0-2 registration
  (e.g. matched by name collision with a different printing), fix the registry
  lookup to be `cardId`-scoped and add a regression test. Document the fix in
  the manifest entry's `evidence` so reviewers can see it was found and
  corrected, not assumed.

## Task 3: Per-Card Contract Tests

**Files:** new
`BE/src/test/java/ar/edu/utn/frc/tup/piii/engine/contract/Batch01AttackContractTest.java`
(or split per mechanic group if the file grows unwieldy — keep one
identifiable case per `cardId` either way)

For each of the 29 Pokémon, write a contract test (TDD: red, then green) that
proves, using the engine's public action pipeline (not internal helpers):

- precondition: attacker is Active, has the exact attack's energy cost
  attached;
- the attack resolves to exactly the printed base damage;
- weakness doubles it when the defender has the matching type;
- resistance subtracts the printed amount (floored at 0) when the defender has
  it;
- no other state changes occur (no status conditions, no card movement, no
  self-damage) — this is the negative case that proves "vanilla";
- failure case: attack cannot be declared without the full energy cost
  attached.

Group shared fixtures by attack shape (single fixed-cost hit, dual-attack
Pokémon, Colorless-only cost, mixed-type cost) to avoid duplication, but each
`cardId` must produce its own identifiable assertion per
`## Test de contrato` in the design.

For the 10 Basic Energy cards, the "contract" is that they provide exactly one
Energy of their printed type when attached and counted toward attack costs —
cover this with the existing generic Energy-attachment contract tests if they
already prove this per-type, and name them in the manifest; write new ones
only for `sv3pt5-207 Basic Psychic Energy` if no equivalent exists for that
printing.

## Task 4: Integration Tests In A Real Game Flow

**Files:** new
`BE/src/test/java/ar/edu/utn/frc/tup/piii/integration/Batch01IntegrationTest.java`

Each of the 39 cards must appear in at least one integrated, end-to-end game
scenario that exercises the real action → validator → pipeline → effect →
event → resulting-state flow (per `## Test integrado de partida`):

- at minimum, one full scenario per Pokémon where it is played to the Active
  or Bench, has its full energy cost attached across turns, attacks, and the
  resulting damage/KO/prize state is asserted;
- at minimum, one scenario per Basic Energy type where it is attached from
  hand and counted toward a legal attack cost.

Parameterize and share fixtures (deck setup, turn advancement helpers) — but
produce one identifiable result per `cardId`, consistent with "reimpresiones y
secret rares ... conservan su propia entrada... y caso integrado" (this batch
has no reprints, but the same evidentiary bar applies to every entry).

## Task 5: Build And Validate A Legal Certified-Only Deck End-To-End

**Files:**
- New or extended: `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/DeckServiceIntegrationTest.java`
- New: `BE/src/test/java/ar/edu/utn/frc/tup/piii/integration/CertifiedOnlyDeckGameStartTest.java`

Prove the completion-boundary claim directly:

1. Compose a legal 60-card deck using only the 39 certified IDs (document the
   exact composition in the test, e.g. `4× xy1-6, 4× bw10-72, ... + 20×
   xy1-132 Grass Energy` — must total 60, respect the ≤4 non-basic-energy
   copy rule, and include ≥1 Basic Pokémon).
2. Assert deck creation/update succeeds.
3. Assert a game can be created and started from it.
4. Negative control: assert that adding a single still-`BLOCKED` card (e.g.
   any `EX` from `xy1`) to an otherwise-identical deck is rejected at creation
   and at game start — this guards against the enforcement regressing as
   manifest entries change.

## Task 6: Promote The 39 Manifest Entries To `CERTIFIED`

**Files:**
- `BE/src/main/resources/card-certification/xy1.json`
- `BE/src/main/resources/card-certification/bw10.json`
- `BE/src/main/resources/card-certification/sv3pt5.json`

For each of the 39 entries, in one reviewable diff per set file:

- set `status` to `CERTIFIED`;
- set `evidence.textVerified`, `rulingVerified`, `currentRulesVerified` to
  `true` — only after actually re-checking the printed text against the card
  image URL already present in `source.imageUrl` and the current Pokémon TCG
  rules/errata pages listed in the design's source hierarchy; record the
  comparison outcome (e.g. note any mismatch found and how it was resolved) in
  `effectiveBehavior` if the schema includes it, or in a `review` block
  consistent with the design's manifest model;
- populate `mechanics` (e.g. `["FIXED_DAMAGE"]` for vanilla Pokémon,
  `["BASIC_ENERGY_ATTACHMENT"]` for Energy);
- populate `evidence.contractTests` and `evidence.integrationTests` with the
  real, passing test method identifiers from Tasks 3 and 4 — `isComplete()`
  in `CardCertificationEvidence` rejects empty lists, and
  `JsonCardCertificationService` rejects a `CERTIFIED` entry with incomplete
  evidence at load time, so this step cannot be faked.

Run `mvn -f BE/pom.xml -Dtest=JsonCardCertificationServiceTest,CardCertificationManifestCoverageTest test`
after each file edit — the loader must accept the promotion and coverage must
still report exactly 461 entries with no duplicates or orphans.

## Task 7: Frontend Verification (No New Frontend Code Expected)

The foundation already wired Pokédex/Deck Builder to backend-reported status.
This task is **verification only**:

- confirm `pokedex-page` renders these 39 cards as selectable/certified once
  the backend reports `CERTIFIED`;
- confirm `deck-builder-page` allows adding them to a deck and the save
  succeeds;
- run existing FE specs (`pokedex-page.spec.ts`, `deck-builder-page.spec.ts`)
  plus a manual check in the browser per `verify`/`browser-qa` skill
  conventions — screenshot the deck builder with a legal certified-only deck
  saved.

If any FE gap appears (e.g. a hardcoded assumption that no certified cards
exist yet), fix it minimally — do not redesign the certification UI.

## Task 8: Update The Aggregate Report And Close The Batch

**Files:**
- `docs/superpowers/plans/2026-06-06-full-fidelity-audit.md` (append a
  "Batch 01 results" section, same style as the foundation's results section)
- `docs/card-certification/README.md` if the manifest model gained fields

Run the certification report (CI step added by the foundation) and record:

- `CERTIFIED = 39`, `IN_REVIEW = 0`, `BLOCKED = 422`;
- full backend + frontend test counts pass;
- the exact composition of the legal certified-only deck proven in Task 5;
- explicit confirmation that no entry outside the named 39 changed status.

## Testing Strategy Summary

- Data integrity: 39 parameterized assertions against the live catalog
  (Task 1).
- Contract: ≥39 individually identifiable cases — one per Pokémon attack
  surface plus Energy attachment (Task 3).
- Integration: ≥39 individually identifiable end-to-end game cases (Task 4).
- System-level: one legal certified-only deck created and played, one negative
  control with a `BLOCKED` card rejected (Task 5).
- Regression: full backend (`mvn test`) and frontend (`npm test`) suites green,
  manifest coverage and loader tests green (Task 6 + CI).

## Risks

- **`sv3pt5` local availability:** if the 19 `sv3pt5` candidates cannot be
  loaded without live API sync, Task 1 blocks the batch until a deterministic
  local fixture exists. Do not substitute `xy1`/`bw10` cards to dodge this —
  the named list is fixed by this plan.
- **Hidden OLA 0-2 registrations:** a "vanilla" card could be silently
  shadowed by a name-based registration meant for a different printing. Task 2
  exists specifically to catch this before it produces a false-positive
  contract test.
- **Evidence gaming:** it would be possible to write contract/integration
  tests that pass without truly proving the printed behavior (e.g. asserting
  only the happy path). Reviewers must check that each test's negative case
  and weakness/resistance interaction are real, not stubbed.
- **Manifest schema drift:** if `CardCertificationEvidence`/`Entry` gained
  fields beyond what the design doc shows, Task 6 must populate them
  completely — `isComplete()` is the enforced contract, not this plan's table.

## Relation To Existing Documents

- Supersedes nothing; it is the first executed item of the Program Sequence in
  `docs/superpowers/plans/2026-06-07-card-certification-foundation.md`.
- Must not reopen decisions already closed in
  `docs/superpowers/specs/2026-06-07-three-set-card-certification-design.md`.
- Feeds the running ledger in
  `docs/superpowers/plans/2026-06-06-full-fidelity-audit.md`.
