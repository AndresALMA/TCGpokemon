# Audit de Fidelidad Completo — Todos los Sets Implementados

> Fecha: 2026-06-06  
> Pregunta: ¿Las cartas se juegan como dice su texto impreso?  
> Respuesta corta: **No. Ningún set está al 100%.**

> **Actualización 2026-06-07:** este documento conserva la clasificación de
> deuda y la secuencia de implementación. La certificación carta por carta, las
> fuentes aceptadas, la allowlist y los criterios que habilitan una carta para
> jugar se definen en
> `docs/superpowers/specs/2026-06-07-three-set-card-certification-design.md`.
> Los porcentajes del resumen son la foto previa a los commits posteriores
> detallados abajo y no deben usarse como cobertura actual exacta.

## Fundación de certificación implementada

La fundación fail-closed quedó implementada el 7 de junio de 2026:

- los manifiestos contienen exactamente **461 cartas**: `xy1` 149, `bw10` 105
  y `sv3pt5` 207;
- las 461 están `BLOCKED`; hay **0 `CERTIFIED`** y por lo tanto actualmente
  no existe un pool jugable;
- IDs desconocidos y entradas con evidencia incompleta fallan cerrados;
- Pokédex expone el estado, mientras Deck Builder, backend de mazos e inicio o
  unión a partidas rechazan cartas no certificadas;
- CI valida cobertura de manifiestos, backend, frontend y vigencia del reporte
  de evidencia.

El inventario reproducible
`docs/card-certification/2026-06-07-implementation-baseline.json` encontró:

| Métrica de evidencia existente | Cartas |
|---|---:|
| Registradas en el engine | 111 |
| Con tests identificados como contrato | 95 |
| Con tests integrados identificados | 7 |
| Implementadas pero todavía no certificadas | 84 |
| Parcialmente implementadas | 41 |
| Sin evidencia de implementación | 297 |
| Sin efecto especial esperado | 39 |

Estas categorías son un inventario heurístico para priorizar revisión; no
reemplazan la certificación individual. El trabajo de OLA 0-2 se conserva y
suma como evidencia. No fue trabajo en vano, pero tampoco habilita cartas por
sí solo.

La verificación de la fundación ejecutó **591 tests backend** y **288 tests
frontend** sin fallos, además del build Angular y del control de baseline. El
reporte runtime confirmó `BLOCKED=461`, `IN_REVIEW=0`, `CERTIFIED=0`, y una
petición directa de mazo con cartas bloqueadas fue rechazada con HTTP 400.

Con sincronización externa deshabilitada, el catálogo local usado durante la
prueba contenía 254 cartas (`xy1` 149 y `bw10` 105). Las 207 entradas de
`sv3pt5` ya están cubiertas por el manifiesto y por los bloqueos, pero ese set
debe sincronizarse para aparecer completo en el Pokédex local. El control
manual mediante navegador integrado no pudo ejecutarse por un fallo del
sandbox de Windows; las rutas de DOM críticas quedaron cubiertas por tests de
componentes Angular.

**Estado de los tres sets:** ninguno está certificado. El siguiente trabajo
obligatorio es **Batch 01: minimum playable core**, promoviendo solamente
cartas nombradas con fuentes, contrato, integración e interacciones completas.

## Batch 01 results

Batch 01 quedo cerrado el 8 de junio de 2026 sobre
`feature/card-certification-batch-01`.

- `CERTIFIED = 39`, `IN_REVIEW = 0`, `BLOCKED = 422`.
- No cambio de estado ninguna carta fuera de la lista cerrada de Batch 01.
- El auditor reproducible quedo actualizado en
  `docs/card-certification/2026-06-07-implementation-baseline.json`.
- El deck legal certified-only probado de punta a punta usa solamente:
  `xy1-6`, `xy1-15`, `xy1-24`, `xy1-31`, `xy1-47`, `bw10-6`,
  `bw10-25`, `sv3pt5-13`, `sv3pt5-32`, `sv3pt5-43`, `xy1-132` y
  `xy1-133`.
- Verificacion backend: `mvn -f BE/pom.xml clean verify`.
- Verificacion de inventario: `node scripts/audit-card-certification-baseline.mjs --check`.

## Estado de ejecución posterior al audit

| Ola | Estado al 2026-06-07 | Evidencia |
|---|---|---|
| **OLA 0** | Implementada para las registraciones incluidas en `xy1` y `bw10`; `sv3pt5` sigue sin registraciones específicas | `b2c0220` |
| **OLA 1** | Parcialmente implementada según las primitives y cartas registradas en el commit | `c4d3f53` |
| **OLA 2** | Parcial: se agregaron primitives y Trainers, pero no todos los N-level ni todos los Trainers de los tres sets | `f1ccc9f` |
| **OLA 3–5** | Pendientes salvo foundations puntuales ya existentes | Ver engine actual |

La suite backend verificada después de esos commits ejecutó **574 tests sin
fallos**. Esos tests son trabajo válido y reutilizable, pero no certifican por
sí solos fidelidad textual. Cada efecto debe mapearse al manifiesto, contrastarse
con texto, imagen, reglamento y erratas/rulings, y sumar prueba integrada.

---

## Resumen ejecutivo

| Set | Cartas totales | Vanilla (OK) | Easy — solo registrar | New Primitive | Engine Extension | Estado actual |
|---|---|---|---|---|---|---|
| **xy1** (XY Base) | 149 | ~55 | ~55 registradas ✅ | ~40 missing | ~15 missing | ~60% cubierto |
| **bw10** (Plasma Blast) | 105 | 8 | 17 (ninguna registrada aún) | 47 (ninguna) | 28 (ninguna) | ~8% cubierto (solo Ultra Ball) |
| **sv3pt5** (151) | 165+42 secret | ~82 | ~28 (ninguna) | ~20 (ninguna) | ~12 mecánicas | ~1% cubierto (isEx genérico) |

**La deuda técnica real** es que bw10 y sv3pt5 están prácticamente sin implementar en efectos de Pokémon.

---

## Parte 1 — xy1: Gaps identificados

### Cartas de mayor impacto faltantes

| Carta | Efecto sin registrar | Tipo |
|---|---|---|
| xy1-30 M Blastoise-EX | Hydro Bombard: 30 a 2 bancados específicos del rival | N |
| xy1-79/144 Yveltal-EX | Evil Ball: escala +20 por cada energía en ambos activos; Y Cyclone: mover energía propia al banco | N |
| xy1-43 Raichu | Circle Circuit: 20× cantidad de Pokémon en banco propio | N |
| xy1-41 Greninja | Mist Slash: ignora todos los efectos del defensor | N |
| xy1-96 Xerneas | Geomancy: buscar 2 Fairy Energy del mazo y adjuntar a 2 bancados | N |
| xy1-97/146 Xerneas-EX | Break Through: 30 a 1 bancado; X Blast: no puede usar este ataque el proximo turno | N |
| xy1-93 Aromatisse | Fairy Transfer (ability): mover Fairy Energy entre propios libremente | N |
| xy1-95 Slurpuff | Sweet Veil (passive): inmunidad a Special Conditions si tiene Fairy Energy | N |
| xy1-85/86 Aegislash | Stance Change (ability), King's Shield (prevención total) | X |
| xy1-46/143 Emolga-EX | Energy Glide: buscar Lightning + self-switch; Electron Crush: descartar optional +30 | N |
| xy1-71 Krookodile | Knock Back: gust sin elección; Bother: lock de Supporters | N |
| xy1-79 Yveltal-EX | (ya listado arriba) | |

### Trainers xy1 sin registrar

| Carta | Efecto |
|---|---|
| xy1-116 Evosoda | Item: buscar evolución en mazo y jugarla directamente |
| xy1-118 Great Ball | Item: ver top-7, tomar 1 Pokémon |
| xy1-115 Cassius | Supporter: devolver 1 Pokémon propio + adjuntos al mazo |
| xy1-120 Max Revive | Item: poner Pokémon de la pila al tope del mazo |
| xy1-123 Professor's Letter | Item: buscar hasta 2 Energías Básicas del mazo |
| xy1-126 Shadow Circle | Stadium: todos con Darkness Energy no tienen Debilidad |
| xy1-117 Fairy Garden | Stadium: todos con Fairy Energy no tienen costo de retiro |

### Cartas con efectos más complejos (X) en xy1

| Carta | Efecto | Extensión necesaria |
|---|---|---|
| xy1-4 Kakuna | Harden: prevenir daño ≤60 el próximo turno del rival | Damage prevention cross-turn |
| xy1-14 Chesnaught | Spiky Shield: passive retaliatory 3 counters al atacante | KO-retaliation passive hook |
| xy1-44 Voltorb | Destiny Burst: passive KO-retaliation (flip) | On-KO passive |
| xy1-85/86 Aegislash | Stance Change (intercambiar con Aegislash de la mano) | Hand-swap ability |
| xy1-86 King's Shield | Prevención total + no puede repetirlo | Self-limited prevention |
| xy1-93 Aromatisse | Fairy Transfer (mover energía libremente) | Per-turn energy move Ability |

### Nuevos Primitives necesarios para xy1 (principales)

1. `damageNOpponentBenched(targets, damage)` — dañar 2 bancados específicos del rival
2. `damageScaleByBothActiveEnergies()` — Yveltal-EX Evil Ball
3. `damageScaleByOwnBenchCount(N)` — Raichu Circle Circuit
4. `ignoreAllDefenderEffects()` — Greninja Mist Slash
5. `searchAndAttachEnergyToBenched(type, count)` — Xerneas Geomancy
6. `moveEnergyBetweenOwn(type)` — Aromatisse Fairy Transfer
7. `statusImmunityIfEnergyType(type)` — Slurpuff Sweet Veil
8. `discardOpponentEnergyIfCoin(type)` — Sableye, Krokorok, Furfrou, Electrode
9. `searchDeckAny()` — Zorua Nasty Plot
10. `energyScaleDamage(energyCount, bonus)` — Lapras Hydro Pump, Wigglytuff, Yveltal-EX
11. `damageScaleByDefenderRetreatCost()` — (similar a bw10)
12. `returnCardFromDiscardToDeckTop()` — Simipour Recycle, Max Revive
13. `searchAndAttachEnergyFromDiscard(type, targets)` — Lapras Seafaring

---

## Parte 2 — bw10: Clasificación completa

### Counts

| Clase | Cartas únicas |
|---|---|
| V — Vanilla (ya OK) | 8 |
| E — Solo registrar | 17 |
| N — Nuevo Primitive | 47 |
| X — Extensión del engine | 28 |
| **Total** | **100** (5 son reimpresiones exactas) |

### Cards E (solo necesitan registro en registerG9/G10)

bw10-7 Shelmet (sleep), bw10-12 Larvesta (discard energy), bw10-14 Squirtle (paralyze coin),
bw10-15 Wartortle (paralyze + flipNHeads), bw10-18 Remoraid (paralyze coin),
bw10-21 Snorunt (sleep), bw10-30 Kyurem-EX (outrage + discard energies),
bw10-32 Eelektrik (paralyze coin), bw10-39 Munna (coin +20), bw10-43 Duosion (coin +20),
bw10-55 Houndour (gust + coin), bw10-57 Aron (flipUntilTails), bw10-58 Lairon (flipUntilTails),
bw10-63 Shelgon (coin +20), bw10-68 Fraxure (paralyze coin), bw10-73 Porygon2 (coin discard energy),
bw10-75 Teddiursa (flipNHeads), bw10-80 Energy Retrieval, bw10-83 Pokémon Catcher, bw10-84 Juniper

### Nuevos Primitives principales para bw10 (top 15 por impacto)

| ID | Primitive | Cartas que lo usan |
|---|---|---|
| P-B01 | `damageOneOpponentBenched(N)` | Octillery, Escavalier, Drifloon, Stoutland |
| P-B02 | `benchBasicFromDeck()` | Genesect, Kangaskhan |
| P-B03 | `returnSelfFromDiscardToDeckBottom()` | Lileep, Tirtouga, Archen |
| P-B04 | `burn()` | Houndoom Blazing Claws |
| P-B05 | `distributeDamageCounters(N, opponentAny)` | Uxie Psypower |
| P-B06 | `moveOwnEnergyToBenched()` | Glalie Reflect Energy |
| P-B07 | `discardSpecialEnergyFromDefender()` | Drifblim Derail |
| P-B08 | `bonusIfDefenderIsTeamPlasma(N)` | Sawk, Houndoom |
| P-B09 | `ignoreResistance()` | Shadow Punch (Golurk, Dusknoir) |
| P-B10 | `cantUseThisAttackNextTurn()` | Escavalier Slashing Strike |
| P-B11 | `damageEachBothSidesBenched(N)` | Aggron Aura of the Land |
| P-B12 | `discardRandomOpponentHand()` | Machamp Knock Off |
| P-B13 | `selfAttackBoostNextTurn(N)` | Ursaring Adrenalash |
| P-B14 | `millNCards(N)` | Dialga-EX Fast Forward |
| P-B15 | `moveSpecificEnergyBetweenOwn(tag)` | Porygon-Z Plasma Transfer |

### Engine Extensions (X) en bw10 — por prioridad de diseño

| ID | Extensión | Cartas |
|---|---|---|
| X-B01 | Fossil restoration mechanic | Cover Fossil, Plume Fossil, Root Fossil Lileep |
| X-B02 | Rare Candy (Stage 1 skip) | Rare Candy |
| X-B03 | Blastoise Deluge: unlimited Energy attach per Ability | Blastoise |
| X-B04 | On-Energy-Attach event hook | Genesect-EX Red Signal |
| X-B05 | Global SC immunity via Ability (Virizion-EX Verdant Wind) | Virizion-EX |
| X-B06 | Damage immunity based on attacker EX status (Suicune Safeguard) | Suicune |
| X-B07 | Continuous Special Energy attach lock (Froslass Cursed Glare) | Froslass |
| X-B08 | Iris: prize-count-scaled damage this turn | Iris Supporter |
| X-B09 | Sigilyph Toolbox: up to 4 Tools per Pokémon | Sigilyph |
| X-B10 | Machamp Badge of Discipline: global ignore Resistance | Machamp #49 |
| X-B11 | On-evolve event hook | Salamence Breakwing |
| X-B12 | Haxorus instant-KO if Team Plasma | Haxorus |
| X-B13 | Dynamic attack cost reduction from board state | Drifblim |
| X-B14 | ACE SPEC Tool grants attack action | G Booster, G Scope |
| X-B15 | Dusknoir: mid-turn damage counter redistribution Ability | Dusknoir |
| X-B16 | Sinister Mirror immunity from Team Plasma attackers | Silver Mirror Tool |
| X-B17 | Lifesplosion: bench Stage 2 directly | Cradily |
| X-B18 | Masquerain: return own Tool to hand mid-turn | Masquerain |
| X-B19 | Accelgor: cross-turn KO partner tracking | Accelgor |
| X-B20 | Mesprit: global Weakness suppression via board state | Mesprit |

---

## Parte 3 — sv3pt5: Resumen (ver audit completo en 2026-06-05-sv3pt5-effect-audit.md)

| Clase | Cartas |
|---|---|
| V | ~82 |
| E | ~28 |
| N | ~18 |
| X | ~12 mecánicas distintas |

---

## Parte 4 — Plan maestro de implementación

La deuda está organizada en olas. Cada ola se puede resolver en fases iterativas.

### OLA 0 — Registraciones fáciles (E) de los 3 sets [Sprint 1-2]
**Objetivo:** Máximo de cartas funcionales con mínimo de trabajo.
- Crear `registerG9()` para xy1 gaps (E) + alias secret rares sv3pt5
- Crear `registerG10()` para bw10 E (17 cartas)
- Resultado: ~60 cartas adicionales totalmente funcionales

**Estado:** parcial respecto del alcance original. Se implementaron las
registraciones incluidas en `b2c0220` para `xy1` y `bw10`; faltan las entradas
de `sv3pt5`, alias y auditoría de fidelidad de cada registración.

### OLA 1 — Nuevos Primitives compartidos [Sprint 3-5]
**Objetivo:** Los Primitives de mayor alcance, aplicables a múltiples sets.

Prioridad 1 (compartidos por 2+ sets):
- `damageOneOpponentBenched(N)` — xy1 + bw10 + sv3pt5
- `burn()` — bw10 + sv3pt5
- `ignoreResistance()` — bw10 + sv3pt5
- `cantUseThisAttackNextTurn()` — bw10
- `benchBasicFromDeck()` — bw10
- `damageScaleByBenchCount()` — xy1 + sv3pt5
- `moveEnergyBetweenOwn(type)` — xy1 + bw10

Prioridad 2 (específicos pero de alto impacto):
- `damageScaleByTotalActiveEnergy()` — Yveltal-EX
- `ignoreAllDefenderEffects()` — Greninja
- `searchAndAttachEnergyToBenched()` — Xerneas, Virizion-EX
- `distributeDamageCounters(N)` — Uxie

**Estado:** parcial. `c4d3f53` implementó y probó un subconjunto de primitives
y registraciones. La lista completa de esta ola y su certificación siguen
pendientes.

### OLA 2 — Primitives restantes y Trainers [Sprint 6-8]
- Todos los Primitives N-level restantes (~80 en total entre los 3 sets)
- Trainers xy1 faltantes (Evosoda, Great Ball, Cassius, etc.)
- Trainers bw10 (Caitlin, Silver Bangle, Scoop Up Cyclone, etc.)

**Estado:** parcial. `f1ccc9f` agregó primitives y Trainers concretos, pero no
completa los ~80 N-level ni todos los Trainers. Las implementaciones existentes
deben pasar la certificación nueva; Evosoda ya tiene una discrepancia conocida
porque actualmente busca la evolución a la mano en vez de jugarla directamente.

### OLA 3 — Engine Extensions simples [Sprint 9-11]
X-level que no requieren rediseñar el engine, solo agregar hooks:
- On-KO trigger (Grounding Raichu sv3pt5, Accelgor bw10)
- On-evolve trigger (Haunter sv3pt5, Salamence bw10)
- First-turn evolve exception (Spearow sv3pt5)
- Survive-KO flip (Guts sv3pt5)
- Damage immunity by attacker tag (Suicune bw10, Silver Mirror bw10)

### OLA 4 — Engine Extensions intermedias [Sprint 12-15]
- Burn status completo (X1 del audit sv3pt5)
- Conditional instant-KO (Jynx ex sv3pt5, Haxorus bw10)
- Dynamic HP (Wigglytuff ex sv3pt5)
- SC immunity via Ability (Virizion-EX bw10, Slurpuff xy1)
- Global Resistance ignore from Ability (Machamp bw10)
- Stadium per-turn effect (Cycling Road sv3pt5)
- Prize-count scaling (Iris bw10)
- Deluge/Unlimited Energy attach (Blastoise bw10)

### OLA 5 — Engine Extensions complejas [Sprint 16-20]
- Fossil restoration mechanic (sv3pt5 + bw10) — el más complejo
- Rare Candy / Stage 1 skip (bw10)
- Sigilyph Toolbox (múltiples Tools)
- ACE SPEC Tool grants attack (G Booster/G Scope)
- Dusknoir mid-turn counter redistribution
- Bench attack (Alakazam ex sv3pt5)
- Genome Hacking / copy opponent's attack (Mew ex sv3pt5)

---

## Deuda técnica total consolidada

| Categoría | Primitives nuevos | Engine Extensions |
|---|---|---|
| xy1 gaps | ~15 | ~6 |
| bw10 | ~53 | ~20 |
| sv3pt5 | ~20 | ~12 |
| **Total (con deduplicación)** | **~65 únicos** | **~30 distintas** |

**Estimación de esfuerzo:**
- OLA 0 (E registrations): 2-3 días
- OLA 1 (top Primitives): 1-2 semanas
- OLA 2 (Primitives restantes + Trainers): 3-4 semanas
- OLA 3 (X simples): 1-2 semanas
- OLA 4 (X intermedias): 2-3 semanas
- OLA 5 (X complejas): 4-6 semanas

**Total para 100% de fidelidad**: ~3 meses de desarrollo continuo.
