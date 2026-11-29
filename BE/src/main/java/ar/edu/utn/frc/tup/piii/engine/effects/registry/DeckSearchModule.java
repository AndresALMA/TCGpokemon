package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.TrainerPrimitives;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Groups 10, 11: bw10 E cards (G10) and OLA 1 new Primitives (G11). */
class DeckSearchModule implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // ── Group 10: bw10 E cards — Pokémon attacks and trainer cards ───────────────

        // Sleep on attack
        r.registerAttack("bw10-7",  "Yawn",        rider(Primitives::sleep));
        r.registerAttack("bw10-21", "Powder Snow", rider(Primitives::sleep));

        // Discard own Fire energy (mandatory cost — before damage)
        r.registerAttack("bw10-12", "Ember",
                cost(ctx -> Primitives.discardFirstTypedEnergy(ctx, "Fire")));

        // ifHeads paralyze
        AttackEffect ifHeadsParalyze = rider(ctx -> Primitives.ifHeads(ctx, () -> Primitives.paralyze(ctx)));
        r.registerAttack("bw10-14", "Bubble",          ifHeadsParalyze);
        r.registerAttack("bw10-15", "Bubble",          ifHeadsParalyze);
        r.registerAttack("bw10-18", "Bubble Beam",     ifHeadsParalyze);
        r.registerAttack("bw10-32", "Thunder Wave",    ifHeadsParalyze);
        r.registerAttack("bw10-68", "Paralyzing Gaze", ifHeadsParalyze);

        // flipNHeads × N damage (override base damage)
        r.registerAttack("bw10-15", "Double Spin", modifier(ctx ->
                Primitives.overrideBaseDamage(ctx, 30 * Primitives.flipNHeads(ctx, 2))));
        r.registerAttack("bw10-75", "Fury Swipes", modifier(ctx ->
                Primitives.overrideBaseDamage(ctx, 10 * Primitives.flipNHeads(ctx, 3))));

        // flipUntilTails × N damage (override base damage)
        r.registerAttack("bw10-57", "Iron Head", modifier(ctx ->
                Primitives.overrideBaseDamage(ctx, 10 * Primitives.flipUntilTails(ctx))));
        r.registerAttack("bw10-58", "Iron Head", modifier(ctx ->
                Primitives.overrideBaseDamage(ctx, 50 * Primitives.flipUntilTails(ctx))));

        // ifHeads bonus damage
        r.registerAttack("bw10-39", "Focused Wish",
                modifier(ctx -> Primitives.ifHeads(ctx, () -> ctx.addBonusDamage(20))));
        r.registerAttack("bw10-43", "Focused Wish",
                modifier(ctx -> Primitives.ifHeads(ctx, () -> ctx.addBonusDamage(20))));
        r.registerAttack("bw10-63", "Knock Away",
                modifier(ctx -> Primitives.ifHeads(ctx, () -> ctx.addBonusDamage(20))));
        r.registerAttack("bw10-55", "Ambush",
                modifier(ctx -> Primitives.ifHeads(ctx, () -> ctx.addBonusDamage(10))));

        // Outrage (bw10-30 Kyurem-EX): +10 per damage counter on self
        r.registerAttack("bw10-30", "Outrage",
                modifier(ctx -> ctx.addBonusDamage(10 * Primitives.selfDamageCounters(ctx))));

        // Giga Frost (bw10-30 Kyurem-EX): discard 2 energies from self (mandatory cost — before damage)
        r.registerAttack("bw10-30", "Giga Frost",
                cost(ctx -> Primitives.discardNEnergies(ctx, 2)));

        // Destructive Beam (bw10-73 Porygon2): ifHeads discard 1 energy from defending Active
        r.registerAttack("bw10-73", "Destructive Beam", rider(ctx ->
            Primitives.ifHeads(ctx, () -> {
                GameState.PlayerState opp = Primitives.defendingPlayer(ctx);
                TrainerPrimitives.discardOneEnergyFrom(opp, opp.getActivePokemon());
            })
        ));

        // Knock Off (bw10-50 Machamp): discard 1 random card from opponent's hand.
        r.registerAttack("bw10-50", "Knock Off", rider(Primitives::discardRandomOpponentHand));

        // Trainer: Professor Juniper (bw10-84) — discard hand, draw 7
        r.registerTrainer("bw10-84", ctx -> {
            GameState.PlayerState p = ctx.currentPlayer();
            p.getDiscardPile().addAll(p.getHand());
            p.getHand().clear();
            TrainerPrimitives.drawCards(p, 7);
        });

        // Pokémon Catcher (bw10-83, Item): unconditional forced switch
        r.registerTrainer("bw10-83", TrainerPrimitives::gustOpponent);

        // Trainer: Bicycle (bw10-99) — if hand has ≤3 cards, draw until you have 4
        r.registerTrainer("bw10-99", ctx -> {
            GameState.PlayerState p = ctx.currentPlayer();
            int needed = Math.max(0, 4 - p.getHand().size());
            TrainerPrimitives.drawCards(p, needed);
        });

        // ── Group 11: OLA 1 — new Primitives (bench-scale, energy-scale, ignoreResistance, cantUseThisAttackNextTurn) ──

        // Circle Circuit (xy1-43 Raichu): 20 damage for each of your own Benched Pokémon.
        r.registerAttack("xy1-43", "Circle Circuit",
                modifier(ctx -> Primitives.overrideBaseDamage(ctx, 20 * Primitives.ownBenchCount(ctx))));

        // Evil Ball (xy1-79 Yveltal-EX, xy1-144 Yveltal-EX full art):
        // +20 damage for each Energy attached to both Active Pokémon.
        AttackEffect evilBall = modifier(ctx -> ctx.addBonusDamage(20 * Primitives.totalActiveEnergyCount(ctx)));
        r.registerAttack("xy1-79",  "Evil Ball", evilBall);
        r.registerAttack("xy1-144", "Evil Ball", evilBall);

        // X Blast (xy1-97 Xerneas-EX, xy1-146 Xerneas-EX full art):
        // This Pokémon can't use X Blast during your next turn.
        AttackEffect xBlast = rider(Primitives::cantUseThisAttackNextTurn);
        r.registerAttack("xy1-97",  "X Blast", xBlast);
        r.registerAttack("xy1-146", "X Blast", xBlast);

        // Slashing Strike (bw10-61 Escavalier): can't use Slashing Strike next turn.
        r.registerAttack("bw10-61", "Slashing Strike", rider(Primitives::cantUseThisAttackNextTurn));
    }
}
