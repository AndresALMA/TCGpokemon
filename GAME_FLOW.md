# GAME_FLOW.md

# Especificación de flujo completo de una partida en Pokémon TCG Live

Esta especificación sirve para comprobar si una versión propia del juego reproduce correctamente el flujo de una partida normal de **Pokémon TCG Live**.

El agente debe comparar lógica, estados, restricciones y resultados. No debe priorizar animaciones o estética salvo que afecten directamente la jugabilidad.

---

## 1. Alcance

La comparación debe cubrir una partida 1v1 estándar del Pokémon TCG:

- Dos jugadores.
- Cada jugador usa un mazo legal.
- Cada jugador tiene su propio Deck, Hand, Active Spot, Bench, Prize Cards, Discard Pile y posibles zonas especiales como Lost Zone si alguna carta lo requiere.
- La partida termina por condición de victoria, derrota, concesión o timeout si la versión implementa temporizador.
- El texto de las cartas siempre tiene prioridad sobre las reglas generales si contradice o modifica una regla.

---

## 2. Validación previa del mazo

Antes de permitir entrar a una partida, el juego debe validar:

- El mazo tiene exactamente 60 cartas.
- El mazo contiene al menos 1 Pokémon Básico.
- No hay más de 4 copias de una carta con el mismo nombre, excepto Energías Básicas.
- Las cartas son legales para el formato elegido.
- Si el mazo no es legal, no debe permitir iniciar la partida con ese mazo.

---

## 3. Inicio de partida

Flujo esperado:

1. El jugador selecciona modo de juego, por ejemplo Casual o Ranked.
2. El jugador selecciona un mazo válido.
3. El juego busca rival.
4. Al encontrar rival, se inicia la partida.
5. Ambos mazos se barajan de forma aleatoria e independiente.
6. Se realiza una moneda inicial.
7. El ganador de la moneda decide quién juega primero.
8. Luego comienza el setup de ambos jugadores.

El ganador de la moneda debe poder elegir ir primero o segundo.

---

## 4. Setup inicial

Cada jugador hace lo siguiente:

1. Roba 7 cartas.
2. Comprueba si tiene al menos 1 Pokémon Básico.
3. Si no tiene Pokémon Básico:
   - Debe hacer mulligan.
   - Muestra/revela la mano inválida.
   - Baraja esa mano de vuelta en el mazo.
   - Roba nuevamente 7 cartas.
   - Repite hasta tener al menos 1 Pokémon Básico.
4. El jugador elige 1 Pokémon Básico como Pokémon Activo.
5. Opcionalmente, puede poner hasta 5 Pokémon Básicos adicionales en la Banca.
6. Se colocan 6 Prize Cards boca abajo desde la parte superior del mazo.
7. Ambos jugadores revelan sus Pokémon Activos y Pokémon en Banca.
8. El oponente puede robar cartas extra por los mulligans del rival según corresponda.

Si un jugador tiene Pokémon Básico, no debería poder hacer mulligan voluntario. El mulligan solo ocurre por no tener Pokémon Básico en la mano inicial.

---

## 5. Estado inicial del campo

Al empezar el primer turno:

- Cada jugador tiene exactamente 1 Pokémon Activo.
- Cada jugador puede tener de 0 a 5 Pokémon en Banca.
- Cada jugador tiene 6 Prize Cards.
- Cada jugador tiene un mazo reducido por la mano inicial, los mulligans resueltos y las Prize Cards.
- Las manos son privadas.
- Los mazos son privados y con orden desconocido, salvo por efectos de cartas.
- Las Prize Cards son privadas, salvo por efectos de cartas.

---

## 6. Estructura general de un turno

Cada turno tiene esta estructura:

1. Inicio del turno.
2. Robo obligatorio de 1 carta.
3. Fase principal: el jugador puede realizar acciones legales en cualquier orden.
4. Ataque o fin manual del turno.
5. Resolución de KOs, Prize Cards y reemplazos de Pokémon Activo si corresponde.
6. Pokémon Checkup entre turnos.
7. Cambio de turno al rival.

La estructura oficial del turno incluye robar carta, realizar acciones en cualquier orden y atacar para terminar el turno.

---

## 7. Inicio del turno

Al inicio del turno:

- El jugador activo debe robar 1 carta.
- Si debe robar al inicio del turno y no tiene cartas en el mazo, pierde la partida.
- Se reinician flags del turno:
  - `energyAttachedThisTurn = false`
  - `supporterPlayedThisTurn = false`
  - `stadiumPlayedThisTurn = false`
  - `retreatedThisTurn = false`
  - flags similares para habilidades o efectos “once during your turn”.

Importante: perder por mazo vacío ocurre cuando no se puede robar al inicio del turno, no simplemente por tener 0 cartas en el mazo en otro momento.

---

## 8. Restricciones especiales del primer turno

Reglas esperadas:

- El jugador que va primero roba carta normalmente.
- El jugador que va primero no puede atacar en su primer turno.
- El jugador que va primero no puede jugar Supporter en su primer turno.
- Ningún jugador puede evolucionar Pokémon en su primer turno, salvo que una carta indique explícitamente lo contrario.
- El jugador que va segundo sí puede atacar en su primer turno, si cumple los requisitos del ataque.
- El jugador que va segundo sí puede jugar Supporter en su primer turno.

La restricción clave es que el primer jugador no puede atacar ni jugar Supporter en su primer turno, y que ningún jugador puede evolucionar en su primer turno.

---

## 9. Acciones legales durante la fase principal

Durante su turno, antes de atacar, el jugador puede hacer estas acciones en cualquier orden, siempre que sean legales.

### 9.1 Poner Pokémon Básicos en Banca

- Puede poner Pokémon Básicos de la mano a la Banca.
- Puede hacerlo varias veces por turno.
- No puede superar 5 Pokémon en Banca.
- No puede poner Pokémon Evolución directamente en Banca salvo que una carta lo permita.

### 9.2 Evolucionar Pokémon

- Puede evolucionar Pokémon Activos o en Banca.
- Puede evolucionar tantos Pokémon como quiera por turno.
- No puede evolucionar un Pokémon que entró en juego este mismo turno.
- No puede evolucionar un Pokémon en el primer turno de la partida de ese jugador, salvo efecto explícito.
- Normalmente no puede evolucionar dos veces al mismo Pokémon en el mismo turno.
- Al evolucionar:
  - Se mantiene el daño.
  - Se eliminan Condiciones Especiales.
  - Se eliminan ciertos efectos previos sobre ese Pokémon.
  - La nueva carta reemplaza ataques, HP y habilidades de la anterior, salvo que el texto indique otra cosa.

### 9.3 Adjuntar Energía

- Puede adjuntar 1 carta de Energía desde la mano a 1 de sus Pokémon en juego por turno.
- Puede adjuntarla al Activo o a la Banca.
- Solo puede hacer la adjunción manual una vez por turno.
- Efectos de cartas pueden permitir adjuntar Energías adicionales.

### 9.4 Jugar cartas Trainer

Debe distinguir subtipos:

- Item: normalmente puede jugar cualquier cantidad por turno.
- Pokémon Tool: se adjunta a un Pokémon y normalmente cada Pokémon puede tener solo 1 Tool.
- Supporter: máximo 1 por turno. El primer jugador no puede jugar Supporter en su primer turno.
- Stadium: máximo 1 por turno. Si se juega un Stadium nuevo, reemplaza el Stadium anterior. No debe poder jugarse un Stadium con el mismo nombre que el Stadium actualmente en juego, salvo que una regla o carta lo permita.
- ACE SPEC u otros subtipos especiales: aplicar restricciones propias del formato y de la carta.

### 9.5 Usar habilidades

- Puede usar Abilities según el texto de cada carta.
- Algunas son pasivas.
- Algunas son activables una vez por turno.
- Algunas tienen coste.
- Algunas requieren que el Pokémon esté Activo.
- Algunas pueden usarse desde la Banca.
- Si la carta dice que la habilidad no puede usarse bajo cierta condición, debe bloquearse.

### 9.6 Retirar el Pokémon Activo

- Puede retirar el Pokémon Activo una vez por turno.
- Debe pagar el coste de retirada descartando Energías suficientes del Pokémon Activo.
- El Pokémon Activo se intercambia con un Pokémon de la Banca.
- Si no hay Pokémon en Banca, no puede retirarse.
- Un Pokémon Dormido o Paralizado no puede retirarse.
- Un Pokémon Confundido sí puede retirarse si paga el coste.
- Al moverse a la Banca, se eliminan Condiciones Especiales y ciertos efectos sobre el Pokémon Activo.

---

## 10. Ataque

El ataque normalmente finaliza el turno. Antes de permitir atacar, validar:

- Existe un Pokémon Activo propio.
- El Pokémon Activo tiene un ataque disponible.
- Tiene las Energías necesarias para pagar el coste del ataque.
- No está Dormido.
- No está Paralizado.
- Si está Confundido, debe resolverse la moneda de Confusión.
- El jugador que va primero no puede atacar en su primer turno.
- Si algún efecto impide atacar, debe bloquearse.
- Si el ataque requiere elegir objetivos, descartar cartas, lanzar monedas u otros costes, deben resolverse correctamente.

Una vez declarado y resuelto el ataque, el jugador no puede volver a la fase principal. El turno termina después de la resolución del ataque.

---

## 11. Resolución detallada del ataque

Orden lógico esperado:

1. El jugador elige el ataque.
2. Se comprueba que el coste de Energía esté cubierto.
3. Se comprueban efectos que impiden o modifican el ataque.
4. Si el atacante está Confundido:
   - Se lanza moneda.
   - Si sale cara, el ataque continúa.
   - Si sale cruz, el ataque falla y el Pokémon Confundido recibe 3 contadores de daño.
5. Se eligen objetivos si el ataque lo requiere.
6. Se pagan costes adicionales del ataque si los hay.
7. Se resuelven lanzamientos de moneda u otras decisiones del ataque.
8. Se calcula el daño.
9. Se aplican efectos antes del daño, si existen.
10. Se colocan contadores de daño.
11. Se aplican efectos posteriores al daño.
12. Se comprueba si hay Pokémon Knocked Out.
13. Se toman Prize Cards correspondientes.
14. Se reemplaza el Pokémon Activo si fue Knocked Out.
15. Se comprueban condiciones de victoria.
16. Si no terminó la partida, se pasa a Pokémon Checkup.

---

## 12. Cálculo de daño

El cálculo debe respetar este orden general:

1. Daño base impreso del ataque.
2. Modificadores sobre el Pokémon atacante.
3. Debilidad del Pokémon Defensor, si corresponde.
4. Resistencia del Pokémon Defensor, si corresponde.
5. Modificadores sobre el Pokémon Defensor.
6. Colocación final de contadores de daño.

Reglas importantes:

- La Debilidad y Resistencia normalmente solo se aplican al Pokémon Activo defensor.
- No se aplican Debilidad ni Resistencia al daño hecho a Pokémon en Banca, salvo que una carta lo diga.
- “Poner contadores de daño” no es lo mismo que “hacer daño”; los contadores colocados por efecto no pasan por Debilidad, Resistencia ni modificadores de daño, salvo texto explícito.
- Si el daño final es 0 o menor, no se colocan contadores por ese daño.

---

## 13. Knock Out y Prize Cards

Un Pokémon queda Knocked Out si tiene daño igual o superior a su HP.

Cuando un Pokémon queda Knocked Out:

1. Ese Pokémon y todas sus cartas adjuntas van al Discard Pile de su dueño, salvo efectos especiales.
2. El rival toma Prize Cards.
3. La cantidad de Prize Cards depende de la regla del Pokémon Knocked Out:
   - Pokémon normal: 1 Prize.
   - Pokémon ex / V / GX: normalmente 2 Prizes.
   - Pokémon VMAX o TAG TEAM: normalmente 3 Prizes.
   - Otras cartas especiales: según texto de la carta.
4. Si el Pokémon Activo queda Knocked Out, su dueño debe promover un Pokémon de la Banca al Active Spot.
5. Si no tiene Pokémon en Banca ni otro Pokémon en juego, pierde la partida.

El objetivo principal del juego es tomar Prize Cards al dejar Pokémon rivales Knocked Out, y tomar la última Prize Card gana la partida.

---

## 14. Pokémon Checkup

Pokémon Checkup ocurre entre turnos, después de que termina un turno y antes de que empiece el siguiente.

Debe resolver Condiciones Especiales y efectos “between turns” / “during Pokémon Checkup”.

Orden base de Condiciones Especiales:

1. Poisoned.
2. Burned.
3. Asleep.
4. Paralyzed.

Confused no se resuelve en Pokémon Checkup; se resuelve cuando el Pokémon Confundido intenta atacar.

### 14.1 Poisoned

- Durante Pokémon Checkup, un Pokémon Envenenado recibe 1 contador de daño.
- Efectos de cartas pueden aumentar o modificar esta cantidad.
- Poisoned puede coexistir con Burned y con una de estas: Asleep, Confused o Paralyzed.

### 14.2 Burned

- Durante Pokémon Checkup, un Pokémon Quemado recibe 2 contadores de daño.
- Luego su dueño lanza una moneda.
- Si sale cara, deja de estar Quemado.
- Si sale cruz, sigue Quemado.
- Burned puede coexistir con Poisoned y con una condición de rotación.

### 14.3 Asleep

- Un Pokémon Dormido no puede atacar ni retirarse.
- Durante Pokémon Checkup, su dueño lanza una moneda.
- Si sale cara, se despierta.
- Si sale cruz, sigue Dormido.

### 14.4 Paralyzed

- Un Pokémon Paralizado no puede atacar ni retirarse.
- La Parálisis se cura automáticamente durante Pokémon Checkup después de que termina el próximo turno de su dueño.
- No debe curarse inmediatamente en el Checkup justo posterior al ataque que aplicó Parálisis si todavía no pasó el turno del dueño afectado.

### 14.5 Confused

- Un Pokémon Confundido puede retirarse normalmente.
- Cuando intenta atacar, su dueño lanza una moneda.
- Si sale cara, el ataque continúa.
- Si sale cruz, el ataque falla y el Pokémon Confundido recibe 3 contadores de daño.

---

## 15. Condiciones de victoria

Un jugador gana si ocurre cualquiera de estas condiciones:

1. Toma su última Prize Card.
2. El rival no tiene ningún Pokémon en juego.
3. El rival debe robar al inicio de su turno y no tiene cartas en el mazo.
4. El rival concede.
5. El rival pierde por timeout o inactividad si el sistema implementa esa regla.

Si ambos jugadores cumplen una condición de victoria al mismo tiempo, se debe aplicar la regla de empate/Sudden Death según corresponda: se juega una nueva partida con 1 Prize Card por jugador, manteniendo el resto del setup normal, hasta que haya un ganador claro.

---

## 16. Flujo post-partida

Al terminar la partida, el juego debe:

- Mostrar victoria o derrota.
- Mostrar causa del final si corresponde: Prize Cards, sin Pokémon, deck out, concesión, timeout.
- Actualizar progreso de misiones diarias si aplica.
- Actualizar Battle Pass si aplica.
- En Ranked, actualizar puntos/rango/ladder según el sistema vigente.
- En Casual, no debería afectar el rango competitivo.
- Permitir volver al menú, editar mazo o buscar otra partida.

---

## 17. Invariantes que deben cumplirse siempre

El agente debe verificar estos invariantes durante toda la partida:

- Cada jugador tiene máximo 1 Pokémon Activo.
- Cada jugador tiene máximo 5 Pokémon en Banca.
- Cada jugador empieza con 6 Prize Cards.
- La mano del rival no es visible salvo efectos.
- Las Prize Cards no son visibles salvo efectos.
- El orden del mazo no es visible salvo efectos.
- El jugador no puede jugar cartas o activar efectos sin objetivos legales, salvo que la carta permita hacer “as much as you can”.
- El jugador no puede adjuntar Energía manual más de una vez por turno, salvo efectos.
- El jugador no puede jugar más de 1 Supporter por turno.
- El jugador no puede jugar más de 1 Stadium por turno.
- El jugador no puede retirarse más de una vez por turno.
- Atacar termina el turno.
- Los efectos de cartas deben resolverse en el orden indicado por el texto.
- Si una carta dice “may”, la acción es opcional.
- Si una carta dice “up to X”, debe permitir elegir entre 1 y X, salvo que otro texto permita 0.
- Si una carta dice “any amount” o “any number”, debe permitir elegir 0.
- Si un efecto obliga a robar más cartas de las disponibles, se roban las disponibles y el juego continúa, salvo que sea el robo obligatorio al inicio del turno.

---

## 18. Casos de prueba mínimos

Probá como mínimo:

1. Inicio normal sin mulligan.
2. Inicio con 1 mulligan.
3. Inicio con múltiples mulligans.
4. Jugador que va primero intenta atacar: debe bloquearse.
5. Jugador que va primero intenta jugar Supporter en primer turno: debe bloquearse.
6. Jugador que va segundo ataca en su primer turno: debe permitirse si cumple Energías y condiciones.
7. Adjuntar segunda Energía manual en el mismo turno: debe bloquearse.
8. Jugar segundo Supporter en el mismo turno: debe bloquearse.
9. Retirarse dos veces en el mismo turno: debe bloquearse.
10. Evolucionar un Pokémon puesto en juego ese mismo turno: debe bloquearse.
11. KO de Pokémon normal: rival toma 1 Prize.
12. KO de Pokémon ex/V: rival toma 2 Prizes.
13. KO que deja al rival sin Pokémon en juego: victoria inmediata.
14. Jugador toma la última Prize Card: victoria inmediata.
15. Jugador no puede robar al inicio de su turno: derrota.
16. Pokémon Dormido intenta atacar: debe bloquearse.
17. Pokémon Paralizado intenta retirarse: debe bloquearse.
18. Pokémon Confundido intenta atacar: debe lanzar moneda y resolver correctamente.
19. Pokémon Envenenado recibe daño en Pokémon Checkup.
20. Pokémon Quemado recibe daño y luego lanza moneda para curarse.
21. Daño a Banca no aplica Debilidad/Resistencia.
22. Contadores de daño por efecto no aplican Debilidad/Resistencia.
23. Una carta con “may” debe permitir cancelar/no usar el efecto.
24. Una carta con “up to” debe permitir elegir una cantidad legal.
25. Concesión termina la partida y da victoria al rival.

---

## 19. Resultado esperado del análisis

Devolveme un informe con:

- Qué partes coinciden con Pokémon TCG Live.
- Qué partes no coinciden.
- Bugs encontrados.
- Reglas faltantes.
- Casos ambiguos.
- Prioridad de corrección:
  - Crítica: rompe reglas centrales o condiciones de victoria.
  - Alta: permite acciones ilegales o bloquea acciones legales.
  - Media: error en timing, UI o feedback.
  - Baja: diferencia visual o cosmética sin impacto jugable.
