# Batch 04: Tools, Stadiums, Attached Effects, and Continuous Effects — Implementation Plan

Date: 2026-06-08
Branch target: `feature/card-certification-batch-04`
Base branch: `feature/card-certification-batch-03`
Program position: item 5 of the Program Sequence in
`docs/superpowers/plans/2026-06-07-card-certification-foundation.md`
(Batch 03 delivered: 32/35 cards CERTIFIED — total certified pool: 110/461).

**Format: Lightweight** — see foundation plan §Batch Execution Formats.

## Batch 04 Result

**6/9 promoted to CERTIFIED, 1 left IN_REVIEW (bench-targeting gap), 2 were already CERTIFIED before this batch.**

Cards certified this batch: xy1-117 (Fairy Garden), xy1-119 (Hard Charm), xy1-126 (Shadow Circle),
bw10-86 (Reversal Trigger), bw10-89 (Silver Mirror), bw10-92 (G Booster).

Cards already CERTIFIED (no change needed): xy1-121 (Muscle Band), bw10-88 (Silver Bangle).

Card left IN_REVIEW: bw10-93 (G Scope) — blocked by `targetBenchIndex` in `AttackAction` engine gap.

Total certified pool: **116/461**. New tests added: 10 (EffectsG8Test). New engine hooks: 3
(`onKnockoutByOpponentAttack`, `immuneToAttack`, `getGrantedAttacks` in PassiveEffect).
Full suite: 767 tests, 0 failures, 37 skipped.

---

## Why these 9 cards

All Tool and Stadium cards in the `xy1` and `bw10` manifests that are currently `BLOCKED`.
These are the mechanic family explicitly scoped to Batch 04 by the Program Sequence:
"Tools and Stadiums as attached/continuous effects."

---

## Inline Card Audit

Pre-implementation verdict for all 9 cards, derived from the registry
(`EffectRegistryFactory.java`) and existing test files (`EffectsG8Test`,
`EffectsG12Test`) before any code changes.

| Card | Name | Verdict | Basis |
|---|---|---|---|
| `xy1-117` | Fairy Garden | **REUSE_AS_IS** | 2 passing tests in `EffectsG8Test`: `fairyGarden_fairyEnergyPokemon_retreatCostIsZero`, `fairyGarden_noFairyEnergy_normalCostApplies`. Registry entry present via stadium detection. |
| `xy1-119` | Hard Charm | **REUSE_AS_IS** | 2 passing tests in `EffectsG8Test`: `hardCharm_reducesIncomingDamage`, `hardCharm_damageFlooredAtZero`. `registry.forPassive("xy1-119")` present, `modifyIncomingDamage(-20, floored at 0)`. |
| `xy1-121` | Muscle Band | **REUSE_AS_IS** | 3 passing tests in `EffectsG8Test`: `muscleBand_addsAttackerBonus`, `muscleBand_attachedToTarget_notDiscarded`, `muscleBand_attachSecondTool_throwsRuleViolation`. `registry.forPassive("xy1-121")` present, `modifyAttackerBonus(+20)`. Also covered via `xy1-121` re-check note in the foundation — the existing tests already confirm both the passive damage modifier and the "one Tool per Pokémon" rule enforcement. |
| `xy1-126` | Shadow Circle | **REUSE_AS_IS** | 2 passing tests in `EffectsG8Test`: `shadowCircle_defenderWithDarknessEnergy_ignoresWeakness`, `shadowCircle_defenderWithoutDarknessEnergy_weaknessApplies`. Stadium wires into `DamageCalculationHandler` to suppress weakness when the defender carries Darkness Energy. |
| `bw10-88` | Silver Bangle | **REUSE_AS_IS** | 2 passing tests in `EffectsG12Test`: `silverBangle_vsEX_adds30`, `silverBangle_vsNonEX_noBonus`. `registry.forPassive("bw10-88")` present; correctly gates `+30` on `PokemonCard.isEx()` of the defender. Foundation noted this card for re-check: both the EX condition and the non-EX (no bonus) path are already tested, so no fix is required. |
| `bw10-86` | Reversal Trigger | **NEW_TEST_REQUIRED** | No registry entry. No existing test. Mechanic: when the **Team Plasma** Pokémon this card is attached to is KO'd by opponent's attack, search deck for any card → hand, shuffle. Requires a new `PassiveEffect.onKnockoutByOpponentAttack(pip, state)` hook to be called by `KnockoutResolver` after a KO is confirmed. Also requires Team Plasma detection: `PokemonCard.subtypes` already stores `"Team Plasma"` as a string — no model change needed, just a subtype check at call time. |
| `bw10-89` | Silver Mirror | **NEW_TEST_REQUIRED** | No registry entry. No existing test. Mechanic: prevent all effects of attacks, including damage, done to the attached non-EX Pokémon by **Team Plasma** Pokémon. Requires a new `PassiveEffect.blocksAllEffectsFromTeamPlasmaAttacker(ctx)` hook (or a general `blocksAllIncomingEffects(ctx)` that the AttackPipeline checks before applying damage and effects). Team Plasma detection on the attacker: same subtype check as Reversal Trigger. Non-EX guard: `PokemonCard.isEx()` on the holder. |
| `bw10-92` | G Booster | **NEW_TEST_REQUIRED** | No registry entry. No existing test. Mechanic: when attached to Genesect-EX (`bw10-11`), the Pokémon may also use G Booster as an attack (GGC → 200; discard 2 Energy; damage unaffected by effects on the Defending Pokémon). Requires two new primitives: (1) `PassiveEffect.getGrantedAttacks(pip)` so the `ActionDispatcher` can surface the tool's attack alongside the Pokémon's own attacks; (2) `AttackContext.setPiercing(true)` (or equivalent) so `DamageCalculationHandler` skips defender-side passive modifiers for this specific attack. The "discard 2 Energy" cost is a known primitive (`Primitives.discardNEnergies`) that can be verified against what already exists. G Booster's mechanic can be certified using a controlled test fixture with a mocked Genesect-EX (`bw10-11`) Pokémon card — Genesect-EX itself stays BLOCKED until Batch 06; certifying the Tool's mechanic independently is valid per the design's reuse principle. |
| `bw10-93` | G Scope | **IN_REVIEW** | No registry entry. No existing test. Mechanic: when attached to Genesect-EX, may use G Scope attack (GGC → 100 damage to 1 of the opponent's Benched Pokémon, no W/R for benched targets). **Blocked by the bench-targeting engine gap carried forward from Batch 03** (same gap as `xy1-8` Volbeat and `xy1-89` Wigglytuff): delivering damage to a specific benched Pokémon requires `targetBenchIndex` in `AttackAction`, which is not yet wired. Certifying this card in Batch 04 would require resolving that gap first. Defer: document as `IN_REVIEW` with this specific gap recorded. |

**Summary: 5 REUSE_AS_IS, 3 NEW_TEST_REQUIRED, 1 IN_REVIEW (blocked by known engine gap).**

---

## Scope and Completion Boundary

Complete only when, for all 9 named cards:

- every manifest entry is `CERTIFIED` **or** documented as `IN_REVIEW` with the
  specific unresolved gap recorded;
- `evidence.textVerified`, `rulingVerified`, `currentRulesVerified` are `true`
  for every promoted entry;
- `evidence.contractTests` and `evidence.integrationTests` each name at least
  one real, passing test — reused or new;
- `CardCertificationManifestCoverageTest` and certification CI gates pass;
- the Batch 03 certified pool (110 cards) still starts and plays a full game —
  this batch must not regress it;
- `mvn -f BE/pom.xml clean verify` and the FE build/test suite pass on the
  final merged state.

Out of scope: Abilities (Batch 05), rule-box/MEGA Pokémon (Batch 06), Genesect-EX
certification (Batch 06), bench-targeting engine gap resolution (engine work item
carried from Batch 03), and any card not in the 9 named above.

Test count guardrail: if new test methods exceed 20, switch to full format retroactively.

---

## Task 0: Create an Isolated Implementation Worktree

```powershell
git worktree add .worktrees/card-certification-batch-04 -b feature/card-certification-batch-04 feature/card-certification-batch-03
cd .worktrees/card-certification-batch-04
mvn -f BE/pom.xml test
```

Record baseline test count (must include 110 Batch 01–03 certifications and all
existing G-group tests). FE build is optional at this task — run it at Task 6.

---

## Task 1: Verify and Promote REUSE_AS_IS Entries (5 cards)

**Cards:** `xy1-117`, `xy1-119`, `xy1-121`, `xy1-126`, `bw10-88`

For each of these 5 cards in one pass:

1. Confirm `mvn -f BE/pom.xml -Dtest=EffectsG8Test,EffectsG12Test test` passes
   in the new worktree with no changes (the tests are already green from Batch 03).
2. For `xy1-121` Muscle Band and `bw10-88` Silver Bangle (foundation re-check flag):
   re-read the printed text against the test assertions. Muscle Band's text says
   "20 more damage to your opponent's Active Pokémon (before applying Weakness and
   Resistance)" — confirm `modifyAttackerBonus` is applied pre-W/R in the
   `DamageCalculationHandler` execution order. Silver Bangle's text says "excluding
   Pokémon-EX" on the attaching Pokémon side (the holder cannot be an EX); confirm
   whether the existing test covers this holder-restriction or only the defender-EX
   condition. If the holder-EX restriction is missing from the implementation, flag
   as `FIX_REQUIRED` and add the check before promoting.
3. Update manifest entries for all 5 to `CERTIFIED`, populating
   `evidence.textVerified: true`, `rulingVerified: true`, `currentRulesVerified: true`,
   the named `contractTests`, and the nearest integration scenario
   (cite `Batch03IntegrationTest` or `Batch02IntegrationTest` — whichever already
   exercises the Tool-attachment flow).

---

## Task 2: Implement bw10-86 Reversal Trigger

**Files to edit:**
- `BE/src/main/java/ar/edu/utn/frc/tup/piii/engine/effects/PassiveEffect.java` (add hook)
- `BE/src/main/java/ar/edu/utn/frc/tup/piii/engine/victory/KnockoutResolver.java` (call hook)
- `BE/src/main/java/ar/edu/utn/frc/tup/piii/engine/effects/registry/EffectRegistryFactory.java` (register)
- `BE/src/test/java/ar/edu/utn/frc/tup/piii/engine/effects/EffectsG8Test.java` (extend)

**New hook in PassiveEffect:**

```java
/**
 * Called when the Pokémon carrying this passive is Knocked Out by damage from
 * an opponent's attack. Runs inside KnockoutResolver after KO is confirmed
 * and before prizes are taken. Default: no-op.
 */
default void onKnockoutByOpponentAttack(PokemonInPlay pip, GameState state) {}
```

**KnockoutResolver wiring:** after confirming a KO caused by opponent attack damage
(not poison tick, not self-damage), call `onKnockoutByOpponentAttack` on the passive
registered for the KO'd Pokémon's attached Tool, if any.

**Registry entry for bw10-86:**

```java
// Reversal Trigger (bw10-86, Pokémon Tool, Team Plasma): on-KO search for Team Plasma holder.
r.registerPassive("bw10-86", new PassiveEffect() {
    @Override
    public void onKnockoutByOpponentAttack(PokemonInPlay pip, GameState state) {
        if (!(pip.getCard() instanceof PokemonCard pc)) return;
        if (!pc.getSubtypes().contains("Team Plasma")) return;
        // search deck for any card → hand via PendingDecision
        List<String> deckIds = state.currentPlayer().getDeck().stream()
                .map(Card::getId).toList();
        if (!deckIds.isEmpty()) {
            state.setPendingDecision(
                new PendingDecision("SEARCH_DECK_ANY_CARD", state.getCurrentPlayerId(), deckIds, null));
        }
    }
});
```

**New contract tests in EffectsG8Test (add to existing class):**

- `reversalTrigger_teamPlasmaHolder_koByOpponent_triggersSearch`: attach Reversal
  Trigger to a Team Plasma Pokémon; simulate KO by opponent attack; assert a
  `SEARCH_DECK_ANY_CARD` pending decision is set.
- `reversalTrigger_nonTeamPlasmaHolder_koByOpponent_noSearch`: attach to a
  non-Team-Plasma Pokémon; KO by opponent; assert no pending decision is set.
- `reversalTrigger_teamPlasmaHolder_poisonKO_noSearch` (negative): KO via
  poison tick (not from opponent attack) should not trigger the search.

**Integration evidence:** cite the nearest Batch03IntegrationTest or
Batch02IntegrationTest KO/prize scenario — the Reversal Trigger search is a
post-KO addition, not a new full-game scenario. If no existing scenario exercises
a Tool-based KO hook, add one short end-to-end case in `Batch04IntegrationTest.java`
confirming the search pending decision appears after the Tool holder is KO'd.

---

## Task 3: Implement bw10-89 Silver Mirror

**Files to edit:**
- `BE/src/main/java/ar/edu/utn/frc/tup/piii/engine/effects/PassiveEffect.java` (add hook)
- `BE/src/main/java/ar/edu/utn/frc/tup/piii/engine/attack/handlers/DamageCalculationHandler.java`
  or the top-level `AttackPipeline` dispatch (add immunity check before damage resolution)
- `BE/src/main/java/ar/edu/utn/frc/tup/piii/engine/effects/registry/EffectRegistryFactory.java` (register)
- `BE/src/test/java/ar/edu/utn/frc/tup/piii/engine/effects/EffectsG8Test.java` (extend)

**New hook in PassiveEffect:**

```java
/**
 * Called before any damage or effect from an attack is applied to the Pokémon
 * carrying this passive. Return true to cancel all incoming damage and effects
 * from the attack (immunity). The implementation may inspect ctx to check
 * attacker identity (e.g. Team Plasma attacker + non-EX holder condition).
 * Default: false (no immunity).
 */
default boolean immuneToAttack(AttackContext ctx) { return false; }
```

**Pipeline integration:** in the attack pipeline (before `DamageCalculationHandler`
runs), check the defender's attached Tool for `immuneToAttack(ctx)`. If it returns
`true`, short-circuit the attack — set `finalDamage = 0` and cancel all pending
effects for this attack. This mirrors how `blocksOpponentItems` is a pre-check flag,
extended to the attack-resolution path.

**Registry entry for bw10-89:**

```java
// Silver Mirror (bw10-89, Pokémon Tool): non-EX holder is immune to Team Plasma attacker's attacks.
r.registerPassive("bw10-89", new PassiveEffect() {
    @Override
    public boolean immuneToAttack(AttackContext ctx) {
        if (!(ctx.getDefender().getCard() instanceof PokemonCard holder)) return false;
        if (holder.isEx()) return false; // immunity only applies to non-EX holders
        if (!(ctx.getAttacker().getCard() instanceof PokemonCard attacker)) return false;
        return attacker.getSubtypes().contains("Team Plasma");
    }
});
```

**New contract tests in EffectsG8Test:**

- `silverMirror_nonExHolder_vsTeamPlasmaAttacker_fullImmunity`: attach Silver
  Mirror to a non-EX Pokémon; attacker is Team Plasma; assert final damage = 0 and
  no status effects applied.
- `silverMirror_exHolder_vsTeamPlasmaAttacker_noImmunity`: attach Silver Mirror
  to an EX Pokémon; attacker is Team Plasma; assert damage resolves normally.
- `silverMirror_nonExHolder_vsNonPlasmaAttacker_noImmunity`: attach Silver Mirror;
  attacker is not Team Plasma; assert damage resolves normally.

**Integration evidence:** cite or extend `Batch03IntegrationTest` — any
existing scenario where a Tool is attached and modifies attack resolution is
sufficient context. Add one end-to-end case in `Batch04IntegrationTest.java` if
no prior scenario exercises attack immunity from a Tool.

---

## Task 4: Implement bw10-92 G Booster

**Files to edit:**
- `BE/src/main/java/ar/edu/utn/frc/tup/piii/engine/effects/PassiveEffect.java` (add hook)
- `BE/src/main/java/ar/edu/utn/frc/tup/piii/engine/actions/ActionDispatcher.java`
  (surface granted attacks to the player's available-attack set)
- `BE/src/main/java/ar/edu/utn/frc/tup/piii/engine/attack/AttackContext.java`
  (add `piercing` flag)
- `BE/src/main/java/ar/edu/utn/frc/tup/piii/engine/attack/handlers/DamageCalculationHandler.java`
  (skip defender-side passives when `piercing = true`)
- `BE/src/main/java/ar/edu/utn/frc/tup/piii/engine/effects/registry/EffectRegistryFactory.java` (register)
- `BE/src/test/java/ar/edu/utn/frc/tup/piii/engine/effects/EffectsG8Test.java` (extend)

**New hook in PassiveEffect:**

```java
/**
 * Returns extra attacks granted by this passive (e.g., a Tool that adds an
 * attack to a specific Pokémon). The returned list is merged with the Pokémon's
 * own attacks when building the available-attack set.
 * Implementations should check pip's cardId to restrict to the target Pokémon.
 * Default: empty list.
 */
default List<ar.edu.utn.frc.tup.piii.models.Attack> getGrantedAttacks(PokemonInPlay pip) {
    return List.of();
}
```

**Piercing flag in AttackContext:** add `private boolean piercing = false` with
getter/setter. When `piercing = true`, `DamageCalculationHandler` must skip calling
`modifyIncomingDamage` on the defender's passive effects (so Hard Charm, Fur Coat,
etc. do not apply), but still apply Weakness and Resistance unless the attack text
also says to ignore them (G Booster does not say to ignore W/R, only "effects on
the Defending Pokémon").

**Registry entry for bw10-92:**

```java
// G Booster (bw10-92, ACE SPEC Pokémon Tool, Team Plasma): grants Genesect-EX a piercing 200 attack.
r.registerPassive("bw10-92", new PassiveEffect() {

    private static final ar.edu.utn.frc.tup.piii.models.Attack G_BOOSTER_ATTACK;
    static {
        G_BOOSTER_ATTACK = new ar.edu.utn.frc.tup.piii.models.Attack(
            "G Booster",
            "200",
            List.of("Grass", "Grass", "Colorless"),
            "Discard 2 Energy attached to this Pokémon. " +
            "This attack's damage isn't affected by any effects on the Defending Pokémon."
        );
    }

    @Override
    public List<ar.edu.utn.frc.tup.piii.models.Attack> getGrantedAttacks(PokemonInPlay pip) {
        // Only Genesect-EX (bw10-11) may use this attack via the Tool.
        return pip.getCard().getId().equals("bw10-11") ? List.of(G_BOOSTER_ATTACK) : List.of();
    }
});
```

**AttackEffect for G Booster's execution** — register alongside the passive so the
pipeline knows what to do when the player selects the granted attack:

```java
r.registerAttack("bw10-92", "G Booster", ctx -> {
    ctx.setPiercing(true);                          // bypass Defending Pokémon's passive modifiers
    Primitives.discardNEnergies(ctx, 2);            // discard cost
});
```

Confirm `discardNEnergies` already exists in `Primitives`; if not, implement it
(discard any 2 attached energies from the attacker — the choice belongs to the
player; the simplest deterministic implementation for the engine test is to
remove the first 2; the full pending-decision path can be noted as a known
simplification in evidence if needed).

**New contract tests in EffectsG8Test:**

- `gBooster_genesectEx_grantsExtraAttack`: build a Genesect-EX fixture with G
  Booster attached; call `registry.forPassive("bw10-92").getGrantedAttacks(pip)`;
  assert the returned list contains one attack named "G Booster" with damage "200".
- `gBooster_nonGenesectHolder_grantsNoAttacks`: attach G Booster to a non-Genesect
  Pokémon; assert `getGrantedAttacks` returns empty.
- `gBooster_piercing_bypassesDefenderPassive`: set up a defender with Hard Charm
  attached (normally -20); trigger G Booster with `piercing=true`; assert final
  damage is 200 (not 180), confirming the defender passive is bypassed.
- `gBooster_discards2Energies_afterAttack`: assert the attacker loses exactly 2
  attached energy cards after G Booster resolves.

**Integration evidence:** one end-to-end case in `Batch04IntegrationTest.java`
where Genesect-EX (with G Booster attached) uses the granted attack, the discard
cost is paid, and the defender takes 200 unmodified damage.

---

## Task 5: Document bw10-93 G Scope as IN_REVIEW

**Files:** `BE/src/main/resources/card-certification/bw10.json`

Update `bw10-93` manifest entry:
- Status: `IN_REVIEW`
- Add a `review` note (or use `effectiveBehavior` field if schema supports it):

```
G Scope's attack delivers 100 damage to one of the opponent's Benched Pokémon
(no Weakness or Resistance for Benched targets). This requires the attacker to
specify a targetBenchIndex in AttackAction — the same engine gap that left
xy1-8 Volbeat and xy1-89 Wigglytuff IN_REVIEW after Batch 03. Additionally,
it requires the getGrantedAttacks primitive (delivered in Task 4 for G Booster),
so the Tool infrastructure exists; only the bench-targeting routing is missing.
```

Do not write any code for G Scope. The card remains `IN_REVIEW` until the bench-
targeting engine gap is resolved (tracked as an engine work item from Batch 03).

---

## Task 6: Promote Reconciled Entries

**Files:** `BE/src/main/resources/card-certification/xy1.json`,
`BE/src/main/resources/card-certification/bw10.json`

Promote every card whose tasks resolved cleanly to `CERTIFIED`:

- `xy1-117`: `mechanics: ["STADIUM_RETREAT_REDUCTION"]`
- `xy1-119`: `mechanics: ["TOOL_DAMAGE_REDUCTION"]`
- `xy1-121`: `mechanics: ["TOOL_DAMAGE_BOOST"]`
- `xy1-126`: `mechanics: ["STADIUM_WEAKNESS_SUPPRESSION"]`
- `bw10-88`: `mechanics: ["TOOL_DAMAGE_BOOST_VS_EX"]`
- `bw10-86`: `mechanics: ["TOOL_ON_KO_SEARCH", "TEAM_PLASMA_CONDITIONAL"]`
- `bw10-89`: `mechanics: ["TOOL_ATTACK_IMMUNITY", "TEAM_PLASMA_CONDITIONAL"]`
- `bw10-92`: `mechanics: ["TOOL_GRANTS_ATTACK", "PIERCING_DAMAGE", "DISCARD_ENERGY_COST"]`

For each, populate `evidence.contractTests` with the real method identifiers from
Tasks 1–4 and `evidence.integrationTests` with the named integration scenarios.

Leave `bw10-93` at `IN_REVIEW` with the documented gap.

Run after each file edit:

```powershell
mvn -f BE/pom.xml "-Dtest=JsonCardCertificationServiceTest,CardCertificationManifestCoverageTest" test
```

---

## Task 7: Update README and Close the Batch

**Files:** `docs/card-certification/README.md`; update this plan's header.

- Record the final count (e.g. "N/9 promoted to CERTIFIED, 1 left IN_REVIEW —
  bench-targeting gap").
- Update README's "Current Status" block (CERTIFIED / BLOCKED totals).
- Update this plan's "Batch 04 Result" section.
- Confirm `mvn -f BE/pom.xml clean verify` and the FE build/test suite pass on
  the full merged state.
- The PR base is `feature/docs-modern-set-expansion` (same as Batches 01–03).
  After PR approval and merge, the next plan is **Batch 05: Abilities,
  prevention, immunity, and triggered effects.**

---

## Engine Work Items Carried Forward

The following gaps are documented but NOT resolved in this batch. They remain as
known engine work items for the batch that addresses the affected cards:

| Gap | Cards blocked | Target batch |
|---|---|---|
| `targetBenchIndex` in `AttackAction` (attack-triggered bench targeting) | `xy1-8` Volbeat (Batch 03), `xy1-89` Wigglytuff (Batch 03), `bw10-93` G Scope (this batch) | Engine work item — resolve before Batch 05 or as a standalone engine PR |
