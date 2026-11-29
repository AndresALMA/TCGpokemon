# Tareas Completadas (Done)

> Actualizado: 2026-05-30. Refleja el estado real del repo en `develop` (commit `dd2d426`).

## C0 — Baseline técnico ✅
- [x] Estructura de paquetes (`entities`, `repositories`, `models`, `services`, `clients`, `configs`, `controllers`, `exceptions`, `dtos`, `engine`).
- [x] Manejo global de excepciones (`GlobalExceptionHandler` con `@ControllerAdvice`).
- [x] CORS configurado (pendiente endurecer headers — ver `docs/ToDo_List/2026-05-30-auditoria-integral.md` C2).
- [x] `PokemonTCGClient` con configuración de timeouts + API key opcional.
- [x] `BadRequestException` y `ResourceNotFoundException`.

## C1 — PostgreSQL + catálogo soportado ✅
- [x] PostgreSQL 18 + Flyway 11 + 13 migraciones aplicadas (V1–V13).
- [x] Modelado mínimo: `player`, `card_cache`, `deck`, `deck_card`, `game`, `game_player`, `game_action_log`, `attack_costs`, `weakness_resistance`.
- [x] Índices y constraints (V7: índices en `card.set_code`, `deck.player_id`, etc. + constraint `deck_cards`).
- [x] Seed xy1 (146 cartas custom — decisión pendiente de revisar) + bw10 completo (105 cartas reales tras V5+V6+V10−V11).
- [x] V13 agrega Switch, Lysandre, Pokémon Catcher (necesarios para efectos G4–G5).
- [x] Cliente externo configurable (`POKEMON_TCG_API_KEY`, timeouts, `POKEMON_TCG_SYNC_ENABLED`).
- [x] Sincronización inicial idempotente xy1 + bw10.
- [x] `CardCatalogSynchronizer` + tests.
- [x] `PostgresFlywayIntegrationTest` (skip si Docker no disponible).
- [x] Tests de repositorios (`AbstractRepositoryTest`, `CardRepositoryTest`, `DeckRepositoryTest`).

## C2 — Deck Builder backend ✅
- [x] CRUD de mazos (`POST/GET/PUT/DELETE /decks`, `POST /decks/random`, `GET /decks/player/{id}`).
- [x] Validaciones de mazo (6 reglas) con `@DisplayName` y tests dedicados:
  - 60 cartas exactas
  - ≤ 4 copias por nombre (excepto Basic Energy)
  - ≥ 1 Pokémon Básico
  - ≤ 1 ACE SPEC
  - ≤ 4 Special Energy
  - Catálogo soportado (rechazo de cartas externas)
- [x] Mensajes de error accionables (RNF-06).
- [x] `CreateDeckRequest` con `@Valid`.

## C3 — Modelos de dominio ✅
- [x] Jerarquía `Card` (abstract) → `PokemonCard`, `TrainerCard`, `EnergyCard`.
- [x] `PokemonCard.isEx`, `stage` (BASIC, STAGE_1, STAGE_2).
- [x] `TrainerCard.trainerType` (ITEM, ITEM_ACE_SPEC, SUPPORTER, STADIUM, POKEMON_TOOL).
- [x] `EnergyCard.energyType` (BASIC, SPECIAL).
- [x] `GameState`, `PlayerState`, `PokemonInPlay`, `StatusEffectSet`.
- [x] Condiciones especiales: `BURNED`/`POISONED` coexistentes + `ExclusiveStatusCondition` para {ASLEEP, CONFUSED, PARALYZED}.
- [x] `PlayerAction` sealed con todos los subtipos.
- [x] `GameEvent` con records para cada evento (CardPlayed, EnergyAttached, Evolved, Attacked, DamageDealt, Knockout, PrizeTaken, StatusApplied, TurnEnded, GameFinished, MulliganDeclared, OpponentDrewExtraCard, SuddenDeathStarted).
- [x] Excepciones `InvalidTurnException` (409) y `RuleViolationException` (422).

## C4 — Game Engine completo ✅
- [x] Aislamiento del engine verificado: sin imports de Spring/JPA/WebSocket.
- [x] Setup completo: `DeckShuffler` (Fisher-Yates con seed), `CoinFlipper` (determinista), `GameSetup` con mulligan loop.
- [x] `TurnManager` con DRAW/MAIN/ATTACK/BETWEEN_TURNS, skip-draw en primer turno del primer jugador.
- [x] `RuleValidator` con todas las reglas de fase MAIN.
- [x] `AttackPipeline` con 7 handlers (energy → confusion → target → prerequisite → modifier → damage → post-damage). **Nota: AttackPrerequisiteHandler aún es stub** — ver auditoría.
- [x] `DamageCalculator` con weakness ×2, resistance −20 mín 0.
- [x] `StatusEffectManager` con orden fijo Poisoned → Burned → Asleep → Paralyzed.
- [x] `VictoryConditionChecker` + `KnockoutResolver` (EX = 2 premios, Sudden Death).
- [x] `ActionDispatcher` stateless con handler por cada `PlayerAction`.
- [x] `GameEngine` facade.
- [x] **384 tests** en 54 archivos, **11/11 escenarios obligatorios §4.8 cubiertos**.
- [x] JaCoCo gate ≥90% en `RuleValidator` + `DamageCalculator` + `StatusEffectManager`.

## C5 — REST + WS + Efectos ✅
- [x] `GameController` REST: `POST /games`, `POST /games/{id}/join`, `GET /games/{id}`, `GET /games/{id}/log`, `POST /games/{id}/actions`.
- [x] `GameSessionService`, `GameCommandService` con persistencia de snapshot + log.
- [x] `WebSocketConfig` (STOMP) + `GameStateBroadcaster`.
- [x] `GameStateMapper.toPlayerView(state, viewerId)` con **DTO security §5.5 cubierta** (mano/mazo/premios del rival nunca serializados — verificado con tests de JSON).
- [x] `ActionRequestConverter` para mapeo de payloads.
- [x] **Efectos por grupos**:
  - [x] G1–G3 (status, daño moneda, draw): cubiertos en EffectRegistryFactory.
  - [x] G4: target trainer effects (T2) + lock flags (A8).
  - [x] G4b/G5b: Switch (T3), Lysandre + Pokémon Catcher (T4).
  - [x] G6: active abilities H1 (Mystical Fire, Water Shuriken).
  - [x] G7: deck search T5 con `PendingDecision` + `RESOLVE_SELECTION`.
  - [x] G8: tools T7 + stadiums T6 + passive abilities H2.

### Completado para cerrar C5
- [x] Implementar `AttackPrerequisiteHandler` (paso 4 del pipeline).
- [x] Invocar pasivas en `StatusEffectManager.processBetweenTurns` (paso 5 del Plan §4.6).
- [x] Cerrar agujero CORS.
- [x] Agregar `@Transactional` a `PlayerServiceImpl` y revisar el resto.
- [x] Sanitizar `GlobalExceptionHandler.handleExternalApiException`.
- [x] Validar rangos en `ActionRequestConverter`.

## C6 — Frontend catálogo y Deck Builder ✅
- [x] Modelo FE tipado sin `any`, `DictionaryService`, `OnPush`, API externa removida.
- [x] Deck Builder UI con validaciones live con feedback (mensaje accionable) y guardado/edición de mazos.

## C7 — Frontend lobby, tablero y WebSocket ✅
- [x] Lobby funcional y tablero jugable con drag & drop.
- [x] Conexión WS con reconexión y replay.

## C8 — Entrega final y Bonus ✅
- [x] C8-A: Patrón State para TurnPhase (DrawPhase, MainPhase, AttackPhase, BetweenTurnsPhase).
- [x] C8-B: Eliminación de N+1 en listGames con batch fetch.
- [x] C8-C: Migración V19 con deck temático de Charizard EX.
- [x] C8-D: Configuración de Playwright con tests E2E de lobby y game board + globalSetup para saltear en CI si los servidores están apagados.
- [x] C8-E: ADRs y documentación de deploy.
- [x] **Bonus 1**: Chat en tiempo real por WebSocket STOMP.
- [x] **Bonus 2**: Animaciones CSS (damage flash, hover en cartas, slide-down en toasts).
- [x] **Bonus 3**: Página de ranking/historial con endpoint propio y robustez para partidas abandonadas (fallback de winnerId/opponentId).
