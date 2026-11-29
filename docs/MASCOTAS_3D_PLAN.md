# Plan — Mascotas 3D (compra, canje físico, integración con el sitio)

> Feature post-C8 (diferenciador). Pokémon mascota en 3D que vive en el tablero y en la
> pantalla VS, comprable en la tienda del juego y en `pokemon.lmstores.com`, canjeable con
> códigos de figuras 3D físicas. Ver también `docs/INTEGRACION_SITIO_EXTERNO_CONTRATO.md`.

## Decisiones tomadas (2026-06-20)

| Eje | Decisión |
|-----|----------|
| **Cuentas** | **Sync bidireccional.** Crear cuenta en el juego o en el sitio dispara una API que crea/vincula la cuenta del otro lado. Dos DBs (Postgres ↔ Mongo) en espejo. |
| **Códigos canjeables** | **El TPI (Postgres) es la fuente de verdad.** Tabla de códigos + endpoint de canje en el TPI; el sitio le pega por API. |
| **Economía in-game** | **Compra + canje + premio.** Se agrega `source = PURCHASE`; la tienda del juego vende mascotas por monedas, además del canje de código y el premio por webhook. |
| **Orden de trabajo** | **Slice visual primero** (Fase 1), después cuentas (Fase 2), códigos (Fase 3) y tienda real (Fase 4). |
| **Animaciones** | **Animadas selectas.** Fusionar clips elegidos en UN GLB y dispararlos por estado. En v1 solo el serpent (Rayquaza) animado; el resto estático con auto-rotate. |
| **Peso/calidad GLB** | **Compresión moderada** (~4-6 MB/modelo): Draco/meshopt + bajar resolución de texturas. |
| **Switcher** | **En el perfil + toggle global** que prende/apaga la mascota en todas las pantallas. |

## Assets entregados (2026-06-20) — en `FE/public/assets/ptcgl/pets/`

- Estáticos: `bulbasur.glb` (16 MB), `charmander.glb` (14 MB), `charizard.glb` (35 MB),
  `gengar.glb` (34 MB), `snorlax.glb` (30 MB). **Todos sobredimensionados para web → comprimir a ~4-6 MB.**
- Animado: carpeta `Meshy_AI_Emerald_Serpent_biped/` (export Meshy AI) = ~10 GLB, **uno por animación**
  (`Walking`, `Running`, `Big_Wave_Hello`, `Boom_Dance`, `Breakdance_1990`, `Agree_Gesture`, etc.),
  cada uno con el mesh+skin completo. Es **Mewtwo** (#150, LEGENDARY) — Meshy lo descargó con nombre
  genérico "Emerald Serpent". Mapeo de estado→clip aprobado: `Walking`=idle/tablero,
  `Big_Wave_Hello`=saludo VS, `Boom_Dance`=victoria.
- **Pendiente:** modelos para los otros 14 del catálogo → en v1 esos usan el fallback de silueta o se ocultan.
- **Mismatch a corregir:** el seed apunta a `/assets/pets/*.glb`; los archivos están en `/assets/ptcgl/pets/`
  y `bulbasur`≠`Bulbasaur`. Se actualiza el seed/migración (nueva migración, no editar V37 ya aplicada).

## Lo que YA existe (no rehacer)

- **BE:** `V37__create_pet_tables.sql` (`pet_catalog` con 20 Pokémon + `glb_asset_path`/`rarity`, `player_pets`),
  `PetService`/`PetController` (catálogo, mascotas del jugador, get/set **mascota activa**),
  `CoinService`, `AchievementService`, `WebhookOutboundService`.
- **FE:** `pet-viewer` (renderiza GLB con `<model-viewer>`, auto-rotate + clase de ataque),
  `roaming-pet` (sprite 2D que deambula en la trainer card), `pet.service.ts`, `pet.model.ts`,
  feature `shop` (con tab **"CANJEAR"** ya presente como placeholder).
- **Contrato:** identidad por `externalUserId` y webhook `match-result` ya diseñados en
  `docs/INTEGRACION_SITIO_EXTERNO_CONTRATO.md`.

## Estado actual relevante

- `pet_catalog.source` de adquisición hoy solo admite `WEBHOOK` / `ADMIN` (falta `PURCHASE`, `REDEEM`).
- `PlayerEntity` **no tiene** `externalUserId` todavía (greenfield para Fase 2).
- **Los GLB no están en el repo** — el catálogo apunta a `/assets/pets/*.glb` inexistentes.
- La tienda (`shop-page.ts`) es **mock estático**, no vende mascotas ni descuenta monedas.
- El "match found" ya ocurre en `waiting-room-page.ts` (status ≠ `WAITING` → countdown 3s → `/game/:id`).

---

## Fase 1 — Slice visual (EMPEZAMOS ACÁ)

Objetivo: ver la mascota 3D en el tablero y la pantalla VS, con el catálogo/active-pet que ya existe.

### 1A. Pipeline de assets GLB
- Comprimir los 5 estáticos con `gltf-transform` (Draco/meshopt + resize de texturas) a **~4-6 MB** y
  versionar los optimizados (dejar los originales fuera del build o en otra carpeta).
- **Serpent animado:** fusionar con `gltf-transform` los clips elegidos en un único GLB con tracks
  nombrados. Mapeo propuesto de estado→clip (a confirmar):
  - **idle/tablero** → `Walking` en loop suave (o un clip más quieto si molesta).
  - **VS / saludo** → `Big_Wave_Hello` (one-shot al aparecer).
  - **victoria** → `Boom_Dance` (one-shot al ganar).
- Generar thumbnails (`/assets/.../thumbnails/*.png`) por modelo.
- Verificar que `@google/model-viewer` esté registrado (lo usa `pet-viewer`); `pet-viewer` ya tiene
  fallback de silueta cuando el GLB falta → los 14 sin modelo lo usan en v1.
- Extender `pet-viewer` para aceptar `animation-name` y disparar clips one-shot por estado.

### 1B. Mascota en el tablero (sin molestar la partida)
- Ubicar un `<app-pet-viewer>` chico en una esquina no jugable de `ptcgl-board` (esquina del lado de cada jugador).
- Mostrar **mi mascota activa** y la **del oponente** (`GET /players/{id}/pets/active` ya existe; el `playerId` del rival está en el `GameStateView`).
- `pointer-events: none` + z-index por debajo de las cartas → nunca tapa ni captura clicks de la zona de juego.
- Toggle on/off (preferencia local persistida) y respeto de `prefers-reduced-motion`.

### 1C. Pantalla VS / "match found" (referencia `FE/referencias/match-found.png`)
- Nuevo componente `match-found` (FE) mostrado durante el countdown de 3s de `waiting-room-page`
  (reemplaza/encima del contador actual).
- Layout split rojo/azul: avatar del entrenador + **mascota activa detrás** de cada jugador,
  nombre, trofeos/rank si están disponibles, "VS" central.
- Reutiliza `pet-viewer` (tamaño `lg`, sin camera-controls). Si un jugador no tiene mascota activa → solo avatar.

### 1D. Switcher + activar/desactivar
- UI para elegir entre mascotas poseídas y **activar/desactivar** (desactivar = sin mascota activa).
- Backend: `setActivePet` ya existe; agregar "desactivar" (active = null). Ubicar el switcher en perfil
  y/o un acceso rápido.

**Entregable Fase 1:** mascota 3D visible en tablero + pantalla VS, con compra/canje todavía mockeados.

---

## Fase 2 — Cuentas (sync bidireccional)

- **BE:** migración Flyway agregando `external_user_id` (nullable, unique) a `players`; incluirlo en
  el payload del webhook (ya contemplado en el contrato).
- **TPI → sitio:** al registrarse en el juego (post-OTP), POST al sitio para crear/vincular la cuenta;
  guardar el `externalUserId` devuelto.
- **Sitio → TPI:** endpoint nuevo en el TPI (`POST /integration/users`) para que el sitio cree/vincule
  un player cuando alguien se registra allá.
- **Robustez:** idempotencia por email/externalUserId, evitar loops de eco entre ambos lados,
  header secreto compartido, reintentos + log (no silent failures), localhost↔localhost en leito.
- Identidad de entrada: leer `uid`/`token` del query string al abrir el TPI desde el sitio (contrato).

## Fase 3 — Códigos canjeables (TPI = fuente de verdad)

- **BE:** tabla `pet_redeem_codes` (`code` único, `pet_catalog_id`, `is_redeemed`, `redeemed_by`,
  `redeemed_at`, `batch`), endpoint `POST /pets/redeem` (single-use, rate-limit, valida y otorga
  `player_pets` con `source = REDEEM`).
- **Sitio:** el canje desde la web llama a ese endpoint del TPI.
- **Físico:** cada figura 3D real lleva un código de un lote pre-generado (script de generación + export
  para imprimir/empaquetar). Decidir formato (p.ej. `POKE-XXXX-XXXX`) y mapeo código→mascota.
- **FE:** cablear la tab **"CANJEAR"** de la tienda al endpoint.

## Fase 4 — Tienda real (compra con monedas)

- **BE:** `source = PURCHASE`; endpoint de compra que descuenta `CoinService` y otorga la mascota
  (transaccional, valida saldo, evita duplicados según política).
- **FE:** la tienda (hoy mock) lista mascotas del catálogo con precio por rareza y ejecuta la compra.
- Definir precios por rareza (COMMON/RARE/LEGENDARY) y si una mascota es única por jugador.

---

## Riesgos / dependencias

- **Assets GLB:** los entrega el usuario; sin ellos la Fase 1 muestra solo el fallback de silueta.
- **Peso/performance:** modelos pesados penalizan la carga del tablero → comprimir + lazy-load.
- **RAM en leito:** el render es client-side (no afecta el server); el server solo gana 2 endpoints livianos.
- **Seguridad del canje:** códigos single-use, rate-limit, no enumerables.
- **Sync de cuentas:** idempotencia y anti-loop son críticos para no duplicar usuarios.

## Pendientes a confirmar antes de cada fase

- Fase 1: **ya resueltos** (animaciones selectas, compresión moderada, switcher en perfil + toggle global).
- Fase 3: formato del código, tamaño de lote, mapeo código→Pokémon (fijo o aleatorio por rareza).
- Fase 4: tabla de precios por rareza y unicidad por jugador.

---

## Instrucciones para el ejecutor (leer antes de empezar)

> Esta sección es para el modelo/persona que **implemente** el plan. Leé el documento entero primero.

### Reglas del repo (de `CLAUDE.md`) — obligatorias
- **QUESTIONATY:** si algo no está definido acá, **preguntá antes de codear** (usá `AskUserQuestion`).
  No inventes reglas, paths ni decisiones.
- **Rama:** trabajá en `feature/fe-mascotas-3d`. **Nunca** commit directo a `develop` ni `main`; PR con review.
- **Conventional Commits** sin trailer `Co-Authored-By` (scope `fe`/`be`/`db` según corresponda).
- **Migraciones:** **NO editar `V37`** (ya aplicada). Toda corrección/agregado va en una **nueva** migración
  Flyway con el siguiente número libre.
- **Errores:** ante cualquier fallo (CI/build/test), consultá primero `docs/ERRORES_CONOCIDOS.md`.
- Si una tarea parece de fase futura (cuentas/códigos/tienda) y estás en Fase 1, **no la adelantes** (PHASEGUARD).

### Contexto del repo que el plan da por sabido
- Assets entregados en `FE/public/assets/ptcgl/pets/` (**no** `/assets/pets/`, que es lo que dice el seed viejo).
- El "Emerald Serpent" de Meshy es **Mewtwo** (#150). Clips: `Walking`=idle, `Big_Wave_Hello`=saludo, `Boom_Dance`=victoria.
- `pet-viewer` (`FE/src/app/shared/components/pet-viewer/`) ya renderiza GLB con `<model-viewer>` y tiene
  fallback de silueta → los 14 Pokémon sin modelo usan ese fallback en v1.
- Endpoints de mascota ya existen: `GET /pets/catalog`, `GET /players/{id}/pets`,
  `GET/PATCH /players/{id}/pets/active` (`PetController`).
- **Punto de inyección de la pantalla VS:** el countdown de 3s en
  `FE/src/app/features/lobby/pages/waiting-room-page/waiting-room-page.ts` (~líneas 88-99, `startCountdown`).
  Ahí ya se calcula el oponente (`opponentName`) y se navega a `/game/:id`.

### Orden de tareas — Fase 1 (slice visual)
1. **Assets pipeline.** Instalar `@gltf-transform/cli` (devDependency). Comprimir los 5 estáticos
   (`bulbasur`, `charmander`, `charizard`, `gengar`, `snorlax`) a **~4-6 MB** (Draco/meshopt + resize de
   texturas). Guardar los optimizados en una carpeta servida; dejar los originales fuera del build.
   Generar thumbnails PNG por modelo.
2. **Mewtwo animado.** Fusionar con `gltf-transform` los clips `Walking` + `Big_Wave_Hello` + `Boom_Dance`
   en **un** GLB con tracks nombrados.
3. **Migración Flyway nueva** que corrija `pet_catalog.glb_asset_path`/`thumbnail_url` a los paths reales
   (`/assets/ptcgl/pets/...`) y los nombres correctos. Mapear el GLB animado a Mewtwo.
4. **Extender `pet-viewer`** para aceptar `animation-name` y disparar clips one-shot por estado.
5. **Pantalla VS** (`match-found`): componente nuevo mostrado durante el countdown de `waiting-room-page`.
   Split rojo/azul, avatar + mascota activa detrás de cada jugador (usar `GET /players/{id}/pets/active`),
   nombres, "VS" central. Referencia visual: `FE/referencias/match-found.png`.
6. **Mascota en el tablero:** `<app-pet-viewer>` chico en esquina no jugable de `ptcgl-board`,
   `pointer-events:none`, z-index bajo las cartas, mi mascota + la del oponente. Respeta `prefers-reduced-motion`.
7. **Switcher en perfil + toggle global:** elegir/activar/desactivar mascota en el perfil; un switch global
   (preferencia persistida) que la prende/apaga en tablero y VS. Backend: agregar "desactivar" (active=null)
   a `setActivePet` si falta.

### Definición de "hecho" (Fase 1)
- Se ve la mascota 3D en el tablero (mía y del oponente) sin tapar ni bloquear la zona de juego.
- La pantalla VS aparece al encontrar partida con la mascota detrás de cada jugador.
- Mewtwo muestra animación; el resto rota estático; los sin modelo muestran silueta.
- Se puede cambiar/activar/desactivar la mascota desde el perfil y el toggle global funciona.
- Build FE verde (`ng build`), lint OK, sin romper tests existentes. PR a `develop` con review.

### Fuera de alcance de Fase 1 (no tocar todavía)
Cuentas/`externalUserId` (Fase 2), códigos/canje (Fase 3), compra real en tienda (Fase 4).
La tab "CANJEAR" y la compra quedan **mockeadas** hasta sus fases.

---

## PROGRESO — actualizado 2026-06-23

**PR #123 mergeado a `develop`** (incluye `93b07cb`, sync de emotes) y **deployado a tcg.lmstores.com**
(jar + bundle FE actualizados, backend reiniciado, verificado `200` en prod y local:8090).

**PR #126** (`feature/pet-shop-purchase` → `develop`, Fase 3 + Fase 2 parcial) abierto desde 2026-06-22.
Tenía conflicto en `BE/docs/api_doc/swagger.json` (artefacto generado) contra los cambios de prize-selection
mergeados a `develop` en el medio — resuelto 2026-06-23 mergeando `develop` y regenerando el spec desde
`/v3/api-docs` con el código ya combinado. De paso salió a la luz un test desactualizado
(`PlayerServiceTest.createPlayer_ValidData_ShouldReturnPlayer`, stubbing de `modelMapper.map` que ya no
se usa tras `73bca7de`) — corregido. Build local verde (1985 tests, 0 failures). El PR quedó `MERGEABLE`
pero el CI de GitHub Actions no corre por un problema de **billing de la organización** ("recent account
payments have failed or your spending limit needs to be increased") — no es un fallo de código, hay que
resolverlo en Settings → Billing antes de poder mergear con checks verdes.

### Hecho
- **Fase 1 (slice visual): ✅** mergeada antes en PR #118 (mascota en tablero + pantalla VS + toggle/switcher + pet-viewer con clips).
- **Fase 4 (tienda real): ✅** comprar mascotas con **monedas del backend** (`CoinService`), precios por rareza **COMMON 1000 / RARE 3000 / LEGENDARY 8000**, **una de cada** por jugador. Endpoint `POST /players/{id}/pets/purchase`, pestaña **MASCOTAS** en la tienda.
- **Thumbnails de las 20 mascotas:** 6 con render 3D (las que tienen GLB) + arte oficial 2D para las 14 sin modelo (migración **V50**, script `FE/scripts/fetch-pet-artwork-thumbnails.mjs`).
- **Fix 409 al comprar** (migración **V51**): el CHECK de `player_pets.source` ahora incluye `PURCHASE`/`REDEEM`. Test de integración con Postgres real.
- **Preview 3D en la tienda:** panel a la derecha (no popup), modelo rotable sin fondo/base, sin auto-rotate.
- **Mascotas en el tablero:** rival a la **izquierda**, propia a la **derecha**, más grandes, orientadas hacia el tablero, sin auto-rotate. Tablero a **pantalla completa** + **fondo de arena** mejorado.
- **Emotes/baile:** la mascota propia animada (hoy **solo Mewtwo**) muestra botón 😄 → **👋 Saludar** (greet) / **💃 Bailar** (victory/Boom_Dance). **Sincronizado al rival por WebSocket** (`EmoteController` → `/topic/game/{id}/emote`; FE `ws.sendEmote`/`emotes$`).
- **Fix WS (mulligan trabado):** un jugador se suscribe **solo a su topic filtrado** `/state/{playerId}` (el topic base de espectador nulaba las `options` de la decisión).
- **Fix backend EVOLVE del activo** (`targetBenchIndex -1`) — venía de la rama previa, ya en develop.
- **Fase 3 (códigos canjeables): ✅ completa, commiteada y pusheada.** Tabla `pet_redeem_codes` (migración **V52**), claim atómico (`UPDATE ... WHERE is_redeemed = false`) para evitar carrera entre canjes concurrentes, endpoint `POST /players/{id}/pets/redeem` (`source = REDEEM`), rate-limit in-memory (5 intentos/min por jugador, `RedeemCodeRateLimiter` → 429) y pestaña **CANJEAR** de la tienda cableada al endpoint. Formato de código `POKE-XXXX-XXXX`, mapeo fijo por lote (`batch`). 21 tests unitarios en `PetServiceImplTest`. Script standalone `scripts/generate-pet-redeem-codes.mjs` (sin DB, genera `.sql` para aplicar a mano + `.txt` con la lista para imprimir).
- **Fase 2 (cuentas / sync sitio externo): ✅ completa, ambos lados.** `73bca7de` agregó: columna `external_user_id` en `players` (migración **V53**), `WebhookGameEventListener` + `CompositeGameEventPublisher` (fanout del evento match-result), y `ExternalAuthService` en el FE (captura `?uid=` del query string al abrir el TPI desde el sitio, restaurando la ruta `''` de `SplashPage`). El 2026-06-23 se agregó el canal bidireccional explícito (Canal C, ver `INTEGRACION_SITIO_EXTERNO_CONTRATO.md`): `POST /integration/users` (sitio → TPI, crea/vincula un player — `IntegrationController` + `PlayerServiceImpl.linkOrCreateExternalPlayer`, idempotente por `externalUserId`/`email`) y el POST saliente del TPI hacia el sitio cuando alguien se registra in-game sin `?uid=` (`WebhookOutboundService.syncNewPlayerAccount`, fire-and-forget). Del lado del sitio (`BD_II_TPI 1/TP`, repo separado), `POST /api/tcg/users` quedó implementado y probado manualmente end-to-end ese mismo día.

### Pendiente / próximos pasos
- [x] **Deploy del último commit** (`93b07cb`, sync de emotes) — hecho 2026-06-22.
- [x] **Mergear PR #123** a `develop` — hecho 2026-06-22.
- [x] **Fase 3 (códigos canjeables)** — hecho 2026-06-22, commiteada y pusheada en PR #126.
- [x] **Resolver conflicto de PR #126** (`swagger.json` + test desactualizado tras el merge de `develop`) — hecho 2026-06-23.
- [x] **Mergear PR #126** a `develop` — hecho 2026-06-23.
- [x] **Completar Fase 2, ambos lados:** `POST /integration/users` (sitio → TPI) + sync saliente TPI → sitio + `POST /api/tcg/users` del lado del sitio — hecho 2026-06-23.
- [ ] Confirmar visualmente la **orientación** de las mascotas en el tablero (puesto ±35° a ojo; invertir el signo si miran para afuera).
- [ ] **Emotes para más Pokémon:** hoy solo Mewtwo tiene GLB animado; el resto necesita modelos con clips (como se hizo con Mewtwo via `merge-mewtwo-animations.mjs`).
- [ ] Posible unificación del **doble sistema de monedas** (sobres usan localStorage; mascotas usan backend).
