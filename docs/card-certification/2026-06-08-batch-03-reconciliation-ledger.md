# Batch 03 Reconciliation Ledger

Date: 2026-06-08  
Source: `EffectRegistryFactory.java` + G-test files + manifest inspection

Legend — Verdict codes  
`REUSE_AS_IS` — registry + test already correct; update manifest evidence only.  
`NEW_TEST_REQUIRED` — registry entry exists but no contract test names this cardId.  
`FIX_REQUIRED` — at least one attack is missing a registry entry; add it then test.  
`IN_REVIEW` — requires a player-choice mechanic not currently routable from AttackContext
              (no bench-targeting parameter in AttackAction record); document gap.

---

## Cluster A — Poison Attacks (4)

### xy1-1 Venusaur-EX
- printedText: Poison Powder [G,G,C] 60 — Poison; Jungle Hammer [G,G,G,C] 90 — heal 30 from self
- rulings: no errata; Poison applies end-of-turn counter each turn until cured
- implementation: `r.registerAttack("xy1-1","Poison Powder", poisonDefender)` L83; `r.registerAttack("xy1-1","Jungle Hammer", heal30Self)` L221
- tests: EffectsG1Test "Poison Powder (xy1-1)" L60; "Jungle Hammer (xy1-1)" L227 + L235
- **Verdict: REUSE_AS_IS** — 4 contract tests across 2 attacks; EX rule-box is a deck-building constraint, not an attack effect

### xy1-141 Venusaur-EX (Full Art) — reprint
- printedText: identical attacks to xy1-1
- implementation: `r.registerAttack("xy1-141","Poison Powder", poisonDefender)` L87; `r.registerAttack("xy1-141","Jungle Hammer", heal30Self)` L223
- reprint rule: reuse xy1-1 contract evidence; no duplicate test needed
- **Verdict: REUSE_AS_IS** — cite xy1-1 tests as reprint evidence

### xy1-51 Venipede
- printedText: Poison Sting [G] 10 — Poison
- implementation: `r.registerAttack("xy1-51","Poison Sting", poisonDefender)` L86
- existing tests: EffectsG2Test L62 places xy1-51 as a bench Pokémon object in a spread-damage test; it does NOT test Poison Sting as the attacking move
- **Verdict: NEW_TEST_REQUIRED** — registry exists; add contract case: `xy1-51 Poison Sting → defender.status == POISONED`

### xy1-53 Scolipede
- printedText: Poison Ring [G,G,C] 70 — Poison + cantRetreat; Random Peck [C] 20+ — flip 2, +20 per heads
- implementation: Poison Ring L111 (rider: poison + cantRetreat); Random Peck L175 (flip2plus20each)
- tests: EffectsG1Test L102 — "Poison Ring (xy1-53)" exists. Random Peck for xy1-53 has no named test (L175 registers it but grep finds no test for xy1-53 + Random Peck)
- **Verdict: FIX_REQUIRED** — Poison Ring is proven; add Random Peck contract test for xy1-53

---

## Cluster B — Paralysis Attacks (7)

### xy1-42 Pikachu
- printedText: Nuzzle [C] — flip, if heads Paralyze; Quick Attack [C,C] 20+ — flip, if heads +10
- implementation: Nuzzle L121 (ifHeadsParalyze); Quick Attack L158 (ifHeadsPlus10)
- tests: EffectsG1Test L112 heads/L121 tails (Nuzzle); L159 heads/L168 tails (Quick Attack)
- **Verdict: REUSE_AS_IS** — 4 contract tests

### xy1-101 Dunsparce
- printedText: Glare [C] — flip, if heads Paralyze; Second Bite [C,C] 10+ — +10 per damage counter on defender
- implementation: Glare L123 (ifHeadsParalyze); Second Bite L202
- tests: EffectsG1Test L199 tests Second Bite. No test found for Glare on xy1-101.
- **Verdict: NEW_TEST_REQUIRED** — add Glare heads/tails contract cases for xy1-101

### xy1-16 Spewpa
- printedText: Stun Spore [G,C,C] 40 — flip, if heads Paralyze
- implementation: L119 (ifHeadsParalyze) — registry entry correct
- tests: NO_TEST in baseline; no grep hit for xy1-16 in test files
- **Verdict: NEW_TEST_REQUIRED**

### xy1-32 Cloyster
- printedText: Clamp Crush [W,C] 30 — flip, if heads Paralyze AND discard 1 Energy from that Pokémon; Spike Cannon [W,W,C] 30× — flip 5, ×30 per heads
- implementation: Spike Cannon L164 (flipNHeads×30); Clamp Crush is NOT registered — paralysis+discard-energy combo is missing
- tests: NO_TEST for either attack
- **Verdict: FIX_REQUIRED** — register Clamp Crush (ifHeads → paralyze + discardOneEnergyFromDefender); add contract tests for both attacks

### xy1-40 Frogadier
- printedText: Lick [W,C] 30 — flip, if heads Paralyze
- implementation: L120 (ifHeadsParalyze) — correct
- tests: NO_TEST
- **Verdict: NEW_TEST_REQUIRED**

### xy1-88 Jigglypuff
- printedText: Body Slam [F,C] 20 — flip, if heads Paralyze
- implementation: L122 (ifHeadsParalyze) — correct; separate registry entry from xy1-89 Wigglytuff (confirmed no cross-resolve)
- tests: NO_TEST
- **Verdict: NEW_TEST_REQUIRED**

### xy1-105 Delcatty
- printedText: Energy Salon [C] — search deck for 3 different basic Energy types → hand + shuffle; Fake Out [C,C] 30 — flip, if heads Paralyze
- implementation: Fake Out L124 (ifHeadsParalyze) ✓; Energy Salon NOT registered
- tests: NO_TEST for either
- **Verdict: FIX_REQUIRED** — register Energy Salon (search deck for one of each available energy type, take up to 3 different types, add to hand, shuffle); add tests for both attacks

---

## Cluster C — Confusion and Sleep Attacks (8)

### xy1-8 Volbeat
- printedText: Luring Glow [G] — switch 1 of opponent's Benched Pokémon with opponent's Active; Signal Beam [G,C] 30 — Confuse
- implementation: Signal Beam L90 (confuseDefender) ✓; Luring Glow NOT registered
- tests: EffectsG1Test L67 tests Signal Beam only
- engine gap: AttackAction record carries no targetBenchIndex; Luring Glow requires attacking player to choose which opponent bench slot comes up — engine cannot route this choice from attack context without a PendingDecision follow-up
- **Verdict: IN_REVIEW (Luring Glow)** — Signal Beam certifiable; Luring Glow blocked by missing attack-targeting in AttackAction. Document: open gap = "attack-triggered forced switch needs targetBenchIndex in AttackAction or PendingDecision routing for GUST_FROM_ATTACK".

### xy1-23 Simisear
- printedText: Yawn [C] — Sleep; Flamethrower [R,R,C] 90 — discard 1 Fire Energy
- implementation: Yawn L95 (rider sleep); Flamethrower L248 (discardFireEnergy)
- tests: EffectsG1Test L75 (Yawn), L323 (Flamethrower) — both verified
- **Verdict: REUSE_AS_IS** — 2 contract tests, both attacks covered

### xy1-74 Inkay
- printedText: Confusion Wave [P,C] — both Active Pokémon become Confused
- implementation: L104 (rider: confuse + confuseSelf)
- tests: EffectsG1Test L92 — "Confusion Wave (xy1-74) — both Active Pokémon become Confused"
- **Verdict: REUSE_AS_IS** — 1 contract test; separate manifest entry from xy1-76 Malamar

### xy1-56 Pumpkaboo
- printedText: Confuse Ray [P] — Confuse
- implementation: L92 (confuseDefender) ✓
- tests: NO_TEST
- **Verdict: NEW_TEST_REQUIRED**

### xy1-67 Conkeldurr
- printedText: Wake-Up Slap [F] 30+ — if defender has special condition, +60 more, then remove ALL special conditions; Dynamic Punch [F,F,C] 60+ — flip, if heads +40 AND Confuse
- implementation: Dynamic Punch L132 (modifier: ifHeads → addBonusDamage(40) + confuse) ✓; Wake-Up Slap NOT registered
- tests: NO_TEST for either
- **Verdict: FIX_REQUIRED** — register Wake-Up Slap (modifier: if defender has any status → +60 bonus, then clear all statuses on defender); add contract tests for both attacks

### xy1-76 Malamar
- printedText: Mental Trash [D] — opponent flips 4 coins, discards for each tails; Distortion Beam [D,C,C] 30 — flip, if heads Asleep, if tails Confused
- implementation: Distortion Beam L140 (rider: heads→sleep, tails→confuse) ✓; Mental Trash NOT registered
- tests: NO_TEST for either
- note: plan description said "Confusion, coin flip" for Distortion Beam — printed text is heads=Sleep/tails=Confused. Registry implementation (L140-L146) matches printed text correctly.
- **Verdict: FIX_REQUIRED** — register Mental Trash (rider: opponent's CoinFlipper flips 4 times, for each tails opponent discards 1 random hand card); add contract tests for both attacks

### xy1-82 Bisharp
- printedText: Metal Sound [M] — Confuse; Metal Wallop [M,C] 40 — during your next turn Metal Wallop does 40 more damage
- implementation: Metal Sound L93 (confuseDefender) ✓; Metal Wallop NOT registered
- tests: NO_TEST for either
- **Verdict: FIX_REQUIRED** — register Metal Wallop (rider: selfAttackBoostNextTurn(40)); add contract tests for both attacks

### xy1-107 Bibarel
- printedText: Double Headbutt [C,C] 30× — flip 2, ×30 per heads; Hypno Headbutt [C,C,C] 60+ — YOU MAY do 30 more damage; if you do, this Pokémon is now Asleep (self-sleep)
- implementation: Double Headbutt L170 (overrideBaseDamage 30×flipNHeads(2)) ✓; Hypno Headbutt NOT registered
- tests: NO_TEST for either
- engine gap: Hypno Headbutt requires the attacking player to opt-in to the +30/self-sleep trade-off; AttackAction carries no such opt-in flag
- **Verdict: FIX_REQUIRED (Double Headbutt test) + IN_REVIEW (Hypno Headbutt)** — register Hypno Headbutt as always applying self-sleep (simplest safe approximation; opt-in missing); add contract test for Double Headbutt; document Hypno Headbutt gap as "opt-in +30/self-sleep requires an attack modifier flag not present in AttackAction"

---

## Cluster D — Search-Based and Healing Attacks (4)

### xy1-9 Illumise
- printedText: Pheromotion [G] — search deck for up to 4 Grass-type Pokémon → hand + shuffle; Quick Attack [C,C] 20+ — flip, if heads +20
- implementation: Quick Attack L152 (ifHeadsPlus20) ✓; Pheromotion NOT registered
- tests: EffectsG1Test L159-L172 (Quick Attack heads/tails) ✓
- note: Pheromotion can be implemented deterministically (take all Grass Pokémon from deck up to 4, add to hand, shuffle) without PendingDecision since there is no per-card selection needed — the player takes ALL eligible Grass Pokémon they find.
- **Verdict: FIX_REQUIRED** — register Pheromotion (rider: collect all Grass Pokémon in deck up to 4, add to hand, shuffle); add contract test

### xy1-89 Wigglytuff
- printedText: Gather Energy [F] — search deck for 1 basic Energy card → attach to any of your Pokémon + shuffle; Hocus Pinkus [F,C,C] 60 — defender can't attack next turn
- implementation: Hocus Pinkus L335 (rider: cantAttackOnDefender) ✓; Gather Energy NOT registered
- tests: EffectsG5Test L75-L93 (Hocus Pinkus) ✓
- engine gap: "attach to any of your Pokémon" requires targeting (which bench slot). TrainerContext supports targetBenchIndex for trainer effects; AttackContext does not carry this parameter. Implementing as "attach to attacker" misrepresents the printed effect.
- **Verdict: IN_REVIEW (Gather Energy)** — Hocus Pinkus certifiable from existing test; Gather Energy blocked by missing attack-target routing. Gap: "energy attach-to-any requires targetBenchIndex or PendingDecision from attack context".

### xy1-104 Skitty
- printedText: Heal Bell [C] — heal 10 from each of your Pokémon (Active + Bench); Tail Whap [C] 10 — no effect
- implementation: Heal Bell L232 (rider: healAll(10)) ✓; Tail Whap needs no registry entry (plain damage)
- tests: EffectsG1Test L264 — "Heal Bell (xy1-104) — heals 10 from all own Pokémon including bench"
- **Verdict: REUSE_AS_IS** — 1 contract test (bench + active assertion confirmed in test body)

### bw10-1 Surskit
- printedText: Sweet Scent [G] — heal 20 damage from 1 of your Pokémon
- implementation: NOT in registry at all; appearances in DeckServiceTest/CardServiceTest are unrelated to the attack effect
- engine gap: "1 of your Pokémon" requires targeting; AttackContext has no bench-index parameter
- **Verdict: IN_REVIEW** — Sweet Scent blocked by missing attack-target routing. Gap: "heal-single-target from attack requires targetBenchIndex in AttackAction".

---

## Cluster E — Draw, Search, Discard, Recovery Trainers (9)

### xy1-122 Professor Sycamore
- printedText: Discard entire hand → draw 7
- implementation: L277 (shuffleHandIntoDeck + draw 7)
- tests: TrainerG3Test L45 (discard → draw 7), L61 (empty hand → draw 7); TrainerG7Test L78 (chained with Ultra Ball); EffectsG8Test L221 (multi-trainer scenario)
- confirmed: discard happens before draw; draw count is exactly 7 (not 5, not 6)
- **Verdict: REUSE_AS_IS** — 4 named contract tests across 3 files

### xy1-124 Red Card
- printedText: Opponent shuffles their hand into their deck → draws 4
- implementation: L291 (shuffleHandIntoDeck for opponent + draw 4)
- tests: TrainerG3Test L108 (opponent hand shuffled + 4 drawn), L122 (empty opponent hand)
- confirmed: targets opponent's hand (not own); draw count 4 (not 5, not 7)
- **Verdict: REUSE_AS_IS** — 2 contract tests

### xy1-125 Roller Skates
- printedText: Flip coin; heads → draw 3, tails → nothing
- implementation: L297 (ifHeads → draw 3)
- tests: TrainerG3Test L136 (heads → 3 drawn), L148 (tails → 0 drawn)
- confirmed: no draw on tails (not a soft-draw); both coin outcomes tested
- **Verdict: REUSE_AS_IS** — 2 contract tests

### xy1-127 Shauna
- printedText: Shuffle own hand into deck → draw 5
- implementation: L285 (shuffleHandIntoDeck + draw 5)
- tests: TrainerG3Test L78 (shuffle → draw 5), L92 (draw count is exactly 5)
- confirmed: own hand shuffled (not opponent's); draw count 5 (contrasts with Sycamore's 7)
- **Verdict: REUSE_AS_IS** — 2 contract tests

### xy1-128 Super Potion
- printedText: Discard 1 Energy attached to a Pokémon → heal 60 damage from that Pokémon
- implementation: L309 (discard energy cost checked, then heal 60)
- tests: TrainerG4Test L48 (heal 60), L68 (discard verified), L85 (can't play without energy), L97 (no energy → RuleViolationException); EffectsG8Test L208
- confirmed: discard is cost, not optional; heal is exactly 60; playing without energy throws RuleViolationException
- **Verdict: REUSE_AS_IS** — 5 contract tests across 2 files

### xy1-129 Team Flare Grunt
- printedText: Discard 1 Energy from opponent's Active Pokémon
- implementation: L317 (discardOneEnergyFrom(opponent, opponent.activePokemon))
- tests: TrainerG4Test L111 (energy discarded from opponent's Active), L123 (no energy → no error)
- confirmed: targets opponent's Active only, not benched
- **Verdict: REUSE_AS_IS** — 2 contract tests

### bw10-90 Ultra Ball
- printedText: Discard 2 cards from hand → search deck for any Pokémon → hand
- implementation: L397 (enforce discard-2 cost, then SEARCH_POKEMON PendingDecision)
- tests: TrainerG7Test L51 (discard-2 then search), L73 (chained with Sycamore), L92 (PendingDecision set), L102 (discard enforced)
- confirmed: discard-2 is hard cost (RuleViolationException if < 2 in hand); search is any Pokémon (no type restriction)
- **Verdict: REUSE_AS_IS** — 4 contract tests

### bw10-94 Master Ball (ACE SPEC)
- printedText: Search your deck for a Pokémon → hand + shuffle. No discard cost.
- implementation: NOT in registry. DeckServiceTest references are for ACE SPEC one-per-deck rule, not the search effect.
- **Verdict: FIX_REQUIRED** — register (same SEARCH_POKEMON PendingDecision as Ultra Ball, no discard step); add contract test; ACE SPEC one-per-deck is a deck-building rule already enforced elsewhere

### bw10-95 Scoop Up Cyclone (ACE SPEC)
- printedText: Put 1 of your Pokémon and all cards attached to it into your hand. Damage counters removed.
- implementation: NOT in registry
- note: TrainerContext has `resolveOwnTarget(ctx)` which uses targetBenchIndex; PlayTrainerAction carries targetBenchIndex; so bounce IS routable
- **Verdict: FIX_REQUIRED** — register using `resolveOwnTarget`, move attachments to hand, clear damage counters, remove Pokémon from play; add contract test

---

## Cluster F — Switching Trainers (3)

### xy1-147 Switch
- printedText: Switch your Active Pokémon with 1 of your Benched Pokémon (no coin flip)
- implementation: L323 (TrainerPrimitives::switchOwnActive)
- tests: TrainerG5Test L45 (bench[0] → active, unconditional), L59 (bench[1]), L71 (no bench → RuleViolationException), L82 (status cleared on switched-in Pokémon)
- confirmed: no coin flip; player chooses bench target via targetBenchIndex; distinct from Catcher's flip
- **Verdict: REUSE_AS_IS** — 4 contract tests

### xy1-148 Lysandre
- printedText: Switch opponent's chosen Benched Pokémon with opponent's Active (forced switch; active player chooses which bench slot)
- implementation: L349 (TrainerPrimitives::gustOpponent)
- tests: TrainerG5Test L97 (gust bench[0]), L111 (gust bench[0] — different board), L125 (gust bench[1])
- confirmed: active player (Lysandre user) chooses opponent bench slot; opponent's former Active moves to bench
- **Verdict: REUSE_AS_IS** — 3 contract tests

### xy1-149 Pokémon Catcher (reprint of bw10-83)
- printedText: Flip coin; if heads, switch 1 of opponent's Benched Pokémon with opponent's Active
- implementation: L352 (rider: ifHeads → gustOpponent)
- tests: TrainerG5Test L141 (heads → gust, uses `xy1-149` cardId), L155 (tails → no effect)
- reprint rule: bw10-83 certified in Batch 02; xy1-149 is parameterized with its own cardId in the test (not hardcoded to bw10-83)
- confirmed: coin-flip wiring identical to bw10-83; xy1-149 specifically named in test
- **Verdict: REUSE_AS_IS** — 2 contract tests with xy1-149 cardId

---

## Summary

| Verdict | Cards | Count |
|---|---|---|
| REUSE_AS_IS | xy1-1, xy1-141, xy1-42, xy1-23, xy1-74, xy1-104, xy1-122, xy1-124, xy1-125, xy1-127, xy1-128, xy1-129, xy1-147, xy1-148, xy1-149, bw10-90 | 16 |
| NEW_TEST_REQUIRED | xy1-51, xy1-53 (Random Peck), xy1-101 (Glare), xy1-16, xy1-40, xy1-88, xy1-56, xy1-67 (Dynamic Punch) | 8 |
| FIX_REQUIRED | xy1-32 (Clamp Crush), xy1-53 (Random Peck), xy1-67 (Wake-Up Slap), xy1-76 (Mental Trash + Distortion Beam test), xy1-82 (Metal Wallop), xy1-105 (Energy Salon), xy1-9 (Pheromotion), bw10-94, bw10-95 | 9 |
| IN_REVIEW | xy1-8 (Luring Glow), xy1-89 (Gather Energy), bw10-1 (Sweet Scent), xy1-107 (Hypno Headbutt) | 4 |

Total: 35 cards. Expected certified after Tasks 2–9: **29–31** (the 4 IN_REVIEW cards stay IN_REVIEW with documented gaps).
