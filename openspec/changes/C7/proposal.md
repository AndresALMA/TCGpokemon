# Proposal: C7 — Frontend Lobby, Tablero y WebSocket

## Intent

Replace HTTP polling with STOMP/WS, fix FE model types to match BE DTOs, decompose the monolithic game page into maintainable sub-components, and add missing UI (discard, prizes, energies, status conditions, action log, toasts) for a functional PTCG board.

## Scope

### In Scope
- **C7-A**: STOMP WebSocket client, typed event models, WS subscriptions replacing polling
- **C7-B**: Correct BE→FE type alignment, board sub-components, discard/prizes/energies/status/tool rendering
- **C7-C**: Drag-drop (hand→bench/Pokémon), evolution & retreat UI, valid-target highlights, click-dominant alternative
- **C7-D**: Action log panel, toast notifications, responsive layout (1024px+)

### Out of Scope
- Animations beyond status rotation / subtle transitions
- Sound effects
- Spectator mode (BE supports it, FE defers)
- Mobile (<1024px) layout
- Undo / history scrubber
- Tournament/ladder UI
- PWA / offline support

## Capabilities

### New Capabilities
- `websocket-client`: STOMP connection lifecycle, typed event subscriptions, reconnection
- `game-board`: Component decomposition of the game page
- `game-interactions`: Drag-drop, evolution, retreat, target highlighting
- `action-log`: Scrollable log pane consuming REST + WS events
- `toast-notifications`: Non-blocking event-driven toast overlay

### Modified Capabilities
- None — all above are new; existing game-page will be replaced.

## Approach

| Sub-area | Approach |
|----------|----------|
| **C7-A** | `@stomp/stompjs` + `sockjs-client` in new `WebSocketService`. Connect at game entry; subscribe `state/{playerId}` for state, `/events` for events, `/user/queue/errors` for errors. Type all 13 event records as discriminated union. Replace `interval(4000)` with WS signal updates. |
| **C7-B** | Rewrite FE types to mirror BE: `Card` (abstract→discriminated union `PokemonCard | TrainerCard | EnergyCard`), `PokemonInPlay.card` as `Card` not flat fields, `TurnFlagsView` matching BE names. Break `GamePage` into container + presentational: `GameBoardComponent`, `PlayerFieldComponent`, `PokemonSlotComponent`, `HandComponent`, `DiscardPileComponent`, `PrizeCardsComponent`, `StatusBadgeComponent`. |
| **C7-C** | HTML5 drag-drop API with `@angular/cdk/drag-drop` optional fallback. Click-main paths (`selectHandCard` already exists) stay as primary for accessibility. Evolution modal on right-click/long-press. Retreat via action panel button. |
| **C7-D** | `ActionLogService` caching WS events + REST GET on reconnect. `ToastService` as singleton signal-driven overlay. Tailwind responsive grid adapting from single-column to two-column at 1024px breakpoint. |

### Data Flow

```
BE STOMP ──→ WebSocketService ──→ GamePage (container)
                                       │
                              ┌────────┴────────┐
                              │   signals        │
                              │   (state, events)│
                              └────────┬────────┘
                     ┌──────────────────┼──────────────────┐
                     │                  │                  │
              PlayerField         HandComponent     ActionLog
            (active+bench)      (hand cards)       (events)
```

### Key Decisions

- **Zod validation at WS boundary**: parse every incoming WS message with Zod schemas mirroring BE DTOs before feeding to signals. Acts as trust boundary per prog3-fe-u4-angular rules.
- **Discriminated union for GameEvent**: `type` discriminator maps to 13 TS types, union narrowed via `switch`.
- **Container/Presentational**: only `GamePage` accesses services; children receive `@Input({required: true})` signals/values and emit `@Output()` events.
- **No drag-drop library**: HTML5 native + `@angular/cdk` only; avoids extra deps for a single-page interaction.

## Affected Areas

| Area | Impact | Description |
|------|--------|-------------|
| `FE/src/app/shared/models/game.model.ts` | Modified | Rewrite all types to match BE DTOs |
| `FE/src/app/core/services/game.service.ts` | Modified | Add WS methods alongside HTTP fallbacks |
| `FE/src/app/core/services/` | New | `websocket.service.ts`, `toast.service.ts`, `action-log.service.ts` |
| `FE/src/app/features/game/pages/game-page/` | Modified | Container-only, 30% code |
| `FE/src/app/features/game/components/` | New | 6-8 presentational components |
| `FE/src/app/shared/components/` | New | `status-badge`, `toast-overlay` |
| `package.json` | Modified | Add `@stomp/stompjs` + `sockjs-client` |

## Risks

| Risk | Likelihood | Mitigation |
|------|------------|------------|
| WS heartbeat / reconnect gaps during dev | Med | `WebSocketService` exposes connection state signal; UI shows "Reconnecting..." overlay |
| Drag-drop browser inconsistencies | Low | Click-dominant path always works as fallback |
| Scope creep on status visuals | Med | Status=simple colored badge + icon; deferred if rotation CSS takes >1h |
| FE/BE type drift after new BE deploys | Low | Zod schemas in one file; update schema + types together |

## Rollback Plan

1. Revert `package.json` additions and all new/modified files under `FE/src/app/features/game/` and `FE/src/app/shared/models/`.
2. The old `game-page.ts`/`.html` are preserved in git — restore from commit before C7 branch.
3. HTTP polling still works on BE side — no BE changes, so no BE rollback needed.

## Dependencies

- `@stomp/stompjs` ^7.x + `sockjs-client` ^1.6.x npm packages
- BE must be running with WS enabled (already configured — `WebSocketConfig.java`)

## Success Criteria

- [ ] All 13 GameEvent types typed in TS and deserialized via Zod
- [ ] Game state updates arrive via WS, confirmed by disabling HTTP polling
- [ ] Turn banner updates within 500ms of BE action
- [ ] Discard pile, prizes, energies, status conditions render visible data (not placeholders)
- [ ] Drag-drop AND click paths work for play-basic, attach-energy
- [ ] Action log shows last N actions; toast fires on turn start, attack, KO, game-over
- [ ] Layout reflows cleanly at 1024px width (no overflow, no horizontal scroll on board)
