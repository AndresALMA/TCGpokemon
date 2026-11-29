package ar.edu.utn.frc.tup.piii.engine.effects.registry;

import ar.edu.utn.frc.tup.piii.engine.effects.AbilityStrategy;
import ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect;
import ar.edu.utn.frc.tup.piii.engine.effects.StadiumActionStrategy;
import ar.edu.utn.frc.tup.piii.engine.effects.StadiumActionContext;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives;
import ar.edu.utn.frc.tup.piii.engine.effects.primitives.TrainerPrimitives;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.DamageConstants.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectBuilders.*;
import static ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectHelpers.*;

/** Groups G29+G30+G31: Batches 16-17 — Machamp Guts, Conversion 4, Fossils, Ditto, Cycling Road. */
class BatchG29_31Module implements CardEffectModule {

    @Override
    public void register(EffectRegistry r) {

        // ── registerG29 body ──────────────────────────────────────────────────

        // sv3pt5-68 Machamp: Guts passive (intercept fatal damage on heads) + Mountain Chopping
        r.registerPassive("sv3pt5-68", new PassiveEffect() {
            @Override
            public boolean interceptFatalDamage(PokemonInPlay pip,
                    ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                boolean heads = ctx.getCoinFlipper().flip(ctx.getState());
                if (!heads) {
                    return false;
                }
                ar.edu.utn.frc.tup.piii.models.PokemonCard card =
                        (ar.edu.utn.frc.tup.piii.models.PokemonCard) pip.getCard();
                int maxHp = card.getHp() != null ? card.getHp() : 180;
                pip.setDamageCounters((maxHp - 10) / 10);
                return true;
            }
        });
        r.registerAttack("sv3pt5-68", "Mountain Chopping",
                rider(ctx -> Primitives.millNCards(ctx, 2)));

        // sv3pt5-137 Porygon: Conversion 4 — override defender's Weakness type until it leaves Active
        r.registerAttack("sv3pt5-137", "Conversion 4", rider(ctx -> {
            List<String> selected = ctx.getSelectedCardIds();
            if (selected == null || selected.isEmpty()) {
                throw new RuleViolationException("Conversion 4: no type selected");
            }
            String chosenType = selected.get(0);
            Set<String> valid = new HashSet<>(Arrays.asList(
                    "Grass", "Fire", "Water", "Lightning", "Psychic",
                    "Fighting", "Darkness", "Metal", "Dragon"));
            if (!valid.contains(chosenType)) {
                throw new RuleViolationException("Conversion 4: invalid type '" + chosenType + "'");
            }
            ctx.getDefender().setWeaknessTypeOverride(chosenType);
        }));

        // ── registerG30 body ──────────────────────────────────────────────────

        // sv3pt5-152 Antique Dome Fossil: Domed Armor passive + voluntary discard ability
        r.registerPassive("sv3pt5-152", new PassiveEffect() {
            @Override
            public int modifyIncomingDamage(int damage,
                    ar.edu.utn.frc.tup.piii.engine.attack.AttackContext ctx) {
                return Math.max(0, damage - 30);
            }

            @Override
            public boolean preventsSpecialConditionsFor(PokemonInPlay holder, PokemonInPlay target,
                    GameState state) {
                return holder == target;
            }
        });
        r.registerAbility("sv3pt5-152", new AbilityStrategy() {
            @Override
            public boolean canUse(GameState state, PokemonInPlay source) {
                return state.getTurnPhase().toState().allowsMainActions()
                        && source.isFossil();
            }

            @Override
            public void apply(ar.edu.utn.frc.tup.piii.engine.effects.AbilityContext ctx) {
                fossilSelfDiscard(ctx);
            }
        });

        // sv3pt5-153 Antique Helix Fossil: Helical Swell passive (blocks opponent Stadium) + discard ability
        r.registerPassive("sv3pt5-153", new PassiveEffect() {
            @Override
            public boolean blocksOpponentStadiumPlay(PokemonInPlay holder, GameState state) {
                GameState.PlayerState p1 = state.getPlayer1();
                GameState.PlayerState p2 = state.getPlayer2();
                return (p1.getActivePokemon() == holder) || (p2.getActivePokemon() == holder);
            }

            @Override
            public boolean preventsSpecialConditionsFor(PokemonInPlay holder, PokemonInPlay target,
                    GameState state) {
                return holder == target;
            }
        });
        r.registerAbility("sv3pt5-153", new AbilityStrategy() {
            @Override
            public boolean canUse(GameState state, PokemonInPlay source) {
                return state.getTurnPhase().toState().allowsMainActions()
                        && source.isFossil();
            }

            @Override
            public void apply(ar.edu.utn.frc.tup.piii.engine.effects.AbilityContext ctx) {
                fossilSelfDiscard(ctx);
            }
        });

        // sv3pt5-154 Antique Old Amber: Amber Protection passive + discard ability
        r.registerPassive("sv3pt5-154", new PassiveEffect() {
            @Override
            public boolean preventsSpecialConditionsFor(PokemonInPlay holder, PokemonInPlay target,
                    GameState state) {
                return holder == target;
            }
        });
        r.registerAbility("sv3pt5-154", new AbilityStrategy() {
            @Override
            public boolean canUse(GameState state, PokemonInPlay source) {
                return state.getTurnPhase().toState().allowsMainActions()
                        && source.isFossil();
            }

            @Override
            public void apply(ar.edu.utn.frc.tup.piii.engine.effects.AbilityContext ctx) {
                fossilSelfDiscard(ctx);
            }
        });

        // sv3pt5-142 Aerodactyl: Devolution Ray — devolve the opponent's evolved Active Pokémon
        r.registerAttack("sv3pt5-142", "Devolution Ray", rider(ctx -> {
            PokemonInPlay defender = ctx.getDefender();
            List<Card> stack = defender.getEvolutionStack();
            if (stack.isEmpty()) {
                return;
            }
            Card devolvedCard = stack.remove(stack.size() - 1);
            Card currentCard = defender.getCard();
            GameState rState = ctx.getState();
            String opponentId = rState.getPlayer1().getPlayerId().equals(ctx.getAttackingPlayerId())
                    ? rState.getPlayer2().getPlayerId()
                    : rState.getPlayer1().getPlayerId();
            GameState.PlayerState oppPlayer = rState.getPlayer1().getPlayerId().equals(opponentId)
                    ? rState.getPlayer1()
                    : rState.getPlayer2();
            oppPlayer.getHand().add(currentCard);
            defender.setCard(devolvedCard);
            defender.setTurnsInPlay(0);
        }));

        // ── registerG31 body ──────────────────────────────────────────────────

        // sv3pt5-132 Ditto: Transformative Start ability — once during first turn, replace self with Basic from deck
        r.registerAbility("sv3pt5-132", new AbilityStrategy() {
            @Override
            public boolean canUse(GameState state, PokemonInPlay source) {
                if (source.isAbilityUsedThisTurn()) {
                    return false;
                }
                GameState.PlayerState owner = findPlayerOf(state, source);
                return owner.getActivePokemon() == source
                        && owner.getPlayerId().equals(state.getCurrentPlayerId())
                        && !owner.isHasPlayedFirstTurn();
            }

            @Override
            public void apply(ar.edu.utn.frc.tup.piii.engine.effects.AbilityContext ctx) {
                GameState.PlayerState me = ctx.currentPlayer();
                PokemonInPlay ditto = ctx.source();
                Card chosen = null;
                for (Card c : me.getDeck()) {
                    if (c instanceof PokemonCard pc
                            && (pc.getStage() == null
                                || pc.getStage() == ar.edu.utn.frc.tup.piii.engine.enums.CardStage.BASIC)
                            && (pc.getName() == null || !pc.getName().contains("Ditto"))) {
                        chosen = c;
                        break;
                    }
                }
                if (chosen != null) {
                    me.getDeck().remove(chosen);
                    me.getDiscardPile().add(ditto.getCard());
                    me.getDiscardPile().addAll(ditto.getAttachedEnergies());
                    me.getDiscardPile().addAll(ditto.getAttachedTools());
                    PokemonInPlay replacement = new PokemonInPlay();
                    replacement.setCard(chosen);
                    replacement.setTurnsInPlay(0);
                    me.setActivePokemon(replacement);
                }
                long seed = ctx.state().getRngSeed() != null ? ctx.state().getRngSeed() : 0L;
                Collections.shuffle(me.getDeck(), new Random(seed));
                ctx.state().setRngSeed(seed + 1);
            }
        });

        // sv3pt5-157 Cycling Road (Stadium): discard Basic Energy from hand to draw 1 card
        r.registerStadiumAction("sv3pt5-157", new StadiumActionStrategy() {
            @Override
            public boolean canUse(GameState state, GameState.PlayerState player) {
                return !player.isUsedStadiumActionThisTurn()
                        && !player.getDeck().isEmpty()
                        && player.getHand().stream()
                                .anyMatch(ar.edu.utn.frc.tup.piii.engine.effects.primitives
                                        .TrainerPrimitives::isBasicEnergy);
            }

            @Override
            public void apply(StadiumActionContext ctx) {
                GameState.PlayerState me = ctx.currentPlayer();
                if (me.getDeck().isEmpty()) {
                    throw new RuleViolationException("Cycling Road: no cards left in deck to draw");
                }
                Card toDiscard;
                if (ctx.selectedCardId() != null) {
                    toDiscard = me.getHand().stream()
                            .filter(c -> ctx.selectedCardId().equals(c.getId())
                                    && ar.edu.utn.frc.tup.piii.engine.effects.primitives
                                            .TrainerPrimitives.isBasicEnergy(c))
                            .findFirst()
                            .orElseThrow(() -> new RuleViolationException(
                                    "Cycling Road: selected card is not a Basic Energy in hand"));
                } else {
                    toDiscard = me.getHand().stream()
                            .filter(ar.edu.utn.frc.tup.piii.engine.effects.primitives
                                    .TrainerPrimitives::isBasicEnergy)
                            .findFirst()
                            .orElseThrow(() -> new RuleViolationException(
                                    "Cycling Road: no Basic Energy card in hand"));
                }
                me.getHand().remove(toDiscard);
                me.getDiscardPile().add(toDiscard);
                me.getHand().add(me.getDeck().remove(0));
            }
        });
    }
}
