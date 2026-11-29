package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.AbilityContext;
import ar.edu.utn.frc.tup.piii.engine.effects.AbilityStrategy;
import ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.TrainerPrimitives;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Groups G24+G25+G26: Batches 17-19 — sv3pt5 EX legendary abilities and multi-set attack certifications. */
class BatchG24_26Module implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // ── registerG24 body ──────────────────────────────────────────────────

        // sv3pt5-145 Zapdos ex (+ alternates 192, 202): Voltaic Float passive (free retreat with Lightning)
        r.registerPassive("sv3pt5-145", new PassiveEffect() {
            @Override
            public boolean grantsHolderFreeRetreat(PokemonInPlay holder, GameState state) {
                return holder.getAttachedEnergies().stream()
                        .anyMatch(e -> Primitives.isType(e, "Lightning")
                                || (e.getName() != null && e.getName().contains("Lightning")));
            }
        });
        r.registerPassive("sv3pt5-192", new PassiveEffect() {
            @Override
            public boolean grantsHolderFreeRetreat(PokemonInPlay holder, GameState state) {
                return holder.getAttachedEnergies().stream()
                        .anyMatch(e -> Primitives.isType(e, "Lightning")
                                || (e.getName() != null && e.getName().contains("Lightning")));
            }
        });
        r.registerPassive("sv3pt5-202", new PassiveEffect() {
            @Override
            public boolean grantsHolderFreeRetreat(PokemonInPlay holder, GameState state) {
                return holder.getAttachedEnergies().stream()
                        .anyMatch(e -> Primitives.isType(e, "Lightning")
                                || (e.getName() != null && e.getName().contains("Lightning")));
            }
        });
        r.registerAttack("sv3pt5-145", "Multishot Lightning",
                rider(ctx -> Primitives.damageBenchTargetIfHasCounters(ctx, 90)));
        r.registerAttack("sv3pt5-192", "Multishot Lightning",
                rider(ctx -> Primitives.damageBenchTargetIfHasCounters(ctx, 90)));
        r.registerAttack("sv3pt5-202", "Multishot Lightning",
                rider(ctx -> Primitives.damageBenchTargetIfHasCounters(ctx, 90)));

        // sv3pt5-65 Alakazam ex (+ alternates 188, 201): Mind Jack +30 per opponent Benched
        r.registerAttack("sv3pt5-65", "Mind Jack",
                modifier(ctx -> Primitives.bonusDamagePerOpponentBenchedCount(ctx, 30)));
        r.registerAttack("sv3pt5-188", "Mind Jack",
                modifier(ctx -> Primitives.bonusDamagePerOpponentBenchedCount(ctx, 30)));
        r.registerAttack("sv3pt5-201", "Mind Jack",
                modifier(ctx -> Primitives.bonusDamagePerOpponentBenchedCount(ctx, 30)));

        // sv3pt5-3 Venusaur ex (+ alternates 182, 198): Tranquil Flower ability + Dangerous Toxwhip
        AbilityStrategy tranquilFlower = new AbilityStrategy() {
            @Override
            public boolean canUse(GameState state, PokemonInPlay source) {
                return !source.isAbilityUsedThisTurn()
                        && state.getTurnPhase().toState().allowsMainActions();
            }
            @Override
            public void apply(AbilityContext ctx) {
                PokemonInPlay target = ownTarget(ctx.currentPlayer(), ctx.targetBenchIndex());
                TrainerPrimitives.healDamage(target, 60);
            }
        };
        r.registerAbility("sv3pt5-3", tranquilFlower);
        r.registerAbility("sv3pt5-182", tranquilFlower);
        r.registerAbility("sv3pt5-198", tranquilFlower);
        r.registerAttack("sv3pt5-3", "Dangerous Toxwhip",
                rider(ctx -> Primitives.confuseAndPoison(ctx)));
        r.registerAttack("sv3pt5-182", "Dangerous Toxwhip",
                rider(ctx -> Primitives.confuseAndPoison(ctx)));
        r.registerAttack("sv3pt5-198", "Dangerous Toxwhip",
                rider(ctx -> Primitives.confuseAndPoison(ctx)));

        // sv3pt5-94 Gengar: Poltergeist — 50× Trainer cards in opponent's hand
        r.registerAttack("sv3pt5-94", "Poltergeist",
                modifier(ctx -> Primitives.baseDamageTimesOpponentHandTrainerCount(ctx, 50)));

        // ── registerG25 body ──────────────────────────────────────────────────

        // sv3pt5-47 Parasect: Spread Filaments — bench up to (heads of 2 flips) Basic Grass from deck
        r.registerAttack("sv3pt5-47", "Spread Filaments",
                rider(ctx -> Primitives.searchDeckForNBasicToBench(ctx,
                        ar.edu.utn.frc.tup.piii.engine.enums.EnergyType.BASIC_GRASS,
                        Primitives.flipNHeads(ctx, 2))));

        // sv3pt5-95 Onix: Thumpalanche — discard top 5, 80 per Pokémon with exactly 4 retreat cost
        r.registerAttack("sv3pt5-95", "Thumpalanche",
                modifier(ctx -> Primitives.discard5FromDeckAndDamage80PerRetreatCost4Pokemon(ctx)));

        // sv3pt5-40 Wigglytuff ex (+ alt sv3pt5-187): Friend Tackle +90 if any Supporter played this turn
        r.registerAttack("sv3pt5-40", "Friend Tackle",
                modifier(ctx -> Primitives.bonusDamageIfAnySupporterPlayedThisTurn(ctx, 90)));
        r.registerAttack("sv3pt5-187", "Friend Tackle",
                modifier(ctx -> Primitives.bonusDamageIfAnySupporterPlayedThisTurn(ctx, 90)));

        // sv3pt5-184 / sv3pt5-200 Blastoise ex alternates: Twin Cannons — discard up to 2 Basic Water, 140 per
        r.registerAttack("sv3pt5-184", "Twin Cannons",
                modifier(ctx -> Primitives.discardUpToNBasicWaterFromHandAndOverrideDamage(ctx, 2, 140)));
        r.registerAttack("sv3pt5-200", "Twin Cannons",
                modifier(ctx -> Primitives.discardUpToNBasicWaterFromHandAndOverrideDamage(ctx, 2, 140)));

        // ── registerG26 body ──────────────────────────────────────────────────

        // sv3pt5-26 Raichu — Thunder: this Pokémon also does 50 to itself.
        r.registerAttack("sv3pt5-26", "Thunder",
                rider(ctx -> Primitives.damageSelf(ctx, 50)));

        // sv3pt5-34 Nidoking — Venomous Impact: opponent is now Poisoned.
        r.registerAttack("sv3pt5-34", "Venomous Impact",
                rider(ctx -> Primitives.poison(ctx)));

        // bw10-74 Porygon-Z — Tri Attack: flip 3 coins; 50 per head.
        r.registerAttack("bw10-74", "Tri Attack",
                modifier(ctx -> Primitives.overrideBaseDamage(ctx, 50 * Primitives.flipNHeads(ctx, 3))));

        // bw10-104 Dusknoir — Shadow Punch: not affected by Resistance.
        r.registerAttack("bw10-104", "Shadow Punch",
                modifier(ctx -> Primitives.ignoreResistance(ctx)));

        // bw10-16 Blastoise — Hydro Pump: 60+; 10 more per Water Energy on self.
        r.registerAttack("bw10-16", "Hydro Pump",
                modifier(ctx -> ctx.addBonusDamage(
                        10 * Primitives.countTypedEnergies(ctx, "Water"))));
    }
}
