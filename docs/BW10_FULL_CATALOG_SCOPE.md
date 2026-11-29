# BW10 Full Catalog Scope

> Fecha original: 2026-05-29 · Actualizado: 2026-05-30 con conteos reales post-migraciones.

## Decisión

El alcance vigente del catálogo soportado es **`xy1` + `bw10`** como sets completos.

ACE SPEC no define el alcance de `bw10`. ACE SPEC es **una regla de construcción de mazos**: un mazo puede incluir 0 o 1 carta con subtipo `ACE SPEC`, sin importar que el resto de cartas `bw10` también sean válidas para catálogo y deck builder.

## Estado actual (verificado 2026-05-30)

Conteo real en BD tras V1–V13:

| Set | Cartas en BD | Migraciones |
|-----|--------------|-------------|
| `xy1` | **149** | V2 (146 originales) + V13 (3 nuevas: Switch xy1-147, Lysandre xy1-148, Pokémon Catcher xy1-149) |
| `bw10` | **105** | V5 (4 ACE SPEC: G Booster, G Scope, Master Ball, Scoop Up Cyclone) + V6 (set parcial) + V10 (faltantes) − V11 (eliminó 8 energías inventadas bw10-106..113 que no existen en la API oficial) |
| **Total** | **254** | — |

Validado por `PostgresFlywayIntegrationTest` (cuando Docker está disponible).

## Notas pendientes

- Algunas cartas de `bw10` aún pueden tener ataques/reglas/habilidades incompletas en el seed; cualquier ajuste debe hacerse en **migración nueva** (V15+) para no romper checksums de Flyway. V14 ya está aplicada (guard `IF NOT EXISTS` en `games.version`).
- El motor de efectos **no debe asumir que `bw10` es sólo ACE SPEC**. Los grupos G4–G8 ya integraron cartas bw10 no-ACE-SPEC.

## Decisión tomada (2026-05-30)

- **Seed xy1**: se mantienen los IDs custom `xy1-147/148/149` (Switch, Lysandre, Pokémon Catcher) porque el `EffectRegistry` los usa como clave. Las imágenes rotas se corrigen en V15 (`image_url` actualizado a su printing real en XY-era). Ver `docs/HANDOFF_CIERRE_C1_C2.md` sección "Descubrimiento importante" para el contexto completo.

## Próximo trabajo

1. ~~Migración nueva que complete cartas faltantes de `bw10`.~~ ✅ Hecho en V6 + V10 + V11.
2. [COMPLETADO ✅] Agregar tests de integridad de seed que cuenten `xy1` y `bw10` por supertype y detecten cartas sin datos jugables. (Sugerido en `docs/ToDo_List/2026-05-30-auditoria-integral.md` Ola 4.)
3. [COMPLETADO ✅] Reporte de cobertura de efectos post-G8: separar cartas soportadas / parcialmente soportadas / no soportadas. (Discutido en `docs/superpowers/plans/2026-05-29-effects-engine-architecture.md` §4.)
