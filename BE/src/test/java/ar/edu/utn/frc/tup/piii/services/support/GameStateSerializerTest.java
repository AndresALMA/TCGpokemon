package ar.edu.utn.frc.tup.piii.services.support;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GameStateSerializerTest {

    private GameStateSerializer serializer;

    @BeforeEach
    void setUp() {
        serializer = new GameStateSerializer(new ObjectMapper().findAndRegisterModules());
    }

    @Test
    @DisplayName("serialize → deserialize round-trip preserves gameId")
    void serializeDeserialize_roundTrip_preservesGameId() {
        GameState state = new GameState();
        state.setGameId("game-round-trip");

        String json = serializer.serialize(state);
        GameState restored = serializer.deserialize(json);

        assertEquals("game-round-trip", restored.getGameId());
    }

    @Test
    @DisplayName("serialize produces valid JSON string")
    void serialize_producesValidJson() {
        GameState state = new GameState();
        state.setGameId("g1");

        String json = serializer.serialize(state);

        assertNotNull(json);
        assertEquals(true, json.contains("gameId"));
    }

    @Test
    @DisplayName("deserialize invalid JSON throws IllegalStateException")
    void deserialize_invalidJson_throwsIllegalState() {
        assertThrows(IllegalStateException.class,
                () -> serializer.deserialize("{not valid json!!!}"));
    }

    @Test
    @DisplayName("toJson serializes arbitrary POJO to JSON string")
    void toJson_arbitraryObject_returnsJson() {
        Map<String, Integer> data = Map.of("hp", 120, "damage", 30);

        String json = serializer.toJson(data);

        assertNotNull(json);
        assertEquals(true, json.contains("hp"));
    }

    @Test
    @DisplayName("serialize with null state produces null JSON value")
    void serialize_nullState_producesNullLiteral() {
        String json = serializer.serialize(null);
        assertEquals("null", json);
    }

    @Test
    @DisplayName("toJson with null produces null JSON literal")
    void toJson_null_producesNullLiteral() {
        String json = serializer.toJson(null);
        assertEquals("null", json);
    }

    @Test
    @DisplayName("deserialize null literal JSON returns null")
    void deserialize_nullLiteral_returnsNull() {
        GameState state = serializer.deserialize("null");
        assertEquals(null, state);
    }

    @Test
    void serialize_objectMapperFailure_wrapsIllegalStateException() throws Exception {
        ObjectMapper mapper = mock(ObjectMapper.class);
        when(mapper.writeValueAsString(any())).thenThrow(new JsonProcessingException("boom") {});
        GameStateSerializer failingSerializer = new GameStateSerializer(mapper);

        assertThrows(IllegalStateException.class,
                () -> failingSerializer.serialize(new GameState()));
    }

    @Test
    void toJson_objectMapperFailure_wrapsIllegalStateException() throws Exception {
        ObjectMapper mapper = mock(ObjectMapper.class);
        when(mapper.writeValueAsString(any())).thenThrow(new JsonProcessingException("boom") {});
        GameStateSerializer failingSerializer = new GameStateSerializer(mapper);

        assertThrows(IllegalStateException.class,
                () -> failingSerializer.toJson(Map.of("hp", 10)));
    }
}
