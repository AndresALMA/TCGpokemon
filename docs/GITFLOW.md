# GitFlow & CI — Guía del equipo

## Estructura de ramas

```
main          ← releases estables (solo via PR desde develop)
  └── develop ← integración continua (todas las features se mergean acá)
        ├── feature/backend-phase-2-...
        ├── feature/fe-decks-...
        ├── feature/db-...
        └── feature/test-...
```

**Regla de oro: nunca commitear directo a `main` ni a `develop`. Siempre feature branch + PR.**

---

## Cómo trabajar día a día

### 1. Empezar una tarea nueva

Siempre partís desde `develop` actualizado:

```bash
git checkout develop
git pull origin develop
git checkout -b feature/<scope>-<descripcion-corta>
```

Ejemplos de nombres válidos:
```
feature/backend-phase-2-deck-validation
feature/fe-catalog-filters
feature/db-game-entities
feature/test-engine-damage-calc
```

### 2. Trabajar y commitear

Commits con Conventional Commits (ver `CLAUDE.md`):

```bash
git add <archivos>
git commit -m "feat(be): add ACE SPEC validation in deck builder"
git commit -m "test(be): add DeckService unit tests for 60-card rule"
git commit -m "fix(db): correct FK order in V1 migration"
```

Hacé commits chicos y frecuentes — es más fácil de revisar y revertir.

### 3. Abrir un Pull Request

Cuando terminás la tarea:

```bash
git push -u origin feature/<tu-branch>
```

Después en GitHub: **base: `develop`** ← compare: `feature/tu-branch`

**Checklist antes de abrir el PR:**
- [ ] El CI verde en tu branch (si ya tiene commits pusheados)
- [ ] No hay archivos sensibles (.env, passwords, API keys)
- [ ] Seguiste el scope del plan (no implementaste Fase N+1)
- [ ] Al menos 1 reviewer asignado

### 4. Code review

- El reviewer aprueba o pide cambios
- **Nunca te mergees tu propio PR sin review** (excepción: hotfix urgente con aviso al equipo)
- Una vez aprobado y con CI verde → merge a `develop`

### 5. Release a main

Cuando un checkpoint está completo y verificado, el Tech Lead mergea `develop` → `main` mediante PR.

```
develop ──PR──▶ main  (tag: v1.0.0-C1, v1.0.0-C2, etc.)
```

---

## CI — GitHub Actions

### Qué hace

El workflow `.github/workflows/ci.yml` corre automáticamente:

| Evento | Cuándo |
|---|---|
| **Push a `develop`** | Cada vez que se mergea un PR a develop |
| **PR hacia `develop`** | Cada commit que pusheás en tu feature branch |
| **PR hacia `main`** | Cuando el Tech Lead abre el PR de release |

**Qué verifica:**
1. Compila el proyecto (`mvn verify`)
2. Corre todos los tests unitarios (Mockito, H2)
3. Corre los tests de integración de repositorios (Testcontainers + PostgreSQL real en Docker)
4. Verifica Checkstyle y PMD

### Cómo leer el resultado

Entrá al PR en GitHub → pestaña **Checks**:

- ✅ **CI passed** → el código compila y todos los tests pasan. Podés mergear.
- ❌ **CI failed** → algo rompió. Hacé click en "Details" para ver qué test falló.
- ⏳ **CI running** → esperá antes de mergear.

Si el CI falla, se sube automáticamente el reporte en `surefire-reports` como artifact (disponible 7 días) para que puedas ver el stack trace sin tener que correr Maven localmente.

### Correr CI localmente antes de pushear

Para no esperar al CI remoto:

```bash
cd BE
mvn verify
```

Si tenés Docker corriendo, los tests de Testcontainers también corren localmente.

Para correr solo los tests rápidos (sin Testcontainers):

```bash
cd BE
mvn test -Dtest="!*RepositoryTest"
```

### Cuando el CI falla en tu PR

1. Leé el log de error en GitHub → "Details" → "Build and test"
2. Reproducí localmente: `cd BE && mvn verify`
3. Arreglá el problema, hacé commit y push — el CI se re-corre automáticamente
4. **No pidas merge con CI rojo** salvo caso de fuerza mayor con aprobación del Tech Lead

---

## Naming de ramas

| Tipo | Prefijo | Ejemplo |
|---|---|---|
| Backend (Spring) | `feature/backend-` | `feature/backend-phase-2-deck-validation` |
| Frontend (Angular) | `feature/fe-` | `feature/fe-board-drag-drop` |
| Base de datos | `feature/db-` | `feature/db-game-entities` |
| WebSockets | `feature/ws-` | `feature/ws-stomp-reconnect` |
| Tests | `feature/test-` | `feature/test-engine-integration` |
| Documentación | `docs/` | `docs/adr-engine-design` |
| Hotfix urgente | `hotfix/` | `hotfix/cors-production` |

---

## Preguntas frecuentes

**¿Puedo pushear directo a develop?**
No. Siempre feature branch + PR. Develop tiene protección de rama.

**¿Qué hago si mi branch tiene conflictos con develop?**
```bash
git checkout develop && git pull origin develop
git checkout feature/mi-branch
git merge develop   # resolvé conflictos, luego commitea
git push
```

**¿Cada cuánto debo mergear develop en mi branch?**
Cada vez que alguien mergea algo a develop que puede afectar tu trabajo. Al menos una vez al día si el equipo está activo.

**¿El CI corre tests de Angular también?**
Todavía no — se agrega cuando arranque Fase 6 (Deck Builder UI). Al 2026-05-30 el frontend sólo tiene `app.spec.ts` (smoke test), no hay suite de tests para servicios/componentes. Ver `docs/ToDo_List/2026-05-30-auditoria-integral.md` Ola 5.
