package ar.edu.utn.frc.tup.piii.engine.events;

import org.junit.jupiter.api.Test;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class NoOpGameEventPublisherTest {

    @Test
    void publish_acceptsAnyGameEvent() {
        GameEventPublisher publisher = new NoOpGameEventPublisher();
        GameEvent event = new TurnEndedEvent("g1", "p1", 1, Instant.now(), "p2");

        assertDoesNotThrow(() -> publisher.publish(event),
                "Should accept GameEvent without throwing");
    }

    @Test
    void publish_nullEvent_doesNotThrow() {
        GameEventPublisher publisher = new NoOpGameEventPublisher();

        assertDoesNotThrow(() -> publisher.publish(null),
                "Should handle null events gracefully");
    }

    @Test
    void publish_multipleEvents_doesNotThrow() {
        GameEventPublisher publisher = new NoOpGameEventPublisher();

        for (int i = 0; i < 100; i++) {
            GameEvent event = new TurnEndedEvent("g1", "p1", i, Instant.now(), "p2");
            assertDoesNotThrow(() -> publisher.publish(event));
        }
    }
}
