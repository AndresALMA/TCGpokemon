package ar.edu.utn.frc.tup.piii.engine.state;

import java.util.Arrays;

public enum PendingDecisionType {
    CHOOSE_FIRST_PLAYER,
    CHOOSE_INITIAL_ACTIVE,
    CHOOSE_INITIAL_BENCH,
    CHOOSE_MULLIGAN_DRAWS,
    CHOOSE_ACTIVE_PROMOTION,
    SEARCH_POKEMON,
    EVOLVE_FROM_DECK,
    REVIVE_POKEMON,
    SEARCH_SUPPORTER,
    SEARCH_DECK_ANY_CARD,
    SEARCH_STAGE2_TO_BENCH,
    REORDER_TOP_DECK,
    OPPONENT_TOP_REVEAL,
    ATTACH_FROM_DISCARD_TO_BENCH,
    GRABBER_TO_BOTTOM,
    ERIKA_INVITATION,
    CHOOSE_PRIZE_CARD,
    PEEK_PRIZE,
    REVEAL_PRIZE,
    SWAP_PRIZE,
    PLAY_FROM_PRIZE,
    CHOOSE_BENCH_DISCARD;

    public static PendingDecisionType fromWire(String value) {
        return Arrays.stream(values())
                .filter(type -> type.name().equals(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown pending decision type: " + value));
    }
}
