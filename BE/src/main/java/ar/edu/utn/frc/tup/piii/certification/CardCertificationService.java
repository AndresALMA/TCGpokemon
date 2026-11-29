package ar.edu.utn.frc.tup.piii.certification;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CardCertificationService {

    CardCertificationStatus statusOf(String cardId);

    Optional<CardCertificationEntry> find(String cardId);

    List<String> uncertifiedCardIds(Collection<String> cardIds);

    CardCertificationReport report();
}
