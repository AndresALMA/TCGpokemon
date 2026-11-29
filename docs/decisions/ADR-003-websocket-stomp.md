# ADR-003 — WebSocket STOMP con SockJS para sincronización en tiempo real

**Estado:** Aceptado  
**Fecha:** 2026-05-15

## Contexto

El tablero de juego requiere que ambos jugadores vean el estado actualizado inmediatamente después de cada acción, sin polling.

## Decisión

Se usa Spring WebSocket con STOMP sobre SockJS. Cada acción exitosa dispara `GameStateBroadcaster.broadcastState()` que publica el `GameState` filtrado por jugador en `/topic/game/{gameId}`. Los errores se envían al canal personal `/queue/errors`.

El endpoint `/ws` requiere que `setAllowedOriginPatterns()` se configure **antes** de `.withSockJS()` — la orden importa porque `SockJsServiceRegistration` bloquea la configuración posterior.

## Consecuencias

**Positivas:**
- Latencia sub-100 ms para actualizaciones de estado.
- SockJS provee fallback HTTP para entornos sin WebSocket nativo.
- STOMP permite routing por topic sin lógica manual de broadcast.

**Negativas:**
- Las conexiones WebSocket son stateful — la reconexión requiere reenviar el estado completo via `/api/games/{id}/reconnect`.
- Configuración de CORS más delicada que REST puro.
