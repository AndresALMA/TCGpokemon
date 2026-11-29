package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.TrainerPrimitives;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Card;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Groups 5, 6: lock flags (A8) and active abilities H1 (once-per-turn). */
class EnergyManipulationModule implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // ── Group 5: lock flags (A8) — cantRetreat / cantAttackNextTurn ──────────

        // Corner (xy1-73, Zoroark): 30 damage + defender can't retreat next turn.
        r.registerAttack("xy1-73", "Corner",
                rider(Primitives::cantRetreatOnDefender));

        // Hocus Pinkus (xy1-89, Wigglytuff): 60 damage + defender can't attack next turn.
        r.registerAttack("xy1-89", "Hocus Pinkus",
                rider(Primitives::cantAttackOnDefender));

        // Rock Wrecker (xy1-62, Rhyperior): 130 damage, ignore W/R; self can't attack next turn.
        r.registerAttack("xy1-62", "Rock Wrecker", both(
                ctx -> ctx.setIgnoreWeaknessResistance(true),
                Primitives::cantAttackOnSelf
        ));

        // Darkness Blade (xy1-78, Tyrantrum): 100 damage; flip coin — if tails self can't attack next turn.
        r.registerAttack("xy1-78", "Darkness Blade",
                rider(ctx -> Primitives.ifTails(ctx, () -> Primitives.cantAttackOnSelf(ctx))));

        // Lysandre (xy1-148, Supporter): move target opponent bench to active (gust).
        r.registerTrainer("xy1-148", TrainerPrimitives::gustOpponent);

        // Pokémon Catcher (xy1-149, Item): flip coin — if heads, same gust as Lysandre.
        r.registerTrainer("xy1-149", ctx -> {
            if (ctx.coinFlipper().flip(ctx.state())) {
                TrainerPrimitives.gustOpponent(ctx);
            }
        });

        // ── Group 6: active abilities H1 (once-per-turn) ─────────────────────────

        // Mystical Fire (xy1-26, Delphox): Draw cards until you have 6 in hand.
        r.registerAbility("xy1-26", ctx -> {
            GameState.PlayerState player = ctx.currentPlayer();
            TrainerPrimitives.drawCards(player, Math.max(0, 6 - player.getHand().size()));
        });

        // Water Shuriken (xy1-41, Greninja): Discard a Water Energy from hand;
        // put 3 damage counters on 1 of opponent's Pokémon (target via targetBenchIndex).
        r.registerAbility("xy1-41", ctx -> {
            GameState.PlayerState player = ctx.currentPlayer();
            Card waterEnergy = player.getHand().stream()
                    .filter(c -> "Energy".equalsIgnoreCase(c.getSupertype())
                            && (c.getName() != null && c.getName().contains("Water")))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("No Water Energy in hand for Water Shuriken"));
            player.getHand().remove(waterEnergy);
            player.getDiscardPile().add(waterEnergy);

            GameState.PlayerState opponent = ctx.opponentPlayer();
            Integer idx = ctx.targetBenchIndex();
            PokemonInPlay target = (idx == null || idx < 0)
                    ? opponent.getActivePokemon()
                    : opponent.getBench().get(idx);
            target.setDamageCounters(target.getDamageCounters() + 3);
        });
    }
}
