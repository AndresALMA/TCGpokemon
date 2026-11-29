package ar.edu.utn.frc.tup.piii.engine.actions;

import java.util.List;

/**
 * Resolves an open {@link ar.edu.utn.frc.tup.piii.engine.state.PendingDecision}
 * by providing the card ID(s) the player chose from the revealed options.
 *
 * <p>For single-selection decisions (most card searches), use {@code selectedCardId}.
 * For multi-selection decisions (e.g. CHOOSE_PRIZE_CARD, REORDER_TOP_DECK), use
 * {@code selectedIds} — a list of token IDs in the order chosen by the player.
 * If both are present, {@code selectedIds} takes priority for multi-select resolvers.
 */
public record ResolveSelectionAction(
        String gameId,
        String playerId,
        String selectedCardId,
        List<String> selectedIds
) implements PlayerAction {

    /** Convenience constructor for single-selection (backwards-compatible). */
    public ResolveSelectionAction(String gameId, String playerId, String selectedCardId) {
        this(gameId, playerId, selectedCardId, null);
    }
}
