package ar.edu.utn.frc.tup.piii.certification;

import java.util.List;

public record CardCertificationSource(
        String sourcePrintingId,
        String apiUrl,
        String imageUrl,
        String checkedAt,
        String printedText,
        List<String> authorityUrls
) {
    public CardCertificationSource {
        authorityUrls = authorityUrls == null ? List.of() : List.copyOf(authorityUrls);
    }
}
