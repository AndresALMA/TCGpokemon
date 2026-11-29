package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.TrainerPrimitives;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Group S6: Batch 10 — sv3pt5 141–207. */
class BatchS6Module implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // ── REUSE_AS_IS: Pokémon attacks ────────────────────────────────────────

        // sv3pt5-148 / sv3pt5-181 Dragonair: Beat plain; Aqua Slash — can't attack next turn
        r.registerAttack("sv3pt5-148", "Aqua Slash", rider(Primitives::cantAttackOnSelf));
        r.registerAttack("sv3pt5-181", "Aqua Slash", rider(Primitives::cantAttackOnSelf));

        // sv3pt5-166 Bulbasaur: Leech Seed — heal 20 from self
        r.registerAttack("sv3pt5-166", "Leech Seed", rider(ctx -> Primitives.healSelf(ctx, 20)));

        // sv3pt5-167 Ivysaur: Leech Seed — heal 20 from self
        r.registerAttack("sv3pt5-167", "Leech Seed", rider(ctx -> Primitives.healSelf(ctx, 20)));

        // sv3pt5-168 Charmander: Blazing Destruction discard Stadium; Steady Firebreathing plain
        // Also registers sv3pt5-4 which shares the same attack text (sv3pt5-4 remains BLOCKED in manifest, out of batch-10 scope)
        r.registerAttack("sv3pt5-4",   "Blazing Destruction", rider(Primitives::discardActiveStadium));
        r.registerAttack("sv3pt5-168", "Blazing Destruction", rider(Primitives::discardActiveStadium));

        // sv3pt5-169 Charmeleon: Combustion plain; Fire Blast discard 1 energy (mandatory cost — before damage)
        r.registerAttack("sv3pt5-169", "Fire Blast", cost(ctx -> Primitives.discardOneEnergy(ctx)));

        // sv3pt5-170 Squirtle: Withdraw — if heads prevent all damage next turn; Skull Bash plain
        r.registerAttack("sv3pt5-170", "Withdraw", rider(Primitives::preventAllDamageOnSelfNextTurnOnHeads));

        // sv3pt5-171 Wartortle: Free Diving — retrieve up to 3 Basic Water from discard to hand; Spinning Attack plain
        r.registerAttack("sv3pt5-171", "Free Diving",
                rider(ctx -> Primitives.retrieveNTypedEnergyFromDiscardToHand(ctx, EnergyType.BASIC_WATER, 3)));

        // sv3pt5-172 Caterpie: Leaf Munch — +30 if defending is Grass
        r.registerAttack("sv3pt5-172", "Leaf Munch",
                modifier(ctx -> Primitives.bonusDamageIfDefendingIsType(ctx, EnergyType.BASIC_GRASS, 30)));

        // sv3pt5-173 Pikachu: Charge — search deck for Basic Lightning, attach to self; Pika Punch plain
        r.registerAttack("sv3pt5-173", "Charge",
                rider(ctx -> Primitives.searchDeckForTypedEnergyAndAttachToSelf(ctx, EnergyType.BASIC_LIGHTNING)));

        // sv3pt5-175 Psyduck: Overthink — opponent coin flips are tails; Water Gun plain
        r.registerAttack("sv3pt5-175", "Overthink", rider(Primitives::lockOpponentCoinFlipsToTails));

        // sv3pt5-176 Poliwhirl: Wave Splash plain; Frog Hop — if heads +60
        r.registerAttack("sv3pt5-176", "Frog Hop",
                modifier(ctx -> Primitives.ifHeads(ctx, () -> ctx.addBonusDamage(60))));

        // sv3pt5-177 Machoke: Mountain Ramming — mill top 1 opponent card
        r.registerAttack("sv3pt5-177", "Mountain Ramming", rider(ctx -> Primitives.millNCards(ctx, 1)));

        // sv3pt5-178 Tangela: Tactful Tangling — R-5: +60 if Erika's Invitation played this turn
        r.registerAttack("sv3pt5-178", "Tactful Tangling",
                modifier(ctx -> Primitives.bonusDamageIfSupporterPlayedThisTurn(ctx, "Erika's Invitation", 60)));

        // sv3pt5-180 Omanyte: Tentacular Return — R-11: return first energy from defender to opp hand
        r.registerAttack("sv3pt5-180", "Tentacular Return",
                rider(Primitives::returnEnergyFromDefenderToOpponentHand));

        // sv3pt5-183 / sv3pt5-199 Charizard ex: Brave Wing +100 if self damaged; Explosive Vortex discard 3
        r.registerAttack("sv3pt5-183", "Brave Wing",
                modifier(ctx -> Primitives.bonusDamageIfSelfHasDamageCounters(ctx, 100)));
        r.registerAttack("sv3pt5-183", "Explosive Vortex", cost(ctx -> Primitives.discardNEnergies(ctx, 3)));
        r.registerAttack("sv3pt5-199", "Brave Wing",
                modifier(ctx -> Primitives.bonusDamageIfSelfHasDamageCounters(ctx, 100)));
        r.registerAttack("sv3pt5-199", "Explosive Vortex", cost(ctx -> Primitives.discardNEnergies(ctx, 3)));

        // sv3pt5-185 Arbok ex: Bind Down can't retreat; Menacing Fangs discard 2 from opp hand
        r.registerAttack("sv3pt5-185", "Bind Down", rider(Primitives::cantRetreatOnDefender));
        r.registerAttack("sv3pt5-185", "Menacing Fangs",
                rider(ctx -> Primitives.discardNRandomFromOpponentHand(ctx, 2)));

        // sv3pt5-186 Ninetales ex: Heat Wave burn; Mirrored Flames +140 if same hand count
        r.registerAttack("sv3pt5-186", "Heat Wave", rider(Primitives::burn));
        r.registerAttack("sv3pt5-186", "Mirrored Flames",
                modifier(ctx -> Primitives.bonusDamageIfSameHandCount(ctx, 140)));

        // sv3pt5-189 Golem ex: Dynamic Roll — self attack boost 120 next turn; Rock Blaster — ignore resistance
        r.registerAttack("sv3pt5-189", "Dynamic Roll", rider(ctx -> Primitives.selfAttackBoostNextTurn(ctx, 120)));
        r.registerAttack("sv3pt5-189", "Rock Blaster", modifier(ctx -> Primitives.ignoreResistance(ctx)));

        // sv3pt5-190 Kangaskhan ex: Triple Draw — draw 3; Incessant Punching — 100× heads (4 flips)
        r.registerAttack("sv3pt5-190", "Triple Draw", rider(ctx -> Primitives.drawCards(ctx, 3)));
        r.registerAttack("sv3pt5-190", "Incessant Punching",
                modifier(ctx -> Primitives.overrideBaseDamage(ctx, Primitives.flipNHeads(ctx, 4) * 100)));

        // sv3pt5-191 Jynx ex: Heart-Stopping Kiss — R-7: KO if asleep; Icy Wind — sleep
        r.registerAttack("sv3pt5-191", "Heart-Stopping Kiss", rider(Primitives::knockOutDefenderIfAsleep));
        r.registerAttack("sv3pt5-191", "Icy Wind", rider(Primitives::sleep));

        // ── REUSE_AS_IS: Trainer alt arts ───────────────────────────────────────

        // sv3pt5-194 / sv3pt5-206 Switch: same as xy1-147
        r.registerTrainer("sv3pt5-206", TrainerPrimitives::switchOwnActive);

        // ── NEW_TEST_REQUIRED: Trainer cards ────────────────────────────────────

        // sv3pt5-156 / sv3pt5-194 Bill's Transfer (Supporter): look at top 8, take Pokémon, shuffle rest
        r.registerTrainer("sv3pt5-156", ctx -> TrainerPrimitives.searchTopNForPokemonToHand(ctx, 8));
        r.registerTrainer("sv3pt5-194", ctx -> TrainerPrimitives.searchTopNForPokemonToHand(ctx, 8));

        // sv3pt5-158 / sv3pt5-195 Daisy's Help (Supporter): draw 2 (prize peek is info-only, no engine state change)
        r.registerTrainer("sv3pt5-158", ctx -> TrainerPrimitives.drawCards(ctx.currentPlayer(), 2));
        r.registerTrainer("sv3pt5-195", ctx -> TrainerPrimitives.drawCards(ctx.currentPlayer(), 2));

        // sv3pt5-159 Energy Sticker (Item): flip coin; heads → attach Basic Energy from discard to bench
        r.registerTrainer("sv3pt5-159", TrainerPrimitives::flipCoinAttachBasicEnergyFromDiscardToBenched);

        // sv3pt5-161 / sv3pt5-197 / sv3pt5-204 Giovanni's Charisma (Supporter): energy swap
        r.registerTrainer("sv3pt5-161", TrainerPrimitives::returnEnergyFromOpponentActiveThenAttachFromHandToOwn);
        r.registerTrainer("sv3pt5-197", TrainerPrimitives::returnEnergyFromOpponentActiveThenAttachFromHandToOwn);
        r.registerTrainer("sv3pt5-204", TrainerPrimitives::returnEnergyFromOpponentActiveThenAttachFromHandToOwn);

        // ── NEW_TEST_REQUIRED: Passive Tools ────────────────────────────────────

        // sv3pt5-164 Protective Goggles (Tool): attached Basic Pokémon has no Weakness
        r.registerPassive("sv3pt5-164", new PassiveEffect() {
            @Override
            public boolean suppressesHolderWeakness(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                return true;
            }
        });

        // sv3pt5-165 Rigid Band (Tool): Stage 1 attached Pokémon takes 30 less damage from opponent
        r.registerPassive("sv3pt5-165", new PassiveEffect() {
            @Override
            public int modifyIncomingDamage(int damage, ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                if (ctx.getDefender().getCard() instanceof PokemonCard pc
                        && pc.getStage() == ar.edu.utn.frc.tup.piii.engine.enums.CardStage.STAGE_1) {
                    return Math.max(0, damage - 30);
                }
                return damage;
            }
        });
    }
}
