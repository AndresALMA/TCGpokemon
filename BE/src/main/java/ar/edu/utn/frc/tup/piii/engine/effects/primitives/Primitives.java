package ar.edu.utn.frc.tup.piii.engine.effects.primitives;

import ar.edu.utn.frc.tup.piii.engine.attack.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Card;

/**
 * Façade for reusable, stateless card-effect building blocks.
 * All implementations live in focused package-private classes; this class provides
 * the single stable public API consumed via {@code import static Primitives.*}.
 */
public final class Primitives {

    private Primitives() {}

    // ── Status effects ───────────────────────────────────────────────────────

    public static void poison(AttackContext ctx)                          { StatusPrimitives.poison(ctx); }
    public static void confuse(AttackContext ctx)                         { StatusPrimitives.confuse(ctx); }
    public static void paralyze(AttackContext ctx)                        { StatusPrimitives.paralyze(ctx); }
    public static void sleep(AttackContext ctx)                           { StatusPrimitives.sleep(ctx); }
    public static void burn(AttackContext ctx)                            { StatusPrimitives.burn(ctx); }
    public static void confuseSelf(AttackContext ctx)                     { StatusPrimitives.confuseSelf(ctx); }
    public static void sleepSelf(AttackContext ctx)                       { StatusPrimitives.sleepSelf(ctx); }
    public static void confuseAndPoison(AttackContext ctx)                { StatusPrimitives.confuseAndPoison(ctx); }
    public static void sleepBothActives(AttackContext ctx)                { StatusPrimitives.sleepBothActives(ctx); }
    public static void applyChosenStatusCondition(AttackContext ctx)      { StatusPrimitives.applyChosenStatusCondition(ctx); }
    public static void suppressDefenderAbilities(AttackContext ctx)       { StatusPrimitives.suppressDefenderAbilities(ctx); }

    public static boolean abilitiesSuppressed(PokemonInPlay pip, GameState state) {
        return StatusPrimitives.abilitiesSuppressed(pip, state);
    }

    // ── Coin flips ───────────────────────────────────────────────────────────

    public static void ifHeads(AttackContext ctx, Runnable action)        { CoinPrimitives.ifHeads(ctx, action); }
    public static void ifTails(AttackContext ctx, Runnable action)        { CoinPrimitives.ifTails(ctx, action); }
    public static int  flipNHeads(AttackContext ctx, int n)               { return CoinPrimitives.flipNHeads(ctx, n); }
    public static int  flipUntilTails(AttackContext ctx)                  { return CoinPrimitives.flipUntilTails(ctx); }
    public static void flipNAllHeadsOrNothing(AttackContext ctx, int n)   { CoinPrimitives.flipNAllHeadsOrNothing(ctx, n); }

    public static void singleFlipHeadsBonusTailsSelfDamage(AttackContext ctx, int bonus, int selfDmg) {
        CoinPrimitives.singleFlipHeadsBonusTailsSelfDamage(ctx, bonus, selfDmg);
    }
    public static void flipUntilTailsOrConfuseIfFirstTails(AttackContext ctx, int damagePerHead) {
        CoinPrimitives.flipUntilTailsOrConfuseIfFirstTails(ctx, damagePerHead);
    }

    // ── Damage counter placement ─────────────────────────────────────────────

    public static void overrideBaseDamage(AttackContext ctx, int value)   { DamagePrimitives.overrideBaseDamage(ctx, value); }
    public static void damageSelf(AttackContext ctx, int amount)          { DamagePrimitives.damageSelf(ctx, amount); }

    public static void damageEachBothSidesBenched(AttackContext ctx, int amount)  { DamagePrimitives.damageEachBothSidesBenched(ctx, amount); }
    public static void damageEachOpponentBenched(AttackContext ctx, int amount)   { DamagePrimitives.damageEachOpponentBenched(ctx, amount); }
    public static void damageEachOpponentPokemon(AttackContext ctx, int amount)   { DamagePrimitives.damageEachOpponentPokemon(ctx, amount); }
    public static void damageEachOwnBenched(AttackContext ctx, int amount)        { DamagePrimitives.damageEachOwnBenched(ctx, amount); }
    public static void damageSingleBenchTarget(AttackContext ctx, int damage)     { DamagePrimitives.damageSingleBenchTarget(ctx, damage); }
    public static void damageTwoBenchTargets(AttackContext ctx, int damage)       { DamagePrimitives.damageTwoBenchTargets(ctx, damage); }
    public static void damageTwoOpponentTargets(AttackContext ctx, int damage)    { DamagePrimitives.damageTwoOpponentTargets(ctx, damage); }
    public static void damageBenchTargetIfHasCounters(AttackContext ctx, int dmg) { DamagePrimitives.damageBenchTargetIfHasCounters(ctx, dmg); }
    public static void putDamageCountersOnAllOpponentPokemon(AttackContext ctx, int counters) {
        DamagePrimitives.putDamageCountersOnAllOpponentPokemon(ctx, counters);
    }
    public static void setBothActivesToTenHpRemaining(AttackContext ctx)          { DamagePrimitives.setBothActivesToTenHpRemaining(ctx); }
    public static void setBothActivesRemainingHpTo10(AttackContext ctx)           { DamagePrimitives.setBothActivesRemainingHpTo10(ctx); }
    public static void delayedDamageCountersOnDefenderEndOfNextTurn(AttackContext ctx, int counters) {
        DamagePrimitives.delayedDamageCountersOnDefenderEndOfNextTurn(ctx, counters);
    }
    public static int  selfDamageCounters(AttackContext ctx)                      { return DamagePrimitives.selfDamageCounters(ctx); }
    public static int  defenderDamageCounters(AttackContext ctx)                  { return DamagePrimitives.defenderDamageCounters(ctx); }
    public static int  selfRemainingHp(AttackContext ctx)                         { return DamagePrimitives.selfRemainingHp(ctx); }
    public static void distributeCountersBySelectedTokens(AttackContext ctx, int counters) {
        DamagePrimitives.distributeCountersBySelectedTokens(ctx, counters);
    }
    public static void damagePerExcessEnergyOfType(AttackContext ctx, EnergyType energyType, int cost, int bonusPerExcess) {
        DamagePrimitives.damagePerExcessEnergyOfType(ctx, energyType, cost, bonusPerExcess);
    }
    public static void knockOutDefenderIfAsleep(AttackContext ctx)                { DamagePrimitives.knockOutDefenderIfAsleep(ctx); }
    public static void knockOutDefenderIfTeamPlasma(AttackContext ctx)            { DamagePrimitives.knockOutDefenderIfTeamPlasma(ctx); }
    public static void minusDamagePerDefenderRetreatCost(AttackContext ctx, int base, int per) {
        DamagePrimitives.minusDamagePerDefenderRetreatCost(ctx, base, per);
    }
    public static void overrideBaseDamageIfSelfRemainingHpAtMost(AttackContext ctx, int threshold, int value) {
        DamagePrimitives.overrideBaseDamageIfSelfRemainingHpAtMost(ctx, threshold, value);
    }
    public static void reduceDamageByDefenderColorlessRetreatCost(AttackContext ctx, int reductionPerColorless) {
        DamagePrimitives.reduceDamageByDefenderColorlessRetreatCost(ctx, reductionPerColorless);
    }
    public static void discard5FromDeckAndDamage80PerRetreatCost4Pokemon(AttackContext ctx) {
        DamagePrimitives.discard5FromDeckAndDamage80PerRetreatCost4Pokemon(ctx);
    }
    public static void baseDamageTimesOpponentHandTrainerCount(AttackContext ctx, int damagePerTrainer) {
        DamagePrimitives.baseDamageTimesOpponentHandTrainerCount(ctx, damagePerTrainer);
    }
    public static void doNothingIfSelfEvolvedThisTurn(AttackContext ctx)  { DamagePrimitives.doNothingIfSelfEvolvedThisTurn(ctx); }
    public static void doNothingIfOwnTeamPlasmaInPlay(AttackContext ctx)  { DamagePrimitives.doNothingIfOwnTeamPlasmaInPlay(ctx); }
    public static void requiresSelfConfusedOrDoNothing(AttackContext ctx) { DamagePrimitives.requiresSelfConfusedOrDoNothing(ctx); }
    public static void bonusPrizeIfKO(AttackContext ctx, int extra)       { DamagePrimitives.bonusPrizeIfKO(ctx, extra); }

    // ── Healing ──────────────────────────────────────────────────────────────

    public static void healSelf(AttackContext ctx, int amount)            { HealBonusPrimitives.healSelf(ctx, amount); }
    public static void healSelfAll(AttackContext ctx)                     { HealBonusPrimitives.healSelfAll(ctx); }
    public static void healSelfAndClearStatus(AttackContext ctx, int amount) { HealBonusPrimitives.healSelfAndClearStatus(ctx, amount); }
    public static void healAll(AttackContext ctx, int amount)             { HealBonusPrimitives.healAll(ctx, amount); }
    public static void healAllBenched(AttackContext ctx, int amount)      { HealBonusPrimitives.healAllBenched(ctx, amount); }
    public static void healOneOfYourPokemon(AttackContext ctx, int amount){ HealBonusPrimitives.healOneOfYourPokemon(ctx, amount); }
    public static void healSelfEqualToDamageDealt(AttackContext ctx)      { HealBonusPrimitives.healSelfEqualToDamageDealt(ctx); }

    // ── Bonus damage ─────────────────────────────────────────────────────────

    public static void bonusDamageIfDefendingIsTeamPlasma(AttackContext ctx, int bonus)        { HealBonusPrimitives.bonusDamageIfDefendingIsTeamPlasma(ctx, bonus); }
    public static void bonusDamageIfDefendingIsEX(AttackContext ctx, int bonus)                { HealBonusPrimitives.bonusDamageIfDefendingIsEX(ctx, bonus); }
    public static void bonusDamageIfDefendingIsType(AttackContext ctx, EnergyType type, int bonus) { HealBonusPrimitives.bonusDamageIfDefendingIsType(ctx, type, bonus); }
    public static void bonusDamagePerEnergyOnDefending(AttackContext ctx, int bonus)           { HealBonusPrimitives.bonusDamagePerEnergyOnDefending(ctx, bonus); }
    public static void bonusDamagePerDamageCounterOnDefender(AttackContext ctx, int bonus)     { HealBonusPrimitives.bonusDamagePerDamageCounterOnDefender(ctx, bonus); }
    public static void bonusDamageIfDefenderHasDamageCounters(AttackContext ctx, int bonus)   { HealBonusPrimitives.bonusDamageIfDefenderHasDamageCounters(ctx, bonus); }
    public static void bonusDamageIfSelfHasDamageCounters(AttackContext ctx, int bonus)       { HealBonusPrimitives.bonusDamageIfSelfHasDamageCounters(ctx, bonus); }
    public static void bonusDamageIfSameHandCount(AttackContext ctx, int bonus)               { HealBonusPrimitives.bonusDamageIfSameHandCount(ctx, bonus); }
    public static void bonusDamagePerOpponentBenchedCount(AttackContext ctx, int bonusPerBench){ HealBonusPrimitives.bonusDamagePerOpponentBenchedCount(ctx, bonusPerBench); }
    public static void bonusDamageIfAnySupporterPlayedThisTurn(AttackContext ctx, int bonus)  { HealBonusPrimitives.bonusDamageIfAnySupporterPlayedThisTurn(ctx, bonus); }
    public static void bonusDamagePerDistinctBasicEnergyType(AttackContext ctx, int bonus)    { HealBonusPrimitives.bonusDamagePerDistinctBasicEnergyType(ctx, bonus); }
    public static void bonusDamageIfHasTool(AttackContext ctx, int bonus)                     { HealBonusPrimitives.bonusDamageIfHasTool(ctx, bonus); }
    public static void bonusDamagePerDamageCounterOnSelf(AttackContext ctx, int bonus)        { HealBonusPrimitives.bonusDamagePerDamageCounterOnSelf(ctx, bonus); }
    public static void bonusDamageIfSupporterPlayedThisTurn(AttackContext ctx, String name, int bonus) { HealBonusPrimitives.bonusDamageIfSupporterPlayedThisTurn(ctx, name, bonus); }
    public static void bonusDamageIfMorePrizesThanOpponent(AttackContext ctx, int bonus)      { HealBonusPrimitives.bonusDamageIfMorePrizesThanOpponent(ctx, bonus); }
    public static void bonusDamageIfNamedPokemonOnBench(AttackContext ctx, String name, int bonus) { HealBonusPrimitives.bonusDamageIfNamedPokemonOnBench(ctx, name, bonus); }
    public static void bonusDamageIfSelfRemainingHpIs(AttackContext ctx, int hp, int bonus)   { HealBonusPrimitives.bonusDamageIfSelfRemainingHpIs(ctx, hp, bonus); }

    @SafeVarargs
    public static void bonusDamageAndMultiStatusIfHandEmpty(AttackContext ctx, int bonus,
            java.util.function.Consumer<AttackContext>... effects) {
        HealBonusPrimitives.bonusDamageAndMultiStatusIfHandEmpty(ctx, bonus, effects);
    }

    public static void ignoreResistance(AttackContext ctx)                { HealBonusPrimitives.ignoreResistance(ctx); }
    public static void ignoreWeakness(AttackContext ctx)                  { HealBonusPrimitives.ignoreWeakness(ctx); }
    public static void selfAttackBoostNextTurn(AttackContext ctx, int amount) { HealBonusPrimitives.selfAttackBoostNextTurn(ctx, amount); }
    public static void optionalBoostBonus(AttackContext ctx, int bonus)   { HealBonusPrimitives.optionalBoostBonus(ctx, bonus); }
    public static void optionalBoostSelfDamage(AttackContext ctx, int selfDmg) { HealBonusPrimitives.optionalBoostSelfDamage(ctx, selfDmg); }

    // ── Energy operations ────────────────────────────────────────────────────

    public static void discardOneEnergy(AttackContext ctx)                { EnergyPrimitives.discardOneEnergy(ctx); }
    public static void discardAllEnergy(AttackContext ctx)                { EnergyPrimitives.discardAllEnergy(ctx); }
    public static void discardFirstTypedEnergy(AttackContext ctx, String typeName) { EnergyPrimitives.discardFirstTypedEnergy(ctx, typeName); }
    public static void discardAllTypedEnergy(AttackContext ctx, String typeName)   { EnergyPrimitives.discardAllTypedEnergy(ctx, typeName); }
    public static void discardNEnergies(AttackContext ctx, int n)         { EnergyPrimitives.discardNEnergies(ctx, n); }
    public static void discardSpecialEnergyFromDefender(AttackContext ctx){ EnergyPrimitives.discardSpecialEnergyFromDefender(ctx); }
    public static void discardTypedEnergyFromDefender(AttackContext ctx, EnergyType type) { EnergyPrimitives.discardTypedEnergyFromDefender(ctx, type); }
    public static void discardAnyEnergyFromDefender(AttackContext ctx)    { EnergyPrimitives.discardAnyEnergyFromDefender(ctx); }
    public static void discardNTypedEnergiesFromSelf(AttackContext ctx, EnergyType type, int n) { EnergyPrimitives.discardNTypedEnergiesFromSelf(ctx, type, n); }

    public static void returnEnergiesOfTypeToHand(AttackContext ctx, EnergyType energyType, int count) {
        EnergyPrimitives.returnEnergiesOfTypeToHand(ctx, energyType, count);
    }
    public static void returnEnergyFromDefenderToOpponentHand(AttackContext ctx) { EnergyPrimitives.returnEnergyFromDefenderToOpponentHand(ctx); }
    public static void returnDefenderEnergiesToHandIfNamedKoedLastTurn(AttackContext ctx, String name) {
        EnergyPrimitives.returnDefenderEnergiesToHandIfNamedKoedLastTurn(ctx, name);
    }
    public static void searchDeckForTypedEnergyAndAttachToSelf(AttackContext ctx, EnergyType type) {
        EnergyPrimitives.searchDeckForTypedEnergyAndAttachToSelf(ctx, type);
    }
    public static void searchDeckForBasicEnergyAndAttachToAny(AttackContext ctx)  { EnergyPrimitives.searchDeckForBasicEnergyAndAttachToAny(ctx); }
    public static void searchDeckForTypedEnergyAndAttachToBenched(AttackContext ctx, EnergyType type, int benchIdx) {
        EnergyPrimitives.searchDeckForTypedEnergyAndAttachToBenched(ctx, type, benchIdx);
    }
    public static void attachTypedEnergyFromDiscardToBenched(AttackContext ctx, EnergyType type) {
        EnergyPrimitives.attachTypedEnergyFromDiscardToBenched(ctx, type);
    }
    public static void attachNTypedEnergyFromDiscardToSelf(AttackContext ctx, EnergyType type, int n) {
        EnergyPrimitives.attachNTypedEnergyFromDiscardToSelf(ctx, type, n);
    }
    public static void retrieveNTypedEnergyFromDiscardToHand(AttackContext ctx, EnergyType type, int n) {
        EnergyPrimitives.retrieveNTypedEnergyFromDiscardToHand(ctx, type, n);
    }
    public static void moveTypedEnergyFromSelfToBenched(AttackContext ctx, EnergyType type)    { EnergyPrimitives.moveTypedEnergyFromSelfToBenched(ctx, type); }
    public static void moveTypedEnergyFromSelfToBenchTarget(AttackContext ctx, String typeWord){ EnergyPrimitives.moveTypedEnergyFromSelfToBenchTarget(ctx, typeWord); }
    public static void moveOpponentSpecialEnergiesBySelectedPairs(AttackContext ctx)           { EnergyPrimitives.moveOpponentSpecialEnergiesBySelectedPairs(ctx); }
    public static void discardTopOrAttachIfTypedEnergy(AttackContext ctx, EnergyType type)     { EnergyPrimitives.discardTopOrAttachIfTypedEnergy(ctx, type); }
    public static void discardUpToNBasicWaterFromHandAndOverrideDamage(AttackContext ctx, int maxN, int damagePerCard) {
        EnergyPrimitives.discardUpToNBasicWaterFromHandAndOverrideDamage(ctx, maxN, damagePerCard);
    }
    public static void discardBasicTypedEnergyFromHandForDamage(AttackContext ctx, String typeWord, int max, int perCard) {
        EnergyPrimitives.discardBasicTypedEnergyFromHandForDamage(ctx, typeWord, max, perCard);
    }
    public static void discardSelectedOwnEnergiesTimesDamage(AttackContext ctx, int per)       { EnergyPrimitives.discardSelectedOwnEnergiesTimesDamage(ctx, per); }
    public static void flipNAttachWaterFromDiscardToBench(AttackContext ctx, int n)            { EnergyPrimitives.flipNAttachWaterFromDiscardToBench(ctx, n); }

    // ── Deck / hand operations ───────────────────────────────────────────────

    public static void millNCards(AttackContext ctx, int n)               { DeckPrimitives.millNCards(ctx, n); }
    public static void drawCards(AttackContext ctx, int n)                { DeckPrimitives.drawCards(ctx, n); }
    public static void drawUntilHandSizeN(AttackContext ctx, int n)       { DeckPrimitives.drawUntilHandSizeN(ctx, n); }
    public static void discardRandomOpponentHand(AttackContext ctx)       { DeckPrimitives.discardRandomOpponentHand(ctx); }
    public static void discardNRandomFromOpponentHand(AttackContext ctx, int n) { DeckPrimitives.discardNRandomFromOpponentHand(ctx, n); }

    public static void searchDeckForNBasicToBench(AttackContext ctx, EnergyType typeFilter, int n) {
        DeckPrimitives.searchDeckForNBasicToBench(ctx, typeFilter, n);
    }
    public static void searchDeckForNPokemonToHand(AttackContext ctx, int n)   { DeckPrimitives.searchDeckForNPokemonToHand(ctx, n); }
    public static void searchDeckForNamedPokemonToBench(AttackContext ctx, String name, int n) {
        DeckPrimitives.searchDeckForNamedPokemonToBench(ctx, name, n);
    }
    public static void searchDeckForSupporterToHand(AttackContext ctx)         { DeckPrimitives.searchDeckForSupporterToHand(ctx); }
    public static void searchDeckForNamedSupporterToHand(AttackContext ctx, String supporterName) {
        DeckPrimitives.searchDeckForNamedSupporterToHand(ctx, supporterName);
    }
    public static void searchDeckForUpToNSupportersToHand(AttackContext ctx, int n) {
        DeckPrimitives.searchDeckForUpToNSupportersToHand(ctx, n);
    }
    public static void searchDeckForNAnyCardsToHand(AttackContext ctx, int n)  { DeckPrimitives.searchDeckForNAnyCardsToHand(ctx, n); }
    public static void searchDeckForPokemonOfDistinctTypesToHand(AttackContext ctx, int n) {
        DeckPrimitives.searchDeckForPokemonOfDistinctTypesToHand(ctx, n);
    }
    public static void reorderTopNOfDeck(AttackContext ctx, int n)             { DeckPrimitives.reorderTopNOfDeck(ctx, n); }
    public static void retrieveNPokemonFromDiscard(AttackContext ctx, int n)   { DeckPrimitives.retrieveNPokemonFromDiscard(ctx, n); }
    public static void retrieveNItemCardsFromDiscard(AttackContext ctx, int n) { DeckPrimitives.retrieveNItemCardsFromDiscard(ctx, n); }
    public static void retrieveNItemsByNameFragmentFromDiscard(AttackContext ctx, String nameFragment, int n) {
        DeckPrimitives.retrieveNItemsByNameFragmentFromDiscard(ctx, nameFragment, n);
    }
    public static void retrieveNFossilItemsFromDiscard(AttackContext ctx, int n) { DeckPrimitives.retrieveNFossilItemsFromDiscard(ctx, n); }
    public static void revealTopNTakeTeamPlasmaToHand(AttackContext ctx, int n)  { DeckPrimitives.revealTopNTakeTeamPlasmaToHand(ctx, n); }
    public static void revealOpponentTopCardOptionalShuffle(AttackContext ctx)   { DeckPrimitives.revealOpponentTopCardOptionalShuffle(ctx); }
    public static void searchStage2ToBenchPerAttachedEnergy(AttackContext ctx)   { DeckPrimitives.searchStage2ToBenchPerAttachedEnergy(ctx); }
    public static void forceOpponentShuffleHandAndDraw(AttackContext ctx, int n) { DeckPrimitives.forceOpponentShuffleHandAndDraw(ctx, n); }

    // ── Board control ────────────────────────────────────────────────────────

    public static void cantUseThisAttackNextTurn(AttackContext ctx)       { BoardPrimitives.cantUseThisAttackNextTurn(ctx); }
    public static void lockThisAttackNextTurn(AttackContext ctx)          { BoardPrimitives.lockThisAttackNextTurn(ctx); }
    public static void cantRetreatOnDefender(AttackContext ctx)           { BoardPrimitives.cantRetreatOnDefender(ctx); }
    public static void cantAttackOnDefender(AttackContext ctx)            { BoardPrimitives.cantAttackOnDefender(ctx); }
    public static void cantAttackOnSelf(AttackContext ctx)                { BoardPrimitives.cantAttackOnSelf(ctx); }
    public static void lockOpponentStadiumNextTurn(AttackContext ctx)     { BoardPrimitives.lockOpponentStadiumNextTurn(ctx); }
    public static void lockOpponentSupporterNextTurn(AttackContext ctx)   { BoardPrimitives.lockOpponentSupporterNextTurn(ctx); }
    public static void lockOpponentItemNextTurn(AttackContext ctx)        { BoardPrimitives.lockOpponentItemNextTurn(ctx); }
    public static void lockOpponentCoinFlipsToTails(AttackContext ctx)    { BoardPrimitives.lockOpponentCoinFlipsToTails(ctx); }
    public static void discardActiveStadium(AttackContext ctx)            { BoardPrimitives.discardActiveStadium(ctx); }

    public static void preventAllDamageOnSelfNextTurnOnHeads(AttackContext ctx)        { BoardPrimitives.preventAllDamageOnSelfNextTurnOnHeads(ctx); }
    public static void preventAllDamageOnSelfIfLastCoinWasHeads(AttackContext ctx)     { BoardPrimitives.preventAllDamageOnSelfIfLastCoinWasHeads(ctx); }
    public static void preventAllDamageOnSelfNextTurn(AttackContext ctx)               { BoardPrimitives.preventAllDamageOnSelfNextTurn(ctx); }
    public static void preventDamageFromBasicNextTurn(AttackContext ctx)               { BoardPrimitives.preventDamageFromBasicNextTurn(ctx); }
    public static void reduceDefenderDamageNextTurn(AttackContext ctx, int amount)     { BoardPrimitives.reduceDefenderDamageNextTurn(ctx, amount); }
    public static void reduceIncomingDamageOnSelfNextTurn(AttackContext ctx, int amount) { BoardPrimitives.reduceIncomingDamageOnSelfNextTurn(ctx, amount); }
    public static void increaseDefenderRetreatCostNextTurn(AttackContext ctx, int n)   { BoardPrimitives.increaseDefenderRetreatCostNextTurn(ctx, n); }
    public static void increaseDefenderAttackCostNextTurn(AttackContext ctx, int n)    { BoardPrimitives.increaseDefenderAttackCostNextTurn(ctx, n); }

    public static void forceOpponentBenchSwitch(AttackContext ctx)                     { BoardPrimitives.forceOpponentBenchSwitch(ctx); }
    public static void selfSwitchWithBench(AttackContext ctx)                          { BoardPrimitives.selfSwitchWithBench(ctx); }

    public static void discardAllToolsFromOpponent(AttackContext ctx)                  { BoardPrimitives.discardAllToolsFromOpponent(ctx); }
    public static void discardSelectedOwnToolsBonus(AttackContext ctx, int per)        { BoardPrimitives.discardSelectedOwnToolsBonus(ctx, per); }
    public static void blockChosenDefenderAttackNextTurn(AttackContext ctx)            { BoardPrimitives.blockChosenDefenderAttackNextTurn(ctx); }
    public static void defenderAttackFailFlipsNextTurn(AttackContext ctx, int n)       { BoardPrimitives.defenderAttackFailFlipsNextTurn(ctx, n); }
    public static void reflectiveBarrierNextTurn(AttackContext ctx)                    { BoardPrimitives.reflectiveBarrierNextTurn(ctx); }
    public static void byeByeFlight(AttackContext ctx)                                 { BoardPrimitives.byeByeFlight(ctx); }
    public static void optionalDiscardFossilItemBonus(AttackContext ctx, int bonus)    { BoardPrimitives.optionalDiscardFossilItemBonus(ctx, bonus); }
    public static void genomeHackingModify(AttackContext ctx)                          { BoardPrimitives.genomeHackingModify(ctx); }
    public static void genomeHackingAfter(AttackContext ctx)                           { BoardPrimitives.genomeHackingAfter(ctx); }

    public static boolean isTeamPlasmaCard(Card c) { return BoardPrimitives.isTeamPlasmaCard(c); }

    // ── Query helpers ────────────────────────────────────────────────────────

    public static GameState.PlayerState attackingPlayer(AttackContext ctx) { return PrimitivesSupport.attackingPlayer(ctx); }
    public static GameState.PlayerState defendingPlayer(AttackContext ctx) { return PrimitivesSupport.defendingPlayer(ctx); }
    public static String defendingPlayerId(AttackContext ctx)              { return PrimitivesSupport.defendingPlayerId(ctx); }
    public static boolean isType(Card card, String typeName)               { return PrimitivesSupport.isType(card, typeName); }

    public static int ownBenchCount(AttackContext ctx) {
        return PrimitivesSupport.attackingPlayer(ctx).getBench().size();
    }
    public static int totalActiveEnergyCount(AttackContext ctx) {
        return ctx.getAttacker().getAttachedEnergies().size() + ctx.getDefender().getAttachedEnergies().size();
    }
    public static int countTypedEnergies(AttackContext ctx, String typeName) {
        return (int) ctx.getAttacker().getAttachedEnergies().stream()
                .filter(c -> PrimitivesSupport.isType(c, typeName)).count();
    }
}
