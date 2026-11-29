# Diagrama de Clases — Pokémon TCG TPI

**Generado:** 2026-06-09  
**Formato:** Mermaid (renderizable en GitHub, Obsidian, GitLab, VS Code con extensión)

---

## 1. Modelo de dominio — Cartas

```mermaid
classDiagram
    class Card {
        <<abstract>>
        +String id
        +String name
        +String supertype
        +String setCode
        +String imageUrl
    }

    class PokemonCard {
        +int hp
        +List~String~ types
        +String evolvesFrom
        +String stage
        +boolean isEX
        +List~Attack~ attacks
        +List~Ability~ abilities
        +List~Weakness~ weaknesses
        +List~Resistance~ resistances
        +List~String~ retreatCost
    }

    class TrainerCard {
        +TrainerType trainerType
    }

    class EnergyCard {
        +EnergyType energyType
    }

    class TrainerType {
        <<enumeration>>
        ITEM
        ITEM_ACE_SPEC
        SUPPORTER
        STADIUM
        POKEMON_TOOL
    }

    class EnergyType {
        <<enumeration>>
        BASIC_FIRE
        BASIC_WATER
        BASIC_GRASS
        BASIC_LIGHTNING
        BASIC_PSYCHIC
        BASIC_FIGHTING
        BASIC_DARKNESS
        BASIC_METAL
        BASIC_FAIRY
        BASIC_DRAGON
        BASIC_COLORLESS
        SPECIAL
    }

    Card <|-- PokemonCard
    Card <|-- TrainerCard
    Card <|-- EnergyCard
    TrainerCard --> TrainerType
    EnergyCard --> EnergyType
```

---

## 2. Estado de la partida

```mermaid
classDiagram
    class GameState {
        +String gameId
        +GameStatus status
        +TurnPhase turnPhase
        +int turn
        +String currentPlayerId
        +PlayerState player1
        +PlayerState player2
        +TrainerCard stadium
        +Long rngSeed
        +boolean gameOver
        +String winnerId
        +PendingDecision pendingDecision
    }

    class PlayerState {
        +String playerId
        +List~Card~ hand
        +List~Card~ deck
        +List~Card~ discardPile
        +List~Card~ prizeCards
        +PokemonInPlay activePokemon
        +List~PokemonInPlay~ bench
        +boolean usedSupporterThisTurn
        +boolean attachedEnergyThisTurn
        +boolean retreatUsedThisTurn
        +boolean isFirstPlayer
    }

    class PokemonInPlay {
        +PokemonCard card
        +List~EnergyCard~ attachedEnergies
        +TrainerCard attachedTool
        +int damageCounters
        +StatusEffectSet statusConditions
        +int turnsInPlay
        +boolean preventAllIncomingDamageNextTurn
        +boolean ignoreResistanceThisTurn
    }

    class StatusEffectSet {
        +boolean burned
        +boolean poisoned
        +ExclusiveStatus exclusiveStatus
    }

    class ExclusiveStatus {
        <<enumeration>>
        NONE
        ASLEEP
        CONFUSED
        PARALYZED
    }

    class GameStatus {
        <<enumeration>>
        WAITING
        SETUP
        ACTIVE
        FINISHED
    }

    class TurnPhase {
        <<enumeration>>
        DRAW
        MAIN
        ATTACK
        BETWEEN_TURNS
    }

    GameState "1" --> "2" PlayerState
    PlayerState "1" --> "0..1" PokemonInPlay : activePokemon
    PlayerState "1" --> "0..5" PokemonInPlay : bench
    PokemonInPlay --> StatusEffectSet
    StatusEffectSet --> ExclusiveStatus
    GameState --> GameStatus
    GameState --> TurnPhase
```

---

## 3. Motor de juego — Fachada y componentes

```mermaid
classDiagram
    class GameEngine {
        <<Facade>>
        +createGame(gameId, p1Id, p2Id, deck1, deck2) GameState
        +applyAction(state, action, publisher) GameState
    }

    class GameSetup {
        +setup(gameId, p1, p2, deck1, deck2) GameState
        -shuffle(deck, seed) List~Card~
        -dealPrizes(player) void
        -mulligan(player, opponent) void
    }

    class TurnManager {
        <<State pattern>>
        +startTurn(state, pub) GameState
        +endTurn(state, pub) GameState
        -processBetweenTurns(state) void
    }

    class TurnPhaseState {
        <<interface>>
        +allowedActions() Set~ActionType~
        +next() TurnPhase
    }

    class DrawPhase {
        +allowedActions() Set~ActionType~
        +next() TurnPhase
    }

    class MainPhase {
        +allowedActions() Set~ActionType~
        +next() TurnPhase
    }

    class AttackPhase {
        +allowedActions() Set~ActionType~
        +next() TurnPhase
    }

    class BetweenTurnsPhase {
        +allowedActions() Set~ActionType~
        +next() TurnPhase
    }

    class ActionDispatcher {
        +dispatch(state, action, pub) GameState
    }

    class RuleValidator {
        +canPlayBasicToBench(state, playerId) void
        +canEvolve(state, playerId, handIdx, benchIdx) void
        +canAttachEnergy(state, playerId) void
        +canUseSupporter(state, playerId) void
        +canRetreat(state, playerId) void
        +canAttack(state, playerId, attackIdx) void
    }

    GameEngine --> GameSetup
    GameEngine --> TurnManager
    GameEngine --> ActionDispatcher
    GameEngine --> RuleValidator
    TurnManager --> TurnPhaseState
    TurnPhaseState <|-- DrawPhase
    TurnPhaseState <|-- MainPhase
    TurnPhaseState <|-- AttackPhase
    TurnPhaseState <|-- BetweenTurnsPhase
```

---

## 4. Pipeline de ataque — Chain of Responsibility

```mermaid
classDiagram
    class AttackPipeline {
        +execute(ctx) void
    }

    class AttackHandler {
        <<interface>>
        +handle(ctx) boolean
    }

    class EnergyRequirementHandler {
        +handle(ctx) boolean
    }

    class ConfusionCheckHandler {
        +handle(ctx) boolean
    }

    class TargetSelectionHandler {
        +handle(ctx) boolean
    }

    class AttackPrerequisiteHandler {
        +handle(ctx) boolean
    }

    class AttackModifierHandler {
        +handle(ctx) boolean
    }

    class DamageCalculationHandler {
        +handle(ctx) boolean
    }

    class PostDamageEffectHandler {
        +handle(ctx) boolean
    }

    class AttackContext {
        +GameState state
        +String attackingPlayerId
        +PokemonInPlay attacker
        +PokemonInPlay defender
        +Attack attack
        +Integer baseDamageOverride
        +Integer bonusDamage
        +Boolean lastCoinResult
        +Integer attackTargetBenchIndex
    }

    AttackPipeline --> AttackHandler : ordered chain
    AttackHandler <|-- EnergyRequirementHandler
    AttackHandler <|-- ConfusionCheckHandler
    AttackHandler <|-- TargetSelectionHandler
    AttackHandler <|-- AttackPrerequisiteHandler
    AttackHandler <|-- AttackModifierHandler
    AttackHandler <|-- DamageCalculationHandler
    AttackHandler <|-- PostDamageEffectHandler
    AttackPipeline --> AttackContext
```

---

## 5. Sistema de efectos — Strategy

```mermaid
classDiagram
    class EffectRegistry {
        -Map attackEffects
        -Map trainerEffects
        -Map abilityEffects
        +registerAttack(cardId, attackName, effect) void
        +forAttack(cardId, attackName) Optional~AttackEffect~
        +forTrainer(cardId) Optional~TrainerEffectStrategy~
    }

    class EffectRegistryFactory {
        <<Factory>>
        +build() EffectRegistry
        -registerG1(r) void
        -registerG2(r) void
        ...
        -registerG18(r) void
    }

    class AttackEffect {
        <<interface>>
        +modifyDamage(ctx) void
        +applyAfterDamage(ctx) void
    }

    class TrainerEffectStrategy {
        <<interface>>
        +apply(ctx) void
    }

    class AbilityStrategy {
        <<interface>>
        +canUse(state) boolean
        +apply(state, pub) void
    }

    class Primitives {
        <<utility>>
        +recoilN(ctx, n) void
        +burn(ctx) void
        +confuse(ctx) void
        +paralyze(ctx) void
        +sleep(ctx) void
        +poison(ctx) void
        +flipNHeads(ctx, n) int
        +ifHeads(ctx, action) void
        +bonusDamageIfNamedPokemonOnBench(ctx, name, bonus) void
        +preventAllDamageOnSelfNextTurn(ctx) void
        +forceOpponentShuffleHandAndDraw(ctx, n) void
        +discardTopOrAttachIfTypedEnergy(ctx, type) void
        +searchDeckForTypedEnergyAndAttachToBenched(ctx, type, idx) void
    }

    EffectRegistryFactory --> EffectRegistry
    EffectRegistry --> AttackEffect
    EffectRegistry --> TrainerEffectStrategy
    EffectRegistry --> AbilityStrategy
    AttackEffect ..> Primitives : uses
```

---

## 6. Acciones del jugador — Sealed Interface

```mermaid
classDiagram
    class PlayerAction {
        <<sealed interface>>
        +String gameId()
        +String playerId()
    }

    class DrawAction {
        +String gameId()
        +String playerId()
    }

    class PlayBasicAction {
        +int handIndex()
        +int benchIndex()
    }

    class EvolveAction {
        +int handIndex()
        +int benchIndex()
    }

    class AttachEnergyAction {
        +int handIndex()
        +int targetBenchIndex()
    }

    class RetreatAction {
        +int replacementBenchIndex()
        +List~Integer~ energyIndicesToDiscard()
    }

    class PlayTrainerAction {
        +int handIndex()
        +int targetBenchIndex()
    }

    class UseAbilityAction {
        +int pokemonBenchIndex()
        +String abilityName()
    }

    class AttackAction {
        +int attackIndex()
        +Integer targetBenchIndex()
        +Integer secondTargetBenchIndex()
    }

    class ResolveSelectionAction {
        +String selectionKey()
        +List~Integer~ selectedIndices()
    }

    class EndTurnAction

    PlayerAction <|-- DrawAction
    PlayerAction <|-- PlayBasicAction
    PlayerAction <|-- EvolveAction
    PlayerAction <|-- AttachEnergyAction
    PlayerAction <|-- RetreatAction
    PlayerAction <|-- PlayTrainerAction
    PlayerAction <|-- UseAbilityAction
    PlayerAction <|-- AttackAction
    PlayerAction <|-- ResolveSelectionAction
    PlayerAction <|-- EndTurnAction
```

---

## 7. Persistencia — Entidades JPA

```mermaid
classDiagram
    class PlayerEntity {
        +Long id
        +String username
        +String passwordHash
        +String email
        +boolean otpVerified
        +int wins
        +int losses
        +int score
    }

    class DeckEntity {
        +Long id
        +String name
        +PlayerEntity player
        +List~DeckCardEntity~ cards
    }

    class DeckCardEntity {
        +Long id
        +DeckEntity deck
        +String cardId
        +int quantity
    }

    class GameEntity {
        +Long id
        +String gameId
        +GameStatus status
        +String player1Id
        +String player2Id
        +String stateSnapshot
        +LocalDateTime createdAt
        +LocalDateTime updatedAt
    }

    class GameActionLogEntity {
        +Long id
        +String gameId
        +int sequence
        +int turn
        +String playerId
        +String actionType
        +String payload
        +String result
        +LocalDateTime timestamp
    }

    PlayerEntity "1" --> "0..*" DeckEntity
    DeckEntity "1" --> "1..*" DeckCardEntity
    GameEntity "1" --> "0..*" GameActionLogEntity : gameId
```

---

## 8. Capa de transporte — WebSocket y REST

```mermaid
classDiagram
    class GameEventPublisher {
        <<interface>>
        +publish(event) void
    }

    class WebSocketGameEventPublisher {
        +publish(event) void
    }

    class GameStateBroadcaster {
        +broadcastState(gameId, state, pub) void
        +broadcastToPlayer(playerId, view) void
    }

    class GameStateSanitizer {
        +sanitize(state, forPlayerId) GameStateView
        -maskHand(hand) List~CardView~
        -maskDeck(deck) int
    }

    class GameCommandServiceImpl {
        +applyAction(gameId, action) GameStateView
        +createGame(req) GameEntity
        +joinGame(gameId, playerId, deckId) GameEntity
    }

    class GameController {
        +POST /games
        +POST /games/{id}/join
        +GET /games/{id}
        +POST /games/{id}/actions
        +GET /games/{id}/log
    }

    GameEventPublisher <|-- WebSocketGameEventPublisher
    GameCommandServiceImpl --> GameStateBroadcaster
    GameCommandServiceImpl --> GameStateSanitizer
    GameStateBroadcaster --> WebSocketGameEventPublisher
    GameController --> GameCommandServiceImpl
```

---

## Notas sobre el diagrama

- **Paquete `engine.*`** no importa ninguna clase de Spring, JPA ni WebSocket — es la invariante principal de la arquitectura.
- **`EffectRegistryFactory`** registra 18 grupos de efectos (G1–G18), cubriendo 329/461 cartas certificadas.
- **`GameStateSanitizer`** asegura que ningún cliente reciba la mano completa del oponente (RNF-05).
- Los tipos sellados (`sealed interface PlayerAction`) garantizan exhaustividad en el `ActionDispatcher` mediante pattern matching.
