# Flujo de pantallas (Screen Flow)

> Estado: Iteración 1 (2026-06-12). Complementa `DATA_FLOW.md` y
> `DATA_SOURCE_STRATEGY.md`. Referencias visuales en
> `FE/referencias/pantallas/*.png`.

## 1. Flujo previsto

```
Splash/Loading ('/')
   │  GET /ping (warm-up) + precarga catálogo
   │  ¿hay sesión guardada?
   ├─ no  → /auth/login (OTP)
   │           └─ /auth/register (alta de jugador) → /auth/verify → /lobby
   └─ sí  → /lobby
```

`/dev/player-select` (antes la ruta raíz `''`) queda como **acceso de
desarrollo** al selector de jugadores legacy (sin OTP) — no forma parte del flujo
de usuario final.

## 2. Tabla de pantallas

| Ruta | Componente | Estado | Propósito |
|---|---|---|---|
| `/` | `SplashPage` (**nuevo**, esta iteración) | Implementado | Pantalla de carga animada; warm-up de API + catálogo; redirige a `/auth/login` o `/lobby` según sesión |
| `/auth/login`, `/auth/verify`, `/auth/register` | `LoginPage`, `VerifyPage`, `RegisterPage` | Implementado (OTP por email) | Login/registro canónico |
| `/dev/player-select` (antes `''`) | `PlayerSelectPage` | Implementado, demovido a dev | Selector/alta de jugador legacy, sin OTP |
| `/lobby` | `LobbyPage` | Implementado | Hub principal: partidas WAITING/ACTIVE, mazos del jugador, crear/unirse/abandonar partida |
| `/deck-builder`, `/deck-builder/:id`, `/deck-builder/customize/:id`, `/deck-builder/styles-legacy/:id` | `DeckBuilderPage` + variantes | Implementado | Crear, editar, personalizar mazos |
| `/profile` | `ProfilePage` | Implementado | Avatar 3D (ReadyPlayerMe), tarjeta de entrenador, insignias, XP, mascotas, logros |
| `/shop` | `ShopPage` | Implementado | Apertura de sobres, animaciones, créditos por duplicados |
| `/pokedex` | `PokedexPage` | Implementado | Catálogo completo de cartas (xy1/bw10 vía API; fallback JSON si la API falla) |
| `/game/:id`, `/board-preview` | `GamePage`, `BoardPreviewPage` | Implementado / maqueta | Partida en vivo (WS); `board-preview` es maqueta visual estática sin lógica |
| `/ranking`, `/community` | `RankingPage`, `CommunityPage` | Implementado | Pantallas adicionales no pedidas explícitamente pero ya presentes |
| **Pase de Combate** | — | **No existe** | Ver §3 |

## 3. Navegación superior (navbar)

Referencia (`*.png`): `INICIO · BARAJAS · PERFIL · TIENDA · PASE DE COMBATE · CARTADEX`

Estado actual del navbar (`shared/components/navbar`):

- `INICIO` → `/lobby`
- `BARAJAS` → `/deck-builder`
- `PERFIL` → `/profile`
- `TIENDA` → `/shop`
- `POKÉDEX` → `/pokedex` (la referencia lo llama "CARTADEX")
- **Falta el botón "PASE DE COMBATE"**.

Estos dos puntos (agregar Pase de Combate, evaluar renombrar Pokédex→Cartadex)
quedan **documentados para la próxima iteración**, no se tocan ahora.

### Propuesta futura — Pase de Combate (Battle Pass)

No implementado. Diseño propuesto a alto nivel, para discutir antes de construir:

- **Entidad nueva**: `battle_pass_season` (id, nombre, fecha inicio/fin,
  `total_tiers`) y `battle_pass_mission` (id, season_id, descripción, tipo de
  objetivo, progreso requerido, recompensa).
- **Por jugador**: `player_battle_pass_progress` (playerId, seasonId, xp/tier
  actual, misiones completadas) — análogo a `player_pets`/`player_achievements`.
- **Endpoints**: `GET /battlepass/current`, `GET /players/{id}/battlepass`,
  `POST /players/{id}/battlepass/claim`.
- **Frontend**: nueva ruta `/battle-pass` + componente con track de tiers y
  panel de misiones, siguiendo el layout de `pase-de-batalla.png`.
- Las misiones podrían reusar el `GameActionLogEntity` existente para detectar
  progreso (p. ej. "jugar 2 cartas de objeto").

## 4. Ownership de cartas (regla actual vs. futura)

**Regla actual (temporal, para testing):** todos los jugadores tienen acceso a
**todas** las cartas existentes — coincide con el modelo actual del backend, que
no tiene tabla de ownership de cartas (`cards` es un catálogo global). La
Pokédex muestra el catálogo completo a cualquier jugador logueado.

**Regla futura (no implementada):**

1. Un jugador nuevo arranca con un **mazo/colección inicial predefinida**
   (similar al seed actual "Charizard EX Fire" para el jugador 1, pero
   generalizado a todos los jugadores nuevos).
2. El jugador obtiene **más cartas comprando sobres en la Tienda** (hoy la
   "compra" es solo client-side vía `BoosterShopService` + `localStorage` — debe
   pasar a persistirse en backend, ver `DATA_SOURCE_STRATEGY.md` §3).
3. La **Pokédex sigue mostrando todas las cartas existentes** (catálogo
   completo), pero marca cuáles posee el jugador (`ownedIds`/`getOwnedCount`,
   hoy basado en `localStorage`, debería migrar a una tabla `player_cards` o
   similar).
4. La lógica de progresión (qué desbloquea qué) se diseña cuando se aborde el
   punto 2.

## 5. Imágenes de referencia

`FE/referencias/pantallas/`: `lobby.png`, `barajas.png`, `perfil.png`,
`tienda.png`, `pase-de-batalla.png`, `pokedex.png`.
