# Plan C4 v3 — Game Engine Completo

> ⚠️ **DOCUMENTO HISTÓRICO** — Plan ya ejecutado. Checkpoint **C4 ✅** cerrado (384 tests, 11/11 escenarios obligatorios §4.8, JaCoCo ≥90% en clases críticas).
> Se conserva como referencia del diseño. Para detalle de implementación ver [`docs/Done_List/progress.md`](../../Done_List/progress.md) sección C4 y [`docs/ToDo_List/2026-05-30-auditoria-integral.md`](../../ToDo_List/2026-05-30-auditoria-integral.md) para gaps pendientes.

> Revisado con feedback de Codex (rondas 1, 2 y 3). Todas las decisiones de diseño están cerradas.
> Fecha: 2026-05-26

**Nota de alcance:** C4 implementa el core del engine, reglas generales, setup, turnos, condiciones, KO, premios, ataques simples y puntos de extension Strategy. Los efectos textuales especificos de cartas, entrenadores y habilidades quedan como extension posterior. Por eso `AttackEffectStrategy`, `TrainerEffectStrategy` y `AbilityStrategy` existen como interfaces, pero sus implementaciones concretas no son obligatorias en C4.

---

## Pre-requisito obligatorio

El branch `feature/backend-c3-domain-models` debe mergearse a `develop` **antes** de iniciar C4.
C4 parte desde `develop` actualizado.

**Comando de verificación (Windows):**
```powershell
cd BE; .\mvnw.cmd clean verify
```

---

## Decisiones de diseño cerradas

| Tema | Decisión |
|---|---|
| `PokemonInPlay` | Extraer a `engine/state/PokemonInPlay.java` (Tarea 0) |
| Pago de energías | Algoritmo explícito con `EnergyCostMatcher` (ver Tarea 2) |
| KO con banca | Auto-promover primer Pokémon de banca — C4 sin UI |
| Primer turno / ataque | Primer jugador no puede atacar en su primer turno |
| Parálisis | `exclusiveConditionAppliedTurn: Integer` en `StatusEffectSet` |
| Setup de banca | Colocar automáticamente hasta 5 básicos de la mano |
| Acción inválida | Dos excepciones: `InvalidTurnException` (409) y `RuleViolationException` (422) |
| `GlobalExceptionHandler` | **No tocar en C4** — mapeo HTTP es scope de C5 |
| RNG | `CoinFlipper.flip(GameState)` consume `rngSeed` e incrementa en GameState |
| `GameEngine.createGame` | Recibe `GameEventPublisher pub` como parámetro |
| `ActionDispatcher` | Stateless — `dispatch(action, state, pub)` recibe publisher por llamada |
| Flujo de KO | Extraer a `KnockoutResolver` — evitar duplicar entre pipeline y TurnManager |
| `CardFactory` | Vive en `services/mappers`, **no en engine** — engine recibe `Card` ya construidos |
| `AttackAction` | Cambiar `attackName: String` → `attackIndex: int` en Tarea 0 (el plan usa índice en todo lugar) |

---

## Estructura de paquetes

```
engine/
  GameEngine.java                         ← Facade (sin Spring/JPA/WS)
  GameEventPublisher.java                 ← interface
  setup/
    CoinFlipper.java
    DeckShuffler.java
    GameSetup.java
  state/
    PokemonInPlay.java                    ← extraído de GameState en Tarea 0
  turn/
    TurnManager.java
  attack/
    AttackContext.java
    AttackHandler.java                    ← interface Chain of Responsibility
    AttackPipeline.java
    handlers/
      EnergyRequirementHandler.java
      ConfusionCheckHandler.java
      TargetSelectionHandler.java
      AttackPrerequisiteHandler.java
      AttackModifierHandler.java
      DamageCalculationHandler.java
      PostDamageEffectHandler.java
  rules/
    RuleValidator.java
    ValidationResult.java
  damage/
    DamageCalculator.java
  energy/
    EnergyCostMatcher.java
  status/
    StatusEffectManager.java
  victory/
    VictoryConditionChecker.java
    VictoryResult.java
    KnockoutResolver.java
  actions/
    ActionDispatcher.java
    handlers/
      PlayBasicHandler.java
      EvolveHandler.java
      AttachEnergyHandler.java
      PlayTrainerHandler.java
      UseAbilityHandler.java
      RetreatHandler.java
      AttackActionHandler.java
      EndTurnHandler.java
  effects/
    AttackEffectStrategy.java             ← interface Strategy (stub en C4)
    TrainerEffectStrategy.java            ← interface Strategy (stub en C4)
    AbilityStrategy.java                  ← interface Strategy (stub en C4)
```

**Regla de aislamiento verificable (usar `rg` en Windows):**
```powershell
rg "org\.springframework" BE/src/main/java/ar/edu/utn/frc/tup/piii/engine
rg "jakarta\.persistence|jakarta\.websocket" BE/src/main/java/ar/edu/utn/frc/tup/piii/engine
```
Ambos deben dar sin resultados antes del checkpoint C4.

---

## Tarea 0 — Preparación (bloquea todo lo demás)

### 0.1 — Mergear C3 a develop
Abrir PR `feature/backend-c3-domain-models` → `develop`, revisar, mergear.

### 0.2 — Extraer `PokemonInPlay` a archivo propio

Crear `BE/src/main/java/ar/edu/utn/frc/tup/piii/engine/state/PokemonInPlay.java`:

```java
package ar.edu.utn.frc.tup.piii.engine.state;

import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class PokemonInPlay {
    private Card card;
    private int damageCounters;
    private List<Card> attachedEnergies = new ArrayList<>();
    private TrainerCard attachedTool;
    private StatusEffectSet statusConditions = new StatusEffectSet();
    private int turnsInPlay;
}
```

Actualizar `GameState.PlayerState` para que `activePokemon` y `bench` usen `PokemonInPlay`.
Eliminar la clase anidada `GameState.PokemonInPlay`.

### 0.3 — Agregar `exclusiveConditionAppliedTurn` a `StatusEffectSet`

```java
/** Turn number when the exclusive condition was applied. Null if none active. */
private Integer exclusiveConditionAppliedTurn;
```

Actualizar `applyExclusive`:
```java
public void applyExclusive(ExclusiveStatusCondition condition, int currentTurn) {
    this.exclusiveCondition = condition;
    this.exclusiveConditionAppliedTurn = currentTurn;
}
```

Actualizar `clearExclusive` para limpiar también el turno (evitar metadata vieja en parálisis/sueño):
```java
public void clearExclusive() {
    this.exclusiveCondition = null;
    this.exclusiveConditionAppliedTurn = null;
}
```

### 0.4 — Crear excepciones de acción inválida

`InvalidTurnException` (turno/fase incorrectos → HTTP 409 en C5):
```java
package ar.edu.utn.frc.tup.piii.exceptions;

public class InvalidTurnException extends RuntimeException {
    public InvalidTurnException(String message) { super(message); }
}
```

`RuleViolationException` (regla de dominio violada → HTTP 422 en C5):
```java
package ar.edu.utn.frc.tup.piii.exceptions;

public class RuleViolationException extends RuntimeException {
    public RuleViolationException(String message) { super(message); }
}
```

**No tocar `GlobalExceptionHandler` en C4** — el mapeo HTTP es scope de C5.

### 0.5 — Agregar JaCoCo al `BE/pom.xml`

```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.12</version>
    <executions>
        <execution>
            <id>prepare-agent</id>
            <goals><goal>prepare-agent</goal></goals>
        </execution>
        <execution>
            <id>report</id>
            <phase>verify</phase>
            <goals><goal>report</goal></goals>
        </execution>
        <execution>
            <id>check</id>
            <phase>verify</phase>
            <goals><goal>check</goal></goals>
            <configuration>
                <rules>
                    <rule>
                        <element>CLASS</element>
                        <includes>
                            <include>ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator</include>
                            <include>ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator</include>
                            <include>ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager</include>
                        </includes>
                        <limits>
                            <limit>
                                <counter>LINE</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.90</minimum>
                            </limit>
                        </limits>
                    </rule>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

### 0.6 — Cambiar `AttackAction.attackName` → `attackIndex`

El record C3 tiene `attackName: String`. El plan usa `attackIndex: int` en `RuleValidator`, `AttackContext`
y `AttackActionHandler`. Cambiar el record para consistencia:

```java
public record AttackAction(
        String gameId,
        String playerId,
        int attackIndex
) implements PlayerAction {}
```

El índice se usa para buscar el ataque en `active.getCard().getAttacks().get(attackIndex)`.

### 0.7 — Verificar build limpio

```powershell
cd BE; .\mvnw.cmd clean verify
```

Debe dar `BUILD SUCCESS` antes de continuar.

---

## Regla de firmas de eventos — OBLIGATORIO

Todos los records de `GameEvent` en C3 tienen la firma:
```
(String gameId, String playerId, int turn, Instant timestamp, ...campos específicos)
```

**Nunca usar constructores inventados.** Siempre usar las firmas exactas del branch C3:

| Evento | Campos adicionales |
|---|---|
| `KnockoutEvent` | `String knockedOutCardId, int prizesAwarded` |
| `PrizeTakenEvent` | `int prizesTaken, int prizesRemaining` |
| `MulliganDeclaredEvent` | `int mulliganCount` |
| `OpponentDrewExtraCardEvent` | `int extraCardsDrawn` |
| `GameFinishedEvent` | `String winnerId, String reason` |
| `TurnEndedEvent` | `String nextPlayerId` |
| `SuddenDeathStartedEvent` | *(sin campos adicionales)* |
| `DamageDealtEvent` | `String targetCardId, int damageAmount, int totalDamageCounters` |
| `StatusAppliedEvent` | `String targetCardId, String statusName` |
| `AttackedEvent` | `String attackerCardId, String attackName, String defenderCardId` |

Ejemplo correcto de construcción:
```java
new KnockoutEvent(state.getGameId(), losingPlayerId, state.getTurn(), Instant.now(), koCard.getId(), prizes)
new PrizeTakenEvent(state.getGameId(), winner.getPlayerId(), state.getTurn(), Instant.now(), prizes, winner.getPrizeCards().size())
new GameFinishedEvent(state.getGameId(), winnerId, state.getTurn(), Instant.now(), winnerId, "prizes_taken")
new TurnEndedEvent(state.getGameId(), state.getCurrentPlayerId(), state.getTurn(), Instant.now(), nextPlayerId)
new MulliganDeclaredEvent(state.getGameId(), playerId, state.getTurn(), Instant.now(), mulliganCount)
new OpponentDrewExtraCardEvent(state.getGameId(), opponentId, state.getTurn(), Instant.now(), totalExtraCards)
new SuddenDeathStartedEvent(state.getGameId(), state.getCurrentPlayerId(), state.getTurn(), Instant.now())
new DamageDealtEvent(state.getGameId(), attackingPlayerId, state.getTurn(), Instant.now(), targetCardId, damageAmount, totalDamageCounters)
new StatusAppliedEvent(state.getGameId(), ownerPlayerId, state.getTurn(), Instant.now(), targetCardId, statusName)
new AttackedEvent(state.getGameId(), attackingPlayerId, state.getTurn(), Instant.now(), attackerCardId, attack.getName(), defenderCardId)
```

---

## Tarea 1 — Infraestructura auxiliar

**`engine/GameEventPublisher.java`:**
```java
public interface GameEventPublisher {
    void publish(GameEvent event);
}
```

**`BE/src/test/java/ar/edu/utn/frc/tup/piii/engine/NoOpGameEventPublisher.java`** (solo para tests):
```java
public class NoOpGameEventPublisher implements GameEventPublisher {
    @Override public void publish(GameEvent event) {}
}
```

No debe vivir en `src/main`: `GameEngine.createGame` ya recibe `GameEventPublisher`, y produccion inyectara el publisher real en C5.

**`engine/setup/CoinFlipper.java`** — RNG serializable incremental:
```java
public class CoinFlipper {
    /**
     * Consumes the current rngSeed of the GameState, increments it,
     * and returns a deterministic boolean. Reproducible and serializable.
     */
    public boolean flip(GameState state) {
        boolean result = new java.util.Random(state.getRngSeed()).nextBoolean();
        state.setRngSeed(state.getRngSeed() + 1);
        return result;
    }
}
```

**`engine/victory/VictoryResult.java`:**
```java
public enum VictoryResult { PLAYER1_WINS, PLAYER2_WINS, SUDDEN_DEATH }
```

**`engine/rules/ValidationResult.java`:**
```java
public record ValidationResult(boolean ok, String reason) {
    public static ValidationResult ok() { return new ValidationResult(true, null); }
    public static ValidationResult fail(String reason) { return new ValidationResult(false, reason); }
}
```

Sin tests (tipos puros sin lógica).

---

## Tarea 2 — EnergyCostMatcher

**Archivo:** `engine/energy/EnergyCostMatcher.java`

Algoritmo de matching por nombre de carta:

| Carta adjunta | Unidades producidas |
|---|---|
| Basic Energy (Fire, Water, etc.) | 1 unidad del tipo del nombre |
| Double Colorless Energy | 2 unidades Colorless |
| Rainbow Energy | 1 unidad wildcard (satisface cualquier tipo) |
| Blend Energy WLFM | 1 unidad elegible entre Water/Lightning/Fighting/Metal |
| Special Darkness / Metal Energy | 1 unidad de su tipo |

Algoritmo:
1. Construir lista de unidades disponibles desde `attachedEnergies`.
2. Para cada coste específico (no Colorless): buscar y consumir unidad del mismo tipo o wildcard. Si no → `false`.
3. Para cada coste Colorless: consumir cualquier unidad restante. Si no → `false`.
4. Si todos satisfechos → `true`.

```java
public class EnergyCostMatcher {
    public boolean canAfford(List<Card> attachedEnergies, List<String> attackCost) { ... }
}
```

Tests:
- coste `[Fire]`, tiene `[Fire Energy]` → true
- coste `[Fire]`, tiene `[Water Energy]` → false
- coste `[Colorless]`, tiene `[Water Energy]` → true
- coste `[Fire, Colorless]`, tiene `[Fire Energy, Water Energy]` → true
- coste `[Fire, Fire]`, tiene `[Fire Energy]` → false
- Double Colorless satisface `[Colorless, Colorless]` → true
- Rainbow satisface `[Fire]` → true
- lista de costes vacía → true

---

## Tarea 3 — DeckShuffler

**Archivo:** `engine/setup/DeckShuffler.java`

```java
public class DeckShuffler {
    private final long seed;
    public DeckShuffler(long seed) { this.seed = seed; }

    public List<Card> shuffle(List<Card> deck) {
        List<Card> copy = new ArrayList<>(deck);
        Random rng = new Random(seed);
        for (int i = copy.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            Card tmp = copy.get(i); copy.set(i, copy.get(j)); copy.set(j, tmp);
        }
        return copy;
    }
}
```

Tests:
- mismo seed → mismo orden
- seeds distintos → órdenes distintos (mazo de 10 cartas)
- no muta la lista original
- lista vacía → lista vacía retornada

---

## Tarea 4 — DamageCalculator *(cobertura ≥ 90% obligatoria)*

**Archivo:** `engine/damage/DamageCalculator.java`

```java
public class DamageCalculator {
    public int calculate(PokemonCard attacker, PokemonCard defender, int baseDamage) {
        int damage = baseDamage;
        if (hasWeakness(attacker, defender)) damage *= 2;
        if (hasResistance(attacker, defender)) damage = Math.max(0, damage - 20);
        return damage;
    }

    private boolean hasWeakness(PokemonCard attacker, PokemonCard defender) {
        // defender.getWeaknesses() contiene WeaknessResistance con field "type"
        // comparar con el primer tipo del atacante
    }

    private boolean hasResistance(PokemonCard attacker, PokemonCard defender) {
        // ídem para resistencias
    }
}
```

Tests obligatorios:
- sin debilidad ni resistencia → daño base exacto
- con debilidad → daño × 2
- con resistencia → daño − 20
- con ambas → `(base × 2) − 20`
- resistencia con `baseDamage == 10` → resultado = 0 (no negativo)
- `weaknesses = null` → sin debilidad aplicada
- `baseDamage == 0` → 0 en todos los casos

---

## Tarea 5 — StatusEffectManager *(cobertura ≥ 90% obligatoria)*

**Archivo:** `engine/status/StatusEffectManager.java`

Constructor: `StatusEffectManager(CoinFlipper coinFlipper)`.

```java
void applyExclusive(PokemonInPlay pip, ExclusiveStatusCondition cond, int currentTurn)
void applyBurned(PokemonInPlay pip)
void applyPoisoned(PokemonInPlay pip)
void clearOnRetreat(PokemonInPlay pip)
void clearOnEvolve(PokemonInPlay pip)
void processBetweenTurns(GameState state, int currentTurn, GameEventPublisher pub)
```

Orden de `processBetweenTurns` (se aplica al activo de cada jugador):
1. Poisoned → `+1 damageCounter`. Emitir `StatusAppliedEvent`.
2. Burned → `coinFlipper.flip(state)`; tails → `+2 damageCounters`. Emitir `StatusAppliedEvent`.
3. Asleep → `coinFlipper.flip(state)`; heads → `clearExclusive()`.
4. Paralyzed → si `exclusiveConditionAppliedTurn < currentTurn` → `clearExclusive()`.

Tests obligatorios (§4.8):
- Poisoned → +1 counter por turno
- Burned tails → +2 counters; heads → sin counters
- Asleep heads → despierta; tails → sigue dormido
- Paralyzed en `turn=2`, procesado en `turn=3` → se cura
- Paralyzed en `turn=2`, procesado en `turn=2` → no se cura
- Burned + Poisoned coexisten en el mismo Pokémon
- CONFUSED reemplaza ASLEEP (exclusivo reemplazado, turno actualizado)
- `clearOnRetreat` → `burned=false, poisoned=false, exclusiveCondition=null`
- `clearOnEvolve` → ídem

---

## Tarea 6 — RuleValidator *(cobertura ≥ 90% obligatoria)*

**Archivo:** `engine/rules/RuleValidator.java`

Constructor: `RuleValidator(EnergyCostMatcher energyCostMatcher)`.

```java
ValidationResult canPlayBasicToBench(GameState state, String playerId, PokemonCard card)
ValidationResult canEvolve(GameState state, String playerId, int benchIndex, PokemonCard evolution)
ValidationResult canAttachEnergy(GameState state, String playerId)
ValidationResult canUseSupporter(GameState state, String playerId)
ValidationResult canRetreat(GameState state, String playerId)
ValidationResult canAttack(GameState state, String playerId, int attackIndex)
```

Reglas:

`canPlayBasicToBench`: fase == MAIN, `card.stage == BASIC`, `bench.size() < 5`.

`canEvolve`:
- fase == MAIN
- `evolution.evolvesFrom` coincide con nombre de `bench[benchIndex].card`
- `bench[benchIndex].turnsInPlay > 0`
- no es primer turno del primer jugador: `!(isFirstPlayer && !hasPlayedFirstTurn)`

`canAttachEnergy`: fase == MAIN, `!attachedEnergyThisTurn`.

`canUseSupporter`: fase == MAIN, `!usedSupporterThisTurn`.

`canRetreat`:
- fase == MAIN
- `!retreatUsedThisTurn`
- activo no tiene `ASLEEP` ni `PARALYZED`
- `energyCostMatcher.canAfford(active.attachedEnergies, active.card.retreatCost)`

`canAttack`:
- fase MAIN o ATTACK
- si `isFirstPlayer && !hasPlayedFirstTurn` → `ValidationResult.fail("First player cannot attack on their first turn")`
- si energía insuficiente → `ValidationResult.fail("Insufficient energy for attack: " + attack.getName())`
- si ok → `ValidationResult.ok()`

*`canAttack` siempre retorna `ValidationResult`. La excepción la lanza el caller (`ActionDispatcher` o `EnergyRequirementHandler`) si el resultado es `!ok`.*

Tests obligatorios:
- evolución bloqueada: `turnsInPlay == 0`
- evolución bloqueada: primer jugador primer turno
- evolución permitida: turno 2+ (`turnsInPlay == 1`)
- retirada bloqueada: activo ASLEEP
- retirada bloqueada: activo PARALYZED
- energía bloqueada: `attachedEnergyThisTurn = true`
- supporter bloqueado: `usedSupporterThisTurn = true`
- ataque bloqueado: primer jugador primer turno
- ataque bloqueado: sin energía suficiente
- ataque permitido: jugador 2 en turno 1 (`isFirstPlayer = false`)

---

## Tarea 7 — VictoryConditionChecker *(puro — sin mutación de estado)*

**Archivo:** `engine/victory/VictoryConditionChecker.java`

```java
public Optional<VictoryResult> check(GameState state) {
    boolean p1Wins = state.getPlayer1().getPrizeCards().isEmpty()
                  || hasNoPokemonInField(state.getPlayer2());
    boolean p2Wins = state.getPlayer2().getPrizeCards().isEmpty()
                  || hasNoPokemonInField(state.getPlayer1());

    if (p1Wins && p2Wins) return Optional.of(VictoryResult.SUDDEN_DEATH);
    if (p1Wins)           return Optional.of(VictoryResult.PLAYER1_WINS);
    if (p2Wins)           return Optional.of(VictoryResult.PLAYER2_WINS);
    return Optional.empty();
}

private boolean hasNoPokemonInField(GameState.PlayerState player) {
    return player.getActivePokemon() == null && player.getBench().isEmpty();
}
```

Muerte Súbita: `GameEngine` detecta `SUDDEN_DEATH` y reinicia el estado con 1 premio c/u,
`rngSeed + 1`, re-shuffle y re-setup. Emite `SuddenDeathStartedEvent`.

Tests:
- premios vacíos player1 → `PLAYER1_WINS`
- player2 sin Pokémon en campo → `PLAYER1_WINS`
- premios vacíos de ambos simultáneamente → `SUDDEN_DEATH`
- ambos sin Pokémon simultáneamente → `SUDDEN_DEATH`
- estado normal → `Optional.empty()`

---

## Tarea 8 — KnockoutResolver

**Archivo:** `engine/victory/KnockoutResolver.java`

Centraliza el flujo de KO para evitar duplicación entre `PostDamageEffectHandler` y `TurnManager`.

Constructor: `KnockoutResolver(VictoryConditionChecker victoryChecker)`.

```java
/**
 * Processes a KO for the given pokemon owned by losingPlayerId.
 * Discards the active, transfers prizes, auto-promotes from bench.
 * Returns true if the game ended.
 */
boolean resolveKnockout(GameState state, String losingPlayerId, GameEventPublisher pub) {
    PlayerState loser  = getPlayer(state, losingPlayerId);
    PlayerState winner = getOpponent(state, losingPlayerId);

    PokemonInPlay ko = loser.getActivePokemon();
    PokemonCard koCard = (PokemonCard) ko.getCard();

    // Descartar activo + adjuntos
    loser.getDiscardPile().add(ko.getCard());
    loser.getDiscardPile().addAll(ko.getAttachedEnergies());
    if (ko.getAttachedTool() != null) loser.getDiscardPile().add(ko.getAttachedTool());

    // Premios: 2 si EX, 1 si no
    int prizes = koCard.isEx() ? 2 : 1;
    for (int i = 0; i < prizes && !winner.getPrizeCards().isEmpty(); i++) {
        winner.getHand().add(winner.getPrizeCards().remove(0));
    }
    pub.publish(new KnockoutEvent(state.getGameId(), losingPlayerId, state.getTurn(),
                                   Instant.now(), koCard.getId(), prizes));
    pub.publish(new PrizeTakenEvent(state.getGameId(), winner.getPlayerId(), state.getTurn(),
                                    Instant.now(), prizes, winner.getPrizeCards().size()));

    // Auto-promover primer Pokémon de banca
    if (!loser.getBench().isEmpty()) {
        loser.setActivePokemon(loser.getBench().remove(0));
    } else {
        loser.setActivePokemon(null);
    }

    // Verificar victoria — SUDDEN_DEATH no termina el juego, lo reinicia
    Optional<VictoryResult> result = victoryChecker.check(state);
    if (result.isPresent()) {
        VictoryResult vr = result.get();
        if (vr == VictoryResult.SUDDEN_DEATH) {
            // No setear gameOver. Reiniciar a 1 premio c/u, rngSeed+1, re-setup.
            state.setRngSeed(state.getRngSeed() + 1);
            initSuddenDeath(state);   // resetea prizes a 1, re-shuffle, re-setup
            pub.publish(new SuddenDeathStartedEvent(state.getGameId(),
                        state.getCurrentPlayerId(), state.getTurn(), Instant.now()));
        } else {
            // Victoria real
            String winnerId = (vr == VictoryResult.PLAYER1_WINS)
                              ? state.getPlayer1().getPlayerId()
                              : state.getPlayer2().getPlayerId();
            state.setGameOver(true);
            state.setWinnerId(winnerId);
            pub.publish(new GameFinishedEvent(state.getGameId(), winnerId,
                        state.getTurn(), Instant.now(), winnerId, "knockout"));
        }
    }
    return state.isGameOver();
}
```

Tests:
- KO normal → 1 premio al ganador, activo promovido de banca
- KO de EX → 2 premios
- KO sin banca → `activePokemon = null`
- KO que gatilla victoria → `state.gameOver = true`
- KO que gatilla Muerte Súbita → `SuddenDeathStartedEvent` emitido, `gameOver` **sigue en false**

---

## Tarea 9 — AttackPipeline (Chain of Responsibility)

**Archivos:** `engine/attack/`

```java
public interface AttackHandler {
    boolean handle(AttackContext ctx);
}

public class AttackContext {
    private final GameState state;
    private final String attackingPlayerId;
    private final int attackIndex;
    private final GameEventPublisher pub;
    private final DamageCalculator dmgCalc;
    private final StatusEffectManager statusMgr;
    private final CoinFlipper coinFlipper;
    private final EnergyCostMatcher energyMatcher;
    private final KnockoutResolver knockoutResolver;
    // constructor + getters
}
```

`AttackPipeline` ejecuta los 7 handlers en orden; si un handler retorna `false` → cadena cortada.

**Handler 1 — EnergyRequirementHandler:**
- `energyMatcher.canAfford(active.attachedEnergies, attack.cost)` → si no: `throw new RuleViolationException("Insufficient energy for: " + attack.getName())`.
- Retorna `true`.

**Handler 2 — ConfusionCheckHandler:**
- Si activo tiene `CONFUSED`:
  - `flip = coinFlipper.flip(state)`.
  - Tails → `active.damageCounters += 3`. Retorna `false` (cadena cortada, sin daño al oponente).
  - Heads → continúa.
- Retorna `true`.

**Handler 3 — TargetSelectionHandler:**
- Valida que el oponente tenga activo. Si no → `throw new RuleViolationException("No target")`.
- Retorna `true`.

**Handler 4 — AttackPrerequisiteHandler:**
- Stub extensible para C5. Retorna `true`.

**Handler 5 — AttackModifierHandler:**
- Stub extensible para C5. Retorna `true`.

**Handler 6 — DamageCalculationHandler:**
- Parsear `baseDamage` del campo `attack.getDamage()`: extraer solo dígitos (`"60+"` → 60, `"60×"` → 60, `""` → 0).
- Emitir `AttackedEvent` al inicio del handler, antes de `DamageDealtEvent`, porque para llegar a este punto el ataque ya supero energia, confusion y target valido.
- No emitir `AttackedEvent` si `ConfusionCheckHandler` corta la cadena por tails.
- `result = dmgCalc.calculate(attackerCard, defenderCard, baseDamage)`.
- `defenderActive.damageCounters += result / 10`.
- Emitir `DamageDealtEvent`.
- Retorna `true`.

**Handler 7 — PostDamageEffectHandler:**
- Verificar KO: `defenderActive.damageCounters * 10 >= defenderCard.hp`.
- Si KO → delegar a `knockoutResolver.resolveKnockout(state, defenderPlayerId, pub)`.
- Retorna `true`.

Tests:
- Pipeline completo con ataque simple → damage counters correctos en defensor
- Confusión tails → 3 counters al atacante, pipeline cortado, defensor sin daño
- Confusión heads → pipeline continúa, daño al defensor
- Sin energía → `RuleViolationException` antes de cualquier efecto
- KO normal → `KnockoutResolver` invocado (verificar via mock)
- KO de EX → 2 premios (test de integración con `KnockoutResolver` real)

---

## Tarea 10 — TurnManager

**Archivo:** `engine/turn/TurnManager.java`

Constructor: `TurnManager(StatusEffectManager statusMgr, KnockoutResolver knockoutResolver)`.

`state.turn` representa un turno individual de jugador, no una ronda completa. Se incrementa cada vez que cambia `currentPlayerId`.

```java
void startTurn(GameState state, GameEventPublisher pub)
void endTurn(GameState state, GameEventPublisher pub)
```

`startTurn`:
1. Fase → `DRAW`.
2. Si `currentPlayer.isFirstPlayer() && !currentPlayer.isHasPlayedFirstTurn()` → skip draw.
3. Si no: si `currentPlayer.deck` vacío → `state.gameOver = true`, `winnerId = opponentId`, emitir `GameFinishedEvent`. Return.
4. `currentPlayer.hand.add(currentPlayer.deck.remove(0))`.
5. Fase → `MAIN`.

`endTurn`:
1. Fase → `BETWEEN_TURNS`.
2. Reset flags: `attachedEnergyThisTurn = false`, `usedSupporterThisTurn = false`, `retreatUsedThisTurn = false`.
3. `currentPlayer.hasPlayedFirstTurn = true`.
4. `statusMgr.processBetweenTurns(state, state.getTurn(), pub)`.
5. Verificar KO post-status para ambos activos (si `damageCounters * 10 >= hp`):
   - Delegar a `knockoutResolver.resolveKnockout(...)`.
   - Si `state.isGameOver()` → return.
6. Incrementar `turnsInPlay` en activos y bancas de ambos jugadores.
7. Emitir `TurnEndedEvent`.
8. Cambiar `currentPlayerId` al oponente.
9. `state.turn++`.
10. `startTurn(state, pub)`.

Tests:
- Draw skipped: `isFirstPlayer=true`, `hasPlayedFirstTurn=false` → mano no crece
- Draw normal → `hand.size() + 1`, `deck.size() - 1`
- Mazo vacío en draw → `gameOver = true`, `winnerId = opponentId`
- Flags reseteados en `endTurn`
- `hasPlayedFirstTurn` se vuelve `true` en `endTurn`
- `turnsInPlay` incrementa en activo y banca de ambos jugadores

---

## Tarea 11 — ActionDispatcher + handlers de acciones MAIN

**Archivo:** `engine/actions/ActionDispatcher.java` (stateless)

```java
public class ActionDispatcher {
    // dependencias inyectadas por constructor (todas finales)
    public GameState dispatch(PlayerAction action, GameState state, GameEventPublisher pub) {
        // instanceof pattern matching (Java 17+)
        if (action instanceof PlayBasicAction a)   return handlePlayBasic(a, state, pub);
        if (action instanceof EvolveAction a)       return handleEvolve(a, state, pub);
        // ... etc
        throw new InvalidTurnException("Unknown action type: " + action.getClass().getSimpleName());
    }
}
```

Cada handler: (1) llama `RuleValidator` → si falla, `throw new RuleViolationException(result.reason())`. (2) Aplica efecto. (3) Emite evento. (4) Retorna `state`.

**PlayBasicHandler:** `PokemonInPlay(turnsInPlay=0)` → añadir a bench, remover de hand. Emitir `CardPlayedEvent`.

**EvolveHandler:** Mantener `damageCounters + attachedEnergies + attachedTool`. Reset `turnsInPlay=0`. `statusMgr.clearOnEvolve(pip)`. Remover de hand. Emitir `EvolvedEvent`.

**AttachEnergyHandler:** Adjuntar a target. `attachedEnergyThisTurn=true`. Remover de hand. Emitir `EnergyAttachedEvent`.

**PlayTrainerHandler:**
- SUPPORTER → `usedSupporterThisTurn=true`.
- STADIUM → `state.stadium = card`.
- Remover de hand, añadir a discard. Emitir `CardPlayedEvent`.
- Efectos concretos: stub (`TrainerEffectStrategy`) — extensible en C5.

**UseAbilityHandler:** `throw new RuleViolationException("Ability effects not implemented in C4")`. Interface `AbilityStrategy` presente para C5.

**RetreatHandler:** Validar con `RuleValidator.canRetreat`. Usar `action.energyIndicesToDiscard()` (ya provistos por el cliente) para determinar qué energías pagar:
1. Validar que los índices apuntan a energías existentes.
2. Validar con `EnergyCostMatcher` que las energías en esos índices satisfacen `active.card.retreatCost`.
3. Si no satisfacen → `throw new RuleViolationException("Selected energies don't cover retreat cost")`.
4. Remover en orden **descendente** (para no desfasar posiciones de lista): `Collections.sort(indices, Comparator.reverseOrder()); indices.forEach(i -> active.getAttachedEnergies().remove((int)i))`.
5. `statusMgr.clearOnRetreat(active)`.
6. Intercambiar activo con `bench[action.benchTargetIndex()]`.
7. `retreatUsedThisTurn = true`.

**AttackActionHandler:** Construir `AttackContext`. `pipeline.execute(ctx)`. Si `!state.isGameOver()` → `turnManager.endTurn(state, pub)`.

**EndTurnHandler:** `turnManager.endTurn(state, pub)`.

Tests: 1 test por handler cubriendo validación + efecto + evento emitido.

---

## Tarea 12 — GameSetup

**Archivo:** `engine/setup/GameSetup.java`

Constructor: `GameSetup(CoinFlipper coinFlipper)`.

```java
void execute(GameState state, GameEventPublisher pub)
```

1. Shuffle decks: `state.player1.deck = new DeckShuffler(state.rngSeed).shuffle(deck1)`. `state.rngSeed++`. Ídem player2.
2. Draw 7 para cada jugador.
3. **Mulligan loop** (máx 8 iteraciones por jugador):
   - Si mano no contiene `PokemonCard` con `stage == BASIC`:
     - Emitir `MulliganDeclaredEvent`.
     - Devolver mano al mazo, re-shuffle (`new DeckShuffler(state.rngSeed)`), `rngSeed++`, robar 7.
     - Oponente roba 1 carta extra. Emitir `OpponentDrewExtraCardEvent`. Acumular.
4. Colocar activo: primer `PokemonCard BASIC` de la mano → `activePokemon`, remover de mano.
5. Colocar banca: hasta 5 `PokemonCard BASIC` restantes de la mano → `bench`, remover de mano.
6. 6 cartas de premio por jugador — **no usar `subList` directamente** (vista peligrosa):
   ```java
   List<Card> prizes = new ArrayList<>(deck.subList(0, 6));
   deck.subList(0, 6).clear();
   playerState.setPrizeCards(prizes);
   ```
7. Coin flip: `player1.isFirstPlayer = coinFlipper.flip(state)`. `player2.isFirstPlayer = !player1.isFirstPlayer`.
8. Setear `state.currentPlayerId` con el jugador que gano el flip:
   - si `player1.isFirstPlayer == true` -> `currentPlayerId = player1.playerId`
   - si no -> `currentPlayerId = player2.playerId`
9. `state.status = GameStatus.ACTIVE`.

Tests obligatorios (§4.8):
- Setup normal sin mulligan: `prizes.size() == 6`, `activePokemon != null`, mano = 7 - activo - banca colocada
- 1 mulligan: oponente tiene 1 carta extra en mano, `MulliganDeclaredEvent` emitido
- 2 mulligans del mismo jugador: oponente tiene 2 cartas extra (acumulativo)
- Ambos jugadores hacen mulligan en la misma secuencia -> ambos redibujan correctamente y los extra draws se contabilizan para el oponente correspondiente
- `OpponentDrewExtraCardEvent` emitido por cada mulligan

---

## Tarea 13 — GameEngine (Facade)

**Archivo:** `engine/GameEngine.java`

```java
public class GameEngine {
    private final GameSetup setup;
    private final TurnManager turnManager;
    private final ActionDispatcher dispatcher;
    private final VictoryConditionChecker victoryChecker;

    public GameState createGame(String gameId, String p1Id, String p2Id,
                                 List<Card> deck1, List<Card> deck2,
                                 GameEventPublisher pub) {
        GameState state = buildInitialState(gameId, p1Id, p2Id, deck1, deck2);
        setup.execute(state, pub);
        turnManager.startTurn(state, pub);
        return state;
    }

    public GameState applyAction(GameState state, PlayerAction action, GameEventPublisher pub) {
        if (state.isGameOver())
            throw new InvalidTurnException("Game is already over");
        if (!action.playerId().equals(state.getCurrentPlayerId()))
            throw new InvalidTurnException("Not your turn: expected " + state.getCurrentPlayerId());
        return dispatcher.dispatch(action, state, pub);
    }
}
```

`buildInitialState`: `rngSeed = gameId.hashCode()`, `status = WAITING`, `turn = 1`.

Tests de integración (usando `NoOpGameEventPublisher`):
- `createGame` → `activePokemon != null`, `prizeCards.size() == 6`
- `applyAction` por jugador incorrecto → `InvalidTurnException`
- `applyAction` con `gameOver = true` → `InvalidTurnException`
- Secuencia completa: `createGame` → `EndTurnAction` → turno del rival

---

## Scenarios §4.8 — Tests nombrados obligatorios

Estos 13 métodos deben existir en el test suite como métodos nombrados:

| # | Nombre de test | Clase |
|---|---|---|
| 1 | `mulligan_singleMulligan_opponentDrawsOneExtra` | `GameSetupTest` |
| 2 | `mulligan_multipleMulligans_opponentDrawsAccumulatively` | `GameSetupTest` |
| 3 | `damage_withWeakness_doublesBaseDamage` | `DamageCalculatorTest` |
| 4 | `damage_withResistance_subtractsTwentyMinZero` | `DamageCalculatorTest` |
| 5 | `confusion_onTails_dealsSelfDamageAndAbortsAttack` | `AttackPipelineTest` |
| 6 | `sleep_onTails_stayAsleep_onHeads_wakeUp` | `StatusEffectManagerTest` |
| 7 | `status_burnedAndPoisoned_coexistAndProcessInOrder` | `StatusEffectManagerTest` |
| 8 | `clearConditions_onRetreat_allCleared` | `StatusEffectManagerTest` |
| 9 | `clearConditions_onEvolve_allCleared` | `StatusEffectManagerTest` |
| 10 | `knockout_exPokemon_takesTwoPrizes` | `KnockoutResolverTest` |
| 11 | `suddenDeath_triggeredWhenBothWinSimultaneously` | `VictoryConditionCheckerTest` |
| 12 | `defeat_onEmptyDeckDuringDraw` | `TurnManagerTest` |
| 13 | `evolution_blocked_onEntryTurnAndFirstPlayerTurn` | `RuleValidatorTest` |

---

## Orden de commits sugerido

```
feat(be): tarea-0 — extract PokemonInPlay, add status metadata, add JaCoCo, add exceptions
feat(be): tarea-1 — add engine auxiliary types (publisher, coin flipper, result types)
feat(be): tarea-2 — add EnergyCostMatcher with full color-matching algorithm
feat(be): tarea-3 — add DeckShuffler with seeded Fisher-Yates
feat(be): tarea-4 — add DamageCalculator with weakness/resistance
feat(be): tarea-5 — add StatusEffectManager with between-turns processing
feat(be): tarea-6 — add RuleValidator for all MAIN phase rules
feat(be): tarea-7 — add VictoryConditionChecker (pure) and KnockoutResolver
feat(be): tarea-8 — add AttackPipeline with 7 Chain-of-Responsibility handlers
feat(be): tarea-9 — add TurnManager for DRAW/BETWEEN_TURNS orchestration
feat(be): tarea-10 — add ActionDispatcher and MAIN phase action handlers
feat(be): tarea-11 — add GameSetup with mulligan logic
feat(be): tarea-12 — add GameEngine facade
test(be): add C4 engine test suite — 90%+ coverage on critical classes
```

---

## Checkpoint C4 — Criterios de aceptación

- [ ] `cd BE; .\mvnw.cmd clean verify` → `BUILD SUCCESS`
- [ ] JaCoCo reporta ≥ 90% line coverage en `RuleValidator`, `DamageCalculator`, `StatusEffectManager`
- [ ] `rg "org\.springframework" BE/src/main/java/ar/edu/utn/frc/tup/piii/engine` → sin resultados
- [ ] `rg "jakarta\.persistence|jakarta\.websocket" BE/src/main/java/ar/edu/utn/frc/tup/piii/engine` → sin resultados
- [ ] Los 13 test scenarios de la tabla anterior existen como métodos nombrados
- [ ] `GameEngine.applyAction` lanza `InvalidTurnException` para jugador incorrecto y juego terminado
- [ ] Confusión tails: 3 counters al atacante, sin daño al defensor
- [ ] KO de EX: 2 premios al rival
- [ ] Mazo vacío en DRAW: `gameOver = true` inmediato
- [ ] Evolución bloqueada con `turnsInPlay == 0` y en primer turno del primer jugador
- [ ] Primer jugador no puede atacar en su primer turno
- [ ] `GlobalExceptionHandler` no fue modificado en esta fase
