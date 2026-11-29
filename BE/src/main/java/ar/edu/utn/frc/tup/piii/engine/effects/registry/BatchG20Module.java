package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import java.util.Objects;
import java.util.stream.Stream;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Group 20+G20ClusterA+G21: Batch 13 — interactive selections, structural extensions, sv3pt5 closure. */
class BatchG20Module implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // ── registerG20 body ──────────────────────────────────────────────────

        // xy1-11 Simisage: Torment — choose 1 of the opponent's Active Pokémon's attacks; it
        // can't use that attack during the opponent's next turn.
        r.registerAttack("xy1-11", "Torment", rider(Primitives::blockChosenDefenderAttackNextTurn));

        // xy1-17 Vivillon: Conversion Powder — choose Asleep or Poisoned (upfront selection).
        r.registerAttack("xy1-17", "Conversion Powder", rider(Primitives::applyChosenStatusCondition));

        // xy1-17 Vivillon: Colorful Wind — +30 per different type of basic Energy attached to self.
        r.registerAttack("xy1-17", "Colorful Wind",
                modifier(ctx -> Primitives.bonusDamagePerDistinctBasicEnergyType(ctx, 30)));

        // xy1-19 Gogoat: Lead — search deck for up to 2 Supporters → hand (pending chain).
        r.registerAttack("xy1-19", "Lead",
                rider(ctx -> Primitives.searchDeckForUpToNSupportersToHand(ctx, 2)));

        // xy1-19 Gogoat: Charge Dash — you may do +20; if you do, 20 damage to self.
        r.registerAttack("xy1-19", "Charge Dash", both(
                ctx -> Primitives.optionalBoostBonus(ctx, 20),
                ctx -> Primitives.optionalBoostSelfDamage(ctx, 20)));

        // xy1-25 Braixen: Clairvoyant Eye — look at the top 3 cards of your deck, put them back
        // in any order (pending reorder chain).
        r.registerAttack("xy1-25", "Clairvoyant Eye",
                rider(ctx -> Primitives.reorderTopNOfDeck(ctx, 3)));

        // xy1-35 Lapras: Seafaring — flip 3; per heads, attach a Water Energy from the discard
        // pile to Benched Pokémon in any way you like (pending two-phase chain).
        r.registerAttack("xy1-35", "Seafaring",
                rider(ctx -> Primitives.flipNAttachWaterFromDiscardToBench(ctx, 3)));

        // xy1-35 Lapras: Hydro Pump — +20 per Water Energy attached to this Pokémon.
        r.registerAttack("xy1-35", "Hydro Pump",
                modifier(ctx -> ctx.addBonusDamage(20 * Primitives.countTypedEnergies(ctx, "Water"))));

        // xy1-48 Arbok: Gastro Acid — the Defending Pokémon has no Abilities until the end of
        // your next turn.
        r.registerAttack("xy1-48", "Gastro Acid", rider(Primitives::suppressDefenderAbilities));

        // xy1-58 Diglett: Mine — look at the opponent's top deck card; you may have them shuffle.
        r.registerAttack("xy1-58", "Mine", rider(Primitives::revealOpponentTopCardOptionalShuffle));

        // bw10-4 Cradily: Lifesplosion — per Energy attached, search deck for a Stage 2 → Bench.
        r.registerAttack("bw10-4", "Lifesplosion",
                rider(Primitives::searchStage2ToBenchPerAttachedEnergy));

        // bw10-4 Cradily: Spiral Drain — heal 20 from this Pokémon.
        r.registerAttack("bw10-4", "Spiral Drain", rider(ctx -> Primitives.healSelf(ctx, 20)));

        // bw10-8 Accelgor: Retribution — if an Escavalier of yours was KO'd by an opponent's
        // attack during their last turn, all Energy attached to the Defending Pokémon goes to
        // the opponent's hand.
        r.registerAttack("bw10-8", "Retribution",
                rider(ctx -> Primitives.returnDefenderEnergiesToHandIfNamedKoedLastTurn(ctx, "Escavalier")));

        // bw10-8 Accelgor: Signal Beam — the Defending Pokémon is now Confused.
        r.registerAttack("bw10-8", "Signal Beam", rider(Primitives::confuse));

        // bw10-28 Carracosta: Fossil Clutch — you may discard an Item with "Fossil" in its name
        // from your hand; if you do, +50.
        r.registerAttack("bw10-28", "Fossil Clutch",
                modifier(ctx -> Primitives.optionalDiscardFossilItemBonus(ctx, 50)));

        // bw10-33 Eelektross: Crush and Burn — discard as many Energy attached to your Pokémon
        // as you like; 30 × discarded.
        r.registerAttack("bw10-33", "Crush and Burn",
                modifier(ctx -> Primitives.discardSelectedOwnEnergiesTimesDamage(ctx, 30)));

        // bw10-33 Eelektross: Thunder Tempest — flip 4 coins; 50 × heads.
        r.registerAttack("bw10-33", "Thunder Tempest",
                modifier(ctx -> Primitives.overrideBaseDamage(ctx, 50 * Primitives.flipNHeads(ctx, 4))));

        // bw10-35 Drifblim: Drifting Balloon — attacks cost Colorless less per opponent Team
        // Plasma Pokémon in play.
        r.registerPassive("bw10-35", new PassiveEffect() {
            @Override
            public int attackCostColorlessDiscount(PokemonInPlay self, GameState state) {
                GameState.PlayerState owner = findPlayerOf(state, self);
                GameState.PlayerState opponent = owner == state.getPlayer1()
                        ? state.getPlayer2() : state.getPlayer1();
                return (int) Stream.concat(
                                Stream.of(opponent.getActivePokemon()), opponent.getBench().stream())
                        .filter(Objects::nonNull)
                        .filter(pip -> Primitives.isTeamPlasmaCard(pip.getCard()))
                        .count();
            }
        });

        // bw10-35 Drifblim: Derail — discard a Special Energy attached to the Defending Pokémon.
        r.registerAttack("bw10-35", "Derail", rider(Primitives::discardSpecialEnergyFromDefender));

        // bw10-36 Uxie: Psypower — put 3 damage counters on the opponent's Pokémon in any way.
        r.registerAttack("bw10-36", "Psypower",
                rider(ctx -> Primitives.distributeCountersBySelectedTokens(ctx, 3)));

        // bw10-38 Azelf: Trading Places — switch this Pokémon with 1 of your Benched Pokémon.
        r.registerAttack("bw10-38", "Trading Places", rider(Primitives::selfSwitchWithBench));

        // bw10-38 Azelf: Psyjamming — move the opponent's Special Energy between their Pokémon.
        r.registerAttack("bw10-38", "Psyjamming",
                rider(Primitives::moveOpponentSpecialEnergiesBySelectedPairs));

        // bw10-41 Sigilyph: Toolbox — may have up to 4 Pokémon Tool cards attached.
        r.registerPassive("bw10-41", new PassiveEffect() {
            @Override
            public int maxToolsAllowed() {
                return 4;
            }
        });

        // bw10-102 Exeggcute: Propagation — once during your turn, if this Pokémon is in your
        // discard pile, put it into your hand.
        r.registerAbility("bw10-102",
                new ar.edu.utn.frc.tup.piii.engine.actions.DiscardAbilityMarker() {
            @Override
            public void apply(ar.edu.utn.frc.tup.piii.engine.effects.AbilityContext ctx) {
                GameState.PlayerState player = ctx.currentPlayer();
                ar.edu.utn.frc.tup.piii.models.Card self = ctx.source().getCard();
                if (!player.getDiscardPile().remove(self)) {
                    throw new ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException(
                            "Propagation: this Exeggcute is not in the discard pile");
                }
                player.getHand().add(self);
            }
        });

        // ── registerG20ClusterA body ──────────────────────────────────────────

        // sv3pt5-9 Blastoise ex — Solid Shell: takes 30 less damage from attacks (after W/R)
        r.registerPassive("sv3pt5-9", new PassiveEffect() {
            @Override
            public int modifyIncomingDamage(int damage,
                    ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                return Math.max(0, damage - 30);
            }
        });

        // sv3pt5-9 Blastoise ex — Twin Cannons: discard up to 2 Basic Water Energy from hand,
        // 140 damage for each card discarded this way.
        r.registerAttack("sv3pt5-9", "Twin Cannons", modifier(ctx ->
                Primitives.discardBasicTypedEnergyFromHandForDamage(ctx, "Water", 2, 140)));

        // sv3pt5-80 Slowbro — Big Yawn: both Active Pokémon are now Asleep
        r.registerAttack("sv3pt5-80", "Big Yawn", rider(ctx -> {
            Primitives.sleep(ctx);
            Primitives.sleepSelf(ctx);
        }));

        // sv3pt5-80 Slowbro — Laid-Back Tackle: does nothing if this Pokémon evolved this turn
        r.registerAttack("sv3pt5-80", "Laid-Back Tackle",
                modifier(Primitives::doNothingIfSelfEvolvedThisTurn));

        // sv3pt5-87 Dewgong — Dual Splash: 50 damage to 2 of the opponent's Benched Pokémon.
        r.registerAttack("sv3pt5-87", "Dual Splash",
                rider(ctx -> Primitives.damageTwoBenchTargets(ctx, 50)));

        // sv3pt5-111 Rhyhorn — Push Down: switch out the opponent's Active Pokémon to the Bench
        r.registerAttack("sv3pt5-111", "Push Down", rider(Primitives::forceOpponentBenchSwitch));

        // ── Cluster B: cost surcharges + typed deck search ───────────────────

        // sv3pt5-88 Grimer — Gummy Press: defender's Retreat Cost is 1 Colorless more next turn
        r.registerAttack("sv3pt5-88", "Gummy Press",
                rider(ctx -> Primitives.increaseDefenderRetreatCostNextTurn(ctx, 1)));

        // sv3pt5-89 Muk — Sticky Jail: defender's attacks AND Retreat Cost are 1 Colorless more next turn
        r.registerAttack("sv3pt5-89", "Sticky Jail", rider(ctx -> {
            Primitives.increaseDefenderAttackCostNextTurn(ctx, 1);
            Primitives.increaseDefenderRetreatCostNextTurn(ctx, 1);
        }));

        // sv3pt5-133 Eevee — Colorful Friends: search deck for up to 3 Pokémon of different types to hand
        r.registerAttack("sv3pt5-133", "Colorful Friends",
                rider(ctx -> Primitives.searchDeckForPokemonOfDistinctTypesToHand(ctx, 3)));

        // ── registerG21 body ──────────────────────────────────────────────────

        // sv3pt5-71 Victreebel — Slow-Acting Acid: at the end of the opponent's next turn,
        // put 12 damage counters on the Defending Pokémon.
        r.registerAttack("sv3pt5-71", "Slow-Acting Acid",
                rider(ctx -> Primitives.delayedDamageCountersOnDefenderEndOfNextTurn(ctx, 12)));
    }
}
