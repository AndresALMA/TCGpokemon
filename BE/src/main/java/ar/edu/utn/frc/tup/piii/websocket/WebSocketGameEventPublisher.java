package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.engine.events.AttackedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.CardPlayedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.DamageDealtEvent;
import ar.edu.utn.frc.tup.piii.engine.events.EnergyAttachedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.EvolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.events.GameFinishedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.KnockoutEvent;
import ar.edu.utn.frc.tup.piii.engine.events.MulliganDeclaredEvent;
import ar.edu.utn.frc.tup.piii.engine.events.OpponentDrewExtraCardEvent;
import ar.edu.utn.frc.tup.piii.engine.events.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.events.StatusAppliedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.SuddenDeathStartedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.TurnEndedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class WebSocketGameEventPublisher implements GameEventPublisher {

    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;

    public WebSocketGameEventPublisher(SimpMessagingTemplate messagingTemplate, ObjectMapper objectMapper) {
        this.messagingTemplate = messagingTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publish(GameEvent event) {
        messagingTemplate.convertAndSend("/topic/game/" + event.gameId() + "/events", (Object) eventPayload(event));
    }

    private Map<String, Object> eventPayload(GameEvent event) {
        Map<String, Object> payload = objectMapper.convertValue(event, Map.class);
        payload.put("type", eventType(event));
        return payload;
    }

    private String eventType(GameEvent event) {
        return switch (event) {
            case CardPlayedEvent ignored -> "CARD_PLAYED";
            case EnergyAttachedEvent ignored -> "ENERGY_ATTACHED";
            case EvolvedEvent ignored -> "EVOLVED";
            case AttackedEvent ignored -> "ATTACKED";
            case DamageDealtEvent ignored -> "DAMAGE_DEALT";
            case KnockoutEvent ignored -> "KNOCKOUT";
            case PrizeTakenEvent ignored -> "PRIZE_TAKEN";
            case StatusAppliedEvent ignored -> "STATUS_APPLIED";
            case TurnEndedEvent ignored -> "TURN_ENDED";
            case GameFinishedEvent ignored -> "GAME_FINISHED";
            case MulliganDeclaredEvent ignored -> "MULLIGAN_DECLARED";
            case OpponentDrewExtraCardEvent ignored -> "OPPONENT_DREW_EXTRA_CARD";
            case SuddenDeathStartedEvent ignored -> "SUDDEN_DEATH_STARTED";
        };
    }
}
