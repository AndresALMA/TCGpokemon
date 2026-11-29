# Índice de Documentación — Pokémon TCG TPI (2w1-04)

> **Punto de entrada único** a toda la documentación del proyecto. Cada documento vive en su
> propio archivo; este índice solo **enlaza y resume en una línea**. Si buscás el informe formal
> para la entrega/defensa, andá a [`informe_final.md`](./informe_final.md).

---

## 1. Empezar acá (Onboarding)

| Documento | Qué contiene |
|-----------|--------------|
| [`README.md`](../README.md) | Overview del proyecto, stack tecnológico, instrucciones de ejecución |
| [`DEV-SETUP.md`](../DEV-SETUP.md) | Setup en Windows: Docker/PostgreSQL, Java/Maven, npm |
| [`BE/BACK_INSTRUCTIONS.md`](../BE/BACK_INSTRUCTIONS.md) | Backend CLI-first: variables de entorno, comandos Maven |
| [`docs/0_Guia_TPI.md`](./0_Guia_TPI.md) | Ramp-up rápido: estado actual y próximos pasos |

## 2. Arquitectura y Decisiones

| Documento | Qué contiene |
|-----------|--------------|
| [`docs/ARQUITECTURA_PATRONES.md`](./ARQUITECTURA_PATRONES.md) | Patrones en práctica: State, Strategy, Chain of Responsibility, Observer, Repository, Facade |
| [`docs/decisions/ADR-001-hexagonal-engine.md`](./decisions/ADR-001-hexagonal-engine.md) | Motor hexagonal: `GameEngine` en Java puro, sin Spring |
| [`docs/decisions/ADR-002-state-pattern-turnphase.md`](./decisions/ADR-002-state-pattern-turnphase.md) | State pattern para fases de turno |
| [`docs/decisions/ADR-003-websocket-stomp.md`](./decisions/ADR-003-websocket-stomp.md) | WebSocket STOMP para sincronización en tiempo real |
| [`docs/PLAN_MAESTRO_PROYECTO_v2.md`](./PLAN_MAESTRO_PROYECTO_v2.md) | Roadmap, roles del equipo, RF/RNF, fases 0–8 |
| [`BE/docs/app_doc/diagrams/`](../BE/docs/app_doc/diagrams/) | Diagramas PlantUML: `class.puml`, `components.puml`, `sequences.puml` |

## 3. Setup y Despliegue

| Documento | Qué contiene |
|-----------|--------------|
| [`docs/DEPLOY.md`](./DEPLOY.md) | Instrucciones de despliegue |
| [`docs/GITFLOW.md`](./GITFLOW.md) | Convención de ramas, reglas de PR, commits |

## 4. Modelo de Datos

| Documento | Qué contiene |
|-----------|--------------|
| [`docs/DataBase/MODELO_DATOS.md`](./DataBase/MODELO_DATOS.md) | **Modelo vigente** (PostgreSQL + Flyway V1–V54) y convenciones de migración |
| [`docs/DataBase/schema_design.md`](./DataBase/schema_design.md) | ⚠️ Histórico (H2, V1–V13) — esquema inicial de Fase 1 |
| [`BE/src/main/resources/db/migration/`](../BE/src/main/resources/db/migration/) | Migraciones Flyway (esquema autodocumentante) |

## 5. Dominio del Juego (TCG)

| Documento | Qué contiene |
|-----------|--------------|
| [`GAME_FLOW.md`](../GAME_FLOW.md) | Spec completa: setup, turnos, ataques, energías, condiciones de victoria |
| [`aprender-page.html`](../FE/src/app/features/lobby/pages/aprender-page/aprender-page.html) | Guía interactiva de aprendizaje del juego para principiantes |
| [`docs/manual_usuario.md`](./manual_usuario.md) | Manual de usuario final |
| [`docs/BW10_FULL_CATALOG_SCOPE.md`](./BW10_FULL_CATALOG_SCOPE.md) | Alcance del catálogo de cartas |

## 6. Integración FE ↔ BE

| Documento | Qué contiene |
|-----------|--------------|
| [`docs/fe-be-connection-map.md`](./fe-be-connection-map.md) | Mapa de endpoints REST + canales WebSocket por página |
| [`docs/INTEGRACION_SITIO_EXTERNO_CONTRATO.md`](./INTEGRACION_SITIO_EXTERNO_CONTRATO.md) | Contrato de integración con sitio externo |
| [`FE/README.md`](../FE/README.md) | Setup del frontend (Angular 21) |
| [`FE/AGENTS.md`](../FE/AGENTS.md) | Best practices de Angular (signals, standalone, OnPush) |
| [`FE/TABLERO_PLAN.md`](../FE/TABLERO_PLAN.md) | Arquitectura visual del tablero de juego |

## 7. Testing y Calidad

| Documento | Qué contiene |
|-----------|--------------|
| [`docs/TESTING.md`](./TESTING.md) | Estrategia de pruebas: unit, integración, E2E y caching del contexto Spring |
| [`docs/coverage_report.md`](./coverage_report.md) | Resumen de cobertura (JaCoCo) |

## 8. Automatización / Scripts

| Documento | Qué contiene |
|-----------|--------------|
| [`scripts/README.md`](../scripts/README.md) | Catálogo de scripts: propósito y cuándo correr cada uno |

## 9. Gestión del Proyecto (histórico)

| Documento | Qué contiene |
|-----------|--------------|
| [`docs/informe_final.md`](./informe_final.md) | Informe formal del TPI (entrega/defensa) |
| [`docs/project_context.md`](./project_context.md) | Snapshot de contexto y reglas de negocio |
| [`docs/GUIA_SESIONES.md`](./GUIA_SESIONES.md) | Guía de sesiones de trabajo |
| [`docs/HANDOFF_CIERRE_C1_C2.md`](./HANDOFF_CIERRE_C1_C2.md) | Handoff de checkpoints C1/C2 |
| [`docs/c7_audit_2026-06-01.md`](./c7_audit_2026-06-01.md) | Auditoría de checkpoint C7 |
| [`docs/reaudit_2026-06-01.md`](./reaudit_2026-06-01.md) | Re-auditoría de estado |

## Convenciones del proyecto

| Documento | Qué contiene |
|-----------|--------------|
| [`CLAUDE.md`](../CLAUDE.md) | Reglas de trabajo (QUESTIONATY, PHASEGUARD, commits, seguridad) |
| [`CLAUDE_COMMANDS.md`](../CLAUDE_COMMANDS.md) | Comandos personalizados |

---

*Última actualización del índice: 2026-06-14. Si agregás un documento nuevo, sumalo a la categoría
que corresponda para mantener esta puerta de entrada completa.*
