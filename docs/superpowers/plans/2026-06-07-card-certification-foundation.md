# Three-Set Card Certification Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Before editing, use superpowers:using-git-worktrees. Apply superpowers:test-driven-development to every behavioral change and superpowers:verification-before-completion before claiming a checkpoint complete.

**Goal:** Build the certification pipeline and enforcement boundary that makes `xy1`, `bw10`, and `sv3pt5` visible in the catalog but playable only when an individual card has complete fidelity evidence.

**Architecture:** A versioned JSON manifest is the single source of truth for per-card certification. A backend certification service loads and validates the manifests, enriches every card response with its status, blocks uncertified cards in deck mutations and game startup, and publishes an aggregate report. The Angular client consumes the same status and removes uncertified cards from every deck-selection path. Initial manifests contain all 461 target card IDs as `BLOCKED`; existing OLA 0-2 implementations are inventoried but are not promoted until their evidence satisfies the new contract.

**Tech Stack:** Java 17, Spring Boot, Jackson, JUnit 5, Mockito, Testcontainers, Flyway, Node.js 22, Angular, TypeScript, Zod, Karma/Jasmine, GitHub Actions.

---

## Scope And Completion Boundary

This plan establishes the certification infrastructure. It does **not** claim that any set is fully faithful when it finishes.

It is complete only when:

- manifests contain exactly `xy1=149`, `bw10=105`, and `sv3pt5=207`;
- every target card has an explicit status, initially `BLOCKED`;
- unknown or missing cards fail closed as `BLOCKED`;
- Deck Builder cannot display, import, or add uncertified cards;
- backend deck creation/update rejects uncertified cards;
- random deck generation uses only certified cards and fails clearly if no legal pool exists;
- stale decks containing uncertified cards cannot create or join a game;
- catalog/Pokedex responses still expose all cards and their certification status;
- CI rejects malformed manifests or unsupported `CERTIFIED` claims;
- existing OLA 0-2 work is reported as implementation evidence, not discarded or silently certified.

Full three-set fidelity is reached only after the child plans listed in **Program Sequence** have certified all 461 cards and the final closure plan passes.

## Program Sequence

Execute these as separate plans and commits so that each certified batch is playable and reviewable:

1. **Foundation and enforcement** - this plan. ✅ done (2026-06-07)
2. **Batch 01: minimum playable core** - basic Energy, rule-box-free vanilla Pokemon, and the smallest certified card pool capable of producing legal decks. ✅ done (2026-06-07) — 39 CERTIFIED
3. **Batch 02: OLA 0-2 reconciliation** - inspect every effect and test already delivered by commits `b2c0220`, `c4d3f53`, and `f1ccc9f`; retain correct work, correct approximations, and certify only complete cards. ✅ done (2026-06-08) — 78 CERTIFIED
4. **Batch 03: status conditions, search, draw, discard, recovery, and switching mechanics.** ✅ done (2026-06-08) — 110 CERTIFIED (32/35 promoted; 3 IN_REVIEW — attack-triggered bench targeting gap)
5. **Batch 04: Tools, Stadiums, attached effects, continuous effects, and replacement effects.** ~8–12 cards: `xy1-117` Fairy Garden, `xy1-119` Hard Charm, `xy1-121` Muscle Band (re-check), `xy1-126` Shadow Circle, `bw10-92` G Booster, `bw10-88` Silver Bangle (re-check). **Use lightweight format** (see below).
6. **Batch 05: abilities, prevention, immunity, triggered effects, and turn-duration effects.** ~15–25 cards. Trevenant Forest's Curse, Sweet Veil, AbilityG6 cards. **Use lightweight format.**
7. **Batch 06: rule-box Pokémon, MEGA evolution, bench manipulation, and prize manipulation.** ~5–10 cards. `xy1-2` M Venusaur-EX, `bw10-99` Dialga-EX. **Use lightweight format.**
8. **Batch 07: remaining xy1/bw10 attack effects not in prior batches.** Run a registry gap script first to split cards into REUSE_AS_IS vs NEW_PRIMITIVE_REQUIRED; certify REUSE_AS_IS cards in bulk with manifest-only updates, address NEW_PRIMITIVE_REQUIRED cards individually. **Use lightweight format.**
9. **Batches 08–11 (sv3pt5, by number range):** sv3pt5-1–70, sv3pt5-71–140, sv3pt5-141–207, plus any cards that share primitives with earlier batches. **Use lightweight format for REUSE_AS_IS bulk; full format only for truly new mechanics.**
10. **Final closure:** interaction matrix, stale-deck migration, full regression, and `461/461 CERTIFIED`.

Each child plan must name exact card IDs. "Implement the remaining cards" is not an acceptable task.

## Batch Execution Formats

### Full format (Batches 01–03)

Used when a batch introduces **new engine primitives or registry groups**, or when most cards are genuinely NEW_TEST_REQUIRED or FIX_REQUIRED:

- Task 1: written reconciliation ledger (per-card verdicts)
- Task 2–7: one G-test class per mechanic cluster, TDD per card
- Task 8: integration test class with one scenario per mechanic family (Docker-skipped)
- Task 9: manifest JSON updates with mechanics + authorityUrls
- Task 10: README + plan result section

### Lightweight format (Batches 04+)

Used when most cards are **REUSE_AS_IS** (existing primitive, just needs manifest promotion):

- **Audit inline**: one section in the plan listing each card and its verdict — no separate ledger file.
- **Tests**: add only the cards with NO_TEST or FIX_REQUIRED verdict to the nearest existing G-test file (e.g. `EffectsG5Test.java`). Do not create a new G-test file unless 5+ new test cases are needed.
- **Integration tests**: cite the nearest existing `Batch0*IntegrationTest` scenario. Add a new scenario only if the mechanic family has zero prior integration coverage.
- **Manifest updates**: same script approach; mechanics + authorityUrls required.
- **No separate reconciliation ledger file** for batches where ≥70% of cards are REUSE_AS_IS.

The test count guardrail: if a lightweight batch ends up adding >20 new test methods, switch to full format retroactively.

## Task 0: Create An Isolated Implementation Worktree

**Files:** None.

**Step 1: Confirm the source commit contains this plan**

Run:

```powershell
git log -1 --oneline
git status --short
```

Expected: the documentation commit is present. Existing unrelated working-tree changes may remain in the original workspace.

**Step 2: Create the implementation worktree**

Run from the repository root:

```powershell
git worktree add .worktrees/card-certification-foundation -b feature/card-certification-foundation
```

Expected: a clean worktree rooted at `.worktrees/card-certification-foundation`.

**Step 3: Establish the verification baseline**

Run:

```powershell
mvn -f BE/pom.xml test
npm.cmd --prefix FE run build
npm.cmd --prefix FE test -- --watch=false --browsers=ChromeHeadless
```

Expected: backend and frontend baselines pass before implementation. Record any pre-existing failure before changing code.

## Task 1: Define The Certification Domain And Fail-Closed Loader

**Files:**

- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/certification/CardCertificationStatus.java`
- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/certification/CardCertificationSource.java`
- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/certification/CardCertificationEvidence.java`
- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/certification/CardCertificationEntry.java`
- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/certification/CardCertificationManifest.java`
- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/certification/CardCertificationReport.java`
- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/certification/CardCertificationService.java`
- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/certification/JsonCardCertificationService.java`
- Create: `BE/src/test/java/ar/edu/utn/frc/tup/piii/certification/JsonCardCertificationServiceTest.java`
- Create: `BE/src/test/resources/card-certification/valid/xy1.json`
- Create: `BE/src/test/resources/card-certification/invalid/duplicate-card.json`
- Create: `BE/src/test/resources/card-certification/invalid/incomplete-certified.json`

**Step 1: Write failing loader tests**

Cover these cases:

```java
@Test
void loadsKnownStatusAndTreatsUnknownCardsAsBlocked() {
    CardCertificationService service = serviceWith("card-certification/valid/*.json");

    assertThat(service.statusOf("xy1-1")).isEqualTo(CardCertificationStatus.CERTIFIED);
    assertThat(service.statusOf("xy1-missing")).isEqualTo(CardCertificationStatus.BLOCKED);
}

@Test
void rejectsDuplicateCardIdsAcrossManifests() {
    assertThatThrownBy(() -> serviceWith("card-certification/invalid/duplicate-card.json"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Duplicate certification card ID");
}

@Test
void rejectsCertifiedEntryWithoutCompleteEvidence() {
    assertThatThrownBy(() -> serviceWith("card-certification/invalid/incomplete-certified.json"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("CERTIFIED card lacks required evidence");
}
```

The valid fixture must include one fully evidenced certified entry and one blocked entry.

**Step 2: Run the focused test and confirm failure**

Run:

```powershell
mvn -f BE/pom.xml -Dtest=JsonCardCertificationServiceTest test
```

Expected: compilation fails because the certification domain does not exist.

**Step 3: Implement the domain records**

Use:

```java
public enum CardCertificationStatus {
    BLOCKED,
    IN_REVIEW,
    CERTIFIED
}
```

```java
public record CardCertificationSource(
        String sourcePrintingId,
        String apiUrl,
        String imageUrl,
        String checkedAt,
        String printedText,
        List<String> authorityUrls
) {
}
```

```java
public record CardCertificationEvidence(
        boolean textVerified,
        boolean rulingVerified,
        boolean currentRulesVerified,
        List<String> contractTests,
        List<String> integrationTests,
        List<String> interactionTests
) {
    public boolean isComplete() {
        return textVerified
                && rulingVerified
                && currentRulesVerified
                && contractTests != null
                && !contractTests.isEmpty()
                && integrationTests != null
                && !integrationTests.isEmpty();
    }
}
```

```java
public record CardCertificationEntry(
        String cardId,
        String setId,
        String name,
        CardCertificationStatus status,
        CardCertificationSource source,
        List<String> mechanics,
        CardCertificationEvidence evidence
) {
}
```

```java
public record CardCertificationManifest(
        String schemaVersion,
        String setId,
        List<CardCertificationEntry> cards
) {
}
```

```java
public record CardCertificationReport(
        int totalCards,
        Map<CardCertificationStatus, Long> totalsByStatus,
        Map<String, Map<CardCertificationStatus, Long>> totalsBySet
) {
}
```

**Step 4: Implement the service contract**

```java
public interface CardCertificationService {
    CardCertificationStatus statusOf(String cardId);

    Optional<CardCertificationEntry> find(String cardId);

    List<String> uncertifiedCardIds(Collection<String> cardIds);

    CardCertificationReport report();
}
```

`JsonCardCertificationService` must:

- load `classpath*:card-certification/*.json` at startup;
- reject duplicate IDs, blank IDs, mismatched `entry.setId` and manifest `setId`;
- require source URLs and `sourcePrintingId` for every entry;
- require complete evidence only for `CERTIFIED`;
- return `BLOCKED` for unknown IDs;
- expose immutable maps/lists;
- produce deterministic, alphabetically ordered uncertified IDs.

Use a package-private constructor accepting `Resource[]` so tests do not depend on production resources.

**Step 5: Run the focused test**

Run:

```powershell
mvn -f BE/pom.xml -Dtest=JsonCardCertificationServiceTest test
```

Expected: all loader and validation tests pass.

**Step 6: Commit**

```powershell
git add BE/src/main/java/ar/edu/utn/frc/tup/piii/certification BE/src/test/java/ar/edu/utn/frc/tup/piii/certification BE/src/test/resources/card-certification
git commit -m "feat: add fail-closed card certification loader"
```

## Task 2: Generate The Exact 461-Card Baseline

**Files:**

- Create: `scripts/generate-card-certification-manifests.mjs`
- Create: `scripts/card-certification-overrides.json`
- Create: `BE/src/main/resources/card-certification/xy1.json`
- Create: `BE/src/main/resources/card-certification/bw10.json`
- Create: `BE/src/main/resources/card-certification/sv3pt5.json`
- Create: `BE/src/test/java/ar/edu/utn/frc/tup/piii/certification/CardCertificationManifestCoverageTest.java`
- Reference: `BE/src/main/resources/db/migration/V13__seed_switch_lysandre_catcher.sql`
- Reference: `BE/src/main/resources/db/migration/V15__fix_trainer_image_urls.sql`

**Step 1: Write the failing coverage test**

The test must load production manifests and assert:

```java
assertThat(cardsFor("xy1")).hasSize(149);
assertThat(cardsFor("bw10")).hasSize(105);
assertThat(cardsFor("sv3pt5")).hasSize(207);
assertThat(allCards()).hasSize(461);
assertThat(allCards()).allMatch(card -> card.status() == CardCertificationStatus.BLOCKED);
assertThat(card("xy1-147").source().sourcePrintingId()).isEqualTo("xy6-91");
assertThat(card("xy1-148").source().sourcePrintingId()).isEqualTo("xy2-90");
assertThat(card("xy1-149").source().sourcePrintingId()).isEqualTo("xy0-36");
```

Also assert unique card IDs, exact set membership, nonblank names, source URLs, image URLs, checked date, and captured printed text.

**Step 2: Run the focused test and confirm failure**

```powershell
mvn -f BE/pom.xml -Dtest=CardCertificationManifestCoverageTest test
```

Expected: failure because production manifests do not exist.

**Step 3: Define the explicit custom-printing overrides**

`scripts/card-certification-overrides.json`:

```json
{
  "xy1": [
    {
      "cardId": "xy1-147",
      "sourcePrintingId": "xy6-91",
      "name": "Switch"
    },
    {
      "cardId": "xy1-148",
      "sourcePrintingId": "xy2-90",
      "name": "Lysandre"
    },
    {
      "cardId": "xy1-149",
      "sourcePrintingId": "xy0-36",
      "name": "Pokemon Catcher"
    }
  ]
}
```

The generator must not infer these aliases. They are an audited project policy established by migrations V13 and V15.

**Step 4: Implement the deterministic generator**

The script must:

- fetch official card metadata from `https://api.pokemontcg.io/v2/cards`;
- request sets `xy1`, `bw10`, and `sv3pt5`;
- fetch the three override source printings;
- normalize abilities, attacks, rules, weaknesses, resistances, retreat cost, and rule-box markers into `printedText`;
- sort by numeric card number and then card ID;
- set every generated status to `BLOCKED`;
- emit empty mechanics and evidence;
- write with two-space indentation and a trailing newline;
- abort unless counts are exactly 149, 105, and 207;
- preserve `sourcePrintingId` separately from the project `cardId`.

The output entry shape is:

```json
{
  "cardId": "xy1-1",
  "setId": "xy1",
  "name": "Venusaur-EX",
  "status": "BLOCKED",
  "source": {
    "sourcePrintingId": "xy1-1",
    "apiUrl": "https://api.pokemontcg.io/v2/cards/xy1-1",
    "imageUrl": "https://images.pokemontcg.io/xy1/1_hires.png",
    "checkedAt": "2026-06-07",
    "printedText": "...",
    "authorityUrls": []
  },
  "mechanics": [],
  "evidence": {
    "textVerified": false,
    "rulingVerified": false,
    "currentRulesVerified": false,
    "contractTests": [],
    "integrationTests": [],
    "interactionTests": []
  }
}
```

Do not place API keys in the script or repository. Read optional `POKEMON_TCG_API_KEY` from the environment.

**Step 5: Generate the manifests**

Run:

```powershell
node scripts/generate-card-certification-manifests.mjs
```

Expected:

```text
xy1: 149 BLOCKED cards
bw10: 105 BLOCKED cards
sv3pt5: 207 BLOCKED cards
total: 461 BLOCKED cards
```

**Step 6: Run the loader and coverage tests**

```powershell
mvn -f BE/pom.xml '-Dtest=JsonCardCertificationServiceTest,CardCertificationManifestCoverageTest' test
```

Expected: all tests pass.

**Step 7: Prove deterministic output**

Run:

```powershell
node scripts/generate-card-certification-manifests.mjs
git diff --exit-code -- BE/src/main/resources/card-certification
```

Expected: no diff after a second generation.

**Step 8: Commit**

```powershell
git add scripts/generate-card-certification-manifests.mjs scripts/card-certification-overrides.json BE/src/main/resources/card-certification BE/src/test/java/ar/edu/utn/frc/tup/piii/certification/CardCertificationManifestCoverageTest.java
git commit -m "chore: generate three-set certification baseline"
```

## Task 3: Expose Certification Status In Every Card Response

**Files:**

- Modify: `BE/src/main/java/ar/edu/utn/frc/tup/piii/models/Card.java`
- Modify: `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/CardServiceImpl.java`
- Modify: `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/CardServiceTest.java`
- Create: `BE/src/main/java/ar/edu/utn/frc/tup/piii/controllers/CardCertificationController.java`
- Create: `BE/src/test/java/ar/edu/utn/frc/tup/piii/controllers/CardCertificationControllerTest.java`

**Step 1: Write failing service tests**

Add tests proving:

- repository-backed `getAllCards()` enriches every card;
- API-backed cards are enriched;
- `getCardById()` is enriched;
- unknown cards are returned as `BLOCKED`;
- the report endpoint returns totals `461`, `461 BLOCKED`, `0 CERTIFIED`.

Use a mocked `CardCertificationService`; do not duplicate manifest behavior in `CardServiceTest`.

**Step 2: Run focused tests and confirm failure**

```powershell
mvn -f BE/pom.xml '-Dtest=CardServiceTest,CardCertificationControllerTest' test
```

Expected: tests fail because cards and report endpoint do not expose certification.

**Step 3: Add the typed field to the card model**

Add to `Card`:

```java
private CardCertificationStatus certificationStatus = CardCertificationStatus.BLOCKED;
```

Keep JSON serialization as enum strings: `BLOCKED`, `IN_REVIEW`, or `CERTIFIED`.

**Step 4: Enrich cards at the service boundary**

Inject `CardCertificationService` into `CardServiceImpl` and route every returned card through:

```java
private Card applyCertification(Card card) {
    card.setCertificationStatus(cardCertificationService.statusOf(card.getId()));
    return card;
}
```

Apply it after `CardEntityMapper.toModel(...)` and after external API mapping. Do not put Spring dependencies into the static entity mapper.

**Step 5: Add the read-only report endpoint**

Create:

```java
@RestController
@RequestMapping("/certification")
@RequiredArgsConstructor
public class CardCertificationController {
    private final CardCertificationService cardCertificationService;

    @GetMapping("/report")
    public ResponseEntity<CardCertificationReport> report() {
        return ResponseEntity.ok(cardCertificationService.report());
    }
}
```

**Step 6: Run focused tests**

```powershell
mvn -f BE/pom.xml '-Dtest=CardServiceTest,CardCertificationControllerTest' test
```

Expected: all tests pass.

**Step 7: Commit**

```powershell
git add BE/src/main/java/ar/edu/utn/frc/tup/piii/models/Card.java BE/src/main/java/ar/edu/utn/frc/tup/piii/services/CardServiceImpl.java BE/src/main/java/ar/edu/utn/frc/tup/piii/controllers/CardCertificationController.java BE/src/test/java/ar/edu/utn/frc/tup/piii/services/CardServiceTest.java BE/src/test/java/ar/edu/utn/frc/tup/piii/controllers/CardCertificationControllerTest.java
git commit -m "feat: expose card certification status"
```

## Task 4: Enforce Certification In Deck Mutations And Random Decks

**Files:**

- Modify: `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/DeckServiceImpl.java`
- Modify: `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/DeckServiceTest.java`
- Modify: `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/DeckServiceIntegrationTest.java`

**Step 1: Write failing deck tests**

Add tests for:

```java
@Test
void rejectsDeckCreationWhenAnyCardIsNotCertified() {
    when(cardCertificationService.uncertifiedCardIds(anyCollection()))
            .thenReturn(List.of("xy1-25"));

    assertThatThrownBy(() -> deckService.createDeck(playerId, request))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("xy1-25");
}

@Test
void rejectsDeckUpdateWhenAnyCardIsNotCertified() {
    // Same fail-closed expectation for update.
}

@Test
void randomDeckUsesOnlyCertifiedCards() {
    // Capture selected IDs and assert all are certified.
}

@Test
void randomDeckFailsWhenCertifiedPoolCannotBuildALegalDeck() {
    assertThatThrownBy(() -> deckService.createRandomDeck(playerId))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("certified card pool");
}
```

The integration test must prove an actual persisted blocked card is rejected, not only a mock interaction.

**Step 2: Run focused tests and confirm failure**

```powershell
mvn -f BE/pom.xml '-Dtest=DeckServiceTest,DeckServiceIntegrationTest' test
```

Expected: new tests fail because current validation checks only supported set IDs.

**Step 3: Add the certification guard after catalog validation**

Inject `CardCertificationService` and add:

```java
private void validateCertifiedCards(List<CardEntity> cards) {
    List<String> blockedIds = cardCertificationService.uncertifiedCardIds(
            cards.stream().map(CardEntity::getId).toList()
    );
    if (!blockedIds.isEmpty()) {
        throw new BadRequestException(
                "Deck contains cards that are not certified for play: "
                        + String.join(", ", blockedIds)
        );
    }
}
```

Call it for both create and update after all IDs are resolved and before persistence.

For random decks, filter the candidate pool by `statusOf(id) == CERTIFIED` before applying deck composition logic. Never generate a deck and validate it afterward.

**Step 4: Run focused tests**

```powershell
mvn -f BE/pom.xml '-Dtest=DeckServiceTest,DeckServiceIntegrationTest' test
```

Expected: all tests pass.

**Step 5: Commit**

```powershell
git add BE/src/main/java/ar/edu/utn/frc/tup/piii/services/DeckServiceImpl.java BE/src/test/java/ar/edu/utn/frc/tup/piii/services/DeckServiceTest.java BE/src/test/java/ar/edu/utn/frc/tup/piii/services/DeckServiceIntegrationTest.java
git commit -m "feat: reject uncertified cards from decks"
```

## Task 5: Block Stale Decks At Game Creation And Join

**Files:**

- Modify: `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/impl/GameSessionServiceImpl.java`
- Modify: `BE/src/test/java/ar/edu/utn/frc/tup/piii/services/GameSessionServiceTest.java`
- Create: `BE/src/test/java/ar/edu/utn/frc/tup/piii/integration/UncertifiedDeckGameStartIntegrationTest.java`

**Step 1: Write failing service tests**

Cover:

- game creation rejects the host deck if it contains blocked or in-review cards;
- joining rejects the guest deck if it contains blocked or in-review cards;
- joining also revalidates the host deck to catch certification rollback after game creation;
- a certified host and guest proceed unchanged.

Use `ConflictException` for stale persisted decks because the deck exists but is no longer playable.

**Step 2: Run focused tests and confirm failure**

```powershell
mvn -f BE/pom.xml '-Dtest=GameSessionServiceTest,UncertifiedDeckGameStartIntegrationTest' test
```

Expected: blocked decks currently reach game setup.

**Step 3: Add a reusable game-start validation method**

Inject `CardCertificationService` and add:

```java
private DeckEntity requirePlayableDeck(Long deckId) {
    DeckEntity deck = requireDeck(deckId);
    List<String> blockedIds = cardCertificationService.uncertifiedCardIds(
            deck.getCards().stream()
                    .map(CardEntity::getId)
                    .toList()
    );
    if (!blockedIds.isEmpty()) {
        throw new ConflictException(
                "Deck " + deckId + " is not playable because these cards are not certified: "
                        + String.join(", ", blockedIds)
        );
    }
    return deck;
}
```

Use it at host game creation and for both decks immediately before `joinGame` initializes gameplay.

**Step 4: Run focused tests**

```powershell
mvn -f BE/pom.xml '-Dtest=GameSessionServiceTest,UncertifiedDeckGameStartIntegrationTest' test
```

Expected: all tests pass.

**Step 5: Commit**

```powershell
git add BE/src/main/java/ar/edu/utn/frc/tup/piii/services/impl/GameSessionServiceImpl.java BE/src/test/java/ar/edu/utn/frc/tup/piii/services/GameSessionServiceTest.java BE/src/test/java/ar/edu/utn/frc/tup/piii/integration/UncertifiedDeckGameStartIntegrationTest.java
git commit -m "feat: block uncertified decks from games"
```

## Task 6: Remove Uncertified Cards From Every Angular Selection Path

**Files:**

- Modify: `FE/src/app/core/services/card.service.ts`
- Modify: `FE/src/app/shared/models/zod-schemas.ts`
- Modify: `FE/src/app/features/deck-builder/pages/deck-builder-page/deck-builder-page.ts`
- Modify: `FE/src/app/features/deck-builder/pages/deck-builder-page/deck-builder-page.html`
- Modify: `FE/src/app/features/deck-builder/pages/deck-builder-page/deck-builder-page.spec.ts`
- Modify: `FE/src/app/features/pokedex/domain/models/pokemon-card.ts`
- Modify: `FE/src/app/features/pokedex/pages/pokedex-page/pokedex-page.ts`
- Modify: `FE/src/app/features/pokedex/pages/pokedex-page/pokedex-page.html`
- Modify: `FE/src/app/features/pokedex/pages/pokedex-page/pokedex-page.css`
- Modify: `FE/src/app/features/pokedex/pages/pokedex-page/pokedex-page.spec.ts`

**Step 1: Write failing schema and Deck Builder tests**

Add a shared type:

```typescript
export type CardCertificationStatus = 'BLOCKED' | 'IN_REVIEW' | 'CERTIFIED';
```

Before implementing it, add tests proving:

- schemas accept all three statuses and reject unknown strings;
- `filteredCards()` contains only certified cards;
- `canAdd(blockedCard)` is false;
- `canAdd(inReviewCard)` is false;
- import ignores blocked and in-review IDs and reports them to the user;
- loading an old deck can still render its blocked card for diagnosis, but save remains disabled until it is removed;
- Pokedex displays all cards and their certification status.

Update every test card factory to default to:

```typescript
certificationStatus: 'CERTIFIED'
```

This avoids accidentally changing unrelated existing test intent.

**Step 2: Run focused frontend tests and confirm failure**

Run from `FE`:

```powershell
npm.cmd test -- --watch=false --browsers=ChromeHeadless --include="src/app/features/deck-builder/pages/deck-builder-page/deck-builder-page.spec.ts"
```

Expected: tests fail because the API model and selection logic do not know certification.

**Step 3: Extend API and Zod contracts**

Add to `BackendCard` and all card schemas:

```typescript
certificationStatus: z.enum(['BLOCKED', 'IN_REVIEW', 'CERTIFIED'])
```

Do not make the field optional. Missing backend certification is a contract failure.

Add the same required property to the Pokedex `PokemonCard` model and extend its set filter union to:

```typescript
export type SetId = 'all' | 'xy1' | 'bw10' | 'sv3pt5';
```

**Step 4: Enforce selection filtering**

In Deck Builder:

```typescript
private isCertified(card: BackendCard): boolean {
  return card.certificationStatus === 'CERTIFIED';
}
```

Apply it:

- before search/type/set filters in `filteredCards`;
- at the start of `canAdd`;
- when resolving import IDs;
- before save as a final client-side guard.

Keep existing-deck cards available in the deck list even if their status later becomes blocked, so the user can identify and remove them.

**Step 5: Add Pokedex status labels**

Show one of:

- `Certified for play`
- `In certification review`
- `Catalog only - blocked from play`

Use text as well as color. Do not imply that catalog visibility means playability.

**Step 6: Run focused and full frontend verification**

```powershell
npm.cmd --prefix FE run build
npm.cmd --prefix FE test -- --watch=false --browsers=ChromeHeadless
```

Expected: build and all frontend tests pass.

**Step 7: Commit**

```powershell
git add FE/src/app/core/services/card.service.ts FE/src/app/shared/models/zod-schemas.ts FE/src/app/features/deck-builder/pages/deck-builder-page FE/src/app/features/pokedex/domain/models/pokemon-card.ts FE/src/app/features/pokedex/pages/pokedex-page
git commit -m "feat: hide uncertified cards from deck selection"
```

## Task 7: Inventory Existing OLA 0-2 Work Without Auto-Certifying It

**Files:**

- Create: `scripts/audit-card-certification-baseline.mjs`
- Create: `docs/card-certification/2026-06-07-implementation-baseline.json`
- Create: `docs/card-certification/README.md`
- Reference: `BE/src/main/java/ar/edu/utn/frc/tup/piii/effects/EffectRegistryFactory.java`
- Reference: `BE/src/test/java/ar/edu/utn/frc/tup/piii/effects`

**Step 1: Add a failing script-level assertion**

The script must exit nonzero unless:

- all 461 manifest IDs appear in the report;
- every registered card ID belongs to a manifest;
- duplicate registrations are reported as errors;
- evidence discovery never changes manifest status;
- the three source commits are recorded.

Run before implementation:

```powershell
node scripts/audit-card-certification-baseline.mjs
```

Expected: failure because the script does not exist.

**Step 2: Implement the baseline auditor**

The script must read:

- all three manifest files;
- `EffectRegistryFactory.java` registrations;
- effect tests and integrated game tests for literal card IDs;
- `git show --name-only` for `b2c0220`, `c4d3f53`, and `f1ccc9f`.

For every card, emit:

```json
{
  "cardId": "xy1-116",
  "status": "BLOCKED",
  "hasRegistryEntry": true,
  "contractTestFiles": [],
  "integrationTestFiles": [],
  "sourceCommits": ["b2c0220"],
  "assessment": "IMPLEMENTED_NOT_CERTIFIED"
}
```

Allowed assessments:

- `NO_SPECIAL_EFFECT_EXPECTED`
- `IMPLEMENTED_NOT_CERTIFIED`
- `PARTIALLY_IMPLEMENTED`
- `NO_IMPLEMENTATION_EVIDENCE`

The auditor may identify candidates; it must never write `CERTIFIED` to a manifest.

**Step 3: Document how existing work is preserved**

`docs/card-certification/README.md` must state:

- OLA 0-2 code remains in place;
- certification is stricter than registry presence;
- each candidate is rechecked against official text, current rules, errata, and integration behavior;
- correct prior tests count as evidence and should be retained;
- approximations such as search-to-hand versus direct-to-play must be corrected before certification.

Name the already identified Evosoda mismatch as an example, without claiming it is the only mismatch.

**Step 4: Generate and validate the baseline**

```powershell
node scripts/audit-card-certification-baseline.mjs
node scripts/audit-card-certification-baseline.mjs --check
```

Expected: the second command confirms the committed report is current and still shows `0 CERTIFIED` at foundation completion.

**Step 5: Commit**

```powershell
git add scripts/audit-card-certification-baseline.mjs docs/card-certification
git commit -m "docs: inventory existing card fidelity work"
```

## Task 8: Make Certification Validation A CI Gate

**Files:**

- Modify: `.github/workflows/ci.yml`
- Modify: `BE/src/test/java/ar/edu/utn/frc/tup/piii/certification/CardCertificationManifestCoverageTest.java`

**Step 1: Add a negative manifest test**

Add a test fixture with a `CERTIFIED` card lacking an integration test and prove the loader rejects it. This prevents a status-only promotion in pull requests.

**Step 2: Add frontend verification to CI**

Add a separate `frontend` job using Node 22:

```yaml
frontend:
  runs-on: ubuntu-latest
  defaults:
    run:
      working-directory: FE
  steps:
    - uses: actions/checkout@v4
    - uses: actions/setup-node@v4
      with:
        node-version: 22
        cache: npm
        cache-dependency-path: FE/package-lock.json
    - run: npm ci
    - run: npm run build
    - run: npm test -- --watch=false --browsers=ChromeHeadless
```

Keep the existing backend `mvn verify` job. Because manifest tests run under Maven, malformed or unsupported certification claims block CI.

**Step 3: Add baseline drift checking**

Add a repository-root CI step:

```yaml
- name: Check card certification baseline
  run: node scripts/audit-card-certification-baseline.mjs --check
```

Place it in a Node-enabled job after checkout.

**Step 4: Run local equivalents**

```powershell
mvn -f BE/pom.xml clean verify
npm.cmd --prefix FE ci
npm.cmd --prefix FE run build
npm.cmd --prefix FE test -- --watch=false --browsers=ChromeHeadless
node scripts/audit-card-certification-baseline.mjs --check
```

Expected: all commands pass.

**Step 5: Commit**

```powershell
git add .github/workflows/ci.yml BE/src/test/java/ar/edu/utn/frc/tup/piii/certification
git commit -m "ci: enforce card certification contracts"
```

## Task 9: Run End-To-End Foundation Verification

**Files:**

- Modify: `docs/superpowers/plans/2026-06-06-full-fidelity-audit.md`
- Modify: `docs/superpowers/specs/2026-06-07-three-set-card-certification-design.md`

**Step 1: Run the complete backend suite**

```powershell
mvn -f BE/pom.xml clean verify
```

Expected: all tests and coverage checks pass.

If `BE/docs/api_doc/swagger.json` changes only because tests regenerated it, inspect it. Restore it unless the certification endpoint is intentionally part of the API documentation update.

**Step 2: Run the complete frontend suite**

```powershell
npm.cmd --prefix FE run build
npm.cmd --prefix FE test -- --watch=false --browsers=ChromeHeadless
```

Expected: build and all tests pass.

**Step 3: Verify exact report totals**

Start the backend using the repository's normal development configuration, then request:

```powershell
Invoke-RestMethod -Uri http://localhost:8080/certification/report | ConvertTo-Json -Depth 6
```

Expected foundation totals:

```json
{
  "totalCards": 461,
  "totalsByStatus": {
    "BLOCKED": 461,
    "IN_REVIEW": 0,
    "CERTIFIED": 0
  }
}
```

**Step 4: Verify runtime selection behavior**

Open Deck Builder and Pokedex:

- Pokedex shows all available catalog cards with status.
- Deck Builder offers zero cards while all manifests are blocked.
- importing a blocked ID does not add it;
- backend rejects a direct deck API request containing a blocked ID;
- a persisted stale deck cannot create or join a game.

Capture the tested URLs and observed results in the plan status update.

**Step 5: Update plan statuses honestly**

Update the full-fidelity audit:

- foundation: complete;
- OLA 0-2: implemented evidence awaiting reconciliation;
- all three sets: not certified;
- next required plan: Batch 01 minimum playable core.

Update the design spec only if implementation forced an architectural decision. Do not change the agreed certification standard to fit existing code.

**Step 6: Review the final diff**

```powershell
git status --short
git diff --stat
git log --oneline --decorate -10
```

Expected: only foundation files are changed in the implementation worktree, with no unrelated user changes.

**Step 7: Final documentation commit**

```powershell
git add docs/superpowers/plans/2026-06-06-full-fidelity-audit.md docs/superpowers/specs/2026-06-07-three-set-card-certification-design.md
git commit -m "docs: record certification foundation results"
```

## Foundation Exit Criteria

Do not mark this plan complete unless all are true:

- [x] Production manifests contain exactly 461 unique cards.
- [x] All initial entries are explicitly `BLOCKED`.
- [x] Certified entries cannot load without contract and integration evidence.
- [x] Unknown IDs fail closed.
- [x] Catalog APIs expose status.
- [x] Deck create and update reject uncertified cards.
- [x] Random decks use only certified cards.
- [x] Game create and join reject stale uncertified decks.
- [x] Deck Builder has no path to select or import uncertified cards.
- [x] Pokedex still shows catalog cards with honest status.
- [x] OLA 0-2 work has a per-card baseline report.
- [x] Backend `clean verify` passes.
- [x] Frontend build and ChromeHeadless tests pass.
- [x] CI runs both backend and frontend gates.
- [x] Audit docs still state that full three-set fidelity is pending.

Implementation result, verified on 2026-06-07:

- backend: 591 tests, zero failures, coverage and Checkstyle gates met;
- frontend: production build completed and 288 ChromeHeadless tests passed;
- manifest report: 461 `BLOCKED`, zero `IN_REVIEW`, zero `CERTIFIED`;
- direct blocked-card deck creation rejected with HTTP 400;
- integrated browser control was unavailable because its Windows sandbox could
  not start; Deck Builder and Pokedex behavior was verified through Angular
  component tests instead.

The next implementation plan must be **Batch 01: minimum playable core**. It should promote only named cards whose manifests contain complete source review, contract tests, integrated game tests, and required interaction evidence.
