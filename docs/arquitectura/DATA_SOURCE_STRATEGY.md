# Estrategia de fuente de datos (Data Source Strategy)

> Estado: Iteración 1 (2026-06-12). Acompaña a `DATA_FLOW.md`, `SCREEN_FLOW.md` y
> `REFACTOR_PLAN.md` en este mismo directorio.

## 1. Principio rector

**PostgreSQL, accedido a través de la API de Spring Boot, es la única fuente de
verdad (single source of truth) del proyecto.**

- Toda entidad persistente (cartas, mazos, jugadores, partidas, mascotas, logros)
  vive en la base de datos y se expone vía endpoints REST documentados en
  `DATA_FLOW.md`.
- Angular **no** debe contener lógica de negocio ni datos canónicos del juego.
  Los servicios (`core/services/*`) son la única capa que conoce de dónde vienen
  los datos.
- Los componentes consumen servicios y trabajan siempre con los mismos modelos
  (p. ej. `BackendCard`), sin saber si el dato vino del backend o de un fallback.

## 2. Los archivos JSON locales son solo fallback/backup

Hoy existen dos catálogos estáticos servidos como assets:

- `FE/public/xy1.json` — set "XY Base Set" (pokemontcg.io)
- `FE/public/bw10.json` — set "Plasma Blast" (Black & White)

Estos archivos son una copia histórica del catálogo, **ya superada por la base de
datos** (Flyway seedea xy1 + bw10 + sv3pt5, ver `DATA_FLOW.md`). A partir de esta
iteración:

- **Regla:** ningún componente debe hacer `fetch`/`import` de estos `.json`
  directamente. La única clase autorizada a leerlos es `CardService`
  (`FE/src/app/core/services/card.service.ts`).
- **Cuándo se usa el fallback:** únicamente cuando `GET /cards` falla tras 2
  reintentos (`retry(2)`). En ese caso `CardService.getAll()`:
  1. registra un `console.warn` (no falla en silencio),
  2. pone en `true` el signal `usingFallback`,
  3. carga `xy1.json` + `bw10.json`, los mapea a `BackendCard` y aplica los
     mismos filtros (`name`, `type`, `rarity`, `hp`, `subtype`, `setId`) en el
     cliente.
- Las pantallas que lo necesiten pueden leer `cardService.usingFallback()` para
  mostrar un aviso ("catálogo sin conexión"). La Pokédex ya lo hace.
- `getById()` permanece API-only por ahora (no tiene fallback); si en el futuro
  se necesita, debe agregarse también en `CardService`.

### Cómo evitar que un componente nuevo use JSON como fuente principal

- Nunca usar `fetch('algo.json')` ni `import data from '*.json'` en un
  componente o página.
- Si necesitás datos de cartas, inyectá `CardService` y usá `getAll()`/`getById()`.
- Si necesitás un catálogo nuevo (otro set, otra entidad), agregá el endpoint en
  el backend + migración Flyway correspondiente — no agregues otro `.json` en
  `public/`.
- Code review: cualquier PR que agregue un `*.json` nuevo bajo `FE/public/` o un
  `fetch`/`import` de JSON en un componente debe justificarlo explícitamente como
  fallback y centralizarlo en el servicio correspondiente.

## 3. Qué falta migrar (deuda conocida, no resuelta en esta iteración)

Estos puntos quedan documentados como trabajo futuro — **no se tocan en esta
iteración** para mantener el cambio acotado:

| Elemento | Archivo | Problema | Acción futura |
|---|---|---|---|
| `SET_META` | `pokedex-page.ts` | Nombres de set hardcodeados (`bw10` dice "BW — Legendary Treasures" pero el JSON/DB dice "Plasma Blast") | Exponer `setName` desde `/sets/supported` o `/cards` y usarlo directamente |
| `SetId` union | `pokemon-card.ts` | Incluye `sv3pt5` pero no hay JSON de fallback para ese set | Aceptable: sv3pt5 solo funciona con backend disponible. Documentar como degradación conocida |
| Catálogo de sobres (`BoosterShopService`) | `booster-shop.service.ts` | Catálogo de packs + estado de colección + créditos viven 100% en `localStorage`, sin backend | Diseñar endpoints `/shop/*` y `/players/{id}/collection`; mover estado a la base |
| `register-page.ts` | L103/L123 | `HttpClient.post` directo a `API.players.base` en vez de pasar por `PlayerService` | Mover la llamada a `PlayerService.create()` |

## 4. Ownership de cartas (regla temporal)

Ver detalle en `SCREEN_FLOW.md` §4. Resumen: **hoy todos los jugadores tienen
acceso a todas las cartas** (no existe modelo de ownership en el backend — todas
las `cards` son globales). Es una regla **temporal para testing**. El diseño
futuro (starter set → sobres → progresión) está documentado pero no implementado.
