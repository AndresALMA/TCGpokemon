package ar.edu.utn.frc.tup.piii.configs;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Configuration
@ConfigurationProperties(prefix = "pokemon.tcg")
public class SupportedSetsProperties {

    private List<String> supportedSets = new ArrayList<>(List.of("xy1", "bw10", "sv3pt5"));

    public List<String> getSupportedSets() {
        return supportedSets;
    }

    public void setSupportedSets(List<String> supportedSets) {
        this.supportedSets = supportedSets == null ? List.of() : supportedSets;
    }

    public List<String> normalizedSetIds() {
        Set<String> normalized = new LinkedHashSet<>();
        for (String setId : supportedSets) {
            if (setId == null || setId.isBlank()) {
                continue;
            }
            normalized.add(normalize(setId));
        }
        return List.copyOf(normalized);
    }

    public boolean isSupported(String setId) {
        if (setId == null || setId.isBlank()) {
            return false;
        }
        return normalizedSetIds().contains(normalize(setId));
    }

    public String requireSupported(String setId) {
        String normalized = normalize(setId);
        if (!isSupported(normalized)) {
            throw new IllegalArgumentException(
                    "Unsupported set: " + normalized + ". Allowed sets: " + String.join(", ", normalizedSetIds()) + ".");
        }
        return normalized;
    }

    private String normalize(String setId) {
        return setId == null ? "" : setId.trim().toLowerCase(Locale.ROOT);
    }
}
