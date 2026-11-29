# Prompt para Figma Make / First Draft — Rediseño de Tablero (estilo Pokémon TCG Live)

> Pegar el bloque de abajo (entre las líneas `---`) directo en el generador de Figma Make.
> Las notas fuera del bloque son para vos, no para Figma.

---

Diseñá la pantalla de juego de un TCG digital de cartas Pokémon, inspirada directamente en el layout de **Pokémon TCG Live**. Es una vista de mesa enfrentada (dos jugadores), en formato horizontal/desktop, con estética 3D de cartas sobre una mesa ovalada.

## Layout general

Una mesa ovalada vista en perspectiva, dividida en dos mitades simétricas (rival arriba, jugador abajo), espejadas verticalmente. Cada mitad contiene:

- **Banca (5 slots)**: una fila horizontal de hasta 5 espacios para Pokémon. Los slots vacíos se ven como un contorno punteado translúcido; los ocupados muestran la carta en miniatura con su barra de HP.
- **Pokémon Activo**: una zona central, más grande que el resto de las cartas, donde se enfrentan el Pokémon activo del jugador y el del rival, uno frente al otro en el centro de la mesa.
- **Pila de premios**: a la izquierda de cada mitad, mostrada como un abanico de cartas boca abajo apiladas (efecto "fan"), con un contador numérico indicando cuántas quedan.
- **Mazo**: a la derecha de cada mitad, una pila de cartas boca abajo con efecto de profundidad (varias cartas superpuestas) y un contador numérico de cartas restantes.
- **Zona de Estadio**: un chip/insignia centrado entre ambas mitades de la mesa, mostrando el nombre del estadio activo (o un estado vacío "Sin estadio" cuando no hay ninguno).
- **Mano del jugador**: una fila inferior fija con las cartas en mano, mostradas en abanico superpuesto, que se pueden arrastrar hacia la mesa.
- **Botón "Pasar turno"**: un botón vertical tipo píldora, anclado al borde derecho de la pantalla.

## Estilo visual de las cartas

- Cartas con apariencia 3D/holográfica: bordes redondeados, sombra elevada, gradiente de fondo según el tipo de Pokémon (fuego = rojo/naranja, agua = azul, planta = verde, eléctrico = amarillo, psíquico = violeta, incoloro = gris claro, etc.).
- Cada carta muestra: nombre, chip de HP en la esquina superior, ilustración central, y una franja inferior con sus movimientos/ataques.
- Pips de energía adjunta: pequeños círculos de color (uno por energía adjunta) ubicados en la esquina inferior de la carta, coloreados según el tipo de energía (fuego = rojo, agua = azul, incolora = gris, etc.).

## Interacción 1 — Vista previa al pasar el mouse

Cuando el usuario posiciona el cursor sobre cualquier carta de la mesa (propia o rival, en banca o activa) durante aproximadamente 2 segundos, aparece un panel flotante con la carta ampliada (aprox. 230x320px), mostrando todo su detalle: arte completo, texto de ataques, costo de energía y HP. El panel se posiciona cerca del cursor sin tapar la carta original. Diseñá este estado como una pantalla/variante separada llamada "Vista previa de carta".

## Interacción 2 — Click en el Pokémon activo para atacar (reemplaza cualquier panel de botones de ataque plano)

Cuando el jugador hace click sobre su propio Pokémon activo durante su turno, la carta se anima agrandándose hacia el centro/frente de la pantalla (modal superpuesto con fondo oscurecido). Desde esa vista ampliada, se listan sus ataques disponibles como opciones seleccionables:

- Cada opción de ataque muestra: nombre del ataque, costo en pips de energía (iconos de color por tipo) y daño base.
- Si el Pokémon **tiene** la energía adjunta necesaria para ese ataque, la opción aparece habilitada (resaltada, clickeable).
- Si **le falta** energía, la opción aparece atenuada/deshabilitada con un texto explicativo breve indicando qué le falta, por ejemplo: "Te falta 1 Energía 🔥".
- Un botón de cierre (X o "Cancelar") permite volver a la vista de mesa sin atacar.

Diseñá esta vista como una pantalla/variante separada llamada "Modal de selección de ataque", mostrando un ejemplo con un ataque habilitado y otro deshabilitado con su mensaje de energía faltante.

## Estados a incluir como variantes/pantallas

1. **Mesa — estado por defecto**: ambos jugadores con Pokémon activo, banca parcialmente llena, pilas de premios y mazo visibles, estadio vacío.
2. **Mesa — vista previa de carta activa** (interacción 1).
3. **Modal de selección de ataque abierto** (interacción 2), con un ataque habilitado y uno deshabilitado.
4. **Mesa — arrastrando una carta de la mano** hacia un slot de banca vacío (mostrar el slot de destino resaltado).

## Tono y referencias

Estética digital de cartas coleccionables, pulida y moderna, similar a Pokémon TCG Live / Hearthstone: tonos oscuros de fondo de mesa con acentos de color vibrantes según el tipo elemental, tipografía limpia tipo sans-serif para HP/nombres y una más estilizada para títulos/botones.

---

## Notas para vos (no van en el prompt)

- Referencia local equivalente: `FE/mockups/game-board-redesign.html` (mockup HTML estático que ya armamos con esta misma estructura — podés abrirlo en el navegador y comparar contra lo que genere Figma).
- Si Figma te devuelve algo que te gusta más que el mockup actual, lo ideal es traerlo de vuelta acá y lo adaptamos al plan de implementación real sobre `game-board.ts` / `player-field` / `game-page`.
- Si querés ajustar algo del prompt antes de enviarlo (colores, proporciones, qué pantallas priorizar), decímelo y lo edito.
