package ar.edu.utn.frc.tup.piii.engine.actions.commands;

import ar.edu.utn.frc.tup.piii.engine.actions.ActionCommand;
import ar.edu.utn.frc.tup.piii.engine.actions.ActionContext;
import ar.edu.utn.frc.tup.piii.engine.actions.EngineSupport;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.actions.PlayTrainerAction;
import ar.edu.utn.frc.tup.piii.engine.effects.TrainerContext;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.events.CardPlayedEvent;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;

import java.time.Instant;
import java.util.Map;

public class PlayTrainerCommand implements ActionCommand {

    /**
     * G30 (sv3pt5 Antique Fossils): Item card IDs that are played as 60-HP Basic Colorless
     * Pokémon instead of being discarded. Keyed by trainer card ID → fossil Pokémon name.
     */
    private static final Map<String, String> FOSSIL_ITEM_TO_NAME = Map.of(
            "sv3pt5-152", "Antique Dome Fossil",
            "sv3pt5-153", "Antique Helix Fossil",
            "sv3pt5-154", "Antique Old Amber"
    );

    @Override
    public GameState execute(PlayerAction action, GameState state, ActionContext ctx) {
        PlayTrainerAction a = (PlayTrainerAction) action;
        GameState.PlayerState player = ctx.support().getPlayer(state, a.playerId());
        Card card = ctx.support().handCard(player, a.handIndex());
        if (!(card instanceof TrainerCard trainer)) {
            throw new RuleViolationException("Card at index is not a Trainer");
        }
        if (trainer.getTrainerType() == TrainerType.SUPPORTER) {
            ctx.support().require(ctx.rules().canUseSupporter(state, a.playerId()));
            // P-10 (Batch 07): Krookodile Bother lock
            if (player.isCannotPlaySupporterNextTurn()) {
                throw new RuleViolationException("Cannot play Supporter cards this turn (Bother effect)");
            }
        }
        // Q-8: Venomoth Perplexing Powder — player cannot play Item cards this turn
        if ((trainer.getTrainerType() == TrainerType.ITEM
                || trainer.getTrainerType() == TrainerType.ITEM_ACE_SPEC)
                && player.isCannotPlayItemNextTurn()) {
            throw new RuleViolationException("Cannot play Item cards this turn (Perplexing Powder effect)");
        }
        // Forest's Curse (xy1-55): opponent's active passive blocks Item play
        if (trainer.getTrainerType() == TrainerType.ITEM
                || trainer.getTrainerType() == TrainerType.ITEM_ACE_SPEC) {
            GameState.PlayerState opponent = ctx.support().getPlayer(state,
                    ctx.support().opponentOf(state, a.playerId()));
            PokemonInPlay oppActive = opponent.getActivePokemon();
            boolean blocked = oppActive != null && oppActive.getCard() != null
                    && !ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives
                            .abilitiesSuppressed(oppActive, state)
                    && ctx.effectRegistry().forPassive(oppActive.getCard().getId())
                            .map(ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect::blocksOpponentItems)
                            .orElse(false);
            if (blocked) {
                throw new RuleViolationException("Forest's Curse prevents playing Item cards");
            }
        }
        // Resolve POKEMON_TOOL target ONCE before any mutation (FIX NW1: avoid re-resolution after effect)
        PokemonInPlay toolTarget = null;
        if (trainer.getTrainerType() == TrainerType.POKEMON_TOOL) {
            toolTarget = ctx.support().targetPokemon(player,
                    a.targetBenchIndex() != null ? a.targetBenchIndex() : -1);
            // G20 (bw10-41 Toolbox): the holder's passive may raise the 1-Tool cap (up to 4).
            int maxTools = 1;
            if (toolTarget.getCard() != null && toolTarget.getCard().getId() != null
                    && !ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives
                            .abilitiesSuppressed(toolTarget, state)) {
                maxTools = ctx.effectRegistry().forPassive(toolTarget.getCard().getId())
                        .map(ar.edu.utn.frc.tup.piii.engine.effects.PassiveEffect::maxToolsAllowed)
                        .orElse(1);
            }
            if (toolTarget.getAttachedTools().size() >= maxTools) {
                throw new RuleViolationException("This Pokémon cannot have more Tools attached");
            }
        }

        // G30: Antique Fossil items are played as 60-HP Basic Colorless Pokémon to the bench
        // rather than being discarded.
        if (trainer.getTrainerType() == TrainerType.ITEM
                && trainer.getId() != null
                && FOSSIL_ITEM_TO_NAME.containsKey(trainer.getId())) {
            GameState.PlayerState fossilPlayer = ctx.support().getPlayer(state, a.playerId());
            if (fossilPlayer.getBench().size() >= ctx.rules().effectiveBenchLimit(state, fossilPlayer)) {
                throw new RuleViolationException("Bench is full (max 5) — cannot play fossil");
            }
            player.getHand().remove(a.handIndex());
            PokemonCard fossilStub = buildFossilStub(trainer);
            PokemonInPlay pip = new PokemonInPlay();
            pip.setCard(fossilStub);
            pip.setFossilTrainerCard(trainer);
            pip.setCantRetreat(true); // card text: "can't retreat"
            player.getBench().add(pip);
            ctx.publisher().publish(new CardPlayedEvent(state.getGameId(), a.playerId(), state.getTurn(),
                    Instant.now(), trainer.getId(), trainer.getName()));
            // Trigger passive effects for the fossil (abilities like Domed Armor)
            ctx.effectRegistry().forPassive(trainer.getId())
                    .ifPresent(pe -> pe.onBenchPlayed(pip, state, ctx.publisher()));
            return state;
        }

        if (trainer.getTrainerType() == TrainerType.STADIUM) {
            // F-5: Chrono Wind blocks opponent from playing Stadiums on their next turn
            if (player.isCannotPlayStadiumNextTurn()) {
                throw new RuleViolationException("Chrono Wind prevents playing Stadium cards this turn");
            }
            // G30: Helical Swell — opponent's Active Pokémon blocks Stadium play for them
            String opponentId = ctx.support().opponentOf(state, a.playerId());
            GameState.PlayerState opponent = ctx.support().getPlayer(state, opponentId);
            PokemonInPlay oppActive = opponent.getActivePokemon();
            if (oppActive != null && oppActive.getCard() != null && oppActive.getCard().getId() != null
                    && !ar.edu.utn.frc.tup.piii.engine.effects.primitives.Primitives
                            .abilitiesSuppressed(oppActive, state)) {
                boolean stadiumBlocked = ctx.effectRegistry().forPassive(oppActive.getCard().getId())
                        .map(pe -> pe.blocksOpponentStadiumPlay(oppActive, state))
                        .orElse(false);
                if (stadiumBlocked) {
                    throw new RuleViolationException("Helical Swell prevents the opponent from playing Stadium cards");
                }
            }
            ctx.support().require(ctx.rules().canPlayStadium(state, a.playerId(), trainer));
        }

        player.getHand().remove(a.handIndex());
        if (trainer.getTrainerType() == TrainerType.SUPPORTER) {
            player.setUsedSupporterThisTurn(true);
            player.setLastSupporterPlayedThisTurn(trainer.getName());
        }
        if (trainer.getTrainerType() == TrainerType.STADIUM) {
            state.setStadium(trainer);
            player.setPlayedStadiumThisTurn(true);
        }
        TrainerContext trainerCtx = new TrainerContext(state, trainer, a.playerId(), ctx.coinFlipper(),
                a.targetBenchIndex(), a.discardIndices());
        ctx.effectRegistry().forTrainer(trainer.getId()).ifPresent(fx -> fx.apply(trainerCtx));

        // Pokémon Tool: attach using pre-resolved reference (FIX NW1)
        if (trainer.getTrainerType() == TrainerType.POKEMON_TOOL) {
            toolTarget.getAttachedTools().add(trainer);
        } else {
            player.getDiscardPile().add(trainer);
        }
        ctx.publisher().publish(new CardPlayedEvent(state.getGameId(), a.playerId(), state.getTurn(),
                Instant.now(), ctx.support().cardId(trainer), trainer.getName()));
        return state;
    }

    /**
     * G30: builds a synthetic {@link PokemonCard} stub for an Antique Fossil played as a Pokémon.
     */
    private static PokemonCard buildFossilStub(TrainerCard trainer) {
        return EngineSupport.buildFossilStub(trainer, FOSSIL_ITEM_TO_NAME);
    }
}
