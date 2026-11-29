# Batch 07: Remaining xy1/bw10 — Part A (Draw, Conditionals, Switch, Heal, Lock)

Date: 2026-06-09
Branch target: `feature/card-certification-batch-07`
Base branch: `feature/card-certification-batch-06`
Program position: item 8 of the Program Sequence in
`docs/superpowers/plans/2026-06-07-card-certification-foundation.md`
(Batch 06 delivered: 19 cards CERTIFIED — total certified pool: 153/461).

**Format: Lightweight** — see foundation plan §Batch Execution Formats.

---

## Batch 07 Result

**To be filled after execution.**

---

## Why these cards

This batch completes the remaining `xy1` and `bw10` cards whose attack and ability mechanics are
implementable with at most simple new primitives — one to five lines each. Cards requiring
complex multi-step mechanics (Fossil reveals, iterative energy reassignment, attack-cost
reduction abilities, multi-target counter distribution) are deferred to Batch 08.

**55 new CERTIFIED** + **4 IN_REVIEW promoted** = **55 total new CERTIFIED** cards.
Pool after batch: **153 + 55 = 208 CERTIFIED**, BLOCKED → 244, IN_REVIEW → 5.

Three card families remain explicitly deferred out of Batch 07 scope:
- Special Energy (`xy1-130` DCE, `xy1-131` Rainbow Energy, `bw10-91` Plasma Energy) → Batch 08 (energy system).
- Fossil Item cards (`bw10-79`, `bw10-82`, `bw10-87`) → Batch 08 (Fossil reveal mechanic).
- Iterative energy (`xy1-93` Aromatisse, `bw10-16` Blastoise, `bw10-74` Porygon-Z),
  counter distribution (`bw10-104` Dusknoir), and Propagation (`bw10-102` Exeggcute) remain IN_REVIEW.

---

## New Engine Primitives Required

All 17 primitives live in `Primitives.java`. Test coverage in new `EffectsG17Test`.

| ID  | Signature | Description |
|-----|-----------|-------------|
| P-1 | `drawCards(ctx, int n)` | Draw n cards from attacker's deck |
| P-2 | `drawUntilHandSizeN(ctx, int n)` | Draw until hand contains n cards (no-op if already ≥n) |
| P-3 | `bonusDamageIfDefendingIsTeamPlasma(ctx, int bonus)` | +bonus if defending Pokémon has Team Plasma subtype |
| P-4 | `bonusDamageIfDefendingIsEX(ctx, int bonus)` | +bonus if defending Pokémon has EX subtype |
| P-5 | `selfSwitchWithBench(ctx)` | Swap attacker's Active with a chosen Bench slot (attackTargetBenchIndex selects the bench Pokémon to swap in; null → no-op) |
| P-6 | `healOneOfYourPokemon(ctx, int amount)` | Heal `amount` from one of the attacker's Pokémon chosen via `attackTargetBenchIndex` (null → heal Active) |
| P-7 | `healAllBenched(ctx, int amount)` | Heal `amount` from each of the attacker's Benched Pokémon |
| P-8 | `reduceDefenderDamageNextTurn(ctx, int amount)` | Sets a flag on defending Pokémon's slot so its attacks do `amount` less damage next turn; cleared at start of that Pokémon's owner's turn |
| P-9 | `bonusDamageIfHasTool(ctx, int bonus)` | +bonus if the attacking Pokémon has a Tool attached |
| P-10 | `lockOpponentSupporterNextTurn(ctx)` | Sets a flag on opponent's state: cannot play Supporter cards next turn; cleared at start of opponent's next turn |
| P-11 | `discardTypedEnergyFromDefender(ctx, EnergyType type)` | Discard 1 energy of `type` from the defending Pokémon (no-op if none present) |
| P-12 | `bonusDamagePerEnergyOnDefending(ctx, int bonus)` | +bonus × (total energy count on defending Pokémon) |
| P-13 | `bonusDamageIfDefendingIsType(ctx, EnergyType type, int bonus)` | +bonus if defending Pokémon's type matches `type` |
| P-14 | `searchDeckForNBasicToBench(ctx, EnergyType typeFilter, int n)` | Put up to n Basic Pokémon matching `typeFilter` from deck onto Bench (typeFilter null = any type) |
| P-15 | `discardAllToolsFromOpponent(ctx)` | Remove all Tool cards from each of the opponent's Pokémon |
| P-16 | `discardAnyEnergyFromDefender(ctx)` | Discard 1 energy (any type) from defending Pokémon |
| P-17a | `searchDeckForTypedEnergyAndAttachToSelf(ctx, EnergyType type)` | Search deck for 1 Energy of `type`, attach to attacker, shuffle deck |
| P-17b | `searchDeckForBasicEnergyAndAttachToAny(ctx)` | Search deck for 1 basic Energy card, attach to a chosen Pokémon (`attackTargetBenchIndex` null → Active), shuffle deck |

### State flags required

**For P-8** (`reduceDefenderDamageNextTurn`):
Add to `GameState.BenchSlot` (or whichever per-slot state carrier exists):
```java
private int incomingDamageReductionNextTurn; // cleared at start of slot owner's turn
```
Check in `DamageCalculationHandler` after W/R: subtract reduction, min 0.
Cleared in `TurnManager.startTurn` for each of the active player's Pokémon.

**For P-10** (`lockOpponentSupporterNextTurn`):
Add to `GameState.PlayerState`:
```java
private boolean cannotPlaySupporterNextTurn;
```
Check in `ActionDispatcher.handlePlayTrainer` when trainer has Supporter subtype.
Cleared in `TurnManager.startTurn`.

---

## Inline Card Audit

### REUSE_AS_IS — existing primitives only

> No new attack-effect code. Manifest + test citation only.

| Card | Name | Attacks / mechanics | Primitives used |
|------|------|---------------------|-----------------|
| `xy1-7` | Ledian | Tackle: 10 to 1 Benched | P-2 `damageSingleBenchTarget` |
| `xy1-8` ★IR | Volbeat | Luring Glow: force bench switch. Signal Beam: Confuse | P-4 `forceOpponentBenchSwitch` + `confuse` |
| `xy1-10` | Pansage | Vine Whip: heal 10 from self | `healSelf(10)` |
| `xy1-12` | Chespin | Pin Missile: flip 4, 10× heads | `flipNHeads(4) × 10` |
| `xy1-20` | Slugma | Flamethrower: discard 1 Energy | `discardOneEnergy` |
| `xy1-22` | Pansear | Live Coal: discard 1 Energy | `discardOneEnergy` |
| `xy1-36` | Corsola | Refresh: heal 30 + clear status. Spiny Rush: flip-till-tails × 20 | `healSelfAndClearStatus(30)` + `flipUntilTails × 20` |
| `xy1-37` | Panpour | Wave Splash: +20 if heads | `ifHeads + 20` |
| `xy1-52` | Whirlipede | Continuous Tumble: flip-till-tails × 30 | `flipUntilTails × 30` |
| `xy1-54` | Phantump | Astonish: discard random card from opponent's hand. Hook: simple | `discardRandomOpponentHand` |
| `xy1-55` | Trevenant | Forest's Curse: already registered (Batch 05). Tree Slam: 20 to 2 Benched | `damageTwoBenchTargets(20)` |
| `xy1-59` | Dugtrio | Earthquake: 10 to each own Benched. Rock Tumble: ignore Resistance | `damageEachOwnBenched(10)` + `ignoreResistance` |
| `xy1-65` | Timburr | Pummel: +20 if heads | `ifHeads + 20` |
| `xy1-66` | Gurdurr | Pummel: +20 if heads. Hammer Arm: discard top of opponent's deck | `ifHeads + 20` + `millNCards(1)` |
| `xy1-73` | Zoroark | Corner: can't retreat. Night Claw: if tails discard 2 Energy | `cantRetreatOnDefender` + `ifTails discardNEnergies(2)` |
| `xy1-75` | Inkay | Tackle: ignore Resistance | `ignoreResistance` |
| `xy1-84` | Doublade | Dual Blades: flip 2, 30× heads | `flipNHeads(2) × 30` |
| `xy1-90` | Wigglytuff | Balloon Barrage: 20× total Energy. Double-Edge: self 10 | `totalActiveEnergyCount × 20` + `damageSelf(10)` |
| `xy1-98` | Doduo | Double Hit: flip 2, 30× heads | `flipNHeads(2) × 30` |
| `xy1-99` | Dodrio | Rage: +10 per damage counter on self. Endeavor: flip 2, +20× heads | `selfDamageCounters × 10` + `flipNHeads(2) + 20` |
| `xy1-102` | Taillow | Aerial Ace: +30 if heads | `ifHeads + 30` |
| `xy1-106` | Bidoof | Hyper Fang: if tails does nothing | `ifTails overrideBaseDamage(0)` |
| `xy1-109` | Herdier | Bite: +20 if heads | `ifHeads + 20` |
| `bw10-19` | Octillery | Sharpshooting: 30 to 1 Benched. Bubble Beam: +0 if heads Paralyzed | `damageSingleBenchTarget(30)` + `ifHeads paralyze` |
| `bw10-26` | Abomasnow | Razor Leaf: both sides Confused | `confuse + confuseSelf` |
| `bw10-29` | Ducklett | Splatter: 20 to 1 Benched | `damageSingleBenchTarget(20)` |
| `bw10-34` | Drifloon | Creepy Wind: if heads Confused. Wind Blast: 40 to 1 Benched | `ifHeads confuse` + `damageSingleBenchTarget(40)` |
| `bw10-59` | Aggron | Knock Back: force switch. Aura of the Land: 20 to each Benched both sides | `forceOpponentBenchSwitch` + `damageEachBothSidesBenched(20)` |
| `bw10-76` | Ursaring | Adrenalash: next-turn self +50. Strength: simple | `selfAttackBoostNextTurn(50)` |
| `bw10-93` ★IR | G Scope | G Scope: 100 to 1 Benched (no W/R) | `damageSingleBenchTarget(100)` |

**30 REUSE_AS_IS cards (28 BLOCKED + 2 IN_REVIEW).**

---

### NEW_TEST_REQUIRED — uses at least one new Batch 07 primitive

| Card | Name | Attacks | New primitives |
|------|------|---------|---------------|
| `xy1-3` | Weedle | Leaf Munch: +20 if defending is Grass | P-13 |
| `xy1-27` | Fletchinder | Flame Charge: search deck for Fire Energy, attach to self, shuffle. Fire Wing: simple | P-17a |
| `xy1-39` | Froakie | Bounce: if heads self-switch | P-5 (inside ifHeads) |
| `xy1-45` | Electrode | Eerie Impulse: if heads discard any Energy from 1 opponent's Pokémon (bench-targeted or active). Rollout: simple | P-16 (inside ifHeads) |
| `xy1-57` ★partial | Gourgeist | Eerie Voice: 2 damage counters on each opponent's Pokémon | `damageEachOpponentPokemon(20)` — REUSE_AS_IS. Spirit Scream: deferred to Batch 08. **Card remains BLOCKED.** |
| `xy1-63` | Lunatone | Double Draw: draw 2. Moonblast: reduce defender's attacks by 20 next turn | P-1 + P-8 |
| `xy1-68` | Sableye | Filch: draw 1. Rip Claw: if heads discard any Energy from defender | P-1 + P-16 |
| `xy1-71` | Krookodile | Bother: if heads lock opponent's Supporter next turn. Knock Back: force switch | P-10 (inside ifHeads) + `forceOpponentBenchSwitch` |
| `xy1-87` | Jigglypuff | Rollout: discard Darkness Energy from opponent's Active | P-11 (`EnergyType.DARKNESS`) |
| `xy1-89` ★IR | Wigglytuff | Gather Energy: search deck for basic Energy, attach to 1 of your Pokémon. Hocus Pinkus: defender can't attack next turn | P-17b + `cantAttackOnDefender` |
| `xy1-91` | Mr. Mime | Massage: heal 60 from 1 Benched. Slap Down: flip 2, +20× heads | P-6 + `flipNHeads(2) + 20` |
| `xy1-92` | Spritzee | Sweet Scent: heal 20 from 1 of your Pokémon. Flop: simple | P-6 |
| `xy1-110` | Stoutland | Bite Off: +60 if defender is EX. Wild Barking: 20 to 1 Benched | P-4 + `damageSingleBenchTarget(20)` |
| `xy1-113` | Fletchling | Me First: draw 1. Peck: simple | P-1 |
| `bw10-1` ★IR | Surskit | Sweet Scent: heal 20 from 1 of your Pokémon | P-6 |
| `bw10-5` | Tropius | Return: draw until hand has 6. Energy Press: +20 per Energy on defending | P-2 + P-12 |
| `bw10-10` | Genesect | Call for Family: put 2 Grass Basic from deck onto Bench. Jet Impact: +20 if heads | P-14 (`EnergyType.GRASS, 2`) + `ifHeads + 20` |
| `bw10-17` | Lapras | Cleanse Away: heal 30 from each Benched. Surf: simple | P-7 |
| `bw10-40` | Musharna | Precognitive Dream: draw 3, this Pokémon Asleep. Psybeam: Confused | P-1 + `sleepSelf` + `confuse` |
| `bw10-44` | Reuniclus | Barrier Attack: defender attacks for 20 less next turn. Telekinesis: self-switch | P-8 + P-5 |
| `bw10-50` | Machamp | Knock Off: discard random card from opponent's hand. Reinforced Lariat: +40 if has Tool | `discardRandomOpponentHand` + P-9 |
| `bw10-52` | Sawk | Kick of Righteousness: +40 if defending is Team Plasma. Low Sweep: simple | P-3 |
| `bw10-56` | Houndoom | Dark Clamp: can't retreat. Blazing Claws: +60 if defending is Team Plasma | `cantRetreatOnDefender` + P-3 |
| `bw10-71` | Kangaskhan | Call for Family: put 2 Basic (any type) from deck onto Bench. Comet Punch: flip 4, 20× heads | P-14 (`null, 2`) + `flipNHeads(4) × 20` |
| `bw10-77` | Chatot | Misinformation: discard all Tools from each opponent's Pokémon. Tone-Deaf: Confused | P-15 + `confuse` |
| `bw10-103` | Virizion | Double Draw: draw 2. Leaf Wallop: next turn self +40 more damage | P-1 + `selfAttackBoostNextTurn(40)` |

★IR = promoted from IN_REVIEW to CERTIFIED.
★partial = `xy1-57` Gourgeist has one REUSE attack and one deferred attack — **card stays BLOCKED** until Spirit Scream is covered in Batch 08.

**25 NEW_TEST_REQUIRED cards (23 BLOCKED + 2 IN_REVIEW).**

---

### IN_REVIEW (remains)

| Card | Name | Blocking gap |
|------|------|--------------|
| `xy1-93` | Aromatisse | Fairy Transfer: iterative energy reassignment |
| `bw10-16` | Blastoise | Deluge: iterative energy attach |
| `bw10-74` | Porygon-Z | Plasma Transfer: iterative energy reassignment |
| `bw10-102` | Exeggcute | Propagation: ability from discard pile |
| `bw10-104` | Dusknoir | Sinister Hand: multi-target counter move |

---

### BLOCKED (unchanged — deferred to Batch 08)

The following cards remain BLOCKED in this batch. Their primary blocking gaps are noted:

**xy1 deferred:**
`xy1-4` Kakuna (Harden: prevent-all-damage-next-turn flag),
`xy1-5` Beedrill (if-all-3-heads Paralyze combo),
`xy1-11` Simisage (Torment: lock specific attack),
`xy1-17` Vivillon (player-choice status; diverse-Energy count),
`xy1-18` Skiddo / `xy1-19` Gogoat (search deck for Supporter),
`xy1-21` Magcargo (discard-top-if-typed attach),
`xy1-25` Braixen (look-at-top-3 reorder),
`xy1-28` Talonflame (shuffle opponent hand + draw 4),
`xy1-34` Starmie (bonus if has Energy of type),
`xy1-35` Lapras (attach from discard per flip),
`xy1-38` Simipour (put discard card on top of deck),
`xy1-48` Arbok (no-Abilities-until-next-turn flag),
`xy1-57` Gourgeist (Spirit Scream: set HP equal),
`xy1-58` Diglett (look at opponent's top card + may discard),
`xy1-60` Rhyhorn (discard-top-if-typed attach to self),
`xy1-61` Rhydon (mill if all-2-heads combo),
`xy1-62` Rhyperior (flip per Fighting Energy),
`xy1-64` Solrock (bonus if named partner on Bench),
`xy1-72` Zorua (search deck for any card),
`xy1-77` Malamar (defender flips before attacking),
`xy1-78` Yveltal (attach Darkness Energy from discard to Bench),
`xy1-96` Xerneas (Geomancy: multi-bench energy attach),
`xy1-130` Double Colorless Energy (Special Energy system),
`xy1-131` Rainbow Energy (Special Energy system).

**bw10 deferred:**
`bw10-4` Cradily (search for Stage 2 per Energy),
`bw10-8` Accelgor (bonus if partner Escavalier was KO'd),
`bw10-13` Volcarona (reveal-top-5 Team Plasma to hand + Leech Life),
`bw10-22` Glalie (move Energy to own Bench),
`bw10-24` Relicanth (retrieve Fossil Items from discard),
`bw10-28` Carracosta (bonus if discard Fossil Item),
`bw10-33` Eelektross (discard-multiple + bonus per discarded),
`bw10-35` Drifblim (Drifting Balloon: reduce attack cost; Derail: discard Special Energy),
`bw10-36` Uxie (distribute 3 counters: needs player choice),
`bw10-38` Azelf (self-switch + move Special Energy on opponent),
`bw10-41` Sigilyph (Toolbox: 4 tools per Pokémon),
`bw10-42` Solosis (Harden-style prevent-all-damage),
`bw10-46` Golurk (does nothing if Team Plasma in play),
`bw10-48` Machoke (bonus if self HP ≤ 10),
`bw10-51` Throh (base damage minus retreat cost colorless count),
`bw10-54` Archeops (override base if HP ≤ 50),
`bw10-67` Axew (search deck for named Supporter),
`bw10-69` Haxorus (Energy-count multiplier + KO if Team Plasma),
`bw10-70` Druddigon (does nothing unless all-2-heads; ignoreEffects),
`bw10-78` Caitlin (Supporter effect unknown),
`bw10-79` Cover Fossil / `bw10-82` Plume Fossil / `bw10-87` Root Fossil Lileep (Fossil mechanic),
`bw10-80` Energy Retrieval / `bw10-85` Rare Candy (Trainer Items),
`bw10-91` Plasma Energy (Special Energy).

---

## Scope and Completion Boundary

Complete only when:

- every promoted manifest entry is `CERTIFIED` with `textVerified`, `rulingVerified`,
  `currentRulesVerified` all `true`, and at least one `contractTest` and one `integrationTest`
  each naming a real, passing test method;
- all 17 new primitives (P-1 through P-17b) exist in `Primitives.java` and are covered
  by at least one test in `EffectsG17Test`;
- P-8 (`reduceDefenderDamageNextTurn`) flag added to the per-slot state and cleared by `TurnManager`;
- P-10 (`lockOpponentSupporterNextTurn`) flag added to `GameState.PlayerState` and cleared by `TurnManager`;
- `CardCertificationManifestCoverageTest` passes with:
  - CERTIFIED: **208**
  - BLOCKED: **244**
  - IN_REVIEW: **5**
- `mvn -f BE/pom.xml clean verify` passes.

Out of scope: all `xy1` and `bw10` cards listed in the BLOCKED section above, all `sv3pt5` cards
(Batches 09–11), and any card not named in this plan.

---

## Reference: New call sites summary

| Feature | File | Where |
|---------|------|-------|
| P-8 slot flag | `GameState` (per-slot or active-slot) | New `incomingDamageReductionNextTurn` int |
| P-8 check | `DamageCalculationHandler` | Subtract reduction after W/R calc, min 0 |
| P-8 clear | `TurnManager.startTurn` | Reset active Pokémon's reduction flag |
| P-10 flag | `GameState.PlayerState` | New `cannotPlaySupporterNextTurn` boolean |
| P-10 check | `ActionDispatcher.handlePlayTrainer` | Throw if Supporter and flag set |
| P-10 clear | `TurnManager.startTurn` | Reset the playing player's flag |
| All P-x impl | `Primitives.java` | New static methods |
| All registrations | `EffectRegistryFactory` | New `registerG17()` method called from init |
| All tests | `EffectsG17Test.java` | New test class (create if ≥5 new test methods, else add to G16) |
