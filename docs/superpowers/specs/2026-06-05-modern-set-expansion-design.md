# Modern Set Expansion Design

Date: 2026-06-05
Branch target: `feature/modern-set-expansion`
Status: Draft approved for implementation planning

> **Policy update 2026-06-07:** the catalog foundation in this document remains
> valid, but its `DECK_BUILDABLE` partial-support policy is superseded by
> `docs/superpowers/specs/2026-06-07-three-set-card-certification-design.md`.
> Cards may remain visible in the catalog before certification, but Deck Builder
> selection, backend deck validation, and game start require `CERTIFIED`.

## Context

The current `develop` branch supports a local catalog centered on `xy1` and
`bw10`. Both the backend catalog service and deck validation still encode that
support boundary directly in code. The next product goal is different from
adding more prebuilt decks: the project needs real modern Pokemon TCG sets so
players have more card variety. Seed decks should come after the catalog and
engine foundations are in place.

The first modern pilot set will be Scarlet & Violet 151, API id `sv3pt5`. It is
modern, includes Kanto cards, and gives visible support for Mew and Mewtwo:
Mewtwo appears as card 150 and Mew ex as card 151 in the official checklist.

Primary references:

- Pokemon TCG API set search: https://docs.pokemontcg.io/api-reference/sets/search-sets/
- Pokemon TCG API set object: https://docs.pokemontcg.io/api-reference/sets/set-object/
- Official Scarlet & Violet 151 checklist: https://assets.pokemon.com/assets/cms2/pdf/trading-card-game/checklist/mew_web_cardlist_en.pdf
- Scrydex set reference for `sv3pt5`: https://scrydex.com/pokemon/expansions/151/sv3pt5

## Goals

1. Replace hardcoded `xy1`/`bw10` assumptions with a supported-set source of
   truth that can include modern real sets.
2. Import real cards from pokemontcg.io for supported sets, starting with
   `sv3pt5`.
3. Let the frontend discover and filter supported sets dynamically.
4. Make deck validation accept cards from the configured supported sets.
5. Mark card playability separately from catalog availability so modern cards
   can enter the catalog before every modern effect is implemented.
6. Use the new structure to create simple public seed decks later, after the
   pilot set and minimum engine compatibility are stable.

## Non Goals

- Do not import every modern set in the first implementation.
- Do not hand-write full SQL seeds for every card in `sv3pt5` unless the API
  sync path proves unworkable.
- Do not promise full faithful behavior for every modern card effect in the
  first iteration.
- Do not replace the existing `xy1` custom seed. It remains supported for
  compatibility with current engine effect registrations.
- Do not build a large admin console in this first pass.

## Architecture

### Supported Sets

Introduce a backend-supported set source of truth. The implementation can start
with configuration and evolve to a table if needed:

```properties
pokemon.tcg.supported-sets=xy1,bw10,sv3pt5
```

`CardServiceImpl`, `DeckServiceImpl`, Swagger text, and tests should read this
source instead of duplicating literal checks for `xy1` and `bw10`.

Expected behavior:

- `GET /cards?setId=sv3pt5` returns cached 151 cards after sync/import.
- Unsupported `setId` still returns a clear 400.
- Existing `xy1` and `bw10` behavior remains compatible.

### Set Metadata

Add a lightweight set metadata path so the frontend does not hardcode filters.
The exact storage can be either cached DB rows or derived from configured sets
plus API response metadata.

Minimum backend model:

- `id`: example `sv3pt5`
- `name`: example `151`
- `series`: example `Scarlet & Violet`
- `printedTotal`
- `total`
- `releaseDate`
- `logoUrl`
- `symbolUrl`
- `syncStatus`: `NOT_SYNCED`, `SYNCED`, `PARTIAL`, `FAILED`
- `playabilityStatus`: `CATALOG_ONLY`, `PARTIAL_ENGINE`, `DECK_READY`

Minimum endpoint:

- `GET /sets/supported`

This keeps Pokedex and Deck Builder dynamic and gives the UI enough metadata to
explain that some modern cards are catalog-ready before they are fully playable.

### External Import

Reuse the existing `PokemonTCGClient` and catalog synchronization flow, but
make it iterate over all supported set ids. The import must be idempotent.

Rules:

- Sync must be disabled in tests unless explicitly tested.
- API timeouts and optional API key remain configurable.
- Import should not delete existing cards from older sets.
- If one modern set fails to sync, existing cached sets remain usable and the
  failed set is marked with a clear status.

### Deck Validation

Deck rules remain the current project rules:

- exactly 60 cards
- at least 1 Basic Pokemon
- maximum 4 copies by name, except Basic Energy
- maximum 1 ACE SPEC
- maximum 4 Special Energy

The catalog rule changes from "must be xy1 or bw10" to "must belong to a
supported set". This is intentionally broader than engine support. A second
playability check should prevent seed decks and quick-play flows from relying
on unsupported modern effects.

### Engine Compatibility Layer

Modern cards create a real engine risk: the catalog can import the text and
images quickly, but the current engine implements many effects by explicit card
ids such as `xy1-*` and `bw10-*`.

Add a small compatibility layer before modern seed decks:

- `CATALOG_ONLY`: card is visible and can be inspected.
- `BLOCKED` / `IN_REVIEW`: card is not selectable for a playable deck.
- `CERTIFIED`: card behavior and data passed the source, contract, integration,
  and interaction gates defined by the three-set certification design.

Initial `sv3pt5` target:

- Pokemon ex rule support enough to treat Mew ex and other ex Pokemon correctly
  for game setup, prizes, and display.
- Basic attacks with fixed damage and normal energy costs.
- Simple trainers only if they map cleanly to existing primitives.
- Unsupported abilities or trainer effects must be visible as text but not
  silently treated as working.

### Frontend

Frontend changes should follow `FE/AGENTS.md`: standalone components, signals,
computed state, OnPush, dynamic routes/lazy loading where applicable, no
`ngClass`/`ngStyle`, and no new `any`.

Required changes:

- Pokedex loads supported sets from `GET /sets/supported`.
- Deck Builder set filter is dynamic.
- Cards from `sv3pt5` show real art, set name, rarity, type, HP, attacks, and
  card text already available in the backend model.
- Cards show their certification indicator when the backend reports
  `BLOCKED` or `IN_REVIEW`.
- Community/Deck views keep public decks discoverable, but seed deck expansion
  waits for the second implementation wave.

### Seed Decks

Seed decks are a follow-up wave after `sv3pt5` import and engine compatibility
land. The goal is to create simple public decks that are fun and stable, not
perfect competitive lists.

Recommended first seed themes:

- Mew ex / Psychic basics from Scarlet & Violet 151.
- Mewtwo / Psychic control from Scarlet & Violet 151.
- Starter trio variants if their effects are simple enough.

Each seed deck must pass the existing deck validation rules plus the new
playability guard for quick-play use.

## Dependency Map

Backend prerequisites that already exist:

- `PokemonTCGClient`
- `CardServiceImpl.synchronizeCatalog()`
- `CardRepository.countBySetCode(String setCode)`
- card hierarchy entities and mappers
- `DeckServiceImpl` deck validation rules
- `GET /cards` and `GET /cards/{id}`

Known missing foundations:

- dynamic supported-set source
- set metadata endpoint/model
- playability status for modern cards
- engine support marker for imported modern cards
- tests that verify modern set import and set-aware deck validation

## Testing Strategy

Backend tests:

- supported-set config parses `xy1,bw10,sv3pt5`
- `CardServiceImpl` sync requests every configured set
- `GET /cards?setId=sv3pt5` works after mocked sync
- unsupported set still returns 400
- `DeckServiceImpl` accepts supported modern cards and rejects unsupported sets
- set metadata endpoint returns `sv3pt5`
- playability markers are present for modern cards

Frontend tests:

- Pokedex renders dynamic set filters from service data
- Deck Builder filters by `sv3pt5`
- modern card playability labels render without breaking existing cards
- no regression for existing `xy1`/`bw10` deck builder flow

Manual verification:

- Run backend with `POKEMON_TCG_SYNC_ENABLED=true`.
- Confirm `GET /sets/supported` includes `sv3pt5`.
- Confirm `GET /cards?setId=sv3pt5` returns Mewtwo and Mew ex after sync.
- Confirm Pokedex and Deck Builder show Scarlet & Violet 151.
- Confirm existing games still work with existing decks.

## Rollout Plan

1. Planning branch: write this design and implementation plan.
2. Implementation branch 1: supported sets and `sv3pt5` catalog import.
3. Implementation branch 2: frontend dynamic set filters and playability labels.
4. Implementation branch 3: minimum engine compatibility for modern simple
   cards and Pokemon ex.
5. Implementation branch 4: public seed decks based on `sv3pt5`.

## Risks

- API availability can make local bootstrap unstable. Tests must mock the
  external client, and production sync must fail gracefully.
- Imported modern cards may include mechanics not supported by the engine. The
  playability layer is required to avoid pretending unsupported effects work.
- `xy1` is historically custom and not a faithful real XY Base Set. The modern
  import must not rewrite or normalize old ids.
- More catalog cards can slow frontend filters if the UI keeps filtering large
  arrays client-side. If this appears, move filtering to backend queries.

## Decisions

- Supported sets stay config-first in the first implementation. A DB table is
  deferred until there is a real admin workflow for changing supported sets at
  runtime.
- Playability is exposed in API responses and can be computed server-side from
  backend metadata. It does not require a new DB table in the first wave unless
  implementation proves that static metadata is too brittle.
- The first implementation wave does not decide playable seed deck lists. It
  only proves that `sv3pt5` imports correctly and that Mewtwo/Mew ex are visible
  in the catalog. Seed deck composition is handled in the follow-up seed-deck
  wave after engine compatibility is measured.
