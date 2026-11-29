# Card Certification

The certification manifests are the source of truth for whether a card may be
used in decks and games. Catalog visibility and playability are separate:
`BLOCKED` and `IN_REVIEW` cards remain visible in the Pokedex, while only
`CERTIFIED` cards are playable.

## Existing OLA 0-2 Work

The OLA 0-2 implementation remains in place and is recorded in
`2026-06-07-implementation-baseline.json`. That work is evidence, not automatic
certification. Registry presence alone does not prove that a card behaves
exactly as printed.

Each candidate must be checked against:

- the official card text and source printing;
- current rules and official errata;
- contract tests for the complete effect;
- integrated game behavior and relevant interactions.

Correct prior code and tests should be retained. Approximations must be fixed
before promotion. For example, the current Evosoda implementation searches an
Evolution Pokemon into the hand, while the printed effect puts the selected
Evolution directly onto a valid Pokemon in play. This is one known mismatch,
not an exhaustive list.

The baseline auditor never changes manifest status. Promotion to `CERTIFIED`
requires an explicit manifest change with complete evidence. The auditor now
preserves promoted entries in the generated inventory, so the committed
baseline records both the evidence assessment and the current certified count.

## Current Status

As of Batch 13 (2026-06-11), the three supported manifests contain:

| Set     | CERTIFIED | IN_REVIEW | BLOCKED | Total |
|---------|-----------|-----------|---------|-------|
| xy1     | 148       | 0         | 1       | 149   |
| bw10    | 105       | 0         | 0       | 105   |
| sv3pt5  | 134       | 71        | 2       | 207   |
| **All** | **387**   | **71**    | **3**   | **461** |

Batch 13 (2026-06-11) promoted the 15 remaining interactive/structural bw10/xy1
cards via the G20 effect group: upfront attack selections (`AttackAction.selectedCardIds`
/ `optionalEffectOptIn` — Torment, Conversion Powder, Charge Dash, Fossil Clutch,
Crush and Burn, Psypower, Psyjamming), pending-decision chains (Lead, Clairvoyant
Eye, Seafaring, Mine, Lifesplosion), Ability suppression (Gastro Acid), prior-turn
KO tracking (Retribution), attack-cost discount passive (Drifting Balloon),
multi-Tool capacity (`attachedTools` list, Toolbox) and abilities invoked from
the discard pile (Propagation). **bw10 is 100% CERTIFIED.** xy1's sole holdout is
`xy1-11`: the V19 DB seed deliberately maps that ID to a homebrew Charizard-EX
(starter deck + E2E suite); Simisage's Torment is implemented and tested, but
unblocking requires a DB re-id migration. Off-turn pending-decision resolution
was also fixed in `GameEngine` (attack-set decisions are resolved by their owner
after the turn passes), and the previously unhandled `SEARCH_SUPPORTER` /
`SEARCH_DECK_ANY_CARD` resolution types now resolve correctly.

Batch 12 (2026-06-11) promoted 27 bw10/xy1 cards via the G19 effect group:
reuse-based attacks, Trainers (Caitlin, Energy Retrieval, Fossils, Rare Candy),
repeatable abilities (Deluge, Fairy/Plasma Transfer, Sinister Hand) and Special
Energies (DCE, Rainbow, Plasma). The 73 sv3pt5 holdouts follow now that the
mandatory sets are closed.

Batch 01 certified 39 cards: Basic Energy plus Basic Pokémon with fixed-damage-only
attacks and no Ability text.

Batch 02 certified 39 additional cards covering OLA 0–2 mechanics: coin-flip status
(sleep, paralysis, confusion), self-damage recoil, multi-flip damage, bench-scale
damage, `ignoreResistance`, burn, `cantUseThisAttackNextTurn`, Trainer search/draw/
recovery/shuffle, and passive Tool bonuses (Silver Bangle, Muscle Band). One card
(`bw10-50` Machamp) remains `BLOCKED`; "Knock Off" is evidenced but "Reinforced
Lariat" requires a Tool-attachment-conditional-bonus-damage primitive deferred to
Batch 04.

Batch 03 certified 32 additional cards covering pre-OLA mechanic families: Poison
status, Paralysis (coin-flip and unconditional), Confusion, Sleep, deck-search
attacks (Pheromotion, Energy Salon), Trainer draw/discard/shuffle (Sycamore, Shauna,
Red Card, Roller Skates, Super Potion, Team Flare Grunt, Ultra Ball, Master Ball),
and switching/bounce Trainers (Switch, Lysandre, Pokémon Catcher, Scoop Up Cyclone).
Three cards remain `IN_REVIEW` due to an engine gap: attack-triggered bench-targeting
(needed by Luring Glow, Gather Energy, Sweet Scent) requires a `targetBenchIndex`
extension to `AttackAction` — deferred to an engine work item before Batch 04.

The Evosoda (`xy1-116`) search-vs-direct-play mismatch documented in the previous
paragraph has been corrected: the card now places the evolution directly onto a
matching in-play Pokémon and counts as evolving.

Batch 04 certified 6 additional cards covering Tools and Stadiums as attached/continuous
effects: Fairy Garden (xy1-117, stadium retreat-reduction), Hard Charm (xy1-119, incoming
damage reduction), Shadow Circle (xy1-126, weakness suppression for Darkness-energy Pokémon),
Reversal Trigger (bw10-86, on-KO deck search for Team Plasma holder), Silver Mirror (bw10-89,
full attack immunity vs Team Plasma attacker for non-EX holder), and G Booster (bw10-92,
grants Genesect-EX a piercing 200 attack with 2-energy discard). Three engine hooks were added
to `PassiveEffect`: `onKnockoutByOpponentAttack`, `immuneToAttack`, and `getGrantedAttacks`.
G Scope (bw10-93) remains `IN_REVIEW`: it requires `targetBenchIndex` in `AttackAction` —
the same bench-targeting gap carried forward from Batch 03 (xy1-8 Volbeat, xy1-89 Wigglytuff).

Batch 05 certified ability hooks H-A through H-G plus 18 cards. Batch 06 certified
EX/MEGA and bench-targeting mechanics (153 total). Batches 07–10 completed xy1, bw10,
and sv3pt5 certification sweeps, reaching 329/461 total. Engine extensions added across
these batches: S-1 through S-6 primitives (mill, discard-hand, bench-spread,
special-energy discard, self-boost, Trainer G10–G13, Tool-passive weakness suppression,
`searchTopNForPokemonToHand`, `flipCoinAttachBasicEnergyFromDiscardToBenched`).

## Commands

Generate the evidence inventory:

```powershell
node scripts/audit-card-certification-baseline.mjs
```

Fail when the committed inventory is stale:

```powershell
node scripts/audit-card-certification-baseline.mjs --check
```

## Token-budget guidance for batch sessions

Reference docs in this directory (the implementation baseline is ~6,750
lines / 192 KB; reconciliation ledgers can run 200+ lines of dense per-card
tables) are expensive to load in full on every task. To keep batch sessions
from compacting repeatedly:

- **Look up specific cards instead of reading the whole doc.** Use
  `scripts/cert-lookup.mjs` to pull just the rows/entries you need from a
  baseline JSON or a reconciliation ledger `.md`:

  ```powershell
  node scripts/cert-lookup.mjs docs/card-certification/2026-06-07-implementation-baseline.json bw10-7,bw10-12
  node scripts/cert-lookup.mjs docs/card-certification/2026-06-08-batch-02-reconciliation-ledger.md bw10-50,xy1-116
  ```

  This avoids loading 6,750 lines (or a 200+-line ledger) just to answer
  "what's the verdict for these 5 cards in my cluster?".

- **Don't re-run the full auditor mid-batch.** It's a regeneration tool for
  the committed baseline (validates exactly 461 cards, scans every test file
  and source commit) — run it once at batch close, not per-task. Use
  `cert-lookup.mjs` against the existing committed file for in-flight lookups.

- **Run scoped tests, not the full suite, during edit cycles.** Use
  `scripts/run-scoped-tests.ps1 -Tests "EffectsG10Test,EffectsG11Test"` while
  iterating on a cluster; reserve `mvn clean verify` (full ~611-test suite)
  for the batch's Task 0 baseline and Task 8 final aggregate run.

- **Cite sections, not whole plan docs.** When referencing the foundation
  plan (`2026-06-07-card-certification-foundation.md`, 1,000+ lines) or a
  prior batch's plan, point to the specific section/heading you need
  (e.g. "foundation plan, §Program Sequence") rather than re-reading the
  entire document — most tasks only need one section's worth of context.
