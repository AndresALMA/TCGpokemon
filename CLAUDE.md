# CLAUDE.md — Pokémon TCG TPI (2w1-04)

Project: Spring Boot + Angular Pokémon TCG card game.
Master plan: `docs/PLAN_MAESTRO_PROYECTO_v2.md`.
Current checkpoint system: C0 ✅ → C1 ✅ → C2 ✅ → C3 ✅ → C4 ✅ → C5 ✅ → C6 ✅ → C7 ✅ → **C8 ✅ (entregado)**.

**Snapshot 2026-06-04**: C6–C8 completos y mergeados a develop/main. Engine completo (440 tests, 11/11 escenarios §4.8), 19 migraciones Flyway, diseño Obsidian Holo en FE, OTP auth, ranking, E2E Playwright, JaCoCo ≥ 80%, seed Charizard-EX, ADRs. Post-entrega fixes (2026-06-04): `VictoryConditionChecker` guard ACTIVE, WS `state$` migrado a signal, Pokédex modal focus trap, G7 RESOLVE_SELECTION expuesto (BE mapper + FE panel). Estado auditado: `docs/reaudit_2026-06-01.md`.

---

## ERRORES CONOCIDOS — Consultá el Runbook Primero

Ante CUALQUIER error reportado (CI rojo, build/test que falla, stack trace, "salió este
error", "falló el pipeline"), **antes de debuggear desde cero**:

1. Leé `docs/ERRORES_CONOCIDOS.md` y buscá la firma del error (Ctrl+F por el mensaje).
2. Si existe la entrada, aplicá su **Solución** documentada y verificá que funcione.
3. Delegá en el agente `error-logger` (`.claude/agents/error-logger.md`): consulta el
   runbook, aplica el fix conocido o resuelve el nuevo, y **mantiene el runbook actualizado**
   (agrega entrada nueva o suma la fecha en **Visto** si se repite).

Errores recurrentes frecuentes: "Card certification baseline is stale" → regenerar con
`node scripts/audit-card-certification-baseline.mjs` (sin `--check`) y commitear el JSON.

No debuggees un error que ya está documentado. El runbook existe para no resolver dos veces
lo mismo.

---

## QUESTIONATY — Never Guess

**Always ask before assuming.** If any of the following is unclear, stop and ask the programmer before writing a single line of code:

- The exact requirement or expected behavior
- Which approach to take when multiple valid options exist
- Whether a refactor or change is inside or outside the current task scope
- Any piece of information that would change the implementation if wrong

Do not infer intent from context alone when the cost of being wrong is non-trivial. A 10-second question is cheaper than a wrong implementation. This rule applies to every task, regardless of size.

**Format for asking:** Use `AskUserQuestion` with specific, actionable options whenever possible. If it is a free-form question, ask it clearly and wait for the answer before proceeding.

---

## PHASEGUARD — Stay in Scope

The project is divided into phases (1–8). Each phase has a defined scope in the master plan.

- Never implement code, entities, services, or logic that belongs to a future phase unless the programmer explicitly requests it.
- If a task seems to require future-phase work, stop and flag it: "This touches Phase X scope — confirm before I proceed."
- Technical debt stubs (interfaces, TODOs) are allowed only if they are required by the current phase's compilation.

---

## CHECKPOINT GATE — No Phase Skip

Before starting work on Phase N+1, the checkpoint CN must be explicitly approved by the programmer. Checkpoint criteria are defined in the master plan (C1–C8). If unsure whether a checkpoint was approved, ask.

When a programmer says "let's start Phase X", verify: "Checkpoint C(X-1) was approved — confirmed?" If not confirmed, run `/readytogithub` first.

---

## CONVENTIONAL COMMITS — All Commits

Every commit in this repository must follow Conventional Commits:

```
<type>(<scope>): <short description>

Types: feat | fix | refactor | test | docs | chore | perf
Scope (optional): be | fe | db | engine | ws | e2e
```

Examples:
- `feat(be): add deck validation for ACE SPEC limit`
- `test(db): add DeckRepository integration tests`
- `fix(engine): correct weakness multiplier calculation`

Never use vague messages like "changes", "update", "fix stuff".

**NO `Co-Authored-By` trailer.** Never append `Co-Authored-By: Claude ...` to any commit message in this repository. Commits must appear solely under the developer's git identity so GitHub contribution graphs reflect only human contributors.

---

## SECURITY FIRST — No Secrets in Git

Before any `git add` or commit, scan the diff for:
- Passwords, tokens, API keys, secrets
- Hardcoded database credentials
- `.env` files or files matching `*secret*`, `*credential*`, `*token*`

If any are found, **stop and warn the programmer** before committing. Never use `--no-verify` to bypass hooks.

---

## GAME RULES ACCURACY — Cite the Plan

When implementing any game logic (damage, status effects, turn structure, victory conditions, etc.), always cite the exact section of the master plan before coding:

> "Implementing RF-01c step 6: damage = base × 2 (weakness) − 20 (resistance, min 0)"

Never invent, simplify, or assume game rules. If a rule is ambiguous in the plan, invoke QUESTIONATY and ask the programmer.

---

## GENERAL DEVELOPMENT RULES

- **PostgreSQL is the only source of truth.** No business logic in the frontend.
- **Engine is isolated.** `GameEngine` must not import Spring, JPA, or WebSocket classes.
- **No premature abstractions.** Three similar lines of code is better than a wrong abstraction.
- **No silent failures.** Every exception must be logged or propagated. No empty catch blocks.
- **Backend branch prefix:** `feature/backend-*` | Frontend: `feature/fe-*` | DB: `feature/db-*` | Tests: `feature/test-*`
- **Never commit directly to `main` or `develop`.** Always open a PR with at least 1 review.
