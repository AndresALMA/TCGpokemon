package ar.edu.utn.frc.tup.piii.certification;

import java.util.List;

public record CardCertificationEvidence(
        boolean textVerified,
        boolean rulingVerified,
        boolean currentRulesVerified,
        List<String> contractTests,
        List<String> integrationTests,
        List<String> interactionTests
) {
    public CardCertificationEvidence {
        contractTests = contractTests == null ? List.of() : List.copyOf(contractTests);
        integrationTests = integrationTests == null ? List.of() : List.copyOf(integrationTests);
        interactionTests = interactionTests == null ? List.of() : List.copyOf(interactionTests);
    }

    public boolean isComplete() {
        return textVerified
                && rulingVerified
                && currentRulesVerified
                && !contractTests.isEmpty()
                && !integrationTests.isEmpty();
    }
}
