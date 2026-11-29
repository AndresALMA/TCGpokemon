package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Serves type/subtype/rarity dictionaries from our own PostgreSQL catalog.
 *
 * <p>PostgreSQL is the only source of truth (see project rules): we never call
 * the external pokemontcg.io API at request time, which previously caused 500s
 * whenever that service was slow or unreachable (read timeouts).
 */
@Service
public class DictionaryServiceImpl implements DictionaryService {

    private final CardRepository cardRepository;

    public DictionaryServiceImpl(CardRepository cardRepository) {
        this.cardRepository = cardRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getTypes() {
        return cardRepository.findDistinctTypes();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getSubtypes() {
        return cardRepository.findDistinctSubtypes();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getRarities() {
        return cardRepository.findDistinctRarities();
    }
}
