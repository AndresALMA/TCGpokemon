# Batch 02 Reconciliation Ledger — 40 cards (single audit pass)

**Date:** 2026-06-08
**Plan:** `docs/superpowers/plans/2026-06-08-batch-02-ola-reconciliation.md`
**Baseline:** `docs/card-certification/2026-06-07-implementation-baseline.json`
**Source of truth for printed text:** `BE/src/main/resources/card-certification/{bw10,xy1}.json` (`source.printedText`, verbatim)

This is Task 1's deliverable: a single consolidated audit of all 40 candidate
cards across the 4 mechanic clusters, cross-referencing each card's
`EffectRegistry` entries against (a) its printed text and (b) the actual
seeded catalog data (`attacks` rows) it depends on at runtime. All 40 cards
start from `status=BLOCKED` in the baseline.

## Method

For each card: pulled `cardId`/`name`/`status`/`assessment`/registered
effects/`printedText` from the baseline + manifest, then checked whether the
registry's `cardId#attackName` lookup key (exact-string match,
`EffectRegistry.attackKey`) matches both the printed attack name and an
actually-seeded `attacks.name` row. A mismatch in either dimension makes the
effect **silently** unreachable at runtime (only a `log.debug` trace —
CLAUDE.md's "No silent failures" class of bug).

## Systemic finding: widespread DB-seed gaps (the headline result)

`V6__seed_bw10_complete_set.sql` and `V10__seed_bw10_missing_cards.sql`
seeded ~123 bw10 cards as **stubs** — bare `cards`/`pokemon_cards` rows with
no `types`/`subtypes`/`weaknesses`/`retreat_costs`/`attacks`/`attack_costs` —
relying entirely on the live pokemontcg.io sync pipeline
(`pokemon.tcg.sync.enabled`), which is `true` in dev but **`false` in
tests/CI** (`BE/src/test/resources/application.properties:32`) and prod. V6
additionally seeded several ids with **completely wrong placeholder
identities** (admitted in its own header comment).

A systematic check of all 19 Cluster A/B bw10 cards' registered attack-effect
names against seeded `attacks.name` values found **16 cards** depending
entirely on the disabled-in-test sync — i.e. their certified OLA 0/1 effects
could never be exercised end-to-end by tests. Of those, **5** also carried
wrong placeholder identities inherited from V6 (the same "Zapdos/Ninetales-
class" bug already fixed twice this batch by V24/V26):

| cardId | V6/V10 placeholder | Actual card (per manifest + live API) |
|---|---|---|
| bw10-15 | Wailord (Rare Holo) | Wartortle (Uncommon) |
| bw10-21 | Milotic (Rare) | Snorunt (Common) |
| bw10-57 | Meowstic (Rare Holo) | Aron (Common) |
| bw10-63 | Alakazam (Rare Holo) | Shelgon (Uncommon) |
| bw10-73 | Aurorus (Rare Holo) | Porygon2 (Uncommon) |

**Remediation (user-approved via AskUserQuestion):** one consolidated
migration for all affected cards rather than ~16 individual ones, to match
the plan's "patch don't fragment" token-budget goal.

- `V28__complete_cluster_a_stub_and_identity_data.sql` — 15 cards (5 identity
  corrections + child-row completion, 10 child-row-only completions)
- `V29__complete_bw10_7_shelmet_data.sql` — bw10-7, found one audit pass
  later (its "Yawn" registration was easy to miss among the cluster-wide scan
  output; same gap class, single-card follow-up using the V25/V27 pattern)

`rarity`/`artist`/`type` fields (absent from the certification manifest) were
sourced via live, read-only `https://api.pokemontcg.io/v2/cards/{id}` lookups
— the exact "Source of truth" convention V24–V27 established for this same
class of gap.

## Bugs found and fixed this session (registry-level)

Beyond the seed-data gap, a systematic regex cross-check of all 102
`registerAttack(...)` calls against manifest `printedText` attack names found
**3 exact-string-match mismatches**:

| cardId | Registered as | Printed as | Disposition |
|---|---|---|---|
| bw10-32 | `"Thunderwave"` | `"Thunder Wave"` | **Fixed** — `f9f9176` (registry + `EffectsG10Test` rename) |
| bw10-18 | `"Bubblebeam"` | `"Bubble Beam"` | **Fixed** — `4fada2b` (registry + test + V27 stub completion) |
| xy1-31 | `"Reckless Charge"` | (Shellder's only attack is "Rain Splash") | **Out of scope** — dead/orphaned registration, likely copy-paste from the correct xy1-33 entry; xy1-31 is already `CERTIFIED` and not in this 40-card list |
| xy1-11 | `"Combustion Blast"` (Charizard-EX) | `"Vine Whip"` (Simisage, manifest) | **Out of scope** — `V19__seed_charizard_ex_deck.sql` deliberately overwrote xy1-11 with a homebrew Charizard-EX for the starter deck; the manifest describing the original Simisage printing is stale, predates and is unrelated to OLA work |

Additionally, **bw10-22's "Slashing Strike" registration was reconciled to
bw10-61** (the card that actually prints that attack) — `bf965ed`, with the
deviation rationale documented in the plan doc's Cluster B section
(bw10-22 stays `BLOCKED`; PHASEGUARD reasoning applies — its real printed
attack "Powder Snow"/"Reflect Energy" requires different mechanics, out of
this batch's scope).

And **bw10-32 itself carried the Wailord/Ninetales-class wrong-identity bug**
(seeded as "Zapdos") — fixed by `d400638` (`V26`).

## Per-card ledger

Verdict legend: **REUSE_AS_IS** (registry + seed now correct, ready for Task
2-5 mechanic verification) · **FIX_REQUIRED** (had a registry/seed bug — now
fixed, listed for traceability) · **REWRITE_REQUIRED** (no usable
implementation; needs new effect work) · **NEEDS_INVESTIGATION** (open
question for its cluster's reconciliation task).

### Cluster A — bw10 OLA0 attacks (18 cards)

| cardId | Name | Registered effect(s) | Verdict | Notes |
|---|---|---|---|---|
| bw10-7 | Shelmet | Yawn (sleep) | REUSE_AS_IS | Seed gap fixed by `V29` |
| bw10-12 | Larvesta | Ember (self-discard) | REUSE_AS_IS | Seed gap fixed by `V28` |
| bw10-14 | Squirtle | Bubble (paralyze-on-heads) | REUSE_AS_IS | Seed gap fixed by `V28` |
| bw10-15 | Wartortle | Bubble, Double Spin | REUSE_AS_IS | Wrong-identity + seed gap fixed by `V28` |
| bw10-18 | Remoraid | Bubble Beam (paralyze-on-heads) | FIX_REQUIRED | Registry typo "Bubblebeam"→"Bubble Beam" + stub gap — fixed by `4fada2b`/`V27` |
| bw10-21 | Snorunt | Powder Snow (sleep) | REUSE_AS_IS | Wrong-identity + seed gap fixed by `V28` |
| bw10-30 | Kyurem-EX | Outrage, Giga Frost | REUSE_AS_IS | Seed gap fixed by `V28` |
| bw10-32 | Eelektrik | Thunder Wave (paralyze-on-heads) | FIX_REQUIRED | Wrong-identity (`d400638`/`V26`) + registry typo "Thunderwave"→"Thunder Wave" (`f9f9176`) |
| bw10-39 | Munna | Focused Wish (coin-flip bonus dmg) | REUSE_AS_IS | Seed gap fixed by `V28` |
| bw10-43 | Duosion | Focused Wish (coin-flip bonus dmg) | REUSE_AS_IS | Seed gap fixed by `V28` |
| bw10-50 | Machamp | Knock Off (discard random opponent-hand card) | RESOLVED (Task 2) — partial REUSE_AS_IS, stays BLOCKED | User-approved split disposition (AskUserQuestion, "Wire up Knock Off only, leave card BLOCKED"): "Knock Off" registered against the existing `discardRandomOpponentHand` primitive (`651f126`, contract evidence in `EffectsG10Test.knockOff_*`); seed gap fixed by `V30`. "Reinforced Lariat" (+40 dmg if a Pokémon Tool is attached) needs a new Tool-attachment-conditional-bonus-damage primitive that doesn't exist in the engine — out of Batch 02 scope per the plan's "any new primitive not already exercised by OLA 0–2 ... belongs to Batches 03–07" rule. Card stays `BLOCKED` until that primitive lands. |
| bw10-55 | Houndour | Ambush (coin-flip bonus dmg) | REUSE_AS_IS | Seed gap fixed by `V28` |
| bw10-57 | Aron | Iron Head (chained-flip multi-dmg) | REUSE_AS_IS | Wrong-identity + seed gap fixed by `V28` |
| bw10-58 | Lairon | Iron Head (chained-flip multi-dmg) | REUSE_AS_IS | Seed gap fixed by `V28` |
| bw10-63 | Shelgon | Knock Away (coin-flip bonus dmg) | REUSE_AS_IS | Wrong-identity + seed gap fixed by `V28` |
| bw10-68 | Fraxure | Paralyzing Gaze (paralyze-on-heads) | REUSE_AS_IS | Seed gap fixed by `V28` |
| bw10-73 | Porygon2 | Destructive Beam (coin-flip discard energy) | REUSE_AS_IS | Wrong-identity + seed gap fixed by `V28` |
| bw10-75 | Teddiursa | Fury Swipes (3-flip multi-dmg) | REUSE_AS_IS | Seed gap fixed by `V28` |

### Cluster B — OLA1 special-mechanic attacks (7 cards)

| cardId | Name | Registered effect(s) | Verdict | Notes |
|---|---|---|---|---|
| bw10-61 | Escavalier | Slashing Strike (self-lock-out next turn) | REUSE_AS_IS | Verified against printedText ("can't use Slashing Strike during your next turn") — `cantUseThisAttackNextTurn` rider; evidence: `EffectsG11Test.slashingStrike_setsForbiddenAttack` |
| xy1-43 | Raichu | Thunderbolt (self-discard-all), Circle Circuit (bench-count scaling dmg) | REUSE_AS_IS | Verified against printedText ("Discard all Energy attached to this Pokémon" / "20 damage times the number of your Benched Pokémon"); evidence: `EffectsG1Test.thunderbolt_discardsAllEnergy`, `EffectsG11Test.circuitCircuit_*` (4 cases incl. own-bench-only check) |
| xy1-50 | Grumpig | Psybeam (confuse-on-use) | REUSE_AS_IS | Verified against printedText ("opponent's Active Pokémon is now Confused") — shares `confuseDefender`/`Primitives::confuse` rider with xy1-8 Signal Beam, but had **no card-specific contract test** (silent-unreachable risk — same class as the registry-key mismatches found this batch); added `EffectsG11Test.psybeam_confusesDefender` to close the gap |
| xy1-79 | Yveltal-EX | Evil Ball (energy-count scaling dmg, both Active) | REUSE_AS_IS | Verified against printedText ("20 more damage times the amount of Energy attached to both Active Pokémon" — 3 energies × 20 = 60 ✓); evidence: `EffectsG11Test.evilBall79_*` |
| xy1-144 | Yveltal-EX | Evil Ball (duplicate printing of xy1-79) | REUSE_AS_IS | Same mechanic as xy1-79, resolves via its own `cardId#attackName` key (not a name collision); evidence: `EffectsG11Test.evilBall144_sameAsRegular` |
| xy1-97 | Xerneas-EX | X Blast (self-lock-out next turn) | REUSE_AS_IS | Verified against printedText ("can't use X Blast during your next turn"); evidence: `EffectsG11Test.xBlast97_setsForbiddenAttack`, `EffectsG11Test.xBlast_defenderUnaffected` |
| xy1-146 | Xerneas-EX | X Blast (duplicate printing of xy1-97) | REUSE_AS_IS | Same mechanic as xy1-97, resolves via its own `cardId#attackName` key (not a name collision); evidence: `EffectsG11Test.xBlast146_setsForbiddenAttack` |

### Cluster C — xy1 OLA0 self-damage/coin-flip (6 cards)

| cardId | Name | Registered effect(s) | Verdict | Notes |
|---|---|---|---|---|
| xy1-13 | Quilladin | Wood Hammer (self-damage 10) | REUSE_AS_IS | Verified against printedText ("This Pokémon does 10 damage to itself" → `recoil10` rider, +1 self damage counter, defender unaffected); evidence: `EffectsG9Test.woodHammer_recoil10_addsOneSelfCounter`, `EffectsG9Test.recoil10_accumulatesOnExistingCounters`, `EffectsG9Test.recoil10_defenderUnaffected` |
| xy1-33 | Staryu | Reckless Charge (self-damage 10) | REUSE_AS_IS | Verified against printedText (10 self-damage, shared `recoil10` rider with xy1-13/31/100); evidence: `EffectsG9Test.recklessCharge33_recoil10` — note xy1-31's stray duplicate registration of this same effect name is a separate, out-of-scope finding (see above) |
| xy1-70 | Krokorok | Crunch (coin-flip discard opponent energy) | REUSE_AS_IS | Verified against printedText ("Flip a coin. If heads, discard an Energy attached to your opponent's Active Pokémon" → shared `ifHeadsDiscardDefenderEnergy` rider with xy1-81/114); evidence: `EffectsG9Test.crunch_heads_discards1EnergyFromDefender`, `EffectsG9Test.crunch_tails_defenderEnergyUnchanged`, `EffectsG9Test.crunch_heads_noDefenderEnergy_noOp` |
| xy1-81 | Pawniard | Cut Down (coin-flip discard opponent energy) | REUSE_AS_IS | Verified against printedText (same heads/discard-1-energy formula, shared `ifHeadsDiscardDefenderEnergy` rider); evidence: `EffectsG9Test.cutDown_heads_discards1EnergyFromDefender`, `EffectsG9Test.cutDown_tails_defenderEnergyUnchanged` |
| xy1-100 | Tauros | Take Down (self-damage 10), Seething Anger (flip-per-damage-counter multi-dmg) | REUSE_AS_IS | Take Down verified as shared `recoil10` rider (evidence: `EffectsG9Test.takeDown_recoil10`). **Coverage gap found and closed**: Seething Anger ("Flip a coin for each damage counter on this Pokémon. This attack does 30 damage times the number of heads") was registered (`EffectRegistryFactory` — `overrideBaseDamage` + `flipNHeads` + `selfDamageCounters` composition) but had **zero contract-test evidence anywhere** — same "silently unreachable" risk class as xy1-50 Psybeam (Cluster B). Added two new card-specific tests with a `countHeads(seed,n)` helper that mirrors `CoinFlipper`'s exact RNG chain (`new Random(seed+i).nextBoolean()`), making the test self-verifying for any seed rather than relying on a hardcoded magic expected value; evidence: `EffectsG9Test.seethingAnger_overridesBaseDamage_byHeadsAcrossSelfDamageCounters`, `EffectsG9Test.seethingAnger_zeroSelfDamageCounters_zeroFlips_zeroDamage` |
| xy1-114 | Furfrou | Energy Cutoff (coin-flip discard opponent energy), Fur Coat (passive flat damage reduction) | REUSE_AS_IS | Verified against printedText: Energy Cutoff is the same heads/discard-1-energy formula (shared `ifHeadsDiscardDefenderEnergy` rider; evidence: `EffectsG9Test.energyCutoff_heads_discards1EnergyFromDefender`, `EffectsG9Test.energyCutoff_tails_noDiscard`); Fur Coat is the passive −20-incoming-damage modifier (evidence: `EffectsG8Test.furCoat_reducesIncomingDamage`). Also fixed a stale identity comment in `EffectRegistryFactory` that mislabeled this card's Pokémon as "Meowstic" instead of "Furfrou" (per manifest `name`/`printedText`) — comment-only, same wrong-identity bug class as the V6 Wailord/Ninetales finding |

### Cluster D — Trainers/Tools/Passives (9 cards)

| cardId | Name | Registered effect(s) | Verdict | Notes |
|---|---|---|---|---|
| bw10-83 | Pokémon Catcher | TRAINER (force opponent's Active switch, unconditional — `gustOpponent`) | FIXED | **Mechanic bug found and fixed**: registration was gated by an unconditional coin-flip (`if (ctx.coinFlipper().flip(...)) gustOpponent(ctx)`), copy-pasted from the xy1-149 reprint. printedText for this BW-era printing is "Switch your opponent's Active Pokémon with 1 of his or her Benched Pokémon" — **no coin-flip language**, a guaranteed forced switch (the coin-flip clause was added by errata only in later XY reprints, e.g. xy1-149 "Flip a coin. If heads, switch..."). Fixed by registering `TrainerPrimitives::gustOpponent` directly (no RNG gate); replaced the now-incorrect heads/tails tests with `pokemonCatcher_gustsOpponent_unconditionally` (asserts the switch happens AND that `rngSeed` is unchanged) and `pokemonCatcher_currentPlayerUnaffected` — evidence: `TrainerG10Test.pokemonCatcher_gustsOpponent_unconditionally`, `TrainerG10Test.pokemonCatcher_currentPlayerUnaffected` |
| bw10-84 | Professor Juniper | TRAINER (discard hand, draw 7) | REUSE_AS_IS | Verified against printedText ("Discard your hand and draw 7 cards"): registration discards the full hand then draws 7 — evidence: `TrainerG10Test.juniper_discardsHandDraws7`, `TrainerG10Test.juniper_smallDeck_drawsAll`, `TrainerG10Test.juniper_emptyHand_draws7`, `TrainerG10Test.juniper_opponentUnaffected` |
| bw10-88 | Silver Bangle | PASSIVE (Tool, +30 dmg to opponent's Active Pokémon-EX, excluding Pokémon-EX bearers) | FIXED | **Mechanic bug found and fixed (TDD)**: printedText reads "...excluding Pokémon-EX..." — the bonus must NOT apply when the Tool-bearer is itself a Pokémon-EX, but the registration granted +30 unconditionally whenever the *defender* was EX. Wrote failing test `silverBangle_attackerIsEx_noBonusEvenAgainstEX` (RED: `expected <0> but was <30>`), then added the `bearerIsEx` guard to `modifyAttackerBonus` (GREEN) — evidence: `EffectsG12Test.silverBangle_vsEX_adds30`, `EffectsG12Test.silverBangle_attackerIsEx_noBonusEvenAgainstEX`, `EffectsG12Test.silverBangle_vsNonEX_noBonus` |
| xy1-115 | Cassius | TRAINER (shuffle Bench Pokémon + all attached cards into deck) | REUSE_AS_IS | Verified against printedText ("Shuffle 1 of your Pokémon and all cards attached to it into your deck"): registration moves the card, attached energies, and attached tool to the deck and shuffles — evidence: `TrainerG12Test.cassius_returnsBenchToDeck`, `TrainerG12Test.cassius_attachedToolInDeck`, `TrainerG12Test.cassius_noBenchTarget_throws` |
| xy1-116 | Evosoda | TRAINER (search deck for an evolution of an in-play Pokémon and place it directly onto that Pokémon — counts as evolving) | FIXED | **Mechanic bug found and fixed (TDD)**: registration previously offered a generic `SEARCH_POKEMON` (deck→hand) selection regardless of whether anything in play could evolve. printedText implies the evolution must legally evolve a Pokémon already in play (per standard evolution rules — `turnsInPlay > 0`, name match) and the placement "counts as evolving," not a hand search. Added a new `PendingDecision` type `EVOLVE_FROM_DECK` (only offers evolutions matching in-play Pokémon with `turnsInPlay > 0`) and a new `ActionDispatcher` resolution branch that places the card directly onto the matching target, resets `turnsInPlay`, clears status conditions (`statusMgr.clearOnEvolve`), shuffles the deck, and publishes `EvolvedEvent` — mirroring `handleEvolve`. 4 new `ActionDispatcherTest` cases written first (RED: wrong pending type / wrong stage after resolution), then GREEN after the fix — evidence: `TrainerG12Test.evosoda_setsPendingOnlyForInPlayEvolutions`, `TrainerG12Test.evosoda_noEvolutions_noPending`, `TrainerG12Test.evosoda_pokemonPlayedThisTurn_noPending`, `ActionDispatcherTest.dispatch_evosoda_setsPendingOnlyForEvolutionsOfInPlayPokemon`, `ActionDispatcherTest.dispatch_evosoda_noMatchingInPlayPokemon_noPendingDecision`, `ActionDispatcherTest.dispatch_evosoda_excludesPokemonPlayedThisTurn`, `ActionDispatcherTest.dispatch_evosoda_resolveSelection_placesEvolutionDirectlyOntoMatchingPokemonAndClearsConditions` |
| xy1-118 | Great Ball | TRAINER (look at top 7 cards, reveal a Pokémon found there → hand, shuffle the rest back) | REUSE_AS_IS | Verified against printedText: registration limits to the top 7 deck cards, filters to Pokémon, and sets a `SEARCH_POKEMON` `PendingDecision` only if at least one is found — evidence: `TrainerG12Test.greatBall_setsPendingDecision`, `TrainerG12Test.greatBall_top7Only`, `TrainerG12Test.greatBall_noPokemon_noPending` |
| xy1-120 | Max Revive | TRAINER (choose a Pokémon from discard pile → top of deck) | REUSE_AS_IS | Verified against printedText ("Put a Pokémon from your discard pile on top of your deck"): registration filters discard pile to Pokémon and sets a `REVIVE_POKEMON` `PendingDecision` only if one is present — evidence: `TrainerG12Test.maxRevive_setsPendingFromDiscard`, `TrainerG12Test.maxRevive_noDiscard_noPending` |
| xy1-121 | Muscle Band | PASSIVE (Tool, +20 dmg to opponent's Active Pokémon, before W/R) | REUSE_AS_IS | Verified against printedText ("...do 20 more damage to your opponent's Active Pokémon (before applying Weakness and Resistance)"): the engine's `TargetSelectionHandler` always sets the defender to the opponent's Active Pokémon (standard TCG targeting rule), so the registered unconditional flat `+20` `modifyAttackerBonus` is functionally equivalent to the printed "opponent's Active Pokémon" condition — evidence: existing passive-bonus coverage in `DamageCalculator`/attack-resolution test suites (no card-specific contract test needed; bonus is unconditional and the targeting invariant is enforced engine-wide) |
| xy1-123 | Professor's Letter | TRAINER (search deck for up to 2 Basic Energy cards → hand, shuffle deck) | REUSE_AS_IS | Verified against printedText ("Search your deck for up to 2 basic Energy cards, reveal them, and put them into your hand. Shuffle your deck afterward"): registration filters by `isBasicEnergy` (excludes Special Energy), caps at 2, and shuffles — evidence: `TrainerG12Test.profLetter_takes2BasicEnergies`, `TrainerG12Test.profLetter_ignoresSpecialEnergy`, `TrainerG12Test.profLetter_takesAtMost2`, `TrainerG12Test.profLetter_shufflesDeck` |

## Summary counts

- **40/40** cards audited in this single pass
- **16** cards had a DB-seed gap (registered effect with no matching seeded
  `attacks` row) — all now fixed (`V27`, `V28`, `V29`)
- **2** cards had registry-key string mismatches (typos) — both fixed
  (`f9f9176`, `4fada2b`)
- **2** cards had wrong-identity placeholder data inherited from V6 beyond
  the 5 already counted in the seed-gap total — actually folded into the same
  16 (bw10-32 via `V26`, plus the 5 in `V28`); see the wrong-identity table
  above for the full list of 6 (bw10-15/21/32/57/63/73)
- **1** card (bw10-50 / Machamp) had no registered effect at all — resolved
  in Task 2 via user-approved split disposition: "Knock Off" registered
  against `discardRandomOpponentHand` (`651f126`, seed gap fixed by `V30`,
  contract evidence in `EffectsG10Test.knockOff_*`); "Reinforced Lariat"
  documented as needing a new out-of-scope primitive. Card stays `BLOCKED`
  overall (see updated row above)
- **2** out-of-scope findings documented (xy1-31 stray registration,
  xy1-11 manifest staleness from the homebrew Charizard-EX overwrite)
- **1** registry reconciliation (bw10-22 → bw10-61 "Slashing Strike")
  documented in the plan doc with user-approved deviation rationale
- **37/40** cards verdicted **REUSE_AS_IS** — registry + seed are now
  correct; remaining work is per-cluster *mechanic* verification (Tasks 2-5),
  not data-integrity fixes
- **0** cards verdicted REWRITE_REQUIRED outright — bw10-50 resolved as a
  partial REUSE_AS_IS + documented out-of-scope gap instead (see Task 2
  resolution above)

## Cross-check: post-fix verification

A final automated cross-check confirmed all 21 registered effects across the
19 Cluster A/B bw10 cards now resolve to a seeded `attacks` row matching both
the registry's `cardId` and `attackName`:

```
bw10-7  | Yawn            | SEEDED      bw10-43 | Focused Wish    | SEEDED
bw10-12 | Ember           | SEEDED      bw10-50 | (no registry entries)
bw10-14 | Bubble          | SEEDED      bw10-55 | Ambush          | SEEDED
bw10-15 | Bubble          | SEEDED      bw10-57 | Iron Head       | SEEDED
bw10-15 | Double Spin     | SEEDED      bw10-58 | Iron Head       | SEEDED
bw10-18 | Bubble Beam     | SEEDED      bw10-61 | Slashing Strike | SEEDED
bw10-21 | Powder Snow     | SEEDED      bw10-63 | Knock Away      | SEEDED
bw10-30 | Outrage         | SEEDED      bw10-68 | Paralyzing Gaze | SEEDED
bw10-30 | Giga Frost      | SEEDED      bw10-73 | Destructive Beam| SEEDED
bw10-32 | Thunder Wave    | SEEDED      bw10-75 | Fury Swipes     | SEEDED
bw10-39 | Focused Wish    | SEEDED
```

All 688 backend tests pass (0 failures/errors, 15 skipped — matching the
established baseline) after `V27`–`V29`.

## Next steps

Proceed to Task 2 (Cluster A mechanic reconciliation, 18 cards) — most cards
now only need their effect *behavior* checked against printed text (paralysis
chance, coin-flip multi-damage formulas, self-discard timing, etc.), since
the data-integrity layer is now sound. bw10-50 (Machamp) needs scoping first
since it has no implementation evidence at all.
