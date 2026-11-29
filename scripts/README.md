# Scripts de Automatización

Utilidades de soporte al desarrollo: certificación de cartas, generación de migraciones,
extracción de assets y ejecución acotada de tests. **No forman parte del runtime** de la app —
son herramientas de mantenimiento del repositorio.

> Volver al [Índice de Documentación](../docs/INDICE_DOCUMENTACION.md).

---

## Catálogo

| Script | Runtime | Propósito | Cuándo correrlo |
|--------|---------|-----------|-----------------|
| [`audit-card-certification-baseline.mjs`](#audit-card-certification-baselinemjs) | Node 22 | Genera/valida el baseline de certificación de cartas | En cada cambio de manifests, registry de efectos o tests; **el CI lo corre con `--check`** |
| `cert-lookup.mjs` | Node | Busca cartas puntuales dentro del baseline JSON (~192KB) o de un ledger `.md` sin cargar todo el archivo | Al inspeccionar el veredicto de cartas específicas |
| `generate-card-certification-manifests.mjs` | Node | Regenera los manifests `xy1/bw10/sv3pt5.json` desde la API de pokemontcg.io | Al actualizar el catálogo (requiere `POKEMON_TCG_API_KEY`) |
| `gen_sv3pt5_migration.js` | Node | Genera la migración SQL del set SV3.5 a partir de `sv3pt5.json` | Solo al regenerar la migración del set (one-off) |
| `promote-batch12.mjs` | Node | One-off: promueve un batch de cartas a `CERTIFIED` con su evidencia | Histórico — promoción de batches de certificación |
| `update-manifest-batch09.js` / `update-manifest-batch10.js` | Node | One-off: actualizan manifests de batches específicos | Histórico |
| `extract-ptcgl-assets.py` | Python | Extrae assets gráficos de PTCGL | Al incorporar assets nuevos |
| `extract-ptcgl-avatares-incremental.py` | Python | Extracción incremental de avatares | Al sumar avatares |
| [`run-scoped-tests.ps1`](#run-scoped-testsps1) | PowerShell | Corre solo las clases de test indicadas (no la suite completa) | En el loop edit-compile-test del backend |

---

## Scripts clave

### `audit-card-certification-baseline.mjs`

Es el **guardián de consistencia** de la certificación de cartas, y el que valida el CI.

**Qué hace.** Genera un reporte JSON determinístico a partir de tres fuentes:
1. Los manifests de certificación (`BE/src/main/resources/card-certification/{xy1,bw10,sv3pt5}.json` — 461 cartas).
2. El registry de efectos (`EffectRegistryFactory.java`).
3. La evidencia de tests (escanea `BE/src/test/java`) y de commits fuente.

El resultado se escribe en `docs/card-certification/2026-06-07-implementation-baseline.json`.

**Dos modos:**

```bash
# Regenerar el baseline (escribe el archivo):
node scripts/audit-card-certification-baseline.mjs

# Validar que el baseline commiteado está al día (modo CI, no escribe):
node scripts/audit-card-certification-baseline.mjs --check
```

En modo `--check`, el script **regenera el reporte en memoria y lo compara byte a byte** con el
archivo commiteado. Si difieren, falla con *"Card certification baseline is stale"*.

> **Importante:** "stale" **no es un bug** — significa que cambiaste código fuente (manifests,
> registry o tests) pero no regeneraste el JSON. **Solución:** correr el script sin `--check`,
> commitear el JSON actualizado, y volver a pushear. El CI vuelve a verde.

### `run-scoped-tests.ps1`

Corre solo las clases de test indicadas en lugar de la suite completa (~611 tests), saltando la
instrumentación de JaCoCo para acelerar el loop de desarrollo.

```powershell
.\scripts\run-scoped-tests.ps1 EffectsG10Test,EffectsG11Test
.\scripts\run-scoped-tests.ps1 EffectsG10Test -BeDir "C:\ruta\al\worktree\BE"
```

La cobertura JaCoCo solo importa en la corrida agregada final del batch, no en cada iteración.
