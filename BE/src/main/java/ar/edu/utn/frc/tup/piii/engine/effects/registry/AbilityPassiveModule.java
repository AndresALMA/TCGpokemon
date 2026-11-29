package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.AbilityStrategy;
import ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Group 16: Batch 06 — Rule-Box EX, MEGA Evolution, Bench Targeting. */
class AbilityPassiveModule implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // Minimal marker passive for EX/complex-attack cards requiring a registry presence check.
        PassiveEffect ruleBoxMarker = new PassiveEffect() {};

        // ── Stance Change (Aegislash xy1-85 Shield Form, xy1-86 Blade Form) ──
        AbilityStrategy stanceChange = ctx -> {
            GameState.PlayerState player = ctx.currentPlayer();
            PokemonInPlay active = player.getActivePokemon();
            if (!(active.getCard() instanceof ar.edu.utn.frc.tup.piii.models.PokemonCard pc)
                    || !"Aegislash".equals(pc.getName())) {
                throw new RuleViolationException("Stance Change requires Aegislash as Active Pokémon");
            }
            PokemonInPlay benchAeg = player.getBench().stream()
                    .filter(pip -> pip.getCard() instanceof ar.edu.utn.frc.tup.piii.models.PokemonCard bpc
                            && "Aegislash".equals(bpc.getName()))
                    .findFirst()
                    .orElseThrow(() -> new RuleViolationException("No Aegislash on Bench for Stance Change"));
            player.getBench().remove(benchAeg);
            player.getBench().add(active);
            player.setActivePokemon(benchAeg);
        };
        r.registerAbility("xy1-85", stanceChange);
        r.registerAbility("xy1-86", stanceChange);

        // ── Aegislash attacks ─────────────────────────────────────────────────
        // Shadow Bullet (xy1-85 Shield Form): 60 + 30 to one bench slot (P-2)
        r.registerAttack("xy1-85", "Shadow Bullet",
                rider(ctx -> Primitives.damageSingleBenchTarget(ctx, 30)));
        // Phantom Force (xy1-86 Blade Form): ignores Weakness and Resistance
        r.registerAttack("xy1-86", "Phantom Force",
                modifier(ctx -> ctx.setIgnoreWeaknessResistance(true)));

        // ── M Venusaur-EX xy1-104 (full art) — Crisis Vine ───────────────────
        r.registerAttack("xy1-104", "Crisis Vine", rider(ctx -> {
            Primitives.paralyze(ctx);
            Primitives.poison(ctx);
        }));

        // ── M Blastoise-EX xy1-30 — Hydro Bombardment ────────────────────────
        r.registerAttack("xy1-30", "Hydro Bombardment",
                rider(ctx -> Primitives.damageTwoBenchTargets(ctx, 20)));

        // ── Blastoise-EX xy1-29, xy1-142 — Hydro Pump ────────────────────────
        AttackEffect hydroPump = modifier(ctx ->
                Primitives.damagePerExcessEnergyOfType(ctx, EnergyType.BASIC_WATER, 3, 30));
        r.registerAttack("xy1-29",  "Hydro Pump", hydroPump);
        r.registerAttack("xy1-142", "Hydro Pump", hydroPump);

        // ── Emolga-EX xy1-46, xy1-143 — Flying Circus ────────────────────────
        AttackEffect flyingCircus = rider(ctx -> Primitives.damageTwoBenchTargets(ctx, 20));
        r.registerAttack("xy1-46",  "Flying Circus", flyingCircus);
        r.registerAttack("xy1-143", "Flying Circus", flyingCircus);

        // ── Dialga-EX bw10-65, bw10-99 ───────────────────────────────────────
        r.registerPassive("bw10-65", ruleBoxMarker);
        r.registerPassive("bw10-99", ruleBoxMarker);
        AttackEffect chronoWind = rider(Primitives::lockOpponentStadiumNextTurn);
        r.registerAttack("bw10-65", "Chrono Wind", chronoWind);
        r.registerAttack("bw10-99", "Chrono Wind", chronoWind);
        AttackEffect fullMetalImpact = rider(Primitives::lockThisAttackNextTurn);
        r.registerAttack("bw10-65", "Full Metal Impact", fullMetalImpact);
        r.registerAttack("bw10-99", "Full Metal Impact", fullMetalImpact);

        // ── Palkia-EX bw10-66, bw10-100 ──────────────────────────────────────
        r.registerPassive("bw10-66", ruleBoxMarker);
        r.registerPassive("bw10-100", ruleBoxMarker);
        AttackEffect suctionCup = rider(Primitives::forceOpponentBenchSwitch);
        r.registerAttack("bw10-66",  "Suction Cup", suctionCup);
        r.registerAttack("bw10-100", "Suction Cup", suctionCup);
        AttackEffect spaceBeacon = rider(ctx ->
                Primitives.returnEnergiesOfTypeToHand(ctx, EnergyType.BASIC_WATER, 2));
        r.registerAttack("bw10-66",  "Space Beacon", spaceBeacon);
        r.registerAttack("bw10-100", "Space Beacon", spaceBeacon);

        // ── Iris bw10-81, bw10-101 ────────────────────────────────────────────
        ar.edu.utn.frc.tup.piii.engine.effects.TrainerEffectStrategy iris =
                ctx -> ctx.currentPlayer().setBonusDamagePerOpponentPrizeTaken(10);
        r.registerTrainer("bw10-81", iris);
        r.registerTrainer("bw10-101", iris);

        // ── Swellow xy1-103 — Drive Off ───────────────────────────────────────
        r.registerPassive("xy1-103", ruleBoxMarker);
        r.registerAttack("xy1-103", "Drive Off", rider(Primitives::forceOpponentBenchSwitch));

        // ── Genesect-EX bw10-11, bw10-97 — Red Signal ────────────────────────
        r.registerPassive("bw10-11", ruleBoxMarker);
        r.registerPassive("bw10-97", ruleBoxMarker);
        r.registerAttack("bw10-11", "Red Signal", rider(Primitives::forceOpponentBenchSwitch));
        r.registerAttack("bw10-97", "Red Signal", rider(Primitives::forceOpponentBenchSwitch));
    }
}
