package ar.edu.utn.frc.tup.piii.engine.events;

public class NoOpGameEventPublisher implements GameEventPublisher {
    @Override
    public void publish(GameEvent event) {
        // No operation — used for testing engine components without event infrastructure
    }
}
