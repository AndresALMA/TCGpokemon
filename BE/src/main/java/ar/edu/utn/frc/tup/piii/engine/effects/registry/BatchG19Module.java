package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.AbilityStrategy;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.TrainerPrimitives;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Objects;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Group 19: Batch 12 — special energy and Aromatisse. */
class BatchG19Module implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // bw10-48 Machoke: Last-Chance Chop — +70 if this Pokémon's remaining HP is exactly 10
        r.registerAttack("bw10-48", "Last-Chance Chop",
                modifier(ctx -> Primitives.bonusDamageIfSelfRemainingHpIs(ctx, 10, 70)));

        // bw10-51 Throh: Freestyle Strike — flip 2 coins, 30 damage × heads
        r.registerAttack("bw10-51", "Freestyle Strike",
                modifier(ctx -> Primitives.overrideBaseDamage(ctx, 30 * Primitives.flipNHeads(ctx, 2))));

        // bw10-51 Throh: Shoulder Throw — 80 minus 20 for each Colorless in the defender's Retreat Cost
        r.registerAttack("bw10-51", "Shoulder Throw",
                modifier(ctx -> Primitives.minusDamagePerDefenderRetreatCost(ctx, 80, 20)));

        // bw10-54 Archeops: Acrobatics — flip 2 coins, +20 for each heads
        r.registerAttack("bw10-54", "Acrobatics",
                modifier(ctx -> ctx.addBonusDamage(20 * Primitives.flipNHeads(ctx, 2))));

        // bw10-54 Archeops: Swift Dive — base damage becomes 50 if this Pokémon's remaining HP ≤ 50
        r.registerAttack("bw10-54", "Swift Dive",
                modifier(ctx -> Primitives.overrideBaseDamageIfSelfRemainingHpAtMost(ctx, 50, 50)));

        // bw10-70 Druddigon: Big Swing — flip 2 coins; if either is tails, this attack does nothing
        r.registerAttack("bw10-70", "Big Swing",
                modifier(ctx -> Primitives.flipNAllHeadsOrNothing(ctx, 2)));

        // bw10-70 Druddigon: Shred — damage isn't affected by any effects on the Defending Pokémon
        r.registerAttack("bw10-70", "Shred",
                modifier(ctx -> ctx.setPiercing(true)));

        // bw10-46 Golurk: Iron Fist of Justice — does nothing if you have any Team Plasma Pokémon in play
        r.registerAttack("bw10-46", "Iron Fist of Justice",
                modifier(Primitives::doNothingIfOwnTeamPlasmaInPlay));

        // bw10-46 Golurk: Shadow Punch — damage isn't affected by Resistance
        r.registerAttack("bw10-46", "Shadow Punch",
                modifier(Primitives::ignoreResistance));

        // bw10-69 Haxorus: Dragonaxe — 40 damage × Metal Energy attached to this Pokémon
        r.registerAttack("bw10-69", "Dragonaxe",
                modifier(ctx -> Primitives.overrideBaseDamage(ctx,
                        40 * Primitives.countTypedEnergies(ctx, "Metal"))));

        // bw10-69 Haxorus: Strike of the Champion — KO if defender is Team Plasma, else nothing
        r.registerAttack("bw10-69", "Strike of the Champion",
                rider(Primitives::knockOutDefenderIfTeamPlasma));

        // bw10-67 Axew: Strong Bond — search deck for a Supporter named Iris into hand
        r.registerAttack("bw10-67", "Strong Bond",
                rider(ctx -> Primitives.searchDeckForNamedSupporterToHand(ctx, "Iris")));

        // bw10-42 Solosis: Hide — flip a coin; if heads, prevent all effects of attacks,
        // including damage, done to this Pokémon next turn
        r.registerAttack("bw10-42", "Hide",
                rider(Primitives::preventAllDamageOnSelfNextTurnOnHeads));

        // xy1-57 Gourgeist: Spirit Scream — damage counters on both Actives until each has 10 HP left
        r.registerAttack("xy1-57", "Spirit Scream",
                rider(Primitives::setBothActivesRemainingHpTo10));

        // ── Cluster B (deterministic subset) ─────────────────────────────────

        // bw10-13 Volcarona: Solar Transporter — reveal top 5, Team Plasma cards to hand, rest discarded
        r.registerAttack("bw10-13", "Solar Transporter",
                rider(ctx -> Primitives.revealTopNTakeTeamPlasmaToHand(ctx, 5)));

        // bw10-13 Volcarona: Leech Life — heal the same amount of damage dealt
        r.registerAttack("bw10-13", "Leech Life",
                rider(Primitives::healSelfEqualToDamageDealt));

        // bw10-24 Relicanth: Fossil Hunt — 2 "Fossil" Item cards from discard to hand
        r.registerAttack("bw10-24", "Fossil Hunt",
                rider(ctx -> Primitives.retrieveNFossilItemsFromDiscard(ctx, 2)));

        // bw10-22 Glalie: Powder Snow — defender Asleep
        r.registerAttack("bw10-22", "Powder Snow", rider(Primitives::sleep));

        // bw10-22 Glalie: Reflect Energy — move a Water Energy from this Pokémon to 1 Benched
        r.registerAttack("bw10-22", "Reflect Energy",
                rider(ctx -> Primitives.moveTypedEnergyFromSelfToBenchTarget(ctx, "Water")));

        // xy1-38 Simipour: Recycle — choose a card in your discard pile, put it on top of your deck
        // (reuses the REVIVE_POKEMON pending-decision resolution: discard → top of deck)
        r.registerAttack("xy1-38", "Recycle", rider(ctx -> {
            java.util.List<String> options = Primitives.attackingPlayer(ctx).getDiscardPile().stream()
                    .map(Card::getId)
                    .filter(Objects::nonNull)
                    .toList();
            if (!options.isEmpty()) {
                ctx.getState().setPendingDecision(new PendingDecision(
                        "REVIVE_POKEMON", ctx.getAttackingPlayerId(), options, null));
            }
        }));

        // ── Cluster C: Trainers ──────────────────────────────────────────────

        // bw10-80 Energy Retrieval: put 2 basic Energy cards from discard into hand
        r.registerTrainer("bw10-80", ctx -> {
            GameState.PlayerState p = ctx.currentPlayer();
            int moved = 0;
            Iterator<Card> it = p.getDiscardPile().iterator();
            while (it.hasNext() && moved < 2) {
                Card c = it.next();
                if (TrainerPrimitives.isBasicEnergy(c)) {
                    it.remove();
                    p.getHand().add(c);
                    moved++;
                }
            }
        });

        // bw10-78 Caitlin: put chosen hand cards on the bottom of the deck, then draw that many.
        // The chosen hand indices arrive in ctx.discardIndices().
        r.registerTrainer("bw10-78", ctx -> {
            GameState.PlayerState p = ctx.currentPlayer();
            java.util.List<Integer> chosen = ctx.discardIndices();
            if (chosen == null || chosen.isEmpty()) return;
            java.util.List<Card> toBottom = new java.util.ArrayList<>();
            java.util.List<Integer> sorted = new java.util.ArrayList<>(new HashSet<>(chosen));
            sorted.sort(java.util.Comparator.reverseOrder());
            for (int idx : sorted) {
                if (idx < 0 || idx >= p.getHand().size()) {
                    throw new RuleViolationException("Invalid hand index for Caitlin: " + idx);
                }
                toBottom.add(0, p.getHand().remove(idx));
            }
            p.getDeck().addAll(toBottom); // deck bottom = end of list
            TrainerPrimitives.drawCards(p, toBottom.size());
        });

        // bw10-79 / bw10-82 / bw10-87 Fossils: look at the bottom 7 cards of your deck; you may
        // reveal the named Pokémon there and put it onto your Bench; shuffle the rest back.
        r.registerTrainer("bw10-79", ctx -> fossilBottomSearch(ctx, "Tirtouga"));
        r.registerTrainer("bw10-82", ctx -> fossilBottomSearch(ctx, "Archen"));
        r.registerTrainer("bw10-87", ctx -> fossilBottomSearch(ctx, "Lileep"));

        // bw10-85 / bw10-105 Rare Candy: evolve a Basic in play directly into a Stage 2 from hand.
        // Hand index of the Stage 2 card arrives as the first element of ctx.discardIndices().
        ar.edu.utn.frc.tup.piii.engine.effects.TrainerEffectStrategy rareCandy = ctx -> {
            GameState.PlayerState p = ctx.currentPlayer();
            if (!p.isHasPlayedFirstTurn()) {
                throw new RuleViolationException("Rare Candy cannot be used during your first turn");
            }
            PokemonInPlay target = ctx.targetOwnPokemon();
            if (!(target.getCard() instanceof PokemonCard basic)
                    || (basic.getStage() != null
                        && basic.getStage() != ar.edu.utn.frc.tup.piii.engine.enums.CardStage.BASIC)) {
                throw new RuleViolationException("Rare Candy target must be a Basic Pokémon");
            }
            if (target.getTurnsInPlay() <= 0) {
                throw new RuleViolationException("Cannot use Rare Candy on a Pokémon put into play this turn");
            }
            java.util.List<Integer> sel = ctx.discardIndices();
            if (sel == null || sel.isEmpty()) {
                throw new RuleViolationException("Rare Candy requires choosing a Stage 2 card in hand");
            }
            int handIdx = sel.get(0);
            if (handIdx < 0 || handIdx >= p.getHand().size()) {
                throw new RuleViolationException("Invalid hand index for Rare Candy: " + handIdx);
            }
            if (!(p.getHand().get(handIdx) instanceof PokemonCard stage2)
                    || stage2.getStage() != ar.edu.utn.frc.tup.piii.engine.enums.CardStage.STAGE_2) {
                throw new RuleViolationException("Selected card is not a Stage 2 Pokémon");
            }
            if (!stage2EvolvesFromBasic(ctx.state(), stage2, basic.getName())) {
                throw new RuleViolationException(
                        "Selected Stage 2 does not evolve from " + basic.getName());
            }
            p.getHand().remove(handIdx);
            target.setCard(stage2);
            target.setTurnsInPlay(0);
            target.getStatusConditions().clearAll();
        };
        r.registerTrainer("bw10-85", rareCandy);
        r.registerTrainer("bw10-105", rareCandy);

        // ── Cluster D: repeatable abilities ──────────────────────────────────
        // "As often as you like during your turn" — canUse ignores abilityUsedThisTurn.

        // bw10-16 Blastoise: Deluge — attach a Water Energy from hand to 1 of your Pokémon.
        r.registerAbility("bw10-16", repeatable(ctx -> {
            GameState.PlayerState player = ctx.currentPlayer();
            Card water = player.getHand().stream()
                    .filter(c -> c instanceof EnergyCard
                            && c.getName() != null && c.getName().contains("Water"))
                    .findFirst()
                    .orElseThrow(() -> new RuleViolationException("No Water Energy in hand for Deluge"));
            PokemonInPlay target = ownTarget(player, ctx.targetBenchIndex());
            player.getHand().remove(water);
            target.getAttachedEnergies().add(water);
        }));

        // xy1-93 Aromatisse: Fairy Transfer — move a Fairy Energy between your Pokémon.
        r.registerAbility("xy1-93", repeatable(ctx ->
                moveOwnEnergy(ctx, "Fairy")));

        // bw10-74 Porygon-Z: Plasma Transfer — move a Plasma Energy between your Pokémon.
        r.registerAbility("bw10-74", repeatable(ctx ->
                moveOwnEnergy(ctx, "Plasma")));

        // bw10-104 Dusknoir: Sinister Hand — move 1 damage counter between opponent's Pokémon.
        r.registerAbility("bw10-104", repeatable(ctx -> {
            GameState.PlayerState opp = ctx.opponentPlayer();
            PokemonInPlay from = ownTarget(opp, ctx.targetBenchIndex());
            PokemonInPlay to = ownTarget(opp, ctx.secondTargetBenchIndex());
            if (from == to) {
                throw new RuleViolationException("Sinister Hand requires two different Pokémon");
            }
            if (from.getDamageCounters() <= 0) {
                throw new RuleViolationException("Source Pokémon has no damage counters");
            }
            from.setDamageCounters(from.getDamageCounters() - 1);
            to.setDamageCounters(to.getDamageCounters() + 1);
        }));
    }
}
