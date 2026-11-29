package ar.edu.utn.frc.tup.piii.engine.status;

import ar.edu.utn.frc.tup.piii.engine.effects.registry.EffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.events.StatusAppliedEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.state.StatusEffectSet;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;

import java.time.Instant;

public class StatusEffectManager {

    private final CoinFlipper coinFlipper;
    private final EffectRegistry registry;

    public StatusEffectManager(CoinFlipper coinFlipper) {
        this(coinFlipper, null);
    }

    public StatusEffectManager(CoinFlipper coinFlipper, EffectRegistry registry) {
        this.coinFlipper = coinFlipper;
        this.registry = registry;
    }

    public void applyExclusive(PokemonInPlay pip, ExclusiveStatusCondition condition, int currentTurn) {
        effects(pip).applyExclusive(condition, currentTurn);
    }

    public void applyBurned(PokemonInPlay pip) {
        effects(pip).setBurned(true);
    }

    public void applyPoisoned(PokemonInPlay pip) {
        effects(pip).setPoisoned(true);
    }

    public void clearOnRetreat(PokemonInPlay pip) {
        effects(pip).clearAll();
        // G21: retreating removes effects placed on the Pokémon, including deferred damage counters
        pip.setPendingDamageCountersEndOfTurn(0);
        // G29 (Conversion 4): Weakness type override persists only while in the Active Spot
        pip.setWeaknessTypeOverride(null);
    }

    public void clearOnEvolve(PokemonInPlay pip) {
        effects(pip).clearAll();
        // G21: evolving removes effects placed on the Pokémon, including deferred damage counters
        pip.setPendingDamageCountersEndOfTurn(0);
        // G29 (Conversion 4): Weakness type override cleared on evolve (new Pokémon identity)
        pip.setWeaknessTypeOverride(null);
    }

    /**
     * Resolves between-turn status ticks for both players' active Pokémon in the order required by
     * the C4 plan §5: Poisoned (+1 counter) → Burned (coin: tails +2) → Asleep (coin: heads wakes) →
     * Paralyzed (clears if applied on a previous turn). Order matters: coin-driven effects consume
     * {@code rngSeed} sequentially so changing it would break reproducibility.
     */
    public void processBetweenTurns(GameState state, int currentTurn, GameEventPublisher pub) {
        processActive(state, state.getPlayer1(), currentTurn, pub);
        processActive(state, state.getPlayer2(), currentTurn, pub);
    }

    private void processActive(GameState state, GameState.PlayerState owner, int currentTurn, GameEventPublisher pub) {
        PokemonInPlay active = owner.getActivePokemon();
        if (active == null) {
            return;
        }
        StatusEffectSet fx = effects(active);
        String cardId = cardId(active.getCard());

        if (fx.isPoisoned()) {
            active.setDamageCounters(active.getDamageCounters() + 1);
            publishStatus(state, owner.getPlayerId(), pub, cardId, "POISONED");
        }
        if (fx.isBurned()) {
            active.setDamageCounters(active.getDamageCounters() + 2);
            publishStatus(state, owner.getPlayerId(), pub, cardId, "BURNED");
            if (coinFlipper.flip(state)) {
                fx.setBurned(false);
            }
        }
        if (fx.getExclusiveCondition() == ExclusiveStatusCondition.ASLEEP) {
            if (coinFlipper.flip(state)) {
                fx.clearExclusive();
            }
        } else if (fx.getExclusiveCondition() == ExclusiveStatusCondition.PARALYZED
                && fx.getExclusiveConditionAppliedTurn() != null
                && fx.getExclusiveConditionAppliedTurn() < currentTurn) {
            fx.clearExclusive();
        }

        if (registry != null) {
            registry.forPassive(cardId(active.getCard()))
                    .ifPresent(pe -> pe.processBetweenTurns(active, state));
            TrainerCard tool = active.getAttachedTool();
            if (tool != null && tool.getId() != null) {
                registry.forPassive(tool.getId())
                        .ifPresent(pe -> pe.processBetweenTurns(active, state));
            }
        }
    }

    private void publishStatus(GameState state, String playerId, GameEventPublisher pub,
                               String cardId, String statusName) {
        pub.publish(new StatusAppliedEvent(state.getGameId(), playerId, state.getTurn(),
                Instant.now(), cardId, statusName));
    }

    private StatusEffectSet effects(PokemonInPlay pip) {
        if (pip.getStatusConditions() == null) {
            pip.setStatusConditions(new StatusEffectSet());
        }
        return pip.getStatusConditions();
    }

    private String cardId(Card card) {
        if (card == null) {
            return "unknown";
        }
        return card.getId() != null ? card.getId() : card.getName();
    }
}
