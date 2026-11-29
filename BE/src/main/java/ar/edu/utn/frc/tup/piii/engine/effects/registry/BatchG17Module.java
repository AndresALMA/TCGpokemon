package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Group 17: Batch 07 — Draw, Conditionals, Switch, Heal, Lock. */
class BatchG17Module implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // ── REUSE_AS_IS — existing primitives only ────────────────────────────

        // xy1-7 Ledian: Tackle → 10 damage to 1 Benched (bench-only, no active damage)
        r.registerAttack("xy1-7", "Tackle", both(
                ctx -> Primitives.overrideBaseDamage(ctx, 0),
                ctx -> Primitives.damageSingleBenchTarget(ctx, 10)));

        // xy1-8 Volbeat: Luring Glow → force opponent bench switch (bench-only)
        r.registerAttack("xy1-8", "Luring Glow", both(
                ctx -> Primitives.overrideBaseDamage(ctx, 0),
                Primitives::forceOpponentBenchSwitch));

        // xy1-10 Pansage: Vine Whip / Leech Seed (heal 10 from self)
        r.registerAttack("xy1-10", "Vine Whip", rider(ctx -> Primitives.healSelf(ctx, 10)));

        // xy1-22 Pansear: Live Coal (discard 1 Energy — mandatory cost before damage)
        r.registerAttack("xy1-22", "Live Coal", cost(Primitives::discardOneEnergy));

        // xy1-37 Panpour: Wave Splash (+20 if heads)
        r.registerAttack("xy1-37", "Wave Splash",
                modifier(ctx -> Primitives.ifHeads(ctx, () -> ctx.addBonusDamage(20))));

        // xy1-54 Phantump: Astonish (discard random from opponent's hand)
        r.registerAttack("xy1-54", "Astonish", rider(Primitives::discardRandomOpponentHand));

        // xy1-55 Trevenant: Tree Slam (20 to 2 Benched)
        r.registerAttack("xy1-55", "Tree Slam", rider(ctx -> Primitives.damageTwoBenchTargets(ctx, 20)));

        // xy1-59 Dugtrio: Rock Tumble (ignore Resistance)
        r.registerAttack("xy1-59", "Rock Tumble", modifier(ctx -> Primitives.ignoreResistance(ctx)));

        // xy1-66 Gurdurr: Hammer Arm (mill 1 card from top of opponent's deck)
        r.registerAttack("xy1-66", "Hammer Arm", rider(ctx -> Primitives.millNCards(ctx, 1)));

        // xy1-75 Inkay: Tackle (ignore Resistance)
        r.registerAttack("xy1-75", "Tackle", modifier(ctx -> Primitives.ignoreResistance(ctx)));

        // xy1-90 Wigglytuff: Balloon Barrage (20× total energies both Active) + Double-Edge (recoil 10)
        r.registerAttack("xy1-90", "Balloon Barrage", modifier(ctx ->
                Primitives.overrideBaseDamage(ctx, 20 * Primitives.totalActiveEnergyCount(ctx))));
        r.registerAttack("xy1-90", "Double-Edge", rider(ctx -> Primitives.damageSelf(ctx, 10)));

        // xy1-106 Bidoof: Hyper Fang (if tails does nothing)
        r.registerAttack("xy1-106", "Hyper Fang", modifier(ctx ->
                Primitives.ifTails(ctx, () -> Primitives.overrideBaseDamage(ctx, 0))));

        // bw10-19 Octillery: Sharpshooting (30 to 1 Benched) + Bubble Beam (if heads Paralyzed)
        r.registerAttack("bw10-19", "Sharpshooting", both(
                ctx -> Primitives.overrideBaseDamage(ctx, 0),
                ctx -> Primitives.damageSingleBenchTarget(ctx, 30)));
        r.registerAttack("bw10-19", "Bubble Beam",
                rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.paralyze(ctx))));

        // bw10-26 Abomasnow: Razor Leaf (both Active become Confused)
        r.registerAttack("bw10-26", "Razor Leaf", rider(ctx -> {
            Primitives.confuse(ctx);
            Primitives.confuseSelf(ctx);
        }));

        // bw10-29 Ducklett: Splatter (20 to 1 Benched)
        r.registerAttack("bw10-29", "Splatter", both(
                ctx -> Primitives.overrideBaseDamage(ctx, 0),
                ctx -> Primitives.damageSingleBenchTarget(ctx, 20)));

        // bw10-34 Drifloon: Creepy Wind (if heads Confused) + Wind Blast (40 to 1 Benched)
        r.registerAttack("bw10-34", "Creepy Wind",
                rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.confuse(ctx))));
        r.registerAttack("bw10-34", "Wind Blast", both(
                ctx -> Primitives.overrideBaseDamage(ctx, 0),
                ctx -> Primitives.damageSingleBenchTarget(ctx, 40)));

        // bw10-59 Aggron: Knock Back (force switch) + Aura of the Land (20 to each Benched both sides)
        r.registerAttack("bw10-59", "Knock Back", rider(Primitives::forceOpponentBenchSwitch));
        r.registerAttack("bw10-59", "Aura of the Land",
                rider(ctx -> Primitives.damageEachBothSidesBenched(ctx, 20)));

        // bw10-76 Ursaring: Adrenalash (+50 on next turn self)
        r.registerAttack("bw10-76", "Adrenalash",
                rider(ctx -> Primitives.selfAttackBoostNextTurn(ctx, 50)));

        // bw10-93 G Scope: 100 to 1 Benched (bench-only)
        r.registerAttack("bw10-93", "G Scope", both(
                ctx -> Primitives.overrideBaseDamage(ctx, 0),
                ctx -> Primitives.damageSingleBenchTarget(ctx, 100)));

        // ── NEW_TEST_REQUIRED — uses new Batch 07 primitives ─────────────────

        // xy1-3 Weedle: Leaf Munch (+20 if defending is Grass)
        r.registerAttack("xy1-3", "Leaf Munch",
                modifier(ctx -> Primitives.bonusDamageIfDefendingIsType(ctx, EnergyType.BASIC_GRASS, 20)));

        // xy1-27 Fletchinder: Flame Charge (search Fire Energy from deck, attach to self)
        r.registerAttack("xy1-27", "Flame Charge",
                rider(ctx -> Primitives.searchDeckForTypedEnergyAndAttachToSelf(ctx, EnergyType.BASIC_FIRE)));

        // xy1-39 Froakie: Bounce (if heads self-switch)
        r.registerAttack("xy1-39", "Bounce",
                rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.selfSwitchWithBench(ctx))));

        // xy1-45 Electrode: Eerie Impulse (if heads discard any energy from defending Pokémon)
        r.registerAttack("xy1-45", "Eerie Impulse",
                rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.discardAnyEnergyFromDefender(ctx))));

        // xy1-63 Lunatone: Double Draw (draw 2) + Moonblast (defender's attacks -20 next turn)
        r.registerAttack("xy1-63", "Double Draw", rider(ctx -> Primitives.drawCards(ctx, 2)));
        r.registerAttack("xy1-63", "Moonblast",
                rider(ctx -> Primitives.reduceDefenderDamageNextTurn(ctx, 20)));

        // xy1-68 Sableye: Filch (draw 1) + Rip Claw (if heads discard any energy from defender)
        r.registerAttack("xy1-68", "Filch", rider(ctx -> Primitives.drawCards(ctx, 1)));
        r.registerAttack("xy1-68", "Rip Claw",
                rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.discardAnyEnergyFromDefender(ctx))));

        // xy1-71 Krookodile: Bother (if heads lock opponent Supporter next turn) + Knock Back (force switch)
        r.registerAttack("xy1-71", "Bother",
                rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.lockOpponentSupporterNextTurn(ctx))));
        r.registerAttack("xy1-71", "Knock Back", rider(Primitives::forceOpponentBenchSwitch));

        // xy1-87 Jigglypuff: Rollout (discard Darkness Energy from opponent's Active)
        r.registerAttack("xy1-87", "Rollout",
                rider(ctx -> Primitives.discardTypedEnergyFromDefender(ctx, EnergyType.BASIC_DARKNESS)));

        // xy1-89 Wigglytuff: Gather Energy (search basic Energy from deck, attach to 1 of your Pokémon)
        r.registerAttack("xy1-89", "Gather Energy",
                rider(ctx -> Primitives.searchDeckForBasicEnergyAndAttachToAny(ctx)));

        // xy1-91 Mr. Mime: Massage (heal 60 from 1 Benched/Active)
        r.registerAttack("xy1-91", "Massage", rider(ctx -> Primitives.healOneOfYourPokemon(ctx, 60)));

        // xy1-92 Spritzee: Sweet Scent (heal 20 from 1 of your Pokémon)
        r.registerAttack("xy1-92", "Sweet Scent", rider(ctx -> Primitives.healOneOfYourPokemon(ctx, 20)));

        // xy1-110 Stoutland: Bite Off (+60 if defender is EX) + Wild Barking (20 to 1 Benched)
        r.registerAttack("xy1-110", "Bite Off",
                modifier(ctx -> Primitives.bonusDamageIfDefendingIsEX(ctx, 60)));
        r.registerAttack("xy1-110", "Wild Barking", both(
                ctx -> Primitives.overrideBaseDamage(ctx, 0),
                ctx -> Primitives.damageSingleBenchTarget(ctx, 20)));

        // xy1-113 Fletchling: Me First (draw 1)
        r.registerAttack("xy1-113", "Me First", rider(ctx -> Primitives.drawCards(ctx, 1)));

        // bw10-1 Surskit: Sweet Scent (heal 20 from 1 of your Pokémon)
        r.registerAttack("bw10-1", "Sweet Scent", rider(ctx -> Primitives.healOneOfYourPokemon(ctx, 20)));

        // bw10-5 Tropius: Return (draw until hand has 6) + Energy Press (+20 per Energy on defending)
        r.registerAttack("bw10-5", "Return", rider(ctx -> Primitives.drawUntilHandSizeN(ctx, 6)));
        r.registerAttack("bw10-5", "Energy Press",
                modifier(ctx -> Primitives.bonusDamagePerEnergyOnDefending(ctx, 20)));

        // bw10-10 Genesect: Call for Family (2 Grass Basics from deck to Bench) + Jet Impact (+20 if heads)
        r.registerAttack("bw10-10", "Call for Family",
                rider(ctx -> Primitives.searchDeckForNBasicToBench(ctx, EnergyType.BASIC_GRASS, 2)));
        r.registerAttack("bw10-10", "Jet Impact",
                modifier(ctx -> Primitives.ifHeads(ctx, () -> ctx.addBonusDamage(20))));

        // bw10-17 Lapras: Cleanse Away (heal 30 from each Benched)
        r.registerAttack("bw10-17", "Cleanse Away", rider(ctx -> Primitives.healAllBenched(ctx, 30)));

        // bw10-40 Musharna: Precognitive Dream (draw 3, self Asleep) + Psybeam (Confused)
        r.registerAttack("bw10-40", "Precognitive Dream", rider(ctx -> {
            Primitives.drawCards(ctx, 3);
            Primitives.sleepSelf(ctx);
        }));
        r.registerAttack("bw10-40", "Psybeam", rider(Primitives::confuse));

        // bw10-44 Reuniclus: Barrier Attack (defender -20 damage next turn) + Telekinesis (self-switch)
        r.registerAttack("bw10-44", "Barrier Attack",
                rider(ctx -> Primitives.reduceDefenderDamageNextTurn(ctx, 20)));
        r.registerAttack("bw10-44", "Telekinesis", rider(ctx -> Primitives.selfSwitchWithBench(ctx)));

        // bw10-50 Machamp: Reinforced Lariat (+40 if has Tool)
        r.registerAttack("bw10-50", "Reinforced Lariat",
                modifier(ctx -> Primitives.bonusDamageIfHasTool(ctx, 40)));

        // bw10-52 Sawk: Kick of Righteousness (+40 if defending is Team Plasma)
        r.registerAttack("bw10-52", "Kick of Righteousness",
                modifier(ctx -> Primitives.bonusDamageIfDefendingIsTeamPlasma(ctx, 40)));

        // bw10-56 Houndoom: Dark Clamp (can't retreat) + Blazing Claws (+60 if defending is Team Plasma)
        r.registerAttack("bw10-56", "Dark Clamp", rider(Primitives::cantRetreatOnDefender));
        r.registerAttack("bw10-56", "Blazing Claws",
                modifier(ctx -> Primitives.bonusDamageIfDefendingIsTeamPlasma(ctx, 60)));

        // bw10-71 Kangaskhan: Call for Family (2 Basics any type from deck to Bench)
        //   + Comet Punch (flip 4, 20× heads)
        r.registerAttack("bw10-71", "Call for Family",
                rider(ctx -> Primitives.searchDeckForNBasicToBench(ctx, null, 2)));
        r.registerAttack("bw10-71", "Comet Punch", modifier(ctx ->
                Primitives.overrideBaseDamage(ctx, 20 * Primitives.flipNHeads(ctx, 4))));

        // bw10-77 Chatot: Misinformation (discard all Tools from opponent) + Tone-Deaf (Confused)
        r.registerAttack("bw10-77", "Misinformation", rider(Primitives::discardAllToolsFromOpponent));
        r.registerAttack("bw10-77", "Tone-Deaf", rider(Primitives::confuse));

        // bw10-103 Virizion: Double Draw (draw 2) + Leaf Wallop (self +40 next turn)
        r.registerAttack("bw10-103", "Double Draw", rider(ctx -> Primitives.drawCards(ctx, 2)));
        r.registerAttack("bw10-103", "Leaf Wallop",
                rider(ctx -> Primitives.selfAttackBoostNextTurn(ctx, 40)));
    }
}
