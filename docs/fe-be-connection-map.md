# Plano de conexión Backend ↔ Frontend

> Snapshot 2026-06-12 · rama `feature/fe-ptcgl-recovery` · referencia para el rediseño visual del FE.
> Estado del engine: 461/461 cartas certificadas (xy1 149, bw10 105, sv3pt5 207).

## 1. Núcleo confiable — diseñar sin miedo (persistencia real en PostgreSQL)

| Página FE | Endpoints BE | Canal |
|---|---|---|
| `/auth/login`, `/auth/verify`, `/auth/register` | `POST /auth/otp/request`, `POST /auth/otp/verify`, `POST /auth/logout`, `POST /players` | REST |
| `/lobby` | `GET/POST /games`, `POST /games/{id}/join`, `POST /games/matchmaking`, `DELETE /games/{id}` | REST |
| `/game/:id` | `GET /games/{id}`, `POST /games/{id}/actions`, `GET /games/{id}/log`, `GET /games/{id}/reconnect` | REST + **WS** `/ws` (STOMP): estado por `/topic/game/{id}`, chat por `@MessageMapping /game/{id}/chat` |
| `/pokedex` | `GET /cards`, `GET /cards/{id}`, `GET /dictionaries/*`, `GET /sets/supported` | REST |
| `/deck-builder/*` | `GET/POST/PUT/DELETE /decks`, `/decks/random`, `/decks/public`, `PATCH /decks/{id}/visibility`, `GET /decks/player/{id}` | REST |
| `/ranking` | `GET /games/history` (sin endpoint propio — ver §3) | REST |
| `/profile` (parcial) | `GET/PUT /players/{id}`, `PUT /players/{id}/avatar`, `GET /pets/catalog`, `GET/PATCH /players/{id}/pets/active`, `GET /players/{id}/coins`, `GET /players/{id}/achievements` | REST |

## 2. Diseñar pero marcar "pendiente de backend" (hoy viven en localStorage)

Violan la regla "PostgreSQL es la única fuente de verdad". Decisión pendiente:
persistir en BE o declararlas cosmética local del TPI.

| Feature | Estado actual | Si se persiste, necesita |
|---|---|---|
| Shop de boosters (`/shop`) | `tcg_coins`, `tcg_credits`, `tcg_owned_cards`, `tcg_claimed_milestones` en localStorage | `POST /shop/purchase`, `GET /players/{id}/collection`, reusar `/players/{id}/coins` |
| XP / niveles del perfil | calculado y guardado local | tabla `player_xp` + endpoint o campo en player |
| Desafíos / badges / título / lema | `claimed_challenges`, `selected_trainer_*` en localStorage | tablas de progresión o quedar como cosmético |

## 3. Deuda de diseño conocida

- **Ranking sin recurso propio**: se deriva de `/games/history`. Si crece (ELO, temporadas) → `GET /ranking`.
- **`deck-builder/styles-legacy/:id`**: ruta legacy, candidata a eliminarse.
- **Navbar**: quedan links/copy "choose player" apuntando a `/` (hoy redirige a login).
- **Webhook `/api/webhooks/pet-acquired`**: interno, no se diseña UI.

## 4. Eliminado (no diseñar)

- `PlayerSelectPage` (`/`): era un bypass de auth; `/` redirige a `/auth/login`.
- `GameBoardComponent` (HUD viejo): reemplazado por `PtcglBoardComponent`; pets, razones de
  bloqueo de ataque/retirada y "Ver detalles" ya migrados al tablero nuevo.
