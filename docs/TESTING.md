# Testing y Calidad

> Estrategia de pruebas del backend y frontend, con foco en **por qué un fallo de migración
> cascadea** en la suite de integración. Para el resumen de cobertura ver
> [`coverage_report.md`](./coverage_report.md).
>
> Volver al [Índice de Documentación](./INDICE_DOCUMENTACION.md).

---

## 1. Niveles de prueba

| Nivel | Dónde | Qué valida |
|-------|-------|------------|
| **Unitario** | `BE/src/test/.../engine/`, `services/` | Lógica pura del motor (ataques, daño, efectos, fases de turno) sin Spring |
| **Integración** | `BE/src/test/.../*IntegrationTest.java` | Flujos completos con contexto Spring: partidas, validación de mazos, migraciones |
| **Contrato (cartas)** | `BE/src/test/.../certification/`, `EffectsG*Test` | Que cada carta certificada se comporte según su texto impreso |
| **E2E (frontend)** | `FE/tests/e2e/*.spec.ts` (Playwright) | Flujos de UI: lobby, tablero, turnos, validaciones |

## 2. Configuración del contexto de tests (clave)

El proyecto usa **dos configuraciones de base de datos** según el tipo de test. Esto es
fundamental para entender los fallos de CI.

### 2.1 Tests rápidos — H2, sin Flyway (default)

`BE/src/test/resources/application.properties` define el modo por defecto:

```properties
spring.datasource.url=jdbc:h2:mem:testdb;MODE=PostgreSQL;...
spring.jpa.hibernate.ddl-auto=create-drop
spring.flyway.enabled=false          # ← Flyway DESHABILITADO para tests rápidos
pokemon.tcg.sync.enabled=false       # ← sin llamadas externas
```

La mayoría de los tests levantan un H2 en memoria, con el esquema creado por Hibernate
(`create-drop`). **No tocan las migraciones Flyway.** Son rápidos y aislados.

### 2.2 Tests de integración con DB real — PostgreSQL + Flyway

Algunos tests **sí** ejercitan las migraciones reales sobre PostgreSQL (p. ej.
`PostgresFlywayIntegrationTest`, `CertifiedOnlyDeckGameStartTest`, `DeckServiceIntegrationTest`).
Estos cargan un contexto donde **Flyway está habilitado** y corre **todas** las migraciones
`V1..Vn` sobre una base limpia.

> Por eso un error de SQL en una migración **solo lo detectan estos tests**, no los de H2.

## 3. Por qué un fallo de migración produce 80 errores en cascada

Spring Test **cachea el `ApplicationContext`** por configuración. El mecanismo:

1. Una migración Flyway falla (ej: V47 duplicaba V47/V39 → violación de PK en `xy1-11-ex`).
2. El `ApplicationContext` no puede levantar → la primera prueba de esa config falla.
3. Spring marca esa configuración como **rota** y aplica un *failure threshold*: **deja de
   reintentar** cargarla.
4. Cada test siguiente que comparte esa config falla inmediatamente con
   `ApplicationContext failure threshold (1) exceeded`.

**Resultado:** `Tests run: 1482, Failures: 0, Errors: 80`. Los 80 *errors* (no *failures*) son
**ruido en cascada**; la causa raíz es **una sola** — la migración rota. Por eso, al diagnosticar,
hay que mirar el **primer** test que rompe (típicamente uno de DB/integración), no los 80.

### Cómo aislar la causa raíz

```bash
# Correr solo el test que toca Flyway/Postgres revela el error real de SQL:
.\scripts\run-scoped-tests.ps1 PostgresFlywayIntegrationTest
```

Buscar en el log de ese test la excepción de Flyway/SQL subyacente (duplicate key, sintaxis, etc.).

## 4. Ejecución

```bash
# Suite completa del backend (con cobertura JaCoCo):
cd BE && ./mvnw test

# Solo algunas clases (rápido, sin JaCoCo) — ver scripts/README.md:
.\scripts\run-scoped-tests.ps1 EffectsG10Test,EffectsG11Test

# E2E del frontend (Playwright):
cd FE && npm run e2e
```

## 5. Calidad

- **Cobertura:** objetivo JaCoCo **≥ 80%** (ver [`coverage_report.md`](./coverage_report.md)).
- **Baseline de certificación:** el CI valida que el baseline de cartas esté al día con
  `node scripts/audit-card-certification-baseline.mjs --check` (ver
  [`../scripts/README.md`](../scripts/README.md)).
