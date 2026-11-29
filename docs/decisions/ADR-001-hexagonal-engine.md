# ADR-001 — Motor de juego hexagonal (sin dependencias Spring)

**Estado:** Aceptado  
**Fecha:** 2026-05-01

## Contexto

El motor de juego necesita aplicar reglas complejas del TCG (daño, status, retiro, evolución). Si se acopla a Spring/JPA, testear cada regla requiere levantar el contexto de Spring, lo que hace los tests lentos e inestables.

## Decisión

`GameEngine` y todos sus colaboradores (`RuleValidator`, `ActionDispatcher`, `TurnManager`, `DamageCalculator`, `StatusEffectManager`) son clases Java puras sin ninguna anotación de Spring ni dependencia de JPA. El estado del juego se serializa como snapshot JSON en la columna `games.state_snapshot`.

## Consecuencias

**Positivas:**
- Tests unitarios del engine corren en < 1 s sin contexto Spring.
- El engine es reutilizable fuera del contexto web (CLI, tests de integración, etc.).
- Separación clara entre dominio y infraestructura.

**Negativas:**
- El snapshot JSON debe deserializarse en cada acción (costo de I/O + CPU mínimo).
- La serialización polimórfica de `Card` requiere configuración Jackson explícita.
