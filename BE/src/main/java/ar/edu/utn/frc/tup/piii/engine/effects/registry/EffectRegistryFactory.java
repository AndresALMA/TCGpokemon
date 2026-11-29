package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.AbilityContext;
import ar.edu.utn.frc.tup.piii.engine.effects.AbilityStrategy;
import ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.TrainerPrimitives;
import ar.edu.utn.frc.tup.piii.engine.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;

import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;

/** Builds and wires all card effects via the {@link CardEffectModule} registry. */
public final class EffectRegistryFactory {

    private EffectRegistryFactory() {}

    private static final java.util.List<CardEffectModule> MODULES = java.util.List.of(
            new StatusHealCoinModule(),
            new CoreAttacksModule(),
            new EnergyManipulationModule(),
            new SelectionResolveModule(),
            new BenchSpreadModule(),
            new DeckSearchModule(),
            new ConditionalDamageModule(),
            new BatchG14Module(),
            new TrainerSupportModule(),
            new AbilityPassiveModule(),
            new BatchG17Module(),
            new BatchQ20Module(),
            new BatchR11Module(),
            new BatchS6Module(),
            new OverrideG18Module(),
            new BatchG19Module(),
            new BatchG20Module(),
            new BatchG24_26Module(),
            new BatchG27_28Module(),
            new BatchG29_31Module()
    );

    public static EffectRegistry build() {
        EffectRegistry registry = new EffectRegistry();
        MODULES.forEach(m -> m.register(registry));

        // Register remaining groups that were added on develop/head after refactoring
        registerG15(registry);
        registerG16(registry);
        registerG20ClusterA(registry);
        registerG21(registry);

        return registry;
    }

    private static void registerG15(EffectRegistry r) {

        // ── REUSE_AS_IS: xy1-26 Delphox (Mystical Fire) and xy1-41 Greninja (Water Shuriken)
        //    are already registered in G6. No engine changes needed.

        // ── xy1-44 Voltorb ── Destiny Burst (H1: onKnockoutByOpponentAttack)
        // When KO'd by opponent's attack: flip coin, if heads put 5 damage counters on the KO'er.
        r.registerPassive("xy1-44", new PassiveEffect() {
            @Override
            public void onKnockoutByOpponentAttack(PokemonInPlay pip, GameState state) {
                boolean heads = new CoinFlipper().flip(state);
                if (heads) {
                    GameState.PlayerState attacker = state.getPlayer1().getPlayerId()
                            .equals(state.getCurrentPlayerId())
                            ? state.getPlayer1() : state.getPlayer2();
                    PokemonInPlay attackerActive = attacker.getActivePokemon();
                    if (attackerActive != null) {
                        attackerActive.setDamageCounters(attackerActive.getDamageCounters() + 5);
                    }
                }
            }
        });

        // ── bw10-20 Suicune ── Safeguard (immuneToAttack: blocks EX attackers)
        r.registerPassive("bw10-20", new PassiveEffect() {
            @Override
            public boolean immuneToAttack(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                return ctx.getAttacker().getCard() instanceof PokemonCard pc && pc.isEx();
            }
        });

        // ── xy1-14 Chesnaught ── Spiky Shield (H-A: afterDamagedByAttack)
        // If this Pokémon is Active and is damaged by opponent's attack: put 3 damage counters on attacker.
        r.registerPassive("xy1-14", new PassiveEffect() {
            @Override
            public void afterDamagedByAttack(PokemonInPlay pip, ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                GameState.PlayerState defenderPlayer = ctx.getState().getPlayer1().getPlayerId()
                        .equals(ctx.getAttackingPlayerId())
                        ? ctx.getState().getPlayer2() : ctx.getState().getPlayer1();
                if (defenderPlayer.getActivePokemon() == pip && ctx.getFinalDamage() > 0) {
                    ctx.getAttacker().setDamageCounters(ctx.getAttacker().getDamageCounters() + 3);
                }
            }
        });

        // ── xy1-95 Slurpuff ── Sweet Veil (H-B: preventsSpecialConditionsFor)
        // Prevent all special conditions on YOUR Pokémon that have any Fairy Energy attached.
        r.registerPassive("xy1-95", new PassiveEffect() {
            @Override
            public boolean preventsSpecialConditionsFor(PokemonInPlay holder, PokemonInPlay target, GameState state) {
                return target.getAttachedEnergies().stream()
                        .anyMatch(e -> e.getName() != null && e.getName().contains("Fairy"));
            }
        });

        // ── bw10-9 Virizion-EX, bw10-96 Virizion-EX (FA) ── Verdant Wind (H-B)
        // Prevent special conditions on YOUR Pokémon that have any Grass Energy attached.
        PassiveEffect verdantWind = new PassiveEffect() {
            @Override
            public boolean preventsSpecialConditionsFor(PokemonInPlay holder, PokemonInPlay target, GameState state) {
                return target.getAttachedEnergies().stream()
                        .anyMatch(e -> e.getName() != null && e.getName().contains("Grass"));
            }
        };
        r.registerPassive("bw10-9", verdantWind);
        r.registerPassive("bw10-96", verdantWind);

        // ── bw10-23 Froslass ── Cursed Glare (H-C: blocksOpponentSpecialEnergyAttach)
        // While Active, opponent can't attach Special Energy from hand.
        // Call site (ActionDispatcher) already checks only when this Pokémon is Active.
        r.registerPassive("bw10-23", new PassiveEffect() {
            @Override
            public boolean blocksOpponentSpecialEnergyAttach() { return true; }
        });

        // ── bw10-49 Machamp ── Badge of Discipline (H-D: ignoresDefenderResistance)
        // While Active, this Pokémon's attacks ignore opponent's Resistance.
        r.registerPassive("bw10-49", new PassiveEffect() {
            @Override
            public boolean ignoresDefenderResistance(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                return true;
            }
        });

        // ── bw10-37 Mesprit ── Mental Shroud (H-E: suppressesAllyWeakness)
        // If both Uxie AND Azelf are anywhere in play, all of your Pokémon have no Weakness.
        r.registerPassive("bw10-37", new PassiveEffect() {
            @Override
            public boolean suppressesAllyWeakness(PokemonInPlay holder, PokemonInPlay target, GameState state) {
                boolean uxiePresent = isPokemonNameInPlay(state, "Uxie");
                boolean azelfPresent = isPokemonNameInPlay(state, "Azelf");
                return uxiePresent && azelfPresent;
            }
        });

        // ── bw10-60 Jirachi-EX, bw10-98 Jirachi-EX (FA) ── Stellar Guidance (H-F: onBenchPlayed)
        // When played to Bench, search deck for a Supporter → hand + shuffle.
        PassiveEffect stellarGuidance = new PassiveEffect() {
            @Override
            public void onBenchPlayed(PokemonInPlay pip, GameState state, GameEventPublisher pub) {
                GameState.PlayerState player = findPlayerOf(state, pip);
                java.util.List<String> supporters = player.getDeck().stream()
                        .filter(c -> c instanceof TrainerCard tc
                                && tc.getTrainerType() == TrainerType.SUPPORTER)
                        .map(Card::getId)
                        .toList();
                if (!supporters.isEmpty()) {
                    state.setPendingDecision(
                            new PendingDecision("SEARCH_SUPPORTER", player.getPlayerId(), supporters, null));
                }
            }
        };
        r.registerPassive("bw10-60", stellarGuidance);
        r.registerPassive("bw10-98", stellarGuidance);

        // ── bw10-64 Salamence ── Breakwing (H-G: onEvolvePlayed)
        // When evolved into, opponent discards all Pokémon Tools from their Pokémon.
        r.registerPassive("bw10-64", new PassiveEffect() {
            @Override
            public void onEvolvePlayed(PokemonInPlay pip, GameState state, GameEventPublisher pub) {
                GameState.PlayerState owner = findPlayerOf(state, pip);
                GameState.PlayerState opponent = owner == state.getPlayer1()
                        ? state.getPlayer2() : state.getPlayer1();
                Stream.concat(Stream.of(opponent.getActivePokemon()), opponent.getBench().stream())
                        .filter(Objects::nonNull)
                        .forEach(p -> {
                            opponent.getDiscardPile().addAll(p.getAttachedTools());
                            p.getAttachedTools().clear();
                        });
            }
        });

        // ── bw10-3 Lileep, bw10-27 Tirtouga, bw10-53 Archen ── Prehistoric Call (once-per-turn ability)
        // Put all cards from your discard pile on the bottom of your deck (engine appends to end = bottom).
        AbilityStrategy prehistoricCall = new AbilityStrategy() {
            @Override
            public void apply(AbilityContext ctx) {
                GameState.PlayerState player = ctx.currentPlayer();
                player.getDeck().addAll(player.getDiscardPile());
                player.getDiscardPile().clear();
            }
        };
        r.registerAbility("bw10-3",  prehistoricCall);
        r.registerAbility("bw10-27", prehistoricCall);
        r.registerAbility("bw10-53", prehistoricCall);

        // ── bw10-2 Masquerain ── Tool Reversal (once-per-turn ability)
        // Return a Pokémon Tool attached to one of YOUR Pokémon to your hand.
        r.registerAbility("bw10-2", ctx -> {
            GameState.PlayerState player = ctx.currentPlayer();
            Integer idx = ctx.targetBenchIndex();
            PokemonInPlay target = (idx == null || idx < 0)
                    ? player.getActivePokemon()
                    : player.getBench().get(idx);
            if (target == null || target.getAttachedTool() == null) {
                throw new RuleViolationException("No Tool attached to target Pokémon");
            }
            player.getHand().add(target.getAttachedTool());
            target.setAttachedTool(null);
        });
    }

    private static void registerG16(EffectRegistry r) {

        // Minimal marker passive for EX/complex-attack cards requiring a registry presence check.
        PassiveEffect ruleBoxMarker = new PassiveEffect() {};

        // ── Stance Change (Aegislash xy1-85 Shield Form, xy1-86 Blade Form) ──
        // Once per turn: swap this Aegislash with a Benched Aegislash.
        AbilityStrategy stanceChange = ctx -> {
            GameState.PlayerState player = ctx.currentPlayer();
            PokemonInPlay active = player.getActivePokemon();
            if (!(active.getCard() instanceof PokemonCard pc) || !"Aegislash".equals(pc.getName())) {
                throw new RuleViolationException("Stance Change requires Aegislash as Active Pokémon");
            }
            PokemonInPlay benchAeg = player.getBench().stream()
                    .filter(pip -> pip.getCard() instanceof PokemonCard bpc
                            && "Aegislash".equals(bpc.getName()))
                    .findFirst()
                    .orElseThrow(() -> new RuleViolationException("No Aegislash on Bench for Stance Change"));
            player.getBench().remove(benchAeg);
            player.getBench().add(active);
            player.setActivePokemon(benchAeg);
        };
        r.registerAbility("xy1-85", stanceChange);
        r.registerAbility("xy1-86", stanceChange);

        // ── Aegislash attacks ──
        // Shadow Bullet (xy1-85 Shield Form): 60 + 30 to one bench slot (P-2)
        r.registerAttack("xy1-85", "Shadow Bullet",
                rider(ctx -> Primitives.damageSingleBenchTarget(ctx, 30)));
        // Phantom Force (xy1-86 Blade Form): ignores Weakness and Resistance
        r.registerAttack("xy1-86", "Phantom Force",
                modifier(ctx -> ctx.setIgnoreWeaknessResistance(true)));

        // ── M Venusaur-EX xy1-104 (full art) ── Crisis Vine ──
        // Crisis Vine already on xy1-2; replicate to full art.
        r.registerAttack("xy1-104", "Crisis Vine", rider(ctx -> {
            Primitives.paralyze(ctx);
            Primitives.poison(ctx);
        }));

        // ── M Blastoise-EX xy1-30 ── Hydro Bombardment ──
        // 120 + 20 to 2 opponent bench slots (P-3)
        r.registerAttack("xy1-30", "Hydro Bombardment",
                rider(ctx -> Primitives.damageTwoBenchTargets(ctx, 20)));

        // ── Blastoise-EX xy1-29, xy1-142 ── Hydro Pump ──
        // +30 per excess Water Energy beyond 3 (P-1)
        AttackEffect hydroPump = modifier(ctx ->
                Primitives.damagePerExcessEnergyOfType(ctx, EnergyType.BASIC_WATER, 3, 30));
        r.registerAttack("xy1-29",  "Hydro Pump", hydroPump);
        r.registerAttack("xy1-142", "Hydro Pump", hydroPump);

        // ── Emolga-EX xy1-46, xy1-143 ── Flying Circus ──
        // 20 damage to 2 opponent bench slots (P-3)
        AttackEffect flyingCircus = rider(ctx -> Primitives.damageTwoBenchTargets(ctx, 20));
        r.registerAttack("xy1-46",  "Flying Circus", flyingCircus);
        r.registerAttack("xy1-143", "Flying Circus", flyingCircus);

        // ── Dialga-EX bw10-65, bw10-99 ──
        r.registerPassive("bw10-65", ruleBoxMarker);
        r.registerPassive("bw10-99", ruleBoxMarker);
        // Chrono Wind: deal damage + lock opponent's Stadium next turn (P-6)
        AttackEffect chronoWind = rider(Primitives::lockOpponentStadiumNextTurn);
        r.registerAttack("bw10-65", "Chrono Wind", chronoWind);
        r.registerAttack("bw10-99", "Chrono Wind", chronoWind);
        // Full Metal Impact: 150 + this Pokémon can't use Full Metal Impact next turn (P-7)
        AttackEffect fullMetalImpact = rider(Primitives::lockThisAttackNextTurn);
        r.registerAttack("bw10-65", "Full Metal Impact", fullMetalImpact);
        r.registerAttack("bw10-99", "Full Metal Impact", fullMetalImpact);

        // ── Palkia-EX bw10-66, bw10-100 ──
        r.registerPassive("bw10-66", ruleBoxMarker);
        r.registerPassive("bw10-100", ruleBoxMarker);
        // Suction Cup: force opponent bench switch (P-4)
        AttackEffect suctionCup = rider(Primitives::forceOpponentBenchSwitch);
        r.registerAttack("bw10-66",  "Suction Cup", suctionCup);
        r.registerAttack("bw10-100", "Suction Cup", suctionCup);
        // Space Beacon: return 2 Water Energy from self to hand (P-5)
        AttackEffect spaceBeacon = rider(ctx ->
                Primitives.returnEnergiesOfTypeToHand(ctx, EnergyType.BASIC_WATER, 2));
        r.registerAttack("bw10-66",  "Space Beacon", spaceBeacon);
        r.registerAttack("bw10-100", "Space Beacon", spaceBeacon);

        // ── Iris bw10-81, bw10-101 ──
        // Supporter: +10 damage per opponent Prize card taken, for the rest of the turn (P-8)
        ar.edu.utn.frc.tup.piii.engine.effects.TrainerEffectStrategy iris =
                ctx -> ctx.currentPlayer().setBonusDamagePerOpponentPrizeTaken(10);
        r.registerTrainer("bw10-81", iris);
        r.registerTrainer("bw10-101", iris);

        // ── Swellow xy1-103 ── Drive Off ──
        // Force opponent bench switch (P-4); passive marker for registry presence.
        r.registerPassive("xy1-103", ruleBoxMarker);
        r.registerAttack("xy1-103", "Drive Off", rider(Primitives::forceOpponentBenchSwitch));

        // ── Genesect-EX bw10-11, bw10-97 ── Red Signal ──
        // Force opponent bench switch (P-4); promotes both cards from IN_REVIEW.
        r.registerPassive("bw10-11", ruleBoxMarker);
        r.registerPassive("bw10-97", ruleBoxMarker);
        r.registerAttack("bw10-11", "Red Signal", rider(Primitives::forceOpponentBenchSwitch));
        r.registerAttack("bw10-97", "Red Signal", rider(Primitives::forceOpponentBenchSwitch));
    }

    private static void registerG20ClusterA(EffectRegistry r) {

        // sv3pt5-9 Blastoise ex — Solid Shell: takes 30 less damage from attacks (after W/R)
        r.registerPassive("sv3pt5-9", new PassiveEffect() {
            @Override
            public int modifyIncomingDamage(int damage,
                    ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                return Math.max(0, damage - 30);
            }
        });

        // sv3pt5-9 Blastoise ex — Twin Cannons: discard up to 2 Basic Water Energy from hand,
        // 140 damage for each card discarded this way (auto-selected, see primitive doc)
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

        // sv3pt5-87 Dewgong — Dual Splash: 50 damage to 2 of the opponent's Benched Pokémon
        // (no W/R for Bench). Targets arrive via attackTargetBenchIndex / attackSecondTargetBenchIndex.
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
    }

    private static void registerG21(EffectRegistry r) {

        // sv3pt5-71 Victreebel — Slow-Acting Acid: at the end of the opponent's next turn,
        // put 12 damage counters on the Defending Pokémon. Spit Up is vanilla (no effect entry).
        r.registerAttack("sv3pt5-71", "Slow-Acting Acid",
                rider(ctx -> Primitives.delayedDamageCountersOnDefenderEndOfNextTurn(ctx, 12)));
    }
}
