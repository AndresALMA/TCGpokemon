# Arquitectura y Patrones de Diseño (RNF-04)

> Documento de arquitectura vigente. Resume **qué patrones de diseño usa el proyecto, dónde y por qué**.
> Referencias: `docs/PLAN_MAESTRO_PROYECTO_v2.md` §2 (mapeo canónico) y §4 (engine), `docs/superpowers/plans/2026-05-29-effects-engine-architecture.md` (efectos).
> Decisión sobre el patrón State: `docs/decisions/ADR-002-state-pattern-turnphase.md`.

---

## Principio rector: el engine es puro

La columna vertebral de la arquitectura es **mantener el `GameEngine` aislado**: no importa Spring, JPA ni WebSocket. Toda la lógica de reglas vive en `engine.*` y se comunica con el mundo exterior solo a través de interfaces (eventos) y de una fachada. Varios de los patrones de abajo existen precisamente para sostener ese aislamiento.

```
┌─────────────────────────────────────────────────────────────┐
│  Capa Spring (controllers · services · ws · repositories)    │
│   - GameController / GameCommandServiceImpl                   │
│   - WebSocketGameEventPublisher · GameStateBroadcaster        │
└───────────────┬─────────────────────────────▲───────────────┘
                │ applyAction(...)             │ publish(GameEvent)
                ▼                              │  (Observer)
┌─────────────────────────────────────────────┴───────────────┐
│  GameEngine  (Facade — única puerta de entrada)              │
│   ├─ GameSetup        (mulligan, premios, setup inicial)     │
│   ├─ TurnManager      (estructura de turno → patrón State)   │
│   └─ ActionDispatcher (rutea acciones del jugador)           │
│        ├─ RuleValidator        (validación de movimientos)   │
│        ├─ AttackPipeline       (Chain of Responsibility)     │
│        ├─ EffectRegistry       (Strategy por carta)          │
│        ├─ DamageCalculator     (RF-01c)                      │
│        ├─ StatusEffectManager  (condiciones especiales)      │
│        └─ VictoryConditionChecker                            │
└──────────────────────────────────────────────────────────────┘
   Cero imports de Spring / JPA / WebSocket dentro de engine.*
```

---

## Mapeo de patrones (estado real)

| Patrón | Componente | Ubicación | Estado |
|---|---|---|---|
| Chain of Responsibility | Pipeline de ataque (7 pasos, RF-01c) | `engine.attack.AttackPipeline` + `attack.handlers.*` | ✅ |
| Strategy | Efecto de cada ataque, entrenador, habilidad y pasiva | `engine.effects.*` + `EffectRegistry` | ✅ |
| Observer | Notificación de `GameEvent` → WebSocket | `engine.events.GameEventPublisher` → `websocket.WebSocketGameEventPublisher` | ✅ |
| Repository | Acceso a cartas, mazos, partidas | `repositories.*Repository` | ✅ |
| Facade | API simple del motor hacia los servicios | `engine.GameEngine` | ✅ |
| State | Fase de turno (`DRAW`/`MAIN`/`ATTACK`/`BETWEEN_TURNS`) | `engine.turn.TurnPhaseState` + fases concretas | ✅ |

---

## 1. Chain of Responsibility — resolución de ataques

**Dónde:** `engine/attack/AttackPipeline.java`, interfaz `AttackHandler` (`boolean handle(AttackContext)`), y 7 handlers en orden fijo:

```
EnergyRequirement → ConfusionCheck → TargetSelection → AttackPrerequisite
→ AttackModifier → DamageCalculation → PostDamageEffect
```

**Por qué:** RF-01c define la resolución de un ataque como un pipeline secuencial de pasos. CoR aísla cada paso en su propia clase (testeable por separado) y permite **cortar la cadena**: si un handler devuelve `false`, la ejecución se interrumpe y el contexto se marca (p. ej. cuando el ataque falla por confusión). La alternativa —un método monolítico con condicionales anidados— sería intesteable y frágil ante cambios de reglas.

---

## 2. Strategy — efectos de cartas

**Dónde:** `engine/effects/` con las interfaces `AttackEffect`, `TrainerEffectStrategy`, `AbilityStrategy`, `PassiveEffect`; y `engine/effects/registry/EffectRegistry.java`, que mapea `cardId → efecto` en `Map`s separados (`forAttack`, `forTrainer`, `forAbility`, `forPassive`).

**Por qué:** cada carta tiene un comportamiento que varía de forma independiente (efectos G4–G8 entregados). Strategy encapsula "qué hace esta carta" detrás de una interfaz común, y el `EffectRegistry` resuelve la estrategia por `cardId` en runtime. Evita el anti-patrón del `switch(cardName)` de cientos de ramas: agregar una carta nueva consiste en **registrar** su efecto, sin tocar el resto del engine.

---

## 3. Observer — eventos del juego → WebSocket

**Dónde:** interfaz `engine/events/GameEventPublisher` (`void publish(GameEvent)`), ~15 tipos de evento de dominio (`AttackedEvent`, `DamageDealtEvent`, `KnockoutEvent`, `PrizeTakenEvent`, `TurnEndedEvent`, `GameFinishedEvent`, …). El observer concreto vive en la capa Spring: `websocket/WebSocketGameEventPublisher` + `websocket/GameStateBroadcaster`.

**Por qué:** es el patrón que **sostiene el aislamiento del engine**. El motor emite eventos de dominio sin saber quién los escucha; la capa Spring los observa y los retransmite por STOMP/WebSocket a los clientes. Desacopla la lógica de juego del transporte — fundamental para la sincronización en tiempo real (C7) y para poder testear el engine sin levantar WebSocket.

---

## 4. Repository — persistencia

**Dónde:** 7 repos Spring Data JPA en `repositories/*Repository.java` (cartas, mazos, partidas, jugadores, logs de acción…).

**Por qué:** abstrae el acceso a datos detrás de interfaces y sostiene la regla del proyecto **"PostgreSQL es la única fuente de verdad"**. Patrón estándar de Spring Data; sin lógica de negocio en la capa de persistencia.

---

## 5. Facade — `GameEngine`

**Dónde:** `engine/GameEngine.java` expone solo dos métodos públicos de operación:

```java
GameState createGame(String gameId, String p1Id, String p2Id, ...);
GameState applyAction(GameState state, PlayerAction action, GameEventPublisher pub);
```

Detrás oculta a `GameSetup`, `TurnManager`, `ActionDispatcher`, el `AttackPipeline`, el `EffectRegistry`, `RuleValidator`, `DamageCalculator`, `StatusEffectManager` y `VictoryConditionChecker`.

**Por qué:** la capa de servicios Spring necesita **una única puerta de entrada** al motor, sin conocer su complejidad interna. El service llama `applyAction` y recibe el nuevo `GameState`; toda la orquestación queda encapsulada. Es la costura entre el engine puro y el mundo Spring.

---

## 6. State — fases del turno

**Dónde:** `engine/turn/TurnPhaseState.java` y las implementaciones `DrawPhase`, `MainPhase`, `AttackPhase` y `BetweenTurnsPhase`. `engine/enums/TurnPhase.java` se conserva como enum serializable y expone `toState()` como factory.

**Estado actual:** implementado en C8-A y cubierto por `TurnPhaseStateTest`. Las fases encapsulan qué acciones permite cada momento del turno y la transición `next()`, evitando duplicar la regla de fases en varios puntos del engine.

**Por qué:** el comportamiento depende genuinamente de la fase (lo que podés hacer cambia entre DRAW/MAIN/ATTACK), así que State reemplaza condicionales dispersos por objetos que conocen sus propias reglas.

### Nota: por qué `GameStatus` queda como enum

El Plan Maestro §2 sugería aplicar State también a `GameStatus` (`engine.game.GameStatusState`). **Decisión de diseño:** `GameStatus` (`WAITING`/`SETUP`/`ACTIVE`/`FINISHED`) se conserva como enum, porque es un **status de ciclo de vida persistido en `GameEntity`** (columna en BD, usado por repos y matchmaking), no un objeto con comportamiento por estado. Forzar State ahí agregaría complejidad invasiva (entidad + repos + services) sin beneficio de diseño. La distinción es deliberada: **State para lo que tiene comportamiento por estado; enum para lo que es una etiqueta persistida.** Esta decisión está formalizada en `docs/decisions/ADR-002-state-pattern-turnphase.md`.

---

## Resumen para la defensa

El hilo conductor de toda la arquitectura es **mantener el engine puro**. Chain of Responsibility, Strategy y Observer existen en buena parte para que el `GameEngine` resuelva reglas complejas sin acoplarse a Spring/JPA/WebSocket; el Facade es la única costura entre ese engine puro y la capa Spring; Repository aísla la persistencia; y State modela el comportamiento que depende de la fase del turno.
