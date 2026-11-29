# Pendientes Vigentes — TPI Pokémon TCG

> Estado al 2026-06-24: C8 entregado. Items marcados como resueltos ya no bloquean entrega.

> Actualizado: 2026-06-05.

## Fuente de verdad

El estado auditado más reciente está en:

→ **[`docs/reaudit_2026-06-01.md`](../reaudit_2026-06-01.md)**

El estado de tareas completadas está en:

→ **[`docs/Done_List/progress.md`](../Done_List/progress.md)**

## Pendientes reales actuales

### Validación local

1. **Docker Desktop debe estar activo para validar Testcontainers.**
   - Con Docker apagado, Maven termina con tests de integración salteados.
   - Con Docker activo, la corrida verificada el 2026-06-05 dio `449 tests, 0 failures, 0 errors, 0 skipped`.

2. **E2E Playwright queda para el cierre.** [Resuelto post-C8 ✅]
   - Playwright ya tiene smoke tests de lobby y game board.
   - Falta revisar el health check de `FE/tests/e2e/check-servers.ts`, que consulta una ruta vieja (`/api/dictionaries`) en lugar de un endpoint vigente como `/ping`. [Resuelto post-C8 ✅]
   - Si queda tiempo, ampliar con un flujo más representativo: auth/mock, crear mazo, entrar a partida y ejecutar un turno básico.

### Deuda menor aceptada

- Players demo en entornos productivos (`player1`/`player2`): no bloquea rúbrica local, pero conviene revisar antes de un despliegue real. [Pendiente]
- Seed `xy1` custom: decisión aceptada para sostener compatibilidad del proyecto.
- Algunos documentos históricos de `docs/ToDo_List/` conservan planes viejos por trazabilidad; no deben usarse como estado actual sin contrastar con `CLAUDE.md`, `docs/reaudit_2026-06-01.md` y código en `develop`.

## Cerrado en develop

- C6 Deck Builder FE.
- C7 tablero + WebSocket.
- C8 State pattern, JaCoCo global ≥80%, 5/5 integración BE con Testcontainers, docs y seed temático.
- Fixes de auditoría NC/NW/DB principales listados en `docs/reaudit_2026-06-01.md`.
