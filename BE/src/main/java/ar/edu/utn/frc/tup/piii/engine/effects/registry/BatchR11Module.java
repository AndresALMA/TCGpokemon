package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Group R11: Batch 09 — sv3pt5 cards 71–140. */
class BatchR11Module implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // ── REUSE_AS_IS cards (sv3pt5 71–140) ────────────────────────────────

        r.registerAttack("sv3pt5-75", "Rock Throw",
                modifier(ctx -> Primitives.overrideBaseDamage(ctx, Primitives.flipUntilTails(ctx) * 40)));
        r.registerAttack("sv3pt5-76", "Rising Lariat", rider(ctx -> Primitives.selfAttackBoostNextTurn(ctx, 120)));
        r.registerAttack("sv3pt5-76", "Rock Wrecker", modifier(ctx -> Primitives.ignoreResistance(ctx)));
        r.registerAttack("sv3pt5-77", "Flaming Dash", rider(ctx -> Primitives.drawCards(ctx, 1)));
        r.registerAttack("sv3pt5-78", "Agility",
                rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.selfSwitchWithBench(ctx))));
        r.registerAttack("sv3pt5-78", "Blaze", rider(Primitives::burn));
        r.registerAttack("sv3pt5-79", "Amnesia", rider(ctx -> Primitives.healSelfAndClearStatus(ctx, 30)));
        r.registerAttack("sv3pt5-81", "Thunder Wave", rider(ctx -> Primitives.damageSelf(ctx, 60)));
        r.registerAttack("sv3pt5-83", "Gluttony", rider(ctx -> Primitives.drawCards(ctx, 2)));
        r.registerAttack("sv3pt5-84", "Quick Attack", rider(ctx -> Primitives.damageSelf(ctx, 10)));
        r.registerAttack("sv3pt5-98", "Clamp",
                rider(ctx -> Primitives.ifHeads(ctx, () -> {
                    Primitives.searchDeckForTypedEnergyAndAttachToSelf(ctx, EnergyType.BASIC_WATER);
                    Primitives.searchDeckForTypedEnergyAndAttachToSelf(ctx, EnergyType.BASIC_WATER);
                })));
        r.registerAttack("sv3pt5-99", "Vise Grip", rider(ctx -> Primitives.millNCards(ctx, 1)));
        r.registerAttack("sv3pt5-100", "Tackle",
                modifier(ctx -> Primitives.ifHeads(ctx, () -> ctx.addBonusDamage(20))));
        r.registerAttack("sv3pt5-102", "Egg Barrage",
                modifier(ctx -> Primitives.overrideBaseDamage(ctx, Primitives.flipUntilTails(ctx) * 30)));
        r.registerAttack("sv3pt5-103", "Stomp",
                modifier(ctx -> Primitives.ifHeads(ctx, () -> ctx.addBonusDamage(30))));
        r.registerAttack("sv3pt5-103", "Big Eggsplosion",
                modifier(ctx -> Primitives.bonusDamagePerEnergyOnDefending(ctx, 30)));
        r.registerAttack("sv3pt5-105", "Bonemerang",
                rider(ctx -> { Primitives.damageSingleBenchTarget(ctx, 30); Primitives.cantAttackOnSelf(ctx); }));
        r.registerAttack("sv3pt5-106", "Stretch Kick",
                rider(ctx -> { Primitives.damageEachOpponentPokemon(ctx, 10); Primitives.selfSwitchWithBench(ctx); }));
        r.registerAttack("sv3pt5-108", "Tongue Slap", rider(Primitives::cantAttackOnDefender));
        r.registerAttack("sv3pt5-109", "Smog", rider(Primitives::confuse));
        r.registerAttack("sv3pt5-115", "Collect", rider(ctx -> Primitives.drawCards(ctx, 3)));
        r.registerAttack("sv3pt5-115", "Tail Smack",
                modifier(ctx -> Primitives.overrideBaseDamage(ctx, Primitives.flipNHeads(ctx, 4) * 100)));
        r.registerAttack("sv3pt5-118", "Razor Fin",
                modifier(ctx -> Primitives.overrideBaseDamage(ctx, Primitives.flipNHeads(ctx, 3) * 10)));
        r.registerAttack("sv3pt5-119", "Horn Drill",
                rider(Primitives::preventAllDamageOnSelfNextTurnOnHeads));
        r.registerAttack("sv3pt5-119", "Aqua Tail",
                modifier(ctx -> Primitives.damagePerExcessEnergyOfType(ctx, EnergyType.BASIC_WATER, 0, 30)));
        r.registerAttack("sv3pt5-129", "Flail",
                rider(ctx -> Primitives.drawCards(ctx, Primitives.flipUntilTails(ctx))));
        r.registerAttack("sv3pt5-131", "Ferry",
                rider(ctx -> Primitives.searchDeckForNPokemonToHand(ctx, 2)));
        r.registerAttack("sv3pt5-134", "Aqua Ring", rider(ctx -> Primitives.healSelf(ctx, 30)));
        r.registerAttack("sv3pt5-134", "Hydro Pump",
                modifier(ctx -> Primitives.bonusDamageIfDefendingIsEX(ctx, 90)));
        r.registerAttack("sv3pt5-135", "Pin Missile",
                rider(ctx -> Primitives.damageSingleBenchTarget(ctx, 30)));
        r.registerAttack("sv3pt5-135", "Lightning Slash",
                modifier(ctx -> Primitives.bonusDamageIfDefendingIsEX(ctx, 90)));
        r.registerAttack("sv3pt5-136", "Flare",
                rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.discardAnyEnergyFromDefender(ctx))));
        r.registerAttack("sv3pt5-136", "Flame Slash",
                modifier(ctx -> Primitives.bonusDamageIfDefendingIsEX(ctx, 90)));
        r.registerAttack("sv3pt5-140", "Bone Club",
                modifier(ctx -> Primitives.overrideBaseDamage(ctx, Primitives.flipNHeads(ctx, 2) * 70)));

        // ── NEW_TEST_REQUIRED cards ────────────────────────────────────────────

        r.registerAttack("sv3pt5-73", "Tentacle Jam",
                modifier(ctx -> Primitives.flipUntilTailsOrConfuseIfFirstTails(ctx, 90)));
        r.registerAttack("sv3pt5-74", "Stiffen",
                rider(ctx -> Primitives.reduceIncomingDamageOnSelfNextTurn(ctx, 30)));
        r.registerAttack("sv3pt5-82", "Junk Magnet",
                rider(ctx -> Primitives.retrieveNItemCardsFromDiscard(ctx, 2)));
        r.registerAttack("sv3pt5-90", "Shell Press",
                rider(ctx -> Primitives.reduceIncomingDamageOnSelfNextTurn(ctx, 30)));
        r.registerAttack("sv3pt5-91", "Protect Charge",
                rider(ctx -> Primitives.reduceIncomingDamageOnSelfNextTurn(ctx, 80)));
        r.registerAttack("sv3pt5-112", "Charismatic Drill",
                modifier(ctx -> Primitives.bonusDamageIfSupporterPlayedThisTurn(ctx, "Giovanni's Charisma", 140)));
        r.registerAttack("sv3pt5-114", "Tactful Tangling",
                modifier(ctx -> Primitives.bonusDamageIfSupporterPlayedThisTurn(ctx, "Erika's Invitation", 60)));
        r.registerAttack("sv3pt5-120", "Swift",
                modifier(ctx -> {
                    Primitives.ignoreWeakness(ctx);
                    Primitives.ignoreResistance(ctx);
                }));
        r.registerAttack("sv3pt5-123", "Helpful Slash",
                rider(ctx -> Primitives.attachTypedEnergyFromDiscardToBenched(ctx, EnergyType.BASIC_GRASS)));
        r.registerAttack("sv3pt5-124", "Heart-Stopping Kiss",
                rider(Primitives::knockOutDefenderIfAsleep));
        r.registerAttack("sv3pt5-125", "Electro Combo",
                modifier(ctx -> Primitives.bonusDamageIfNamedPokemonOnBench(ctx, "Magmar", 80)));
        r.registerAttack("sv3pt5-126", "Flare Combo",
                modifier(ctx -> Primitives.bonusDamageIfNamedPokemonOnBench(ctx, "Electabuzz", 80)));
        r.registerAttack("sv3pt5-127", "Reckless Throw",
                modifier(ctx -> Primitives.bonusDamageIfMorePrizesThanOpponent(ctx, 80)));
        r.registerAttack("sv3pt5-128", "Rage",
                modifier(ctx -> Primitives.bonusDamagePerDamageCounterOnSelf(ctx, 10)));
        r.registerAttack("sv3pt5-138", "Tentacular Return",
                rider(Primitives::returnEnergyFromDefenderToOpponentHand));
    }
}
