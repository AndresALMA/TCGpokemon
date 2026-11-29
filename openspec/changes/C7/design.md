# Design: C7 — Frontend Lobby, Tablero y WebSocket

## Technical Approach

Replace HTTP polling with STOMP/WS (`@stomp/stompjs` + `sockjs-client`). Rewrite FE types to mirror BE DTOs (discriminated union for `Card`, corrected `PokemonInPlayView`, `TurnFlagsView`). Decompose monolithic `GamePage` into container + 8 presentational sub-components. Click-dominant interaction, action log sidebar, toast overlay. Zod validation at WS boundary.

**Skill resolution**: injected.

## Architecture Decisions

| Decision | Choice | Alternatives | Rationale |
|----------|--------|-------------|-----------|
| WS library | `@stomp/stompjs` + `sockjs-client` | Native WS, RxJS WebSocket | BE uses STOMP broker; canonical JS client. SockJS fallback per BE config. |
| Zod boundary | Parse every WS msg before signal update | Manual if-checks | prog3-fe-u4-angular mandates Zod for external data. Trust boundary. |
| State ownership | Signals in `GamePage` (container only) | Service store (NgRx) | Container/presentational: children receive `@Input()`. Keeps flow simple. |
| Interaction | Click-dominant, HTML5 drag-drop secondary | CDK drag-drop only | Accessibility + simpler code. Click path works always. |
| Action log data | WS events + REST GET on reconnect | Only WS | REST catch-up recovers missed events after reconnect. |

## Data Flow

```
BE STOMP ──→ WebSocketService (Zod validate) ──→ state + events signals
                                                       │
                                                  GamePage (container)
                                               ┌─────────┴─────────┐
                                          Input() signals    Output() events
                                               ↓                    ↑
                                        Sub-components     GameService.POST
```

**Connection lifecycle**: `ngOnInit` → `WebSocketService.connect(gameId)` → STOMP CONNECT (JWT) → 3 subscriptions. On error: `connectionState = 'RECONNECTING'`, exponential backoff 1–30s. After 5 retries: HTTP polling fallback (4s) + toast. `ngOnDestroy` → disconnect.

## File Changes

| File | Action | Purpose |
|------|--------|---------|
| `FE/package.json` | Modify | Add `@stomp/stompjs`, `sockjs-client`, `zod` |
| `game.model.ts` | Rewrite | All types aligned to BE DTOs (Card discriminated union, PokemonInPlayView with nested card, TurnFlagsView, enums) |
| `zod-schemas.ts` (new) | Create | All Zod schemas mirroring BE types for WS boundary |
| `websocket.service.ts` (new) | Create | STOMP lifecycle, reconnection, 3 typed subscriptions |
| `action-log.service.ts` (new) | Create | Event store (max 20), REST catch-up, Spanish descriptions |
| `toast.service.ts` (new) | Create | Signal-driven toast queue, auto-dismiss, max 3 |
| `game.service.ts` | Modify | Add typed `getLog()` return |
| `game-page.ts/.html` | Rewrite | Container only — 50 lines component + 80 lines template |
| `components/game-board/` | Create | Layout grid: opponent field + divider + player field |
| `components/player-field/` | Create | Active Pokémon + bench (5 slots) + hand + prizes + discard |
| `components/pokemon-slot/` | Create | Card image, HP bar (green/yellow/red), energy icons, tool icon, status badges |
| `components/hand/` | Create | Hand cards row, selection state, drag-source |
| `components/discard-pile/` | Create | Stack + count badge + top card face-up + click-to-expand overlay |
| `components/prize-cards/` | Create | 2×3 grid, face-down cards, face-up when taken, remaining count |
| `components/status-badge/` | Create | Single status icon for burned/poisoned/asleep/confused/paralyzed |
| `components/action-log/` | Create | Scrollable sidebar with event entries (1024px+) |
| `components/toast-overlay/` | Create | Stacked top-right notifications, max 3 |
| `turn-banner/` | Create | Turn N, phase, "Tu turno" / "Turno de {name}" |

## Interfaces / Contracts

Types exactly match BE DTOs (see spec §Data Contracts for full schemas). Key changes from current broken types:

| Current (broken) | Correct (BE-driven) |
|-------------------|---------------------|
| `CardView` (flat, no discriminated union) | `Card = PokemonCard | TrainerCard | EnergyCard` (discriminated by `supertype`) |
| `PokemonInPlay` with `cardId`, `name`, `currentHp` (flat fields) | `PokemonInPlayView.card: Card`, `damageCounters` (not `currentHp`), `attachedEnergies`, `attachedTool`, `statusConditions`, `turnsInPlay` |
| `TurnFlags` with `hasAttacked`, `hasRetreated`, `hasPlayedSupporter` | `TurnFlagsView`: `usedSupporterThisTurn`, `attachedEnergyThisTurn`, `retreatUsedThisTurn`, `hasPlayedFirstTurn` |
| `TurnPhase 'END'` | `TurnPhase 'BETWEEN_TURNS'` |
| `GameStatus` missing `'SETUP'` | `GameStatus: 'WAITING' | 'SETUP' | 'ACTIVE' | 'FINISHED'` |
| All `any` in `getLog()` | Typed `Observable<GameEvent[]>` |

Zod schemas (in `zod-schemas.ts`): `PokemonCardSchema`, `TrainerCardSchema`, `EnergyCardSchema` → `CardSchema` (discriminatedUnion), `StatusEffectSetSchema`, `PokemonInPlayViewSchema`, `TurnFlagsViewSchema`, `PlayerViewSchema`, `GameStateViewSchema`, 13 `GameEvent` variant schemas → `GameEventSchema`.

### Component contracts

| Component | `@Input()` | `@Output()` |
|-----------|-----------|-------------|
| `GameBoardComponent` | `myPlayer`, `opponent`, `isMyTurn`, `selectedAction`, `selectedHandIndex` | `playToBench`, `playToActive`, `attachEnergy`, `evolve`, `attack` |
| `PlayerFieldComponent` | `player`, `isOwn`, `isMyTurn`, `selectedAction` | `slotClick`, `handCardClick` |
| `PokemonSlotComponent` | `pokemon: PokemonInPlayView`, `isActive`, `isHighlighted` | `click`, `drop` |
| `HandComponent` | `hand: Card[]`, `isMyTurn`, `selectedIndex` | `cardClick`, `cardDrag` |

## Interaction Design

**Click path**: hand card click → `selectedHandIndex` set → valid targets highlighted (`ring-2 ring-green-400`) → target click → dispatches `GameAction`.

**Drag-drop**: `HandComponent` cards `draggable` → `dragstart` with `handIndex` in `DataTransfer` → `PokemonSlotComponent` handles `dragover`/`drop` → same callback as click.

**Evolution**: Select evolution card → `selectedAction = 'EVOLVE'` → valid targets = own Pokémon whose `evolvesFrom` matches card name → click target → `EVOLVE` action.

**Retreat**: Action panel "Retreat" button → if `retreatUsedThisTurn` false → highlight bench → click target → `RETREAT` action.

**Target highlighting**: `computed(() => validTargets())` returns boolean map → apply `[class.ring-2]="isHighlighted()"`.

## Testing Strategy

| Layer | What | Approach |
|-------|------|----------|
| Unit | Zod schemas — all 13 event types + Card variants | Jasmine: `zod.parse` valid JSON, assert rejects malformed |
| Unit | `WebSocketService` — connection states, reconnect backoff | Mock `@stomp/stompjs` Client, verify signal transitions |
| Unit | `ToastService` — push, dismiss, auto-dismiss, max stack | Pure signal assertions |
| Unit | `ActionLogService` — push max 20, REST catch-up | Mock `GameService.getLog()` |

## Implementation Order

1. **C7-B**: `game.model.ts` rewrite + `zod-schemas.ts` (no deps)
2. **C7-A**: npm deps + `WebSocketService` + `GameService.getLog()` typing (depends on 1)
3. **C7-B + C7-A union**: Replace polling with WS; decompose `GamePage` into sub-components (depends on 1+2)
4. **C7-D**: `ToastService` + `ActionLogService` + components (depends on 3 for WS events)
5. **C7-C**: Interaction system — click path, then drag-drop, evolution/retreat UI (depends on 3 for component tree)

## Open Questions

None.

## Migration

`npm install @stomp/stompjs sockjs-client zod`. No BE changes needed. HTTP polling removed atomically with C7 merge.
