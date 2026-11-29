# `docs/Errors/`

Carpeta con documentación de manejo de errores y excepciones.

## Contenido

- **`error_handling.md`** (histórico parcial) — handlers iniciales (503/400/500). Ver banner arriba del archivo para el mapeo HTTP vigente.

## Mapeo HTTP vigente (Plan Maestro §5.6)

| Código | Excepción | Uso |
|--------|-----------|-----|
| 400 | `BadRequestException` | DTO inválido, parámetros mal formados, regla de validación de mazo. |
| 404 | `ResourceNotFoundException` | Recurso inexistente (carta, mazo, juego, jugador). |
| 409 | `InvalidTurnException` | Turno/fase incorrectos, juego ya terminado. |
| 422 | `RuleViolationException` | Regla de dominio violada (energía insuficiente, evolución bloqueada, retiro con Sleep/Paralyzed). |
| 500 | `Exception` (catch-all) | Bug. NO debe filtrar stack trace ni detalles internos al cliente. |

Handler: `BE/src/main/java/ar/edu/utn/frc/tup/piii/exceptions/GlobalExceptionHandler.java`.

## Pendiente

- Sanitizar `handleExternalApiException` para no leakear `e.getMessage()` crudo (auditoría 2026-05-30, IM7).
