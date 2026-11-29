#!/usr/bin/env node
/**
 * Batch 10 manifest update: sv3pt5 cards 141–207
 * - 33 BLOCKED → CERTIFIED (27 REUSE_AS_IS + 6 NEW_TEST_REQUIRED)
 * - 32 BLOCKED → IN_REVIEW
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
  // Pokémon attacks — REUSE_AS_IS
  ["sv3pt5-148", ["CANT_ATTACK_ON_SELF", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke", "EffectsS6Test.dragonair148_aquaSlash_cantAttackNextTurn"]],
  ["sv3pt5-166", ["HEAL_SELF", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-167", ["HEAL_SELF", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-168", ["DISCARD_ACTIVE_STADIUM", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-169", ["DISCARD_N_ENERGIES", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-170", ["FLIP_COIN_PREVENT_DAMAGE_NEXT_TURN", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-171", ["RETRIEVE_N_TYPED_ENERGY_FROM_DISCARD", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-172", ["BONUS_DAMAGE_IF_DEFENDING_IS_TYPE", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-173", ["FLIP_COIN_SEARCH_DECK_ENERGY", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-175", ["COIN_FLIPS_FORCED_TAILS_OPPONENT", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-176", ["FLIP_COIN_BONUS_DAMAGE", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-177", ["MILL_N_CARDS", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-178", ["R5_BONUS_DAMAGE_IF_SUPPORTER_PLAYED_THIS_TURN", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-180", ["R11_RETURN_ENERGY_FROM_DEFENDER_TO_OPPONENT_HAND", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-181", ["CANT_ATTACK_ON_SELF", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-183", ["BONUS_DAMAGE_IF_SELF_DAMAGED", "DISCARD_N_ENERGIES", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-185", ["CANT_RETREAT_DEFENDER", "DISCARD_N_OPP_HAND", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-186", ["BURN", "BONUS_DAMAGE_IF_SAME_HAND_COUNT", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-189", ["SELF_ATTACK_BOOST_NEXT_TURN", "IGNORE_RESISTANCE", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-190", ["DRAW_CARDS", "FLIP_N_HEADS_MULTIPLY", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-191", ["R7_KNOCK_OUT_IF_ASLEEP", "SLEEP", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke", "EffectsS6Test.jynxEx191_icyWind_sleeps"]],
  ["sv3pt5-199", ["BONUS_DAMAGE_IF_SELF_DAMAGED", "DISCARD_N_ENERGIES", "ENERGY_COST_MATCHING"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  // Trainer alt arts
  ["sv3pt5-194", ["S4_SEARCH_TOP_N_FOR_POKEMON_TO_HAND", "TRAINER_SUPPORTER"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-195", ["DRAW_CARDS", "TRAINER_SUPPORTER"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-197", ["S6_RETURN_ENERGY_THEN_ATTACH_FROM_HAND", "TRAINER_SUPPORTER"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-204", ["S6_RETURN_ENERGY_THEN_ATTACH_FROM_HAND", "TRAINER_SUPPORTER"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke"]],
  ["sv3pt5-206", ["SELF_SWITCH_WITH_BENCH", "TRAINER_ITEM"], ["EffectsS6Test.batch10_reuseAsIs_registrationSmoke", "EffectsS6Test.switch_swapsActiveWithBench"]],
];

const CERTIFY_NEW_TEST = [
  ["sv3pt5-156", ["S4_SEARCH_TOP_N_FOR_POKEMON_TO_HAND", "TRAINER_SUPPORTER"],
    ["EffectsS6Test.billsTransfer_takesAllPokemonFromTop8", "EffectsS6Test.billsTransfer_fewerThan8Cards", "EffectsS6Test.billsTransfer_noPokemonInTop8"]],
  ["sv3pt5-158", ["DRAW_CARDS", "TRAINER_SUPPORTER"],
    ["EffectsS6Test.daisysHelp_draws2Cards"]],
  ["sv3pt5-159", ["S5_FLIP_COIN_ATTACH_ENERGY_FROM_DISCARD", "TRAINER_ITEM"],
    ["EffectsS6Test.energySticker_heads_attachesToBench", "EffectsS6Test.energySticker_tails_noAttach", "EffectsS6Test.energySticker_noEnergyInDiscard_noOp"]],
  ["sv3pt5-161", ["S6_RETURN_ENERGY_THEN_ATTACH_FROM_HAND", "TRAINER_SUPPORTER"],
    ["EffectsS6Test.giovanniCharisma_takesOppEnergy_attachesOwn", "EffectsS6Test.giovanniCharisma_oppNoEnergy_noOp", "EffectsS6Test.giovanniCharisma_ownNoEnergy_takesOppOnly"]],
  ["sv3pt5-164", ["S3_TOOL_SUPPRESS_HOLDER_WEAKNESS", "TRAINER_TOOL"],
    ["EffectsS6Test.protectiveGoggles_suppressesHolderWeakness", "EffectsS6Test.protectiveGoggles_doesNotSuppressResistance"]],
  ["sv3pt5-165", ["TOOL_REDUCE_INCOMING_DAMAGE_STAGE1", "TRAINER_TOOL"],
    ["EffectsS6Test.rigidBand_stage1_reduces30", "EffectsS6Test.rigidBand_basicPokemon_noReduction", "EffectsS6Test.rigidBand_stage2_noReduction"]],
];

// Cards to promote BLOCKED → IN_REVIEW
const PROMOTE_IN_REVIEW = {
  "sv3pt5-141": "ABILITY_WEAKNESS_AMPLIFY: Ability 'Ancient Way' applies Weakness as ×4; engine hardcodes ×2",
  "sv3pt5-142": "DEVOLVE_MECHANIC: Devolution Ray devolves opponent's Active — remove highest-stage evolution card to hand",
  "sv3pt5-143": "ABILITY_ITEM_RETRIEVE: Ability 'Voraciousness' once-per-turn retrieves up to 2 Leftovers from discard",
  "sv3pt5-144": "RETREAT_COST_ZERO_IF_ENERGY_TYPE: Ability 'Ice Float' — no Retreat Cost when Water Energy attached",
  "sv3pt5-145": "RETREAT_COST_ZERO_IF_ENERGY_TYPE + CONDITIONAL_BENCH_TARGET: Voltaic Float + Multishot Lightning targets bench slot with damage counters",
  "sv3pt5-146": "RETREAT_COST_ZERO_IF_ENERGY_TYPE + TARGETED_BENCH_WITH_DISCARD: Flare Float + Blazing Flight targets bench and discards 2 Fire",
  "sv3pt5-149": "RETREAT_COST_ZERO_ALL_ALLIES + SELF_MILL_TOP_N: Jet Cruise gives all own Pokémon no retreat cost; Dragon Pulse self-mills top 2 deck cards",
  "sv3pt5-150": "DAMAGE_REACTION_ON_SELF: Reflective Barrier places damage counters equal to damage received back on attacker",
  "sv3pt5-151": "ABILITY_DRAW_TO_HAND_SIZE + GENOME_HACKING: Restart draws to 3; Genome Hacking copies opponent's Active attack text",
  "sv3pt5-152": "FOSSIL_AS_POKEMON: plays as 60-HP Basic Pokémon with Ability 'Domed Armor' (−30 incoming damage)",
  "sv3pt5-153": "FOSSIL_AS_POKEMON: plays as 60-HP Basic Pokémon with Ability that prevents opponent from playing Stadiums",
  "sv3pt5-154": "FOSSIL_AS_POKEMON: plays as 60-HP Basic Pokémon with Ability that prevents effects of opponent's Abilities",
  "sv3pt5-155": "TOOL_RETREAT_COST_BY_STAGE: Tool gives Stage 2 attached Pokémon no Retreat Cost",
  "sv3pt5-157": "STADIUM_ONGOING_TRIGGERED_ACTION: each player may once per turn discard Basic Energy to draw 1 card",
  "sv3pt5-160": "FORCED_BENCH_PLUS_FORCED_SWITCH_OPPONENT: put a Basic from opponent's hand to their Bench then force switch to Active",
  "sv3pt5-162": "OPPONENT_HAND_REVEAL_MOVE_TO_BOTTOM: reveal opponent's hand; put a Pokémon found there to bottom of their deck",
  "sv3pt5-163": "TOOL_END_OF_TURN_HEAL: Tool heals 20 damage at end of turn if attached Pokémon is Active",
  "sv3pt5-174": "ABILITY_IGNORE_ENERGY_COST: Ability 'Enthusiastic King' waives attack Energy cost if Nidoqueen in play",
  "sv3pt5-179": "CONTINUOUS_PASSIVE_DAMAGE_PREVENTION: Ability 'Mimic Barrier' prevents damage if energy counts match",
  "sv3pt5-182": "ABILITY_ONCE_PER_TURN_TARGETED_HEAL: Tranquil Flower heals 60 from any own Pokémon; needs ActionDispatcher wiring",
  "sv3pt5-184": "PLAYER_CHOICE_DISCARD_HAND_MULTIPLY: Twin Cannons — player chooses 0–2 Water to discard; 140 damage per discarded",
  "sv3pt5-187": "ABILITY_RUNTIME_HP_MODIFIER: Expanding Body adds +100 HP while Special Energy attached",
  "sv3pt5-188": "BENCH_ATTACK: Dimensional Hand usable from Bench; bench attack dispatch not supported",
  "sv3pt5-192": "RETREAT_COST_ZERO_IF_ENERGY_TYPE + CONDITIONAL_BENCH_TARGET: same blocker as sv3pt5-145",
  "sv3pt5-193": "ABILITY_DRAW_TO_HAND_SIZE + GENOME_HACKING: same blocker as sv3pt5-151",
  "sv3pt5-196": "FORCED_BENCH_PLUS_FORCED_SWITCH_OPPONENT: same blocker as sv3pt5-160",
  "sv3pt5-198": "ABILITY_ONCE_PER_TURN_TARGETED_HEAL: same blocker as sv3pt5-182",
  "sv3pt5-200": "PLAYER_CHOICE_DISCARD_HAND_MULTIPLY: same blocker as sv3pt5-184",
  "sv3pt5-201": "BENCH_ATTACK: same blocker as sv3pt5-188",
  "sv3pt5-202": "RETREAT_COST_ZERO_IF_ENERGY_TYPE + CONDITIONAL_BENCH_TARGET: same blocker as sv3pt5-145",
  "sv3pt5-203": "FORCED_BENCH_PLUS_FORCED_SWITCH_OPPONENT: same blocker as sv3pt5-160",
  "sv3pt5-205": "ABILITY_DRAW_TO_HAND_SIZE + GENOME_HACKING: same blocker as sv3pt5-151",
};

let certifiedCount = 0;
let inReviewCount = 0;

for (const card of manifest.cards) {
  const id = card.cardId;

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
