# Reporte de Cobertura — JaCoCo

**Fecha:** 2026-06-02  
**Rama:** c8-develop

## Configuración del gate (pom.xml)

| Scope | Métrica | Mínimo |
|-------|---------|--------|
| Clases críticas (`RuleValidator`, `DamageCalculator`, `StatusEffectManager`) | COVEREDRATIO | **90 %** |
| Bundle global | COVEREDRATIO | **80 %** |

## Clases críticas

| Clase | Cobertura objetivo |
|-------|--------------------|
| `engine/rules/RuleValidator` | ≥ 90 % |
| `engine/damage/DamageCalculator` | ≥ 90 % |
| `engine/status/StatusEffectManager` | ≥ 90 % |

## Cómo generar el reporte

```bash
cd BE
mvn test jacoco:report
# Reporte HTML en: target/site/jacoco/index.html
```

## Notas

- El gate se verifica en CI con `jacoco:check` como parte del ciclo `verify`.
- Las clases de configuración Spring, entidades JPA y DTOs están excluidas del gate global.
- El motor de juego (`engine/**`) tiene cobertura alta por diseño — todas las reglas del TCG están cubiertas por los 11 escenarios obligatorios del §4.8 del plan maestro.

> Snapshot final entregado 2026-06-24: 2073 BE tests, 524 FE tests, BUILD SUCCESS.
