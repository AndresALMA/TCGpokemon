package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.TrainerPrimitives;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/** Group 13: Batch 03 — status, search/heal attacks + missing Trainer effects. */
class ConditionalDamageModule implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // Clamp Crush (xy1-32 Cloyster): flip; if heads → Paralyze AND discard 1 Energy from defender
        r.registerAttack("xy1-32", "Clamp Crush", rider(ctx ->
            Primitives.ifHeads(ctx, () -> {
                Primitives.paralyze(ctx);
                GameState.PlayerState opp = Primitives.defendingPlayer(ctx);
                TrainerPrimitives.discardOneEnergyFrom(opp, ctx.getDefender());
            })
        ));

        // Wake-Up Slap (xy1-67 Conkeldurr): if defender has any special condition → +60 bonus,
        // then remove ALL special conditions from defender regardless of bonus applied
        r.registerAttack("xy1-67", "Wake-Up Slap", modifier(ctx -> {
            if (ctx.getDefender().getStatusConditions().hasAnyCondition()) {
                ctx.addBonusDamage(60);
                ctx.getDefender().getStatusConditions().clearAll();
            }
        }));

        // Mental Trash (xy1-76 Malamar): opponent flips 4 coins, discards 1 card for each tails
        r.registerAttack("xy1-76", "Mental Trash", rider(ctx -> {
            int heads = Primitives.flipNHeads(ctx, 4);
            int tails = 4 - heads;
            for (int i = 0; i < tails; i++) {
                Primitives.discardRandomOpponentHand(ctx);
            }
        }));

        // Metal Wallop (xy1-82 Bisharp): during your next turn this Pokémon's Metal Wallop does +40
        r.registerAttack("xy1-82", "Metal Wallop", rider(ctx -> Primitives.selfAttackBoostNextTurn(ctx, 40)));

        // Energy Salon (xy1-105 Delcatty): search deck for 1 of each of up to 3 different basic
        // Energy types → hand + shuffle.
        r.registerAttack("xy1-105", "Energy Salon", rider(ctx -> {
            GameState.PlayerState p = Primitives.attackingPlayer(ctx);
            Set<String> typesCollected = new HashSet<>();
            java.util.List<Card> toAdd = new java.util.ArrayList<>();
            Iterator<Card> it = p.getDeck().iterator();
            while (it.hasNext() && typesCollected.size() < 3) {
                Card c = it.next();
                if (isBasicEnergy(c) && typesCollected.add(c.getName())) {
                    toAdd.add(c);
                    it.remove();
                }
            }
            p.getHand().addAll(toAdd);
            shufflePlayerDeck(p, ctx.getState());
        }));

        // Pheromotion (xy1-9 Illumise): search deck for Grass-type Pokémon (up to 4) → hand + shuffle.
        r.registerAttack("xy1-9", "Pheromotion", rider(ctx -> {
            GameState.PlayerState p = Primitives.attackingPlayer(ctx);
            java.util.List<Card> toAdd = new java.util.ArrayList<>();
            Iterator<Card> it = p.getDeck().iterator();
            while (it.hasNext() && toAdd.size() < 4) {
                Card c = it.next();
                if (c instanceof PokemonCard pk
                        && pk.getTypes() != null
                        && pk.getTypes().stream().anyMatch(t -> "Grass".equalsIgnoreCase(t))) {
                    toAdd.add(c);
                    it.remove();
                }
            }
            p.getHand().addAll(toAdd);
            shufflePlayerDeck(p, ctx.getState());
        }));

        // Hypno Headbutt (xy1-107 Bibarel): always applies self-sleep + +30 bonus.
        r.registerAttack("xy1-107", "Hypno Headbutt", modifier(ctx -> {
            ctx.addBonusDamage(30);
            Primitives.sleepSelf(ctx);
        }));

        // Master Ball (bw10-94, ACE SPEC Item): search deck for any Pokémon → hand + shuffle.
        r.registerTrainer("bw10-94", ctx -> {
            java.util.List<String> pokemonOptions = ctx.currentPlayer().getDeck().stream()
                    .filter(c -> c instanceof PokemonCard)
                    .map(Card::getId)
                    .toList();
            ctx.state().setPendingDecision(
                    new PendingDecision("SEARCH_POKEMON", ctx.playerId(), pokemonOptions, null));
        });

        // Scoop Up Cyclone (bw10-95, ACE SPEC Item): put 1 of your Pokémon and all attached
        // cards into your hand; damage counters are removed.
        r.registerTrainer("bw10-95", ctx -> {
            GameState.PlayerState p = ctx.currentPlayer();
            PokemonInPlay target = TrainerPrimitives.resolveOwnTarget(ctx);
            // Return attached energies and tool to hand
            p.getHand().addAll(target.getAttachedEnergies());
            target.getAttachedEnergies().clear();
            p.getHand().addAll(target.getAttachedTools());
            target.getAttachedTools().clear();
            // Return the Pokémon itself to hand (card only — counters discarded)
            p.getHand().add(target.getCard());
            // Remove from play
            if (target == p.getActivePokemon()) {
                p.setActivePokemon(null);
            } else {
                p.getBench().remove(target);
            }
        });
    }
}
