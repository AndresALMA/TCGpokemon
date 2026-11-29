# Contrato de Integración — TPI ↔ pokemon.lmstores.com

> Diseño del contrato entre el **TPI Pokémon TCG** (Spring Boot, PostgreSQL) y el **sitio externo**
> `pokemon.lmstores.com` (Node + MongoDB + Redis). Agregado opcional post-C8 (no afecta el rubric).
> Contexto: ambos corren en el **mismo server (leito)** → la comunicación server↔server es por `localhost`.
> Ver también: memorias `external-site-integration` y `project-deploy-tpi-leito`.

---

## Topología (post-deploy)

```
leito server
 ├─ TPI            :8090   (Spring Boot — API + WS + Angular)
 ├─ pokemon site   :3005   (Node — mascotas/puntos, MongoDB + Redis)
 └─ Redis          :6379   (compartible para pub/sub)
```

Como están en la misma máquina, **no hace falta pasar por el tunnel** para que se hablen:
`http://localhost:8090` ↔ `http://localhost:3005`. Cero latencia de red, sin exponer nada público.

---

## Canal A — Resultado de partida (server → server) · **núcleo**

**Para qué:** cuando una partida termina, el TPI avisa al sitio para que sume puntos al jugador
(y eventualmente alimente/evolucione su mascota).

**Disparador (lado TPI):** el engine ya emite `GameFinishedEvent` (patrón Observer). Se agrega un
observer concreto (`WebhookGameEventListener`) que, ante ese evento, hace el POST. **No** se toca la
lógica del engine — solo se suma un listener, igual que `WebSocketGameEventPublisher`.

**Endpoint (lado sitio externo):**
```
POST http://localhost:3005/api/tcg/match-result
Content-Type: application/json
X-TCG-Webhook-Secret: <token compartido>
```

**Payload:**
```json
{
  "eventId": "f1c2…",            // UUID — clave de idempotencia (dedupe de reintentos)
  "gameId": "abc-123",
  "occurredAt": "2026-05-31T23:10:00Z",
  "reason": "prizes",            // prizes | empty_deck | concede
  "winner": { "playerId": "p1", "externalUserId": "USER123", "playerName": "Ash" },
  "loser":  { "playerId": "p2", "externalUserId": "USER456", "playerName": "Gary" },
  "turns": 14
}
```

**Respuesta esperada del sitio:** `200 OK` (o `202`). Body opcional:
```json
{ "ok": true, "pointsAwarded": { "p1": 50, "p2": 10 } }
```

**Reglas de robustez (lado TPI):**
- **Fire-and-forget asíncrono:** el POST NO bloquea ni hace fallar la partida. Si el sitio está caído,
  la partida termina igual.
- **Idempotencia:** `eventId` único por partida; el sitio descarta duplicados (clave en Mongo).
- **Reintentos:** 3 intentos con backoff; si todos fallan, se **loguea** (regla "no silent failures"),
  no se traga el error.
- **Seguridad:** header `X-TCG-Webhook-Secret` (mismo token en env de ambos lados). Aunque sea
  localhost, evita POSTs espurios. El token vive en variables de entorno, **nunca en git**.

---

## Canal A2 — Monedas/logros por partida (server → server) · implementado 2026-06-25

**Para qué:** además de los puntos de Canal A (ganar/perder), el TPI reporta las monedas in-game
ganadas (`CoinService`) y los logros desbloqueados, para que el sitio las refleje como `balance`
gastable en su tienda. Disparado desde `GameCommandServiceImpl.handleGameOver` vía
`WebhookOutboundService.notifyGameEnded`, fire-and-forget, **solo si el jugador está vinculado**
(`externalUserId` no nulo) — si no, no se manda nada.

**Endpoint (lado sitio externo):**
```
POST http://localhost:3005/api/tcg/game-ended
X-TCG-Webhook-Secret: <token compartido>
Content-Type: application/json

{ "externalUserId": "USER123", "playerId": 42, "coinsEarned": 150, "achievements": ["FIRST_WIN"] }
```

**Efecto en el sitio:** suma `coinsEarned` 1:1 al campo `balance` de la cuenta vinculada (`$inc`)
y agrega los códigos de `achievements` al array `achievements` del usuario (`$addToSet`, sin
duplicados). Disponible para mostrarse como insignias en el perfil del sitio.

---

## Canal B — Reacciones de la mascota en vivo (durante la partida) · *opcional*

**Para qué:** que la mascota del sitio reaccione mientras se juega (idle, ataque, KO, fin).

Dos formas posibles (elegir una al implementar):

### B1 — Redis pub/sub (recomendado ahora que comparten server)
El TPI publica eventos livianos en un canal Redis; el sitio (ya usa Redis) se suscribe.
- Canal: `tcg:game:{gameId}:events`
- Mensaje: `{ "type": "attack|knockout|turn_start|game_end", "playerId": "p1", "at": "ISO" }`
- **Pro:** desacoplado, real-time, sin HTTP. **Contra:** suma un publisher Redis al backend del TPI.

### B2 — Frontend → sitio (sin tocar el backend del TPI)
El Angular del TPI (cuando tenga el cliente WS de C7) reenvía eventos al sitio vía una API simple.
- `POST http://localhost:3005/api/tcg/pet-event` con `{ userId, gameId, type, at }`
- **Pro:** no toca el backend del TPI. **Contra:** depende del FE abierto; menos confiable que B1.

---

## Canal C — Alta/vínculo de cuentas (server → server, bidireccional) · implementado 2026-06-23

**Para qué:** complementa el mapeo de identidad de abajo con un camino explícito de creación/vínculo
de cuentas en ambos sentidos, en vez de depender solo de que el sitio lance el TPI con `?uid=`.

### Sitio → TPI
```
POST http://localhost:8090/integration/users
X-Webhook-Secret: <token compartido>
Content-Type: application/json

{ "externalUserId": "USER123", "username": "Ash", "email": "ash@pokemon.com" }
```
El TPI busca un player por `externalUserId` (idempotente, lo devuelve si ya existe), si no por
`email` (lo vincula seteando `externalUserId`), y si no existe ninguno crea un player nuevo con
mazo Starter Set. Devuelve `200` con el `Player`. `400` si el username ya está tomado por otra
cuenta. Implementado en `IntegrationController` / `PlayerServiceImpl.linkOrCreateExternalPlayer`.

### TPI → sitio
```
POST http://localhost:3005/api/tcg/users
X-TCG-Webhook-Secret: <token compartido>
Content-Type: application/json

{ "playerId": 42, "username": "Ash", "email": "ash@pokemon.com" }
```
Disparado por `PlayerServiceImpl.createPlayer` cuando el registro **no** vino con un `externalUserId`
(o sea, no fue lanzado desde el sitio) — fire-and-forget vía `WebhookOutboundService.syncNewPlayerAccount`,
no bloquea el alta. Respuesta esperada del sitio: `{ "externalUserId": "USER123" }`; si la trae, el TPI
guarda el vínculo. Si el sitio no está configurado/levantado, solo se loguea el error (no silent failures).

**Lado del sitio: ✅ implementado y verificado 2026-06-23** en `controllers/tcgController.js` /
`routes/tcg.js` (repo `BD_II_TPI 1/TP`, separado de este). `syncUser` valida el secreto, busca por
`email` (idempotente — devuelve el `_id` existente), resuelve colisión de `username` agregando un
sufijo (`-tcg####`), y crea el usuario con `role: user`, `balance: 1000`, `tcgPoints: 0`,
`tcgPlayerId` (referencia al player del TPI) y una password aleatoria **inutilizable** (la cuenta
nace del lado del TPI; no hay flujo de "recuperar contraseña" en el sitio, así que todavía no se
puede loguear ahí con ella — solo sirve para que `awardPoints` del Canal A le sume puntos).
Probado manualmente end-to-end contra Mongo/Redis reales: 401 sin secreto, creación, idempotencia
por email, 400 en payload incompleto, y resolución de colisión de username — los 5 casos OK.

---

## Canal D — Gasto de coins en el TPI → descuento en el sitio (server → server) · implementado 2026-06-25

**Para qué:** unificar la moneda. Cuando el jugador gasta coins en el TPI (mascotas, cosméticos),
el sitio refleja el mismo gasto en su `balance` — son dos balances en espejo, no una fuente de
verdad única (riesgo aceptado: pueden desincronizarse si un webhook falla, igual que los demás
canales).

**Disparador (lado TPI):** `CoinServiceImpl.spendCoins` — único choke point de gasto de coins
(incluye `PetServiceImpl` y, tras el fix de esta vuelta, `CosmeticsServiceImpl`). Tras deducir,
llama `WebhookOutboundService.notifyCoinsSpent`, fire-and-forget, omitido si el jugador no está
vinculado.

```
POST http://localhost:3005/api/tcg/coins-spent
X-TCG-Webhook-Secret: <token compartido>
Content-Type: application/json

{ "externalUserId": "USER123", "amount": 500, "transactionId": "f1c2…" }
```

**Lado del sitio:** `coinsSpent` en `tcgController.js` — valida secreto, dedup por
`transactionId` (reusa `tcg_webhook_events`), `$inc balance: -amount`. El balance puede quedar
negativo (sin piso), igual que el `$inc` de Canal A2.

---

## Canal E — Compra de cartas en el sitio → coins + cartas en el TPI (server → server) · implementado 2026-06-25

**Para qué:** que comprar una carta en `pokemon.lmstores.com` también otorgue esa carta en el TPI
y descuente la moneda unificada, completando el otro sentido del Canal D.

**Bloqueo de catálogo:** el sitio vende cartas de *Pokémon TCG Pocket* (sets tipo "Paldean Wonders
B2a"), incompatibles con el catálogo jugable del TPI (454 cartas reales `xy1`/`bw10`/`sv3pt5`, ver
`docs/CARD_CATALOG.md`). Solución: el script `scripts/tag-tcg-playable-cards.js` (repo del sitio)
matchea por nombre contra `GET /cards` del TPI y tagea `tcgCardId`/`tcgSetCode` en los docs de
`cartas` que tengan equivalente jugable — el resto sigue siendo solo coleccionable en el sitio.

**Disparador (lado sitio):** `comprasController.completarCompra`, después de confirmar la compra
(transacción Mongo o fallback) — `notifyTcgPurchase`, fire-and-forget, no bloquea la respuesta.

```
POST http://localhost:8090/integration/purchases
X-Webhook-Secret: <token compartido>
Content-Type: application/json

{ "externalUserId": "<_id de Mongo del comprador>", "transactionId": "<_id de la compra>",
  "totalPrice": 300, "cardIds": ["xy1-42"] }
```
`cardIds` son los `tcgCardId` de las cartas tagueadas que estaban en la compra (deduplicados); las
no tagueadas no aparecen ahí (quedan solo en `usuario.collection` del sitio, como siempre).

**Lado del TPI:** `IntegrationController.syncPurchase` / `ExternalPurchaseServiceImpl.applyPurchase`
— dedup por `transactionId` (tabla `purchase_webhook_events`, migración V58), busca el player por
`externalUserId`; si no existe, solo loguea y no aplica nada (la compra del sitio ya es un hecho,
el TPI no puede vetarla). Si existe: `CoinService.adjustCoinsUnchecked(playerId, -totalPrice)`
(permite negativo, sin el guard de `spendCoins`) y, por cada `cardId` válido en el catálogo, otorga
o incrementa el `PlayerCardEntity` (tope de 4 copias, igual que los sobres del Battle Pass).

---

## Mapeo de identidad — DECIDIDO: lanzar el TPI desde el sitio

El sitio es el **punto de entrada**. Al abrir el juego le pasa su `userId` al TPI; el TPI lo guarda
como referencia del jugador (`externalUserId`) y lo devuelve en el webhook. Mapeo directo, sin tabla
de vinculación extra.

```
pokemon.lmstores.com
   └─ [Jugar TCG] ──→ http://…/?uid=USER123&token=…
                          │
                 el TPI guarda uid como externalUserId del player
                          │
   webhook match-result: { winner: { externalUserId: "USER123" } }
                          │
              el sitio suma puntos directo a USER123
```

**Implicancias:**
- **Frontend TPI:** al cargar, lee `uid` (y `token`) del query string y lo asocia al jugador que crea.
  Encaja con el flujo de C7 (entrada al lobby). Si no viene `uid`, el TPI funciona standalone (modo
  invitado, sin puntos).
- **Backend TPI:** el modelo de jugador guarda un campo opcional `externalUserId`; el webhook de
  Canal A lo incluye en `winner`/`loser`.
- **Token:** opcional para validar que el `uid` es legítimo (el sitio firma un JWT corto; el TPI lo
  reenvía en el webhook y el sitio lo verifica). Para la demo puede arrancar sin verificación.

---

## Pendientes antes de implementar (post-C8)
- [x] Mapeo de identidad: **lanzar el TPI desde el sitio con `uid`** (resuelto).
- [ ] FE: leer `uid`/`token` del query string al entrar y asociarlo al jugador (encaja en C7).
- [ ] BE: campo `externalUserId` en el jugador + incluirlo en el webhook.
- [ ] Acordar el esquema exacto de puntos (cuánto por victoria/derrota/participación) — lo define el sitio.
- [ ] Elegir B1 (Redis) o B2 (frontend) para las reacciones en vivo.
- [ ] Token del webhook en envs de ambos lados.
- [ ] Confirmar el path real del endpoint en el sitio (`/api/tcg/...`).
