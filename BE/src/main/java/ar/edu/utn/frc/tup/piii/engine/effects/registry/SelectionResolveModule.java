package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Groups 7, 8: deck search with PendingDecision (T5), passives (T7), and stadiums (T6). */
class SelectionResolveModule implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // ── Group 7: deck search with PendingDecision (T5) ───────────────────────

        // Ultra Ball (bw10-90, Item): Discard 2 cards from hand → search deck for any Pokémon.
        // The discard cost arrives via ctx.discardIndices() (relative to hand after Ultra Ball removed).
        // Reveals all Pokémon in deck via PendingDecision; resolved by RESOLVE_SELECTION.
        r.registerTrainer("bw10-90", ctx -> {
            java.util.List<Integer> cost = ctx.discardIndices();
            if (cost == null || cost.size() != 2) {
                throw new RuleViolationException("Ultra Ball requires discarding exactly 2 cards");
            }
            ar.edu.utn.frc.tup.piii.engine.effects.primitives.TrainerPrimitives.discardFromHand(ctx, cost);
            java.util.List<String> pokemonOptions = ctx.currentPlayer().getDeck().stream()
                    .filter(c -> c instanceof PokemonCard)
                    .map(Card::getId)
                    .toList();
            ctx.state().setPendingDecision(
                    new PendingDecision("SEARCH_POKEMON", ctx.playerId(), pokemonOptions, null));
        });

        // ── Group 8: H2 passives, T6 stadiums, T7 tools ──────────────────────────

        // ── T7: Pokémon Tools ────────────────────────────────────────────────

        // Muscle Band (xy1-121): +20 damage to opponent's Active Pokémon (before W/R).
        r.registerPassive("xy1-121", new PassiveEffect() {
            @Override public int modifyAttackerBonus(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) { return 20; }
        });

        // Hard Charm (xy1-119): -20 damage from attacks (after W/R), min 0.
        r.registerPassive("xy1-119", new PassiveEffect() {
            @Override public int modifyIncomingDamage(int damage, ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                return Math.max(0, damage - 20);
            }
        });

        // ── T6: Stadiums (passive rules — no registration needed for xy1-126 and xy1-117
        //    because their effects are checked inline in DamageCalculationHandler and RuleValidator)

        // ── H2: Passive abilities ────────────────────────────────────────────

        // Fur Coat (xy1-114, Furfrou): -20 damage from all attacks (after W/R).
        r.registerPassive("xy1-114", new PassiveEffect() {
            @Override public int modifyIncomingDamage(int damage, ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                return Math.max(0, damage - 20);
            }
        });

        // Forest's Curse (xy1-55, Trevenant): while Active, opponent can't play Items.
        r.registerPassive("xy1-55", new PassiveEffect() {
            @Override public boolean blocksOpponentItems() { return true; }
        });
    }
}
