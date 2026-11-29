package ar.edu.utn.frc.tup.piii.certification;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class CardCertificationManifestCoverageTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final PathMatchingResourcePatternResolver resourceResolver =
            new PathMatchingResourcePatternResolver();

    @Test
    void productionManifestsCoverTheExactThreeSetCatalog() throws IOException {
        List<CardCertificationManifest> manifests = loadProductionManifests();
        Map<String, List<CardCertificationEntry>> bySet = new HashMap<>();
        manifests.forEach(manifest -> bySet.put(manifest.setId(), manifest.cards()));

        assertThat(bySet).containsOnlyKeys("xy1", "bw10", "sv3pt5");
        assertThat(bySet.get("xy1")).hasSize(150);
        assertThat(bySet.get("bw10")).hasSize(105);
        assertThat(bySet.get("sv3pt5")).hasSize(207);

        List<CardCertificationEntry> allCards = bySet.values().stream()
                .flatMap(List::stream)
                .toList();

        assertThat(allCards).hasSize(462);
        assertThat(allCards)
                .extracting(CardCertificationEntry::cardId)
                .doesNotHaveDuplicates();
        assertThat(allCards)
                .allMatch(card -> hasText(card.name()))
                .allMatch(card -> hasText(card.source().sourcePrintingId()))
                .allMatch(card -> hasText(card.source().apiUrl()))
                .allMatch(card -> hasText(card.source().imageUrl()))
                .allMatch(card -> hasText(card.source().checkedAt()))
                .allMatch(card -> hasText(card.source().printedText()));
        assertThat(allCards.stream()
                .filter(card -> card.status() == CardCertificationStatus.CERTIFIED))
                .hasSize(461)
                .allSatisfy(card -> {
                    assertThat(card.mechanics()).isNotEmpty();
                    assertThat(card.source().authorityUrls()).isNotEmpty();
                    assertThat(card.evidence().isComplete()).isTrue();
                });
        assertThat(allCards.stream()
                .filter(card -> card.status() == CardCertificationStatus.BLOCKED))
                .hasSizeLessThanOrEqualTo(56);
        assertThat(allCards.stream()
                .filter(card -> card.status() == CardCertificationStatus.IN_REVIEW))
                .hasSize(0);

        Map<String, CardCertificationEntry> byId = new HashMap<>();
        allCards.forEach(card -> byId.put(card.cardId(), card));
        assertThat(byId.get("xy1-147").source().sourcePrintingId())
                .isEqualTo("xy6-91");
        assertThat(byId.get("xy1-148").source().sourcePrintingId())
                .isEqualTo("xy2-90");
        assertThat(byId.get("xy1-149").source().sourcePrintingId())
                .isEqualTo("xy0-36");
    }

    private List<CardCertificationManifest> loadProductionManifests()
            throws IOException {
        Resource[] resources = resourceResolver.getResources(
                "classpath*:card-certification/*.json");
        return Stream.of(resources)
                .map(this::readManifest)
                .toList();
    }

    private CardCertificationManifest readManifest(Resource resource) {
        try (var inputStream = resource.getInputStream()) {
            return objectMapper.readValue(
                    inputStream, CardCertificationManifest.class);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Cannot read " + resource.getFilename(), exception);
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
