package ar.edu.utn.frc.tup.piii.configs;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupportedSetsPropertiesTest {

    @Test
    void normalizedSetIds_ShouldTrimLowercaseAndDropBlanks() {
        SupportedSetsProperties properties = new SupportedSetsProperties();
        properties.setSupportedSets(List.of(" xy1 ", "BW10", "", "sv3pt5"));

        assertEquals(List.of("xy1", "bw10", "sv3pt5"), properties.normalizedSetIds());
    }

    @Test
    void isSupported_ShouldUseNormalizedIds() {
        SupportedSetsProperties properties = new SupportedSetsProperties();
        properties.setSupportedSets(List.of("xy1", "bw10", "sv3pt5"));

        assertTrue(properties.isSupported("SV3PT5"));
        assertFalse(properties.isSupported("base1"));
    }

    @Test
    void requireSupported_ShouldThrowActionableMessage() {
        SupportedSetsProperties properties = new SupportedSetsProperties();
        properties.setSupportedSets(List.of("xy1", "bw10", "sv3pt5"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> properties.requireSupported("base1"));

        assertEquals("Unsupported set: base1. Allowed sets: xy1, bw10, sv3pt5.", ex.getMessage());
    }
}
