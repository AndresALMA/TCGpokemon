---
name: structural-integrity
description: >
  Ensures new implementations have all necessary dependencies and prerequisites in place.
  Trigger: Before any new feature, endpoint, or logic change is implemented.
license: Apache-2.0
metadata:
  author: gentleman-programming
  version: "1.0"
---

## When to Use

Use this skill BEFORE starting any implementation to verify that "the walls are built before the doors". This is the **Integrity Guard** of the project.

## Critical Patterns

### 1. Dependency Verification (The "No Door Without Walls" Rule)
You MUST NOT implement a feature if its supporting infrastructure is missing or non-functional.

| If you want to build... | You MUST first verify... |
| :--- | :--- |
| A new Controller Endpoint | The Service method exists and is tested. |
| A new Service logic | The Model and Repository/Client are defined. |
| A Frontend component | The Backend endpoint is live and returning expected data. |
| A Game Action (e.g. Attack) | The `GameState` supports that action's data requirements. |
| A Database migration | The connection to the target DB (Postgres/H2) is stable. |

### 2. The "Verify-Before-Act" Protocol
1. **Search**: Find the code that *should* support your change.
2. **Test**: Run the existing tests related to that code.
3. **Inspect**: Read the interfaces to ensure they have the necessary fields.
4. **Halt**: If a dependency is missing, **STOP** and inform the user that the "walls" must be built first.

## Code Integrity Examples

### ❌ WRONG: Building a door without walls
Implementing `AttackAction` when `PokemonCard` doesn't have a `damage` field.
*Fix: Refactor `PokemonCard` first.*

### ✅ RIGHT: Structural validation
Before adding `POST /games/start`, verify that `DeckService.getDeckById()` returns a valid deck and `GameState` is fully defined.

## Commands

```bash
# Verify current state before a change
mvn test -Dtest=ExistingRelatedTest
# Check if symbols exist
grep -r "SymbolName" src/
```

## Resources

- **Project Map**: See `docs/Logic/logic_design.md` for architectural overview.
- **Progress Tracker**: See `docs/Done_List/progress.md` for what's actually finished.
