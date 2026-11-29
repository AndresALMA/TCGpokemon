package ar.edu.utn.frc.tup.piii.certification;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JsonCardCertificationServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final PathMatchingResourcePatternResolver resourceResolver =
            new PathMatchingResourcePatternResolver();

    @Test
    void loadsKnownStatusAndTreatsUnknownCardsAsBlocked() {
        CardCertificationService service = serviceWith(
                "classpath*:card-certification/valid/*.json");

        assertThat(service.statusOf("xy1-1"))
                .isEqualTo(CardCertificationStatus.CERTIFIED);
        assertThat(service.statusOf("xy1-2"))
                .isEqualTo(CardCertificationStatus.BLOCKED);
        assertThat(service.statusOf("xy1-missing"))
                .isEqualTo(CardCertificationStatus.BLOCKED);
        assertThat(service.find("xy1-missing")).isEmpty();
    }

    @Test
    void returnsSortedUncertifiedCardIds() {
        CardCertificationService service = serviceWith(
                "classpath*:card-certification/valid/*.json");

        assertThat(service.uncertifiedCardIds(List.of(
                "xy1-missing", "xy1-2", "xy1-1", "xy1-2")))
                .containsExactly("xy1-2", "xy1-missing");
    }

    @Test
    void uncertifiedCardIds_nullOrEmpty_returnsEmpty() {
        CardCertificationService service = serviceWith(
                "classpath*:card-certification/valid/*.json");

        assertThat(service.uncertifiedCardIds(null)).isEmpty();
        assertThat(service.uncertifiedCardIds(List.of())).isEmpty();
    }

    @Test
    void reportsTotalsByStatusAndSetIncludingZeroValues() {
        CardCertificationReport report = serviceWith(
                "classpath*:card-certification/valid/*.json").report();

        assertThat(report.totalCards()).isEqualTo(2);
        assertThat(report.totalsByStatus())
                .containsEntry(CardCertificationStatus.BLOCKED, 1L)
                .containsEntry(CardCertificationStatus.IN_REVIEW, 0L)
                .containsEntry(CardCertificationStatus.CERTIFIED, 1L);
        assertThat(report.totalsBySet().get("xy1"))
                .containsEntry(CardCertificationStatus.BLOCKED, 1L)
                .containsEntry(CardCertificationStatus.IN_REVIEW, 0L)
                .containsEntry(CardCertificationStatus.CERTIFIED, 1L);
    }

    @Test
    void rejectsDuplicateCardIdsAcrossManifests() {
        assertThatThrownBy(() -> serviceWith(
                "classpath*:card-certification/invalid/duplicate-card/*.json"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Duplicate certification card ID")
                .hasMessageContaining("xy1-1");
    }

    @Test
    void rejectsCertifiedEntryWithoutCompleteEvidence() {
        assertThatThrownBy(() -> serviceWith(
                "classpath*:card-certification/invalid/incomplete-certified.json"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CERTIFIED card lacks required evidence")
                .hasMessageContaining("xy1-3");
    }

    @Test
    void rejectsEntryWithSetIdMismatch() {
        assertThatThrownBy(() -> serviceWith(
                "classpath:card-certification/invalid/set-mismatch.json"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Certification set mismatch");
    }

    @Test
    void rejectsEntryWithNullSource() {
        assertThatThrownBy(() -> serviceWith(
                "classpath:card-certification/invalid/null-source.json"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("source is required");
    }

    @Test
    void rejectsEntryWithBlankCardId() {
        assertThatThrownBy(() -> serviceWith(
                "classpath:card-certification/invalid/blank-card-id.json"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cardId is required");
    }

    @Test
    void rejectsManifestWithMissingSchemaVersion() {
        assertThatThrownBy(() -> serviceWith(
                "classpath:card-certification/invalid/missing-schema-version.json"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("schemaVersion is required");
    }

    @Test
    void wrapsIOExceptionWhileLoadingManifest() throws Exception {
        ResourcePatternResolver resolver = mock(ResourcePatternResolver.class);
        when(resolver.getResources("broken-pattern")).thenThrow(new IOException("boom"));

        assertThatThrownBy(() -> new JsonCardCertificationService(
                objectMapper, resolver, "broken-pattern"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Unable to load card certification manifests")
                .hasCauseInstanceOf(IOException.class);
    }

    @Test
    void rejectsNullManifestDuringValidation() {
        assertThatThrownBy(() -> invokeIndexAndValidate(java.util.Collections.singletonList(null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Certification manifest cannot be null");
    }

    @Test
    void rejectsNullEntryInManifest() throws Exception {
        CardCertificationManifest manifest = mock(CardCertificationManifest.class);
        when(manifest.schemaVersion()).thenReturn("1");
        when(manifest.setId()).thenReturn("xy1");
        when(manifest.cards()).thenReturn(java.util.Collections.singletonList(null));

        assertThatThrownBy(() -> serviceWithManifest(manifest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Certification entry cannot be null in set xy1");
    }

    @Test
    void rejectsEntryWithNullStatus() throws Exception {
        CardCertificationEntry entry = entry("xy1-null-status", null, completeEvidence());
        CardCertificationManifest manifest = new CardCertificationManifest("1", "xy1", List.of(entry));

        assertThatThrownBy(() -> serviceWithManifest(manifest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Certification status is required for xy1-null-status");
    }

    @Test
    void rejectsEntryWithNullEvidence() throws Exception {
        CardCertificationEntry entry = entry("xy1-null-evidence", CardCertificationStatus.BLOCKED, null);
        CardCertificationManifest manifest = new CardCertificationManifest("1", "xy1", List.of(entry));

        assertThatThrownBy(() -> serviceWithManifest(manifest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Certification evidence is required for xy1-null-evidence");
    }

    private CardCertificationService serviceWith(String resourcePattern) {
        return new JsonCardCertificationService(
                objectMapper, resourceResolver, resourcePattern);
    }

    private CardCertificationService serviceWithManifest(CardCertificationManifest manifest) throws Exception {
        ObjectMapper mapper = mock(ObjectMapper.class);
        ResourcePatternResolver resolver = mock(ResourcePatternResolver.class);
        Resource resource = mock(Resource.class);
        when(resource.getFilename()).thenReturn("manifest.json");
        when(resource.getInputStream()).thenReturn(new ByteArrayInputStream("{}".getBytes()));
        when(resolver.getResources("test-pattern")).thenReturn(new Resource[] {resource});
        when(mapper.readValue(any(InputStream.class), eq(CardCertificationManifest.class))).thenReturn(manifest);
        return new JsonCardCertificationService(mapper, resolver, "test-pattern");
    }

    private void invokeIndexAndValidate(List<CardCertificationManifest> manifests) throws Exception {
        Method method = JsonCardCertificationService.class
                .getDeclaredMethod("indexAndValidate", List.class);
        method.setAccessible(true);
        try {
            method.invoke(null, manifests);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new RuntimeException(cause);
        }
    }

    private CardCertificationEntry entry(
            String cardId,
            CardCertificationStatus status,
            CardCertificationEvidence evidence) {
        return new CardCertificationEntry(
                cardId,
                "xy1",
                "Test Card",
                status,
                new CardCertificationSource(
                        cardId,
                        "https://api.example/cards/" + cardId,
                        "https://images.example/" + cardId + ".png",
                        "2026-01-01",
                        "text",
                        List.of("https://authority.example")),
                List.of(),
                evidence,
                null);
    }

    private CardCertificationEvidence completeEvidence() {
        return new CardCertificationEvidence(
                true,
                true,
                true,
                List.of("ContractTest"),
                List.of("IntegrationTest"),
                List.of());
    }
}
