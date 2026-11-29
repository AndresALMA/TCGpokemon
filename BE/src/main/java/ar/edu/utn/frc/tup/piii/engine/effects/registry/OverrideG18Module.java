package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Group 18: Batch 11 — xy1 BLOCKED/IN_REVIEW resolution. LOAD-BEARING: overrides G1 registrations. */
class OverrideG18Module implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // xy1-4 Kakuna: Harden — prevent all incoming damage next turn (unconditional)
        r.registerAttack("xy1-4", "Harden",
                rider(ctx -> Primitives.preventAllDamageOnSelfNextTurn(ctx)));

        // xy1-5 Beedrill: Flash Needle — flip 3 coins, 40× heads; if ALL 3 heads → Burn + Confuse.
        // Replaces the G1 modifier-only registration with a both() that threads the flip count.
        r.registerAttack("xy1-5", "Flash Needle", both(
                ctx -> {
                    int heads = Primitives.flipNHeads(ctx, 3);
                    Primitives.overrideBaseDamage(ctx, 40 * heads);
                    ctx.setLastCoinResult(heads == 3);
                },
                ctx -> {
                    if (Boolean.TRUE.equals(ctx.getLastCoinResult())) {
                        Primitives.burn(ctx);
                        Primitives.confuse(ctx);
                    }
                }
        ));

        // xy1-18 Skiddo: Lead — flip coin; if heads, search deck for 1 Supporter → hand
        r.registerAttack("xy1-18", "Lead",
                rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.searchDeckForSupporterToHand(ctx))));

        // xy1-21 Magcargo: Magma Mantle — discard top deck card; if Fire Energy, attach to self
        r.registerAttack("xy1-21", "Magma Mantle",
                rider(ctx -> Primitives.discardTopOrAttachIfTypedEnergy(ctx, EnergyType.BASIC_FIRE)));

        // xy1-28 Talonflame: Devastating Wind — opponent shuffles hand into deck, draws 4
        r.registerAttack("xy1-28", "Devastating Wind",
                rider(ctx -> Primitives.forceOpponentShuffleHandAndDraw(ctx, 4)));

        // xy1-34 Starmie: Core Splash — +20 if attacker has any Psychic Energy attached
        r.registerAttack("xy1-34", "Core Splash", modifier(ctx -> {
            if (Primitives.countTypedEnergies(ctx, "Psychic") > 0) {
                ctx.addBonusDamage(20);
            }
        }));

        // xy1-60 Rhyhorn: Dig Out — discard top deck card; if Fighting Energy, attach to self
        r.registerAttack("xy1-60", "Dig Out",
                rider(ctx -> Primitives.discardTopOrAttachIfTypedEnergy(ctx, EnergyType.BASIC_FIGHTING)));

        // xy1-61 Rhydon: Mad Mountain — flip 2 coins; if both heads, mill 5 from opponent's deck
        r.registerAttack("xy1-61", "Mad Mountain", rider(ctx -> {
            if (Primitives.flipNHeads(ctx, 2) == 2) {
                Primitives.millNCards(ctx, 5);
            }
        }));

        // xy1-64 Solrock: Cosmic Spin — 10+, +30 if Lunatone is on own bench
        r.registerAttack("xy1-64", "Cosmic Spin",
                modifier(ctx -> Primitives.bonusDamageIfNamedPokemonOnBench(ctx, "Lunatone", 30)));

        // xy1-72 Zorua: Nasty Plot — search deck for 1 card of any kind → hand, shuffle
        r.registerAttack("xy1-72", "Nasty Plot",
                rider(ctx -> Primitives.searchDeckForNAnyCardsToHand(ctx, 1)));

        // xy1-77 Malamar: Mental Panic — Confuse the defending Pokémon
        r.registerAttack("xy1-77", "Mental Panic",
                rider(Primitives::confuse));

        // xy1-77 Malamar: Puncture — damage is not affected by Resistance
        r.registerAttack("xy1-77", "Puncture",
                modifier(Primitives::ignoreResistance));

        // xy1-78 Yveltal: Oblivion Wing — attach Darkness Energy from discard to one Benched Pokémon
        r.registerAttack("xy1-78", "Oblivion Wing",
                rider(ctx -> Primitives.attachTypedEnergyFromDiscardToBenched(ctx, EnergyType.BASIC_DARKNESS)));

        // xy1-96 Xerneas: Geomancy — search deck for Fairy Energy, attach to 2 chosen bench targets
        r.registerAttack("xy1-96", "Geomancy", rider(ctx -> {
            Integer idx1 = ctx.getAttackTargetBenchIndex();
            Integer idx2 = ctx.getAttackSecondTargetBenchIndex();
            if (idx1 != null) {
                Primitives.searchDeckForTypedEnergyAndAttachToBenched(ctx, EnergyType.BASIC_FAIRY, idx1);
            }
            if (idx2 != null) {
                Primitives.searchDeckForTypedEnergyAndAttachToBenched(ctx, EnergyType.BASIC_FAIRY, idx2);
            }
        }));

        // xy1-111 Bunnelby: Dig — flip coin; if heads, prevent all incoming damage next turn
        r.registerAttack("xy1-111", "Dig",
                rider(Primitives::preventAllDamageOnSelfNextTurnOnHeads));

        // xy1-112 Diggersby: Pickup — put 2 Item cards from discard into hand
        r.registerAttack("xy1-112", "Pickup",
                rider(ctx -> Primitives.retrieveNItemCardsFromDiscard(ctx, 2)));

        // xy1-112 Diggersby: Dig — flip coin; if heads, prevent all incoming damage next turn
        r.registerAttack("xy1-112", "Dig",
                rider(Primitives::preventAllDamageOnSelfNextTurnOnHeads));
    }
}
