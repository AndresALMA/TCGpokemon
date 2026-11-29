package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Group 14: Batch 04 — Tools with on-KO, immunity, and granted attacks. */
class BatchG14Module implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // Reversal Trigger (bw10-86, Team Plasma Tool): on-KO by opponent attack, search deck for any card → hand.
        r.registerPassive("bw10-86", new PassiveEffect() {
            @Override
            public void onKnockoutByOpponentAttack(PokemonInPlay pip,
                    ar.edu.utn.frc.tup.piii.engine.state.GameState state) {
                if (!(pip.getCard() instanceof PokemonCard pc)) return;
                if (pc.getSubtypes() == null || !pc.getSubtypes().contains("Team Plasma")) return;
                GameState.PlayerState loser =
                        state.getPlayer1().getPlayerId().equals(state.getCurrentPlayerId())
                                ? state.getPlayer2()
                                : state.getPlayer1();
                java.util.List<String> deckIds = loser.getDeck().stream()
                        .map(Card::getId)
                        .toList();
                if (!deckIds.isEmpty()) {
                    state.setPendingDecision(
                            new PendingDecision("SEARCH_DECK_ANY_CARD", loser.getPlayerId(), deckIds, null));
                }
            }
        });

        // Silver Mirror (bw10-89, Pokémon Tool): non-EX holder is immune to Team Plasma attacker's attacks.
        r.registerPassive("bw10-89", new PassiveEffect() {
            @Override
            public boolean immuneToAttack(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                if (!(ctx.getDefender().getCard() instanceof PokemonCard holder)) return false;
                if (holder.isEx()) return false;
                if (!(ctx.getAttacker().getCard() instanceof PokemonCard attacker)) return false;
                return attacker.getSubtypes() != null && attacker.getSubtypes().contains("Team Plasma");
            }
        });

        // G Booster (bw10-92, ACE SPEC Tool): grants Genesect-EX (bw10-11) a piercing 200 attack.
        r.registerPassive("bw10-92", new PassiveEffect() {
            private static final ar.edu.utn.frc.tup.piii.models.Attack G_BOOSTER_ATTACK =
                    new ar.edu.utn.frc.tup.piii.models.Attack(
                            "G Booster",
                            "200",
                            java.util.List.of("Grass", "Grass", "Colorless"),
                            "Discard 2 Energy attached to this Pokémon. " +
                            "This attack's damage isn't affected by any effects on the Defending Pokémon.");

            @Override
            public java.util.List<ar.edu.utn.frc.tup.piii.models.Attack> getGrantedAttacks(
                    PokemonInPlay pip) {
                return "bw10-11".equals(pip.getCard().getId())
                        ? java.util.List.of(G_BOOSTER_ATTACK)
                        : java.util.List.of();
            }
        });

        // G Booster attack effect: discard 2 energies (mandatory cost) + set piercing flag before damage calculation.
        r.registerAttack("bw10-92", "G Booster", new AttackEffect() {
            @Override
            public void payCost(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                Primitives.discardNEnergies(ctx, 2);
            }
            @Override
            public void modifyDamage(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                ctx.setPiercing(true);
            }
            @Override
            public void applyAfterDamage(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                if (!ctx.isCostPaid()) {
                    Primitives.discardNEnergies(ctx, 2);
                }
            }
        });
    }
}
