package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Group 1: status, heal, self-discard, coin damage (A1–A5). */
class StatusHealCoinModule implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // --- A1: pure status (no coin) ---

        AttackEffect poisonDefender = rider(Primitives::poison);
        r.registerAttack("xy1-1",   "Poison Powder", poisonDefender);
        r.registerAttack("xy1-5",   "Poison Jab",    poisonDefender);
        r.registerAttack("xy1-48",  "Poison Jab",    poisonDefender);
        r.registerAttack("xy1-51",  "Poison Sting",  poisonDefender);
        r.registerAttack("xy1-141", "Poison Powder", poisonDefender);

        AttackEffect confuseDefender = rider(Primitives::confuse);
        r.registerAttack("xy1-8",   "Signal Beam",   confuseDefender);
        r.registerAttack("xy1-50",  "Psybeam",       confuseDefender);
        r.registerAttack("xy1-56",  "Confuse Ray",   confuseDefender);
        r.registerAttack("xy1-82",  "Metal Sound",   confuseDefender);

        r.registerAttack("xy1-23",  "Yawn",          rider(Primitives::sleep));

        // Crisis Vine: Paralyze + Poison
        r.registerAttack("xy1-2",   "Crisis Vine",   rider(ctx -> {
            Primitives.paralyze(ctx);
            Primitives.poison(ctx);
        }));

        // Confusion Wave: both Active become Confused
        r.registerAttack("xy1-74",  "Confusion Wave", rider(ctx -> {
            Primitives.confuse(ctx);
            Primitives.confuseSelf(ctx);
        }));

        // Poison Ring: Poison + can't-retreat lock (enforced in RuleValidator.canRetreat,
        // cleared at the end of the locked player's turn by TurnManager)
        r.registerAttack("xy1-53",  "Poison Ring",   rider(ctx -> {
            Primitives.poison(ctx);
            ctx.getDefender().setCantRetreat(true);
        }));

        // --- A1: status with coin flip ---

        AttackEffect ifHeadsParalyze = rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.paralyze(ctx)));
        r.registerAttack("xy1-16",  "Stun Spore", ifHeadsParalyze);
        r.registerAttack("xy1-40",  "Lick",       ifHeadsParalyze);
        r.registerAttack("xy1-42",  "Nuzzle",     ifHeadsParalyze);
        r.registerAttack("xy1-88",  "Body Slam",  ifHeadsParalyze);
        r.registerAttack("xy1-101", "Glare",      ifHeadsParalyze);
        r.registerAttack("xy1-105", "Fake Out",   ifHeadsParalyze);

        // Splash Bomb: if tails, 30 damage to self
        AttackEffect splashBomb = rider(ctx -> Primitives.ifTails(ctx, () -> Primitives.damageSelf(ctx, 30)));
        r.registerAttack("xy1-29",  "Splash Bomb", splashBomb);
        r.registerAttack("xy1-142", "Splash Bomb", splashBomb);

        // Dynamic Punch: flip coin; if heads → +40 AND Confuse (both in modifyDamage, before KO check)
        r.registerAttack("xy1-67", "Dynamic Punch", modifier(ctx ->
            Primitives.ifHeads(ctx, () -> {
                ctx.addBonusDamage(40);
                Primitives.confuse(ctx);
            })
        ));

        // Distortion Beam: flip; heads → Asleep, tails → Confused
        r.registerAttack("xy1-76", "Distortion Beam", rider(ctx -> {
            if (ctx.getCoinFlipper().flip(ctx.getState())) {
                Primitives.sleep(ctx);
            } else {
                Primitives.confuse(ctx);
            }
        }));

        // --- A2: coin-driven damage (modifyDamage) ---

        // "flip coin; if heads, +X more damage" pattern
        AttackEffect ifHeadsPlus20 = modifier(ctx -> Primitives.ifHeads(ctx, () -> ctx.addBonusDamage(20)));
        r.registerAttack("xy1-9",   "Quick Attack", ifHeadsPlus20);  // 20+, +20
        r.registerAttack("xy1-37",  "Water Splash", ifHeadsPlus20);  // 10+, +20
        r.registerAttack("xy1-65",  "Pummel",       ifHeadsPlus20);  // 20+, +20
        r.registerAttack("xy1-66",  "Pummel",       ifHeadsPlus20);  // 20+, +20
        r.registerAttack("xy1-109", "Jump On",      ifHeadsPlus20);  // 50+, +20

        r.registerAttack("xy1-42",  "Quick Attack", modifier(ctx -> Primitives.ifHeads(ctx, () -> ctx.addBonusDamage(10))));   // 20+, +10
        r.registerAttack("xy1-102", "Aerial Ace",   modifier(ctx -> Primitives.ifHeads(ctx, () -> ctx.addBonusDamage(30))));   // 10+, +30

        // "flip N coins, ×X per heads" pattern — override base damage
        r.registerAttack("xy1-12",  "Pin Missile",  modifier(ctx ->
                Primitives.overrideBaseDamage(ctx, 10 * Primitives.flipNHeads(ctx, 4))));  // 10×4
        r.registerAttack("xy1-32",  "Spike Cannon", modifier(ctx ->
                Primitives.overrideBaseDamage(ctx, 30 * Primitives.flipNHeads(ctx, 5))));  // 30×5
        r.registerAttack("xy1-84",  "Dual Blades",  modifier(ctx ->
                Primitives.overrideBaseDamage(ctx, 30 * Primitives.flipNHeads(ctx, 2))));  // 30×2
        r.registerAttack("xy1-98",  "Double Hit",   modifier(ctx ->
                Primitives.overrideBaseDamage(ctx, 30 * Primitives.flipNHeads(ctx, 2))));  // 30×2
        r.registerAttack("xy1-107", "Double Headbutt", modifier(ctx ->
                Primitives.overrideBaseDamage(ctx, 30 * Primitives.flipNHeads(ctx, 2))));  // 30×2

        // "flip N coins, +X per heads" bonus pattern
        AttackEffect flip2plus20each = modifier(ctx -> ctx.addBonusDamage(20 * Primitives.flipNHeads(ctx, 2)));
        r.registerAttack("xy1-53",  "Random Peck",  flip2plus20each);  // 20+, +20 each
        r.registerAttack("xy1-91",  "Slap Down",    flip2plus20each);  // 40+, +20 each
        r.registerAttack("xy1-99",  "Endeavor",     flip2plus20each);  // 50+, +20 each

        // "flip until tails" pattern
        r.registerAttack("xy1-36",  "Spiny Rush",        modifier(ctx ->
                ctx.addBonusDamage(20 * Primitives.flipUntilTails(ctx))));   // 20+
        r.registerAttack("xy1-52",  "Continuous Tumble", modifier(ctx ->
                Primitives.overrideBaseDamage(ctx, 30 * Primitives.flipUntilTails(ctx)))); // 30×

        // Rock Black: flip 1 per attached Fighting Energy, ×50 per heads
        r.registerAttack("xy1-62", "Rock Black", modifier(ctx -> {
            int fightingCount = Primitives.countTypedEnergies(ctx, "Fighting");
            Primitives.overrideBaseDamage(ctx, 50 * Primitives.flipNHeads(ctx, fightingCount));
        }));

        // --- A3: conditional damage by game state ---

        // Rage: 20+, +10 per damage counter on self
        r.registerAttack("xy1-99", "Rage", modifier(ctx ->
                ctx.addBonusDamage(10 * Primitives.selfDamageCounters(ctx))));

        // Second Bite: 10+, +10 per damage counter on defender
        r.registerAttack("xy1-101", "Second Bite", modifier(ctx ->
                ctx.addBonusDamage(10 * Primitives.defenderDamageCounters(ctx))));

        // Tailspin Piledriver: 80+, +40 if defender already has damage counters
        AttackEffect tailspinPiledriver = modifier(ctx -> {
            if (Primitives.defenderDamageCounters(ctx) > 0) {
                ctx.addBonusDamage(40);
            }
        });
        r.registerAttack("xy1-80",  "Tailspin Piledriver", tailspinPiledriver);
        r.registerAttack("xy1-145", "Tailspin Piledriver", tailspinPiledriver);

        // Seething Anger: 30×, flip 1 per damage counter on self
        r.registerAttack("xy1-100", "Seething Anger", modifier(ctx ->
                Primitives.overrideBaseDamage(ctx, 30 * Primitives.flipNHeads(ctx, Primitives.selfDamageCounters(ctx)))));

        // --- A4: healing (rider post-damage) ---

        AttackEffect heal30Self = rider(ctx -> Primitives.healSelf(ctx, 30));
        r.registerAttack("xy1-1",   "Jungle Hammer",  heal30Self);
        r.registerAttack("xy1-95",  "Draining Kiss",  heal30Self);
        r.registerAttack("xy1-141", "Jungle Hammer",  heal30Self);

        r.registerAttack("xy1-10",  "Leech Seed",     rider(ctx -> Primitives.healSelf(ctx, 10)));
        r.registerAttack("xy1-14",  "Touchdown",      rider(ctx -> Primitives.healSelf(ctx, 20)));

        // Refresh: Heal 30 + clear all Special Conditions
        r.registerAttack("xy1-36",  "Refresh",        rider(ctx -> Primitives.healSelfAndClearStatus(ctx, 30)));

        // Heal Bell: Heal 10 from each of your Pokémon
        r.registerAttack("xy1-104", "Heal Bell",      rider(ctx -> Primitives.healAll(ctx, 10)));

        // Recover: Discard 1 energy (mandatory cost) + heal all damage from self (after damage)
        r.registerAttack("xy1-34",  "Recover",        costAndRider(
            Primitives::discardOneEnergy,
            Primitives::healSelfAll
        ));

        // --- A5: self-energy discard (mandatory cost — pays before damage per §11 step 6) ---

        AttackEffect discardOne = cost(Primitives::discardOneEnergy);
        r.registerAttack("xy1-20",  "Flamethrower",   discardOne);  // Flamethrower 50: any energy
        r.registerAttack("xy1-22",  "Fireworks",      discardOne);
        r.registerAttack("xy1-96",  "Rainbow Spear",  discardOne);

        AttackEffect discardFireEnergy = cost(ctx -> Primitives.discardFirstTypedEnergy(ctx, "Fire"));
        r.registerAttack("xy1-23",  "Flamethrower",   discardFireEnergy);  // Flamethrower 90: Fire energy
        r.registerAttack("xy1-25",  "Fire Tail Slap", discardFireEnergy);

        r.registerAttack("xy1-28",  "Flare Blitz",    cost(ctx -> Primitives.discardAllTypedEnergy(ctx, "Fire")));
        r.registerAttack("xy1-43",  "Thunderbolt",    cost(Primitives::discardAllEnergy));

        // Night Claw: if tails, discard 2 energies from self
        r.registerAttack("xy1-73",  "Night Claw",     rider(ctx ->
                Primitives.ifTails(ctx, () -> Primitives.discardNEnergies(ctx, 2))));
    }
}
