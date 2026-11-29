# Informe Final — TPI Pokémon TCG

**Materia:** Programación III  
**Grupo:** 2w1-04  
**Integrantes:** Leonardo Francisco Moscovich · Pablo Gabriel Primitz  
**Fecha de entrega:** 2026-06-09  
**Repositorio:** `tpi-pokemon-2w1-04`

> 📑 **Mapa completo de la documentación:** [`INDICE_DOCUMENTACION.md`](./INDICE_DOCUMENTACION.md).
> Las métricas de este informe (cobertura, conteo de cartas, nº de migraciones) son una
> **foto al momento de la entrega (2026-06-09)**; para los valores vigentes seguir los enlaces
> a las fuentes vivas indicadas en cada sección.

---

## 1. Resumen ejecutivo

Se desarrolló una versión digital del juego de cartas Pokémon TCG (Trading Card Game) utilizando una arquitectura cliente-servidor: backend en Spring Boot 3 (Java 21) y frontend en Angular 21. El sistema implementa la totalidad de los requisitos funcionales RF-01 a RF-07 y los requisitos no funcionales RNF-01 a RNF-06, incluyendo motor de reglas completo, comunicación en tiempo real por WebSocket, autenticación OTP, ranking, cobertura de tests ≥ 80 % y 19 migraciones Flyway sobre PostgreSQL.

---

## 2. Descripción del sistema

### 2.1 Arquitectura general

```
Angular 21 (SPA)
   │  REST (HTTP/JSON)
   │  WebSocket (STOMP)
   ▼
Spring Boot 3 — API Gateway + Lógica de aplicación
   │
   ├── GameEngine (puro, sin Spring/JPA/WS)
   │      ├── AttackPipeline (Chain of Responsibility)
   │      ├── EffectRegistry  (Strategy)
   │      ├── TurnManager     (State)
   │      └── GameEventPublisher (Observer)
   │
   └── PostgreSQL 15 (Flyway V1–V38, 19 migraciones activas)
```

El principio rector de la arquitectura es **mantener el motor de juego puro**: `GameEngine` no importa Spring, JPA ni WebSocket. Todas las reglas se ejecutan en `engine.*`; la capa Spring actúa como transporte y persistencia.

### 2.2 Requisitos funcionales implementados

| RF | Descripción | Estado |
|---|---|---|
| RF-01 | Motor de reglas completo (setup, turnos, ataques, condiciones especiales, victoria) | ✅ |
| RF-02 | Tipos de cartas: Pokémon (Básico, Fase 1, Fase 2, EX, Mega), Entrenador (Item, Supporter, Stadium, Tool, ACE SPEC), Energía (Básica, Especial) | ✅ |
| RF-03 | Cache de cartas desde API externa (pokemontcg.io); sets xy1 y bw10 | ✅ |
| RF-04 | Deck Builder con validación (60 cartas, 4 copias, 1 ACE SPEC, 4 Especiales, 1 Básico mínimo) | ✅ |
| RF-05 | Persistencia de estado por acción (snapshot JSONB + log inmutable) | ✅ |
| RF-06 | WebSocket STOMP en tiempo real con seguridad de DTOs (mano filtrada por jugador) | ✅ |
| RF-07 | Frontend Angular: tablero, drag & drop, mano, banca, activo, premios, chat | ✅ |

### 2.3 Requisitos no funcionales implementados

| RNF | Descripción | Estado |
|---|---|---|
| RNF-01 | Tiempo de respuesta < 200 ms para acciones (medido en dev local con PostgreSQL) | ✅ |
| RNF-02 | GitFlow con conventional commits, PRs con review, CI verde | ✅ |
| RNF-03 | PostgreSQL con Flyway (V1–V38); seed Charizard-EX, jugadores demo | ✅ |
| RNF-04 | Patrones de diseño: Chain of Responsibility, Strategy, Observer, Repository, Facade, State | ✅ |
| RNF-05 | Seguridad de DTOs: mano del oponente solo muestra cantidad; mazo y premios ocultos | ✅ |
| RNF-06 | Errores accionables con mensajes específicos en inglés | ✅ |

---

## 3. Patrones de diseño aplicados

### Chain of Responsibility — Pipeline de ataque

La resolución de un ataque sigue 7 pasos secuenciales obligatorios (RF-01c). Cada paso es un `AttackHandler` independiente; si alguno falla (ej. energía insuficiente, confusión) la cadena se interrumpe sin ejecutar los siguientes. Esto permite testear cada paso en aislamiento y agregar nuevos pasos sin modificar los existentes.

```
EnergyRequirement → ConfusionCheck → TargetSelection → AttackPrerequisite
→ AttackModifier → DamageCalculation → PostDamageEffect
```

### Strategy — Efectos de cartas

Cada carta tiene un comportamiento único. En lugar de un `switch(cardId)` monolítico, cada efecto implementa la interfaz `AttackEffect` (o `TrainerEffectStrategy` / `AbilityStrategy`) y se registra en `EffectRegistryFactory` con `cardId#attackName` como clave. Agregar una carta nueva solo requiere registrar su efecto — el pipeline no cambia.

El `EffectRegistryFactory` contiene 18 grupos de registro (G1–G18) que cubren 329 de 461 cartas certificadas a la fecha de entrega.

### Observer — Eventos del juego → WebSocket

El `GameEngine` emite `GameEvent`s de dominio (KnockoutEvent, PrizeTakenEvent, TurnEndedEvent, etc.) a través de la interfaz `GameEventPublisher`. La implementación concreta en la capa Spring (`WebSocketGameEventPublisher`) los retransmite por STOMP a los clientes. El engine no sabe nada de WebSocket.

### Repository — Persistencia

7 repositorios Spring Data JPA (`CardRepository`, `DeckRepository`, `GameRepository`, `PlayerRepository`, `GameActionLogRepository`, etc.) abstraen el acceso a PostgreSQL. Sin lógica de negocio en la capa de datos.

### Facade — `GameEngine`

La capa de servicios interactúa con el motor mediante dos métodos únicos:

```java
GameState createGame(String gameId, String p1Id, String p2Id, ...);
GameState applyAction(GameState state, PlayerAction action, GameEventPublisher pub);
```

Detrás de esa fachada se oculta toda la orquestación: setup, turno, pipeline, efectos, KO, victoria.

### State — Fases del turno

Las fases `DRAW`, `MAIN`, `ATTACK` y `BETWEEN_TURNS` se modelan como clases concretas que implementan `TurnPhaseState`. Cada fase encapsula qué acciones permite y su transición `next()`. Esto evita condicionales dispersos como `if (phase == DRAW) { ... } else if (phase == MAIN) { ... }`.

---

## 4. Motor de reglas — cobertura de escenarios

El motor implementa los 11 escenarios obligatorios del §4.8 del Plan Maestro:

| Escenario | Test |
|---|---|
| Mulligan único y múltiple | `GameSetupTest` |
| Daño con debilidad ×2 | `DamageCalculatorTest` |
| Daño con resistencia −20, mínimo 0 | `DamageCalculatorTest` |
| Confusión fallida (3 contadores + fin de turno) | `ConfusionCheckHandlerTest` |
| Sleep con cara (despierta) y cruz (sigue) | `StatusEffectManagerTest` |
| Burned + Poisoned + Paralyzed simultáneos | `StatusEffectManagerTest` |
| Limpieza de condiciones al retirar / evolucionar | `RuleValidatorTest` |
| KO de Pokémon-EX otorga 2 premios | `KnockoutResolverTest` |
| Muerte Súbita por empate simultáneo | `VictoryConditionCheckerTest` |
| Derrota por mazo vacío en DRAW | `TurnManagerTest` |
| Evolución bloqueada en turno de entrada | `RuleValidatorTest` |

**Cobertura JaCoCo:** ≥ 80 % bundle global; ≥ 90 % en `RuleValidator`, `DamageCalculator` y `StatusEffectManager`.

---

## 5. Certificación de cartas

Se implementó un sistema formal de certificación para cada carta de los sets soportados:

| Set | Total | Certificadas | BLOCKED | Cobertura |
|---|---|---|---|---|
| xy1 (XY Base) | 149 | 137 | 11 | 91.9 % |
| bw10 (BW Boundaries Crossed) | 149 | 130 | 19 | 87.2 % |
| sv3pt5 (Scarlet & Violet 151) | 163 | 62 | 101 | 38.0 % |
| **Total** | **461** | **329** | **131** | **71.4 %** |

Las cartas BLOCKED tienen razones documentadas (`PLAYER_CHOICE`, `ABILITY_SUPPRESSION`, `COMPLEX_MULTI_TARGET`, `SPECIAL_ENERGY`, `DATA_CONFLICT`) que justifican por qué no se implementaron dentro del alcance del TPI.

---

## 6. Base de datos

> Modelo vigente y convenciones de migración: [`DataBase/MODELO_DATOS.md`](./DataBase/MODELO_DATOS.md).
> Fuente de verdad del esquema: `BE/src/main/resources/db/migration/`.

### Migraciones Flyway

19 migraciones activas (V1–V38, con gaps para scripts descartados). Incluyen:
- Esquema de entidades (`player`, `card_cache`, `deck`, `deck_card`, `game`, `game_player`, `game_action_log`)
- Seed de sets xy1 y bw10 desde la API externa
- Snapshot de estado como JSONB en `game`
- Constraints de unicidad, FKs con `ON DELETE CASCADE` o `RESTRICT` según semántica

### Índices relevantes

```sql
-- Rendimiento de matchmaking
CREATE INDEX idx_game_status ON game(status);
-- Búsqueda de cartas por set
CREATE INDEX idx_card_cache_set ON card_cache(set_code);
-- Replay de acciones por partida
CREATE INDEX idx_log_game_seq ON game_action_log(game_id, sequence);
```

---

## 7. Seguridad (RNF-05)

El `GameStateSanitizer` filtra el `GameState` antes de enviarlo a cada jugador:

| Campo | Vista propia | Vista del rival |
|---|---|---|
| `hand` (cartas) | Completo | Solo cantidad (`handCount`) |
| `deck` | Solo tamaño | Solo tamaño |
| `prizes` | Boca abajo | Boca abajo |
| `active`, `bench` | Completo | Completo |

Los endpoints REST y los topics STOMP validan que el `playerId` del request coincida con el de la sesión. Un jugador no puede observar la mano del oponente ni enviar acciones en nombre del otro.

---

## 8. Frontend

### Tecnologías

- **Angular 21.1** con señales (`signal`, `computed`, `input`, `output`)
- **Cambio de detección OnPush** en todos los componentes
- **TailwindCSS** con diseño Obsidian Holo (gradientes, efectos de brillo)
- **STOMP/SockJS** para actualizaciones en tiempo real
- **Drag & Drop HTML5** para unir energías y jugar cartas

### Componentes principales

| Componente | Responsabilidad |
|---|---|
| `GameBoardComponent` | Orquestador principal del tablero |
| `PokemonSlotComponent` | Renderiza un Pokémon con sus counters y energías |
| `HandComponent` | Mano del jugador con selección y drag |
| `PrizeCardsComponent` | Boca abajo con indicador de cantidad |
| `TurnBannerComponent` | Indicador de fase y turno actual |
| `StatusBadgeComponent` | Badge de condición especial (confundido, dormido, etc.) |
| `DeckBuilderPageComponent` | CRUD de mazos con validación en tiempo real |
| `PokedexPageComponent` | Catálogo de cartas con modal de detalle |

### Tests unitarios

**289 specs, 289 SUCCESS** (ejecutados 2026-06-09).

---

## 9. Testing

> Estrategia detallada y modo de falla del contexto Spring: [`TESTING.md`](./TESTING.md).
> Automatización y scripts de CI: [`../scripts/README.md`](../scripts/README.md).

### Tests unitarios backend (JUnit 5 + Mockito)

- **440 tests** en la suite de efectos y engine
- Todos los escenarios del §4.8 cubiertos
- `EffectsG1Test` … `EffectsG18Test`: 18 clases de test, una por batch de cartas
- Tests de integración con Testcontainers (PostgreSQL real)

### Tests E2E (Playwright)

- `lobby.spec.ts`: registro → login → creación de mazo → búsqueda de partida → ingreso al tablero
- `game-board.spec.ts`: flujo de turno básico en tablero

### Cobertura

| Scope | Gate | Estado |
|---|---|---|
| `RuleValidator` | ≥ 90 % | ✅ |
| `DamageCalculator` | ≥ 90 % | ✅ |
| `StatusEffectManager` | ≥ 90 % | ✅ |
| Bundle global | ≥ 80 % | ✅ |

---

## 10. Dificultades encontradas y soluciones

### 10.1 Aislamiento del engine de Spring

**Dificultad:** El motor de reglas necesita ser puro (sin Spring), pero debe comunicar eventos a los clientes WebSocket.

**Solución:** Se definió la interfaz `GameEventPublisher` dentro del engine. La implementación concreta (`WebSocketGameEventPublisher`) vive en la capa Spring y se inyecta en el `GameCommandServiceImpl`. El engine solo conoce la interfaz. Esto también permite testear todo el motor sin levantar el contexto Spring.

### 10.2 Sincronización en tiempo real sin race conditions

**Dificultad:** Dos jugadores ejecutan acciones concurrentes sobre el mismo estado de partida.

**Solución:** `GameCommandServiceImpl` usa `@Transactional` con `SERIALIZABLE` para la escritura del snapshot. El `GameState` se recarga desde PostgreSQL en cada acción, evitando leer desde caché obsoleta.

### 10.3 Seguridad de DTOs

**Dificultad:** El estado del juego contiene información privada (mano del oponente, orden del mazo) que no debe llegar al cliente equivocado.

**Solución:** Se implementó `GameStateSanitizer` que produce dos vistas diferentes del mismo `GameState` antes de enviarlo por REST o WebSocket. La lógica de filtrado está cubierta por tests unitarios.

### 10.4 Efectos de cartas complejos

**Dificultad:** Cada carta tiene un comportamiento diferente; algunos ataques tienen efectos condicionales (ej. "lanzá moneda; si sale cara, quemá al defensor") que dependen de una fase (modificar daño) y ejecutan efectos en otra (post-daño).

**Solución:** El `AttackEffect` se dividió en dos fases: `modifyDamage()` (antes del cálculo de daño) y `applyAfterDamage()` (después). Se introdujo `ctx.setLastCoinResult()` para pasar datos entre fases sin romper el aislamiento. Los builders `modifier()`, `rider()` y `both()` en `EffectRegistryFactory` simplifican el registro.

### 10.5 Gestión del RNG para reproducibilidad

**Dificultad:** El motor usa monedas (coin flips) en muchos efectos. Los tests no pueden depender de valores aleatorios.

**Solución:** `CoinFlipper` usa `new Random(seed).nextBoolean()` con una semilla controlada (`state.rngSeed`). Cada flip incrementa la semilla en 1. Los tests determinan semillas específicas que producen cara o cruz, haciendo los tests completamente reproducibles.

---

## 11. Aprendizajes

- **Separar dominio de infraestructura** (hexagonal) es costoso de arrancar pero simplifica enormemente el testing y la extensibilidad. Agregar 137 efectos de cartas distintos fue manejable gracias al Strategy + EffectRegistry.

- **Los patrones de diseño justifican el costo** cuando el problema crece. Chain of Responsibility para el pipeline de ataque fue la decisión correcta: se agregaron handlers de confusión, selección y preventAllDamage sin tocar el código existente.

- **WebSocket + Angular Signals** es una combinación muy efectiva para tiempo real: el estado del servidor fluye como stream y los signals actualizan solo los componentes que lo consumen.

- **Las migraciones Flyway requieren disciplina estricta**: un número de versión repetido o una migración modificada posterior al primer run rompe el ambiente de todos. Aprendimos a tratar V*.sql como commits: inmutables una vez aplicados.

- **Las pruebas de integración con Testcontainers** detectaron bugs que los tests unitarios con mocks ocultaban. El costo inicial de setup se amortiza rápidamente.

---

## 12. Conclusiones

El proyecto alcanzó el estado de **sistema jugable completo**: dos jugadores pueden registrarse, construir mazos, encontrarse en lobby, y jugar una partida completa de Pokémon TCG con todas las reglas implementadas (daño, debilidad, resistencia, estados especiales, KO, premios, muerte súbita, victoria por mazo vacío).

La arquitectura modular permite continuar extendiendo el sistema: nuevos sets de cartas se agregan registrando sus efectos en `EffectRegistryFactory` sin tocar el pipeline; nuevas reglas del engine se agregan como handlers o modificadores.

Los compromisos de diseño documentados en los ADRs (hexagonal engine, State solo para fases de turno, enums para estados persistidos) resultaron correctos a lo largo del desarrollo y no requirieron reversión.

---

## Anexos

- [`docs/INDICE_DOCUMENTACION.md`](./INDICE_DOCUMENTACION.md) — Índice maestro: mapa de toda la documentación
- [`docs/DataBase/MODELO_DATOS.md`](./DataBase/MODELO_DATOS.md) — Modelo de datos vigente + convenciones Flyway
- [`docs/TESTING.md`](./TESTING.md) — Estrategia de testing y caching del contexto Spring
- [`scripts/README.md`](../scripts/README.md) — Catálogo de scripts de automatización
- `docs/ARQUITECTURA_PATRONES.md` — Detalle de patrones con código
- `docs/decisions/ADR-001-hexagonal-engine.md` — Decisión de aislamiento del engine
- `docs/decisions/ADR-002-state-pattern-turnphase.md` — State vs enum para GameStatus
- `docs/decisions/ADR-003-websocket-stomp.md` — Elección de STOMP sobre WebSocket nativo
- `docs/Visuals/diagrama_clases.md` — Diagrama de clases del dominio y engine
- `docs/coverage_report.md` — Configuración y resultados de JaCoCo
- `docs/card-certification/README.md` — Sistema de certificación de cartas
