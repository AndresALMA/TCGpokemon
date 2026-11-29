// One-off: promote Batch 12 (clusters A, C, D, E + deterministic B) to CERTIFIED.
import { readFileSync, writeFileSync } from "node:fs";

const AUTHORITY = [
  "https://play.pokemon.com/en-us/resources/rules/?category=tcg",
  "https://play.pokemon.com/en-us/resources/documents/tcg-errata/",
  "https://www.pokemon.com/us/pokemon-tcg/pokemon-cards/"
];
const IT_BASE = "CertifiedOnlyDeckGameStartTest.legalCertifiedOnlyDeck_createsAndStartsGame";

const promotions = {
  // ── Cluster A ──
  "bw10-42": { mechanics: ["COIN_FLIP", "PREVENT_ALL_DAMAGE_NEXT_TURN"],
    ct: ["EffectsG19Test.hide_heads_setsPreventFlag", "EffectsG19Test.hide_tails_noFlag"] },
  "bw10-46": { mechanics: ["CONDITIONAL_DO_NOTHING_OWN_TEAM_PLASMA", "IGNORE_RESISTANCE"],
    ct: ["EffectsG19Test.ironFist_ownPlasma_zero", "EffectsG19Test.ironFist_noPlasma_noOverride",
         "EffectsG19Test.shadowPunch_ignoresResistance"] },
  "bw10-48": { mechanics: ["SELF_HP_CONDITIONAL_BONUS_DAMAGE"],
    ct: ["EffectsG19Test.lastChanceChop_hp10_bonus70", "EffectsG19Test.lastChanceChop_hp20_noBonus"] },
  "bw10-51": { mechanics: ["MULTI_COIN_FLIP_DAMAGE", "DAMAGE_MINUS_PER_DEFENDER_RETREAT_COST"],
    ct: ["EffectsG19Test.freestyleStrike_2heads_60", "EffectsG19Test.freestyleStrike_0heads_0",
         "EffectsG19Test.shoulderThrow_retreat2_40", "EffectsG19Test.shoulderThrow_retreat0_80",
         "EffectsG19Test.shoulderThrow_retreat5_floorsAt0"] },
  "bw10-54": { mechanics: ["MULTI_COIN_FLIP_BONUS_DAMAGE", "SELF_HP_CONDITIONAL_BASE_DAMAGE"],
    ct: ["EffectsG19Test.acrobatics_2heads_bonus40", "EffectsG19Test.swiftDive_hp50_base50",
         "EffectsG19Test.swiftDive_hp60_noOverride"] },
  "bw10-67": { mechanics: ["DECK_SEARCH_NAMED_SUPPORTER"],
    ct: ["EffectsG19Test.strongBond_irisInDeck_toHand", "EffectsG19Test.strongBond_noIris_noOp"] },
  "bw10-69": { mechanics: ["DAMAGE_PER_TYPED_ENERGY", "KNOCKOUT_IF_TEAM_PLASMA"],
    ct: ["EffectsG19Test.dragonaxe_2metal_80", "EffectsG19Test.strikeOfChampion_plasmaDefender_ko",
         "EffectsG19Test.strikeOfChampion_nonPlasma_noOp"] },
  "bw10-70": { mechanics: ["ALL_HEADS_OR_NOTHING", "PIERCING_DAMAGE"],
    ct: ["EffectsG19Test.bigSwing_allHeads_noOverride", "EffectsG19Test.bigSwing_anyTails_zero",
         "EffectsG19Test.shred_setsPiercing"] },
  "xy1-57": { mechanics: ["DAMAGE_EACH_OPPONENT_POKEMON", "SET_BOTH_ACTIVES_TO_10_HP"],
    ct: ["EffectsG19Test.spiritScream_bothActivesAt10Hp", "EffectsG19Test.spiritScream_doesNotHeal"] },
  // ── Cluster C ──
  "bw10-78": { mechanics: ["TRAINER_SUPPORTER", "HAND_TO_DECK_BOTTOM_THEN_DRAW"],
    ct: ["TrainerG19Test.caitlin_bottomsAndDraws", "TrainerG19Test.caitlin_noSelection_noOp",
         "TrainerG19Test.caitlin_invalidIndex_throws"] },
  "bw10-79": { mechanics: ["TRAINER_ITEM", "DECK_BOTTOM_SEARCH_NAMED_TO_BENCH"],
    ct: ["TrainerG19Test.coverFossil_benchesTirtouga", "TrainerG19Test.coverFossil_outsideBottom7_notBenched"] },
  "bw10-80": { mechanics: ["TRAINER_ITEM", "DISCARD_TO_HAND_BASIC_ENERGY"],
    ct: ["TrainerG19Test.energyRetrieval_moves2BasicEnergy", "TrainerG19Test.energyRetrieval_skipsNonEnergy"] },
  "bw10-82": { mechanics: ["TRAINER_ITEM", "DECK_BOTTOM_SEARCH_NAMED_TO_BENCH"],
    ct: ["TrainerG19Test.plumeFossil_benchesArchenOnly"] },
  "bw10-85": { mechanics: ["TRAINER_ITEM", "RARE_CANDY_STAGE_SKIP_EVOLUTION"],
    ct: ["TrainerG19Test.rareCandy_evolvesBasicToStage2", "TrainerG19Test.rareCandy_firstTurn_throws",
         "TrainerG19Test.rareCandy_targetJustPlayed_throws", "TrainerG19Test.rareCandy_notStage2_throws"] },
  "bw10-87": { mechanics: ["TRAINER_ITEM", "DECK_BOTTOM_SEARCH_NAMED_TO_BENCH"],
    ct: ["TrainerG19Test.rootFossil_benchFull_noOp"] },
  "bw10-105": { mechanics: ["TRAINER_ITEM", "RARE_CANDY_STAGE_SKIP_EVOLUTION"],
    ct: ["TrainerG19Test.rareCandy_evolvesBasicToStage2", "TrainerG19Test.rareCandy_wrongLine_throws"] },
  // ── Cluster D ──
  "bw10-16": { mechanics: ["ABILITY_REPEATABLE", "HAND_ENERGY_ATTACH_ABILITY"],
    ct: ["AbilityG19Test.deluge_attachesWaterFromHand", "AbilityG19Test.deluge_repeatable",
         "AbilityG19Test.deluge_noWaterInHand_throws"] },
  "bw10-74": { mechanics: ["ABILITY_REPEATABLE", "OWN_ENERGY_TRANSFER"],
    ct: ["AbilityG19Test.plasmaTransfer_movesPlasmaEnergy"] },
  "bw10-104": { mechanics: ["ABILITY_REPEATABLE", "OPPONENT_DAMAGE_COUNTER_TRANSFER"],
    ct: ["AbilityG19Test.sinisterHand_movesCounter", "AbilityG19Test.sinisterHand_noCounters_throws",
         "AbilityG19Test.sinisterHand_repeatable"] },
  "xy1-93": { mechanics: ["ABILITY_REPEATABLE", "OWN_ENERGY_TRANSFER"],
    ct: ["AbilityG19Test.fairyTransfer_movesFairyEnergy", "AbilityG19Test.fairyTransfer_ignoresOtherEnergies",
         "AbilityG19Test.energyTransfer_sameTarget_throws"] },
  // ── Cluster E ──
  "xy1-130": { mechanics: ["SPECIAL_ENERGY", "PROVIDES_DOUBLE_COLORLESS"],
    ct: ["EnergyCostMatcherTest.canAfford_doubleColorless_satisfiesTwoColorless",
         "EnergyCostMatcherTest.canAfford_doubleColorless_doesNotSatisfySpecificCost"] },
  "xy1-131": { mechanics: ["SPECIAL_ENERGY", "PROVIDES_ANY_TYPE", "ON_ATTACH_DAMAGE_COUNTER"],
    ct: ["EnergyCostMatcherTest.canAfford_rainbow_satisfiesSpecificType",
         "ActionDispatcherTest.dispatch_attachEnergy_rainbowEnergy_putsDamageCounterOnTarget",
         "ActionDispatcherTest.dispatch_attachEnergy_basicEnergy_noDamageCounter"] },
  "bw10-91": { mechanics: ["SPECIAL_ENERGY", "PROVIDES_COLORLESS", "TEAM_PLASMA_SUBTYPE"],
    ct: ["EnergyCostMatcherTest.canAfford_plasmaEnergy_satisfiesColorlessOnly"] },
  // ── Cluster B (deterministic subset) ──
  "bw10-13": { mechanics: ["REVEAL_TOP_N_FILTER_TO_HAND", "HEAL_EQUAL_TO_DAMAGE_DEALT"],
    ct: ["EffectsG19Test.solarTransporter_takesPlasmaCards", "EffectsG19Test.leechLife_healsDamageDealt"] },
  "bw10-22": { mechanics: ["EXCLUSIVE_STATUS_CONDITION", "OWN_ENERGY_MOVE_TO_BENCH"],
    ct: ["EffectsG19Test.reflectEnergy_movesWaterToBench"] },
  "bw10-24": { mechanics: ["DISCARD_TO_HAND_NAMED_ITEMS"],
    ct: ["EffectsG19Test.fossilHunt_moves2Fossils"] },
  "xy1-38": { mechanics: ["DISCARD_TO_DECK_TOP_SELECTION"],
    ct: ["EffectsG19Test.recycle_setsPendingDecision", "EffectsG19Test.recycle_emptyDiscard_noOp"] }
};

for (const set of ["xy1", "bw10"]) {
  const path = `BE/src/main/resources/card-certification/${set}.json`;
  const manifest = JSON.parse(readFileSync(path, "utf8"));
  let changed = 0;
  for (const card of manifest.cards) {
    const p = promotions[card.cardId];
    if (!p) continue;
    card.status = "CERTIFIED";
    card.mechanics = p.mechanics;
    card.source.authorityUrls = AUTHORITY;
    card.evidence = {
      textVerified: true,
      rulingVerified: true,
      currentRulesVerified: true,
      contractTests: p.ct,
      integrationTests: [IT_BASE],
      interactionTests: []
    };
    changed++;
  }
  writeFileSync(path, JSON.stringify(manifest, null, 2) + "\n");
  console.log(`${set}: promoted ${changed}`);
}
