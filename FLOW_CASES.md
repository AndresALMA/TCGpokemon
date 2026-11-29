# FLOW_CASES.md

# Pokémon TCG Live — Catálogo de escenarios para auditoría completa de flujo

Este documento está listo para enviarse a un agente de IA que deba comprobar si una implementación propia de una partida de **Pokémon TCG Live** contempla todas las posibilidades funcionales relevantes.

El objetivo no es validar estética, animaciones ni copia visual exacta. El objetivo es validar **equivalencia funcional**: acciones legales, acciones ilegales, timing, cambios de zona, información oculta, resolución de efectos, condiciones especiales, KOs, Prize Cards, condiciones de victoria y estados límite.

> Nota importante: “todos los posibles escenarios” no puede significar todas las combinaciones exactas de cartas existentes, porque hay miles de cartas y muchas interacciones dependen del texto impreso. Este archivo cubre todas las **familias de escenarios** que el motor debe soportar. Para cartas concretas, el agente debe aplicar siempre el texto exacto de la carta.

---

## 0. Jerarquía de reglas

El agente debe aplicar esta prioridad:

1. Texto exacto de la carta.
2. Reglas generales oficiales del Pokémon TCG.
3. Reglas del formato elegido.
4. Comportamiento del cliente digital.
5. UI/UX secundaria.

Si una carta contradice una regla general, gana la carta.

---

## 1. Salida esperada del agente

El agente debe devolver un informe en este formato:

```md
# Informe de auditoría FLOW_CASES

## Resumen
- Casos revisados:
- Casos correctos:
- Casos con bug:
- Casos no implementados:
- Casos no verificables:

## Bugs críticos
| ID | Caso | Esperado | Observado | Evidencia |

## Bugs altos
| ID | Caso | Esperado | Observado | Evidencia |

## Bugs medios
| ID | Caso | Esperado | Observado | Evidencia |

## Bugs bajos
| ID | Caso | Esperado | Observado | Evidencia |

## Reglas faltantes
| ID | Regla faltante | Impacto |

## Casos dependientes de carta
| ID | Motivo | Recomendación |
```

---

## 2. Severidad

| Severidad | Definición |
|---|---|
| Crítica | Rompe condiciones de victoria, corrompe zonas, duplica cartas, pierde cartas, permite estados imposibles o deja la partida colgada. |
| Alta | Permite acciones ilegales, bloquea acciones legales o resuelve mal turno, ataque, KO, Prize Cards, daño o efectos. |
| Media | Timing visual incorrecto, feedback incompleto, selección incómoda o error que no altera el resultado final. |
| Baja | Diferencia cosmética sin impacto jugable. |

---

## 3. Zonas obligatorias

Cada jugador debe tener:

- Deck.
- Hand.
- Active Spot.
- Bench.
- Prize Cards.
- Discard Pile.
- Lost Zone si alguna carta la usa.
- Cartas adjuntas a cada Pokémon.
- Estado de condiciones especiales.
- Estado de efectos temporales.
- Registro de flags por turno.
- Registro de efectos “once during your turn”.
- Zona temporal de resolución.

Zonas globales:

- Stadium en juego.
- Estado de turno.
- Jugador activo.
- Historial/log.
- Estado de victoria/derrota.

---

## 4. Invariantes globales

| ID | Invariante | Severidad |
|---|---|---|
| INV-001 | Una carta única no puede existir en dos zonas a la vez. | Crítica |
| INV-002 | Cada jugador tiene como máximo 1 Pokémon Activo. | Crítica |
| INV-003 | Cada jugador tiene como máximo 5 Pokémon en Banca salvo efecto explícito. | Crítica |
| INV-004 | Si una carta cambia de zona, debe desaparecer de la zona anterior. | Crítica |
| INV-005 | La mano del rival es privada salvo efecto. | Alta |
| INV-006 | El mazo es privado salvo efecto. | Alta |
| INV-007 | Las Prize Cards son privadas salvo efecto. | Alta |
| INV-008 | El discard y Lost Zone son zonas públicas si existen. | Media |
| INV-009 | Atacar termina el turno salvo texto específico. | Alta |
| INV-010 | El motor debe bloquear acciones ilegales aunque la UI falle. | Crítica |
| INV-011 | El estado visual debe coincidir con el estado lógico al finalizar cada acción. | Alta |
| INV-012 | Los efectos obligatorios no pueden omitirse. | Alta |
| INV-013 | Los efectos opcionales deben permitir rechazar. | Alta |
| INV-014 | El jugador indicado por el texto debe tomar la decisión, no siempre el jugador activo. | Alta |
| INV-015 | No puede quedar una partida activa sin Pokémon Activo si el jugador tiene Pokémon disponibles en Banca. | Crítica |
| INV-016 | La partida debe terminar inmediatamente cuando se cumple una condición de victoria. | Crítica |
| INV-017 | Los flags de turno deben reiniciarse al inicio correcto de cada turno. | Alta |
| INV-018 | Los efectos temporales deben expirar en el momento correcto. | Alta |
| INV-019 | Los KOs simultáneos deben resolverse sin perder premios ni triggers. | Crítica |
| INV-020 | Las búsquedas, revelados y barajados deben respetar privacidad y texto exacto. | Alta |

---

## 5. Máquina de estados de referencia

```mermaid
stateDiagram-v2
    [*] --> DeckValidation
    DeckValidation --> Matchmaking
    Matchmaking --> CoinFlip
    CoinFlip --> InitialDraw
    InitialDraw --> MulliganCheck
    MulliganCheck --> InitialDraw: no Basic Pokémon
    MulliganCheck --> ChooseActive: has Basic Pokémon
    ChooseActive --> ChooseBench
    ChooseBench --> SetPrizeCards
    SetPrizeCards --> RevealSetup
    RevealSetup --> TurnStart
    TurnStart --> DrawForTurn
    DrawForTurn --> MainPhase
    MainPhase --> AttackDeclaration
    MainPhase --> ManualEndTurn
    AttackDeclaration --> AttackResolution
    AttackResolution --> KOCheck
    KOCheck --> PrizeResolution
    PrizeResolution --> Promotion
    Promotion --> VictoryCheck
    ManualEndTurn --> PokemonCheckup
    VictoryCheck --> PokemonCheckup: no winner
    PokemonCheckup --> CheckupKOCheck
    CheckupKOCheck --> PrizeResolution: KO
    CheckupKOCheck --> TurnStart: no KO
    VictoryCheck --> GameEnd: winner
    TurnStart --> GameEnd: deck-out
    MainPhase --> GameEnd: concede
```

---


## 6. Prepartida y validación de mazo

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| PRE-001 | Mazo con exactamente 60 cartas | Intentar iniciar partida | Debe permitir si el resto del mazo es legal. | Alta |
| PRE-002 | Mazo con menos de 60 cartas | Intentar iniciar partida | Debe bloquear. | Crítica |
| PRE-003 | Mazo con más de 60 cartas | Intentar iniciar partida | Debe bloquear. | Crítica |
| PRE-004 | Mazo sin Pokémon Básico | Validación | Debe bloquear. | Crítica |
| PRE-005 | Mazo con al menos 1 Pokémon Básico | Validación | Debe permitir si el resto es legal. | Alta |
| PRE-006 | Más de 4 copias de una carta no exenta | Validación | Debe bloquear. | Alta |
| PRE-007 | Más de 4 Energías Básicas | Validación | Debe permitir. | Alta |
| PRE-008 | Carta no legal en Standard | Seleccionar formato Standard | Debe bloquear el mazo o marcarlo inválido. | Alta |
| PRE-009 | Carta legal en Expanded pero no Standard | Seleccionar Standard | Debe bloquear. | Alta |
| PRE-010 | Carta baneada o restringida | Validación | Debe aplicar restricción vigente. | Alta |
| PRE-011 | Carta desconocida o no implementada | Validación | Debe marcar error controlado, no iniciar partida corrupta. | Alta |
| PRE-012 | IDs duplicados de la misma instancia de carta | Validación interna | Debe bloquear o normalizar sin duplicar cartas. | Crítica |
| PRE-013 | Variante artística de una carta | Validación | Debe contar correctamente por nombre/regla de formato. | Alta |
| PRE-014 | Mazo válido casual | Iniciar casual | Debe pasar a matchmaking casual. | Media |
| PRE-015 | Mazo válido ranked | Iniciar ranked | Debe pasar a matchmaking ranked. | Media |
| PRE-016 | Cancelar matchmaking | Usuario cancela búsqueda | Debe volver al menú sin partida fantasma. | Media |
| PRE-017 | Rival encontrado y carga falla | Carga inicial | Debe cancelar limpiamente o declarar desconexión según producto. | Alta |
| PRE-018 | Formato no soportado | Usuario intenta usarlo | Debe informar no soportado, no romper. | Media |


## 7. Matchmaking, moneda inicial y elección de salida

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| START-001 | Ambos jugadores cargan | Inicio de partida | Se crean estados separados y consistentes. | Crítica |
| START-002 | Barajado inicial | Antes de robar | Cada mazo se aleatoriza independientemente. | Alta |
| START-003 | Moneda inicial | Lanzamiento | Debe producir un ganador de forma autoritativa. | Alta |
| START-004 | Ganador elige ir primero | Selección | Ese jugador recibe el primer turno. | Alta |
| START-005 | Ganador elige ir segundo | Selección | El rival recibe el primer turno. | Alta |
| START-006 | Timeout en elección inicial | No elige | Aplicar default o derrota por inactividad según implementación. | Media |
| START-007 | Discrepancia entre clientes | Estado de moneda distinto | Servidor/estado autoritativo prevalece. | Crítica |
| START-008 | Reconexión durante moneda | Cliente vuelve | No debe relanzar la moneda si ya fue resuelta. | Alta |
| START-009 | UI muestra ganador incorrecto | Pantalla de elección | Debe corregirse; si habilita decisión incorrecta, bug alto. | Alta |


## 8. Setup inicial y mulligans

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| SETUP-001 | Robo inicial | Cada jugador roba 7 cartas | Cada mano tiene 7 cartas si el mazo está en estado válido. | Crítica |
| SETUP-002 | Mano con Básico | Mulligan check | No debe forzar mulligan. | Alta |
| SETUP-003 | Mano sin Básico | Mulligan check | Debe revelar mano inválida, barajar y robar 7 de nuevo. | Alta |
| SETUP-004 | Mulligans múltiples | Varias manos sin Básico | Debe repetir hasta tener Básico. | Alta |
| SETUP-005 | Mulligan voluntario con Básico | Usuario intenta | Debe bloquear. | Alta |
| SETUP-006 | Ambos hacen mulligan | Setup | Debe calcular diferencia neta correctamente. | Alta |
| SETUP-007 | Solo un jugador hace mulligan | Setup | El rival puede robar cartas extra según reglas. | Alta |
| SETUP-008 | Rival decide no robar extra | Decisión opcional | Debe permitir si el robo extra es opcional. | Alta |
| SETUP-009 | Elegir Activo | Mano con varios Básicos | Debe permitir elegir exactamente 1 Básico. | Alta |
| SETUP-010 | Elegir Activo no Básico | Intento | Debe bloquear. | Alta |
| SETUP-011 | Confirmar setup sin Activo | Intento | Debe bloquear. | Crítica |
| SETUP-012 | Poner Básicos en Banca | Setup | Debe permitir hasta 5. | Alta |
| SETUP-013 | Poner sexto Pokémon en Banca | Setup | Debe bloquear salvo efecto específico. | Alta |
| SETUP-014 | Poner Evolución en Banca | Setup | Debe bloquear salvo efecto específico. | Alta |
| SETUP-015 | No poner Bench | Setup | Debe permitir si hay Activo. | Alta |
| SETUP-016 | Colocar Prize Cards | Después de setup | Cada jugador coloca 6 cartas boca abajo desde su mazo. | Crítica |
| SETUP-017 | Revelar Activos y Bancas | Ambos confirman setup | Activos y Bancas se revelan; manos y premios siguen ocultos. | Alta |
| SETUP-018 | Cancelar selección antes de confirmar | UI setup | Debe restaurar estado anterior. | Media |
| SETUP-019 | Desconexión durante setup | Cliente se cae | Debe reconectar o resolver inactividad sin corromper partida. | Alta |
| SETUP-020 | Carta Básica no reconocida por variante | Setup | Debe reconocerla como Básico si lo es. | Alta |


## 9. Inicio de turno y robo obligatorio

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| TURN-001 | Inicio normal | Turn start | Jugador activo roba 1 carta. | Crítica |
| TURN-002 | Mazo vacío al inicio | Debe robar | Jugador pierde inmediatamente. | Crítica |
| TURN-003 | Mazo con 1 carta | Debe robar | Roba esa carta, queda con mazo 0 y sigue jugando. | Alta |
| TURN-004 | Mazo queda vacío en fase principal | Efecto de robo | No pierde hasta que deba robar al inicio de turno. | Alta |
| TURN-005 | Robo obligatorio cancelable | Usuario intenta cancelar | No debe permitir. | Crítica |
| TURN-006 | Flags de turno | Nuevo turno | Reinicia attach, Supporter, Stadium, retreat y once-per-turn. | Alta |
| TURN-007 | Efectos de inicio de turno | Trigger | Resolver según timing indicado por cartas. | Alta |
| TURN-008 | Primer turno del primer jugador | Turn start | Roba normalmente. | Alta |
| TURN-009 | Turno extra por carta | Transición | Debe respetar texto y reiniciar flags según corresponda. | Alta |
| TURN-010 | Efectos hasta fin de turno anterior | Cambio de turno | Deben expirar correctamente. | Alta |


## 10. Restricciones del primer turno

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| FIRST-001 | Primer jugador intenta atacar | Primer turno de la partida | Debe bloquear. | Alta |
| FIRST-002 | Primer jugador intenta jugar Supporter | Primer turno de la partida | Debe bloquear. | Alta |
| FIRST-003 | Primer jugador juega Item | Primer turno | Debe permitir si es legal. | Alta |
| FIRST-004 | Primer jugador juega Stadium | Primer turno | Debe permitir si es legal. | Alta |
| FIRST-005 | Primer jugador adjunta Energía | Primer turno | Debe permitir 1 attach manual. | Alta |
| FIRST-006 | Primer jugador usa Ability | Primer turno | Debe permitir si la Ability lo permite. | Alta |
| FIRST-007 | Primer jugador intenta evolucionar | Primer turno | Debe bloquear salvo efecto explícito. | Alta |
| FIRST-008 | Segundo jugador ataca | Primer turno del segundo jugador | Debe permitir si cumple costes y condiciones. | Alta |
| FIRST-009 | Segundo jugador juega Supporter | Primer turno del segundo jugador | Debe permitir. | Alta |
| FIRST-010 | Segundo jugador intenta evolucionar | Primer turno del segundo jugador | Debe bloquear salvo efecto explícito. | Alta |
| FIRST-011 | Carta permite excepción | Texto específico | El texto de carta prevalece. | Alta |
| FIRST-012 | Motor permite ataque aunque UI lo oculte | Input externo | Debe bloquear a nivel motor. | Crítica |


## 11. Pokémon Básicos y Banca

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| BASIC-001 | Jugar Básico en Banca vacía | Mano -> Bench | Debe permitir. | Alta |
| BASIC-002 | Jugar varios Básicos | Mismo turno | Debe permitir hasta límite. | Alta |
| BASIC-003 | Banca llena | Intentar jugar Básico | Debe bloquear. | Alta |
| BASIC-004 | Jugar Evolución como Básico | Mano -> Bench | Debe bloquear salvo efecto. | Alta |
| BASIC-005 | Jugar Básico al Active con Activo existente | Intento | Debe bloquear salvo efecto de cambio. | Alta |
| BASIC-006 | Básico puesto por efecto desde deck | Deck -> Bench | Debe revelar/barajar según texto. | Alta |
| BASIC-007 | Básico puesto por efecto desde discard | Discard -> Bench | Debe mover carta correcta. | Alta |
| BASIC-008 | Básico puesto por efecto desde Prize | Prize -> Bench | Solo si texto lo permite. | Alta |
| BASIC-009 | Sin espacio para efecto que pone Pokémon | Resolución | Bloquear o resolver parcialmente según texto. | Alta |
| BASIC-010 | Límite de Banca modificado | Efecto Stadium/Ability | Aplicar nuevo límite y manejar exceso según texto. | Alta |
| BASIC-011 | Pokémon entra este turno | Tracking | Debe quedar marcado como no evolucionable este turno. | Alta |


## 12. Evolución

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| EVO-001 | Básico a Stage 1 legal | Mano -> sobre Pokémon | Permitir si estaba en juego desde turno anterior. | Alta |
| EVO-002 | Stage 1 a Stage 2 legal | Mano -> sobre Pokémon | Permitir si cumple timing. | Alta |
| EVO-003 | Evolucionar Pokémon jugado este turno | Intento | Debe bloquear salvo efecto. | Alta |
| EVO-004 | Evolucionar en primer turno | Intento | Debe bloquear salvo efecto. | Alta |
| EVO-005 | Evolucionar dos veces mismo Pokémon | Mismo turno | Debe bloquear salvo efecto. | Alta |
| EVO-006 | Evolucionar varios Pokémon distintos | Mismo turno | Debe permitir. | Alta |
| EVO-007 | Evolución incorrecta por nombre | Intento | Debe bloquear. | Alta |
| EVO-008 | Rare Candy o efecto similar | Evolución especial | Aplicar restricciones exactas. | Alta |
| EVO-009 | Evolución conserva daño | Evolucionar con daño | Contadores permanecen. | Alta |
| EVO-010 | Evolución elimina condiciones | Evolucionar Pokémon afectado | Remueve Asleep, Burned, Confused, Paralyzed y Poisoned. | Alta |
| EVO-011 | Evolución conserva Energías/Tools | Evolucionar | Cartas adjuntas permanecen salvo texto. | Alta |
| EVO-012 | Evolución cambia HP | Después de evolucionar | Usar HP nuevo y revisar KO si daño >= HP. | Alta |
| EVO-013 | Evolución cambia ataques/Abilities | Después | Usar carta nueva. | Alta |
| EVO-014 | Evolución desde deck | Efecto | Buscar, revelar si corresponde, evolucionar y barajar. | Alta |
| EVO-015 | Mega evolución antigua termina turno | Texto específico | Termina turno si la carta lo dice. | Alta |


## 13. Energías

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| ENERGY-001 | Attach manual al Activo | Mano -> Pokémon | Permitir 1 vez por turno. | Alta |
| ENERGY-002 | Attach manual a la Banca | Mano -> Pokémon | Permitir 1 vez por turno. | Alta |
| ENERGY-003 | Segundo attach manual | Mismo turno | Bloquear salvo efecto. | Alta |
| ENERGY-004 | Attach por efecto | Carta/Ability | No consume attach manual salvo texto. | Alta |
| ENERGY-005 | Attach desde discard | Efecto | Mover carta desde discard. | Alta |
| ENERGY-006 | Attach desde deck | Efecto | Buscar/revelar/barajar según texto. | Alta |
| ENERGY-007 | Energía especial con condición | Cómputo | Solo provee Energía si cumple condición. | Alta |
| ENERGY-008 | Energía provee múltiples tipos | Cómputo | Contar según texto. | Alta |
| ENERGY-009 | Descartar Energía por coste | Ataque/retirada | Mover al discard correcto. | Alta |
| ENERGY-010 | Energía a Lost Zone | Efecto | Mover a Lost Zone, no discard. | Alta |
| ENERGY-011 | Cancelar attach antes de confirmar | UI | No mover carta ni consumir flag. | Alta |
| ENERGY-012 | Attach manual después de attach por efecto | Mismo turno | Debe permitir si manual no fue usado. | Alta |


## 14. Trainers: Item, Supporter, Stadium y Tool

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| TRAIN-001 | Jugar Item legal | Mano -> resolución -> discard | Permitir. | Alta |
| TRAIN-002 | Jugar varios Items | Mismo turno | Permitir si cada uno es legal. | Alta |
| TRAIN-003 | Item sin objetivo legal | Intento | Bloquear salvo texto. | Alta |
| TRAIN-004 | Item con coste adicional | Jugar | Exigir coste antes de efecto si corresponde. | Alta |
| TRAIN-005 | Supporter legal | Primer Supporter del turno | Permitir si no viola restricciones. | Alta |
| TRAIN-006 | Segundo Supporter | Mismo turno | Bloquear salvo efecto. | Alta |
| TRAIN-007 | Supporter primer turno del primer jugador | Intento | Bloquear. | Alta |
| TRAIN-008 | Supporter primer turno del segundo jugador | Intento | Permitir. | Alta |
| TRAIN-009 | Stadium sin Stadium en juego | Mano -> Stadium | Permitir. | Alta |
| TRAIN-010 | Stadium distinto reemplaza anterior | Jugar Stadium | Anterior va a discard. | Alta |
| TRAIN-011 | Stadium mismo nombre que actual | Intento | Bloquear salvo efecto. | Alta |
| TRAIN-012 | Segundo Stadium del turno | Intento | Bloquear salvo efecto. | Alta |
| TRAIN-013 | Tool a Pokémon sin Tool | Mano -> adjunta | Permitir si objetivo legal. | Alta |
| TRAIN-014 | Tool a Pokémon con Tool | Intento | Bloquear salvo regla/efecto. | Alta |
| TRAIN-015 | Tool con restricción de objetivo | Intento | Solo mostrar objetivos legales. | Alta |
| TRAIN-016 | Tool se descarta por KO | KO | Tool va al discard salvo texto. | Alta |


## 15. Abilities

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| ABIL-001 | Ability pasiva | Estado continuo | Aplicar mientras la condición se cumpla. | Alta |
| ABIL-002 | Ability activable una vez por turno | Uso | Permitir una vez y marcar usada. | Alta |
| ABIL-003 | Reusar Ability once-per-turn | Mismo turno | Bloquear. | Alta |
| ABIL-004 | Dos copias con Ability individual | Uso | Cada instancia puede usarse si el texto lo permite. | Alta |
| ABIL-005 | Ability con límite global | Uso | Aplicar límite global si el texto lo dice. | Alta |
| ABIL-006 | Ability requiere estar Activo | Pokémon en Banca | Bloquear. | Alta |
| ABIL-007 | Ability usable desde Banca | Pokémon en Banca | Permitir. | Alta |
| ABIL-008 | Ability bloqueada por efecto | Estado | Bloquear si corresponde. | Alta |
| ABIL-009 | Ability con coste | Uso | Exigir coste legal. | Alta |
| ABIL-010 | Ability sin objetivo legal | Intento | Bloquear salvo texto. | Alta |
| ABIL-011 | Ability obligatoria | Trigger | Resolver automáticamente. | Alta |
| ABIL-012 | Ability opcional | Trigger/uso | Permitir aceptar o rechazar. | Alta |
| ABIL-013 | Ability al entrar en juego | Trigger | Resolver en timing correcto. | Alta |
| ABIL-014 | Ability al evolucionar | Trigger | Resolver tras evolución legal. | Alta |
| ABIL-015 | Ability al quedar KO | Trigger | Resolver en orden correcto. | Alta |
| ABIL-016 | Pokémon deja juego y vuelve | Nueva instancia | Resetear usos según reglas. | Alta |


## 16. Retirada manual y cambios de Activo

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| RET-001 | Retirada legal | Activo con coste pagable y Bench | Permitir. | Alta |
| RET-002 | Retirada sin Bench | Intento | Bloquear. | Alta |
| RET-003 | Retirada sin Energías suficientes | Intento | Bloquear. | Alta |
| RET-004 | Retirada coste 0 | Intento | Permitir sin descartar. | Alta |
| RET-005 | Elegir Energías para pagar | Retirada | Permitir elegir cartas correctas. | Alta |
| RET-006 | Retirada estando Asleep | Intento | Bloquear. | Alta |
| RET-007 | Retirada estando Paralyzed | Intento | Bloquear. | Alta |
| RET-008 | Retirada estando Confused | Intento | Permitir si paga coste. | Alta |
| RET-009 | Retirada remueve condiciones | Después del cambio | Condiciones del Pokémon movido a Banca se eliminan. | Alta |
| RET-010 | Segunda retirada manual | Mismo turno | Bloquear salvo efecto. | Alta |
| RET-011 | Switch por efecto | Carta | No consume retreat manual salvo texto. | Alta |
| RET-012 | Cannot retreat | Intento de retreat | Bloquear retreat pero no necesariamente switch. | Alta |
| RET-013 | Cannot switch | Efecto de cambio | Bloquear si el efecto lo cubre. | Alta |
| RET-014 | Cancelar retirada | UI | No descartar Energías ni consumir flag. | Alta |


## 17. Ataque: validación, coste y resolución

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| ATK-001 | Ataque con Energías suficientes | Elegir ataque | Permitir. | Alta |
| ATK-002 | Ataque sin Energías suficientes | Intento | Bloquear. | Alta |
| ATK-003 | Ataque con Energía especial válida | Validación | Contar correctamente. | Alta |
| ATK-004 | Ataque estando Asleep | Intento | Bloquear. | Alta |
| ATK-005 | Ataque estando Paralyzed | Intento | Bloquear. | Alta |
| ATK-006 | Ataque estando Confused | Intento | Resolver moneda de Confusión. | Alta |
| ATK-007 | Ataque impedido por efecto | Intento | Bloquear. | Alta |
| ATK-008 | Ataque con coste adicional | Declaración | Exigir coste en timing correcto. | Alta |
| ATK-009 | Ataque con coste no pagable | Intento | Bloquear o fallar según texto. | Alta |
| ATK-010 | Ataque requiere objetivo | Resolución | Mostrar solo objetivos legales. | Alta |
| ATK-011 | Ataque sin objetivo obligatorio | Intento | Bloquear. | Alta |
| ATK-012 | Ataque con objetivo opcional | Resolución | Permitir omitir. | Alta |
| ATK-013 | Ataque con una moneda | Resolución | Aplicar resultado. | Alta |
| ATK-014 | Ataque con múltiples monedas | Resolución | Contar caras/cruces correctamente. | Alta |
| ATK-015 | Ataque que termina el turno | Después de resolver | No permitir fase principal posterior. | Alta |
| ATK-016 | Ataque que no hace daño pero aplica efecto | Resolución | Aplicar efecto si es legal. | Alta |


## 18. Confusión

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| CONF-001 | Confused ataca y sale cara | Moneda | Ataque continúa. | Alta |
| CONF-002 | Confused ataca y sale cruz | Moneda | Ataque falla y atacante recibe 3 contadores de daño. | Alta |
| CONF-003 | Confusion causa KO del atacante | KO check | Procesar KO y Prize Cards correctamente. | Alta |
| CONF-004 | Ataque falla por Confusion | Resolución | No aplicar daño ni efectos del ataque fallido. | Alta |
| CONF-005 | Confusion no impide retreat | Retirada | Permitir si paga coste. | Alta |
| CONF-006 | Confusion se elimina al ir a Banca | Switch/retreat | Remover condición. | Alta |
| CONF-007 | Confusion coexiste con Poison/Burn | Estado | Debe coexistir. | Alta |
| CONF-008 | Confusion reemplaza Asleep/Paralyzed | Aplicar condición | Solo una condición de rotación. | Alta |


## 19. Cálculo de daño

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| DMG-001 | Daño base simple | Ataque | Colocar contadores equivalentes. | Alta |
| DMG-002 | Daño base 0 | Ataque | No colocar daño salvo modificadores. | Alta |
| DMG-003 | Modificador del atacante | Cálculo | Aplicar en orden correcto. | Alta |
| DMG-004 | Weakness | Activo defensor | Multiplicar según carta. | Alta |
| DMG-005 | Resistance | Activo defensor | Restar según carta. | Alta |
| DMG-006 | Modificador del defensor | Cálculo | Aplicar en timing correcto. | Alta |
| DMG-007 | Daño final menor que 0 | Cálculo | Tratar como 0. | Alta |
| DMG-008 | Daño a Banca | Ataque | No aplicar Weakness/Resistance salvo texto. | Alta |
| DMG-009 | Poner contadores de daño | Efecto | No aplicar Weakness/Resistance. | Alta |
| DMG-010 | Prevención de daño | Cálculo | No colocar daño prevenido. | Alta |
| DMG-011 | Prevención de efectos | Resolución | Distinguir efectos de daño. | Alta |
| DMG-012 | Ataque ignora efectos | Resolución | Atravesar prevención aplicable. | Alta |
| DMG-013 | Daño variable por Energías | Cálculo | Contar Energías vigentes. | Alta |
| DMG-014 | Daño variable por Prize Cards | Cálculo | Usar conteo actual. | Alta |
| DMG-015 | Daño simultáneo a varios Pokémon | Resolución | Marcar KOs después de aplicar todo el daño. | Alta |
| DMG-016 | Recoil al atacante | Resolución | Aplicar al atacante en timing correcto. | Alta |


## 20. Efectos de ataque

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| EFF-001 | Aplicar Poisoned | Ataque | Defensor queda Poisoned si no está protegido. | Alta |
| EFF-002 | Aplicar Burned | Ataque | Defensor queda Burned si no está protegido. | Alta |
| EFF-003 | Aplicar Asleep | Ataque | Defensor queda Asleep y reemplaza Confused/Paralyzed. | Alta |
| EFF-004 | Aplicar Confused | Ataque | Defensor queda Confused y reemplaza Asleep/Paralyzed. | Alta |
| EFF-005 | Aplicar Paralyzed | Ataque | Defensor queda Paralyzed y reemplaza Asleep/Confused. | Alta |
| EFF-006 | Descartar Energía rival | Efecto | Mover Energía correcta al discard. | Alta |
| EFF-007 | Cambiar Active rival | Efecto | Jugador indicado elige según texto. | Alta |
| EFF-008 | Curar daño | Efecto | No curar por debajo de 0 contadores. | Alta |
| EFF-009 | Mover Energía | Efecto | Mover sin duplicar ni descartar salvo texto. | Alta |
| EFF-010 | Enviar cartas a Lost Zone | Efecto | Mover a Lost Zone, no discard. | Alta |
| EFF-011 | Prevenir daño próximo turno | Efecto temporal | Crear efecto con expiración correcta. | Alta |
| EFF-012 | Impedir retreat próximo turno | Efecto temporal | Aplicar a Pokémon correcto. | Alta |


## 21. Knock Out

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| KO-001 | Daño igual a HP | KO check | Pokémon queda KO. | Crítica |
| KO-002 | Daño mayor a HP | KO check | Pokémon queda KO. | Crítica |
| KO-003 | Daño menor a HP | KO check | Pokémon permanece. | Alta |
| KO-004 | KO de Active rival | Resolución | Tomar Prize Cards y promover si corresponde. | Crítica |
| KO-005 | KO de Benched rival | Resolución | Tomar Prize Cards; no promover por ese KO. | Alta |
| KO-006 | KO del atacante por recoil | Resolución | Oponente toma Prize Cards. | Alta |
| KO-007 | KO simultáneo de ambos Active | Resolución | Aplicar premios y victoria simultánea correctamente. | Crítica |
| KO-008 | KO múltiple | Resolución | Procesar todos sin perder premios. | Crítica |
| KO-009 | KO por Poison | Checkup | Procesar KO y premios. | Alta |
| KO-010 | KO por Burn | Checkup | Procesar KO y premios. | Alta |
| KO-011 | KO por Confusion self-damage | Ataque fallido | Procesar KO y premios. | Alta |
| KO-012 | KO con efecto que evita premios | Texto | Respetar texto. | Alta |
| KO-013 | KO Pokémon normal | Prize | Tomar 1 Prize. | Crítica |
| KO-014 | KO Pokémon de 2 premios | Prize | Tomar 2 salvo texto. | Crítica |
| KO-015 | KO Pokémon de 3 premios | Prize | Tomar 3 salvo texto. | Crítica |
| KO-016 | KO mueve pila de evolución | Zona | Toda la pila y adjuntos van a zona correcta. | Alta |
| KO-017 | KO deja al rival sin Pokémon | Victory check | Victoria inmediata. | Crítica |
| KO-018 | KO de Active con Bench disponible | Promoción | Dueño debe promover nuevo Active. | Crítica |


## 22. Prize Cards

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| PRIZE-001 | Tomar 1 Prize | KO normal | Carta pasa a mano del jugador que toma premio. | Crítica |
| PRIZE-002 | Tomar 2 Prize | KO de 2 premios | Tomar exactamente 2 si hay suficientes. | Crítica |
| PRIZE-003 | Tomar 3 Prize | KO de 3 premios | Tomar exactamente 3 si hay suficientes. | Crítica |
| PRIZE-004 | Tomar última Prize | Resolución | Victoria inmediata. | Crítica |
| PRIZE-005 | Tomar más premios que los restantes | KO con pocos premios | Tomar los restantes y ganar. | Crítica |
| PRIZE-006 | KO múltiple con premios suficientes | Resolución | Tomar total correcto. | Crítica |
| PRIZE-007 | Elegir Prize boca abajo | UI | Permitir elegir entre premios restantes sin revelar ilegales. | Media |
| PRIZE-008 | Mirar Prize por efecto | Efecto | Solo jugador indicado ve cartas. | Alta |
| PRIZE-009 | Revelar Prize por efecto | Efecto | Ambos ven cartas indicadas. | Alta |
| PRIZE-010 | Intercambiar Prize con mano | Efecto | Mover cartas sin revelar ilegalmente. | Alta |
| PRIZE-011 | Prize tomada dispara efecto | Trigger | Resolver en timing correcto. | Alta |
| PRIZE-012 | Premio adicional | Efecto | Tomar premio extra si texto lo indica. | Alta |
| PRIZE-013 | Premio reducido | Efecto | Tomar menos si texto lo indica. | Alta |
| PRIZE-014 | Prize count negativo | Estado | Nunca debe ocurrir. | Crítica |


## 23. Promoción

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| PROMO-001 | Active KO y 1 Pokémon en Bench | Promoción | Promover automáticamente o exigir elección única. | Crítica |
| PROMO-002 | Active KO y varios en Bench | Promoción | Dueño elige nuevo Active. | Crítica |
| PROMO-003 | Active KO y Bench vacía | Estado | Jugador pierde. | Crítica |
| PROMO-004 | KO simultáneo de ambos Active | Promoción | Ambos promueven si la partida no terminó. | Crítica |
| PROMO-005 | Promoción tras Prize | Timing | Respetar orden oficial/timing del motor. | Alta |
| PROMO-006 | Promover carta no Pokémon | Intento | Bloquear. | Crítica |
| PROMO-007 | Promover desde mano | Intento | Bloquear. | Crítica |
| PROMO-008 | Cambio por switch effect | Efecto | No tomar Prize. | Alta |
| PROMO-009 | Promoción tras retreat | Retirada | No tomar Prize. | Alta |
| PROMO-010 | No elección a tiempo | Timer | Aplicar default/inactividad según implementación. | Media |


## 24. Pokémon Checkup y condiciones especiales

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| CHECK-001 | Checkup sin condiciones | Entre turnos | Pasar al siguiente turno. | Alta |
| CHECK-002 | Poisoned | Checkup | Colocar 1 contador de daño salvo modificador. | Alta |
| CHECK-003 | Burned | Checkup | Colocar 2 contadores y lanzar moneda para curarse. | Alta |
| CHECK-004 | Asleep | Checkup | Lanzar moneda para despertar. | Alta |
| CHECK-005 | Paralyzed | Checkup | Curar en timing correcto tras el próximo turno del dueño. | Alta |
| CHECK-006 | Confused | Checkup | No se resuelve en Checkup. | Alta |
| CHECK-007 | Poisoned + Burned | Checkup | Aplicar ambos. | Alta |
| CHECK-008 | Poisoned + Asleep | Checkup | Aplicar Poison y moneda de Sleep. | Alta |
| CHECK-009 | Burned + Asleep | Checkup | Aplicar Burn y moneda de Sleep. | Alta |
| CHECK-010 | Poisoned + Burned + Confused | Estado | Poison y Burn coexisten con Confused. | Alta |
| CHECK-011 | Poisoned causa KO | Checkup | Procesar KO y Prize Cards. | Alta |
| CHECK-012 | Burned causa KO | Checkup | Procesar KO y Prize Cards en timing correcto. | Alta |
| CHECK-013 | Asleep despierta | Moneda cara | Remover Asleep. | Alta |
| CHECK-014 | Asleep sigue | Moneda cruz | Mantener Asleep. | Alta |
| CHECK-015 | Burn se cura | Moneda cara | Remover Burned. | Alta |
| CHECK-016 | Burn sigue | Moneda cruz | Mantener Burned. | Alta |
| CHECK-017 | Paralysis se cura demasiado pronto | Checkup | Debe reportarse bug. | Alta |
| CHECK-018 | KO simultáneo por Checkup | Entre turnos | Procesar todos y evaluar victoria simultánea. | Crítica |


## 25. Compatibilidad de condiciones especiales

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| STATUS-001 | Poisoned solo | Estado | Persiste hasta curado/removido. | Alta |
| STATUS-002 | Burned solo | Estado | Persiste hasta curado/removido. | Alta |
| STATUS-003 | Asleep solo | Estado | No puede atacar ni retirarse. | Alta |
| STATUS-004 | Confused solo | Estado | Puede retirarse; moneda al atacar. | Alta |
| STATUS-005 | Paralyzed solo | Estado | No puede atacar ni retirarse. | Alta |
| STATUS-006 | Poisoned + Burned | Estado | Coexisten. | Alta |
| STATUS-007 | Poisoned + Confused | Estado | Coexisten. | Alta |
| STATUS-008 | Burned + Confused | Estado | Coexisten. | Alta |
| STATUS-009 | Asleep reemplaza Confused | Nueva condición | Confused se remueve. | Alta |
| STATUS-010 | Confused reemplaza Asleep | Nueva condición | Asleep se remueve. | Alta |
| STATUS-011 | Paralyzed reemplaza Asleep/Confused | Nueva condición | Condición anterior se remueve. | Alta |
| STATUS-012 | Poisoned no reemplaza Burned | Nueva condición | Ambas quedan. | Alta |
| STATUS-013 | Condiciones se eliminan al ir a Banca | Switch/retreat | Remover condiciones. | Alta |
| STATUS-014 | Condiciones se eliminan al evolucionar | Evolución | Remover condiciones. | Alta |


## 26. Fin de turno

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| END-001 | Fin manual sin atacar | Click End Turn | Pasar a Pokémon Checkup. | Alta |
| END-002 | Fin con opcionales pendientes | Usuario termina | Permitir si no son obligatorios. | Media |
| END-003 | Fin con obligatorio pendiente | Intento | Bloquear hasta resolver. | Alta |
| END-004 | Efectos until end of turn | Fin de turno | Expirar. | Alta |
| END-005 | Fin por ataque | Ataque resuelto | Pasar a Checkup, no volver a MainPhase. | Alta |
| END-006 | Fin por carta | Texto termina turno | Terminar turno si texto lo dice. | Alta |
| END-007 | Fin por concesión | Concede | Terminar partida, no Checkup. | Crítica |


## 27. Victoria, derrota, empate y Sudden Death

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| WIN-001 | Tomar última Prize | Prize | Jugador gana inmediatamente. | Crítica |
| WIN-002 | Rival sin Pokémon en juego | KO/remoción | Jugador gana inmediatamente. | Crítica |
| WIN-003 | Rival no puede robar al inicio | Deck-out | Rival pierde. | Crítica |
| WIN-004 | Rival concede | Concede | Jugador gana. | Crítica |
| WIN-005 | Rival pierde por timeout | Timer | Jugador gana si implementado. | Alta |
| WIN-006 | Ambos toman última Prize simultáneamente | Simultáneo | Aplicar regla de empate/Sudden Death. | Crítica |
| WIN-007 | Ambos quedan sin Pokémon | Simultáneo | Aplicar regla de empate/Sudden Death. | Crítica |
| WIN-008 | Mazo vacío fuera del inicio | Estado | No pierde todavía. | Alta |
| WIN-009 | Sin cartas en mano | Estado | No pierde. | Alta |
| WIN-010 | Sin Bench pero Active vivo | Estado | No pierde. | Alta |
| WIN-011 | Partida continúa tras victoria | Estado | Bug crítico. | Crítica |
| WIN-012 | Sudden Death | Empate real | Configurar partida con 1 Prize según reglas aplicables. | Alta |


## 28. Robo, búsqueda, revelado y barajado

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| DRAW-001 | Robar N con suficientes cartas | Efecto | Mano aumenta N y deck disminuye N. | Alta |
| DRAW-002 | Robar N con menos de N | Efecto | Roba las disponibles; no pierde salvo inicio de turno. | Alta |
| DRAW-003 | Buscar en mazo | Efecto | Permitir solo cartas legales. | Alta |
| DRAW-004 | Buscar up to N | Efecto | Permitir menos que N si texto lo permite. | Alta |
| DRAW-005 | Buscar y revelar | Efecto | Mostrar cartas reveladas a ambos. | Alta |
| DRAW-006 | Mirar sin revelar | Efecto | Solo el jugador indicado ve cartas. | Alta |
| DRAW-007 | Barajar después de buscar | Efecto | Debe barajar si texto lo ordena. | Alta |
| DRAW-008 | No barajar si no corresponde | Efecto | Mantener orden si texto no ordena barajar. | Alta |
| DRAW-009 | Reordenar top N | Efecto | Preservar orden elegido. | Alta |
| DRAW-010 | Poner carta arriba del mazo | Efecto | Ubicación exacta. | Alta |
| DRAW-011 | Poner carta abajo del mazo | Efecto | Ubicación exacta. | Alta |
| DRAW-012 | Descartar aleatorio | Efecto | Selección aleatoria autoritativa. | Alta |
| DRAW-013 | Descartar elegido | Efecto | Jugador indicado elige. | Alta |
| DRAW-014 | Revelar mano | Efecto | Mostrar temporalmente y volver a ocultar. | Alta |


## 29. Discard Pile y Lost Zone

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| ZONE-001 | Carta jugada va a discard | Item/Supporter | Mover al discard correcto. | Alta |
| ZONE-002 | Energía descartada por coste | Coste | Mover al discard del dueño. | Alta |
| ZONE-003 | Pokémon KO va a discard | KO | Pila y adjuntos van al discard salvo texto. | Alta |
| ZONE-004 | Carta del rival descartada | Efecto | Va al discard de su dueño. | Alta |
| ZONE-005 | Ver discard | UI | Zona pública accesible. | Media |
| ZONE-006 | Recuperar del discard | Efecto | Mover carta legal. | Alta |
| ZONE-007 | Recuperar carta no elegible | Intento | Bloquear. | Alta |
| ZONE-008 | Carta a Lost Zone | Efecto | Mover a Lost Zone. | Alta |
| ZONE-009 | Recuperar de Lost Zone | Intento | Bloquear salvo texto. | Alta |
| ZONE-010 | Coste pagado y efecto falla | Resolución | Coste permanece pagado si corresponde. | Alta |
| ZONE-011 | Duplicación al mover de zona | Estado | Nunca debe ocurrir. | Crítica |


## 30. Efectos simultáneos y timing

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| SIM-001 | Dos KOs simultáneos del rival | Ataque | Tomar premios por ambos. | Crítica |
| SIM-002 | KO de ambos jugadores | Ataque/Checkup | Premios y victoria simultánea correctos. | Crítica |
| SIM-003 | Dos triggers obligatorios del mismo jugador | Trigger | Resolver en orden permitido. | Alta |
| SIM-004 | Triggers de ambos jugadores | Trigger | Resolver según reglas de simultaneidad. | Alta |
| SIM-005 | Efectos opcionales simultáneos | Trigger | Cada jugador decide en orden correcto. | Alta |
| SIM-006 | Objetivo desaparece antes de resolver | Trigger | Efecto falla o resuelve parcialmente según reglas. | Alta |
| SIM-007 | KO dispara Ability y Prize effect | KO | Orden correcto. | Alta |
| SIM-008 | Stadium y Tool modifican mismo valor | Cálculo | Acumular correctamente. | Alta |
| SIM-009 | Daño y curación en mismo ataque | Texto | Aplicar orden escrito. | Alta |
| SIM-010 | Shuffle y search en mismo efecto | Texto | Aplicar orden escrito. | Alta |


## 31. Patrones de texto de cartas

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| TEXT-001 | You may | Resolución | Permitir aceptar o rechazar. | Alta |
| TEXT-002 | If you do | Resolución | Parte posterior solo ocurre si se cumplió la condición. | Alta |
| TEXT-003 | Then | Resolución | Resolver en secuencia y auditar dependencia. | Alta |
| TEXT-004 | Up to N | Selección | Permitir cantidad menor al máximo. | Alta |
| TEXT-005 | Exactly N | Selección | Exigir N si es obligatorio y posible. | Alta |
| TEXT-006 | Any number | Selección | Permitir rango completo, incluyendo 0 si aplica. | Alta |
| TEXT-007 | Choose 1 | Selección | Exigir una opción legal. | Alta |
| TEXT-008 | Your opponent chooses | Selección | Rival decide. | Alta |
| TEXT-009 | Random | Selección | No debe elegir manualmente el jugador. | Alta |
| TEXT-010 | Reveal | Información | Mostrar a ambos. | Alta |
| TEXT-011 | Look at | Información | Solo el jugador indicado ve. | Alta |
| TEXT-012 | Search your deck | Zona | Abrir búsqueda legal. | Alta |
| TEXT-013 | Shuffle your deck | Zona | Barajar. | Alta |
| TEXT-014 | Put into your hand | Zona | Mover a mano. | Alta |
| TEXT-015 | Put onto your Bench | Zona | Mover a Bench si hay espacio. | Alta |
| TEXT-016 | Attach to 1 Pokémon | Zona | Adjuntar al objetivo legal. | Alta |
| TEXT-017 | Discard | Zona | Mover a discard. | Alta |
| TEXT-018 | Lost Zone | Zona | Mover a Lost Zone. | Alta |
| TEXT-019 | Prevent all damage | Prevención | Prevenir daño, no necesariamente efectos. | Alta |
| TEXT-020 | Prevent all effects | Prevención | Prevenir efectos según alcance. | Alta |
| TEXT-021 | Can't attack | Restricción | Bloquear ataque. | Alta |
| TEXT-022 | Can't retreat | Restricción | Bloquear retirada manual. | Alta |
| TEXT-023 | Until end of turn | Duración | Expirar al fin del turno actual. | Alta |
| TEXT-024 | During your next turn | Duración | Expirar al final del próximo turno propio. | Alta |
| TEXT-025 | Once during your turn | Uso | Trackear uso por turno. | Alta |


## 32. UI funcional mínima

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| UI-001 | Acción legal | UI | Debe estar disponible. | Media |
| UI-002 | Acción ilegal | UI | Debe estar deshabilitada o mostrar error. | Media |
| UI-003 | Acción ilegal por API/input externo | Motor | Debe bloquear. | Crítica |
| UI-004 | Selección de objetivos | UI | Mostrar solo objetivos legales o bloquear ilegales. | Media |
| UI-005 | Confirmación de coste | UI | Mostrar coste antes de pagar si hay decisión. | Media |
| UI-006 | Cancelar selección | UI | Restaurar estado. | Alta |
| UI-007 | Tamaño de mano | UI | Mostrar cantidad correcta; contenido oculto. | Media |
| UI-008 | Mostrar daño | UI | Coincidir con estado interno. | Alta |
| UI-009 | Mostrar condiciones | UI | Coincidir con estado interno. | Alta |
| UI-010 | Mostrar Energías/Tools | UI | Coincidir con estado interno. | Alta |
| UI-011 | Doble click sobre carta | UI | No duplicar acción. | Crítica |
| UI-012 | Reconexión visual | UI | Reconstruir estado correcto. | Alta |


## 33. Red, desconexión, timeout e inactividad

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| NET-001 | Desconexión antes de partida | Matchmaking | Cancelar sin pérdida de estado. | Media |
| NET-002 | Desconexión durante setup | Partida | Reconectar o resolver inactividad sin corromper. | Alta |
| NET-003 | Desconexión durante turno propio | Partida | Timer/reconnect consistente. | Alta |
| NET-004 | Reconexión después de acciones | Reconnect | Mostrar estado autoritativo actualizado. | Alta |
| NET-005 | Acción enviada dos veces | Latencia | Procesar una sola vez. | Crítica |
| NET-006 | Clientes con estado contradictorio | Red | Estado autoritativo prevalece. | Crítica |
| NET-007 | Timeout de decisión obligatoria | Timer | Aplicar default/inactividad según implementación. | Alta |
| NET-008 | Timeout de partida total | Timer | Terminar partida según producto. | Alta |
| NET-009 | Concesión por cierre de app | Cierre | Definir concede/desconexión según implementación. | Media |
| NET-010 | Reconnect después de partida terminada | Post | Mostrar resultado final, no reabrir partida activa. | Alta |


## 34. IA o bot interno

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| AI-001 | IA elige Activo inicial | Setup | Debe elegir un Básico legal. | Alta |
| AI-002 | IA elige Bench inicial | Setup | No supera límite. | Alta |
| AI-003 | IA hace mulligan | Sin Básico | Debe hacer mulligan. | Alta |
| AI-004 | IA toma Prize Cards | KO | Toma cantidad correcta. | Alta |
| AI-005 | IA promueve Active | KO | Elige desde Bench legal. | Alta |
| AI-006 | IA intenta acción ilegal | Turno | Motor debe bloquear. | Alta |
| AI-007 | IA respeta Supporter limit | Turno | Máximo 1 salvo efecto. | Alta |
| AI-008 | IA respeta attach manual | Turno | Máximo 1 salvo efecto. | Alta |
| AI-009 | IA no ve información oculta | Decisión | No debe usar mano/deck/Prize rival salvo efecto. | Alta |
| AI-010 | IA sin acción útil | Turno | Debe poder terminar turno. | Alta |


## 35. Post-partida

| ID | Escenario | Acción / Estado | Resultado esperado | Severidad |
|---|---|---|---|---|
| POST-001 | Victoria por Prize | Game end | Mostrar victoria y causa. | Media |
| POST-002 | Victoria por sin Pokémon | Game end | Mostrar victoria y causa. | Media |
| POST-003 | Victoria por deck-out | Game end | Mostrar victoria y causa. | Media |
| POST-004 | Victoria por concede | Game end | Mostrar victoria y causa. | Media |
| POST-005 | Derrota | Game end | Mostrar derrota y causa. | Media |
| POST-006 | Ranked win/loss | Post | Actualizar ranking si implementado. | Media |
| POST-007 | Casual win/loss | Post | No afectar ranked. | Media |
| POST-008 | Misiones diarias | Post | Actualizar si corresponde. | Media |
| POST-009 | Battle Pass | Post | Actualizar si corresponde. | Media |
| POST-010 | Recompensa duplicada por refresh | Post | No duplicar recompensas. | Alta |
| POST-011 | Volver al menú | Post | Limpiar estado de partida. | Media |
| POST-012 | Rematch/nueva partida | Post | Crear estado nuevo sin heredar flags. | Alta |


---

## 36. Smoke test obligatorio

Antes de ejecutar la matriz completa, el agente debe probar estos casos mínimos:

| ID | Caso | Resultado esperado |
|---|---|---|
| SMOKE-001 | Partida normal sin mulligan hasta primer ataque legal. | El flujo completo no se cuelga. |
| SMOKE-002 | Primer jugador intenta atacar en su primer turno. | Bloqueado. |
| SMOKE-003 | Primer jugador intenta jugar Supporter en su primer turno. | Bloqueado. |
| SMOKE-004 | Segundo jugador ataca en su primer turno con Energía suficiente. | Permitido. |
| SMOKE-005 | Adjuntar segunda Energía manual. | Bloqueado. |
| SMOKE-006 | Jugar segundo Supporter. | Bloqueado. |
| SMOKE-007 | Retirarse dos veces. | Bloqueado. |
| SMOKE-008 | Evolucionar Pokémon jugado este turno. | Bloqueado. |
| SMOKE-009 | KO de Pokémon normal. | Rival toma 1 Prize. |
| SMOKE-010 | KO de Pokémon de 2 premios. | Rival toma 2 Prize. |
| SMOKE-011 | Tomar última Prize. | Victoria inmediata. |
| SMOKE-012 | Rival queda sin Pokémon en juego. | Victoria inmediata. |
| SMOKE-013 | Deck-out al inicio del turno. | Derrota del jugador que debía robar. |
| SMOKE-014 | Poison causa KO en Checkup. | KO y premios correctos. |
| SMOKE-015 | Burned en Checkup. | 2 contadores y moneda para curarse. |
| SMOKE-016 | Confused falla ataque. | Ataque falla y recibe 3 contadores. |
| SMOKE-017 | Daño a Banca. | No aplica Weakness/Resistance salvo texto. |
| SMOKE-018 | Contadores de daño. | No aplica Weakness/Resistance. |
| SMOKE-019 | Concesión. | Victoria del rival. |
| SMOKE-020 | Doble click sobre carta jugable. | No duplica acción. |

---

## 37. Señales de implementación incompleta

El agente debe sospechar implementación incompleta si detecta cualquiera de estos patrones:

- Las cartas se tratan solo por tipo general y no por texto individual.
- Las Prize Cards se calculan por clase hardcodeada y no por regla impresa.
- No existe distinción entre daño y contadores de daño.
- Se aplica Weakness/Resistance a Pokémon en Banca.
- Confusion se trata como Sleep o Paralysis.
- Poison/Burn no se resuelven en Pokémon Checkup.
- Burn no lanza moneda para curarse.
- Paralysis se cura en el Checkup incorrecto.
- El primer jugador puede atacar.
- El primer jugador puede jugar Supporter.
- El juego permite evolucionar en primer turno sin efecto.
- El motor depende de ocultar botones pero acepta acciones ilegales por estado/API.
- No hay sistema de efectos temporales con expiración.
- No hay sistema de efectos simultáneos.
- No hay separación real entre zonas.
- Las cartas pueden duplicarse visual o lógicamente.
- La partida puede quedar sin Active y sin terminar.
- No se manejan KOs simultáneos.
- No se maneja empate/Sudden Death.
- No se maneja deck-out correctamente.
- Se revela información oculta.
- Las búsquedas no barajan cuando corresponde.
- Los efectos opcionales no pueden rechazarse.
- Los efectos “up to” obligan a elegir el máximo.
- No hay validación robusta de mazo.
- Las variantes de cartas rompen identificación.
- Reconexión o refresh rompen el estado de partida.

---

## 38. Checklist final de aceptación

La implementación puede considerarse funcionalmente aceptable solo si:

- Pasa todos los casos SMOKE.
- No tiene bugs críticos conocidos.
- No tiene bugs altos en setup, turno, ataque, KO, Prize Cards o victoria.
- Mantiene invariantes de zonas y privacidad.
- Bloquea acciones ilegales a nivel de motor.
- Resuelve correctamente Condiciones Especiales.
- Distingue daño, contadores de daño, efectos y costes.
- Respeta texto de carta por encima de reglas generales.
- Puede explicar por qué cada acción está permitida o bloqueada.
- Puede finalizar partidas sin estados colgados.
- Puede iniciar una nueva partida sin heredar flags de la anterior.

---

## 39. Plantilla de bug

```md
## Bug [ID]

- Severidad:
- Categoría:
- Estado inicial:
- Pasos para reproducir:
- Resultado esperado:
- Resultado observado:
- Diferencia:
- Evidencia:
- Hipótesis de causa:
- Recomendación:
```

---

## 40. Fuentes normativas recomendadas

El agente debe contrastar contra:

1. Reglamento oficial del Juego de Cartas Coleccionables Pokémon.
2. Página oficial de Pokémon TCG Live / JCC Pokémon Live.
3. Base de datos oficial de cartas de Pokémon para texto específico de cartas.
4. FAQs oficiales de Pokémon Support para comportamiento del cliente digital.
5. Reglas de formato vigentes para Standard, Expanded u otros formatos implementados.

Notas:

- Pokémon TCG Live usa las reglas del Pokémon TCG físico.
- El texto exacto de cada carta puede modificar las reglas generales.
- Ranked, Battle Pass, recompensas, reconexión y temporizadores pueden cambiar con actualizaciones. Si no hay especificación oficial o interna, marcar esos puntos como “dependiente de producto”, no como bug automático.
