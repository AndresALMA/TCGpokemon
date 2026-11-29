package ar.edu.utn.frc.tup.piii.certification;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CardCertificationEntry(
        String cardId,
        String setId,
        String name,
        CardCertificationStatus status,
        CardCertificationSource source,
        List<String> mechanics,
        CardCertificationEvidence evidence,
        String blockedReason
) {
    public CardCertificationEntry {
        mechanics = mechanics == null ? List.of() : List.copyOf(mechanics);
    }
}
