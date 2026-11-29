# Batch 12: cierre de sets obligatorios bw10 + xy1 — 43 cartas

Date: 2026-06-11
Branch target: feature/card-certification-batch-12
Base branch: develop

**Formato: Detallado** — la mayoría de las cartas son `NO_IMPLEMENTATION_EVIDENCE` en el baseline; este batch agrega primitivas nuevas, no solo promueve manifests.

---

## Contexto

Estado al inicio (post Batch 11, develop = main):

| Set | CERTIFIED | IN_REVIEW | BLOCKED |
|---|---|---|---|
| xy1 | 137 | 1 | 11 |
| bw10 | 74 | 4 | 27 |

Objetivo: llevar xy1 y bw10 (sets obligatorios) a 100% CERTIFIED antes de atacar las 73 pendientes de sv3pt5. Total en alcance: **43 cartas**.

---

## Clusters de mecánicas

### Cluster A — Reutilización directa de primitivas existentes (~12 cartas, manifest + tests faltantes)

| Carta | Mecánica | Primitiva |
|---|---|---|
| xy1-48 Arbok (Poison Jab) | poison | existente; Gastro Acid requiere Cluster D |
| bw10-48 Machoke | +70 si HP propio = 10 | condicional simple sobre HP propio |
| bw10-51 Throh | multi-flip ×30; 80− 20 por Colorless en retreat del defensor | flip existente; resta nueva menor |
| bw10-54 Archeops | flip 2 +20 c/heads; base 50 si HP ≤ 50 | flip existente; override de base menor |
| bw10-70 Druddigon | flip 2, tails = nada; daño ignora efectos del defensor | variantes de primitivas existentes |
| bw10-33 Eelektross | descarta N energías propias ×30; 4 flips ×50 | S-4 y multi-flip existentes |
| bw10-67 Axew | busca Supporter llamado Iris | búsqueda por nombre existente |
| bw10-69 Haxorus | ×40 por Metal Energy; KO si defensor es Team Plasma | conteo existente; KO condicional nuevo menor |
| bw10-46 Golurk | nada si tenés Plasma propio; ignora Resistencia | ignoreResistance existente |
| bw10-42 Solosis | flip → prevención total próximo turno | prevención existente (Batch 05) |
| bw10-36 Uxie | 3 contadores distribuibles | bench-spread S-3 existente |
| xy1-57 Gourgeist (Eerie Voice) | 2 contadores a cada Pokémon rival | bench-spread existente; Spirit Scream en Cluster B |

### Cluster B — Primitivas de ataque nuevas (~13 cartas)

| Carta | Primitiva nueva |
|---|---|
| xy1-11 Simisage | Torment: bloquear un ataque elegido del Activo rival su próximo turno |
| xy1-17 Vivillon | elegir condición (Asleep/Poisoned); +30 por cada tipo distinto de energía básica |
| xy1-19 Gogoat | búsqueda de hasta 2 Supporters |
| xy1-25 Braixen | mirar top 3 propio y reordenar |
| xy1-35 Lapras | flip 3 → adjuntar Water del descarte a banca (variante de primitiva batch 08–10) |
| xy1-38 Simipour | carta del descarte al tope del mazo |
| xy1-57 Gourgeist (Spirit Scream) | dejar ambos Activos en 10 HP |
| xy1-58 Diglett | mirar top 1 rival, shuffle opcional |
| bw10-4 Cradily | buscar Stage 2 a banca por cada energía |
| bw10-8 Accelgor | condicional "Escavalier KO el turno pasado" → energías del defensor a mano rival |
| bw10-13 Volcarona | revelar top 5, tomar cartas Team Plasma; heal = daño infligido |
| bw10-24 Relicanth | 2 ítems "Fossil" del descarte a mano |
| bw10-28 Carracosta | descarte opcional de ítem Fossil → +50 |
| bw10-22 Glalie | mover Water propia a banca (move-energy self) |
| bw10-38 Azelf | self-switch; mover energías especiales del rival entre sus Pokémon |

### Cluster C — Trainers (7 cartas)

- **bw10-78 Caitlin**: N cartas de mano al fondo del mazo → robar N.
- **bw10-80 Energy Retrieval**: 2 energías básicas del descarte a mano (primitiva de recovery existente).
- **bw10-79 / bw10-82 / bw10-87 Fossils**: mirar 7 del fondo del mazo, poner el Pokémon nombrado en banca (primitiva compartida, 3 cartas).
- **bw10-85 / bw10-105 Rare Candy**: evolución directa Basic→Stage 2 con restricciones de turno (no primer turno, no Pokémon bajado este turno). Requiere tracking de "turno en que entró en juego" (ya existe para evolución normal).

### Cluster D — Abilities (7 cartas)

- **xy1-93 Aromatisse** / **bw10-74 Porygon-Z**: mover energía de tipo X entre Pokémon propios, repetible (misma primitiva, parametrizada Fairy/Plasma).
- **bw10-16 Blastoise (Deluge)**: adjuntar Water de la mano, repetible.
- **bw10-102 Exeggcute (Propagation)**: desde el descarte a mano, 1/turno.
- **bw10-104 Dusknoir (Sinister Hand)**: mover contadores de daño entre Pokémon rivales, repetible.
- **bw10-35 Drifblim**: reducción de coste de ataque por Plasma rivales en juego.
- **bw10-41 Sigilyph (Toolbox)**: hasta 4 Tools adjuntas.
- **xy1-48 Arbok (Gastro Acid)**: el defensor pierde Abilities hasta fin de tu próximo turno (supresión de Ability).

### Cluster E — Energías Especiales (3 cartas)

- **xy1-130 Double Colorless**: provee 2 Colorless.
- **bw10-91 Plasma Energy**: provee 1 Colorless + subtipo Team Plasma (interactúa con Porygon-Z, Reversal Trigger).
- **xy1-131 Rainbow Energy**: provee cualquier tipo (1 a la vez) + 1 contador al adjuntar.

---

## Orden de ejecución sugerido

1. **Task 1 — Cluster A** (reuse, bajo riesgo): tests + manifest.
2. **Task 2 — Cluster C** (Trainers): Fossils comparten primitiva; Rare Candy es la más delicada.
3. **Task 3 — Cluster E** (Energías especiales): tocan el cálculo de coste de energía del engine — correr regresión completa después.
4. **Task 4 — Cluster D** (Abilities): hooks nuevos en `PassiveEffect`/ability pipeline.
5. **Task 5 — Cluster B** (ataques nuevos): TDD por carta en G-tests.
6. **Task 6 — cierre**: `node scripts/audit-card-certification-baseline.mjs`, `mvn clean verify`, actualización de manifests + README.

Guardrail: si Cluster E o D revelan que el engine no soporta multi-tipo de energía o supresión de abilities sin refactor mayor, esas cartas quedan BLOCKED documentadas y no bloquean el resto del batch.

## Resultado esperado

xy1: 149/149 CERTIFIED. bw10: 105/105 CERTIFIED (o BLOCKED residual documentado con razón explícita). Total ≥ 385/461.

---

## Resultado (2026-06-11, primera tanda)

**27 cartas promovidas a CERTIFIED. Total: 372/461** (xy1 142/149, bw10 96/105, sv3pt5 sin cambios).

Implementación: grupo `registerG19` en `EffectRegistryFactory` + primitivas G19-P-1..12 en `Primitives`,
contador on-attach de Rainbow Energy en `ActionDispatcher`, abilities repetibles (helper `repeatable`).
Tests: `EffectsG19Test` (29), `TrainerG19Test` (13), `AbilityG19Test` (10), + casos en
`ActionDispatcherTest` y `EnergyCostMatcherTest`.

- **Cluster A (9)**: bw10-42, 46, 48, 51, 54, 67, 69, 70, xy1-57.
- **Cluster C (7)**: bw10-78 Caitlin, 79/82/87 Fossils, 80 Energy Retrieval, 85/105 Rare Candy.
  Rare Candy valida la cadena Basic→Stage 2 resolviendo la Stage 1 intermedia contra todas las
  cartas visibles del estado de juego (en mazos legales la línea evolutiva está presente).
- **Cluster D (4)**: bw10-16 Deluge, bw10-74 Plasma Transfer, bw10-104 Sinister Hand, xy1-93 Fairy Transfer.
- **Cluster E (3)**: xy1-130 DCE y xy1-131 Rainbow ya estaban soportadas por `EnergyCostMatcher`
  (solo faltaba el contador on-attach de Rainbow); bw10-91 Plasma Energy funciona como Colorless
  por construcción del matcher. Tests de contrato agregados para fijar el comportamiento.
- **Cluster B determinista (4)**: bw10-13 Volcarona, bw10-22 Glalie, bw10-24 Relicanth, xy1-38 Simipour
  (Recycle reutiliza la resolución `REVIVE_POKEMON` de PendingDecision).

### Pendientes para la segunda tanda (16 cartas)

Requieren mecánicas de **selección interactiva** o **extensiones estructurales** del engine:

| Carta | Gap |
|---|---|
| xy1-11 Simisage (Torment) | elegir un ataque del rival y bloquearlo (PendingDecision nuevo tipo) |
| xy1-17 Vivillon | elegir condición de estado; +30 por tipo distinto de energía (lo 2º es trivial) |
| xy1-19 Gogoat (Charge Dash) | boost opcional con auto-daño (flag de opt-in en AttackAction) |
| xy1-25 Braixen (Clairvoyant Eye) | reordenar top 3 del mazo (selección de orden) |
| xy1-35 Lapras (Seafaring) | adjuntar del descarte a banca "in any way you like" (multi-target) |
| xy1-48 Arbok (Gastro Acid) | supresión de Abilities del defensor (flag cross-cutting) |
| xy1-58 Diglett (Mine) | mirar top rival + shuffle opcional |
| bw10-4 Cradily (Lifesplosion) | búsquedas múltiples a banca por energía |
| bw10-8 Accelgor (Retribution) | tracking de KO del turno anterior en GameState |
| bw10-28 Carracosta (Fossil Clutch) | descarte opcional de mano → bonus |
| bw10-33 Eelektross (Crush and Burn) | descartar N energías propias a elección |
| bw10-35 Drifblim (Drifting Balloon) | reducción de coste de ataque vía PassiveEffect en el matcher |
| bw10-36 Uxie (Psypower) | distribuir 3 contadores libremente |
| bw10-38 Azelf (Psyjamming) | mover energías especiales del rival libremente |
| bw10-41 Sigilyph (Toolbox) | `attachedTool` → lista (cambio de modelo PokemonInPlay) |
| bw10-102 Exeggcute (Propagation) | invocar ability desde el descarte (nuevo path en dispatcher) |

Nota: el registry tiene una entrada `xy1-11 "Combustion Blast"` (comentada como Charizard-EX) que no
corresponde al manifest (xy1-11 = Simisage); revisar en la segunda tanda.

---

## Resultado segunda tanda (Batch 13, 2026-06-11)

**15 cartas promovidas a CERTIFIED. Total: 387/461** (xy1 148/149, bw10 **105/105 ✅**).
Rama: `feature/card-certification-batch-13`. Grupo `registerG20` + primitivas G20-P-1..15.

Extensiones estructurales del engine:

- **Selección upfront**: `AttackAction` ganó `optionalEffectOptIn` y `selectedCardIds`
  (constructor de compatibilidad de 5 args; `ActionRequest` + converter extendidos).
  Cubre Torment, Conversion Powder, Charge Dash, Fossil Clutch, Crush and Burn,
  Psypower y Psyjamming — elecciones de información pública que afectan el daño.
- **Cadenas de PendingDecision** para información oculta: `SEARCH_SUPPORTER` (con
  `remaining=N` + opción DONE), `SEARCH_STAGE2_TO_BENCH` (Lifesplosion),
  `REORDER_TOP_DECK` (Clairvoyant Eye), `OPPONENT_TOP_REVEAL` (Mine) y
  `ATTACH_FROM_DISCARD_TO_BENCH` bifásico (Seafaring).
- **Fix de flujo**: `GameEngine.applyAction` ahora permite que el dueño de un
  PendingDecision lo resuelva fuera de turno (los riders de ataque setean la decisión
  antes de `endTurn`; afectaba también a Recycle G19 y Reversal Trigger G8).
  `SEARCH_SUPPORTER`/`SEARCH_DECK_ANY_CARD` no tenían case de resolución — corregido.
- **Supresión de Abilities** (Gastro Acid): `PokemonInPlay.abilitiesSuppressedUntilTurn`,
  chequeada en UseAbility, H-C, Forest's Curse, modificadores pasivos del defensor y cap de Tools.
- **Tracking de KO** (Retribution): `PlayerState.koedByOpponentAttackLastTurn`, registrado
  por `PostDamageEffectHandler`, limpiado al fin del turno de la víctima.
- **Descuento de coste** (Drifting Balloon): hook `PassiveEffect.attackCostColorlessDiscount`
  aplicado en `RuleValidator.canAttack` (ahora recibe el registry) y `EnergyRequirementHandler`.
- **Multi-Tool** (Toolbox): `PokemonInPlay.attachedTool` → lista `attachedTools` con accessors
  de compatibilidad; cap por passive `maxToolsAllowed` (4 para bw10-41).
- **Ability desde descarte** (Propagation): `sourceBenchIndex == -2` + marker
  `DiscardAbilityMarker`; reutilizable si la carta vuelve al descarte (ruling oficial).

Tests: `EffectsG20Test` (44) + `DispatcherG20Test` (13). Suite total: 1167, 0 fallos.

**xy1-11 queda BLOCKED** (único residual de los sets obligatorios): el seed V19 asigna
deliberadamente ese ID a un Charizard-EX casero usado por el mazo inicial y los E2E.
Torment (Simisage) está registrado y testeado bajo xy1-11 en paralelo a Combustion Blast;
desbloquear requiere una migración de re-id en DB (decisión de producto, fuera de alcance).
