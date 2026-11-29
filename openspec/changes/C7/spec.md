# C7 — Specs: Frontend Lobby, Tablero y WebSocket

## C7-A: WebSocket Client

### Functional Requirements

#### FR-A1: STOMP Connection Lifecycle
The system MUST establish a STOMP-over-WebSocket connection when the player enters a game and MUST terminate it when leaving the game page.

- **Endpoint**: `ws://{host}/ws` (SockJS fallback enabled)
- **Headers**: `Authorization: Bearer {jwt}` on CONNECT
- **Heartbeat**: every 10s (outgoing), 10s (incoming)

#### FR-A2: Typed Subscriptions
The system MUST subscribe to three STOMP destinations per game session:
1. `/topic/game/{gameId}/state` — receives `GameStateView` snapshots
2. `/topic/game/{gameId}/events` — receives `GameEvent` notifications
3. `/user/queue/errors` — receives private error messages

#### FR-A3: Zod Validation at WS Boundary
Every incoming WS message MUST be validated against a Zod schema before being set on any signal. Invalid messages MUST be discarded and logged at `warn` level.

#### FR-A4: Automatic Reconnection
If the WS connection drops, the system MUST attempt reconnection with exponential backoff (1s, 2s, 4s, 8s, max 30s). A `connectionState` signal MUST expose `'CONNECTED' | 'RECONNECTING' | 'DISCONNECTED'`.

### Non-Functional Requirements

#### NF-A1: State Latency
State updates via WS MUST arrive within 500ms of the BE action completing (excluding network latency).

#### NF-A2: Fallback to HTTP Polling
If WS fails to connect after 5 retries, the system SHOULD fall back to HTTP polling at 4s interval and SHOULD emit a toast "Conexión en tiempo real no disponible".

### Scenarios

#### Scenario A1: "Player connects to game"
- GIVEN the player has navigated to `/game/{id}`
- WHEN the `GamePage` initializes
- THEN a STOMP connection is opened to `/ws`
- AND subscriptions are established for state, events, and errors
- AND `connectionState` signal is set to `'CONNECTED'`

#### Scenario A2: "Player disconnects and reconnects"
- GIVEN the player is connected to a game via WS
- WHEN the connection drops (network interruption)
- THEN `connectionState` transitions to `'RECONNECTING'`
- AND the UI shows a "Reconectando..." overlay
- AND after reconnection, subscriptions are re-established automatically
- AND a fresh `GameStateView` is fetched to reconcile missed events

#### Scenario A3: "Server pushes state update"
- GIVEN the player is subscribed to `/topic/game/{id}/state`
- WHEN the BE publishes a `GameStateView` after an action
- THEN the message is parsed and validated via `GameStateViewSchema`
- AND `state` signal is updated with the validated data
- AND `loading` is set to `false`
- AND the title reflects the current turn

#### Scenario A4: "Server sends game event"
- GIVEN the player is subscribed to `/topic/game/{id}/events`
- WHEN the BE publishes a `GameEvent` (e.g., `CardPlayedEvent`)
- THEN the message is parsed via the `GameEvent` discriminated union schema
- AND the event is pushed to the `events` signal
- AND the action-log service stores it for display

#### Scenario A5: "Server sends error to private queue"
- GIVEN the player is subscribed to `/user/queue/errors`
- WHEN the BE rejects an action (e.g., invalid target)
- THEN the error message is parsed and displayed as a toast notification
- AND the game state remains unchanged (no optimistic updates)

---

## C7-B: Game Board & Type Fix

### Functional Requirements

#### FR-B1: FE Types Match BE DTOs
The FE type definitions in `game.model.ts` MUST be rewritten to mirror the BE Java DTOs exactly. The following types MUST be added/modified:

| BE Type | FE Equivalent | Key Fields |
|---------|--------------|------------|
| `Card` (abstract) | `Card` (discriminated union base) | id, name, supertype, rarity, setName, setCode, artist, imageUrl |
| `PokemonCard` | `PokemonCard` | hp, types, evolvesFrom, subtypes, retreatCost, weaknesses, resistances, abilities, attacks, stage, ex |
| `TrainerCard` | `TrainerCard` | subtypes, rules, trainerType |
| `EnergyCard` | `EnergyCard` | subtypes, rules, energyType |
| `StatusEffectSet` | `StatusEffectSet` | burned, poisoned, exclusiveCondition, exclusiveConditionAppliedTurn |
| `PokemonInPlayView` | `PokemonInPlayView` | card (Card), hp, damageCounters, attachedEnergies, attachedTool, statusConditions, turnsInPlay |
| `TurnFlagsView` | `TurnFlagsView` | usedSupporterThisTurn, attachedEnergyThisTurn, retreatUsedThisTurn, hasPlayedFirstTurn |
| `PlayerView` | `PlayerView` | playerId, playerName, firstPlayer, handCount, hand, deckCount, prizeCount, discardPile, active, bench, turnFlags |
| `GameStateView` | `GameStateView` | gameId, status, turnPhase, turn, currentPlayerId, gameOver, winnerId, viewerId, stadium, player1, player2 |

#### FR-B2: Board Component Decomposition
The monolithic `GamePage` MUST be split into a container + presentational components:

| Component | Responsibility | Selector |
|-----------|---------------|----------|
| `GamePage` (container) | Services, signals, action dispatch | `app-game-page` |
| `GameBoardComponent` | Layout grid for both player fields | `app-game-board` |
| `PlayerFieldComponent` | Active + bench + hand + prizes + discard for one player | `app-player-field` |
| `PokemonSlotComponent` | Single Pokémon slot (card image, HP bar, energies, status, tool) | `app-pokemon-slot` |
| `HandComponent` | Hand cards row with selection state | `app-hand` |
| `DiscardPileComponent` | Discard pile as stack with count + top card preview | `app-discard-pile` |
| `PrizeCardsComponent` | Prize cards as face-down grid, face-up when taken | `app-prize-cards` |
| `StatusBadgeComponent` | Single status condition icon/badge | `app-status-badge` |

#### FR-B3: Discard Pile Rendering
The discard pile MUST show:
- A stack of cards with the top card face-up (showing name + image)
- A count badge: "N cartas"
- Click to expand into a full list overlay

#### FR-B4: Prize Cards Rendering
Prize cards MUST render as a 2×3 grid:
- Face-down cards: card-back image
- Face-up cards (taken by opponent): actual card front
- Count label: "Premios restantes: N"

#### FR-B5: Pokémon Slot Rendering
Each `PokemonSlotComponent` MUST display:
- Pokémon card image
- HP bar (green/yellow/red based on remaining HP)
- Attached energies as small icons below the card
- Attached tool as a small icon (if present)
- Status condition badges (burned, poisoned, asleep, confused, paralyzed)
- Damage counter label: "N / HP"

#### FR-B6: Turn Banner
A turn banner MUST show:
- Current turn number
- Current phase (DRAW / MAIN / ATTACK / BETWEEN_TURNS)
- Whose turn it is ("Tu turno" / "Turno de {opponent}")
- "¡Juego terminado!" when `gameOver` is true, with winner name

### Non-Functional Requirements

#### NF-B1: Type Safety
All FE types MUST use `interface` for object shapes and `type` for unions. The `any` type MUST NOT appear; use `unknown` where type is uncertain.

#### NF-B2: Nullable Field Handling
All nullable fields (marked by `?` in Java or annotated `@Nullable`) MUST be typed as `T | null` in TypeScript. Templates MUST handle `null` with `@if` checks.

### Scenarios

#### Scenario B1: "Game board loads with full state"
- GIVEN the player is in an active game
- WHEN a `GameStateView` is received via WS
- THEN both player fields render with active, bench, discard, prizes, and hand
- AND opponent's hand shows only `handCount` (no card faces)
- AND the turn banner shows the current turn and phase

#### Scenario B2: "Discard pile shows cards"
- GIVEN there are 3 cards in the player's discard pile
- WHEN the player field renders
- THEN the discard pile shows a stack icon with "3" badge
- AND the top card's image is visible
- WHEN the player clicks the discard pile
- THEN a modal/overlay opens listing all 3 cards

#### Scenario B3: "Pokémon shows attached energies"
- GIVEN the active Pokémon has 2 Energy cards attached
- WHEN the PokemonSlot renders
- THEN two energy icons appear below the card image
- AND each icon shows the energy type (Fire, Water, etc.)

#### Scenario B4: "Pokémon shows special conditions"
- GIVEN the active Pokémon is Burned and Asleep
- WHEN the PokemonSlot renders
- THEN a burned icon and an asleep icon appear as badges
- AND the status condition tooltip shows the name

#### Scenario B5: "Prizes render as facedown/faceup cards"
- GIVEN the player has 6 prize cards remaining
- WHEN the prize grid renders
- THEN 6 face-down cards are shown in a 2×3 grid
- WHEN the opponent takes 2 prizes
- THEN those 2 slots show as empty/face-up with a taken indicator

---

## C7-C: Interactions

### Functional Requirements

#### FR-C1: Play Basic Pokémon from Hand
The player MUST be able to play a Basic Pokémon from hand to either:
- The active position (if empty)
- The bench (if active is occupied and bench has room)

Both drag-drop and click paths MUST work:
- **Click path**: select hand card → action selector → click target (active or bench slot)
- **Drag-drop path**: drag hand card onto a bench/active slot

#### FR-C2: Attach Energy from Hand
The player MUST be able to attach an Energy card from hand to any of their Pokémon (active or bench).

- **Click path**: select Energy in hand → click target Pokémon slot
- **Drag-drop path**: drag Energy card onto target Pokémon

#### FR-C3: Evolve Pokémon
The player MUST be able to evolve a Pokémon by selecting an evolution card from hand and targeting the matching Pokémon on their field.

- Valid only if: evolution matches the name in `evolvesFrom`, the stage is correct (Basic→Stage1, Stage1→Stage2)
- **Click path**: select evolution in hand → click target Pokémon
- The `EVOLVE` action requires `handIndex` and `targetBenchIndex` (-1 for active)

#### FR-C4: Retreat Active Pokémon
The player MUST be able to retreat the active Pokémon by:
1. Clicking a "Retreat" button in the action panel
2. Selecting a bench Pokémon to switch with

- Valid only if `retreatUsedThisTurn` is `false`
- Valid only if enough energy is attached (matching retreat cost)
- **Action**: `{ type: 'RETREAT', playerId, fromBenchIndex }`

#### FR-C5: Attack with Target Selection
When an attack requires target selection (damage to bench), the player MUST:
1. Click the attack button from the Pokémon's attack list
2. If the attack targets a single defender → sent immediately
3. If the attack requires bench selection → highlight valid bench targets → player clicks one

#### FR-C6: Valid-Target Highlighting
When a card or action is selected, valid drop/click targets MUST be visually highlighted with a green border/glow. Invalid targets MUST remain unhighlighted.

#### FR-C7: Invalid Action Feedback
When the player attempts an invalid action (e.g., evolving without matching base), the system MUST:
1. NOT change the game state
2. Show an error toast with a descriptive message in Spanish
3. Clear any selection state

### Scenarios

#### Scenario C1: "Player plays Basic from hand to bench"
- GIVEN the player has a Basic Pokémon card in hand and an active Pokémon
- WHEN the player clicks the card in hand
- THEN valid targets (bench slots) are highlighted
- AND the action message says "Seleccioná dónde poner a {name}: banca"
- WHEN the player clicks an empty bench slot
- THEN the system sends `PLAY_BASIC` action
- AND the UI updates with the new bench Pokémon

#### Scenario C2: "Player attaches Energy from hand to Pokémon"
- GIVEN the player has an Energy card in hand and 2 Pokémon on the field
- WHEN the player drags the Energy card onto the active Pokémon
- THEN the system sends `ATTACH_ENERGY` with `targetBenchIndex: -1`
- AND the energy appears attached to the active Pokémon

#### Scenario C3: "Player evolves Pokémon"
- GIVEN the player has a Stage 1 evolution in hand matching a benched Basic Pokémon
- WHEN the player selects the evolution card and clicks the target bench slot
- THEN the system sends `EVOLVE` action
- AND the Pokémon slot updates to show the evolved card

#### Scenario C4: "Player retreats active Pokémon"
- GIVEN the active Pokémon has 2 energy attached (retreat cost 1)
- WHEN the player clicks "Retreat" and selects bench slot index 0
- THEN the system sends `RETREAT` action with `fromBenchIndex: 0`
- AND the active and bench Pokémon swap positions
- AND `retreatUsedThisTurn` becomes `true`

#### Scenario C5: "Player attacks with target selection"
- GIVEN it is the player's turn and they are in ATTACK phase
- WHEN the player clicks an attack
- THEN the system sends `ATTACK` with the attack index
- AND the opponent's active Pokémon shows updated damage counters

#### Scenario C6: "Invalid action shows feedback, no state change"
- GIVEN the player has no Basic Pokémon in hand
- WHEN the player tries to drag a Trainer card onto a bench slot
- THEN an error toast appears: "Solo Pokémon Básico puede jugarse a la banca"
- AND the game state does not change
- AND selection is cleared

---

## C7-D: Feedback & Polish

### Functional Requirements

#### FR-D1: Action Log Panel
The action log MUST display the last 20 game events in chronological order, showing:
- Event icon based on type (card played, attack, energy, etc.)
- Description in Spanish (e.g., "Jugador 1 jugó a Pikachu")
- Turn number prefix ("Turno 3:")

The log MUST be scrollable and pinned to the right side of the board at 1024px+.

#### FR-D2: Action Log Data Source
The action log MUST:
1. Receive live events from the WS `/events` subscription
2. On reconnect, fetch missing events via `GET /api/games/{id}/log`
3. Maintain an in-memory signal-driven array of `{ turn, description, type, timestamp }`

#### FR-D3: Toast Notifications
A toast overlay MUST display non-blocking notifications for:
- Turn start ("Es tu turno")
- Attack executed ("{attackName} causó {damage} de daño")
- Pokémon KO'd ("¡{name} fue debilitado!")
- Game over ("{winner} ganó la partida")
- Error / invalid action (descriptive message)
- Reconnecting / connection lost

Toasts MUST:
- Auto-dismiss after 4 seconds (except errors: 6 seconds)
- Stack vertically (max 3 visible)
- Be dismissible by clicking

#### FR-D4: Responsive Layout (1024px+)
At 1024px width and above, the layout MUST:
- Show the game board (two player fields stacked vertically or side-by-side)
- Show the action log panel as a fixed sidebar (right, ~320px)
- Show the toast overlay in the top-right corner
- Have NO horizontal scrollbar on the board area
- Overflow scroll only in the action log

### Scenarios

#### Scenario D1: "Action log shows recent events"
- GIVEN a game has been running for 5 turns
- WHEN the player views the game page
- THEN the action log panel shows all events from turn 1 to current turn
- AND the most recent event is at the bottom
- AND the log is scrollable up to 20 entries

#### Scenario D2: "Toast appears on KO"
- GIVEN an opponent's Pokémon is knocked out
- WHEN the BE sends a `KnockoutEvent`
- THEN a toast appears: "¡{name} fue debilitado!" for 4 seconds
- AND the action log records the KO event

#### Scenario D3: "Layout works at 1024px width"
- GIVEN the viewport is exactly 1024px wide
- WHEN the game page renders
- THEN all board elements are fully visible (no horizontal overflow)
- AND the action log sidebar is visible on the right
- AND the toast notifications appear in the top-right corner without overlapping the board

---

## Data Contracts

### Zod Schemas at WS Boundary

#### GameStateViewSchema

```typescript
const GameStateViewSchema = z.object({
  gameId: z.string(),
  status: z.enum(['WAITING', 'SETUP', 'ACTIVE', 'FINISHED']),
  turnPhase: z.enum(['DRAW', 'MAIN', 'ATTACK', 'BETWEEN_TURNS']),
  turn: z.number().int().nonnegative(),
  currentPlayerId: z.string(),
  gameOver: z.boolean(),
  winnerId: z.string().nullable(),
  viewerId: z.string(),
  stadium: TrainerCardSchema.nullable(),
  player1: PlayerViewSchema,
  player2: PlayerViewSchema,
});
```

#### PlayerViewSchema

```typescript
const PlayerViewSchema = z.object({
  playerId: z.string(),
  playerName: z.string(),
  firstPlayer: z.boolean(),
  handCount: z.number().int().nonnegative(),
  hand: z.array(CardSchema).nullable(),
  deckCount: z.number().int().nonnegative(),
  prizeCount: z.number().int().nonnegative(),
  discardPile: z.array(CardSchema),
  active: PokemonInPlayViewSchema.nullable(),
  bench: z.array(PokemonInPlayViewSchema),
  turnFlags: TurnFlagsViewSchema,
});
```

#### PokemonInPlayViewSchema

```typescript
const PokemonInPlayViewSchema = z.object({
  card: PokemonCardSchema,  // BE uses Card but in play it's always a PokemonCard
  hp: z.number().int().nonnegative().nullable(),
  damageCounters: z.number().int().nonnegative(),
  attachedEnergies: z.array(CardSchema),  // EnergyCard instances
  attachedTool: TrainerCardSchema.nullable(),
  statusConditions: StatusEffectSetSchema,
  turnsInPlay: z.number().int().nonnegative(),
});
```

#### TurnFlagsViewSchema

```typescript
const TurnFlagsViewSchema = z.object({
  usedSupporterThisTurn: z.boolean(),
  attachedEnergyThisTurn: z.boolean(),
  retreatUsedThisTurn: z.boolean(),
  hasPlayedFirstTurn: z.boolean(),
});
```

#### Card Discriminated Union

```typescript
const CardSchema: z.ZodType<Card> = z.discriminatedUnion('supertype', [
  PokemonCardSchema,
  TrainerCardSchema,
  EnergyCardSchema,
]);

const PokemonCardSchema = z.object({
  id: z.string(),
  name: z.string(),
  supertype: z.literal('Pokémon'),
  rarity: z.string(),
  setName: z.string(),
  setCode: z.string(),
  artist: z.string(),
  imageUrl: z.string(),
  hp: z.number().int().nonnegative().nullable(),
  types: z.array(z.string()),
  evolvesFrom: z.string(),
  subtypes: z.array(z.string()),
  retreatCost: z.array(z.string()),
  weaknesses: z.array(WeaknessResistanceSchema),
  resistances: z.array(WeaknessResistanceSchema),
  abilities: z.array(AbilitySchema),
  attacks: z.array(AttackSchema),
  stage: z.enum(['BASIC', 'STAGE_1', 'STAGE_2', 'MEGA']).nullable(),
  ex: z.boolean(),
});

const TrainerCardSchema = z.object({
  id: z.string(),
  name: z.string(),
  supertype: z.literal('Trainer'),
  rarity: z.string(),
  setName: z.string(),
  setCode: z.string(),
  artist: z.string(),
  imageUrl: z.string(),
  subtypes: z.array(z.string()),
  rules: z.array(z.string()),
  trainerType: z.enum(['ITEM', 'ITEM_ACE_SPEC', 'SUPPORTER', 'STADIUM', 'POKEMON_TOOL']).nullable(),
});

const EnergyCardSchema = z.object({
  id: z.string(),
  name: z.string(),
  supertype: z.literal('Energy'),
  rarity: z.string(),
  setName: z.string(),
  setCode: z.string(),
  artist: z.string(),
  imageUrl: z.string(),
  subtypes: z.array(z.string()),
  rules: z.array(z.string()),
  energyType: z.enum(['BASIC', 'SPECIAL']).nullable(),
});

const StatusEffectSetSchema = z.object({
  burned: z.boolean(),
  poisoned: z.boolean(),
  exclusiveCondition: z.enum(['ASLEEP', 'CONFUSED', 'PARALYZED']).nullable(),
  exclusiveConditionAppliedTurn: z.number().int().nonnegative().nullable(),
});

const AttackSchema = z.object({
  name: z.string(),
  damage: z.string(),
  cost: z.array(z.string()),
  text: z.string(),
});

const WeaknessResistanceSchema = z.object({
  type: z.string(),
  value: z.string(),
});

const AbilitySchema = z.object({
  name: z.string(),
  text: z.string(),
  type: z.string(),
});
```

### GameEvent Discriminated Union

```typescript
type GameEventType =
  | 'CARD_PLAYED'
  | 'ENERGY_ATTACHED'
  | 'EVOLVED'
  | 'ATTACKED'
  | 'DAMAGE_DEALT'
  | 'KNOCKOUT'
  | 'PRIZE_TAKEN'
  | 'STATUS_APPLIED'
  | 'TURN_ENDED'
  | 'GAME_FINISHED'
  | 'MULLIGAN_DECLARED'
  | 'OPPONENT_DREW_EXTRA_CARD'
  | 'SUDDEN_DEATH_STARTED';

const GameEventSchema = z.discriminatedUnion('type', [
  z.object({
    type: z.literal('CARD_PLAYED'),
    gameId: z.string(),
    playerId: z.string(),
    turn: z.number().int().nonnegative(),
    timestamp: z.string().datetime(),
    cardId: z.string(),
    cardName: z.string(),
  }),
  z.object({
    type: z.literal('ENERGY_ATTACHED'),
    gameId: z.string(),
    playerId: z.string(),
    turn: z.number().int().nonnegative(),
    timestamp: z.string().datetime(),
    energyCardId: z.string(),
    targetPokemonId: z.string(),
  }),
  z.object({
    type: z.literal('EVOLVED'),
    gameId: z.string(),
    playerId: z.string(),
    turn: z.number().int().nonnegative(),
    timestamp: z.string().datetime(),
    fromCardId: z.string(),
    toCardId: z.string(),
  }),
  z.object({
    type: z.literal('ATTACKED'),
    gameId: z.string(),
    playerId: z.string(),
    turn: z.number().int().nonnegative(),
    timestamp: z.string().datetime(),
    attackerCardId: z.string(),
    attackName: z.string(),
    defenderCardId: z.string(),
  }),
  z.object({
    type: z.literal('DAMAGE_DEALT'),
    gameId: z.string(),
    playerId: z.string(),
    turn: z.number().int().nonnegative(),
    timestamp: z.string().datetime(),
    targetCardId: z.string(),
    damageAmount: z.number().int().nonnegative(),
    totalDamageCounters: z.number().int().nonnegative(),
  }),
  z.object({
    type: z.literal('KNOCKOUT'),
    gameId: z.string(),
    playerId: z.string(),
    turn: z.number().int().nonnegative(),
    timestamp: z.string().datetime(),
    knockedOutCardId: z.string(),
    prizesAwarded: z.number().int().positive(),
  }),
  z.object({
    type: z.literal('PRIZE_TAKEN'),
    gameId: z.string(),
    playerId: z.string(),
    turn: z.number().int().nonnegative(),
    timestamp: z.string().datetime(),
    prizesTaken: z.number().int().positive(),
    prizesRemaining: z.number().int().nonnegative(),
  }),
  z.object({
    type: z.literal('STATUS_APPLIED'),
    gameId: z.string(),
    playerId: z.string(),
    turn: z.number().int().nonnegative(),
    timestamp: z.string().datetime(),
    targetCardId: z.string(),
    statusName: z.string(),
  }),
  z.object({
    type: z.literal('TURN_ENDED'),
    gameId: z.string(),
    playerId: z.string(),
    turn: z.number().int().nonnegative(),
    timestamp: z.string().datetime(),
    nextPlayerId: z.string(),
  }),
  z.object({
    type: z.literal('GAME_FINISHED'),
    gameId: z.string(),
    playerId: z.string(),
    turn: z.number().int().nonnegative(),
    timestamp: z.string().datetime(),
    winnerId: z.string(),
    reason: z.string(),
  }),
  z.object({
    type: z.literal('MULLIGAN_DECLARED'),
    gameId: z.string(),
    playerId: z.string(),
    turn: z.number().int().nonnegative(),
    timestamp: z.string().datetime(),
    mulliganCount: z.number().int().nonnegative(),
  }),
  z.object({
    type: z.literal('OPPONENT_DREW_EXTRA_CARD'),
    gameId: z.string(),
    playerId: z.string(),
    turn: z.number().int().nonnegative(),
    timestamp: z.string().datetime(),
    extraCardsDrawn: z.number().int().positive(),
  }),
  z.object({
    type: z.literal('SUDDEN_DEATH_STARTED'),
    gameId: z.string(),
    playerId: z.string(),
    turn: z.number().int().nonnegative(),
    timestamp: z.string().datetime(),
  }),
]);

type GameEvent = z.infer<typeof GameEventSchema>;
```

### Java → TS Event Mapping

| Java Record | TS `type` Discriminator | Key Fields |
|---|---|---|
| `CardPlayedEvent` | `CARD_PLAYED` | cardId, cardName |
| `EnergyAttachedEvent` | `ENERGY_ATTACHED` | energyCardId, targetPokemonId |
| `EvolvedEvent` | `EVOLVED` | fromCardId, toCardId |
| `AttackedEvent` | `ATTACKED` | attackerCardId, attackName, defenderCardId |
| `DamageDealtEvent` | `DAMAGE_DEALT` | targetCardId, damageAmount, totalDamageCounters |
| `KnockoutEvent` | `KNOCKOUT` | knockedOutCardId, prizesAwarded |
| `PrizeTakenEvent` | `PRIZE_TAKEN` | prizesTaken, prizesRemaining |
| `StatusAppliedEvent` | `STATUS_APPLIED` | targetCardId, statusName |
| `TurnEndedEvent` | `TURN_ENDED` | nextPlayerId |
| `GameFinishedEvent` | `GAME_FINISHED` | winnerId, reason |
| `MulliganDeclaredEvent` | `MULLIGAN_DECLARED` | mulliganCount |
| `OpponentDrewExtraCardEvent` | `OPPONENT_DREW_EXTRA_CARD` | extraCardsDrawn |
| `SuddenDeathStartedEvent` | `SUDDEN_DEATH_STARTED` | (none beyond common fields) |

All events share common base fields: `gameId`, `playerId`, `turn`, `timestamp` (ISO-8601 `Instant`).

---

## Acceptance Criteria

The following conditions MUST be met for C7 to be approved:

- [ ] **AC1**: STOMP connection establishes, and `connectionState` signal reflects `'CONNECTED'` within 2 seconds of entering a game
- [ ] **AC2**: State updates arrive via WS (confirmed by disabling HTTP polling and observing board changes after actions)
- [ ] **AC3**: WS reconnection triggers overlay and recovers within 30s after network drop
- [ ] **AC4**: All FE types in `game.model.ts` match the BE DTOs (fields, types, nullability) — verified by diff against `GameStateView.java`, `PlayerView.java`, `PokemonInPlayView.java`, `TurnFlagsView.java`
- [ ] **AC5**: `GamePage` renders the board with PlayerField, Hand, DiscardPile, PrizeCards, PokemonSlot sub-components — no monolithic template
- [ ] **AC6**: Discard pile shows count and top card preview; click expands to full list
- [ ] **AC7**: Prize cards render as 2×3 grid with face-down/face-up distinction
- [ ] **AC8**: Pokémon slot shows HP bar, energy icons, tool icon, and status badges — verified against a Pokémon with all conditions
- [ ] **AC9**: Play-basic click path works: select Basic card → click bench slot → Pokémon appears
- [ ] **AC10**: Attach-energy click path works: select Energy card → click Pokémon → energy appears attached
- [ ] **AC11**: Invalid action (e.g., evolve without matching base) shows error toast, does NOT change state
- [ ] **AC12**: Action log panel renders with scrollable event list; at least 5 distinct event types produce readable log entries
- [ ] **AC13**: Toast fires on: turn start, attack, KO, game-over, invalid action
- [ ] **AC14**: Layout at 1024px width: no horizontal scroll, action log visible on right, board fully contained
- [ ] **AC15**: All 13 GameEvent types have corresponding TS Zod schemas — verified by unit test that parses sample JSON for each type
- [ ] **AC16**: Zod validation rejects malformed WS messages (missing fields, wrong types) and logs at `warn` level — verified by unit test
