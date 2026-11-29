# PLAN MAESTRO v2 — Proyecto Pokémon TCG

> Versión 2 del plan. Mantiene la estructura por fases del original pero cierra las 8 brechas detectadas contra el TPI: patrones de diseño, reglas finas de RF-01, tipos de cartas RF-02, seguridad de DTOs (RNF-05), rendimiento (RNF-01), uso de Habilidades, GitFlow y división de equipo, tests de integración explícitos + mazo seed.

## Contexto
El equipo trabaja sobre `tpi-pokemon-2w1-04` (Spring Boot + Angular). La Fase 0 (estabilización técnica backend) ya fue ejecutada por Codex en la v1. Esta v2 sirve para que Codex (o quien la ejecute) re-trabaje desde la Fase 1 con cobertura completa del rubric oficial (RF-01 a RF-07 + RNF-01 a RNF-06).

---

## 1. Principio rector

```text
PostgreSQL → Entities/Repositories → Models/DTOs → Engine → Services → Controllers/WebSockets → Frontend
```

El backend es **única fuente de verdad**. El frontend nunca decide, solo renderiza y envía comandos. Toda regla del juego se ejecuta en el `GameEngine`, aislado de Spring/JPA/WebSocket (inversión de dependencias).

---

## 2. Mapeo de patrones de diseño (RNF-04)

| Patrón | Componente | Ubicación esperada |
| --- | --- | --- |
| **State** | Fase de turno (`DRAW`, `MAIN`, `ATTACK`, `BETWEEN_TURNS`) y estado de partida (`WAITING`, `SETUP`, `ACTIVE`, `FINISHED`) | `engine.turn.TurnPhaseState`, `engine.game.GameStatusState` |
| **Strategy** | Efecto de cada ataque y de cada carta de Entrenador (Objeto, Partidario, Estadio, Herramienta, AS TÁCTICO) | `engine.effects.AttackEffectStrategy`, `engine.effects.TrainerEffectStrategy` |
| **Chain of Responsibility** | Pipeline de 7 pasos del ataque (RF-01c): energía → confusión → selecciones → pre-ataque → modificadores → daño → post-daño | `engine.attack.AttackPipeline` con handlers ordenados |
| **Observer** | Notificación de `GameEvent` a clientes vía WebSocket | `engine.events.GameEventPublisher` → `ws.GameEventListener` |
| **Repository** | Acceso a cartas, mazos y partidas | `repositories.*Repository` |
| **Facade** | API simple del motor hacia servicios | `engine.GameEngine` ocultando `RuleValidator`, `DamageCalculator`, `StatusEffectManager`, `VictoryConditionChecker`, `TurnManager` |
| **Factory** (auxiliar) | Construcción de instancias de carta desde DTO externo | `engine.cards.CardFactory` |

El engine no conoce Spring ni WebSocket. Los publishers son interfaces; la implementación STOMP vive en la capa de transporte.

---

## 3. Agentes (sin cambios respecto a v1)

Guardian, Angular Expert, Backend Architecture, Database & PostgreSQL, Pokémon TCG Cache, Domain Model, Game Engine, Backend Services, API & Controller, WebSocket Realtime, Testing & Quality, UX/Game Flow. Roles ya definidos en v1.

---

## 4. División de equipo (6-7 personas, GitFlow)

### 4.1 Roles sugeridos

| Rol | Responsable de | Ramas que abre |
| --- | --- | --- |
| Tech Lead / Guardian | Arquitectura, code review, merge a `develop` | `release/*`, `hotfix/*` |
| Backend Engine | `GameEngine`, RuleValidator, DamageCalculator, StatusEffectManager, VictoryConditionChecker, TurnManager | `feature/engine-*` |
| Backend Services + API | Services, controllers REST, DTOs, Swagger | `feature/api-*` |
| Backend Persistencia + WS | Migraciones, repositorios, cache XY1, WebSockets | `feature/db-*`, `feature/ws-*` |
| Frontend Catálogo + Deck Builder | Servicios HTTP, catálogo, deck builder | `feature/fe-decks-*` |
| Frontend Lobby + Tablero | Lobby, tablero, drag & drop, WS client | `feature/fe-board-*` |
| QA / Testing | Tests de integración, E2E, JaCoCo, seed | `feature/test-*` |

### 4.2 GitFlow

```text
main         → solo releases estables (tags vX.Y.Z)
develop      → integración continua
feature/*    → cada tarea, branch desde develop, PR a develop
release/*    → freeze antes de entrega
hotfix/*     → desde main si rompe entrega
```

**Reglas**: PR requiere 1 review + CI verde (compilación + tests). Commits con conventional commits (`feat:`, `fix:`, `test:`, `docs:`, `refactor:`).

---

## 5. Roadmap por fases

### Fase 0 — Estabilización técnica backend ✅ (ejecutada en worktree, pendiente de integración)

Cubierta en v1: CORS, cliente externo, excepciones de dominio, `mvn test` verde. **Acción**: revisar que efectivamente se hayan aplicado los fixes en `.worktrees/backend-phase-0` antes de mergear a `main`/`develop` (especialmente el package de `CorsConfig`, el response de `getCardById`, el 404 real de la API externa y los archivos `.code_quality` requeridos por Maven).

### Fase 1 — PostgreSQL, migraciones y baseline

**Tareas**
- PostgreSQL local (perfiles `local` y `test`).
- Migraciones versionadas con Flyway (`V1__initial_schema.sql`, `V2__seed_dictionaries.sql`).
- Modelado mínimo: `player`, `card_cache`, `deck`, `deck_card`, `game`, `game_player`, `game_action_log`.
- Índices en `card_cache(set_code)`, `deck(player_id)`, `game(status)`, `game_action_log(game_id, sequence)`.
- Constraints: cantidad por carta en `deck_card`, FK con `ON DELETE` claro.
- Seed: set `xy1` completo + set `bw10` completo + 2 jugadores demo.
- Tests de repositorios principales.

**Checkpoint C1**: conexión OK, migraciones OK, cartas soportadas de `xy1` y `bw10` en `card_cache`, repos probados.

### Fase 2 — Cartas, cache XY1/BW10 y Deck Builder backend

**Tareas**
- Restringir búsqueda externa a todas las cartas de `set.id:xy1` y `set.id:bw10`.
- Sincronización inicial: poblar `card_cache` con `xy1` y `bw10` (idempotente).
- API key configurable + timeouts del cliente externo.
- Validaciones de mazo:
  - exactamente 60 cartas;
  - máx 4 copias por `name`, excepto Energía Básica (sin límite);
  - **máximo 1 AS TÁCTICO opcional** en todo el mazo (validar por subtipo `ACE SPEC`, no por nombre). Esta regla limita las cartas ACE SPEC, no el alcance del set `bw10`;
  - al menos 1 Pokémon Básico;
  - máx 4 Energías Especiales en total.
- CRUD de mazos por jugador.
- Errores accionables (RNF-06): "A deck must have exactly 60 cards", "Only 1 ACE SPEC card is allowed per deck", etc.
- Tests de validación de mazo (todas las reglas + edge cases).

**Checkpoint C2**: deck builder backend probado; la API externa solo se consume desde backend mediante cliente/sincronización/cache, nunca desde frontend.

### Fase 3 — Modelo de dominio completo (incluye tipos de cartas RF-02)

**Tareas — modelos puros sin dependencias de infra**
- Jerarquía de cartas:
  - `Card` (abstract) → `PokemonCard`, `TrainerCard`, `EnergyCard`.
  - `PokemonCard` con flag `isEX` (sufijo `-EX` en el nombre o subtipo) y `stage` (BASIC, STAGE_1, STAGE_2, MEGA si existe en el set soportado).
  - `TrainerCard` con `trainerType` (ITEM, ITEM_ACE_SPEC, SUPPORTER, STADIUM, POKEMON_TOOL).
  - `EnergyCard` con `energyType` (BASIC, SPECIAL).
- Estado de juego:
  - `GameState { gameId, status, turn, currentPlayer, players[2], stadium, log, rngSeed }`.
  - `PlayerState { hand, deck (orden), discard, prizes, active, bench[max5], usedSupporterThisTurn, attachedEnergyThisTurn, retreatUsedThisTurn, isFirstPlayer, hasPlayedFirstTurn }`.
  - `PokemonInPlay { card, attachedEnergies[], attachedTool, damageCounters, statusConditions, turnsInPlay }`.
- Condiciones especiales: `StatusEffectSet` con flags independientes para `BURNED`, `POISONED` (coexistentes) y un único slot para el grupo mutuamente excluyente {`ASLEEP`, `CONFUSED`, `PARALYZED`}.
- Acciones: `PlayerAction` sellado (sealed) con subtipos `DrawAction`, `PlayBasicAction`, `EvolveAction`, `AttachEnergyAction`, `RetreatAction`, `PlayTrainerAction`, `UseAbilityAction`, `AttackAction`, `EndTurnAction`.
- Eventos: `GameEvent` (CardPlayed, EnergyAttached, Evolved, Attacked, DamageDealt, Knockout, PrizeTaken, StatusApplied, TurnEnded, GameFinished, MulliganDeclared, OpponentDrewExtraCard, SuddenDeathStarted).

**Checkpoint C3**: modelos revisados, sin lógica todavía. Tipos de cartas RF-02 cubiertos.

### Fase 4 — Game Engine completo (corazón del proyecto)

**4.1 Setup**
- Barajar mazo (RNG sembrado por `gameId` para reproducibilidad y tests).
- Robar 7.
- **Mulligan**: detectar mano sin Básico → mostrar mano al rival, mezclar, robar 7. Por cada mulligan, el oponente roba 1 carta adicional (acumulable). Emitir `MulliganDeclared` + `OpponentDrewExtraCard`.
- Colocación: Activo + hasta 5 Banca (boca abajo).
- 6 cartas de Premio.
- Coin flip inicial → marca `isFirstPlayer`.

**4.2 Estructura de turno (patrón State)**
- `DRAW` → robar 1 (saltar en primer turno del que empieza). **Si mazo vacío al robar → derrota inmediata**.
- `MAIN` → acciones libres.
- `ATTACK` → opcional; al ejecutarse, transición automática a `BETWEEN_TURNS`.
- `BETWEEN_TURNS` → procesamiento de condiciones especiales (ver 4.5), chequeo de KO, luego pasa al rival.

**4.3 Acciones en MAIN**
- Bajar Básico a Banca (si hay espacio).
- Evolucionar: prohibido en turno de entrada del Pokémon, prohibido en primer turno del jugador.
- Unir Energía: **1 por turno** (flag `attachedEnergyThisTurn`).
- Jugar Entrenador:
  - Objeto: ilimitado.
  - **AS TÁCTICO**: cuenta como Objeto pero el `DeckBuilder` ya validó que haya solo 1.
  - Partidario: **1 por turno** (flag).
  - Estadio: **1 por turno**, reemplaza al anterior.
  - Herramienta: se une a un Pokémon, máx 1 por Pokémon.
- Retirar Activo: **1 vez por turno**, pagando coste (descartar energías). No permitido si está Dormido o Paralizado.
- **Usar Habilidad (Ability)**: nuevo handler. Cada habilidad implementa `AbilityStrategy.canUse(state) + apply(state)`. Se publica `AbilityUsed` evento.

**4.4 Sistema de ataque (Chain of Responsibility, 7 pasos)**

Pipeline ordenado:

1. `EnergyRequirementHandler` → validar coste de energía.
2. `ConfusionCheckHandler` → si Confundido, lanzar moneda. Cruz → 3 contadores de daño al atacante, turno termina, **no continúa el pipeline**.
3. `TargetSelectionHandler` → validar selecciones requeridas.
4. `AttackPrerequisiteHandler` → coin flips u otros requisitos del texto.
5. `AttackModifierHandler` → efectos del rival que cancelan o modifican.
6. `DamageCalculationHandler`:
   - daño base;
   - + modificadores sobre atacante;
   - × 2 si el defensor tiene debilidad al tipo;
   - − 20 si tiene resistencia (mín 0);
   - + modificadores sobre defensor;
   - colocar 1 contador por cada 10 puntos (división entera).
7. `PostDamageEffectHandler` → estados especiales, descartes, daño a Banca, curaciones.

Tras el pipeline: chequeo de KO + cierre de turno.

**4.5 Knockouts y premios**
- KO si `damageCounters * 10 >= hp`.
- Descartar Pokémon + todo lo unido.
- Oponente toma **1 carta de Premio** (o **2 si era Pokémon-EX o Megaevolución**).
- Dueño reemplaza Activo con uno de Banca. Sin Banca → **derrota por knockout total**.

**4.6 Condiciones especiales (RF-01e)**

- **Sleep, Confused, Paralyzed**: mutuamente excluyentes. La nueva reemplaza la anterior.
- **Burned, Poisoned**: independientes, coexisten con cualquiera.
- **Procesamiento entre turnos (orden fijo)**:
  1. Poisoned → 1 contador automático.
  2. Burned → moneda; cruz → 2 contadores.
  3. Asleep → moneda; cara → despierta; cruz → sigue.
  4. Paralyzed → se cura al final del turno en que fue paralizado.
  5. Verificar habilidades pasivas.
  6. Chequear KO.
- **Limpieza**: al **retirar** o **evolucionar**, todas las condiciones se eliminan.

**4.7 Condiciones de victoria/derrota (RF-01f)**
- Victoria: tomar la **última carta de Premio**.
- Victoria: rival sin Pokémon en campo tras KO.
- Derrota: mazo vacío al intentar robar en `DRAW`.
- **Muerte Súbita**: si dos condiciones de victoria se cumplen en el mismo paso → nueva partida con **1 premio cada uno**, mismo mazo barajado. Emitir `SuddenDeathStarted`. Repetir hasta ganador.

**4.8 Tests obligatorios del engine**
Cobertura ≥ 90% en `RuleValidator`, `DamageCalculator`, `StatusEffectManager`. Tests específicos:
- mulligan único y múltiple (oponente roba N cartas extra);
- daño con debilidad × 2;
- daño con resistencia − 20 mín 0;
- Confusión fallida (3 contadores + termina turno);
- Sleep mantenido con cruz, despertado con cara;
- Burned + Poisoned + Paralyzed simultáneos, orden de procesamiento;
- limpieza de condiciones al retirar y al evolucionar;
- KO de Pokémon-EX otorga 2 premios;
- Muerte Súbita disparada por empate simultáneo;
- derrota por mazo vacío en DRAW;
- evolución bloqueada en turno de entrada y en primer turno del jugador.

**Checkpoint C4**: engine completo y testeado **antes** de servicios y controllers.

### Fase 5 — Servicios, REST, WebSockets y seguridad de DTOs

**5.1 Servicios de aplicación**
- `GameSessionService`: crear, unirse, listar, obtener, reconectar.
- `GameCommandService`: aplicar `PlayerAction` (delega al `GameEngine`, persiste estado y log).
- `MatchmakingService`: emparejar dos jugadores en `WAITING`.

**5.2 Persistencia tras cada acción (RF-05)**
- Snapshot del `GameState` serializado (JSONB en PostgreSQL).
- `game_action_log` inmutable: `{game_id, sequence, turn, player_id, action_type, payload, result, timestamp}`.

**5.3 REST**
- `POST /games` crear.
- `POST /games/{id}/join`.
- `GET /games/{id}` estado **filtrado para el jugador que consulta**.
- `GET /games/{id}/log`.
- `POST /games/{id}/actions` aplicar acción.
- Endpoints existentes: `/cards`, `/decks`, `/dictionaries`.
- La API externa `pokemontcg.io` solo se consume desde backend (cliente/sincronización/cache). El frontend nunca llama a la API externa directamente.

**5.4 WebSockets (RF-06)**
- STOMP sobre WebSocket con Spring.
- Topics:
  - `/topic/game/{id}/state` → estado filtrado por jugador (cada cliente recibe su vista).
  - `/topic/game/{id}/events` → eventos públicos (knockout, prize taken, fin de turno).
  - `/user/queue/errors` → errores privados (acción rechazada).
- Reconexión: cliente envía `gameId` + `playerId` + última `sequence` recibida → backend hace replay.

**5.5 Seguridad de DTOs (RNF-05) — NUEVO**

Tres vistas del `GameState`:

| Campo | Vista propia | Vista del rival | Vista pública (espectador) |
| --- | --- | --- | --- |
| `hand` | cartas completas | **solo cantidad** | solo cantidad |
| `deck` | solo cantidad (orden oculto) | solo cantidad | solo cantidad |
| `prizes` | solo cantidad (contenido oculto hasta tomarse) | solo cantidad | solo cantidad |
| `discard` | completo | completo | completo |
| `active`, `bench`, `stadium`, `damage`, `status`, `attachedEnergies` | completos | completos | completos |
| `turnFlags` | propios completos | turno del rival visible | público |

Implementación: `GameStateMapper.toPlayerView(state, viewerId)`. **Nunca** se serializa el `hand` ni `deck` ni `prizes` del rival.

Tests obligatorios: verificar con assertions de serialización que la vista del rival nunca incluye cartas de `hand`, orden/contenido de `deck` ni contenido de `prizes`; solo cantidades.

**5.6 Manejo de errores HTTP**
- 400 → acción inválida del cliente.
- 404 → recurso inexistente.
- 409 → conflicto de estado (turno no es tuyo, fase incorrecta).
- 422 → reglas de dominio violadas.
- 500 → bug.

**Checkpoint C5**: API estable, eventos WS funcionando, vistas filtradas verificadas con tests.

### Fase 6 — Frontend catálogo y Deck Builder

**Tareas**
- `provideHttpClient()` configurado.
- Servicios: `CardApiService`, `DeckApiService`, `DictionaryApiService`.
- Modelos TypeScript estrictamente tipados (`no any`).
- Catálogo XY1 + BW10 con filtros (tipo, subtipo, energía, set).
- Detalle de carta.
- Deck Builder: contador 0/60, límites visuales, validaciones live con feedback (mensaje accionable), guardar/editar/eliminar mazos. El usuario puede agregar 0 o 1 carta AS TÁCTICO de BW10.
- Componentes standalone, signals, `OnPush`, sin `ngClass`/`ngStyle`.
- Tests de servicios y componentes principales.

**Checkpoint C6**: deck builder funciona contra backend real con las cartas de XY1 y BW10, respetando el máximo de 1 ACE SPEC por mazo.

### Fase 7 — Frontend lobby, tablero y WebSocket

**Tareas**
- Lobby: crear, listar, unirse.
- WS client con reconexión + replay desde última `sequence`.
- Tablero (zonas TPI RF-07):
  - zona oponente: activo, banca, mano (solo cantidad), mazo (cantidad), premios (cantidad), descarte.
  - zona propia: ídem con contenido visible.
  - zona compartida: estadio.
  - mano propia.
- Drag & drop:
  - mano → Banca (Pokémon Básico).
  - mano → Pokémon propio (Energía, Herramienta).
  - mano → tablero (Entrenador con selección de target).
- Visualización en tiempo real: HP/HP máx, contadores de daño, energías unidas, herramienta, condiciones especiales (rotación 90°/180°/270° para Asleep/Confused/Paralyzed; marcador para Burned/Poisoned).
- **Habilidades visibles y usables** desde el tablero (botón en el Pokémon).
- Panel de acciones con botones habilitados/deshabilitados según fase y flags.
- **Highlights de targets válidos** al iniciar una acción (cartas evolucionables, Pokémon que pueden recibir energía).
- Log de acciones lateral con scroll.
- Notificaciones (toast) para inicio de turno, ataques, KO, premios, condiciones, fin de partida.
- Funciona en escritorio y tablet (mínimo 1024 px ancho).

**Checkpoint C7**: flujo end-to-end jugable.

### Fase 8 — Rendimiento, mazo seed, tests integración y E2E

**8.1 Rendimiento (RNF-01) — NUEVO**
- Benchmark de acciones: p95 < 200 ms (medir con `@Timed` en services o JMH simple).
- Búsqueda en cache local < 500 ms.
- Optimización si falla: índices, lazy load de relaciones JPA, evitar N+1 (verificar con `hibernate.generate_statistics`).

**8.2 Mazo temático seed (+10 opcionales) — NUEVO**
- Definir un mazo válido (60 cartas, ≥ 1 Básico, ≤ 4 copias por nombre, 0 o 1 AS TÁCTICO, ≤ 4 Energías Especiales) usando cartas de `xy1` y `bw10`.
- Incluir en `V3__seed_demo_decks.sql`.
- Documentar la estrategia del mazo en `docs/Visuals/mazo_tematico.md`.

**8.3 Tests de integración explícitos (RNF-03)**

Cinco escenarios obligatorios end-to-end con `@SpringBootTest` y BD real (Testcontainers PostgreSQL):

1. **Partida completa**: crear → join → setup → 5 turnos → victoria por premios.
2. **Mulligan múltiple**: forzar mazo sin Básicos en mano → 2 mulligans → oponente roba 2 cartas extra.
3. **Evolución**: bajar Básico → siguiente turno evolucionar → daño aplicado correctamente.
4. **Knockout y premio**: forzar daño > HP → premio tomado → reemplazo de Activo desde Banca.
5. **Victoria por mazo vacío**: agotar mazo del rival → su siguiente DRAW pierde.

**8.4 E2E frontend (RNF-03)**
- Herramienta: **Playwright** (preferido, mejor soporte multi-browser que Cypress en 2026).
- Flujo: login mock → crear mazo → guardar → unirse a partida → ejecutar 1 turno completo (incluye drag & drop).

**8.5 Cobertura**
- `mvn jacoco:report` → ≥ 80% global, ≥ 90% en `RuleValidator`, `DamageCalculator`, `StatusEffectManager`.
- Documentar resultado en `docs/coverage_report.md`.

**8.6 Documentación final**
- README con instalación, ejecución local, stack, diagrama de arquitectura (PlantUML o Mermaid).
- Swagger actualizado.
- Manual de despliegue.
- Decisiones de diseño justificadas (`docs/decisions/*.md`, formato ADR).
- Script SQL completo con migraciones + seed.

**Checkpoint C8**: entrega completa, rubric 100/100 obligatorios + opcionales.

---

## 6. Checkpoints globales

- **C0** ✅ baseline técnico.
- **C1** PostgreSQL + 146 cartas + repos probados.
- **C2** Deck Builder backend validado.
- **C3** Modelos completos (incluye RF-02 tipos).
- **C4** Engine completo con cobertura crítica ≥ 90%.
- **C5** REST + WS + DTOs filtrados por jugador.
- **C6** Frontend deck builder funcional.
- **C7** Tablero jugable con WS.
- **C8** Rendimiento medido + 5 tests de integración + E2E + JaCoCo ≥ 80% + docs + seed.

---

## 7. Mapeo de cobertura del rubric

| Categoría rubric | Pts | Cubierto en fase |
| --- | --- | --- |
| Reglas del juego RF-01 a RF-07 | 10 | F3-F7 |
| Partida completa jugable | 10 | F4-F7 |
| Validaciones backend | 10 | F4-F5 |
| Condiciones especiales correctas | 5 | F4.6 |
| Cálculo de daño correcto | 5 | F4.4 paso 6 |
| Separación Controller/Service/Repo/Engine | 6 | F5 |
| Engine bien estructurado | 6 | F4 |
| Patrones de diseño | 5 | **§2** |
| Código limpio | 4 | transversal |
| Manejo de errores | 4 | F5.6 |
| Modelo de datos + relaciones | 5 | F1 |
| Queries eficientes (N+1, índices) | 3 | F1 + F8.1 |
| Constraints en BD | 2 | F1 |
| UI funcional (drag & drop, panel, feedback) | 6 | F7 |
| Integración WS | 5 | F5+F7 |
| Diseño visual | 2 | F7 |
| Desktop + tablet | 2 | F7 |
| Tests unitarios cobertura | 5 | F4+F8.5 |
| Tests integración (5 casos) | 3 | **F8.3** |
| E2E | 2 | **F8.4** |
| Mazo temático seed | +10 | **F8.2** |
| Animaciones FE | +2 | F7 opcional |
| Ranking/historial | +1 | opcional |
| Chat | +2 | opcional |

Total obligatorio: 100. Bonus alcanzables sin esfuerzo extra: mazo seed (+10) + chat simple sobre WS (+2) = **+12 fáciles**.

---

## 8. Próxima acción ejecutable

Empezar **Fase 1** (PostgreSQL, migraciones, seed XY1). Codex debería:

1. Configurar PostgreSQL para perfil `local` en `application.properties` (o migrar explícitamente a `application.yml` si se decide estandarizar YAML). H2 puede quedar solo para tests rápidos si no contradice los tests de integración con Testcontainers.
2. Agregar Flyway al `pom.xml`.
3. Crear `V1__initial_schema.sql` con las tablas del §F1.
4. Script de ingesta de las 146 cartas xy1 → poblar `card_cache`.
5. Tests de repositorios con Testcontainers.

Una vez aprobado C1, avanzar a Fase 2.
