package ar.edu.utn.frc.tup.piii.mappers;

import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;
import ar.edu.utn.frc.tup.piii.dtos.views.PendingDecisionView;
import ar.edu.utn.frc.tup.piii.dtos.views.PlayerView;
import ar.edu.utn.frc.tup.piii.dtos.views.PokemonInPlayView;
import ar.edu.utn.frc.tup.piii.dtos.views.TurnFlagsView;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Builds player-filtered views of a {@code GameState} (C5 §5.5 / RNF-05).
 *
 * <p>The core security guarantee: a player's {@code hand} cards, {@code deck} contents/order and
 * {@code prizes} contents are never serialized for anyone but the owning viewer (hand) or anyone at
 * all (deck/prizes). This is the single place that decides what each viewer is allowed to see.
 */
@Component
public class GameStateMapper {

    /**
     * Converts a game state into a secured view filtered from the perspective of a specific viewer.
     * Masked information includes opponent's hand cards, deck array sequence, and prizes content.
     *
     * @param state    the original internal GameState model
     * @param viewerId the ID of the player requesting the state
     * @return the filtered GameStateView DTO
     */
    public GameStateView toPlayerView(GameState state, String viewerId) {
        GameStateView view = new GameStateView();
        view.setGameId(state.getGameId());
        view.setStatus(state.getStatus());
        view.setTurnPhase(state.getTurnPhase());
        view.setTurn(state.getTurn());
        view.setCurrentPlayerId(state.getCurrentPlayerId());
        view.setGameOver(state.isGameOver());
        view.setWinnerId(state.getWinnerId());
        view.setViewerId(viewerId);
        view.setStadium(state.getStadium());
        view.setPlayer1(toPlayerView(state, state.getPlayer1(), viewerId));
        view.setPlayer2(toPlayerView(state, state.getPlayer2(), viewerId));
        view.setPendingDecision(toPendingDecisionView(state.getPendingDecision(), viewerId));
        return view;
    }

    /**
     * Maps a PendingDecision to its view.
     * The owning player sees the full options list; other viewers only see the type and playerId.
     */
    private PendingDecisionView toPendingDecisionView(PendingDecision pd, String viewerId) {
        if (pd == null) {
            return null;
        }
        boolean isOwner = pd.getPlayerId() != null && pd.getPlayerId().equals(viewerId);
        return new PendingDecisionView(
                pd.getType(),
                pd.getPlayerId(),
                isOwner ? pd.getRevealedOptions() : null,
                pd.getMinSelections(),
                pd.getMaxSelections(),
                isOwner ? pd.getAllowedValues() : null,
                pd.getAllowedActions(),
                pd.getSelectionKind(),
                pd.getMay()
        );
    }

    /**
     * Maps player state to a PlayerView, applying information security checks (C5 §5.5).
     *
     * @param state    the full game state (for transient visibility info)
     * @param player   the player state entity to map
     * @param viewerId the ID of the requesting spectator/player
     * @return the mapped and secured PlayerView
     */
    private PlayerView toPlayerView(GameState state, GameState.PlayerState player, String viewerId) {
        if (player == null) {
            return null;
        }
        boolean owner = player.getPlayerId() != null && player.getPlayerId().equals(viewerId);

        PlayerView view = new PlayerView();
        view.setPlayerId(player.getPlayerId());
        view.setPlayerName(player.getPlayerName());
        view.setFirstPlayer(player.isFirstPlayer());

        view.setHandCount(size(player.getHand()));
        // Hidden information: only the owner sees actual hand cards. Never expose deck/prize contents.
        view.setHand(owner ? player.getHand() : null);
        view.setDeckCount(size(player.getDeck()));
        view.setPrizeCount(size(player.getPrizeCards()));

        view.setDiscardPile(player.getDiscardPile() != null ? player.getDiscardPile() : List.of());
        view.setLostZone(player.getLostZone() != null ? player.getLostZone() : List.of());
        view.setActive(toPokemonInPlayView(player.getActivePokemon()));
        view.setBench(toBenchView(player.getBench()));
        view.setTurnFlags(new TurnFlagsView(
                player.isUsedSupporterThisTurn(),
                player.isAttachedEnergyThisTurn(),
                player.isRetreatUsedThisTurn(),
                player.isHasPlayedFirstTurn()));

        // Prize visibility: publicly revealed prizes (shown to all viewers)
        Set<Integer> revealed = state.getRevealedPrizeIndices();
        if (revealed != null && !revealed.isEmpty()) {
            List<Card> prizeCards = player.getPrizeCards();
            List<PlayerView.RevealedPrize> revealedPrizes = new ArrayList<>();
            for (int idx : revealed) {
                if (idx >= 0 && prizeCards != null && idx < prizeCards.size()) {
                    revealedPrizes.add(new PlayerView.RevealedPrize(idx, prizeCards.get(idx)));
                }
            }
            if (!revealedPrizes.isEmpty()) {
                view.setRevealedPrizes(revealedPrizes);
            }
        }

        // Peeked prizes: only shown to the owning viewer who peeked them
        if (owner && state.getPeekedPrizeIndices() != null) {
            Set<Integer> peeked = state.getPeekedPrizeIndices().get(player.getPlayerId());
            if (peeked != null && !peeked.isEmpty()) {
                List<Card> prizeCards = player.getPrizeCards();
                List<PlayerView.RevealedPrize> peekedPrizes = new ArrayList<>();
                for (int idx : peeked) {
                    if (idx >= 0 && prizeCards != null && idx < prizeCards.size()) {
                        peekedPrizes.add(new PlayerView.RevealedPrize(idx, prizeCards.get(idx)));
                    }
                }
                if (!peekedPrizes.isEmpty()) {
                    view.setPeekedPrizes(peekedPrizes);
                }
            }
        }

        return view;
    }

    /** Maps the bench Pokemon list to bench views. */
    private List<PokemonInPlayView> toBenchView(List<PokemonInPlay> bench) {
        if (bench == null) {
            return List.of();
        }
        return bench.stream().map(this::toPokemonInPlayView).toList();
    }

    /** Maps a Pokemon in play to its view, extracting active HP bounds. */
    private PokemonInPlayView toPokemonInPlayView(PokemonInPlay pip) {
        if (pip == null) {
            return null;
        }
        Integer hp = (pip.getCard() instanceof PokemonCard pokemon) ? pokemon.getHp() : null;
        return new PokemonInPlayView(
                pip.getCard(),
                hp,
                pip.getDamageCounters(),
                pip.getAttachedEnergies(),
                pip.getAttachedTool(),
                pip.getStatusConditions(),
                pip.getTurnsInPlay());
    }

    /** Safe size calculator for lists. */
    private int size(List<?> list) {
        return list == null ? 0 : list.size();
    }
}
