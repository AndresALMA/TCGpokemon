package ar.edu.utn.frc.tup.piii.engine.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PendingDecisionTest {

    // ── getType: null type returns null ──────────────────────────────────────

    @Test
    void getType_nullType_returnsNull() {
        PendingDecision pd = new PendingDecision();  // no-arg constructor → type = null
        assertNull(pd.getType());
    }

    @Test
    void getType_nonNullType_returnsName() {
        PendingDecision pd = new PendingDecision("CHOOSE_FIRST_PLAYER", "p1", List.of(), null);
        assertEquals("CHOOSE_FIRST_PLAYER", pd.getType());
    }

    // ── setType(String): parses and applies defaults ─────────────────────────

    @Test
    void setType_string_parsesAndAppliesDefaults() {
        PendingDecision pd = new PendingDecision("CHOOSE_FIRST_PLAYER", "p1", List.of("p1", "p2"), null);
        pd.setType("CHOOSE_INITIAL_ACTIVE");
        assertEquals("CHOOSE_INITIAL_ACTIVE", pd.getType());
        assertEquals(PendingDecision.SelectionKind.CARD, pd.getSelectionKind());
    }

    // ── setType(PendingDecisionType): sets and applies defaults ──────────────

    @Test
    void setType_enum_setsTypeAndAppliesDefaults() {
        PendingDecision pd = new PendingDecision("CHOOSE_FIRST_PLAYER", "p1", List.of(), null);
        pd.setType(PendingDecisionType.REORDER_TOP_DECK);
        assertEquals("REORDER_TOP_DECK", pd.getType());
        assertEquals(PendingDecision.SelectionKind.ORDER, pd.getSelectionKind());
    }

    // ── setRevealedOptions: updates allowedValues and re-applies defaults ────

    @Test
    void setRevealedOptions_updatesAllowedValues() {
        PendingDecision pd = new PendingDecision("CHOOSE_FIRST_PLAYER", "p1", new ArrayList<>(List.of("p1")), null);
        pd.setRevealedOptions(List.of("p1", "p2"));
        assertEquals(List.of("p1", "p2"), pd.getAllowedValues());
    }

    @Test
    void setRevealedOptions_nullType_doesNotCrash() {
        PendingDecision pd = new PendingDecision();  // type = null
        pd.setRevealedOptions(List.of("a", "b"));  // applyDefaults with null type → early return
        assertNull(pd.getType());
    }

    // ── defaultMinSelections: 0 for optional-choice types ────────────────────

    @Test
    void minSelections_choosInitialBench_isZero() {
        PendingDecision pd = new PendingDecision("CHOOSE_INITIAL_BENCH", "p1", List.of("card-1"), null);
        assertEquals(0, pd.getMinSelections());
    }

    @Test
    void minSelections_searchSupporter_isZero() {
        PendingDecision pd = new PendingDecision("SEARCH_SUPPORTER", "p1", List.of("card-1"), null);
        assertEquals(0, pd.getMinSelections());
    }

    @Test
    void minSelections_searchStage2ToBench_isZero() {
        PendingDecision pd = new PendingDecision("SEARCH_STAGE2_TO_BENCH", "p1", List.of(), null);
        assertEquals(0, pd.getMinSelections());
    }

    @Test
    void minSelections_default_isOne() {
        PendingDecision pd = new PendingDecision("SEARCH_POKEMON", "p1", List.of("card-1"), null);
        assertEquals(1, pd.getMinSelections());
    }

    // ── defaultMay: true for optional types ─────────────────────────────────

    @Test
    void may_choosInitialBench_isTrue() {
        PendingDecision pd = new PendingDecision("CHOOSE_INITIAL_BENCH", "p1", List.of(), null);
        assertTrue(pd.getMay());
    }

    @Test
    void may_opponentTopReveal_isTrue() {
        PendingDecision pd = new PendingDecision("OPPONENT_TOP_REVEAL", "p1", List.of(), null);
        assertTrue(pd.getMay());
    }

    @Test
    void may_searchPokemon_isFalse() {
        PendingDecision pd = new PendingDecision("SEARCH_POKEMON", "p1", List.of(), null);
        assertFalse(pd.getMay());
    }

    // ── defaultSelectionKind covers all cases ────────────────────────────────

    @Test
    void selectionKind_chooseFirstPlayer_isValue() {
        PendingDecision pd = new PendingDecision("CHOOSE_FIRST_PLAYER", "p1", List.of("p1", "p2"), null);
        assertEquals(PendingDecision.SelectionKind.VALUE, pd.getSelectionKind());
    }

    @Test
    void selectionKind_chooseMulliganDraws_isValue() {
        PendingDecision pd = new PendingDecision("CHOOSE_MULLIGAN_DRAWS", "p1", List.of("0", "1"), null);
        assertEquals(PendingDecision.SelectionKind.VALUE, pd.getSelectionKind());
    }

    @Test
    void selectionKind_chooseActivePromotion_isTarget() {
        PendingDecision pd = new PendingDecision("CHOOSE_ACTIVE_PROMOTION", "p1", List.of("BENCH_0"), null);
        assertEquals(PendingDecision.SelectionKind.TARGET, pd.getSelectionKind());
    }

    @Test
    void selectionKind_choosePrizeCard_isTarget() {
        PendingDecision pd = new PendingDecision("CHOOSE_PRIZE_CARD", "p1", List.of("PRIZE_0"), null);
        assertEquals(PendingDecision.SelectionKind.TARGET, pd.getSelectionKind());
    }

    @Test
    void selectionKind_reorderTopDeck_isOrder() {
        PendingDecision pd = new PendingDecision("REORDER_TOP_DECK", "p1", List.of("card-1", "card-2"), null);
        assertEquals(PendingDecision.SelectionKind.ORDER, pd.getSelectionKind());
    }

    @Test
    void selectionKind_searchPokemon_isCard() {
        PendingDecision pd = new PendingDecision("SEARCH_POKEMON", "p1", List.of("card-1"), null);
        assertEquals(PendingDecision.SelectionKind.CARD, pd.getSelectionKind());
    }

    @Test
    void selectionKind_attachFromDiscardToBench_isTarget() {
        PendingDecision pd = new PendingDecision("ATTACH_FROM_DISCARD_TO_BENCH", "p1", List.of("e-1"), null);
        assertEquals(PendingDecision.SelectionKind.TARGET, pd.getSelectionKind());
    }

    @Test
    void selectionKind_peekPrize_isTarget() {
        PendingDecision pd = new PendingDecision("PEEK_PRIZE", "p1", List.of(), null);
        assertEquals(PendingDecision.SelectionKind.TARGET, pd.getSelectionKind());
    }
}
