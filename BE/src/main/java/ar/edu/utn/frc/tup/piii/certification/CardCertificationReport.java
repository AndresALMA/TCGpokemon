package ar.edu.utn.frc.tup.piii.certification;

import java.util.Map;

public record CardCertificationReport(
        int totalCards,
        Map<CardCertificationStatus, Long> totalsByStatus,
        Map<String, Map<CardCertificationStatus, Long>> totalsBySet
) {
}
