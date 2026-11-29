package ar.edu.utn.frc.tup.piii.certification;

import java.util.List;

public record CardCertificationManifest(
        String schemaVersion,
        String setId,
        List<CardCertificationEntry> cards
) {
    public CardCertificationManifest {
        cards = cards == null ? List.of() : List.copyOf(cards);
    }
}
