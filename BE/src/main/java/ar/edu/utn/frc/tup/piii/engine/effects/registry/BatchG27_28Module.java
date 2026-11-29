package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.AbilityStrategy;
import ar.edu.utn.frc.tup.piii.engine.effects.AttackEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import java.util.Iterator;
import java.util.Objects;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Groups G27+G28: Batches 14-15 — sv3pt5 Kanto evolutions and legendaries. */
class BatchG27_28Module implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // ── registerG27 body ──────────────────────────────────────────────────

        // sv3pt5-12 Butterfree: Whirlwind — force opponent bench switch; Bye-Bye Flight
        r.registerAttack("sv3pt5-12", "Whirlwind", rider(Primitives::forceOpponentBenchSwitch));
        r.registerAttack("sv3pt5-12", "Bye-Bye Flight", rider(Primitives::byeByeFlight));

        // sv3pt5-85 Dodrio: Zooming Draw ability; Ballistic Beak +30× damage counters on self
        r.registerAbility("sv3pt5-85", ctx -> {
            PokemonInPlay self = ctx.source();
            self.setDamageCounters(self.getDamageCounters() + 1);
            GameState.PlayerState player = ctx.currentPlayer();
            if (!player.getDeck().isEmpty()) {
                player.getHand().add(player.getDeck().remove(0));
            }
        });
        r.registerAttack("sv3pt5-85", "Ballistic Beak",
                modifier(ctx -> Primitives.bonusDamagePerDamageCounterOnSelf(ctx, 30)));

        // sv3pt5-97 Hypno: Here for Hypnosis — onEvolvePlayed: opponent's Active becomes Asleep
        r.registerPassive("sv3pt5-97", new PassiveEffect() {
            @Override
            public void onEvolvePlayed(PokemonInPlay pip, GameState state, GameEventPublisher pub) {
                GameState.PlayerState owner = findPlayerOf(state, pip);
                GameState.PlayerState opponent = owner == state.getPlayer1()
                        ? state.getPlayer2() : state.getPlayer1();
                PokemonInPlay oppActive = opponent.getActivePokemon();
                if (oppActive != null) {
                    oppActive.getStatusConditions().applyExclusive(
                            ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition.ASLEEP,
                            state.getTurn());
                }
            }
        });

        // sv3pt5-101 Electrode: Bang Boom Chain — discard chosen Tools; +40 per discarded
        r.registerAttack("sv3pt5-101", "Bang Boom Chain",
                modifier(ctx -> Primitives.discardSelectedOwnToolsBonus(ctx, 40)));

        // sv3pt5-104 Cubone: Cheering Bone — ally Marowak gets +30 to Active when this is on bench
        r.registerPassive("sv3pt5-104", new PassiveEffect() {
            @Override
            public int allyAttackBonus(PokemonInPlay holder,
                    ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                GameState.PlayerState owner = findPlayerOf(ctx.getState(), holder);
                boolean onBench = owner != null && owner.getBench().contains(holder);
                boolean attackerIsMarowak = ctx.getAttacker().getCard() != null
                        && "Marowak".equals(ctx.getAttacker().getCard().getName());
                GameState.PlayerState defenderPlayer =
                        ctx.getState().getPlayer1().getPlayerId().equals(ctx.getAttackingPlayerId())
                                ? ctx.getState().getPlayer2() : ctx.getState().getPlayer1();
                boolean defenderIsOppActive = ctx.getDefender() == defenderPlayer.getActivePokemon();
                return onBench && attackerIsMarowak && defenderIsOppActive ? 30 : 0;
            }
        });
        r.registerAttack("sv3pt5-104", "Hit Twice",
                modifier(ctx -> Primitives.overrideBaseDamage(ctx, 10 * Primitives.flipNHeads(ctx, 2))));

        // sv3pt5-107 Hitmonchan: Counterattack passive + Excited Punch
        r.registerPassive("sv3pt5-107", new PassiveEffect() {
            @Override
            public void afterDamagedByAttack(PokemonInPlay pip,
                    ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                GameState.PlayerState defenderPlayer =
                        ctx.getState().getPlayer1().getPlayerId().equals(ctx.getAttackingPlayerId())
                                ? ctx.getState().getPlayer2() : ctx.getState().getPlayer1();
                if (defenderPlayer.getActivePokemon() == pip && ctx.getFinalDamage() > 0) {
                    ctx.getAttacker().setDamageCounters(ctx.getAttacker().getDamageCounters() + 3);
                }
            }
        });
        r.registerAttack("sv3pt5-107", "Excited Punch",
                rider(ctx -> Primitives.selfAttackBoostNextTurn(ctx, 60)));

        // sv3pt5-110 Weezing: Let's Have a Blast passive + Spinning Fumes
        r.registerPassive("sv3pt5-110", new PassiveEffect() {
            @Override
            public void onKnockoutByOpponentAttack(PokemonInPlay pip, GameState state) {
                boolean heads = new CoinFlipper().flip(state);
                if (!heads) {
                    return;
                }
                GameState.PlayerState attacker = state.getPlayer1().getPlayerId()
                        .equals(state.getCurrentPlayerId())
                        ? state.getPlayer1() : state.getPlayer2();
                PokemonInPlay attackerActive = attacker.getActivePokemon();
                if (attackerActive != null
                        && attackerActive.getCard() instanceof PokemonCard pc && pc.getHp() != null) {
                    attackerActive.setDamageCounters(
                            Math.max(attackerActive.getDamageCounters(), pc.getHp() / 10));
                }
            }
        });
        r.registerAttack("sv3pt5-110", "Spinning Fumes",
                rider(ctx -> Primitives.damageEachOpponentBenched(ctx, 10)));

        // sv3pt5-117 Seadra: Blinding Ink — defender fails attack if either of 2 coins is tails next turn
        r.registerAttack("sv3pt5-117", "Blinding Ink",
                rider(ctx -> Primitives.defenderAttackFailFlipsNextTurn(ctx, 2)));

        // sv3pt5-121 Starmie: Mysterious Comet ability — put 2 counters on target, then discard self
        r.registerAbility("sv3pt5-121", ctx -> {
            GameState.PlayerState opponent = ctx.opponentPlayer();
            PokemonInPlay target = ownTarget(opponent, ctx.targetBenchIndex());
            target.setDamageCounters(target.getDamageCounters() + 2);

            GameState.PlayerState player = ctx.currentPlayer();
            PokemonInPlay self = ctx.source();
            if (player.getActivePokemon() == self) {
                player.setActivePokemon(
                        player.getBench().isEmpty() ? null : player.getBench().remove(0));
            } else {
                player.getBench().remove(self);
            }
            player.getDiscardPile().add(self.getCard());
            player.getDiscardPile().addAll(self.getAttachedEnergies());
            player.getDiscardPile().addAll(self.getAttachedTools());
        });

        // sv3pt5-122 / sv3pt5-179 Mr. Mime: Mimic Barrier passive + Psypower
        PassiveEffect mimicBarrier = new PassiveEffect() {
            @Override
            public int modifyIncomingDamage(int damage,
                    ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                int selfEnergies = ctx.getDefender().getAttachedEnergies().size();
                int attackerEnergies = ctx.getAttacker().getAttachedEnergies().size();
                return selfEnergies == attackerEnergies ? 0 : damage;
            }
        };
        r.registerPassive("sv3pt5-122", mimicBarrier);
        r.registerPassive("sv3pt5-179", mimicBarrier);
        r.registerAttack("sv3pt5-122", "Psypower",
                rider(ctx -> Primitives.distributeCountersBySelectedTokens(ctx, 3)));
        r.registerAttack("sv3pt5-179", "Psypower",
                rider(ctx -> Primitives.distributeCountersBySelectedTokens(ctx, 3)));

        // sv3pt5-130 Gyarados: Untamed One — onEvolvePlayed: discard top 5 of own deck
        r.registerPassive("sv3pt5-130", new PassiveEffect() {
            @Override
            public void onEvolvePlayed(PokemonInPlay pip, GameState state, GameEventPublisher pub) {
                GameState.PlayerState owner = findPlayerOf(state, pip);
                for (int i = 0; i < 5 && !owner.getDeck().isEmpty(); i++) {
                    owner.getDiscardPile().add(owner.getDeck().remove(0));
                }
            }
        });
        r.registerAttack("sv3pt5-130", "Hyper Beam", rider(Primitives::discardAnyEnergyFromDefender));

        // sv3pt5-143 Snorlax: Voraciousness ability (return up to 2 Leftovers from discard) + Thudding Press
        r.registerAbility("sv3pt5-143", ctx -> {
            GameState.PlayerState player = ctx.currentPlayer();
            int moved = 0;
            Iterator<Card> it = player.getDiscardPile().iterator();
            while (it.hasNext() && moved < 2) {
                Card c = it.next();
                if ("Leftovers".equals(c.getName())) {
                    it.remove();
                    player.getHand().add(c);
                    moved++;
                }
            }
            if (moved == 0) {
                throw new RuleViolationException("No Leftovers cards in the discard pile");
            }
        });
        r.registerAttack("sv3pt5-143", "Thudding Press",
                rider(ctx -> Primitives.damageSelf(ctx, 30)));

        // ── registerG28 body ──────────────────────────────────────────────────

        // sv3pt5-139 Omastar: Primordial Tentacles passive + Aqua Split
        r.registerPassive("sv3pt5-139", new PassiveEffect() {
            @Override
            public boolean blocksOpponentActiveRetreat(PokemonInPlay holder, GameState state) {
                GameState.PlayerState owner = findPlayerOf(state, holder);
                return owner != null && owner.getActivePokemon() == holder;
            }
        });
        r.registerAttack("sv3pt5-139", "Aqua Split",
                rider(ctx -> Primitives.damageTwoBenchTargets(ctx, 30)));

        // sv3pt5-141 Kabutops: Ancient Way passive (×4 Weakness) + Draining Blade
        r.registerPassive("sv3pt5-141", new PassiveEffect() {
            @Override
            public int opponentActiveWeaknessMultiplier(PokemonInPlay holder,
                    ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                return 4;
            }
        });
        r.registerAttack("sv3pt5-141", "Draining Blade",
                rider(ctx -> Primitives.healSelf(ctx, 30)));

        // sv3pt5-144 Articuno: Ice Float passive (free retreat with Water) + Blizzard
        r.registerPassive("sv3pt5-144", new PassiveEffect() {
            @Override
            public boolean grantsHolderFreeRetreat(PokemonInPlay holder, GameState state) {
                return holder.getAttachedEnergies().stream()
                        .anyMatch(e -> Primitives.isType(e, "Water")
                                || (e.getName() != null && e.getName().contains("Water")));
            }
        });
        r.registerAttack("sv3pt5-144", "Blizzard",
                rider(ctx -> Primitives.damageEachOpponentBenched(ctx, 10)));

        // sv3pt5-146 Moltres: Flare Float passive (free retreat with Fire) + Blazing Flight
        r.registerPassive("sv3pt5-146", new PassiveEffect() {
            @Override
            public boolean grantsHolderFreeRetreat(PokemonInPlay holder, GameState state) {
                return holder.getAttachedEnergies().stream()
                        .anyMatch(e -> Primitives.isType(e, "Fire")
                                || (e.getName() != null && e.getName().contains("Fire")));
            }
        });
        r.registerAttack("sv3pt5-146", "Blazing Flight", rider(ctx -> {
            Primitives.discardNTypedEnergiesFromSelf(ctx, ar.edu.utn.frc.tup.piii.engine.enums.EnergyType.BASIC_FIRE, 2);
            Primitives.damageSingleBenchTarget(ctx, 120);
        }));

        // sv3pt5-149 Dragonite: Jet Cruise passive (all your Pokémon free retreat) + Dragon Pulse
        r.registerPassive("sv3pt5-149", new PassiveEffect() {
            @Override
            public boolean grantsAllyFreeRetreat(PokemonInPlay holder, PokemonInPlay target,
                    GameState state) {
                return true;
            }
        });
        r.registerAttack("sv3pt5-149", "Dragon Pulse", rider(ctx -> {
            GameState.PlayerState self = ctx.getState().getPlayer1().getPlayerId()
                    .equals(ctx.getAttackingPlayerId())
                    ? ctx.getState().getPlayer1() : ctx.getState().getPlayer2();
            for (int i = 0; i < 2 && !self.getDeck().isEmpty(); i++) {
                self.getDiscardPile().add(self.getDeck().remove(0));
            }
        }));

        // sv3pt5-150 Mewtwo: Reflective Barrier + passive hook + Psyslash
        r.registerAttack("sv3pt5-150", "Reflective Barrier",
                rider(Primitives::reflectiveBarrierNextTurn));
        r.registerPassive("sv3pt5-150", new PassiveEffect() {
            @Override
            public void afterDamagedByAttack(PokemonInPlay pip,
                    ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                Integer until = pip.getReflectiveBarrierUntilTurn();
                if (until != null && ctx.getState().getTurn() <= until && ctx.getFinalDamage() > 0) {
                    ctx.getAttacker().setDamageCounters(
                            ctx.getAttacker().getDamageCounters() + ctx.getFinalDamage() / 10);
                }
            }
        });
        r.registerAttack("sv3pt5-150", "Psyslash",
                cost(ctx -> Primitives.discardNEnergies(ctx, 2)));

        // sv3pt5-151 Mew ex (+ alternates 193/205): Restart ability + Genome Hacking
        AbilityStrategy restart = ctx -> {
            GameState.PlayerState player = ctx.currentPlayer();
            if (player.getHand().size() >= 3) {
                throw new RuleViolationException("Restart: hand already has 3 or more cards");
            }
            while (player.getHand().size() < 3 && !player.getDeck().isEmpty()) {
                player.getHand().add(player.getDeck().remove(0));
            }
        };
        AttackEffect genomeHacking = both(Primitives::genomeHackingModify, Primitives::genomeHackingAfter);
        r.registerAbility("sv3pt5-151", restart);
        r.registerAttack("sv3pt5-151", "Genome Hacking", genomeHacking);
        r.registerAbility("sv3pt5-193", restart);
        r.registerAttack("sv3pt5-193", "Genome Hacking", genomeHacking);
        r.registerAbility("sv3pt5-205", restart);
        r.registerAttack("sv3pt5-205", "Genome Hacking", genomeHacking);

        // sv3pt5-155 Big Air Balloon (Tool): Stage 2 has no Retreat Cost
        r.registerPassive("sv3pt5-155", new PassiveEffect() {
            @Override
            public boolean grantsHolderFreeRetreat(PokemonInPlay holder, GameState state) {
                return holder.getCard() instanceof PokemonCard pc
                        && pc.getStage() == ar.edu.utn.frc.tup.piii.engine.enums.CardStage.STAGE_2;
            }
        });

        // sv3pt5-160 Erika's Invitation (+ alternates 196/203): bench Basic from opponent's hand, switch in
        ar.edu.utn.frc.tup.piii.engine.effects.TrainerEffectStrategy erikasInvitation = ctx -> {
            GameState.PlayerState opponent = ctx.opponentPlayer();
            java.util.List<String> basics = opponent.getHand().stream()
                    .filter(c -> c instanceof PokemonCard pc
                            && (pc.getStage() == null
                                || pc.getStage() == ar.edu.utn.frc.tup.piii.engine.enums.CardStage.BASIC))
                    .map(Card::getId)
                    .filter(Objects::nonNull)
                    .toList();
            if (basics.isEmpty() || opponent.getBench().size() >= RuleValidator.MAX_BENCH_SIZE) {
                return;
            }
            ctx.state().setPendingDecision(new PendingDecision(
                    "ERIKA_INVITATION", ctx.playerId(), basics, null));
        };
        r.registerTrainer("sv3pt5-160", erikasInvitation);
        r.registerTrainer("sv3pt5-196", erikasInvitation);
        r.registerTrainer("sv3pt5-203", erikasInvitation);

        // sv3pt5-162 Grabber: reveal opponent's hand, put a Pokémon on bottom of their deck
        r.registerTrainer("sv3pt5-162", ctx -> {
            GameState.PlayerState opponent = ctx.opponentPlayer();
            java.util.List<String> pokemon = opponent.getHand().stream()
                    .filter(c -> c instanceof PokemonCard)
                    .map(Card::getId)
                    .filter(Objects::nonNull)
                    .toList();
            if (pokemon.isEmpty()) {
                return;
            }
            ctx.state().setPendingDecision(new PendingDecision(
                    "GRABBER_TO_BOTTOM", ctx.playerId(), pokemon, null));
        });

        // sv3pt5-163 Leftovers (Tool): heal 20 at end of owner's turn if this Pokémon is Active
        r.registerPassive("sv3pt5-163", new PassiveEffect() {
            @Override
            public void processBetweenTurns(PokemonInPlay pip, GameState state) {
                GameState.PlayerState owner = findPlayerOf(state, pip);
                if (owner != null && owner.getPlayerId().equals(state.getCurrentPlayerId())) {
                    pip.setDamageCounters(Math.max(0, pip.getDamageCounters() - 2));
                }
            }
        });

        // sv3pt5-174 Nidoking (reprint of sv3pt5-34): Venomous Impact — Poisoned
        r.registerAttack("sv3pt5-174", "Venomous Impact",
                rider(Primitives::poison));
    }
}
