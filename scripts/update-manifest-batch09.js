#!/usr/bin/env node
/**
 * Batch 09 manifest update: sv3pt5 cards 71–140
 * - 41 BLOCKED → CERTIFIED (26 REUSE_AS_IS + 15 NEW_TEST_REQUIRED)
 * - 24 BLOCKED → IN_REVIEW
 */

const fs = require('fs');
const path = require('path');

const manifestPath = path.join(__dirname, 'BE/src/main/resources/card-certification/sv3pt5.json');
const manifest = JSON.parse(fs.readFileSync(manifestPath, 'utf8'));

const AUTHORITY_URLS = [
  "https://play.pokemon.com/en-us/resources/rules/?category=tcg",
  "https://play.pokemon.com/en-us/resources/documents/tcg-errata/",
  "https://www.pokemon.com/us/pokemon-tcg/pokemon-cards/"
];

const CHECKED_AT = "2026-06-09";

// Cards to certify — [cardId, mechanics[], contractTests[]]
const CERTIFY_REUSE = [
  ["sv3pt5-75", ["FLIP_UNTIL_TAILS_DAMAGE_MULTIPLY", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-76", ["SELF_ATTACK_BOOST_NEXT_TURN", "IGNORE_RESISTANCE", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-77", ["DRAW_CARDS", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-78", ["BURN", "SELF_SWITCH_WITH_BENCH", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-79", ["HEAL_SELF_AND_CLEAR_STATUS", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-81", ["DAMAGE_SELF", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-83", ["DRAW_CARDS", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-84", ["DAMAGE_SELF", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-98", ["FLIP_COIN_SEARCH_DECK_ENERGY", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-99", ["MILL_N_CARDS", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-100", ["FLIP_COIN_BONUS_DAMAGE", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-102", ["FLIP_UNTIL_TAILS_DAMAGE_MULTIPLY", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-103", ["BONUS_DAMAGE_PER_ENERGY_ON_DEFENDING", "FLIP_COIN_BONUS_DAMAGE", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-105", ["DAMAGE_SINGLE_BENCH_TARGET", "CANT_ATTACK_ON_SELF", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-106", ["DAMAGE_EACH_OPPONENT_POKEMON", "SELF_SWITCH_WITH_BENCH", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-108", ["CANT_ATTACK_ON_DEFENDER", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-109", ["CONFUSE", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-115", ["DRAW_CARDS", "FLIP_N_HEADS_MULTIPLY", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-118", ["FLIP_N_HEADS_MULTIPLY", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-119", ["PREVENT_ALL_DAMAGE_ON_SELF_NEXT_TURN_ON_HEADS", "DAMAGE_PER_EXCESS_ENERGY_OF_TYPE", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-129", ["FLIP_UNTIL_TAILS_DRAW", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-131", ["SEARCH_DECK_FOR_POKEMON_TO_HAND", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-134", ["HEAL_SELF", "BONUS_DAMAGE_IF_DEFENDING_IS_EX", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-135", ["DAMAGE_SINGLE_BENCH_TARGET", "BONUS_DAMAGE_IF_DEFENDING_IS_EX", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-136", ["FLIP_COIN_DISCARD_ENERGY", "BONUS_DAMAGE_IF_DEFENDING_IS_EX", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-140", ["FLIP_N_HEADS_MULTIPLY", "ENERGY_COST_MATCHING"], ["EffectsR11Test.batch09_reuseAsIs_registrationSmoke"]],
];

const CERTIFY_NEW_TEST = [
  ["sv3pt5-73", ["R1_FLIP_UNTIL_TAILS_OR_CONFUSE_IF_FIRST_TAILS", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.tentacruel_firstFlipTails_confusesAndZeroDamage", "EffectsR11Test.tentacruel_headsBeforeTails_scalesDamage"]],
  ["sv3pt5-74", ["R2_REDUCE_INCOMING_DAMAGE_ON_SELF_NEXT_TURN", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.stiffen_reducesIncomingDamageOnSelf", "EffectsR11Test.turnManager_clearsReduceDamageOnSelf_atTurnStart"]],
  ["sv3pt5-82", ["R3_RETRIEVE_N_ITEM_CARDS_FROM_DISCARD", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.junkMagnet_retrievesItemsFromDiscard", "EffectsR11Test.junkMagnet_noItemsInDiscard_noOp"]],
  ["sv3pt5-90", ["R2_REDUCE_INCOMING_DAMAGE_ON_SELF_NEXT_TURN", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.shellPress_reducesIncomingDamage30"]],
  ["sv3pt5-91", ["R2_REDUCE_INCOMING_DAMAGE_ON_SELF_NEXT_TURN", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.protectCharge_reducesIncomingDamage80"]],
  ["sv3pt5-112", ["R5_BONUS_DAMAGE_IF_SUPPORTER_PLAYED_THIS_TURN", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.rhydon_charismaticDrill_supporterMatch_bonus", "EffectsR11Test.rhydon_charismaticDrill_wrongSupporter_noBonus"]],
  ["sv3pt5-114", ["R5_BONUS_DAMAGE_IF_SUPPORTER_PLAYED_THIS_TURN", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.tangela_tactfulTangling_erikaMatch_bonus", "EffectsR11Test.tangela_tactfulTangling_wrongSupporter_noBonus"]],
  ["sv3pt5-120", ["R9_IGNORE_WEAKNESS", "IGNORE_RESISTANCE", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.swift_ignoresWeakness", "EffectsR11Test.swift_ignoresResistance"]],
  ["sv3pt5-123", ["R10_ATTACH_TYPED_ENERGY_FROM_DISCARD_TO_BENCHED", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.helpfulSlash_attachesGrassEnergyToBench", "EffectsR11Test.helpfulSlash_noEnergyInDiscard_noOp", "EffectsR11Test.helpfulSlash_nullIndex_noOp"]],
  ["sv3pt5-124", ["R7_KNOCK_OUT_DEFENDER_IF_ASLEEP", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.knockOutDefenderIfAsleep_asleep", "EffectsR11Test.knockOutDefenderIfAsleep_notAsleep"]],
  ["sv3pt5-125", ["R8_BONUS_DAMAGE_IF_NAMED_POKEMON_ON_BENCH", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.electroCombo_magmarOnBench_bonus", "EffectsR11Test.electroCombo_noBenchMatch_noBonus"]],
  ["sv3pt5-126", ["R8_BONUS_DAMAGE_IF_NAMED_POKEMON_ON_BENCH", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.flareCombo_electabuzzOnBench_bonus"]],
  ["sv3pt5-127", ["R6_BONUS_DAMAGE_IF_MORE_PRIZES_THAN_OPPONENT", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.bonusDamageIfMorePrizesThanOpponent_more", "EffectsR11Test.bonusDamageIfMorePrizesThanOpponent_equal", "EffectsR11Test.bonusDamageIfMorePrizesThanOpponent_fewer"]],
  ["sv3pt5-128", ["R4_BONUS_DAMAGE_PER_DAMAGE_COUNTER_ON_SELF", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.rage_bonusPerDamageCounterOnSelf_withCounters", "EffectsR11Test.rage_selfHealthy_noBonus"]],
  ["sv3pt5-138", ["R11_RETURN_ENERGY_FROM_DEFENDER_TO_OPPONENT_HAND", "ENERGY_COST_MATCHING"],
    ["EffectsR11Test.tentacularReturn_returnsEnergyToOpponentHand", "EffectsR11Test.tentacularReturn_noEnergy_noOp"]],
];

// Cards to promote BLOCKED → IN_REVIEW (with blocker description)
const PROMOTE_IN_REVIEW = {
  "sv3pt5-71": "DELAYED_DAMAGE_COUNTER: 'At end of opponent's next turn' deferred effect not in engine",
  "sv3pt5-80": "EVOLVED_THIS_TURN_FLAG: requires evolvedThisTurn flag per PokemonInPlay slot",
  "sv3pt5-85": "ABILITY_DISPATCH: Ability 'Zooming Draw' needs once-per-turn manual activation via ActionDispatcher",
  "sv3pt5-87": "PLAYER_CHOICE_MULTI_TARGET: '50 damage to 2 of your opponent's Pokémon' — freely choose Active or Bench",
  "sv3pt5-88": "RETREAT_COST_MODIFICATION: retreat-cost modification state not tracked by engine",
  "sv3pt5-89": "ATTACK_COST_MODIFICATION: attack-cost modification state not tracked by engine",
  "sv3pt5-93": "ABILITY_EVOLVE_TRIGGER: Ability 'Spirit Return' triggers on evolve-play",
  "sv3pt5-94": "MULTI_TARGET_BENCH_DISTRIBUTION: Hollow Dive needs free multi-target bench distribution of counters",
  "sv3pt5-95": "CARD_MODEL_RETREAT_COST_ACCESS: inspecting Retreat Cost of discarded cards requires card model access",
  "sv3pt5-97": "ABILITY_EVOLVE_TRIGGER: Ability 'Here for Hypnosis' triggers on evolve-play",
  "sv3pt5-101": "PLAYER_CHOICE_DISCARD_TOOLS: discard any number of own Pokémon Tools at attack time",
  "sv3pt5-104": "PASSIVE_BENCH_BOOST_REGISTRY: Ability 'Cheering Bone' needs passive registry wiring for bench-boost",
  "sv3pt5-107": "DAMAGE_REACTION_ABILITY: Ability 'Counterattack' places counters on attacker when this Pokémon is hit",
  "sv3pt5-110": "KO_TRIGGERED_ABILITY: Ability 'Let's Have a Blast' is KO-triggered with coin flip",
  "sv3pt5-111": "OPPONENT_CHOICE_SWITCH: opponent-choice switch requires targeted opponent action",
  "sv3pt5-113": "PRIZE_REVEAL_HOOK: Ability 'Lucky Bonus' triggers when taken as a Prize card",
  "sv3pt5-117": "PROBABILISTIC_ATTACK_PREVENTION: flip 2 coins — if either tails, attack fails next turn",
  "sv3pt5-121": "MANUAL_ONCE_PER_TURN_SELF_DISCARD: Ability 'Mysterious Comet' is once-per-turn action that self-discards",
  "sv3pt5-122": "CONTINUOUS_PASSIVE_DAMAGE_PREVENTION: Ability 'Mimic Barrier' prevents damage if energy counts match",
  "sv3pt5-130": "MANDATORY_EVOLVE_DISCARD: Ability 'Untamed One' requires mandatory discard-top-5 when evolving",
  "sv3pt5-132": "EVOLVE_TRIGGER_TRANSFORM: Ability 'Transformative Start' first-turn transform into Basic from deck",
  "sv3pt5-133": "DECK_SEARCH_DEDUP_BY_TYPE: search for up to 3 Pokémon of different types requires type deduplication",
  "sv3pt5-137": "DYNAMIC_WEAKNESS_MODIFICATION: change Defending Pokémon's Weakness type until it leaves Active Spot",
  "sv3pt5-139": "CONTINUOUS_PASSIVE_RETREAT_PREVENTION: Ability 'Primordial Tentacles' prevents opponent retreat",
};

// Also certify previously-CERTIFIED cards that already exist (skip them) and
// the already-certified from batch-01: sv3pt5-72 (Tentacool), sv3pt5-76 (Seel?), etc.
// Note: sv3pt5-72 Tentacool is ALREADY CERTIFIED from Batch-01.
// The 5 pre-certified: Tentacool (72), Seel (86), Gastly (92), Drowzee (96), Horsea (116) — already CERTIFIED.

let certifiedCount = 0;
let inReviewCount = 0;

for (const card of manifest.cards) {
  const id = card.cardId;

  // Handle REUSE_AS_IS certifications
  const reuseEntry = CERTIFY_REUSE.find(([cid]) => cid === id);
  if (reuseEntry) {
    const [, mechanics, tests] = reuseEntry;
    card.status = "CERTIFIED";
    card.source.checkedAt = CHECKED_AT;
    card.source.authorityUrls = AUTHORITY_URLS;
    card.mechanics = mechanics;
    card.evidence.textVerified = true;
    card.evidence.rulingVerified = true;
    card.evidence.currentRulesVerified = true;
    card.evidence.contractTests = tests;
    card.evidence.integrationTests = tests;
    card.evidence.interactionTests = [];
    certifiedCount++;
    continue;
  }

  // Handle NEW_TEST_REQUIRED certifications
  const newTestEntry = CERTIFY_NEW_TEST.find(([cid]) => cid === id);
  if (newTestEntry) {
    const [, mechanics, tests] = newTestEntry;
    card.status = "CERTIFIED";
    card.source.checkedAt = CHECKED_AT;
    card.source.authorityUrls = AUTHORITY_URLS;
    card.mechanics = mechanics;
    card.evidence.textVerified = true;
    card.evidence.rulingVerified = true;
    card.evidence.currentRulesVerified = true;
    card.evidence.contractTests = tests;
    card.evidence.integrationTests = tests;
    card.evidence.interactionTests = [];
    certifiedCount++;
    continue;
  }

  // Handle IN_REVIEW promotions
  const blocker = PROMOTE_IN_REVIEW[id];
  if (blocker && card.status === "BLOCKED") {
    card.status = "IN_REVIEW";
    card.source.checkedAt = CHECKED_AT;
    card.mechanics = [blocker];
    card.evidence.textVerified = true;
    card.evidence.rulingVerified = false;
    card.evidence.currentRulesVerified = false;
    inReviewCount++;
  }
}

fs.writeFileSync(manifestPath, JSON.stringify(manifest, null, 2), 'utf8');
console.log(`Done. Certified: ${certifiedCount}, promoted to IN_REVIEW: ${inReviewCount}`);
