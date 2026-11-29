package ar.edu.utn.frc.tup.piii.certification;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

@Service
public class JsonCardCertificationService implements CardCertificationService {

    private static final String PRODUCTION_MANIFEST_PATTERN =
            "classpath*:card-certification/*.json";

    private final Map<String, CardCertificationEntry> entriesById;
    private final CardCertificationReport report;

    @Autowired
    public JsonCardCertificationService(
            ObjectMapper objectMapper,
            ResourcePatternResolver resourceResolver
    ) {
        this(objectMapper, resourceResolver, PRODUCTION_MANIFEST_PATTERN);
    }

    JsonCardCertificationService(
            ObjectMapper objectMapper,
            ResourcePatternResolver resourceResolver,
            String resourcePattern
    ) {
        List<CardCertificationManifest> manifests =
                loadManifests(objectMapper, resourceResolver, resourcePattern);
        this.entriesById = indexAndValidate(manifests);
        this.report = buildReport(entriesById.values());
    }

    @Override
    public CardCertificationStatus statusOf(String cardId) {
        return find(cardId)
                .map(CardCertificationEntry::status)
                .orElse(CardCertificationStatus.BLOCKED);
    }

    @Override
    public Optional<CardCertificationEntry> find(String cardId) {
        return Optional.ofNullable(entriesById.get(cardId));
    }

    @Override
    public List<String> uncertifiedCardIds(Collection<String> cardIds) {
        if (cardIds == null || cardIds.isEmpty()) {
            return List.of();
        }
        return cardIds.stream()
                .map(cardId -> cardId == null ? "<missing>" : cardId)
                .distinct()
                .filter(cardId -> statusOf(cardId) != CardCertificationStatus.CERTIFIED)
                .sorted()
                .toList();
    }

    @Override
    public CardCertificationReport report() {
        return report;
    }

    private static List<CardCertificationManifest> loadManifests(
            ObjectMapper objectMapper,
            ResourcePatternResolver resourceResolver,
            String resourcePattern
    ) {
        try {
            Resource[] resources = resourceResolver.getResources(resourcePattern);
            List<Resource> sortedResources = new ArrayList<>(List.of(resources));
            sortedResources.sort((left, right) ->
                    left.getFilename().compareTo(right.getFilename()));

            List<CardCertificationManifest> manifests = new ArrayList<>();
            for (Resource resource : sortedResources) {
                try (var inputStream = resource.getInputStream()) {
                    manifests.add(objectMapper.readValue(
                            inputStream, CardCertificationManifest.class));
                }
            }
            return List.copyOf(manifests);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to load card certification manifests", exception);
        }
    }

    private static Map<String, CardCertificationEntry> indexAndValidate(
            List<CardCertificationManifest> manifests
    ) {
        Map<String, CardCertificationEntry> entries = new HashMap<>();
        for (CardCertificationManifest manifest : manifests) {
            validateManifest(manifest);
            for (CardCertificationEntry entry : manifest.cards()) {
                validateEntry(manifest, entry);
                CardCertificationEntry existing = entries.putIfAbsent(
                        entry.cardId(), entry);
                if (existing != null) {
                    throw new IllegalStateException(
                            "Duplicate certification card ID: " + entry.cardId());
                }
            }
        }
        return Collections.unmodifiableMap(new TreeMap<>(entries));
    }

    private static void validateManifest(CardCertificationManifest manifest) {
        if (manifest == null) {
            throw new IllegalStateException("Certification manifest cannot be null");
        }
        requireText(manifest.schemaVersion(), "Manifest schemaVersion is required");
        requireText(manifest.setId(), "Manifest setId is required");
    }

    private static void validateEntry(
            CardCertificationManifest manifest,
            CardCertificationEntry entry
    ) {
        if (entry == null) {
            throw new IllegalStateException(
                    "Certification entry cannot be null in set " + manifest.setId());
        }
        requireText(entry.cardId(), "Certification cardId is required");
        requireText(entry.setId(), "Certification setId is required for " + entry.cardId());
        requireText(entry.name(), "Certification name is required for " + entry.cardId());
        if (!manifest.setId().equals(entry.setId())) {
            throw new IllegalStateException(
                    "Certification set mismatch for " + entry.cardId()
                            + ": manifest=" + manifest.setId()
                            + ", entry=" + entry.setId());
        }
        if (entry.status() == null) {
            throw new IllegalStateException(
                    "Certification status is required for " + entry.cardId());
        }
        validateSource(entry);
        if (entry.evidence() == null) {
            throw new IllegalStateException(
                    "Certification evidence is required for " + entry.cardId());
        }
        if (entry.status() == CardCertificationStatus.CERTIFIED
                && !entry.evidence().isComplete()) {
            throw new IllegalStateException(
                    "CERTIFIED card lacks required evidence: " + entry.cardId());
        }
    }

    private static void validateSource(CardCertificationEntry entry) {
        CardCertificationSource source = entry.source();
        if (source == null) {
            throw new IllegalStateException(
                    "Certification source is required for " + entry.cardId());
        }
        requireText(source.sourcePrintingId(),
                "sourcePrintingId is required for " + entry.cardId());
        requireText(source.apiUrl(), "apiUrl is required for " + entry.cardId());
        requireText(source.imageUrl(), "imageUrl is required for " + entry.cardId());
        requireText(source.checkedAt(), "checkedAt is required for " + entry.cardId());
    }

    private static void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(message);
        }
    }

    private static CardCertificationReport buildReport(
            Collection<CardCertificationEntry> entries
    ) {
        EnumMap<CardCertificationStatus, Long> totals = emptyStatusCounts();
        Map<String, EnumMap<CardCertificationStatus, Long>> bySet = new TreeMap<>();

        for (CardCertificationEntry entry : entries) {
            totals.compute(entry.status(), (status, count) -> count + 1);
            EnumMap<CardCertificationStatus, Long> setTotals =
                    bySet.computeIfAbsent(entry.setId(), ignored -> emptyStatusCounts());
            setTotals.compute(entry.status(), (status, count) -> count + 1);
        }

        Map<String, Map<CardCertificationStatus, Long>> immutableBySet =
                new TreeMap<>();
        bySet.forEach((setId, counts) ->
                immutableBySet.put(setId, Collections.unmodifiableMap(counts)));

        return new CardCertificationReport(
                entries.size(),
                Collections.unmodifiableMap(totals),
                Collections.unmodifiableMap(immutableBySet));
    }

    private static EnumMap<CardCertificationStatus, Long> emptyStatusCounts() {
        EnumMap<CardCertificationStatus, Long> counts =
                new EnumMap<>(CardCertificationStatus.class);
        for (CardCertificationStatus status : CardCertificationStatus.values()) {
            counts.put(status, 0L);
        }
        return counts;
    }
}
