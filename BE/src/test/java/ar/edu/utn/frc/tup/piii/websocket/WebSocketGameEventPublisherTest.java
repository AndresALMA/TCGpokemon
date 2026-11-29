package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.engine.events.AttackedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.CardPlayedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.DamageDealtEvent;
import ar.edu.utn.frc.tup.piii.engine.events.EnergyAttachedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.EvolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.GameFinishedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.KnockoutEvent;
import ar.edu.utn.frc.tup.piii.engine.events.MulliganDeclaredEvent;
import ar.edu.utn.frc.tup.piii.engine.events.OpponentDrewExtraCardEvent;
import ar.edu.utn.frc.tup.piii.engine.events.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.events.StatusAppliedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.SuddenDeathStartedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.TurnEndedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class WebSocketGameEventPublisherTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    private WebSocketGameEventPublisher publisher;
    private static final Instant TS = Instant.parse("2026-01-01T00:00:00Z");

    @BeforeEach
    void setUp() {
        publisher = new WebSocketGameEventPublisher(messagingTemplate, new ObjectMapper().findAndRegisterModules());
    }

    private Map<?, ?> capturePayload(String gameId) {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/game/" + gameId + "/events"), captor.capture());
        assertInstanceOf(Map.class, captor.getValue());
        return (Map<?, ?>) captor.getValue();
    }

    @Nested
    @DisplayName("eventType switch — all arms covered")
    class EventTypeSwitch {

        @Test
        @DisplayName("CardPlayedEvent publishes type CARD_PLAYED")
        void cardPlayed_typeIsCardPlayed() {
            publisher.publish(new CardPlayedEvent("g1", "p1", 1, TS, "xy1-1", "Bulbasaur"));
            assertEquals("CARD_PLAYED", capturePayload("g1").get("type"));
        }

        @Test
        @DisplayName("EnergyAttachedEvent publishes type ENERGY_ATTACHED")
        void energyAttached_typeIsEnergyAttached() {
            publisher.publish(new EnergyAttachedEvent("g1", "p1", 2, TS, "xy1-8", "pip-active"));
            assertEquals("ENERGY_ATTACHED", capturePayload("g1").get("type"));
        }

        @Test
        @DisplayName("EvolvedEvent publishes type EVOLVED")
        void evolved_typeIsEvolved() {
            publisher.publish(new EvolvedEvent("g1", "p1", 3, TS, "xy1-1", "xy1-2"));
            assertEquals("EVOLVED", capturePayload("g1").get("type"));
        }

        @Test
        @DisplayName("AttackedEvent publishes type ATTACKED")
        void attacked_typeIsAttacked() {
            publisher.publish(new AttackedEvent("g1", "p1", 4, TS, "xy1-2", "Vine Whip", "opp-active"));
            assertEquals("ATTACKED", capturePayload("g1").get("type"));
        }

        @Test
        @DisplayName("DamageDealtEvent publishes type DAMAGE_DEALT")
        void damageDealt_typeIsDamageDealt() {
            publisher.publish(new DamageDealtEvent("g1", "p2", 4, TS, "opp-active", 30, 3));
            assertEquals("DAMAGE_DEALT", capturePayload("g1").get("type"));
        }

        @Test
        @DisplayName("KnockoutEvent publishes type KNOCKOUT")
        void knockout_typeIsKnockout() {
            publisher.publish(new KnockoutEvent("g1", "p1", 5, TS, "opp-active", 1));
            assertEquals("KNOCKOUT", capturePayload("g1").get("type"));
        }

        @Test
        @DisplayName("PrizeTakenEvent publishes type PRIZE_TAKEN")
        void prizeTaken_typeIsPrizeTaken() {
            publisher.publish(new PrizeTakenEvent("g1", "p1", 5, TS, 1, 5));
            assertEquals("PRIZE_TAKEN", capturePayload("g1").get("type"));
        }

        @Test
        @DisplayName("StatusAppliedEvent publishes type STATUS_APPLIED")
        void statusApplied_typeIsStatusApplied() {
            publisher.publish(new StatusAppliedEvent("g1", "p2", 6, TS, "opp-active", "POISONED"));
            assertEquals("STATUS_APPLIED", capturePayload("g1").get("type"));
        }

        @Test
        @DisplayName("TurnEndedEvent publishes type TURN_ENDED")
        void turnEnded_typeIsTurnEnded() {
            publisher.publish(new TurnEndedEvent("g1", "p1", 7, TS, "p2"));
            assertEquals("TURN_ENDED", capturePayload("g1").get("type"));
        }

        @Test
        @DisplayName("GameFinishedEvent publishes type GAME_FINISHED")
        void gameFinished_typeIsGameFinished() {
            publisher.publish(new GameFinishedEvent("g1", "p1", 10, TS, "p1", "PRIZES"));
            assertEquals("GAME_FINISHED", capturePayload("g1").get("type"));
        }

        @Test
        @DisplayName("MulliganDeclaredEvent publishes type MULLIGAN_DECLARED")
        void mulliganDeclared_typeIsMulliganDeclared() {
            publisher.publish(new MulliganDeclaredEvent("g1", "p2", 1, TS, 2));
            assertEquals("MULLIGAN_DECLARED", capturePayload("g1").get("type"));
        }

        @Test
        @DisplayName("OpponentDrewExtraCardEvent publishes type OPPONENT_DREW_EXTRA_CARD")
        void opponentDrewExtraCard_typeIsOpponentDrewExtraCard() {
            publisher.publish(new OpponentDrewExtraCardEvent("g1", "p1", 1, TS, 2));
            assertEquals("OPPONENT_DREW_EXTRA_CARD", capturePayload("g1").get("type"));
        }

        @Test
        @DisplayName("SuddenDeathStartedEvent publishes type SUDDEN_DEATH_STARTED")
        void suddenDeathStarted_typeIsSuddenDeathStarted() {
            publisher.publish(new SuddenDeathStartedEvent("g1", "p1", 8, TS));
            assertEquals("SUDDEN_DEATH_STARTED", capturePayload("g1").get("type"));
        }
    }
}
