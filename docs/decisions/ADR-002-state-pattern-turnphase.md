# ADR-002 — State pattern para TurnPhase (C8-A)

**Estado:** Aceptado  
**Fecha:** 2026-06-02

## Contexto

`RuleValidator` y `ActionDispatcher` tenían 8 guards del tipo `if (state.getTurnPhase() != TurnPhase.MAIN)`. Cada nueva fase o nueva regla obligaba a modificar múltiples métodos en clases distintas, violando Open/Closed.

## Decisión

Se introdujo la interfaz `TurnPhaseState` con tres métodos de comportamiento:

```java
boolean allowsDraw();
boolean allowsMainActions();
boolean allowsAttack();
```

Se crearon 4 implementaciones concretas: `DrawPhase`, `MainPhase`, `AttackPhase`, `BetweenTurnsPhase`. El enum `TurnPhase` mantiene el contrato de serialización y expone `toState()` como factory.

Los guards en `RuleValidator` y `ActionDispatcher` se reemplazaron por `phase.toState().allowsMainActions()`.

## Consecuencias

**Positivas:**
- Agregar una nueva fase solo requiere una nueva clase que implemente `TurnPhaseState`.
- Los guards en `RuleValidator`/`ActionDispatcher` son legibles en prosa.
- `TurnPhase` sigue siendo un enum serializable — sin migración de schema.

**Negativas:**
- `toState()` instancia un objeto nuevo por llamada (overhead despreciable).
- Cuatro archivos nuevos para un refactor de 8 líneas (tradeoff aceptado por claridad).
