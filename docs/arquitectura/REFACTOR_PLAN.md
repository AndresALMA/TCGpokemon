# Plan de refactor — unificación de datos y flujo de pantallas

> Estado: Iteración 1 (2026-06-12). Ver también `DATA_SOURCE_STRATEGY.md`,
> `DATA_FLOW.md`, `SCREEN_FLOW.md`.

## 1. Resumen del estado previo (auditoría)

- La mayoría de la app ya consumía la API (`CardService`, `DeckService`,
  `PlayerService`, `AuthService`, `GameService`, `DictionaryService`,
  `PetService`).
- **Única excepción**: `pokedex-page.ts` leía `public/xy1.json` y
  `public/bw10.json` directamente vía `fetch`, como fallback cuando `/cards`
  fallaba.
- La base de datos (Flyway V2/V5/V6/V10/V23) ya contiene xy1 + bw10 + sv3pt5 —
  superset de esos JSON.
- No existía pantalla de carga/splash; el árbol de rutas arrancaba en
  `PlayerSelectPage` (selector legacy sin OTP) en `''`, mientras `/auth/*`
  (OTP) era un flujo paralelo no usado por defecto.
- Navbar sin botón "Pase de Combate"; pantalla "Pase de Combate" inexistente.

## 2. Iteración 1 — hecho en esta sesión

1. **Documentación** (este directorio): estrategia de datos, flujo de datos,
   flujo de pantallas, este plan.
2. **Prioridad 1 — Unificación de datos**:
   - `CardService.getAll()` ahora hace `retry(2)` sobre `/cards` y, si falla,
     cae a un fallback centralizado que lee `xy1.json` + `bw10.json`, los mapea
     a `BackendCard` y aplica los mismos filtros del lado cliente. Expone
     `usingFallback` (signal) y registra un `console.warn`.
   - `pokedex-page.ts` ya no hace `fetch` de JSON ni tiene `mapExternalCard`/
     `ExternalCard`/`AbortController` — consume `CardService` únicamente y
     muestra un banner "catálogo sin conexión" cuando `usingFallback()` es
     `true`.
   - Tests: `card.service.spec.ts` cubre el camino de fallback;
     `pokedex-page.spec.ts` actualizado para el nuevo shape del mock de
     `CardService`.
3. **Prioridad 2 — Pantalla de carga**:
   - Nuevo `SplashPage` (`features/splash/pages/splash-page`) en la ruta `''`.
     Anima un logo + spinner (mínimo ~1.8s), hace `GET /ping` y precarga
     `cardService.getAll()` en segundo plano (best-effort, no bloquea si
     fallan), y redirige a `/lobby` (si hay sesión) o `/auth/login` (si no).
   - `PlayerSelectPage` se movió de `''` a `/dev/player-select` (acceso de
     desarrollo, sin guard).
   - **Efecto colateral necesario**: todos los `router.navigate(['/'])` que
     usaban distintas páginas para "volver al login cuando no hay sesión" ahora
     apuntan a `/auth/login` — si seguían apuntando a `'/'`, cada redirect de
     "no autenticado" pasaría primero por el splash de ~1.8s. Archivos
     tocados: `lobby-page.ts`, `navbar.ts`, `ranking-page.ts`, `profile-page.ts`,
     `shop-page.ts`, `game-page.ts`, `deck-builder-page.ts`, `pokedex-page.ts`,
     y los links "Elegir jugador" del navbar.

## 3. Próxima iteración (no hecho ahora, documentado)

- **Login canónico OTP**: terminar de conectar `/auth/register` con
  `POST /players` y el flujo OTP de punta a punta; revisar UX de
  `/dev/player-select` (¿se elimina, se deja como debug?).
- **Navbar**: agregar botón "PASE DE COMBATE"; evaluar renombrar
  "POKÉDEX" → "CARTADEX" según referencia visual.
- **Pase de Combate**: implementar el diseño propuesto en `SCREEN_FLOW.md` §3
  (entidades, endpoints, pantalla).
- **Limpieza de constantes hardcodeadas**: `SET_META`, `SetId` (sv3pt5 sin
  fallback JSON), catálogo de sobres de `BoosterShopService`.
- **Persistencia de la economía de la tienda**: mover `localStorage` (coins,
  créditos, colección de sobres) a tablas backend.
- **`register-page.ts`**: usar `PlayerService` en vez de `HttpClient` directo.
- **Ownership de cartas real**: diseñar `player_cards` (o similar) cuando se
  aborde la progresión (`SCREEN_FLOW.md` §4).

## 4. Riesgos y supuestos

- **Paridad de filtros en el fallback**: el filtrado client-side de
  `loadFallbackCatalog` debe seguir el mismo criterio que el backend
  (`name` contains, `type`/`subtype`/`setId` exact-ish, `hp` exact). Si el
  backend cambia su semántica de filtros, hay que actualizar
  `CardService.applyClientFilter`.
- **sv3pt5 sin JSON de fallback**: si `/cards?setId=sv3pt5` falla, el fallback
  no devuelve esas cartas (degradación aceptada y documentada).
- **Conflicto de nombre de set bw10** (`SET_META` dice "Legendary Treasures",
  el JSON/DB dice "Plasma Blast") — no resuelto, ver `DATA_SOURCE_STRATEGY.md`.
- **Splash + `routerLink="/"` del logo del navbar**: clickear el logo de marca
  ahora pasa por el splash (~1.8s) antes de resolver destino. Aceptable por
  ahora; si molesta, se puede apuntar directo a `/lobby` o `/auth/login` según
  sesión en una iteración futura.

## 5. Preguntas abiertas

1. ¿Se elimina `PlayerSelectPage`/`/dev/player-select` una vez que el flujo OTP
   esté completo, o se mantiene como herramienta de QA?
2. ¿"Pokédex" se renombra a "Cartadex" en la UI, o se deja como está y la
   referencia visual es solo orientativa?
3. ¿La economía de sobres (monedas, créditos, colección) se modela como
   extensión de `players`/`player_pets`, o como un dominio nuevo
   (`player_cards`, `shop_transactions`)?
4. ¿Vale la pena generar/conseguir un JSON de fallback para sv3pt5, o se acepta
   que el modo offline solo cubra xy1+bw10?
