package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.models.SupportedSet;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class SupportedSetServiceImpl implements SupportedSetService {

    private static final Map<String, SupportedSetSeed> KNOWN_METADATA = Map.of(
            "xy1", new SupportedSetSeed("XY", "XY", 149, 149, "2014/02/05",
                    "https://images.pokemontcg.io/xy1/logo.png",
                    "https://images.pokemontcg.io/xy1/symbol.png",
                    "ENGINE_READY"),
            "bw10", new SupportedSetSeed("Plasma Blast", "Black & White", 105, 105, "2013/08/14",
                    "https://images.pokemontcg.io/bw10/logo.png",
                    "https://images.pokemontcg.io/bw10/symbol.png",
                    "ENGINE_READY"),
            "sv3pt5", new SupportedSetSeed("151", "Scarlet & Violet", 165, 207, "2023/09/22",
                    "https://images.pokemontcg.io/sv3pt5/logo.png",
                    "https://images.pokemontcg.io/sv3pt5/symbol.png",
                    "PARTIAL_ENGINE")
    );

    private final SupportedSetsProperties supportedSets;
    private final CardRepository cardRepository;

    public SupportedSetServiceImpl(SupportedSetsProperties supportedSets, CardRepository cardRepository) {
        this.supportedSets = supportedSets;
        this.cardRepository = cardRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupportedSet> getSupportedSets() {
        return supportedSets.normalizedSetIds().stream()
                .map(this::toSupportedSet)
                .toList();
    }

    private SupportedSet toSupportedSet(String setId) {
        SupportedSetSeed seed = KNOWN_METADATA.getOrDefault(setId,
                new SupportedSetSeed(setId, "Unknown", null, null, null, null, null, "CATALOG_ONLY"));
        long cachedCards = cardRepository.countBySetCode(setId);

        SupportedSet set = new SupportedSet();
        set.setId(setId);
        set.setName(seed.name());
        set.setSeries(seed.series());
        set.setPrintedTotal(seed.printedTotal());
        set.setTotal(seed.total());
        set.setReleaseDate(seed.releaseDate());
        set.setLogoUrl(seed.logoUrl());
        set.setSymbolUrl(seed.symbolUrl());
        set.setCachedCards(cachedCards);
        set.setSyncStatus(cachedCards > 0 ? "SYNCED" : "NOT_SYNCED");
        set.setPlayabilityStatus(seed.playabilityStatus());
        return set;
    }

    private record SupportedSetSeed(
            String name,
            String series,
            Integer printedTotal,
            Integer total,
            String releaseDate,
            String logoUrl,
            String symbolUrl,
            String playabilityStatus) {
    }
}
