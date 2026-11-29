# sv3pt5 Effect Audit — Pokémon Card 151 (165 cartas)

> Fecha de audit: 2026-06-05  
> Objetivo: 100% de cobertura de efectos para que sv3pt5 sea equivalente a xy1/bw10.  
> Basado en datos de pokemontcg.io, justinbasil.com y pokemon.com/tcg.

---

## Resumen ejecutivo

| Categoría | Cartas | Trabajo |
|---|---|---|
| **Vanilla** (solo daño base, ya funciona) | ~82 | Nada |
| **E** — Solo registrar (Primitives ya existen) | ~28 | Entrada en `EffectRegistryFactory.registerG9()` |
| **N** — Nuevo Primitive + registrar | ~18 | Nuevo método en `Primitives.java` o `TrainerPrimitives.java` + registrar |
| **X** — Extensión del engine (cambio estructural) | ~12 mecánicas distintas | Nueva lógica en el engine core |

Los secret rares (sv3pt5-166 a sv3pt5-207) son reimpresiones con arte alternativo de cartas 1–151 y trainers. **Tienen los mismos efectos y necesitan registraciones alias** apuntando a la misma lógica.

---

## Parte 1 — Extensiones del engine (X)

Estas son las más costosas. Cada una es un sprint independiente.

### X1 — Estado Burn (quemado)
**Cartas afectadas:** Ninetales ex (sv3pt5-38) Heat Wave.  
**Descripción:** El status Burn no existe en el engine. `ExclusiveStatusCondition` no lo tiene. Entre turnos aplica 20 daño (o flip de moneda según reglas modernas SV: 20 fijo).  
**Archivos a modificar:** `ExclusiveStatusCondition`, `StatusEffectManager`, `BetweenTurnsPhase`, `Primitives` (método `burn(ctx)`).

### X2 — Debilidad x4 (Kabutops)
**Cartas afectadas:** Kabutops (sv3pt5-141) Ability "Ancient Logic".  
**Descripción:** El engine hardcodea multiplicador x2 en `DamageCalculator`. Necesita ser configurable (x2 por defecto, x4 si el defensor tiene esta passive ability).  
**Archivos a modificar:** `DamageCalculator`, `PassiveEffect` (nuevo método `getWeaknessMultiplier()`), `DamageCalculationHandler` (consultar passive del defensor).

### X3 — Ataques desde el banco (Alakazam ex)
**Cartas afectadas:** Alakazam ex (sv3pt5-65) "Dimensional Hand".  
**Descripción:** El engine asume que el Pokémon atacante es siempre el Active. Este ataque puede usarse estando en el banco.  
**Archivos a modificar:** `AttackAction`, `AttackPipeline`, `AttackContext` (campo `attackerIsOnBench`), `RuleValidator.canAttack()`.

### X4 — Genome Hacking (copiar ataque del rival)
**Cartas afectadas:** Mew ex (sv3pt5-151) "Genome Hacking".  
**Descripción:** El jugador elige 1 de los ataques del Active rival y lo ejecuta como si fuera de Mew ex. Requiere:
- `PendingDecision` para que el jugador elija qué ataque copiar.
- Re-despachar el pipeline con ese ataque y Mew ex como atacante.  
**Archivos a modificar:** `EffectRegistryFactory`, `AttackContext`, posiblemente un nuevo `AttackEffect` que relanza el pipeline.

### X5 — Mecánica Fósil como Pokémon (Antique Fossils)
**Cartas afectadas:** Antique Dome Fossil (sv3pt5-152), Antique Helix Fossil (sv3pt5-153), Antique Old Amber (sv3pt5-154).  
**Descripción:** Son cartas Trainer-Item que se juegan como Basic Pokémon de 60HP con abilities propias. No evolucionan. El jugador puede descartarlos voluntariamente en cualquier momento. No retroceden, no sufren Special Conditions.  
**Archivos a modificar:** `PlayTrainerAction` (nueva rama: jugar como Pokémon), `GameState.PlayerState` (bench), `RuleValidator` (no-retreat, no-status), nuevo tipo o flag en la entidad de juego.  
**Nota:** Esta es la extensión más compleja del set. Podría implementarse como una subclase `FossilInPlay` de `PokemonInPlay`.

### X6 — Trigger on-KO: Grounding (Raichu)
**Cartas afectadas:** Raichu (sv3pt5-26) Ability "Grounding".  
**Descripción:** Cuando UN Pokémon propio es noqueado, si Raichu está en juego, el jugador puede mover 1 Energía Basic [L] del Pokémon noqueado a Raichu.  
**Archivos a modificar:** `KnockoutResolver` (nuevo hook `onAllyKnockedOut`), `EffectRegistry` (nueva categoría `onKoTriggers`).

### X7 — Survive-KO flip: Guts (Machop)
**Cartas afectadas:** Machop (sv3pt5-66) Ability "Guts".  
**Descripción:** Cuando Machop recibiría suficiente daño para ser KO, flip de moneda: si cara, no es KO y queda con 10 HP.  
**Archivos a modificar:** `KnockoutResolver` (chequear passive antes de aplicar KO).

### X8 — Trigger on-evolve: Lost Soul Return (Haunter)
**Cartas afectadas:** Haunter (sv3pt5-93) Ability "Lost Soul Return".  
**Descripción:** Al jugar Haunter desde la mano para evolucionar, el oponente pone un Supporter de su pila de descarte en su mano.  
**Archivos a modificar:** `EvolveAction` (hook `onEvolve`), `EffectRegistry` (nueva categoría `onEvolveTriggers`).

### X9 — Primera-evolución en primer turno (Fearow/Spearow)
**Cartas afectadas:** Spearow (sv3pt5-21) Ability "Evolutionary Advantage".  
**Descripción:** Si el jugador va segundo, puede evolucionar Spearow en su primer turno (normalmente prohibido por las reglas). El `RuleValidator.canEvolve()` hardcodea esto.  
**Archivos a modificar:** `RuleValidator` (consultar passive ability del Pokémon objetivo antes de rechazar primera-evolución).

### X10 — HP dinámico condicional (Wigglytuff ex)
**Cartas afectadas:** Wigglytuff ex (sv3pt5-40) Ability "Expanding Body".  
**Descripción:** Si Wigglytuff ex tiene alguna Energía Especial attached, obtiene +100 HP. Esto cambia el HP máximo del Pokémon en tiempo real.  
**Archivos a modificar:** `PokemonInPlay.getMaxHp()` (consultar passives), `PassiveEffect` (nuevo método `getBonusHp(PokemonInPlay)`).

### X11 — Conditional instant-KO (Jynx ex)
**Cartas afectadas:** Jynx ex (sv3pt5-124) "Heart-Stopping Kiss".  
**Descripción:** Si el Active del oponente está Dormido, lo noquea directamente independientemente del HP.  
**Archivos a modificar:** `PostDamageEffectHandler` o `AttackEffect` (nuevo tipo de rider que puede aplicar KO incondicional si condición se cumple).

### X12 — Stadium con efecto por turno (Cycling Road)
**Cartas afectadas:** Cycling Road (sv3pt5-157).  
**Descripción:** Cada turno, cada jugador puede descartar 1 Energía Basic de su mano para robar 1 carta. Esta es una acción opcional disponible para ambos jugadores durante su Main Phase.  
**Archivos a modificar:** `MainPhase` (nueva acción disponible si este Stadium está en juego), o un nuevo tipo de `StadiumEffect` con `onTurnStart`.

---

## Parte 2 — Nuevos Primitives necesarios (N)

Métodos a agregar en `Primitives.java` o `TrainerPrimitives.java`. Una vez implementados, las cartas que los usan se registran como cualquier otro efecto.

| ID | Primitive nuevo | Descripción | Cartas que lo usan |
|---|---|---|---|
| P01 | `burn(ctx)` | Aplicar estado Burn al defensor | Ninetales ex Heat Wave, Charmeleon (algunos) |
| P02 | `shieldSelfNextTurn(ctx)` | Si cara: prevenir todo daño al atacante el siguiente turno del rival | Squirtle Withdraw |
| P03 | `retrieveTypedEnergyFromDiscardToHand(ctx, type, count)` | Poner hasta N Energías del tipo X de la pila de descarte a la mano | Wartortle Free Dive |
| P04 | `discardTypedEnergyFromHandForMultiplier(ctx, type, maxCount, damagePerUnit)` | Descartar hasta N Energías del tipo X de la mano; daño = N_descartadas × D | Blastoise ex Twin Cannons |
| P05 | `bonusDamageIfSelfHasDamage(ctx, bonus)` | Sumar bonus de daño si el atacante tiene damage counters | Charizard ex Resolute Wings |
| P06 | `nextTurnBonusDamage(ctx, bonus)` | Registrar flag: el próximo ataque de este Pokémon hace +N daño extra | Golem ex Dynamic Roll |
| P07 | `ignoreResistanceOnly(ctx)` | El daño de este ataque no aplica Resistance (pero sí Weakness) | Golem ex Rock Blaster |
| P08 | `drawNCards(ctx, n)` | Robar exactamente N cartas desde el mazo como efecto de ataque | Kangaskhan ex Triple Draw |
| P09 | `drawUntilN(ctx, n)` | Robar hasta tener N cartas en mano | Mew ex Restart ability |
| P10 | `countOpponentBenchedForDamage(ctx, bonusPerBench)` | +N de daño por cada Pokémon en el banco del rival | Alakazam ex Mind Jack |
| P11 | `damageOneBenchedWithCounters(ctx, damage)` | 80 de daño a 1 Pokémon del banco rival que tenga damage counters | Zapdos ex Multistrike |
| P12 | `discardFromOpponentHand(ctx, count)` | El rival descarta N cartas de su mano | Arbok ex Menacing Fangs |
| P13 | `trainerCountInOpponentHand(ctx, damagePerTrainer)` | Daño = N trainers en mano rival × D | Gengar Poltergeist |
| P14 | `distributeBenchCounters(ctx, totalCounters)` | Distribuir N damage counters entre los Pokémon del banco rival como el jugador quiera | Gengar Horror Attack (3 counters al banco) |
| P15 | `selfSwitchAfterAttack(ctx)` | Después del ataque, cambiar este Pokémon por uno del banco (como retiro forzado propio) | Kadabra Teleport Attack |
| P16 | `noRetreatPassive_if_energyAttached(type)` | Pokémon no tiene costo de retiro si tiene al menos 1 Energía del tipo X | Articuno Ice Float, Zapdos ex Float |
| P17 | `noRetreatForOpponent_whileActive()` | Mientras este Pokémon esté en el Active, el Active rival no puede retroceder | Omastar Primal Tentacles |
| P18 | `peekAtPrizes(ctx)` | Revelar al jugador activo sus cartas de Premio boca abajo | Daisy's Help |
| P19 | `attachEnergyFromDiscard_flip(ctx, type)` | Si cara: adjuntar 1 Energía Basic del tipo X desde descarte a Pokémon del banco | Energy Sticker |
| P20 | `swapOpponentEnergy(ctx)` | Quitar 1 Energía del Active rival a su mano; adjuntar 1 Energía de tu mano a tu Active | Giovanni's Charisma |

---

## Parte 3 — Solo registrar (E)

Cartas que usan Primitives ya existentes. Solo agregar entradas en `registerG9(registry)`.

### Ataques — Efectos ya implementados

| Carta (ID) | Ataque | Efecto existente |
|---|---|---|
| Bulbasaur (sv3pt5-1) | Leech Seed 20 | `healSelf(ctx, 20)` |
| Ivysaur (sv3pt5-2) | Leech Seed 30 | `healSelf(ctx, 20)` |
| Venusaur ex (sv3pt5-3) | Potent Whip 150 | rider: `poison(ctx)` + `confuse(ctx)` |
| Charmander (sv3pt5-4) | Ember 30 | `discardOneEnergy(ctx)` |
| Charmeleon (sv3pt5-5) | Fire Blast 90 | `discardOneEnergy(ctx)` |
| Charizard ex (sv3pt5-6) | Detonating Vortex 330 | `discardNEnergies(ctx, 3)` |
| Caterpie (sv3pt5-10) | String Shot 10 | `ifHeadsParalyze` |
| Arbok ex (sv3pt5-24) | Bind Down | `cantRetreatOnDefender(ctx)` |
| Raichu (sv3pt5-26) | Thunder 180 | `damageSelf(ctx, 50)` |
| Ninetales ex (sv3pt5-38) | Mirrored Flames 80 | modifier: if same hand size +140 (new P needed? — uses hand count comparison) → **P nueva** |
| Machamp (sv3pt5-68) | Seismic Toss | `overrideBaseDamage(ctx, 10 * selfDamageCounters)` o similar |
| Gengar (sv3pt5-94) | Horror Attack 110 | rider: bench 3 counters distribuidos (P14) |
| Jynx ex (sv3pt5-124) | Icy Wind 120 | `sleep(ctx)` |
| Kangaskhan ex (sv3pt5-115) | Incessant Punching 100x | `overrideBaseDamage(ctx, 100 * flipNHeads(ctx, 4))` |
| Zapdos ex (sv3pt5-145) | Multistrike 80 | P11 (bench damage con counters) |
| Moltres (sv3pt5-146) | Scorching Column | `discardOneEnergy(ctx)` + daño probable |

### Abilities — Efectos ya implementados (G6/G8 pattern)

| Carta (ID) | Ability | Pattern existente |
|---|---|---|
| Venusaur ex (sv3pt5-3) | Soothing Bloom — heal 60 from 1 Pokémon | `G6` pattern: `healTarget(ctx, 60)` |
| Zubat (sv3pt5-41) | Full-Vision Echo — reveal opponent's hand | `G6` pattern: reveal hand action |
| Mew ex (sv3pt5-151) | Restart — draw until 3 | `G6` pattern + P09 |
| Blastoise ex (sv3pt5-9) | Solid Shell — -30 damage | `G8` `PassiveEffect.modifyIncomingDamage(-30)` |
| Sandshrew (sv3pt5-27) | Hide in Sand — block Trainer retrieval from opp. discard | `G8` passive (similar a Forest's Curse) |
| Articuno (sv3pt5-144) | Ice Float — no retreat if has Water Energy | `G8` PassiveEffect + P16 |
| Zapdos ex (sv3pt5-145) | Float — no retreat if has Lightning Energy | `G8` PassiveEffect + P16 |
| Omastar (sv3pt5-139) | Primal Tentacles — opponent can't retreat | `G8` `PassiveEffect.blocksOpponentRetreat()` (P17) |

### Trainers — Efectos ya implementados

| Carta (ID) | Efecto | Pattern |
|---|---|---|
| Bill's Transfer (sv3pt5-156) | Supporter: look top 8, put Pokémon found in hand | similar a Ultra Ball search → P nueva parcial |
| Cycling Road (sv3pt5-157) | Stadium: each player may discard Energy to draw | X12 |
| Energy Sticker (sv3pt5-159) | Item: flip, if heads attach Basic Energy from discard to Bench | P19 |
| Leftovers (sv3pt5-163) | Tool: heal 20 end of turn if Active | PassiveEffect nuevo (end-of-turn hook) |
| Protective Goggles (sv3pt5-164) | Tool: Basic Pokémon has no Weakness | `G8` PassiveEffect (noWeakness flag) |
| Rigid Band (sv3pt5-165) | Tool: Stage 1 takes -30 damage | `G8` PassiveEffect (similar a Hard Charm pero solo Stage 1) |

---

## Parte 4 — Cartas Vanilla (no requieren trabajo de engine)

Estas cartas tienen ataques con solo daño base o efectos simples que el engine ya maneja. No necesitan registro en `EffectRegistryFactory`.

```
Metapod, Butterfree, Weedle, Beedrill, Pidgey, Pidgeotto, Pidgeot,
Rattata (simple), Ekans, Pikachu, Sandslash, Nidoran♀, Nidorina, 
Nidoqueen, Nidoran♂, Nidorino, Nidoking, Clefairy, Clefable, Vulpix,
Jigglypuff, Golbat, Oddish, Gloom, Vileplume*, Paras, Parasect, 
Venonat, Venomoth, Diglett, Dugtrio, Meowth, Persian, Psyduck, 
Golduck, Mankey, Primeape, Growlithe, Arcanine, Poliwag, Poliwhirl, 
Poliwrath, Abra, Machoke, Bellsprout, Weepinbell, Victreebel, 
Tentacool, Tentacruel, Geodude, Graveler, Ponyta, Rapidash, Slowpoke,
Slowbro, Magnemite, Magneton, Farfetch'd, Doduo, Dodrio, Seel, 
Dewgong, Grimer, Muk, Shellder, Cloyster, Gastly, Onix, Drowzee, 
Hypno, Krabby, Kingler, Voltorb, Electrode, Exeggcute, Exeggutor, 
Cubone, Marowak, Hitmonlee, Hitmonchan, Lickitung, Koffing, Weezing, 
Rhyhorn, Rhydon, Chansey, Tangela, Horsea, Seadra, Goldeen, Seaking, 
Staryu, Scyther, Electabuzz, Magmar, Pinsir, Tauros, Magikarp, 
Gyarados*, Lapras*, Eevee, Vaporeon, Jolteon, Flareon, Porygon, 
Omanyte, Kabuto, Aerodactyl, Dratini, Dragonair, Dragonite*, Mewtwo,
Moltres (simple)
```

*Necesitan verificación final del texto exacto, probablemente vanilla.

---

## Parte 5 — Secret Rares: registraciones alias

Los secret rares sv3pt5-166 a sv3pt5-207 son reimpresiones de cartas ya existentes en el set. Hay que registrar sus IDs apuntando a la misma lógica que la carta base:

| Secret Rare ID | Misma carta que |
|---|---|
| sv3pt5-182 | sv3pt5-3 (Venusaur ex) |
| sv3pt5-183 | sv3pt5-6 (Charizard ex) |
| sv3pt5-184 | sv3pt5-9 (Blastoise ex) |
| sv3pt5-185 | sv3pt5-24 (Arbok ex) |
| sv3pt5-186 | sv3pt5-38 (Ninetales ex) |
| sv3pt5-187 | sv3pt5-40 (Wigglytuff ex) |
| sv3pt5-188 | sv3pt5-65 (Alakazam ex) |
| sv3pt5-189 | sv3pt5-76 (Golem ex) |
| sv3pt5-190 | sv3pt5-115 (Kangaskhan ex) |
| sv3pt5-191 | sv3pt5-124 (Jynx ex) |
| sv3pt5-192 | sv3pt5-145 (Zapdos ex) |
| sv3pt5-193 | sv3pt5-151 (Mew ex) |
| sv3pt5-194 | sv3pt5-156 (Bill's Transfer) |
| sv3pt5-195 | sv3pt5-158 (Daisy's Help) |
| sv3pt5-196 | sv3pt5-160 (Erika's Invitation) |
| sv3pt5-197 | sv3pt5-161 (Giovanni's Charisma) |
| sv3pt5-198..205 | Mismas cartas ex y trainers |
| sv3pt5-206 | Switch (already registered xy1-147) |
| sv3pt5-207 | Basic Psychic Energy (vanilla) |

---

## Parte 6 — Plan de implementación en fases

### Sprint 1 — Foundation + Easy Registrations
**Objetivo:** `registerG9()` en EffectRegistryFactory con todos los efectos E (Primitives existentes).
**Entrega:** ~28 cartas funcionales con sus ataques y abilities usando código ya existente.
- Crear `registerG9(registry)` en `EffectRegistryFactory`
- Registrar todos los ataques de la tabla E
- Registrar todas las abilities G6/G8 tipo existente
- Tests por cada registration nueva

### Sprint 2 — Nuevos Primitives (P01–P10)
**Objetivo:** Implementar P01 (Burn), P02–P10 en `Primitives.java`, registrar cartas que los usan.
- Burn status completo (P01 requiere también X1 para engine status)
- Heal/shield/retrieve energía
- Modificadores de daño condicionales
- Nuevo Trainer: Daisy's Help, Energy Sticker, Giovanni's Charisma

### Sprint 3 — Nuevos Primitives (P11–P20) + Tools restantes
- Bench damage específicos
- Trainer card effects complejos
- Passive abilities restantes (Protective Goggles, Rigid Band, Big Air Balloon, Omastar, etc.)

### Sprint 4 — Extensions simples (X2, X6, X7, X9)
- X2: Weakness x4 (Kabutops)
- X6: On-KO trigger Grounding (Raichu)
- X7: Survive-KO Guts (Machop)
- X9: First-turn evolve (Fearow/Spearow)

### Sprint 5 — Extensions intermedias (X8, X10, X11, X12)
- X8: On-evolve trigger (Haunter)
- X10: Dynamic HP Wigglytuff ex
- X11: Conditional instant-KO Jynx ex
- X12: Stadium per-turn effect (Cycling Road)

### Sprint 6 — Extensions complejas (X3, X4)
- X3: Bench attack Alakazam ex Dimensional Hand
- X4: Genome Hacking Mew ex

### Sprint 7 — El más complejo: Fossil mechanic (X5)
- Antique Dome/Helix/Old Amber
- Requiere cambios estructurales en cómo Trainer Items pueden entrar al campo

### Sprint 8 — Alias secret rares + regresión completa
- Registrar todos los alias sv3pt5-166 a sv3pt5-207
- Correr suite completa + integration tests
- Verificar que 100% de efectos tienen test unitario
