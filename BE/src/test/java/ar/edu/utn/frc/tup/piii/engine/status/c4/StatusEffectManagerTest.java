package ar.edu.utn.frc.tup.piii.engine.status.c4;

import ar.edu.utn.frc.tup.piii.engine.enums.ExclusiveStatusCondition;
import ar.edu.utn.frc.tup.piii.engine.events.StatusAppliedEvent;
import ar.edu.utn.frc.tup.piii.engine.setup.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StatusEffectManagerTest {

    @Test
    void sleep_onTails_stayAsleep_onHeads_wakeUp() {
        GameState tailsState = state(new FixedCoinFlipper(false));
        PokemonInPlay tailsActive = tailsState.getPlayer1().getActivePokemon();
        StatusEffectManager tailsManager = new StatusEffectManager(new FixedCoinFlipper(false));
        tailsManager.applyExclusive(tailsActive, ExclusiveStatusCondition.ASLEEP, 1);
        tailsManager.processBetweenTurns(tailsState, 1, event -> { });
        assertEquals(ExclusiveStatusCondition.ASLEEP, tailsActive.getStatusConditions().getExclusiveCondition());

        GameState headsState = state(new FixedCoinFlipper(true));
        PokemonInPlay headsActive = headsState.getPlayer1().getActivePokemon();
        StatusEffectManager headsManager = new StatusEffectManager(new FixedCoinFlipper(true));
        headsManager.applyExclusive(headsActive, ExclusiveStatusCondition.ASLEEP, 1);
        headsManager.processBetweenTurns(headsState, 1, event -> { });
        assertNull(headsActive.getStatusConditions().getExclusiveCondition());
    }

    @Test
    void status_burnedAndPoisoned_coexistAndProcessInOrder() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(false));
        GameState state = state(new FixedCoinFlipper(false));
        PokemonInPlay active = state.getPlayer1().getActivePokemon();
        manager.applyPoisoned(active);
        manager.applyBurned(active);

        manager.processBetweenTurns(state, 1, event -> { });

        assertTrue(active.getStatusConditions().isPoisoned());
        assertTrue(active.getStatusConditions().isBurned());
        assertEquals(3, active.getDamageCounters());
    }

    @Test
    void burned_onHeads_appliesDamageAndCuresBurned() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(true));
        GameState state = state(new FixedCoinFlipper(true));
        PokemonInPlay active = state.getPlayer1().getActivePokemon();
        manager.applyBurned(active);

        manager.processBetweenTurns(state, 1, event -> { });

        // Debe aplicar 2 contadores de daño obligatoriamente
        assertEquals(2, active.getDamageCounters());
        // Debe haberse curado
        assertFalse(active.getStatusConditions().isBurned());
    }

    @Test
    void burned_onTails_appliesDamageAndKeepsBurned() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(false));
        GameState state = state(new FixedCoinFlipper(false));
        PokemonInPlay active = state.getPlayer1().getActivePokemon();
        manager.applyBurned(active);

        manager.processBetweenTurns(state, 1, event -> { });

        // Debe aplicar 2 contadores de daño
        assertEquals(2, active.getDamageCounters());
        // Debe seguir quemado
        assertTrue(active.getStatusConditions().isBurned());
    }

    @Test
    void clearConditions_onRetreat_allCleared() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(false));
        PokemonInPlay active = state(new FixedCoinFlipper(false)).getPlayer1().getActivePokemon();
        manager.applyBurned(active);
        manager.applyPoisoned(active);
        manager.applyExclusive(active, ExclusiveStatusCondition.CONFUSED, 1);

        manager.clearOnRetreat(active);

        assertFalse(active.getStatusConditions().hasAnyCondition());
    }

    @Test
    void clearConditions_onEvolve_allCleared() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(false));
        PokemonInPlay active = state(new FixedCoinFlipper(false)).getPlayer1().getActivePokemon();
        manager.applyBurned(active);
        manager.applyPoisoned(active);
        manager.applyExclusive(active, ExclusiveStatusCondition.CONFUSED, 1);

        manager.clearOnEvolve(active);

        assertFalse(active.getStatusConditions().hasAnyCondition());
    }

    @Test
    void paralysis_clearsOnlyAfterLaterTurn() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(false));
        GameState state = state(new FixedCoinFlipper(false));
        PokemonInPlay active = state.getPlayer1().getActivePokemon();
        manager.applyExclusive(active, ExclusiveStatusCondition.PARALYZED, 2);

        manager.processBetweenTurns(state, 2, event -> { });
        assertEquals(ExclusiveStatusCondition.PARALYZED, active.getStatusConditions().getExclusiveCondition());

        manager.processBetweenTurns(state, 3, event -> { });
        assertNull(active.getStatusConditions().getExclusiveCondition());
    }

    private GameState state(CoinFlipper ignored) {
        GameState state = new GameState();
        state.setGameId("game");
        state.setTurn(1);
        state.setPlayer1(player("p1"));
        state.setPlayer2(player("p2"));
        return state;
    }

    private GameState.PlayerState player(String id) {
        GameState.PlayerState player = new GameState.PlayerState();
        player.setPlayerId(id);
        player.setBench(new ArrayList<>());
        PokemonInPlay active = new PokemonInPlay();
        PokemonCard card = new PokemonCard();
        card.setName(id + "-active");
        active.setCard(card);
        player.setActivePokemon(active);
        return player;
    }

    // ── poison processing ─────────────────────────────────────────────────────

    @Test
    void poisoned_addsExactlyOneCounter() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(false));
        GameState state = state(new FixedCoinFlipper(false));
        PokemonInPlay active = state.getPlayer1().getActivePokemon();
        manager.applyPoisoned(active);

        manager.processBetweenTurns(state, 1, event -> { });

        assertEquals(1, active.getDamageCounters(),
                "POISON must add exactly 1 damage counter per between-turn tick");
        assertTrue(active.getStatusConditions().isPoisoned(),
                "POISON does not auto-cure — condition must remain");
    }

    // ── both players processed ────────────────────────────────────────────────

    @Test
    void processBetweenTurns_processesBothPlayerActives() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(false));
        GameState state = state(new FixedCoinFlipper(false));
        manager.applyPoisoned(state.getPlayer1().getActivePokemon());
        manager.applyPoisoned(state.getPlayer2().getActivePokemon());

        manager.processBetweenTurns(state, 1, event -> { });

        assertEquals(1, state.getPlayer1().getActivePokemon().getDamageCounters(),
                "Player1 active must take POISON damage");
        assertEquals(1, state.getPlayer2().getActivePokemon().getDamageCounters(),
                "Player2 active must also take POISON damage — both are processed");
    }

    // ── event publishing ──────────────────────────────────────────────────────

    @Test
    void poisoned_publishesStatusAppliedEvent() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(false));
        GameState state = state(new FixedCoinFlipper(false));
        manager.applyPoisoned(state.getPlayer1().getActivePokemon());

        List<Object> events = new ArrayList<>();
        manager.processBetweenTurns(state, 1, events::add);

        long poisonEvents = events.stream()
                .filter(e -> e instanceof StatusAppliedEvent se && "POISONED".equals(se.statusName()))
                .count();
        assertEquals(1, poisonEvents, "One StatusAppliedEvent(POISONED) must be published");
    }

    @Test
    void burned_publishesStatusAppliedEvent() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(false));
        GameState state = state(new FixedCoinFlipper(false));
        manager.applyBurned(state.getPlayer1().getActivePokemon());

        List<Object> events = new ArrayList<>();
        manager.processBetweenTurns(state, 1, events::add);

        long burnEvents = events.stream()
                .filter(e -> e instanceof StatusAppliedEvent se && "BURNED".equals(se.statusName()))
                .count();
        assertEquals(1, burnEvents, "One StatusAppliedEvent(BURNED) must be published");
    }

    // ── clearOnRetreat / clearOnEvolve: deferred counters and weakness override ──

    @Test
    void clearOnRetreat_alsoResetsPendingDamageCounters() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(false));
        PokemonInPlay active = state(new FixedCoinFlipper(false)).getPlayer1().getActivePokemon();
        active.setPendingDamageCountersEndOfTurn(3);

        manager.clearOnRetreat(active);

        assertEquals(0, active.getPendingDamageCountersEndOfTurn(),
                "clearOnRetreat must reset pending damage counters (G21)");
    }

    @Test
    void clearOnRetreat_alsoResetsWeaknessTypeOverride() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(false));
        PokemonInPlay active = state(new FixedCoinFlipper(false)).getPlayer1().getActivePokemon();
        active.setWeaknessTypeOverride("Fire");

        manager.clearOnRetreat(active);

        assertNull(active.getWeaknessTypeOverride(),
                "clearOnRetreat must clear weaknessTypeOverride (G29 Conversion 4)");
    }

    @Test
    void clearOnEvolve_alsoResetsPendingDamageCounters() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(false));
        PokemonInPlay active = state(new FixedCoinFlipper(false)).getPlayer1().getActivePokemon();
        active.setPendingDamageCountersEndOfTurn(5);

        manager.clearOnEvolve(active);

        assertEquals(0, active.getPendingDamageCountersEndOfTurn(),
                "clearOnEvolve must reset pending damage counters (G21)");
    }

    @Test
    void clearOnEvolve_alsoResetsWeaknessTypeOverride() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(false));
        PokemonInPlay active = state(new FixedCoinFlipper(false)).getPlayer1().getActivePokemon();
        active.setWeaknessTypeOverride("Water");

        manager.clearOnEvolve(active);

        assertNull(active.getWeaknessTypeOverride(),
                "clearOnEvolve must clear weaknessTypeOverride (G29 Conversion 4)");
    }

    // ── PARALYZED same-turn does not clear ───────────────────────────────────

    @Test
    void paralysis_sameTurn_doesNotClear() {
        StatusEffectManager manager = new StatusEffectManager(new FixedCoinFlipper(false));
        GameState state = state(new FixedCoinFlipper(false));
        PokemonInPlay active = state.getPlayer1().getActivePokemon();
        manager.applyExclusive(active, ExclusiveStatusCondition.PARALYZED, 3);

        manager.processBetweenTurns(state, 3, event -> { });

        assertEquals(ExclusiveStatusCondition.PARALYZED, active.getStatusConditions().getExclusiveCondition(),
                "PARALYZED applied on the current turn must NOT auto-cure in the same between-turns tick");
    }

    private static class FixedCoinFlipper extends CoinFlipper {
        private final boolean result;

        FixedCoinFlipper(boolean result) {
            this.result = result;
        }

        @Override
        public boolean flip(GameState state) {
            return result;
        }
    }
}
