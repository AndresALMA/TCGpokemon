# Guía de Sesiones — TPI Pokémon TCG

> Referencia rápida para retomar el trabajo después de cualquier corte.
> Última actualización: **2026-06-05**.

---

## Estado Actual

| Checkpoint | Estado | Notas |
|------------|--------|-------|
| **C0** — Baseline técnico | ✅ | CORS, excepciones, cliente externo. |
| **C1** — PostgreSQL + catálogo soportado | ✅ | 54 migraciones Flyway aplicadas. 461+ cartas certificadas (xy1 + bw10 + sv3pt5). 2 jugadores demo. `PostgresFlywayIntegrationTest` corre con Testcontainers. |
| **C2** — Deck Builder backend | ✅ | 6 reglas de validación cubiertas (60 exactas, ≤4 copias, ≥1 Basic, ≤1 ACE SPEC, ≤4 Special Energy, catálogo). CRUD completo. |
| **C3** — Modelos de dominio | ✅ | Jerarquía Card / PokemonCard / TrainerCard / EnergyCard, PokemonInPlay, StatusEffectSet, PlayerAction sealed, GameEvent records. |
| **C4** — Game Engine completo | ✅ | 11/11 escenarios obligatorios §4.8 cubiertos. JaCoCo gate ≥90% en RuleValidator + DamageCalculator + StatusEffectManager. Aislamiento sin Spring/JPA/WS verificado. |
| **C5** — REST + WS + Efectos | ✅ | REST, WebSocket STOMP, DTO security §5.5 y efectos G1–G8 entregados. |
| **C6** — FE Deck Builder | ✅ | Deck Builder, validaciones live, servicios FE tipados y modelo sin `any` en runtime. |
| **C7** — FE Tablero + WS | ✅ | Lobby, tablero jugable, drag & drop, reconexión WS y acciones principales integradas. |
| **C8** — Performance, E2E, JaCoCo global, docs finales | ✅ | Patrón State, JaCoCo global ≥80%, 5/5 tests de integración con Testcontainers, seed temático, docs y E2E smoke Playwright. |

Estado auditado: ver `docs/reaudit_2026-06-01.md`.

---

## Stack

| Capa | Tecnología | Versión |
|------|-----------|---------|
| Backend | Spring Boot | 3.4.x |
| Java | OpenJDK | 21.0.10 |
| Build | Maven | 3.9.15 |
| DB | PostgreSQL | 16 local via Docker Compose |
| Migraciones | Flyway | 11.14.1 |
| Cobertura | JaCoCo | 0.8.12 (gate ≥90% en 3 clases críticas; gate global ≥80%) |
| Tests | JUnit 5 + Mockito + Testcontainers 1.21.4 | — |
| Frontend | Angular | 21 |
| WebSocket | STOMP sobre Spring WebSocket | — |

## Cómo levantar

```powershell
cd BE
$env:DB_URL='jdbc:postgresql://localhost:5432/pokemon_tcg?options=-c%20TimeZone=UTC'
$env:DB_USERNAME='postgres'
$env:DB_PASSWORD='postgres'
$env:JAVA_TOOL_OPTIONS='-Duser.timezone=UTC'
$env:POKEMON_TCG_SYNC_ENABLED='false'      # true para sync con API externa al arrancar
.\mvnw.cmd spring-boot:run
```

- API en: `http://localhost:8080`
- Swagger: `http://localhost:8080/swagger-ui.html`
- WebSocket: `ws://localhost:8080/ws` (STOMP)

### Frontend

```powershell
cd FE
npm install
npm start
```

App en `http://localhost:4200`.

### Si la base está vacía (migraciones no aplicadas)

```powershell
cd BE
.\mvnw.cmd flyway:migrate "-Dflyway.url=$env:DB_URL" "-Dflyway.user=$env:DB_USERNAME" "-Dflyway.password=$env:DB_PASSWORD"
```

---

## Migraciones Flyway aplicadas

| Versión | Descripción |
|---------|-------------|
| V1 | Esquema inicial (player, card, deck, deck_card, etc.). |
| V2 | Seed xy1 (146 cartas — custom, no es XY Base Set real, decisión documentada en `BW10_FULL_CATALOG_SCOPE.md`). |
| V3 | Tabla `attack_costs`. |
| V4 | Posiciones en `deck_card`. |
| V5 | Seed bw10 ACE SPEC (4 cartas). |
| V6 | Seed bw10 completo (set parcial). |
| V7 | Índices + constraint en `deck_cards`. |
| V8 | `game_session` + `game_action_log`. |
| V9 | Fix URLs de imágenes xy1. |
| V10 | Seed bw10 cartas faltantes. |
| V11 | Eliminación de bw10-106..113 (energías inventadas que no existen en la API oficial — el set real va hasta bw10-105). |
| V12 | Fix FK en `game_players.deck_id` (ON DELETE SET NULL). |
| V13 | Seed Switch, Lysandre, Pokémon Catcher (xy1-147..149). |
| V14 | Guard `IF NOT EXISTS` en columna `games.version` (previene error en re-deploy). |
| V15 | Fix `image_url` de xy1-147/148/149 (Switch/Lysandre/Pokémon Catcher) apuntando a su printing real XY-era. |
| V16 | PK/deduplicación de `attack_costs`. |
| V17 | `games.version` no nulo con default seguro. |
| V18 | Índice para `game_players.game_id`. |
| V19 | Seed deck temático Charizard EX. |
| V20 | Visibilidad pública de mazos. |
| V21 | Alineación de columnas de auditoría e índice redundante. |

---

## Variables de entorno BE

| Variable | Default | Uso |
|----------|---------|-----|
| `DB_URL` | — | Conexión PostgreSQL. |
| `DB_USERNAME` | — | Usuario BD. |
| `DB_PASSWORD` | — | Password BD. |
| `POKEMON_TCG_API_KEY` | sin clave | API key opcional para pokemontcg.io. |
| `POKEMON_TCG_CONNECT_TIMEOUT` | (configurable) | Timeout de conexión al cliente externo. |
| `POKEMON_TCG_READ_TIMEOUT` | (configurable) | Timeout de lectura. |
| `POKEMON_TCG_SYNC_ENABLED` | `true` | Si `true`, sincroniza xy1 + bw10 desde API al arrancar. |
| `cors.allowed-origins` | `http://localhost:4200` | Lista CSV de orígenes permitidos. |

---

## Convenciones del equipo

- **Branches**: `feature/backend-*`, `feature/fe-*`, `feature/db-*`, `feature/ws-*`, `feature/test-*`, `docs/*`, `hotfix/*`. Ver `docs/GITFLOW.md`.
- **Commits**: Conventional Commits (`feat(scope):`, `fix(scope):`, `test(scope):`, `docs(scope):`, `chore(scope):`). NO `Co-Authored-By: Claude ...` (regla del proyecto).
- **PRs**: siempre desde feature branch hacia `develop`, mínimo 1 review, CI verde.
- **Nunca commit directo a `main` ni `develop`**.

---

## Rama actual

`develop` actualizado y usado como base de trabajo. No commitear directo a `develop`; abrir PR desde rama feature/docs/test/fe/backend según corresponda.

---

## Próximos pasos sugeridos

Ordenados por prioridad actual:

1. Mantener Docker Desktop activo al validar backend para que Testcontainers no saltee integración PostgreSQL.
2. Dejar E2E Playwright para el cierre: corregir el health check de `tests/e2e/check-servers.ts` y cubrir un flujo más representativo si el tiempo lo permite.
3. Mantener documentación final sincronizada con `develop` antes de release.
