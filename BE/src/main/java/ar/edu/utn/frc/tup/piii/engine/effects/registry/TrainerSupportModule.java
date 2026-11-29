package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.AbilityContext;
import ar.edu.utn.frc.tup.piii.engine.effects.AbilityStrategy;
import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.TrainerPrimitives;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

import java.util.Objects;
import java.util.stream.Stream;

/** Group 15: Batch 05 — Abilities, Prevention, Immunity, Triggered Effects. */
class TrainerSupportModule implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // ── xy1-44 Voltorb — Destiny Burst (H1: onKnockoutByOpponentAttack)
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

        // ── bw10-20 Suicune — Safeguard (immuneToAttack: blocks EX attackers)
        r.registerPassive("bw10-20", new PassiveEffect() {
            @Override
            public boolean immuneToAttack(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                return ctx.getAttacker().getCard() instanceof ar.edu.utn.frc.tup.piii.models.PokemonCard pc && pc.isEx();
            }
        });

        // ── xy1-14 Chesnaught — Spiky Shield (H-A: afterDamagedByAttack)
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

        // ── xy1-95 Slurpuff — Sweet Veil (H-B: preventsSpecialConditionsFor)
        r.registerPassive("xy1-95", new PassiveEffect() {
            @Override
            public boolean preventsSpecialConditionsFor(PokemonInPlay holder, PokemonInPlay target, GameState state) {
                return target.getAttachedEnergies().stream()
                        .anyMatch(e -> e.getName() != null && e.getName().contains("Fairy"));
            }
        });

        // ── bw10-9 Virizion-EX, bw10-96 Virizion-EX (FA) — Verdant Wind (H-B)
        PassiveEffect verdantWind = new PassiveEffect() {
            @Override
            public boolean preventsSpecialConditionsFor(PokemonInPlay holder, PokemonInPlay target, GameState state) {
                return target.getAttachedEnergies().stream()
                        .anyMatch(e -> e.getName() != null && e.getName().contains("Grass"));
            }
        };
        r.registerPassive("bw10-9", verdantWind);
        r.registerPassive("bw10-96", verdantWind);

        // ── bw10-23 Froslass — Cursed Glare (H-C: blocksOpponentSpecialEnergyAttach)
        r.registerPassive("bw10-23", new PassiveEffect() {
            @Override
            public boolean blocksOpponentSpecialEnergyAttach() { return true; }
        });

        // ── bw10-49 Machamp — Badge of Discipline (H-D: ignoresDefenderResistance)
        r.registerPassive("bw10-49", new PassiveEffect() {
            @Override
            public boolean ignoresDefenderResistance(ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                return true;
            }
        });

        // ── bw10-37 Mesprit — Mental Shroud (H-E: suppressesAllyWeakness)
        r.registerPassive("bw10-37", new PassiveEffect() {
            @Override
            public boolean suppressesAllyWeakness(PokemonInPlay holder, PokemonInPlay target, GameState state) {
                boolean uxiePresent = isPokemonNameInPlay(state, "Uxie");
                boolean azelfPresent = isPokemonNameInPlay(state, "Azelf");
                return uxiePresent && azelfPresent;
            }
        });

        // ── bw10-60 Jirachi-EX, bw10-98 Jirachi-EX (FA) — Stellar Guidance (H-F: onBenchPlayed)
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

        // ── bw10-64 Salamence — Breakwing (H-G: onEvolvePlayed)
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

        // ── bw10-3 Lileep, bw10-27 Tirtouga, bw10-53 Archen — Prehistoric Call (once-per-turn ability)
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

        // ── bw10-2 Masquerain — Tool Reversal (once-per-turn ability)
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
}
