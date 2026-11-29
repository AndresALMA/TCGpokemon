package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Group Q20: Batch 08 — sv3pt5 cards 1–70. */
class BatchQ20Module implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // REUSE_AS_IS cards that use already-existing primitives — registrations only

        r.registerAttack("sv3pt5-1", "Leech Seed", rider(ctx -> Primitives.healSelf(ctx, 20)));
        r.registerAttack("sv3pt5-2", "Leech Seed", rider(ctx -> Primitives.healSelf(ctx, 20)));
        r.registerAttack("sv3pt5-5", "Fire Blast", cost(ctx -> Primitives.discardOneEnergy(ctx)));
        r.registerAttack("sv3pt5-10", "Leaf Munch",
                modifier(ctx -> Primitives.bonusDamageIfDefendingIsType(ctx, EnergyType.BASIC_GRASS, 30)));
        r.registerAttack("sv3pt5-16", "Call for Family",
                rider(ctx -> Primitives.searchDeckForNBasicToBench(ctx, null, 2)));
        r.registerAttack("sv3pt5-23", "Acid Spray",
                rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.discardAnyEnergyFromDefender(ctx))));
        r.registerAttack("sv3pt5-25", "Charge",
                rider(ctx -> Primitives.searchDeckForTypedEnergyAndAttachToSelf(ctx, EnergyType.BASIC_LIGHTNING)));
        r.registerAttack("sv3pt5-29", "Poison Horn", rider(Primitives::poison));
        r.registerAttack("sv3pt5-37", "Super Singe",
                rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.burn(ctx))));
        r.registerAttack("sv3pt5-42", "Skill Dive",
                modifier(ctx -> Primitives.overrideBaseDamage(ctx, 40)));
        r.registerAttack("sv3pt5-46", "Spore Ball", rider(Primitives::sleep));
        r.registerAttack("sv3pt5-52", "Come Here Right Meow",
                rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.forceOpponentBenchSwitch(ctx))));
        r.registerAttack("sv3pt5-58", "Vaporize",
                rider(ctx -> Primitives.discardTypedEnergyFromDefender(ctx, EnergyType.BASIC_WATER)));
        r.registerAttack("sv3pt5-60", "Bubble",
                rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.paralyze(ctx))));
        r.registerAttack("sv3pt5-61", "Frog Hop",
                modifier(ctx -> Primitives.ifHeads(ctx, () -> ctx.addBonusDamage(60))));
        r.registerAttack("sv3pt5-62", "Bubble Beam",
                rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.paralyze(ctx))));
        r.registerAttack("sv3pt5-62", "Heroic Punch",
                modifier(ctx -> Primitives.ifHeads(ctx, () -> ctx.addBonusDamage(150))));
        r.registerAttack("sv3pt5-64", "Teleportation Attack", rider(Primitives::selfSwitchWithBench));
        r.registerAttack("sv3pt5-66", "Mountain Mashing", rider(ctx -> Primitives.millNCards(ctx, 1)));
        r.registerAttack("sv3pt5-67", "Mountain Ramming", rider(ctx -> Primitives.millNCards(ctx, 1)));
        r.registerAttack("sv3pt5-69", "Bind Down", rider(Primitives::cantRetreatOnDefender));

        // NEW_TEST_REQUIRED cards — use one or more Q-series primitives

        r.registerAttack("sv3pt5-6", "Brave Wing",
                modifier(ctx -> Primitives.bonusDamageIfSelfHasDamageCounters(ctx, 100)));
        r.registerAttack("sv3pt5-6", "Explosive Vortex",
                cost(ctx -> Primitives.discardNEnergies(ctx, 3)));
        r.registerAttack("sv3pt5-7", "Withdraw",
                rider(Primitives::preventAllDamageOnSelfNextTurnOnHeads));
        r.registerAttack("sv3pt5-8", "Free Diving",
                rider(ctx -> Primitives.retrieveNTypedEnergyFromDiscardToHand(ctx, EnergyType.BASIC_WATER, 3)));
        r.registerAttack("sv3pt5-11", "Defensive Posture",
                rider(Primitives::preventAllDamageOnSelfNextTurnOnHeads));
        r.registerAttack("sv3pt5-15", "Nadir Needle",
                new AttackEffect() {
                    @Override
                    public void modifyDamage(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                        Primitives.bonusDamageAndMultiStatusIfHandEmpty(ctx, 120,
                                Primitives::paralyze, Primitives::poison);
                    }
                });
        r.registerAttack("sv3pt5-18", "Fly", new AttackEffect() {
            @Override
            public void modifyDamage(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                boolean heads = ctx.getCoinFlipper().flip(ctx.getState());
                ctx.setLastCoinResult(heads);
                if (!heads) {
                    Primitives.overrideBaseDamage(ctx, 0);
                }
            }
            @Override
            public void applyAfterDamage(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                Primitives.preventAllDamageOnSelfIfLastCoinWasHeads(ctx);
            }
        });
        r.registerAttack("sv3pt5-19", "Gnaw the Wound",
                modifier(ctx -> Primitives.bonusDamagePerDamageCounterOnDefender(ctx, 10)));
        r.registerAttack("sv3pt5-20", "Second Bite",
                modifier(ctx -> Primitives.bonusDamagePerDamageCounterOnDefender(ctx, 30)));
        r.registerAttack("sv3pt5-22", "Beak Catch",
                rider(ctx -> Primitives.searchDeckForNAnyCardsToHand(ctx, 3)));
        r.registerAttack("sv3pt5-24", "Bind Down", rider(Primitives::cantRetreatOnDefender));
        r.registerAttack("sv3pt5-24", "Menacing Fangs",
                rider(ctx -> Primitives.discardNRandomFromOpponentHand(ctx, 2)));
        r.registerAttack("sv3pt5-28", "Rumble", rider(Primitives::cantRetreatOnDefender));
        r.registerAttack("sv3pt5-28", "Spike Rend",
                modifier(ctx -> Primitives.bonusDamageIfDefenderHasDamageCounters(ctx, 100)));
        r.registerAttack("sv3pt5-30", "Fetch Family",
                rider(ctx -> Primitives.searchDeckForNPokemonToHand(ctx, 3)));
        r.registerAttack("sv3pt5-31", "Queen Press",
                rider(Primitives::preventDamageFromBasicNextTurn));
        r.registerAttack("sv3pt5-35", "Moon-Viewing Invitation",
                rider(ctx -> Primitives.searchDeckForNamedPokemonToBench(ctx, "Clefairy", 3)));
        r.registerAttack("sv3pt5-36", "Follow Me", rider(Primitives::forceOpponentBenchSwitch));
        r.registerAttack("sv3pt5-36", "More Moon",
                rider(ctx -> Primitives.bonusPrizeIfKO(ctx, 1)));
        r.registerAttack("sv3pt5-38", "Heat Wave", rider(Primitives::burn));
        r.registerAttack("sv3pt5-38", "Mirrored Flames",
                modifier(ctx -> Primitives.bonusDamageIfSameHandCount(ctx, 140)));
        r.registerAttack("sv3pt5-39", "Lead",
                rider(Primitives::searchDeckForSupporterToHand));
        r.registerAttack("sv3pt5-39", "Stompy Stomp",
                modifier(ctx -> Primitives.overrideBaseDamage(ctx, 20 * Primitives.flipNHeads(ctx, 2))));
        r.registerAttack("sv3pt5-49", "Perplexing Powder",
                rider(ctx -> { Primitives.confuse(ctx); Primitives.lockOpponentItemNextTurn(ctx); }));
        r.registerAttack("sv3pt5-54", "Overthink",
                rider(Primitives::lockOpponentCoinFlipsToTails));
        r.registerAttack("sv3pt5-55", "Aquatic Rescue",
                rider(ctx -> Primitives.retrieveNPokemonFromDiscard(ctx, 4)));
        r.registerAttack("sv3pt5-56", "Thrash",
                new AttackEffect() {
                    @Override
                    public void modifyDamage(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                        Primitives.singleFlipHeadsBonusTailsSelfDamage(ctx, 20, 20);
                    }
                });
        r.registerAttack("sv3pt5-57", "Rant and Rave", rider(Primitives::confuseSelf));
        r.registerAttack("sv3pt5-57", "Raging Smash",
                new AttackEffect() {
                    @Override
                    public void modifyDamage(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                        Primitives.requiresSelfConfusedOrDoNothing(ctx);
                    }
                });
        r.registerAttack("sv3pt5-59", "Torrid Torrent",
                rider(ctx -> Primitives.attachNTypedEnergyFromDiscardToSelf(ctx, EnergyType.BASIC_FIRE, 2)));
        r.registerAttack("sv3pt5-59", "Dynamite Fang",
                cost(ctx -> Primitives.discardNTypedEnergiesFromSelf(ctx, EnergyType.BASIC_FIRE, 2)));
    }
}
