package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.TrainerPrimitives;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Groups 2, 3, 4: bench spread (A6), draw/refresh supporters (T1), items with targets (T2). */
class CoreAttacksModule implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // ── Group 2: bench spread without player choice (A6) ─────────────────────

        // Eerie Voice (Mismagius xy1-57): put 2 damage counters on EACH of opponent's Pokémon
        r.registerAttack("xy1-57", "Eerie Voice",
                rider(ctx -> Primitives.damageEachOpponentPokemon(ctx, 20)));

        // Earthquake (Diggersby xy1-59): 10 damage to each of YOUR OWN Benched Pokémon
        r.registerAttack("xy1-59", "Earthquake",
                rider(ctx -> Primitives.damageEachOwnBenched(ctx, 10)));

        // ── Group 3: draw/refresh supporters and items (T1) ──────────────────────

        // Professor Sycamore (xy1-122, Supporter): Discard hand, draw 7
        r.registerTrainer("xy1-122", ctx -> {
            ar.edu.utn.frc.tup.piii.engine.state.GameState.PlayerState p = ctx.currentPlayer();
            p.getDiscardPile().addAll(p.getHand());
            p.getHand().clear();
            TrainerPrimitives.drawCards(p, 7);
        });

        // Shauna (xy1-127, Supporter): Shuffle hand into deck, draw 5
        r.registerTrainer("xy1-127", ctx -> {
            TrainerPrimitives.shuffleHandIntoDeck(ctx.state(), ctx.currentPlayer());
            TrainerPrimitives.drawCards(ctx.currentPlayer(), 5);
        });

        // Red Card (xy1-124, Item): Opponent shuffles hand into deck, draws 4
        r.registerTrainer("xy1-124", ctx -> {
            TrainerPrimitives.shuffleHandIntoDeck(ctx.state(), ctx.opponentPlayer());
            TrainerPrimitives.drawCards(ctx.opponentPlayer(), 4);
        });

        // Roller Skates (xy1-125, Item): Flip coin — if heads, draw 3
        r.registerTrainer("xy1-125", ctx -> {
            if (ctx.coinFlipper().flip(ctx.state())) {
                TrainerPrimitives.drawCards(ctx.currentPlayer(), 3);
            }
        });

        // ── Group 4: items with own target (T2) and opponent-energy discard (T4-adjacent) ──

        // Super Potion (xy1-128, Item): Heal 60 damage from own target; discard 1 energy only if healed.
        r.registerTrainer("xy1-128", ctx -> {
            int healed = TrainerPrimitives.healTarget(ctx, 60);
            if (healed > 0) {
                TrainerPrimitives.discardOneEnergyFromTarget(ctx);
            }
        });

        // Team Flare Grunt (xy1-129, Supporter): Discard 1 energy from opponent's Active Pokémon.
        r.registerTrainer("xy1-129", ctx -> {
            PokemonInPlay oppActive = ctx.opponentPlayer().getActivePokemon();
            TrainerPrimitives.discardOneEnergyFrom(ctx.opponentPlayer(), oppActive);
        });

        // Switch (xy1-147, Item): Move own bench target to active; old active goes to bench.
        r.registerTrainer("xy1-147", TrainerPrimitives::switchOwnActive);
    }
}
