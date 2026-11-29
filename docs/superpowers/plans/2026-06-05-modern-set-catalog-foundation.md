# Modern Set Catalog Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the backend foundation for real modern Pokemon TCG sets by making supported sets configurable, importing `sv3pt5`, exposing supported set metadata, and allowing deck validation to use that supported-set source.

**Architecture:** Extract the hardcoded `xy1`/`bw10` policy into a Spring configuration component used by `PokemonTCGClient`, `CardServiceImpl`, and `DeckServiceImpl`. Add a small supported-sets endpoint backed by config and cached card counts. Keep this first implementation backend-only so frontend and engine work can depend on a stable API contract.

**Tech Stack:** Java 21, Spring Boot, Spring MVC, Spring Configuration Properties, JUnit 5, Mockito, Maven, PostgreSQL/Flyway-compatible existing schema.

---

## Scope

This plan implements the first rollout from `docs/superpowers/specs/2026-06-05-modern-set-expansion-design.md`:

- supported sets become configurable
- `sv3pt5` is added as the first modern real set
- backend sync/import iterates configured sets
- `GET /sets/supported` exposes set metadata
- deck validation accepts configured supported sets

This plan does not implement frontend dynamic filters, Pokemon ex engine rules, or public seed decks. Those are dependent follow-up plans after this API foundation is green.

## File Structure

- Create `BE/src/main/java/ar/edu/utn/frc/tup/piii/configs/SupportedSetsProperties.java`
  - Owns configured set ids and metadata.
- Create `BE/src/main/java/ar/edu/utn/frc/tup/piii/models/SupportedSet.java`
  - API model returned to frontend.
- Create `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/SupportedSetService.java`
  - Interface for supported set metadata.
- Create `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/SupportedSetServiceImpl.java`
  - Builds supported set models and card counts.
- Create `BE/src/main/java/ar/edu/utn/frc/tup/piii/controllers/SupportedSetController.java`
  - `GET /sets/supported`.
- Modify `BE/src/main/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClient.java`
  - Remove internal hardcoded set list.
- Modify `BE/src/main/java/ar/edu/utn/frc/tup/piii/clients/ExternalCardDTO.java`
  - Extend set metadata DTO for `printedTotal`, `total`, `releaseDate`, and images if needed later.
- Modify `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/CardServiceImpl.java`
  - Use `SupportedSetsProperties`.
- Modify `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/DeckServiceImpl.java`
  - Use `SupportedSetsProperties`.
- Modify `BE/src/main/resources/application.properties`
  - Add `pokemon.tcg.supported-sets`.
- Modify `BE/src/test/resources/application.properties`
  - Pin test supported sets.
- Modify tests:
  - `BE/src/test/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClientTest.java`
  - `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/CardServiceTest.java`
  - `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/DeckServiceTest.java`
  - Create `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/SupportedSetServiceTest.java`
  - Create `BE/src/test/java/ar/edu/utn/frc/tup/piii/controllers/SupportedSetControllerTest.java`

## Task 1: Supported Sets Configuration

**Files:**
- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/configs/SupportedSetsProperties.java`
- Modify: `BE/src/main/resources/application.properties`
- Modify: `BE/src/test/resources/application.properties`
- Test: `BE/src/test/java/ar/edu/utn/frc/tup/piii/configs/SupportedSetsPropertiesTest.java`

- [ ] **Step 1: Write the failing config test**

Create `BE/src/test/java/ar/edu/utn/frc/tup/piii/configs/SupportedSetsPropertiesTest.java`:

```java
package ar.edu.utn.frc.tup.piii.configs;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupportedSetsPropertiesTest {

    @Test
    void normalizedSetIds_ShouldTrimLowercaseAndDropBlanks() {
        SupportedSetsProperties properties = new SupportedSetsProperties();
        properties.setSupportedSets(List.of(" xy1 ", "BW10", "", "sv3pt5"));

        assertEquals(List.of("xy1", "bw10", "sv3pt5"), properties.normalizedSetIds());
    }

    @Test
    void isSupported_ShouldUseNormalizedIds() {
        SupportedSetsProperties properties = new SupportedSetsProperties();
        properties.setSupportedSets(List.of("xy1", "bw10", "sv3pt5"));

        assertTrue(properties.isSupported("SV3PT5"));
        assertFalse(properties.isSupported("base1"));
    }

    @Test
    void requireSupported_ShouldThrowActionableMessage() {
        SupportedSetsProperties properties = new SupportedSetsProperties();
        properties.setSupportedSets(List.of("xy1", "bw10", "sv3pt5"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> properties.requireSupported("base1"));

        assertEquals("Unsupported set: base1. Allowed sets: xy1, bw10, sv3pt5.", ex.getMessage());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
mvn -f BE/pom.xml test "-Dtest=SupportedSetsPropertiesTest"
```

Expected: compilation fails because `SupportedSetsProperties` does not exist.

- [ ] **Step 3: Implement supported set properties**

Create `BE/src/main/java/ar/edu/utn/frc/tup/piii/configs/SupportedSetsProperties.java`:

```java
package ar.edu.utn.frc.tup.piii.configs;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Configuration
@ConfigurationProperties(prefix = "pokemon.tcg")
public class SupportedSetsProperties {

    private List<String> supportedSets = new ArrayList<>(List.of("xy1", "bw10", "sv3pt5"));

    public List<String> getSupportedSets() {
        return supportedSets;
    }

    public void setSupportedSets(List<String> supportedSets) {
        this.supportedSets = supportedSets == null ? List.of() : supportedSets;
    }

    public List<String> normalizedSetIds() {
        Set<String> normalized = new LinkedHashSet<>();
        for (String setId : supportedSets) {
            if (setId == null || setId.isBlank()) {
                continue;
            }
            normalized.add(normalize(setId));
        }
        return List.copyOf(normalized);
    }

    public boolean isSupported(String setId) {
        if (setId == null || setId.isBlank()) {
            return false;
        }
        return normalizedSetIds().contains(normalize(setId));
    }

    public String requireSupported(String setId) {
        String normalized = normalize(setId);
        if (!isSupported(normalized)) {
            throw new IllegalArgumentException(
                    "Unsupported set: " + normalized + ". Allowed sets: " + String.join(", ", normalizedSetIds()) + ".");
        }
        return normalized;
    }

    private String normalize(String setId) {
        return setId == null ? "" : setId.trim().toLowerCase(Locale.ROOT);
    }
}
```

- [ ] **Step 4: Add properties**

Append to `BE/src/main/resources/application.properties` near the Pokemon TCG properties:

```properties
pokemon.tcg.supported-sets=xy1,bw10,sv3pt5
```

Append to `BE/src/test/resources/application.properties`:

```properties
pokemon.tcg.supported-sets=xy1,bw10,sv3pt5
```

- [ ] **Step 5: Run test to verify it passes**

Run:

```powershell
mvn -f BE/pom.xml test "-Dtest=SupportedSetsPropertiesTest"
```

Expected: `Tests run: 3, Failures: 0, Errors: 0`.

- [ ] **Step 6: Commit**

```powershell
git add BE/src/main/java/ar/edu/utn/frc/tup/piii/configs/SupportedSetsProperties.java BE/src/test/java/ar/edu/utn/frc/tup/piii/configs/SupportedSetsPropertiesTest.java BE/src/main/resources/application.properties BE/src/test/resources/application.properties
git commit -m "feat(be): configure supported tcg sets"
```

## Task 2: PokemonTCGClient Uses Configured Sets

**Files:**
- Modify: `BE/src/main/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClient.java`
- Test: `BE/src/test/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClientTest.java`

- [ ] **Step 1: Update client tests first**

Modify `BE/src/test/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClientTest.java`:

```java
package ar.edu.utn.frc.tup.piii.clients;

import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PokemonTCGClientTest {

    private RestTemplate restTemplate;
    private PokemonTCGClient client;

    @BeforeEach
    void setUp() {
        restTemplate = mock(RestTemplate.class);
        SupportedSetsProperties supportedSets = new SupportedSetsProperties();
        supportedSets.setSupportedSets(List.of("xy1", "bw10", "sv3pt5"));
        client = new PokemonTCGClient(restTemplate, supportedSets);
    }

    @Test
    void getCardById_shouldMapSingleCardResponseDataObject() {
        ExternalCardDTO.SetInfoDTO setInfo = new ExternalCardDTO.SetInfoDTO();
        setInfo.setId("xy1");

        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("xy1-1");
        dto.setName("Venusaur-EX");
        dto.setSet(setInfo);

        PokemonTCGCardResponse response = new PokemonTCGCardResponse();
        response.setData(dto);

        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/cards/xy1-1", PokemonTCGCardResponse.class))
                .thenReturn(response);

        ExternalCardDTO result = client.getCardById("xy1-1");

        assertNotNull(result);
        assertEquals("xy1-1", result.getId());
        assertEquals("Venusaur-EX", result.getName());
        verify(restTemplate).getForObject("https://api.pokemontcg.io/v2/cards/xy1-1", PokemonTCGCardResponse.class);
    }

    @Test
    void getCardById_whenResponseIsNull_shouldReturnNull() {
        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/cards/missing", PokemonTCGCardResponse.class))
                .thenReturn(null);

        ExternalCardDTO result = client.getCardById("missing");

        assertNull(result);
    }

    @Test
    void getCardById_whenExternalApiReturns404_shouldReturnNull() {
        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/cards/missing", PokemonTCGCardResponse.class))
                .thenThrow(new HttpClientErrorException(HttpStatus.NOT_FOUND));

        ExternalCardDTO result = client.getCardById("missing");

        assertNull(result);
    }

    @Test
    void getCardById_whenModernSupportedSetCardIsReturned_shouldReturnCard() {
        ExternalCardDTO.SetInfoDTO setInfo = new ExternalCardDTO.SetInfoDTO();
        setInfo.setId("sv3pt5");

        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("sv3pt5-151");
        dto.setName("Mew ex");
        dto.setSet(setInfo);

        PokemonTCGCardResponse response = new PokemonTCGCardResponse();
        response.setData(dto);

        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/cards/sv3pt5-151", PokemonTCGCardResponse.class))
                .thenReturn(response);

        ExternalCardDTO result = client.getCardById("sv3pt5-151");

        assertNotNull(result);
        assertEquals("Mew ex", result.getName());
    }

    @Test
    void getCardById_whenUnsupportedSetCardIsReturned_shouldThrowBadRequest() {
        ExternalCardDTO.SetInfoDTO setInfo = new ExternalCardDTO.SetInfoDTO();
        setInfo.setId("base1");

        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("base1-1");
        dto.setSet(setInfo);

        PokemonTCGCardResponse response = new PokemonTCGCardResponse();
        response.setData(dto);

        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/cards/base1-1", PokemonTCGCardResponse.class))
                .thenReturn(response);

        BadRequestException ex = assertThrows(BadRequestException.class, () -> client.getCardById("base1-1"));

        assertTrue(ex.getMessage().contains("Allowed sets: xy1, bw10, sv3pt5"));
    }

    @Test
    void searchCards_shouldMapPagedDataListForModernSet() {
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("sv3pt5-151");

        PokemonTCGResponse response = new PokemonTCGResponse();
        response.setData(List.of(dto));

        when(restTemplate.getForObject(URI.create("https://api.pokemontcg.io/v2/cards?q=set.id:sv3pt5"), PokemonTCGResponse.class))
                .thenReturn(response);

        List<ExternalCardDTO> result = client.searchCards(null, null, null, null, null, "sv3pt5");

        assertEquals(1, result.size());
        assertEquals("sv3pt5-151", result.get(0).getId());
    }

    @Test
    void searchCards_whenSetIsUnsupported_shouldThrowBeforeNetwork() {
        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> client.searchCards(null, null, null, null, null, "base1"));

        assertTrue(ex.getMessage().contains("Unsupported set: base1"));
    }

    @Test
    void searchCards_withoutSet_shouldFetchEveryConfiguredSet() {
        PokemonTCGResponse response = new PokemonTCGResponse();
        response.setData(List.of());
        when(restTemplate.getForObject(any(URI.class), org.mockito.ArgumentMatchers.eq(PokemonTCGResponse.class)))
                .thenReturn(response);

        client.searchCards(null, null, null, null, null, null);

        ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
        verify(restTemplate, times(3)).getForObject(uriCaptor.capture(), org.mockito.ArgumentMatchers.eq(PokemonTCGResponse.class));
        assertEquals(List.of("q=set.id:xy1", "q=set.id:bw10", "q=set.id:sv3pt5"),
                uriCaptor.getAllValues().stream().map(URI::getQuery).toList());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
mvn -f BE/pom.xml test "-Dtest=PokemonTCGClientTest"
```

Expected: compilation fails because `PokemonTCGClient` still has a one-argument constructor.

- [ ] **Step 3: Update `PokemonTCGClient`**

Replace `BE/src/main/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClient.java` with:

```java
package ar.edu.utn.frc.tup.piii.clients;

import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class PokemonTCGClient {

    private static final String BASE_API_URL = "https://api.pokemontcg.io/v2";
    private static final String CARDS_URL = BASE_API_URL + "/cards";

    private final RestTemplate restTemplate;
    private final SupportedSetsProperties supportedSets;

    public PokemonTCGClient(RestTemplate restTemplate, SupportedSetsProperties supportedSets) {
        this.restTemplate = restTemplate;
        this.supportedSets = supportedSets;
    }

    public List<ExternalCardDTO> searchCards(String name, String type, String rarity, Integer hp, String subtype, String setId) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(CARDS_URL);

        StringBuilder query = new StringBuilder();
        if (hasText(name)) query.append("name:\"").append(name.trim()).append("*\" ");
        if (hasText(type)) query.append("types:").append(type.trim()).append(" ");
        if (hasText(rarity)) query.append("rarity:\"").append(rarity.trim()).append("\" ");
        if (hp != null) query.append("hp:").append(hp).append(" ");
        if (hasText(subtype)) query.append("subtypes:").append(subtype.trim()).append(" ");

        if (hasText(setId)) {
            appendSetFilter(query, requireSupportedSet(setId));
            return getCards(builder, query.toString().trim());
        }

        String baseQuery = query.toString();
        return supportedSets.normalizedSetIds().stream()
                .flatMap(supportedSet -> {
                    StringBuilder supportedSetQuery = new StringBuilder(baseQuery);
                    appendSetFilter(supportedSetQuery, supportedSet);
                    return getCards(builder, supportedSetQuery.toString().trim()).stream();
                })
                .collect(Collectors.toList());
    }

    private List<ExternalCardDTO> getCards(UriComponentsBuilder builder, String query) {
        PokemonTCGResponse response = restTemplate.getForObject(
                builder.replaceQueryParam("q", query.trim()).build().encode().toUri(),
                PokemonTCGResponse.class);
        return response != null ? response.getData() : List.of();
    }

    public ExternalCardDTO getCardById(String id) {
        try {
            PokemonTCGCardResponse response = restTemplate.getForObject(CARDS_URL + "/" + id, PokemonTCGCardResponse.class);
            if (response == null || response.getData() == null) {
                return null;
            }
            ExternalCardDTO card = response.getData();
            if (!isSupportedCard(card)) {
                throw new BadRequestException(
                        "Card " + id + " is unsupported. Allowed sets: "
                                + String.join(", ", supportedSets.normalizedSetIds()) + ".");
            }
            return card;
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return null;
            }
            throw e;
        }
    }

    public List<String> getTypes() {
        PokemonTCGListResponse response = restTemplate.getForObject(BASE_API_URL + "/types", PokemonTCGListResponse.class);
        return response != null ? response.getData() : List.of();
    }

    public List<String> getSubtypes() {
        PokemonTCGListResponse response = restTemplate.getForObject(BASE_API_URL + "/subtypes", PokemonTCGListResponse.class);
        return response != null ? response.getData() : List.of();
    }

    public List<String> getRarities() {
        PokemonTCGListResponse response = restTemplate.getForObject(BASE_API_URL + "/rarities", PokemonTCGListResponse.class);
        return response != null ? response.getData() : List.of();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private void appendSetFilter(StringBuilder query, String setId) {
        query.append("set.id:").append(setId);
    }

    private String requireSupportedSet(String setId) {
        try {
            return supportedSets.requireSupported(setId);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        }
    }

    private boolean isSupportedCard(ExternalCardDTO card) {
        return card.getSet() != null && supportedSets.isSupported(card.getSet().getId());
    }

    @Data
    public static class PokemonTCGListResponse {
        private List<String> data;
    }
}
```

- [ ] **Step 4: Run client test**

Run:

```powershell
mvn -f BE/pom.xml test "-Dtest=PokemonTCGClientTest"
```

Expected: `Tests run: 8, Failures: 0, Errors: 0`.

- [ ] **Step 5: Commit**

```powershell
git add BE/src/main/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClient.java BE/src/test/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClientTest.java
git commit -m "refactor(be): use configured sets in pokemon tcg client"
```

## Task 3: CardService Uses Configured Sets

**Files:**
- Modify: `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/CardServiceImpl.java`
- Test: `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/CardServiceTest.java`

- [ ] **Step 1: Update `CardServiceTest` for `sv3pt5`**

In `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/CardServiceTest.java`, remove `@InjectMocks`, create `SupportedSetsProperties`, and construct the service manually in `setUp()`:

```java
private CardServiceImpl cardService;

@BeforeEach
void setUp() {
    MockitoAnnotations.openMocks(this);
    ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties supportedSets =
            new ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties();
    supportedSets.setSupportedSets(List.of("xy1", "bw10", "sv3pt5"));
    cardService = new CardServiceImpl(pokemonTCGClient, cardRepository, supportedSets);
}
```

Add these tests:

```java
@Test
void getAllCards_ShouldIncludeModernConfiguredSetCard() {
    PokemonCardEntity entity = new PokemonCardEntity();
    entity.setId("sv3pt5-151");
    entity.setName("Mew ex");
    entity.setSupertype("Pokémon");
    entity.setSetCode("sv3pt5");
    when(cardRepository.findAll()).thenReturn(List.of(entity));

    List<Card> result = cardService.getAllCards(null, null, null, null, null, "sv3pt5");

    assertEquals(1, result.size());
    assertEquals("sv3pt5-151", result.get(0).getId());
}

@Test
void synchronizeCatalog_ShouldFetchEveryConfiguredSetAndPersistEveryCard() {
    ExternalCardDTO xy1 = externalCard("xy1-1", "Pokémon");
    ExternalCardDTO bw10 = externalCard("bw10-1", "Pokémon");
    ExternalCardDTO mew = externalCard("sv3pt5-151", "Pokémon");
    when(pokemonTCGClient.searchCards(null, null, null, null, null, "xy1"))
            .thenReturn(List.of(xy1));
    when(pokemonTCGClient.searchCards(null, null, null, null, null, "bw10"))
            .thenReturn(List.of(bw10));
    when(pokemonTCGClient.searchCards(null, null, null, null, null, "sv3pt5"))
            .thenReturn(List.of(mew));

    int count = cardService.synchronizeCatalog();

    assertEquals(3, count);
    verify(cardRepository, times(3)).save(any());
}
```

Remove or replace the old `synchronizeCatalog_ShouldFetchSupportedScopesAndPersistEveryCard` test because it expects only two sets.

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
mvn -f BE/pom.xml test "-Dtest=CardServiceTest"
```

Expected: compilation fails because `CardServiceImpl` constructor still accepts two arguments.

- [ ] **Step 3: Update `CardServiceImpl`**

Make these targeted changes in `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/CardServiceImpl.java`:

```java
import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
```

Replace constants and fields:

```java
private final PokemonTCGClient pokemonTCGClient;
private final CardRepository cardRepository;
private final SupportedSetsProperties supportedSets;
```

Replace constructor:

```java
public CardServiceImpl(PokemonTCGClient pokemonTCGClient,
                       CardRepository cardRepository,
                       SupportedSetsProperties supportedSets) {
    this.pokemonTCGClient = pokemonTCGClient;
    this.cardRepository = cardRepository;
    this.supportedSets = supportedSets;
}
```

Replace `synchronizeCatalog()`:

```java
@Override
@Transactional
public int synchronizeCatalog() {
    List<ExternalCardDTO> catalog = new ArrayList<>();
    for (String setId : supportedSets.normalizedSetIds()) {
        catalog.addAll(pokemonTCGClient.searchCards(null, null, null, null, null, setId));
    }
    catalog.forEach(this::saveCard);
    return catalog.size();
}
```

Replace `validateSetFilter(String setId)`:

```java
private void validateSetFilter(String setId) {
    if (!hasText(setId)) {
        return;
    }
    try {
        supportedSets.requireSupported(setId);
    } catch (IllegalArgumentException e) {
        throw new BadRequestException(e.getMessage());
    }
}
```

Replace `isSupportedCachedCard(CardEntity card)`:

```java
private boolean isSupportedCachedCard(CardEntity card) {
    return supportedSets.isSupported(card.getSetCode());
}
```

- [ ] **Step 4: Run service test**

Run:

```powershell
mvn -f BE/pom.xml test "-Dtest=CardServiceTest"
```

Expected: all `CardServiceTest` tests pass.

- [ ] **Step 5: Commit**

```powershell
git add BE/src/main/java/ar/edu/utn/frc/tup/piii/services/CardServiceImpl.java BE/src/test/java/ar/edu/utn/frc/tup/piii/services/CardServiceTest.java
git commit -m "refactor(be): use configured sets in card catalog service"
```

## Task 4: DeckService Validates Against Configured Sets

**Files:**
- Modify: `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/DeckServiceImpl.java`
- Test: `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/DeckServiceTest.java`

- [ ] **Step 1: Update `DeckServiceTest` construction**

In `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/DeckServiceTest.java`, remove `@InjectMocks` from `deckService`, declare it as a field, and initialize it manually:

```java
private DeckServiceImpl deckService;

@BeforeEach
void setUp() {
    lenient().when(playerRepository.existsById(anyLong())).thenReturn(true);
    ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties supportedSets =
            new ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties();
    supportedSets.setSupportedSets(List.of("xy1", "bw10", "sv3pt5"));
    deckService = new DeckServiceImpl(deckRepository, cardRepository, playerRepository, supportedSets);
}
```

Add this helper:

```java
private PokemonCardEntity createModernBasicPokemon(String id, String name) {
    PokemonCardEntity p = createBasicPokemon(id, name);
    lenient().when(p.getSetCode()).thenReturn("sv3pt5");
    return p;
}
```

Add this test:

```java
@Test
@DisplayName("createDeck - card from configured modern set - should save successfully")
void createDeck_ModernSupportedSet_ShouldSave() {
    PokemonCardEntity mew = createModernBasicPokemon("sv3pt5-151", "Mew ex");
    EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");

    List<String> cardIds = new ArrayList<>();
    cardIds.add("sv3pt5-151");
    for (int i = 1; i < 60; i++) cardIds.add("xy1-135");

    stubCardRepo(List.of(mew, energy));
    when(deckRepository.save(any())).thenReturn(new DeckEntity());

    Deck result = deckService.createDeck("Mew Test", 1L, cardIds);

    assertNotNull(result);
    verify(deckRepository).save(any());
}
```

Change `createDeck_UnsupportedSet_ShouldThrowException` so the unsupported card uses `base1-1`, not `xy2-1`, and asserts the new message:

```java
assertTrue(ex.getMessage().contains("Allowed sets: xy1, bw10, sv3pt5"));
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
mvn -f BE/pom.xml test "-Dtest=DeckServiceTest"
```

Expected: compilation fails because `DeckServiceImpl` constructor still accepts three arguments.

- [ ] **Step 3: Update `DeckServiceImpl`**

Add import:

```java
import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
```

Add field:

```java
private final SupportedSetsProperties supportedSets;
```

Replace constructor:

```java
public DeckServiceImpl(DeckRepository deckRepository,
                       CardRepository cardRepository,
                       PlayerRepository playerRepository,
                       SupportedSetsProperties supportedSets) {
    this.deckRepository = deckRepository;
    this.cardRepository = cardRepository;
    this.playerRepository = playerRepository;
    this.supportedSets = supportedSets;
}
```

Replace `validateSupportedCatalog(List<CardEntity> cards)`:

```java
private void validateSupportedCatalog(List<CardEntity> cards) {
    boolean hasUnsupportedCard = cards.stream()
            .anyMatch(card -> !supportedSets.isSupported(card.getSetCode()));

    if (hasUnsupportedCard) {
        throw new BadRequestException(
                "Deck cards must be from the supported sets. Allowed sets: "
                        + String.join(", ", supportedSets.normalizedSetIds()) + ".");
    }
}
```

- [ ] **Step 4: Run deck service tests**

Run:

```powershell
mvn -f BE/pom.xml test "-Dtest=DeckServiceTest"
```

Expected: all `DeckServiceTest` tests pass.

- [ ] **Step 5: Commit**

```powershell
git add BE/src/main/java/ar/edu/utn/frc/tup/piii/services/DeckServiceImpl.java BE/src/test/java/ar/edu/utn/frc/tup/piii/services/DeckServiceTest.java
git commit -m "refactor(be): validate decks against configured sets"
```

## Task 5: Supported Sets API

**Files:**
- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/models/SupportedSet.java`
- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/SupportedSetService.java`
- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/SupportedSetServiceImpl.java`
- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/controllers/SupportedSetController.java`
- Test: `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/SupportedSetServiceTest.java`
- Test: `BE/src/test/java/ar/edu/utn/frc/tup/piii/controllers/SupportedSetControllerTest.java`

- [ ] **Step 1: Write service test**

Create `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/SupportedSetServiceTest.java`:

```java
package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.models.SupportedSet;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SupportedSetServiceTest {

    private CardRepository cardRepository;
    private SupportedSetServiceImpl service;

    @BeforeEach
    void setUp() {
        SupportedSetsProperties properties = new SupportedSetsProperties();
        properties.setSupportedSets(List.of("xy1", "bw10", "sv3pt5"));
        cardRepository = mock(CardRepository.class);
        service = new SupportedSetServiceImpl(properties, cardRepository);
    }

    @Test
    void getSupportedSets_ShouldReturnMetadataInConfiguredOrder() {
        when(cardRepository.countBySetCode("xy1")).thenReturn(149L);
        when(cardRepository.countBySetCode("bw10")).thenReturn(105L);
        when(cardRepository.countBySetCode("sv3pt5")).thenReturn(207L);

        List<SupportedSet> result = service.getSupportedSets();

        assertEquals(List.of("xy1", "bw10", "sv3pt5"), result.stream().map(SupportedSet::getId).toList());
        assertEquals("XY", result.get(0).getName());
        assertEquals("Plasma Blast", result.get(1).getName());
        assertEquals("151", result.get(2).getName());
        assertEquals("Scarlet & Violet", result.get(2).getSeries());
        assertEquals(207L, result.get(2).getCachedCards());
        assertEquals("PARTIAL_ENGINE", result.get(2).getPlayabilityStatus());
    }
}
```

- [ ] **Step 2: Write controller test**

Create `BE/src/test/java/ar/edu/utn/frc/tup/piii/controllers/SupportedSetControllerTest.java`:

```java
package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.models.SupportedSet;
import ar.edu.utn.frc.tup.piii.services.SupportedSetService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SupportedSetController.class)
class SupportedSetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SupportedSetService supportedSetService;

    @Test
    void getSupportedSets_ShouldReturnConfiguredSets() throws Exception {
        SupportedSet set = new SupportedSet();
        set.setId("sv3pt5");
        set.setName("151");
        set.setSeries("Scarlet & Violet");
        set.setCachedCards(207L);
        set.setSyncStatus("SYNCED");
        set.setPlayabilityStatus("PARTIAL_ENGINE");

        when(supportedSetService.getSupportedSets()).thenReturn(List.of(set));

        mockMvc.perform(get("/sets/supported"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("sv3pt5"))
                .andExpect(jsonPath("$[0].name").value("151"))
                .andExpect(jsonPath("$[0].playabilityStatus").value("PARTIAL_ENGINE"));
    }
}
```

- [ ] **Step 3: Run tests to verify they fail**

Run:

```powershell
mvn -f BE/pom.xml test "-Dtest=SupportedSetServiceTest,SupportedSetControllerTest"
```

Expected: compilation fails because the model, service, and controller do not exist.

- [ ] **Step 4: Create `SupportedSet` model**

Create `BE/src/main/java/ar/edu/utn/frc/tup/piii/models/SupportedSet.java`:

```java
package ar.edu.utn.frc.tup.piii.models;

import lombok.Data;

@Data
public class SupportedSet {
    private String id;
    private String name;
    private String series;
    private Integer printedTotal;
    private Integer total;
    private String releaseDate;
    private String logoUrl;
    private String symbolUrl;
    private Long cachedCards;
    private String syncStatus;
    private String playabilityStatus;
}
```

- [ ] **Step 5: Create service interface**

Create `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/SupportedSetService.java`:

```java
package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.models.SupportedSet;

import java.util.List;

public interface SupportedSetService {
    List<SupportedSet> getSupportedSets();
}
```

- [ ] **Step 6: Create service implementation**

Create `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/SupportedSetServiceImpl.java`:

```java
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
```

- [ ] **Step 7: Create controller**

Create `BE/src/main/java/ar/edu/utn/frc/tup/piii/controllers/SupportedSetController.java`:

```java
package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.models.SupportedSet;
import ar.edu.utn.frc.tup.piii.services.SupportedSetService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/sets")
public class SupportedSetController {

    private final SupportedSetService supportedSetService;

    public SupportedSetController(SupportedSetService supportedSetService) {
        this.supportedSetService = supportedSetService;
    }

    @Operation(summary = "List supported Pokemon TCG sets")
    @GetMapping("/supported")
    public ResponseEntity<List<SupportedSet>> getSupportedSets() {
        return ResponseEntity.ok(supportedSetService.getSupportedSets());
    }
}
```

- [ ] **Step 8: Run supported set tests**

Run:

```powershell
mvn -f BE/pom.xml test "-Dtest=SupportedSetServiceTest,SupportedSetControllerTest"
```

Expected: both tests pass.

- [ ] **Step 9: Commit**

```powershell
git add BE/src/main/java/ar/edu/utn/frc/tup/piii/models/SupportedSet.java BE/src/main/java/ar/edu/utn/frc/tup/piii/services/SupportedSetService.java BE/src/main/java/ar/edu/utn/frc/tup/piii/services/SupportedSetServiceImpl.java BE/src/main/java/ar/edu/utn/frc/tup/piii/controllers/SupportedSetController.java BE/src/test/java/ar/edu/utn/frc/tup/piii/services/SupportedSetServiceTest.java BE/src/test/java/ar/edu/utn/frc/tup/piii/controllers/SupportedSetControllerTest.java
git commit -m "feat(be): expose supported tcg sets"
```

## Task 6: Regression Suite And Manual API Check

**Files:**
- Modify: `docs/superpowers/specs/2026-06-05-modern-set-expansion-design.md` only if implementation proves a design decision wrong.

- [ ] **Step 1: Run focused backend tests**

Run:

```powershell
mvn -f BE/pom.xml test "-Dtest=SupportedSetsPropertiesTest,PokemonTCGClientTest,CardServiceTest,DeckServiceTest,SupportedSetServiceTest,SupportedSetControllerTest"
```

Expected: all focused tests pass.

- [ ] **Step 2: Run backend full verification**

Run:

```powershell
mvn -f BE/pom.xml test
```

Expected: unit and integration tests pass in the current local environment. If Docker/Testcontainers is unavailable, record the skipped/failing integration tests exactly and rerun with Docker active before claiming full backend verification.

- [ ] **Step 3: Optional live sync check**

Only run this after tests pass and when network/API access is available:

```powershell
$env:POKEMON_TCG_SYNC_ENABLED='true'
$env:POKEMON_TCG_SUPPORTED_SETS='xy1,bw10,sv3pt5'
mvn -f BE/pom.xml spring-boot:run
```

In another shell:

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/sets/supported"
Invoke-RestMethod -Uri "http://localhost:8080/cards?setId=sv3pt5&name=Mew"
Invoke-RestMethod -Uri "http://localhost:8080/cards?setId=sv3pt5&name=Mewtwo"
```

Expected:

- `/sets/supported` includes `sv3pt5`
- the Mew query returns `sv3pt5-151` or another Mew printing from the set
- the Mewtwo query returns `sv3pt5-150`

- [ ] **Step 4: Commit verification-only doc adjustments if needed**

If no docs changed, skip this commit. If docs changed:

```powershell
git add docs/superpowers/specs/2026-06-05-modern-set-expansion-design.md
git commit -m "docs: clarify modern set foundation verification"
```

## Follow-Up Plans

After this plan is implemented and verified, create separate implementation plans in this order:

1. Frontend dynamic sets and playability labels.
2. Pokemon ex and modern simple-card engine compatibility.
3. Scarlet & Violet 151 public seed decks, including Mew ex and Mewtwo themes.

Do not implement seed decks until the API can distinguish catalog availability from engine playability.
