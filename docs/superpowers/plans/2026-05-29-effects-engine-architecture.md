# Plan Arquitectónico — Motor de Efectos de Cartas (XY1 + BW10)

**Fecha:** 2026-05-29  
**Scope:** Deuda técnica de C4 (engine completo). No bloquea C6 (FE deck builder); sí bloquea C7 (tablero jugable).  
**Checkpoint owner:** C4 completion / deuda técnica antes de C7  

---

## Hallazgos base (de revisión del código real)

1. **Engine stateless entre requests.** `GameCommandServiceImpl.applyAction` deserializa `GameState` desde snapshot JSON en BD, aplica `PlayerAction` y re-serializa. Toda interacción es una máquina de estados sobre el snapshot.
2. **`AttackModifierHandler` y `AttackPrerequisiteHandler` son no-ops** (`return true`). Son los hooks naturales para daño variable y prerrequisitos.
3. **`CoinFlipper` es RNG sembrado y determinista** (`state.rngSeed`, se autoincrementa). Todo efecto con monedas **debe** pasar por `ctx.getCoinFlipper()`, nunca `Math.random`.
4. **Attack se identifica por `name+text` (no tiene `id` propio)**; `Card` sí tiene `id` estable (`"xy1-1"`).
5. **`PlayerAction` es sealed** con `permits`; agregar acciones = editar la cláusula.
6. **No existe registry** (todo se `new`-ea en `GameEngine`).
7. **Falta estado** para: `abilityUsedThisTurn`, `cantRetreat`, `cantAttackNextTurn`.

---

## 1. Categorización de efectos

### Ataques

| # | Categoría | Descripción | Dónde corre | ~Cobertura |
|---|-----------|-------------|-------------|-----------|
| A1 | Status sobre rival/propio | Aplica condición especial, con o sin moneda | Rider post-daño | ~30 |
| A2 | Daño variable por moneda | "flip N coins, +X por cara" / "flip until tails" | Modificador pre-daño | ~12 |
| A3 | Daño condicional por estado | +X si el defensor está X / por cada energía | Modificador pre-daño | ~10 |
| A4 | Auto-curación / curación | Quita contadores del propio Pokémon | Rider post-daño | ~6 |
| A5 | Descarte de energía propia | Hyper Fang ("discard all Energy attached") | Rider post-daño | ~8 |
| A6 | Daño a banca (spread) | "20 a cada banca rival" (sin elección) | Rider post-daño | ~6 |
| A7 | Daño a 1 de banca (con elección) | "20 a 1 de la banca rival" | Rider post-daño + input | ~5 |
| A8 | Switch forzado / lock | "no puede retirarse", flags de lock | Rider post-daño (flag en estado) | ~6 |
| A9 | Manipulación de energía del rival | Descartar energía del defensor | Rider post-daño | ~5 |

A1–A6 (~70 ataques) no requieren input del jugador → primer foco.

### Entrenadores

| # | Categoría | Ejemplos | Input |
|---|-----------|----------|-------|
| T1 | Draw/refresh de mano propia | Sycamore, Cheren, Shauna, N, Tierno | Ninguno |
| T2 | Heal con target propio | Potion, Max Potion | Target propio (eager) |
| T3 | Switch propio | Switch, Escape Rope | Target propio (eager) |
| T4 | Gust / switch forzado del rival | Lysandre, Pokémon Catcher | Target rival (eager) |
| T5 | Búsqueda en mazo | Ultra Ball, Energy Search, Level Ball | Continuation/PendingDecision |
| T6 | Stadium (pasivo global) | — | Ninguno (estado global) |
| T7 | Tool (pasivo adjunto) | Muscle Band | Ninguno (modifica pipeline) |

### Habilidades

| # | Categoría | Descripción | Modelo |
|---|-----------|-------------|--------|
| H1 | Activa "once per turn" | El jugador la dispara | `UseAbilityAction` → `AbilityStrategy` + flag once/turn |
| H2 | Pasiva continua | Modifica reglas mientras está en juego | Hook en pipeline |
| H3 | Disparada por evento | Al recibir daño / al ser KO | Hook en evento (diferido) |

---

## 2. Arquitectura de implementación

### Decisión transversal: Registry explícito + primitivas componibles (NO text-parsing)

El texto de las cartas es inglés libre y frágil. El set es finito y conocido (~187 cartas). La opción correcta es mapear `cardId → estrategia`, donde cada estrategia se compone de primitivas reutilizables.

```java
// engine/effects/registry/EffectRegistry.java — POJO puro, SIN Spring
public final class EffectRegistry {
    private final Map<String, AttackEffect> attacks;       // key = cardId#attackName
    private final Map<String, TrainerEffectStrategy> trainers; // key = cardId
    private final Map<String, AbilityStrategy> abilities;      // key = cardId
}
```

- **Clave de ataque:** `cardId + "#" + attackName` (estable y único; ataques que comparten lógica comparten primitiva).
- **Clave de trainer/ability:** `cardId`.
- **Wiring:** `EffectRegistryFactory.build()` estático. Se inyecta en `GameEngine` (constructor). Sin Spring/JPA.

### Interfaz AttackEffect — dos fases

```java
public interface AttackEffect {
    default void modifyDamage(AttackContext ctx) {}      // paso 5: AttackModifierHandler
    default void applyAfterDamage(AttackContext ctx) {}  // paso 7: PostDamageEffectHandler
}
```

- `AttackModifierHandler` (paso 5, hoy no-op): llama `modifyDamage`. Para A2/A3 se usa `ctx.addBonusDamage(n)`.
- `PostDamageEffectHandler` (paso 7): llama `applyAfterDamage` **antes** del chequeo de KO.
- `DamageCalculationHandler` (paso 6): usa `baseDamage + ctx.getBonusDamage()`.

### Efectos con elección del jugador

**Mecanismo 1 — Eager** (T2, T3, T4, A7): opción ya visible para el cliente. Se extiende `ActionRequest` con payload de selección.

**Mecanismo 2 — Continuation / PendingDecision** (T5: búsqueda en mazo): info oculta en servidor.

```java
// Nuevo campo en GameState
private PendingDecision pendingDecision;  // null = no hay decisión abierta
// { type, playerId, List<revealedOptions>, contextSerializable }
```

Flujo: efecto setea `state.pendingDecision` → se persiste → cliente recibe opciones reveladas → manda `RESOLVE_SELECTION` → dispatcher completa efecto → limpia `pendingDecision`. El campo se reserva en G0 aunque T5 sea G7.

### Habilidades

- **H1 activa:** `handleUseAbility` busca en `registry.forAbility(pokemon.card.id)`, valida `canUse` (incluye flag `abilityUsedThisTurn` en `PokemonInPlay`), aplica, marca flag. Reset en `TurnManager.startTurn`.
- **H2 pasiva:** se consulta dentro del pipeline. Diferida.
- **H3 por evento:** diferida.

---

## 3. Plan de implementación priorizado

| Orden | Grupo | Categorías | ~Cartas | FE changes |
|-------|-------|-----------|---------|-----------|
| 0 | **Infra:** EffectRegistry + factory + AttackEffect 2-fases + pendingDecision + flags en estado | — | — | Solo backend |
| 1 | Status + auto-curación + self-discard + daño por moneda | A1, A2, A3, A4, A5 | ~55 | No |
| 2 | Daño a banca sin elección | A6 | ~6 | No |
| 3 | Supporters de draw/refresh | T1 | Sycamore, Cheren, Shauna, N, Tierno | No |
| 4 | Items con target propio | T2, T3 | Potion, Max Potion, Switch | Sí: payload + UI |
| 5 | Gust / lock | T4, A7, A8 | Lysandre, Catcher, locks | Sí: target rival + flags |
| 6 | Habilidades activas | H1 | Verdant Wind, etc. | USE_ABILITY ya existe |
| 7 | Búsqueda en mazo | T5 | Ultra Ball, Energy Search | Sí: RESOLVE_SELECTION |
| 8 | Pasivas (Stance/Tools/Stadium) | H2, T6, T7 | — | Backend (pipeline) |

G1–G3 = 80% del valor jugable con 0 cambios de contrato con FE.

---

## 4. Alcance post-G8: pulido hacia fidelidad 100%

La meta de G0–G8 es dejar un tablero muy jugable y funcional, con las familias de efectos principales cubiertas por primitivas reutilizables. No implica que todas las cartas de `xy1` y `bw10` ya ejecuten el texto completo al 100%.

Despues de cerrar G8, abrir una etapa de hardening para cubrir los patrones que quedan fuera del plan principal:

| Orden sugerido | Grupo | Categorias | Ejemplos / gaps | Motivo |
|----------------|-------|------------|-----------------|--------|
| 9 | Special Energy | Energy rules | Double Colorless Energy, Rainbow Energy | Impacta coste, attachment y efectos al entrar en juego |
| 10 | Ataques de busqueda/robo/recuperacion | Ataques con deck/discard/hand | Lead, Nasty Plot, Me First, Pickup, Energy Salon | Varias cartas Pokemon hoy necesitan manipular zonas ocultas o descarte |
| 11 | Prevencion/reduccion temporal | Flags defensivos y locks finos | Harden, Dig, King's Shield, Moonblast | Requiere estado temporal entre turnos y hooks de dano entrante |
| 12 | Movimiento y seleccion avanzada | Energia, banca multiple, shuffle propio | Y Cyclone, Hydro Bombard, Cassius, Max Revive | Completa casos con multiples targets o cambios de zona complejos |

Criterio de aceptacion para esta etapa post-G8:

- Cada carta nueva debe registrarse explicitamente por `cardId` y cubrirse con tests de comportamiento.
- No incorporar text-parsing como mecanismo de ejecucion.
- Antes de empezar G9, generar un reporte desde los seeds que liste cartas soportadas, parcialmente soportadas y no soportadas.
- `bw10` necesita primero completar datos sembrados de ataques/reglas/textos; hoy no alcanza con sus filas base para medir fidelidad real.

---

## 5. Riesgos y decisiones

| R# | Decisión | Resolución adoptada |
|----|----------|---------------------|
| R1 | Clave del registry de ataques | `cardId#attackName` — único, estable, sin parsing |
| R2 | Una fase vs dos fases para efectos | `AttackEffect` con `modifyDamage + applyAfterDamage` (default no-op) |
| R3 | Modelo de input del jugador | Eager primero; `pendingDecision` reservado desde G0 |
| R4 | Aislamiento del engine | Factory estático, SIN Spring/JPA. Verificar con test que `engine.effects.*` no importe `org.springframework.*` |
| R5 | Determinismo del RNG | Todo coin-flip por `ctx.getCoinFlipper()`. Prohibir `Math.random` en `engine.effects` |
| R6 | Scope de checkpoint | Deuda técnica de C4. No bloquea C6; sí bloquea C7 |
