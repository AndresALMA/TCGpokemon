package ar.edu.utn.frc.tup.piii.services.support;

import ar.edu.utn.frc.tup.piii.dtos.requests.ActionRequest;
import ar.edu.utn.frc.tup.piii.engine.actions.*;

import java.util.ArrayList;

/**
 * Translates a transport-layer {@link ActionRequest} DTO into the engine's sealed
 * {@link PlayerAction} hierarchy. Kept separate from the command service so the
 * switch wiring can be unit-tested in isolation.
 *
 * <h2>Action catalogue</h2>
 * <table border="1">
 *   <tr><th>Type</th><th>Required fields</th><th>Optional fields</th><th>Notes</th></tr>
 *   <tr><td>DRAW</td><td>—</td><td>—</td><td>Triggers the mandatory draw phase at turn start.</td></tr>
 *   <tr><td>END_TURN</td><td>—</td><td>—</td><td>Advances the turn counter and swaps the active player.</td></tr>
 *   <tr><td>PLAY_BASIC</td><td>handIndex</td><td>—</td><td>Places a Basic Pokémon from hand onto the bench.</td></tr>
 *   <tr><td>PLAY_TRAINER</td><td>handIndex</td><td>targetBenchIndex, discardIndices</td><td>Plays a Trainer card; cost/effect resolved by EffectRegistry.</td></tr>
 *   <tr><td>ATTACH_ENERGY</td><td>handIndex</td><td>targetBenchIndex (−1 = Active)</td><td>Once-per-turn energy attachment rule is enforced by RuleValidator.</td></tr>
 *   <tr><td>RETREAT</td><td>—</td><td>targetBenchIndex (−1 = no bench), energyIndicesToDiscard</td><td>Retreat cost is validated against the Active Pokémon's retreat cost.</td></tr>
 *   <tr><td>EVOLVE</td><td>handIndex, targetBenchIndex</td><td>—</td><td>Evolves the target slot; turnsInPlay ≥ 1 enforced by RuleValidator.</td></tr>
 *   <tr><td>USE_ABILITY</td><td>—</td><td>sourceBenchIndex (−1 = Active), abilityName, targetBenchIndex</td><td>Once-per-turn flag tracked by AbilityDispatcher.</td></tr>
 *   <tr><td>USE_STADIUM</td><td>selectedCardId</td><td>—</td><td>Player-activated Stadium effect (G31); one use per turn per player.</td></tr>
 *   <tr><td>ATTACK</td><td>attackIndex OR handIndex (legacy fallback)</td><td>attackTargetBenchIndex, attackSecondTargetBenchIndex, optionalEffectOptIn, selectedCardIds</td><td>Full attack pipeline: modify → damage → after-damage → KO check.</td></tr>
 *   <tr><td>RESOLVE_SELECTION</td><td>selectedCardId</td><td>—</td><td>Resolves a pending {@link ar.edu.utn.frc.tup.piii.engine.state.PendingDecision} (search, revive, etc.).</td></tr>
 * </table>
 *
 * <h2>Validation contract</h2>
 * <ul>
 *   <li>Required integer indices (e.g. {@code handIndex}) must be {@code >= 0}; null or negative
 *       values surface as {@link IllegalArgumentException} → HTTP 400.</li>
 *   <li>Required string fields (e.g. {@code selectedCardId}) must be non-null and non-blank.</li>
 *   <li>Optional indices default to {@code -1} (meaning "Active Pokémon slot") when absent.</li>
 *   <li>Unknown action types throw {@link IllegalArgumentException} → HTTP 400.</li>
 * </ul>
 */
public final class ActionRequestConverter {

    private ActionRequestConverter() {
    }

    public static PlayerAction convert(String gameId, ActionRequest request) {
        return switch (request.type()) {
            // DRAW Action: Triggers turn draw phase
            case "DRAW" -> new DrawAction(gameId, request.playerId());
            // END_TURN Action: Ends the current player's turn phase
            case "END_TURN" -> new EndTurnAction(gameId, request.playerId());
            // PLAY_BASIC Action: Plays a basic Pokemon from hand to bench
            case "PLAY_BASIC" -> new PlayBasicAction(gameId, request.playerId(),
                    required(request.handIndex(), "handIndex", request.type()));
            // PLAY_TRAINER Action: Plays trainer card from hand with optional bench targets or discards
            case "PLAY_TRAINER" -> new PlayTrainerAction(gameId, request.playerId(),
                    required(request.handIndex(), "handIndex", request.type()),
                    request.targetBenchIndex(), request.discardIndices());
            // ATTACH_ENERGY Action: Attaches energy card from hand to a target active (-1) or bench Pokemon
            case "ATTACH_ENERGY" -> new AttachEnergyAction(gameId, request.playerId(),
                    required(request.handIndex(), "handIndex", request.type()),
                    request.targetBenchIndex() != null ? request.targetBenchIndex() : -1);
            // RETREAT Action: Retreats active Pokemon to a target bench position paying energy costs
            case "RETREAT" -> new RetreatAction(gameId, request.playerId(),
                    request.targetBenchIndex() != null ? request.targetBenchIndex() : -1,
                    request.energyIndicesToDiscard() != null ? request.energyIndicesToDiscard() : new ArrayList<>());
            // EVOLVE Action: Evolves a target Pokemon in play using an evolution card from hand
            case "EVOLVE" -> new EvolveAction(gameId, request.playerId(),
                    required(request.handIndex(), "handIndex", request.type()),
                    // -1 is a valid target meaning the Active Pokémon (see EvolveAction / RuleValidator.canEvolve)
                    requirePresent(request.targetBenchIndex(), "targetBenchIndex", request.type()));
            // USE_ABILITY Action: Triggers an active/passive Pokemon ability in play
            case "USE_ABILITY" -> new UseAbilityAction(gameId, request.playerId(),
                    request.sourceBenchIndex() != null ? request.sourceBenchIndex() : -1,
                    request.abilityName(),
                    request.targetBenchIndex());
            // USE_STADIUM Action: Triggers the once-per-turn player-activated Stadium effect (G31)
            case "USE_STADIUM" -> new UseStadiumAction(gameId, request.playerId(),
                    request.selectedCardId());
            // ATTACK Action: Triggers active Pokemon attack pipeline
            case "ATTACK" -> new AttackAction(gameId, request.playerId(), attackIndex(request),
                    request.attackTargetBenchIndex(), request.attackSecondTargetBenchIndex(),
                    request.optionalEffectOptIn(), request.selectedCardIds());
            // RESOLVE_SELECTION Action: Resolves selectors and search decisions.
            // selectedIds (multi-select) takes priority; falls back to single selectedId.
            case "RESOLVE_SELECTION" -> new ResolveSelectionAction(gameId, request.playerId(),
                    selectedId(request), request.selectedIds());
            default -> throw new IllegalArgumentException("Unknown action type: " + request.type());
        };
    }

    private static int attackIndex(ActionRequest request) {
        if (request.attackIndex() != null) {
            return request.attackIndex();
        }
        return required(request.handIndex(), "attackIndex", request.type());
    }

    private static String selectedId(ActionRequest request) {
        if (request.selectedCardId() != null && !request.selectedCardId().isBlank()) {
            return request.selectedCardId();
        }
        if (request.chooseFirstPlayer() != null) {
            return request.chooseFirstPlayer() ? "GO_FIRST" : "GO_SECOND";
        }
        if (Boolean.TRUE.equals(request.initialBenchDone())) {
            return "DONE";
        }
        if (request.mulliganDrawCount() != null) {
            return "DRAW_" + request.mulliganDrawCount();
        }
        if (request.selectedIds() != null && !request.selectedIds().isEmpty()) {
            return request.selectedIds().get(0);
        }
        if (request.selectedCardIds() != null && !request.selectedCardIds().isEmpty()) {
            return request.selectedCardIds().get(0);
        }
        return required(request.selectedCardId(), "selectedCardId", request.type());
    }

    private static int required(Integer value, String field, String type) {
        if (value == null) {
            throw new IllegalArgumentException(
                    "Action '" + type + "' requires '" + field + "'");
        }
        if (value < 0) {
            throw new IllegalArgumentException(
                    "Action '" + type + "' field '" + field + "' must be >= 0, got: " + value);
        }
        return value;
    }

    /** Like {@link #required(Integer, String, String)} but accepts -1 (the Active-Pokémon sentinel). */
    private static int requirePresent(Integer value, String field, String type) {
        if (value == null) {
            throw new IllegalArgumentException(
                    "Action '" + type + "' requires '" + field + "'");
        }
        return value;
    }

    private static String required(String value, String field, String type) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Action '" + type + "' requires '" + field + "'");
        }
        return value;
    }
}
