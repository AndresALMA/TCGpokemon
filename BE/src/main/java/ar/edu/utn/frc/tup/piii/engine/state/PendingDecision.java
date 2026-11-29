package ar.edu.utn.frc.tup.piii.engine.state;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Represents an open player decision that must be resolved before any other action proceeds.
 * Used for multi-step card effects whose options are server-side (e.g. searching the deck).
 * Null on GameState means no pending decision.
 */
@Data
@NoArgsConstructor
public class PendingDecision {
    private PendingDecisionType type;
    private String playerId;
    private List<String> revealedOptions;
    private Integer minSelections;
    private Integer maxSelections;
    private List<String> allowedValues;
    private List<String> allowedActions;
    private SelectionKind selectionKind;
    private Boolean may;
    private String context;

    public PendingDecision(String type, String playerId, List<String> revealedOptions, String context) {
        this(PendingDecisionType.fromWire(type), playerId, revealedOptions, context);
    }

    public PendingDecision(PendingDecisionType type, String playerId, List<String> revealedOptions, String context) {
        this.type = type;
        this.playerId = playerId;
        this.revealedOptions = revealedOptions;
        this.context = context;
        applyDefaults();
    }

    public String getType() {
        return type == null ? null : type.name();
    }

    @JsonIgnore
    public PendingDecisionType getDecisionType() {
        return type;
    }

    public void setType(String type) {
        this.type = PendingDecisionType.fromWire(type);
        applyDefaults();
    }

    public void setType(PendingDecisionType type) {
        this.type = type;
        applyDefaults();
    }

    public void setRevealedOptions(List<String> revealedOptions) {
        this.revealedOptions = revealedOptions;
        applyDefaults();
    }

    private void applyDefaults() {
        if (type == null) {
            return;
        }
        this.allowedActions = List.of("RESOLVE_SELECTION");
        this.allowedValues = revealedOptions;
        this.minSelections = defaultMinSelections(type);
        this.maxSelections = 1;
        this.selectionKind = defaultSelectionKind(type);
        this.may = defaultMay(type);
    }

    private int defaultMinSelections(PendingDecisionType decisionType) {
        return switch (decisionType) {
            case CHOOSE_INITIAL_BENCH, SEARCH_SUPPORTER, SEARCH_STAGE2_TO_BENCH -> 0;
            default -> 1;
        };
    }

    private boolean defaultMay(PendingDecisionType decisionType) {
        return switch (decisionType) {
            case CHOOSE_INITIAL_BENCH, SEARCH_SUPPORTER, SEARCH_STAGE2_TO_BENCH, OPPONENT_TOP_REVEAL -> true;
            default -> false;
        };
    }

    private SelectionKind defaultSelectionKind(PendingDecisionType decisionType) {
        return switch (decisionType) {
            case CHOOSE_FIRST_PLAYER, CHOOSE_MULLIGAN_DRAWS, OPPONENT_TOP_REVEAL -> SelectionKind.VALUE;
            case CHOOSE_ACTIVE_PROMOTION, ATTACH_FROM_DISCARD_TO_BENCH,
                 CHOOSE_PRIZE_CARD, PEEK_PRIZE, REVEAL_PRIZE, SWAP_PRIZE,
                 PLAY_FROM_PRIZE, CHOOSE_BENCH_DISCARD -> SelectionKind.TARGET;
            case REORDER_TOP_DECK -> SelectionKind.ORDER;
            default -> SelectionKind.CARD;
        };
    }

    public enum SelectionKind {
        CARD,
        TARGET,
        VALUE,
        ORDER
    }
}
