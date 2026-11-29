package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;

import java.util.Map;

public class SelectionResolver {

    private static final Map<String, PendingDecisionHandler> HANDLERS = Map.ofEntries(
            Map.entry("CHOOSE_FIRST_PLAYER",          new ChooseFirstPlayerHandler()),
            Map.entry("CHOOSE_INITIAL_ACTIVE",         new ChooseInitialActiveHandler()),
            Map.entry("CHOOSE_INITIAL_BENCH",          new ChooseInitialBenchHandler()),
            Map.entry("CHOOSE_MULLIGAN_DRAWS",         new ChooseMulliganDrawsHandler()),
            Map.entry("SEARCH_POKEMON",                new SearchPokemonHandler()),
            Map.entry("REVIVE_POKEMON",                new RevivePokemonHandler()),
            Map.entry("SEARCH_SUPPORTER",              new SearchSupporterHandler()),
            Map.entry("GRABBER_TO_BOTTOM",             new GrabberToBottomHandler()),
            Map.entry("ERIKA_INVITATION",              new ErikaInvitationHandler()),
            Map.entry("SEARCH_DECK_ANY_CARD",          new SearchDeckAnyCardHandler()),
            Map.entry("SEARCH_STAGE2_TO_BENCH",        new SearchStage2ToBenchHandler()),
            Map.entry("REORDER_TOP_DECK",              new ReorderTopDeckHandler()),
            Map.entry("OPPONENT_TOP_REVEAL",           new OpponentTopRevealHandler()),
            Map.entry("ATTACH_FROM_DISCARD_TO_BENCH",  new AttachFromDiscardToBenchHandler()),
            Map.entry("EVOLVE_FROM_DECK",              new EvolveFromDeckHandler()),
            Map.entry("CHOOSE_ACTIVE_PROMOTION",       new ChooseActivePromotionHandler()),
            Map.entry("CHOOSE_PRIZE_CARD",             new ChoosePrizeCardHandler()),
            Map.entry("PEEK_PRIZE",                    new PrizeVisibilityHandler()),
            Map.entry("REVEAL_PRIZE",                  new PrizeVisibilityHandler()),
            Map.entry("SWAP_PRIZE",                    new PrizeVisibilityHandler()),
            Map.entry("PLAY_FROM_PRIZE",               new PlayFromPrizeHandler()),
            Map.entry("CHOOSE_BENCH_DISCARD",          new ChooseBenchDiscardHandler())
    );

    private final ActionContext ctx;

    public SelectionResolver(ActionContext ctx) {
        this.ctx = ctx;
    }

    public GameState resolve(ResolveSelectionAction action, GameState state) {
        GameEventPublisher pub = ctx.publisher();
        PendingDecision pending = state.getPendingDecision();
        if (pending == null) {
            throw new RuleViolationException("No pending decision to resolve");
        }
        if (!pending.getPlayerId().equals(action.playerId())) {
            throw new RuleViolationException("It is not your decision to resolve");
        }
        PendingDecisionHandler handler = HANDLERS.get(pending.getType());
        if (handler == null) {
            throw new RuleViolationException("Unknown pending decision type: " + pending.getType());
        }
        if (handler.requiresOptionValidation()
                && !pending.getRevealedOptions().contains(action.selectedCardId())) {
            throw new RuleViolationException("Selected card is not among the revealed options");
        }
        return handler.resolve(action, state, pending, ctx, pub);
    }
}
