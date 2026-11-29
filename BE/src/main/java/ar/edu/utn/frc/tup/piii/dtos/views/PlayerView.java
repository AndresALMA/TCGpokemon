package ar.edu.utn.frc.tup.piii.dtos.views;

import ar.edu.utn.frc.tup.piii.models.Card;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * One player's slice of the game state, filtered for a specific viewer (C5 §5.5 / RNF-05).
 *
 * <p>Hidden-information rules enforced by {@code GameStateMapper}:
 * <ul>
 *   <li>{@code hand} is populated only when the viewer owns this player; otherwise it is {@code null}
 *       (and omitted from JSON), leaving only {@code handCount}.</li>
 *   <li>{@code deck} contents and order are NEVER serialized — only {@code deckCount}.</li>
 *   <li>{@code prizes} contents are NEVER serialized — only {@code prizeCount}.</li>
 *   <li>{@code discardPile}, {@code active}, {@code bench} and {@code turnFlags} are public.</li>
 *   <li>{@code revealedPrizes} shows publicly revealed prize cards (visible to all viewers).</li>
 *   <li>{@code peekedPrizes} shows privately peeked prize cards (owner only).</li>
 * </ul>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PlayerView {
    private String playerId;
    private String playerName;
    private boolean firstPlayer;

    private int handCount;
    /** Full hand — present only for the owning viewer; null (omitted) for opponents and spectators. */
    private List<Card> hand;

    private int deckCount;
    private int prizeCount;

    private List<Card> discardPile;
    private List<Card> lostZone;
    private PokemonInPlayView active;
    private List<PokemonInPlayView> bench;
    private TurnFlagsView turnFlags;

    /**
     * Prize cards publicly revealed by a card effect (visible to ALL players).
     * Null / omitted when no prizes are currently revealed.
     */
    private List<RevealedPrize> revealedPrizes;

    /**
     * Prize cards privately peeked by the owning player (only serialized for the owning viewer).
     * Null / omitted for opponents and when no prizes are peeked.
     */
    private List<RevealedPrize> peekedPrizes;

    /**
     * A single prize card entry with its position index in the prize zone.
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevealedPrize {
        private int index;
        private Card card;
    }
}
