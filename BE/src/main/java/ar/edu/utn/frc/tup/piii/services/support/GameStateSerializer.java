package ar.edu.utn.frc.tup.piii.services.support;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

/** Serializes/deserializes the engine {@link GameState} to/from the JSONB snapshot column. */
@Component
public class GameStateSerializer {

    private final ObjectMapper objectMapper;

    public GameStateSerializer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String serialize(GameState state) {
        try {
            return objectMapper.writeValueAsString(state);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize game state", e);
        }
    }

    public GameState deserialize(String json) {
        try {
            return objectMapper.readValue(json, GameState.class);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to deserialize game state", e);
        }
    }

    public String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize value", e);
        }
    }
}
