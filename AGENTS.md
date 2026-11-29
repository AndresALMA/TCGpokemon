# Project Agents Index

This file indexes the specialized AI personas configured for this project.

| Agent | Purpose | Definition |
| :--- | :--- | :--- |
| **Guardian** | Structural Integrity & Dependency Guard. | [.agents/structural-integrity.md](.agents/structural-integrity.md) |
| **Angular Expert** | Frontend Best Practices & Angular Standards. | [FE/AGENTS.md](FE/AGENTS.md) |

## How to use
When starting a new task, you can invoke these agents by referencing their mandates. The **Guardian** is active by default for all architectural changes.

## Branch scope: `feature/mejorar-diseno`

This branch is **frontend-only**. All implementation changes must stay inside `FE/`.

- Do not create, modify, move, or delete files under `BE/`.
- Backend files may only be read to verify existing API contracts and dependencies.
- Do not change backend configuration, migrations, tests, or documentation from this branch.
- If a task requires a backend change, stop and request a separate backend branch instead of implementing it here.
- Prefer frontend-only validation commands. Any generated backend artifacts must remain untracked and must not be committed.

This section in `AGENTS.md` is the one-time governance exception outside `FE/` needed to declare and enforce the branch boundary.
