package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Fans out every {@link GameEvent} to the WebSocket broadcaster and the external-site webhook
 * listener, so the engine/services keep injecting a single {@link GameEventPublisher} (Fase 2).
 */
@Primary
@Component
public class CompositeGameEventPublisher implements GameEventPublisher {

    private final WebSocketGameEventPublisher webSocketPublisher;
    private final GameEventPublisher webhookListener;

    public CompositeGameEventPublisher(WebSocketGameEventPublisher webSocketPublisher,
                                        @Qualifier("webhookGameEventListener") GameEventPublisher webhookListener) {
        this.webSocketPublisher = webSocketPublisher;
        this.webhookListener = webhookListener;
    }

    @Override
    public void publish(GameEvent event) {
        webSocketPublisher.publish(event);
        webhookListener.publish(event);
    }
}
