# `docs/MicroServices/`

> Carpeta reservada. El proyecto **no usa microservicios** — la arquitectura es un monolito Spring Boot (backend) + Angular (frontend), siguiendo el principio rector del Plan Maestro §1:
>
> ```
> PostgreSQL → Entities/Repositories → Models/DTOs → Engine → Services → Controllers/WebSockets → Frontend
> ```

Si en el futuro se decidiera extraer un servicio (por ejemplo, el motor de efectos como engine independiente), la documentación de esa decisión vendría acá con su ADR correspondiente.

Por ahora, ver:
- [`docs/PLAN_MAESTRO_PROYECTO_v2.md`](../PLAN_MAESTRO_PROYECTO_v2.md) §2 — patrones de diseño aplicados.
- [`docs/superpowers/plans/2026-05-29-effects-engine-architecture.md`](../superpowers/plans/2026-05-29-effects-engine-architecture.md) — arquitectura del registry de efectos (POJO puro, sin Spring).
