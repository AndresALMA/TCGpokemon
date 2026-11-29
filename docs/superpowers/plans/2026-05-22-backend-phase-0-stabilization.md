# Backend Phase 0 Stabilization Implementation Plan

> ⚠️ **DOCUMENTO HISTÓRICO** — Plan ya ejecutado. Checkpoint **C0 ✅** cerrado.
> Se conserva como referencia del diseño original. Para el estado actual ver [`docs/Done_List/progress.md`](../../Done_List/progress.md) sección C0.

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Stabilize the current backend foundation before PostgreSQL, Game Engine, WebSockets, or frontend work begins.

**Architecture:** Keep changes limited to technical correctness in the existing Spring Boot backend. Fix CORS component scanning, fix the Pokémon TCG single-card response contract, and convert card lookup validation/not-found cases into explicit domain errors handled by `GlobalExceptionHandler`.

**Tech Stack:** Java, Spring Boot, Maven, JUnit 5, Mockito, MockMvc, Spring MVC CORS, RestTemplate.

---

## Scope

This plan implements only **Fase 0 — Estabilización técnica backend** from `docs/PLAN_MAESTRO_PROYECTO.md`.

In scope:

- Fix `CorsConfig` package so Spring scans it.
- Add tests proving Angular origin `http://localhost:4200` is allowed.
- Fix `PokemonTCGClient.getCardById` to map `{"data": { ... }}`.
- Keep `searchCards` using the existing list response.
- Add `BadRequestException` and `ResourceNotFoundException`.
- Return structured `ErrorApi` for 400/404.
- Keep all existing tests green.

Out of scope:

- PostgreSQL migration.
- Deck persistence redesign.
- Game Engine.
- WebSockets.
- Frontend.
- Git commits. Do not commit unless the user explicitly asks.

---

## File Structure

### Modify

- `BE/src/main/java/ar/edu/utn/frc/tup/piii/configs/CorsConfig.java`
  - Correct package declaration.

- `BE/src/main/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClient.java`
  - Use a single-card response DTO for `getCardById`.

- `BE/src/main/java/ar/edu/utn/frc/tup/piii/exceptions/GlobalExceptionHandler.java`
  - Add handlers for domain 400/404 errors.

- `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/CardServiceImpl.java`
  - Validate card id.
  - Throw not-found when local DB and external API both miss.

- `BE/src/main/java/ar/edu/utn/frc/tup/piii/controllers/CardController.java`
  - Remove manual `null` handling after service throws domain exceptions.

- `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/CardServiceTest.java`
  - Add validation/not-found tests and adjust expectations.

### Create

- `BE/src/main/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGCardResponse.java`
  - DTO for `/v2/cards/{id}` where `data` is a single object.

- `BE/src/main/java/ar/edu/utn/frc/tup/piii/exceptions/BadRequestException.java`
  - Domain exception for 400 responses.

- `BE/src/main/java/ar/edu/utn/frc/tup/piii/exceptions/ResourceNotFoundException.java`
  - Domain exception for 404 responses.

- `BE/src/test/java/ar/edu/utn/frc/tup/piii/configs/CorsConfigTest.java`
  - MockMvc CORS regression test.

- `BE/src/test/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClientTest.java`
  - RestTemplate unit tests for search and single-card lookup.

- `BE/src/test/java/ar/edu/utn/frc/tup/piii/controllers/CardControllerTest.java`
  - MockMvc tests for `ErrorApi` status codes.

---

## Task 1: Fix CORS component scanning

**Files:**

- Modify: `BE/src/main/java/ar/edu/utn/frc/tup/piii/configs/CorsConfig.java:1`
- Create: `BE/src/test/java/ar/edu/utn/frc/tup/piii/configs/CorsConfigTest.java`

- [ ] **Step 1: Write the failing CORS test**

Create `BE/src/test/java/ar/edu/utn/frc/tup/piii/configs/CorsConfigTest.java`:

```java
package ar.edu.utn.frc.tup.piii.configs;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class CorsConfigTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void cors_shouldAllowAngularLocalhostOrigin() throws Exception {
        mockMvc.perform(options("/cards")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run from `BE/`:

```powershell
mvn test -Dtest=CorsConfigTest
```

Expected: FAIL because `CorsConfig` is not loaded by Spring component scan, so the response does not include `Access-Control-Allow-Origin: http://localhost:4200`.

- [ ] **Step 3: Apply the minimal implementation**

Update `BE/src/main/java/ar/edu/utn/frc/tup/piii/configs/CorsConfig.java` line 1:

```java
package ar.edu.utn.frc.tup.piii.configs;
```

Keep the rest of the file unchanged.

- [ ] **Step 4: Run test to verify it passes**

Run from `BE/`:

```powershell
mvn test -Dtest=CorsConfigTest
```

Expected: PASS.

---

## Task 2: Fix Pokémon TCG single-card response mapping

**Files:**

- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGCardResponse.java`
- Modify: `BE/src/main/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClient.java:38-42`
- Create: `BE/src/test/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClientTest.java`

- [ ] **Step 1: Write failing client tests**

Create `BE/src/test/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClientTest.java`:

```java
package ar.edu.utn.frc.tup.piii.clients;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PokemonTCGClientTest {

    private RestTemplate restTemplate;
    private PokemonTCGClient client;

    @BeforeEach
    void setUp() {
        restTemplate = mock(RestTemplate.class);
        client = new PokemonTCGClient();
        ReflectionTestUtils.setField(client, "restTemplate", restTemplate);
    }

    @Test
    void getCardById_shouldMapSingleCardResponseDataObject() {
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("xy1-1");
        dto.setName("Venusaur-EX");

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

        assertEquals(null, result);
    }

    @Test
    void searchCards_shouldStillMapPagedDataList() {
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId("xy1-1");

        PokemonTCGResponse response = new PokemonTCGResponse();
        response.setData(List.of(dto));

        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/cards?q=set.id:xy1", PokemonTCGResponse.class))
                .thenReturn(response);

        List<ExternalCardDTO> result = client.searchCards(null, null, null, null, null, "xy1");

        assertEquals(1, result.size());
        assertEquals("xy1-1", result.get(0).getId());
    }

    @Test
    void searchCards_whenResponseIsNull_shouldReturnEmptyList() {
        when(restTemplate.getForObject("https://api.pokemontcg.io/v2/cards", PokemonTCGResponse.class))
                .thenReturn(null);

        List<ExternalCardDTO> result = client.searchCards(null, null, null, null, null, null);

        assertTrue(result.isEmpty());
    }
}
```

- [ ] **Step 2: Run tests to verify the single-card test fails**

Run from `BE/`:

```powershell
mvn test -Dtest=PokemonTCGClientTest
```

Expected: FAIL to compile because `PokemonTCGCardResponse` does not exist and `PokemonTCGClient.getCardById` still uses `PokemonTCGResponse.class`.

- [ ] **Step 3: Add the single-card response DTO**

Create `BE/src/main/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGCardResponse.java`:

```java
package ar.edu.utn.frc.tup.piii.clients;

import lombok.Data;

@Data
public class PokemonTCGCardResponse {
    private ExternalCardDTO data;
}
```

- [ ] **Step 4: Update `getCardById` only**

Replace `PokemonTCGClient.getCardById` with:

```java
public ExternalCardDTO getCardById(String id) {
    String url = API_URL + "/" + id;
    PokemonTCGCardResponse response = restTemplate.getForObject(url, PokemonTCGCardResponse.class);
    return response != null ? response.getData() : null;
}
```

- [ ] **Step 5: Run tests to verify they pass**

Run from `BE/`:

```powershell
mvn test -Dtest=PokemonTCGClientTest
```

Expected: PASS.

---

## Task 3: Add domain errors and service validation for card lookup

**Files:**

- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/exceptions/BadRequestException.java`
- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/exceptions/ResourceNotFoundException.java`
- Modify: `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/CardServiceImpl.java:43-57`
- Modify: `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/CardServiceTest.java`

- [ ] **Step 1: Add failing service tests first**

Append these tests to `CardServiceTest`:

```java
@Test
void getCardById_WhenIdIsBlank_ShouldThrowBadRequestException() {
    ar.edu.utn.frc.tup.piii.exceptions.BadRequestException exception = assertThrows(
            ar.edu.utn.frc.tup.piii.exceptions.BadRequestException.class,
            () -> cardService.getCardById("   ")
    );

    assertEquals("Card id is required", exception.getMessage());
    verify(cardRepository, never()).findById(any());
    verify(pokemonTCGClient, never()).getCardById(any());
}

@Test
void getCardById_WhenNotInDbAndNotInApi_ShouldThrowResourceNotFoundException() {
    String id = "xy1-missing";
    when(cardRepository.findById(id)).thenReturn(Optional.empty());
    when(pokemonTCGClient.getCardById(id)).thenReturn(null);

    ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException exception = assertThrows(
            ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException.class,
            () -> cardService.getCardById(id)
    );

    assertEquals("Card not found: xy1-missing", exception.getMessage());
    verify(cardRepository).findById(id);
    verify(pokemonTCGClient).getCardById(id);
    verify(cardRepository, never()).save(any());
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run from `BE/`:

```powershell
mvn test -Dtest=CardServiceTest
```

Expected: FAIL to compile because exception classes do not exist.

- [ ] **Step 3: Create `BadRequestException`**

Create `BE/src/main/java/ar/edu/utn/frc/tup/piii/exceptions/BadRequestException.java`:

```java
package ar.edu.utn.frc.tup.piii.exceptions;

public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
```

- [ ] **Step 4: Create `ResourceNotFoundException`**

Create `BE/src/main/java/ar/edu/utn/frc/tup/piii/exceptions/ResourceNotFoundException.java`:

```java
package ar.edu.utn.frc.tup.piii.exceptions;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
```

- [ ] **Step 5: Update `CardServiceImpl.getCardById`**

Add imports:

```java
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
```

Replace `getCardById` with:

```java
@Override
public Card getCardById(String id) {
    if (id == null || id.isBlank()) {
        throw new BadRequestException("Card id is required");
    }

    return cardRepository.findById(id)
            .map(this::mapEntityToModel)
            .orElseGet(() -> fetchSaveAndMapCard(id));
}

private Card fetchSaveAndMapCard(String id) {
    ExternalCardDTO externalCard = pokemonTCGClient.getCardById(id);
    if (externalCard == null) {
        throw new ResourceNotFoundException("Card not found: " + id);
    }

    Card model = mapToModel(externalCard);
    saveCard(externalCard);
    return model;
}
```

- [ ] **Step 6: Run service tests**

Run from `BE/`:

```powershell
mvn test -Dtest=CardServiceTest
```

Expected: PASS.

---

## Task 4: Return structured 400/404 API errors

**Files:**

- Modify: `BE/src/main/java/ar/edu/utn/frc/tup/piii/exceptions/GlobalExceptionHandler.java`
- Modify: `BE/src/main/java/ar/edu/utn/frc/tup/piii/controllers/CardController.java`
- Create: `BE/src/test/java/ar/edu/utn/frc/tup/piii/controllers/CardControllerTest.java`

- [ ] **Step 1: Write failing controller tests first**

Create `BE/src/test/java/ar/edu/utn/frc/tup/piii/controllers/CardControllerTest.java`:

```java
package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.services.CardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CardController.class)
class CardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CardService cardService;

    @Test
    void getCardById_whenCardExists_shouldReturnOk() throws Exception {
        PokemonCard card = new PokemonCard();
        card.setId("xy1-1");
        card.setName("Venusaur-EX");

        when(cardService.getCardById("xy1-1")).thenReturn(card);

        mockMvc.perform(get("/cards/xy1-1").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("xy1-1"))
                .andExpect(jsonPath("$.name").value("Venusaur-EX"));
    }

    @Test
    void getCardById_whenCardDoesNotExist_shouldReturnErrorApi404() throws Exception {
        when(cardService.getCardById("xy1-missing"))
                .thenThrow(new ResourceNotFoundException("Card not found: xy1-missing"));

        mockMvc.perform(get("/cards/xy1-missing").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Card not found: xy1-missing"));
    }

    @Test
    void getCards_whenHpHasInvalidType_shouldReturnErrorApi400() throws Exception {
        mockMvc.perform(get("/cards").param("hp", "abc").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message", containsString("Invalid parameter: hp")));
    }

    @Test
    void getCards_shouldReturnList() throws Exception {
        when(cardService.getAllCards(null, null, null, null, null, null)).thenReturn(List.of());

        mockMvc.perform(get("/cards").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
```

- [ ] **Step 2: Run controller tests to verify failure**

Run from `BE/`:

```powershell
mvn test -Dtest=CardControllerTest
```

Expected: FAIL because `ResourceNotFoundException` is not mapped to 404 yet, or because `CardController` still contains unnecessary `null` handling.

- [ ] **Step 3: Update `GlobalExceptionHandler`**

Add handlers above the generic `Exception` handler:

```java
@ExceptionHandler(BadRequestException.class)
public ResponseEntity<ErrorApi> handleBadRequestException(BadRequestException e) {
    ErrorApi error = buildError(e.getMessage(), HttpStatus.BAD_REQUEST);
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
}

@ExceptionHandler(ResourceNotFoundException.class)
public ResponseEntity<ErrorApi> handleResourceNotFoundException(ResourceNotFoundException e) {
    ErrorApi error = buildError(e.getMessage(), HttpStatus.NOT_FOUND);
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
}
```

- [ ] **Step 4: Simplify `CardController.getCardById`**

Replace method body with:

```java
@Operation(summary = "Get card by ID", description = "Get detailed info of a specific card")
@GetMapping("/{id}")
public ResponseEntity<Card> getCardById(@PathVariable String id) {
    return ResponseEntity.ok(cardService.getCardById(id));
}
```

- [ ] **Step 5: Run controller tests**

Run from `BE/`:

```powershell
mvn test -Dtest=CardControllerTest
```

Expected: PASS.

---

## Task 5: Full backend verification

**Files:**

- Verify all changed backend files.
- Verify docs remain unchanged except this plan and the existing master plan.

- [ ] **Step 1: Run focused tests**

Run from `BE/`:

```powershell
mvn test -Dtest=CorsConfigTest,PokemonTCGClientTest,CardServiceTest,CardControllerTest
```

Expected: BUILD SUCCESS.

- [ ] **Step 2: Run full backend verification**

Run from `BE/`:

```powershell
mvn clean verify
```

Expected: BUILD SUCCESS.

- [ ] **Step 3: Inspect git status**

Run from repository root:

```powershell
git status --short
```

Expected changed/new files:

```text
?? docs/PLAN_MAESTRO_PROYECTO.md
?? docs/superpowers/plans/2026-05-22-backend-phase-0-stabilization.md
 M BE/src/main/java/ar/edu/utn/frc/tup/piii/configs/CorsConfig.java
 M BE/src/main/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClient.java
 M BE/src/main/java/ar/edu/utn/frc/tup/piii/exceptions/GlobalExceptionHandler.java
 M BE/src/main/java/ar/edu/utn/frc/tup/piii/services/CardServiceImpl.java
 M BE/src/main/java/ar/edu/utn/frc/tup/piii/controllers/CardController.java
 M BE/src/test/java/ar/edu/utn/frc/tup/piii/services/CardServiceTest.java
?? BE/src/main/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGCardResponse.java
?? BE/src/main/java/ar/edu/utn/frc/tup/piii/exceptions/BadRequestException.java
?? BE/src/main/java/ar/edu/utn/frc/tup/piii/exceptions/ResourceNotFoundException.java
?? BE/src/test/java/ar/edu/utn/frc/tup/piii/configs/CorsConfigTest.java
?? BE/src/test/java/ar/edu/utn/frc/tup/piii/clients/PokemonTCGClientTest.java
?? BE/src/test/java/ar/edu/utn/frc/tup/piii/controllers/CardControllerTest.java
```

Do not commit unless the user explicitly asks.

---

## Self-Review

- Scope coverage: all Fase 0 items are covered: CORS, single-card API mapping, domain errors, focused tests, full verification.
- Placeholder scan: no placeholder tasks are included.
- Type consistency: exception names, DTO names, package names, test class names and method names are consistent across tasks.
- Implementation safety: no PostgreSQL, deck redesign, Game Engine, WebSockets, frontend, or unrelated refactors are included.
