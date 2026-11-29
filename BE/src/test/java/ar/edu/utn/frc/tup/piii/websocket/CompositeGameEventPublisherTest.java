package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.engine.events.GameEvent;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.events.TurnEndedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CompositeGameEventPublisherTest {

    @Mock
    private WebSocketGameEventPublisher webSocketPublisher;

    @Mock
    private GameEventPublisher webhookListener;

    private CompositeGameEventPublisher composite;

    @BeforeEach
    void setUp() {
        composite = new CompositeGameEventPublisher(webSocketPublisher, webhookListener);
    }

    @Test
    @DisplayName("publish fans out to both websocket and webhook publishers")
    void publish_fansOutToBothPublishers() {
        GameEvent event = new TurnEndedEvent("g1", "p1", 3, Instant.now(), "p2");

        composite.publish(event);

        verify(webSocketPublisher).publish(event);
        verify(webhookListener).publish(event);
    }

    @Test
    @DisplayName("publish is called in order: websocket first, then webhook")
    void publish_orderedFanout_noInterference() {
        GameEvent event = new TurnEndedEvent("g2", "p2", 1, Instant.now(), "p1");

        composite.publish(event);

        org.mockito.InOrder inOrder = org.mockito.Mockito.inOrder(webSocketPublisher, webhookListener);
        inOrder.verify(webSocketPublisher).publish(event);
        inOrder.verify(webhookListener).publish(event);
    }
}
