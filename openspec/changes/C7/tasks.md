# Tasks: C7 — Frontend Lobby, Tablero y WebSocket

## Review Workload Forecast

| Field | Value |
|-------|-------|
| Estimated changed lines | ~2200 (additions + deletions) |
| 400-line budget risk | High |
| Chained PRs recommended | Yes |
| Suggested split | PR 1 → PR 2 → PR 3 → PR 4 |
| Delivery strategy | ask-on-risk |
| Chain strategy | pending |

Decision needed before apply: Yes
Chained PRs recommended: Yes
Chain strategy: pending
400-line budget risk: High

### Suggested Work Units

| Unit | Goal | Likely PR | Notes |
|------|------|-----------|-------|
| 1 | Types + Zod schemas + schema tests | PR 1 | base=main; no deps |
| 2 | npm + WebSocketService + service tests | PR 2 | depends on PR 1 types |
| 3 | All board presentational components | PR 3 | depends on PR 1 types |
| 4 | GamePage rewrite + interactions + feedback + integration tests | PR 4 | depends on PR 1-3 |

---

## Phase 1: Foundation (Types + Zod)

- [x] 1.1 Rewrite `game.model.ts` — Card discriminated union, PokemonInPlayView, TurnFlagsView, add SETUP status (FR-B1)
- [x] 1.2 Create `zod-schemas.ts` — all 13 GameEvent schemas + CardSchema + GameStateViewSchema (FR-A3, AC15)
- [x] 1.3 Test: Zod schemas parse valid JSON + reject malformed for all 13 events + Card variants (AC15, AC16)

## Phase 2: Infrastructure (WebSocket + Services)

- [x] 2.1 `npm install @stomp/stompjs sockjs-client` in FE/package.json
- [x] 2.2 Create `websocket.service.ts` — STOMP lifecycle, 3 subscriptions, connectionState signal, reconnection backoff (FR-A1, A2, A4; Scenarios A1, A2)
- [x] 2.3 Update `game.service.ts` — type getLog() as `Observable<GameEvent[]>` (FR-D2)
- [x] 2.4 Create `toast.service.ts` — signal queue, auto-dismiss, max 3 visible (FR-D3)
- [x] 2.5 Create `action-log.service.ts` — event store max 20, REST catch-up on reconnect (FR-D1, D2)
- [x] 2.6 Test: WebSocketService connection state transitions + reconnect backoff
- [x] 2.7 Test: ToastService push/dismiss/stack behavior
- [x] 2.8 Test: ActionLogService push max 20 + REST catch-up

## Phase 3: Board Components

- [x] 3.1 Create `StatusBadgeComponent` — icon per status (burned, poisoned, asleep, confused, paralyzed) (FR-B5)
- [x] 3.2 Create `PokemonSlotComponent` — card image, HP bar (green/yellow/red), energies, tool, status badges (FR-B5; Scenario B3, B4)
- [x] 3.3 Create `HandComponent` — hand cards row, selection state, drag-source (FR-B2)
- [x] 3.4 Create `DiscardPileComponent` — stack + count badge + top card preview + expand overlay (FR-B3; Scenario B2)
- [x] 3.5 Create `PrizeCardsComponent` — 2×3 grid, face-down/face-up cards, remaining count (FR-B4; Scenario B5)
- [x] 3.6 Create `PlayerFieldComponent` — active + bench (5 slots) + hand + prizes + discard for one player (FR-B2)
- [x] 3.7 Create `GameBoardComponent` — layout grid: opponent field + divider + player field (FR-B2)
- [x] 3.8 Create `TurnBannerComponent` — turn N, phase, "Tu turno" / "Turno de {name}" (FR-B6)

## Phase 4: Interactions

- [x] 4.1 Click-path: select hand card → highlight valid targets → click target → send action (FR-C1, C2; Scenario C1)
- [x] 4.2 Drag-drop: `draggable` cards → `dragstart`/`dragover`/`drop` on PokemonSlot → same action as click (FR-C1, C2; Scenario C2)
- [x] 4.3 Evolution + Retreat UI: select evolution card → target matching Pokemon; retreat button → select bench switch (FR-C3, C4; Scenario C3, C4)
- [x] 4.4 Valid-target highlighting: green glow on playable slots, red glow on invalid, error toast on wrong action (FR-C6, C7; Scenario C6)

## Phase 5: Feedback + Polish

- [x] 5.1 Create `ToastOverlayComponent` — stacked top-right, max 3, dismiss on click (FR-D3; Scenario D2)
- [x] 5.2 Create `ActionLogComponent` — scrollable sidebar, event icon + Spanish text + turn prefix (FR-D1; Scenario D1)
- [x] 5.3 Wire WS events to ActionLogService + ToastService on: turn start, attack, KO, game-over, error (FR-D3)
- [x] 5.4 Responsive layout: Tailwind grid 1024px+ breakpoint, action log sidebar ~320px right (FR-D4; Scenario D3)
- [x] 5.5 WS reconnection overlay + HTTP polling fallback toast after 5 retries (FR-A4, NF-A2; Scenario A2)

## Phase 6: Integration + Tests

- [x] 6.1 Rewrite `GamePage` container — services only, replace monolithic state with sub-component inputs/outputs (FR-B2, AC5)
- [x] 6.2 Rewrite `game-page.html` — wire GameBoard, TurnBanner, ActionLog, ToastOverlay together (FR-B2)
- [x] 6.3 Wire WS + HTTP fallback: WS primary, HTTP polling after 5 retries, getLog() on reconnect (AC2, AC3)
- [x] 6.4 Component tests: each board sub-component renders with mock data + handles click/drop events (AC5–AC8)
