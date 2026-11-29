# `docs/DataBase/`

Carpeta con documentación del esquema de base de datos.

## Stack actual

- **PostgreSQL 18.4** como única fuente de verdad.
- **Flyway 11.14.1** para migraciones versionadas.
- **JPA / Hibernate** en modo `validate` (Flyway administra el esquema; las entities deben alinearse a las columnas existentes).

## Migraciones

Las migraciones vigentes están en `BE/src/main/resources/db/migration/V*.sql` (V1 a V54).

Listado y descripción: [`docs/GUIA_SESIONES.md`](../GUIA_SESIONES.md) sección "Migraciones Flyway aplicadas".

**Regla**: nunca editar una migración ya aplicada (rompe checksum). Cualquier ajuste se hace en migración nueva (V14+).

## Contenido

- **`schema_design.md`** (histórico) — describe el esquema H2 inicial de Fase 1. Ver banner arriba del archivo para el contexto.

## Conteo actual de datos

| Tabla | Cantidad |
|-------|----------|
| Cartas xy1 | 149 (146 originales V2 + 3 nuevas V13: Switch, Lysandre, Pokémon Catcher) |
| Cartas bw10 | 105 (V5+V6+V10 − V11) |
| Cartas sv3pt5 | 207+ (Scarlet & Violet — 151) |
| **Total cartas** | **461+ cartas certificadas (xy1 + bw10 + sv3pt5)** |
| Jugadores demo | 2 (player1, player2) |
| Tablas creadas | ~22 |

Fuente: `PostgresFlywayIntegrationTest` (verifica el conteo cuando Docker está disponible).
