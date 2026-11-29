# Flujo de datos (Data Flow)

> Estado: Iteración 1 (2026-06-12). Complementa `DATA_SOURCE_STRATEGY.md`.

## 1. Visión general

```
PostgreSQL  ──Flyway migrations + JPA──  Spring Boot (BE)  ──REST + WS──  Angular (FE)
                                              │
                                      CardCatalogSynchronizer
                                      (opcional, pokemontcg.io)
```

- La base de datos es la fuente persistente. Las migraciones Flyway crean el
  esquema **y** siembran (`seed`) el catálogo de cartas inicial con datos reales
  de pokemontcg.io.
- Opcionalmente, `CardCatalogSynchronizer` (un `ApplicationRunner`, flag
  `pokemon.tcg.sync.enabled`, default `true`) sincroniza/actualiza el catálogo
  contra la API pública de pokemontcg.io al arrancar. Si falla, no rompe nada —
  se sigue usando lo seedeado.
- El frontend solo habla con la API de Spring Boot (`environment.apiBase`) y,
  como fallback degradado, con los JSON estáticos (ver `DATA_SOURCE_STRATEGY.md`).

## 2. Entidades / tablas principales

| Entidad | Tabla | Campos clave | Relaciones |
|---|---|---|---|
| `CardEntity` (abstracta) | `cards` | `id` (String, ej. `xy1-11`), `name`, `supertype`, `rarity`, `setName`, `setCode`, `artist`, `imageUrl` | Herencia JOINED |
| `PokemonCardEntity` | `pokemon_cards` | `hp`, `evolvesFrom` | `types`, `subtypes`, `retreatCost`, `weaknesses`, `resistances`, `abilities` (colecciones); `attacks` (1:N) |
| `TrainerCardEntity` / `EnergyCardEntity` | `trainer_cards` / `energy_cards` | — | `subtypes`, `rules` |
| `AttackEntity` | `attacks` | `id`, `name`, `damage`, `text` | N:1 con `PokemonCardEntity`; costos en `attack_costs` |
| `DeckEntity` | `decks` | `id`, `name`, `playerId`, `isPublic` | N:M con `CardEntity` vía `deck_cards` (con `position`) |
| `PlayerEntity` | `players` | `id`, `username` (único), `email` (único), `coins`, `avatar` | — (sin password — auth OTP) |
| `UserSessionEntity` | `user_sessions` | `sessionId` (PK, = cookie), `playerId`, `createdAt` | sesión server-side |
| `GameEntity` | `games` | `id`, `gameId` (UUID), `status`, `stateSnapshot` (jsonb), `rngSeed`, `version` | — |
| `GamePlayerEntity` | `game_players` | `id`, `playerId`, `deckId`, `firstPlayer`, `seat` | N:1 con `GameEntity` |
| `GameActionLogEntity` | `game_action_log` | secuencia, turno, `playerId`, `actionType`, payload/result (jsonb) | log de replay |
| `PetCatalogEntity` / `PlayerPetEntity` | `pet_catalog` / `player_pets` | catálogo de mascotas 3D / mascotas obtenidas | N:1 con `PlayerEntity` |
| `AchievementEntity` / `PlayerAchievementEntity` | `achievements` / `player_achievements` | logros y logros obtenidos | N:1 con `PlayerEntity` |

**Importante:** `CardEntity`/`cards` **no tiene** columna de owner. Las cartas son
globales y compartidas por todos los jugadores. Solo los **mazos**, **mascotas**,
**logros** y **monedas** son por-jugador.

## 3. Migraciones Flyway (resumen)

39 migraciones (`BE/src/main/resources/db/migration/V1...V39`, con huecos
V26–V28). Las marcadas con seed insertan datos de catálogo.

| Versión | Qué hace |
|---|---|
| V1 | Esquema inicial (cards/decks/players/games) + 2 jugadores demo |
| **V2** | Seed XY Base Set (xy1) — 146 cartas |
| V3–V4 | `attack_costs`, posiciones de `deck_cards` |
| **V5/V6** | Seed Plasma Blast (bw10) — ACE SPECs + set base |
| V7–V9 | Índices, ajustes de sesión de juego, fix de imágenes xy1 |
| **V10** | Seed bw10 completo (105 cartas) |
| V11–V18 | Limpiezas, fixes de FKs, columna `version` en `games` |
| **V19** | Seed mazo "Charizard EX Fire" (60 cartas) para jugador 1 |
| V20–V22 | `decks.is_public`, columnas de auditoría, `user_sessions` |
| **V23** | Seed candidatos Scarlet & Violet 151 (sv3pt5) — 19 cartas Pokémon + Energía |
| V24 | Fix datos bw10-47 |
| **V25, V29–V33** | Completado/fix de cartas bw10 por lotes |
| V34–V36 | Fix posiciones de mazo, columna `avatar`, columna `coins` |
| **V37** | Tablas `pet_catalog` / `player_pets` |
| **V38** | Tablas de logros + seed de logros (ej. FIRST_WIN) |
| V39 | Re-id de Charizard-EX a `xy1-11-ex` |

**Conclusión:** la base ya contiene xy1 + bw10 + sv3pt5, es decir, un superset de
los dos JSON estáticos del frontend (que solo cubren xy1 + bw10).

## 4. Endpoints expuestos al frontend

| Recurso | Endpoints | Servicio Angular |
|---|---|---|
| Cartas | `GET /cards` (filtros: name, type, rarity, hp, subtype, setId), `GET /cards/{id}` | `CardService` |
| Mazos | `POST /decks`, `POST /decks/random`, `GET /decks/player/{id}`, `GET /decks/{id}`, `PUT /decks/{id}`, `DELETE /decks/{id}`, `GET /decks/public`, `PATCH /decks/{id}/visibility` | `DeckService` |
| Jugadores | `POST /players`, `GET /players/{id}`, `GET /players`, `PUT /players/{id}/avatar` | `PlayerService` |
| Auth (OTP) | `POST /auth/otp/request`, `POST /auth/otp/verify`, `POST /auth/logout` | `AuthService` |
| Partidas | `POST/GET /games`, `GET /games/{id}`, `POST /games/{id}/join`, `POST /games/{id}/actions`, `GET /games/{id}/log`, `GET /games/{id}/reconnect`, `POST /games/matchmaking`, `GET /games/history`, `DELETE /games/{id}` + WebSocket `/ws` | `GameService` / `WebSocketService` |
| Diccionarios | `GET /dictionaries/types`, `/subtypes`, `/rarities` | `DictionaryService` |
| Mascotas / economía | `GET /pets/catalog`, `GET /players/{id}/pets`, `GET /players/{id}/pets/active`, `PATCH /players/{id}/pets/active`, `GET /players/{id}/coins`, `GET /players/{id}/achievements` | `PetService` |
| Sets soportados | `GET /sets/supported` | `SupportedSetController` (sin servicio dedicado aún) |
| Certificación | `GET /certification/report` | `CardCertificationController` |
| Health check | `GET /ping` | usado por `SplashPage` (ver `SCREEN_FLOW.md`) |
| Webhooks | `POST /api/webhooks/pet-acquired` (header `X-Webhook-Secret`) | integración con sitio externo |

## 5. Cómo Angular consume estos datos

- Cada dominio tiene **un único servicio** en `FE/src/app/core/services/`
  (`CardService`, `DeckService`, `PlayerService`, `AuthService`, `GameService`,
  `DictionaryService`, `PetService`).
- Los componentes inyectan el servicio correspondiente y nunca llaman
  `HttpClient` directamente (excepción conocida y documentada como deuda:
  `register-page.ts`, ver `DATA_SOURCE_STRATEGY.md` §3).
- `CardService` es además el único punto que conoce el catálogo de fallback
  (`xy1.json`/`bw10.json`) — ver `DATA_SOURCE_STRATEGY.md` §2.
- Autenticación: cookie httpOnly `pokemon_session` (`withCredentials: true` en
  `jwt.interceptor.ts`); el estado de sesión en el cliente vive en
  `SessionService` (`signal<Player|null>` + `localStorage`).

## 6. Autenticación (OTP)

1. `POST /auth/otp/request` (email) → genera código de 6 dígitos (en memoria,
   10 min) y lo envía por correo. Requiere que ya exista un `PlayerEntity` con
   ese email (no hay endpoint de "registro" separado — el jugador se crea con
   `POST /players`).
2. `POST /auth/otp/verify` → valida el código, crea `UserSessionEntity` (UUID) y
   devuelve cookie httpOnly `pokemon_session` (7 días).
3. `SessionAuthFilter` resuelve `authPlayerId` por request a partir de la
   cookie; los controladores que mutan estado de juego llaman
   `requirePlayer`/`assertPlayer`. Los endpoints de catálogo (`/cards`,
   `/dictionaries`) no requieren sesión.
4. `POST /auth/logout` borra la sesión y la cookie.
