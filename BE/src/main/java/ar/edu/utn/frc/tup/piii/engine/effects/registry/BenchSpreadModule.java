package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.TrainerPrimitives;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Groups 9, 12: recoil/energy-discard attacks (G9) and OLA 2 trainers + bw10 tool (G12). */
class BenchSpreadModule implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // ── Group 9: xy1 E gaps — recoil & ifHeads energy discard from defender ─────

        // Recoil 10: deal 10 damage to self after attacking
        ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect recoil10 = rider(ctx -> Primitives.damageSelf(ctx, 10));
        r.registerAttack("xy1-13",  "Wood Hammer",     recoil10);
        r.registerAttack("xy1-31",  "Reckless Charge", recoil10);
        r.registerAttack("xy1-33",  "Reckless Charge", recoil10);
        r.registerAttack("xy1-100", "Take Down",       recoil10);

        // ifHeads: discard 1 energy from defending Active Pokémon
        ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect ifHeadsDiscardDefenderEnergy = rider(ctx ->
            Primitives.ifHeads(ctx, () -> {
                GameState.PlayerState opp = Primitives.defendingPlayer(ctx);
                TrainerPrimitives.discardOneEnergyFrom(opp, opp.getActivePokemon());
            })
        );
        r.registerAttack("xy1-70",  "Crunch",        ifHeadsDiscardDefenderEnergy);
        r.registerAttack("xy1-81",  "Cut Down",      ifHeadsDiscardDefenderEnergy);
        r.registerAttack("xy1-114", "Energy Cutoff", ifHeadsDiscardDefenderEnergy);

        // Combustion Blast (xy1-11-ex Charizard-EX): 150 — discard 2 Fire Energy (mandatory cost — before damage)
        r.registerAttack("xy1-11-ex", "Combustion Blast", cost(ctx -> {
            Primitives.discardFirstTypedEnergy(ctx, "Fire");
            Primitives.discardFirstTypedEnergy(ctx, "Fire");
        }));

        // Wild Blaze (xy1-11-ex Charizard-EX): 300 — discard your hand (mandatory cost — before damage)
        r.registerAttack("xy1-11-ex", "Wild Blaze", cost(ctx -> {
            GameState.PlayerState player = Primitives.attackingPlayer(ctx);
            player.getDiscardPile().addAll(player.getHand());
            player.getHand().clear();
        }));

        // ── Group 12: OLA 2 — Trainers xy1 (Professor's Letter, Great Ball, Evosoda, Cassius, Max Revive) + bw10 tool ──

        // Professor's Letter (xy1-123): search deck for up to 2 Basic Energies → hand + shuffle.
        r.registerTrainer("xy1-123", ctx -> {
            GameState.PlayerState p = ctx.currentPlayer();
            java.util.List<Card> toAdd = new java.util.ArrayList<>();
            java.util.Iterator<Card> it = p.getDeck().iterator();
            while (it.hasNext() && toAdd.size() < 2) {
                Card c = it.next();
                if (TrainerPrimitives.isBasicEnergy(c)) {
                    toAdd.add(c);
                    it.remove();
                }
            }
            p.getHand().addAll(toAdd);
            TrainerPrimitives.shuffleDeck(ctx);
        });

        // Great Ball (xy1-118): look at top 7 cards, choose 1 Pokémon → hand; rest back to deck.
        r.registerTrainer("xy1-118", ctx -> {
            java.util.List<String> topPokemon = ctx.currentPlayer().getDeck().stream()
                    .limit(7)
                    .filter(c -> c instanceof PokemonCard)
                    .map(Card::getId)
                    .toList();
            if (!topPokemon.isEmpty()) {
                ctx.state().setPendingDecision(
                        new PendingDecision("SEARCH_POKEMON", ctx.playerId(), topPokemon, null));
            }
        });

        // Evosoda (xy1-116): search deck for a card that evolves from a Pokémon
        // currently in play and put it directly onto that Pokémon — counts as
        // evolving (not a search-to-hand). Excludes Pokémon put into play this turn.
        r.registerTrainer("xy1-116", ctx -> {
            GameState.PlayerState p = ctx.currentPlayer();
            java.util.Set<String> evolvableNames = new java.util.HashSet<>();
            PokemonInPlay active = p.getActivePokemon();
            if (active != null && active.getTurnsInPlay() > 0 && active.getCard() != null) {
                evolvableNames.add(active.getCard().getName());
            }
            for (PokemonInPlay benched : p.getBench()) {
                if (benched.getTurnsInPlay() > 0 && benched.getCard() != null) {
                    evolvableNames.add(benched.getCard().getName());
                }
            }
            java.util.List<String> evolutions = p.getDeck().stream()
                    .filter(c -> c instanceof PokemonCard pc
                            && pc.getEvolvesFrom() != null && evolvableNames.contains(pc.getEvolvesFrom()))
                    .map(Card::getId)
                    .toList();
            if (!evolutions.isEmpty()) {
                ctx.state().setPendingDecision(
                        new PendingDecision("EVOLVE_FROM_DECK", ctx.playerId(), evolutions, null));
            }
        });

        // Cassius (xy1-115): return a Bench Pokémon + all attached cards to deck + shuffle.
        r.registerTrainer("xy1-115", ctx -> {
            GameState.PlayerState p = ctx.currentPlayer();
            Integer idx = ctx.targetBenchIndex();
            if (idx == null || idx < 0 || idx >= p.getBench().size()) {
                throw new RuleViolationException("Cassius requires a valid bench target index");
            }
            PokemonInPlay returning = p.getBench().remove((int) idx);
            p.getDeck().add(returning.getCard());
            p.getDeck().addAll(returning.getAttachedEnergies());
            p.getDeck().addAll(returning.getAttachedTools());
            TrainerPrimitives.shuffleDeck(ctx);
        });

        // Max Revive (xy1-120): choose a Pokémon from your discard pile; put it on top of your deck.
        r.registerTrainer("xy1-120", ctx -> {
            java.util.List<String> pokemonInDiscard = ctx.currentPlayer().getDiscardPile().stream()
                    .filter(c -> c instanceof PokemonCard)
                    .map(Card::getId)
                    .toList();
            if (!pokemonInDiscard.isEmpty()) {
                ctx.state().setPendingDecision(
                        new PendingDecision("REVIVE_POKEMON", ctx.playerId(), pokemonInDiscard, null));
            }
        });

        // Silver Bangle (bw10-88, Pokémon Tool): the bearer (excluding Pokémon-EX)
        // does +30 damage to opponent's Active Pokémon-EX (before W/R).
        r.registerPassive("bw10-88", new PassiveEffect() {
            @Override
            public int modifyAttackerBonus(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                boolean bearerIsEx = ctx.getAttacker().getCard() instanceof PokemonCard ac && ac.isEx();
                boolean targetIsEx = ctx.getDefender().getCard() instanceof PokemonCard dc && dc.isEx();
                return (!bearerIsEx && targetIsEx) ? 30 : 0;
            }
        });
    }
}
