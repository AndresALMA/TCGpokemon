# Diseño de Certificación de Fidelidad para Tres Sets

Fecha: 2026-06-07
Rama de implementación: `feature/card-certification-foundation`
Estado: Fundación implementada; certificación por lotes pendiente

## Contexto

El proyecto soporta como catálogo los sets `xy1`, `bw10` y `sv3pt5`, pero
soporte de catálogo no significa que una carta se comporte exactamente como
indica su texto. El motor actual combina:

- daño base y reglas generales resueltas de forma genérica;
- efectos registrados por `cardId` y nombre de ataque;
- primitives reutilizables;
- extensiones estructurales para mecánicas que no entran en el modelo actual.

El audit de fidelidad del 6 de junio definió una hoja de ruta por olas. Después
de ese documento se implementaron OLA 0, OLA 1 y una parte de OLA 2. Ese
trabajo es base reutilizable, pero sus registraciones y tests existentes no
certifican automáticamente las cartas: cada comportamiento debe compararse
contra sus fuentes y superar los criterios de este diseño.

## Estado de Implementación

La fundación implementada mantiene el estándar aprobado:

- manifiestos versionados para las 461 cartas de `xy1`, `bw10` y `sv3pt5`;
- estado inicial `BLOCKED` para todas las cartas;
- carga fail-closed para IDs desconocidos o evidencia certificada incompleta;
- estado expuesto por API y consumido por Pokédex y Deck Builder;
- validación autoritativa en creación y edición de mazos y al crear o unir una
  partida;
- reporte automático de evidencia previa y gates de CI.

El esquema concreto conserva las dimensiones obligatorias del diseño. Cada
entrada incluye identidad (`cardId`, `setId`, `name`, `status`), fuente
(`sourcePrintingId`, URL de API, imagen, fecha, texto impreso y autoridades),
mecánicas y evidencia (`textVerified`, `rulingVerified`,
`currentRulesVerified`, tests de contrato, integración e interacción). El
loader impide cargar una entrada `CERTIFIED` si falta cualquiera de las
evidencias obligatorias.

El estado inicial comprobado es `BLOCKED=461`, `IN_REVIEW=0` y
`CERTIFIED=0`. El inventario del código anterior detecta 111 cartas registradas
y 84 implementadas pero no certificadas. Es evidencia para los lotes
siguientes, no una declaración de fidelidad.

Catálogo y certificación siguen separados. Los manifiestos cubren las 207
cartas de `sv3pt5`, aunque una instalación local con sincronización externa
deshabilitada debe sincronizar ese set para mostrarlo completo en Pokédex.

## Decisiones Aprobadas

1. El alcance obligatorio incluye todas las cartas de `xy1`, `bw10` y
   `sv3pt5`, incluidas reimpresiones y secret rares.
2. Se aplican las reglas vigentes del Pokémon TCG junto con el texto de cada
   carta.
3. Una errata o ruling oficial vigente tiene prioridad sobre el texto impreso.
4. La fuente base de datos es Pokémon TCG API y el texto debe verificarse
   contra la imagen oficial de la carta.
5. Una carta no certificada no puede elegirse en Deck Builder ni aceptarse en
   un mazo jugable por backend.
6. La habilitación se realiza por lotes, pero la certificación es individual.
7. Las cartas vanilla también requieren evidencia individual.
8. Cada carta necesita prueba de contrato y prueba integrada en una partida.
9. Las interacciones se cubren mediante una matriz por mecánica y combinaciones
   de alto riesgo, no mediante el producto cartesiano de todas las cartas.
10. Se conserva el motor actual; no se construirá un intérprete universal de
    lenguaje natural.

## Objetivos

1. Disponer de una entrada auditable para cada carta de los tres sets.
2. Separar de forma inequívoca `catalogada` de `certificada para jugar`.
3. Usar una única allowlist de certificación para frontend y backend.
4. Impedir que una carta parcial o no auditada entre en un mazo o partida.
5. Reutilizar primitives, registraciones y tests existentes cuando demuestren
   el comportamiento correcto.
6. Detectar automáticamente cartas faltantes, evidencia incompleta y
   regresiones.
7. Poder afirmar fidelidad total solamente cuando todas las cartas y todas las
   mecánicas de riesgo estén certificadas.

## Fuera de Alcance

- Certificar sets distintos de `xy1`, `bw10` y `sv3pt5`.
- Reproducir formatos competitivos históricos o rotaciones antiguas.
- Probar todas las combinaciones posibles entre las 461 cartas.
- Inferir efectos automáticamente desde lenguaje natural durante una partida.
- Certificar una carta únicamente porque su test existente está verde.
- Usar wikis, foros o bases comunitarias como autoridad final.

## Jerarquía de Fuentes

Cada entrada del manifiesto debe registrar las fuentes usadas y su fecha de
consulta. La prioridad es:

1. Errata o ruling oficial vigente publicado por The Pokémon Company
   International.
2. Reglamento oficial vigente del Pokémon TCG.
3. Texto visible en la imagen oficial de la impresión concreta.
4. Texto y metadatos estructurados de Pokémon TCG API.

La API facilita la ingestión, pero la imagen confirma la impresión concreta.
Si una fuente de mayor prioridad modifica una regla o texto, el manifiesto debe
guardar el texto original y el comportamiento efectivo corregido.

Cuando exista ambigüedad sin resolución oficial suficiente, la carta permanece
`BLOCKED`. Una decisión interna del proyecto puede documentar una
interpretación para investigación, pero no puede convertirla en `CERTIFIED`
hasta contar con una autoridad aceptada por este contrato.

Referencias iniciales:

- Pokémon TCG API, card object:
  `https://docs.pokemontcg.io/api-reference/cards/card-object`
- Pokémon TCG Rules and Resources:
  `https://play.pokemon.com/en-us/resources/rules/?category=tcg`
- Pokémon TCG Errata:
  `https://play.pokemon.com/en-us/resources/documents/tcg-errata/`
- Pokémon TCG Card Database:
  `https://www.pokemon.com/us/pokemon-tcg/pokemon-cards/`

## Modelo de Certificación

El repositorio tendrá un manifiesto versionado y legible por máquina, separado
por set. El formato de implementación recomendado es JSON para reutilizar
Jackson y evitar un parser adicional:

```text
BE/src/main/resources/card-certification/
  xy1.json
  bw10.json
  sv3pt5.json
```

Cada carta tendrá una entrada individual:

```json
{
  "cardId": "xy1-116",
  "setId": "xy1",
  "name": "Evosoda",
  "status": "BLOCKED",
  "source": {
    "apiUrl": "https://api.pokemontcg.io/v2/cards/xy1-116",
    "imageUrl": "https://images.pokemontcg.io/xy1/116_hires.png",
    "checkedAt": "2026-06-07",
    "printedText": "..."
  },
  "authorityOverrides": [],
  "effectiveBehavior": {
    "summary": "...",
    "timing": ["MAIN_PHASE"],
    "choices": ["..."],
    "costs": [],
    "targets": ["..."],
    "stateChanges": ["..."],
    "failureCases": ["..."]
  },
  "mechanics": ["DECK_SEARCH", "EVOLUTION_FROM_DECK"],
  "implementation": {
    "registryKeys": ["xy1-116"],
    "unitTests": [],
    "integrationTests": []
  },
  "review": {
    "textVerified": false,
    "imageVerified": false,
    "rulingsVerified": false,
    "implementationVerified": false,
    "interactionCoverageVerified": false
  }
}
```

Los campos concretos pueden ampliarse durante la planificación, pero no se
pueden eliminar las dimensiones de fuente, comportamiento, implementación,
evidencia y revisión.

## Estados y Transiciones

### `BLOCKED`

Estado por defecto. La carta puede existir y verse en el Pokédex, pero:

- no aparece como seleccionable en Deck Builder;
- backend rechaza crear o actualizar un mazo que la contenga;
- backend rechaza iniciar una partida con un mazo persistido que la contenga.

### `IN_REVIEW`

La carta está siendo auditada o implementada. Mantiene exactamente los mismos
bloqueos de juego que `BLOCKED`.

### `CERTIFIED`

Solo se alcanza cuando:

- texto API e imagen fueron contrastados;
- se revisaron reglamento, erratas y rulings aplicables;
- el comportamiento efectivo está normalizado sin ambigüedades;
- implementación y datos del catálogo coinciden con ese comportamiento;
- existe test individual de contrato;
- existe ejecución integrada individual dentro de una partida;
- todas las interacciones de riesgo asignadas están verdes;
- el validador automático del manifiesto no reporta faltantes.

No se permite cambiar manualmente el estado a `CERTIFIED` para omitir evidencia.
El pipeline debe rechazar una entrada certificada incompleta.

## Separación Catálogo/Jugabilidad

`SupportedSetsProperties` continúa definiendo qué sets pueden sincronizarse y
consultarse como catálogo. La certificación define qué cartas pueden usarse
para jugar.

El Pokédex puede mostrar cartas no certificadas con su estado. El Deck Builder
debe consumir el estado entregado por backend y ocultar o deshabilitar las
cartas que no sean `CERTIFIED`. El backend sigue siendo la autoridad final:
ningún cliente puede eludir la restricción enviando IDs directamente.

La validación se aplica como mínimo en:

- creación de mazo;
- edición de mazo;
- selección de mazo para una partida;
- inicio de partida, para cubrir mazos antiguos o cambios de certificación.

## Evidencia por Carta

### Test de integridad de datos

Cada carta debe verificar individualmente:

- ID, nombre, set e impresión;
- supertype y subtypes;
- HP cuando corresponda;
- tipos, evolución, debilidad, resistencia y retiro;
- ataques, costos, daño y texto;
- habilidades, reglas y Trainer subtype;
- premios y reglas de Pokémon EX cuando correspondan.

### Test de contrato

Describe el comportamiento efectivo sin depender de detalles internos. Debe
cubrir al menos:

- precondiciones;
- costos obligatorios y opcionales;
- elecciones y objetivos legales;
- cálculo de daño;
- orden temporal;
- cambios de zonas y estado;
- duración y limpieza de efectos;
- caso negativo principal.

### Test integrado de partida

Cada carta debe ejecutarse al menos una vez a través del flujo real del engine:
acción, validadores, pipeline, efectos, eventos y estado resultante. Las pruebas
pueden ser parametrizadas y compartir fixtures, pero cada `cardId` debe producir
un caso identificable y un resultado individual.

Las reimpresiones y secret rares pueden reutilizar la misma implementación,
pero conservan su propia entrada, validación de datos y caso integrado.

## Matriz de Interacciones

Cada carta declara sus mecánicas. Las mecánicas generan obligaciones de
interacción compartidas. Como mínimo se cubrirán:

- Weakness/Resistance frente a efectos que las ignoran o modifican;
- Tools, Stadiums y Abilities que alteran daño;
- estados especiales y limpieza por evolución o cambio al banco;
- KO, premios múltiples, daño al banco y triggers de KO;
- evolución normal, Rare Candy, fósiles y triggers on-evolve;
- locks de ataque, retiro, Items, Supporters y Energías Especiales;
- búsqueda, descarte, recuperación y barajado;
- efectos que persisten al siguiente turno;
- cambio de activo, gust y selección de objetivos;
- copia de ataques y ataques desde el banco;
- efectos simultáneos y orden de resolución.

La matriz debe asignar casos representativos y límites por mecánica. Una carta
no puede certificarse si introduce una mecánica sin cobertura de interacción.

## Pipeline de Certificación

El pipeline automático tendrá cuatro puertas:

1. **Cobertura de catálogo:** todos los IDs de los tres sets aparecen una sola
   vez en el manifiesto y no existen entradas huérfanas.
2. **Validez del manifiesto:** esquema, fuentes, comportamiento, estado y
   referencias de tests son consistentes.
3. **Evidencia ejecutable:** tests unitarios, de contrato e integración pasan.
4. **Allowlist:** solo las entradas `CERTIFIED` se exponen como jugables.

Una build verde general no implica fidelidad total. El reporte debe publicar:

- total de cartas por set;
- cantidad por estado;
- cartas bloqueadas por fuente, datos, implementación o tests;
- mecánicas pendientes;
- interacciones de riesgo pendientes.

El proyecto solo puede declarar 100% de fidelidad cuando:

```text
BLOCKED = 0
IN_REVIEW = 0
CERTIFIED = total exacto del catálogo objetivo
missing contract tests = 0
missing integration tests = 0
pending high-risk interactions = 0
```

## Reutilización del Trabajo Existente

Los commits posteriores al audit se conservan:

- `b2c0220`: OLA 0, registraciones E de `xy1` y `bw10`.
- `c4d3f53`: OLA 1, primitives y extensiones compartidas.
- `f1ccc9f`: parte de OLA 2, primitives y Trainers adicionales.

Sus 574 tests verdes al 6 de junio son evidencia técnica útil y reducen el
trabajo pendiente. El proceso de incorporación será:

1. mapear cada test existente a entradas del manifiesto;
2. comparar la expectativa del test con el comportamiento efectivo;
3. conservar el test si demuestra el contrato correcto;
4. corregir implementación y test cuando validen una aproximación;
5. agregar el flujo integrado faltante;
6. certificar únicamente después de superar todas las puertas.

Ejemplo conocido: la implementación actual de Evosoda busca una evolución y la
lleva a la mano. Su carta exige jugar la evolución directamente sobre un
Pokémon válido. El código y sus tests son reutilizables como punto de partida,
pero Evosoda permanece bloqueada hasta corregir y verificar ese comportamiento.

## Estrategia de Lotes

Los lotes se eligen por mecánica compartida, no solo por número de carta:

1. Vanilla y reglas estructurales ya soportadas.
2. Registraciones simples existentes.
3. Primitives compartidos existentes.
4. Primitives pendientes.
5. Trainers, Tools y Stadiums.
6. Abilities y efectos persistentes.
7. Extensiones simples del engine.
8. Extensiones intermedias.
9. Extensiones complejas.
10. Regresión global e interacciones cruzadas.

Cada lote entrega cartas `CERTIFIED` utilizables sin esperar a los tres sets
completos. No se habilita una carta por pertenecer a un lote parcialmente
terminado.

## Responsabilidades de Componentes

### Manifiesto y validador

- fuente versionada del estado de certificación;
- validación de cobertura, esquema y evidencia;
- reporte legible por CI y por personas.

### Backend

- carga del manifiesto;
- exposición del estado en respuestas de cartas;
- filtro de cartas jugables;
- rechazo de mazos y partidas con cartas no certificadas;
- uso de la allowlist derivada, nunca de una lista paralela.

### Frontend

- consume el estado desde backend;
- Pokédex informa el estado;
- Deck Builder no permite seleccionar cartas no certificadas;
- no contiene IDs certificados hardcodeados.

### Engine y tests

- implementan el comportamiento efectivo;
- conservan primitives reutilizables;
- agregan extensiones solo cuando el contrato lo requiere;
- producen evidencia individual y de interacción.

## Manejo de Cambios en Fuentes

Cada fuente guarda fecha de consulta y, cuando sea viable, versión o hash del
contenido relevante. Si cambia una errata, ruling, reglamento o texto de API:

1. el pipeline marca la entrada como necesitada de revisión;
2. la carta vuelve a `IN_REVIEW` o `BLOCKED`;
3. deja de ser seleccionable;
4. se actualizan contrato, implementación y tests;
5. se recertifica.

Esto evita que una certificación histórica se trate como válida para siempre.

## Riesgos y Controles

- **Tests que validan aproximaciones:** revisión contra fuentes antes de
  reutilizarlos.
- **Listas frontend/backend divergentes:** allowlist derivada únicamente del
  manifiesto backend.
- **Datos API incompletos o cambiantes:** contraste contra imagen y registro de
  fecha.
- **Ambigüedad de rulings:** bloqueo hasta resolución aceptada.
- **Volumen de 461 cartas:** fixtures parametrizados y lotes por mecánica, sin
  eliminar evidencia individual.
- **`EffectRegistryFactory` demasiado grande:** la planificación debe separar
  registros por set o mecánica sin rediseñar todo el engine.
- **Mazos históricos:** revalidación en selección e inicio de partida.

## Criterios de Aceptación del Sistema

1. El manifiesto contiene exactamente todas las cartas objetivo.
2. Toda carta comienza bloqueada salvo evidencia completa.
3. Frontend y backend usan el mismo estado efectivo.
4. Una petición directa no puede guardar ni iniciar un mazo con cartas no
   certificadas.
5. Cada carta certificada tiene fuentes, contrato y pruebas trazables.
6. Cada carta vanilla tiene validación individual de datos y flujo.
7. Cada reimpresión tiene evidencia individual aunque comparta lógica.
8. Las interacciones de alto riesgo tienen una matriz verde.
9. El reporte de CI permite conocer exactamente qué falta.
10. La declaración de 100% se deriva de datos y tests, no de una estimación.

## Relación con Documentos Existentes

- `2026-06-06-full-fidelity-audit.md` conserva la clasificación y secuencia de
  implementación de efectos.
- Este diseño agrega el mecanismo que demuestra cuándo una carta está realmente
  terminada y puede habilitarse.
- `2026-06-05-modern-set-expansion-design.md` queda supersedido en su política
  de permitir `DECK_BUILDABLE` con efectos parciales. Catálogo y Pokédex pueden
  contener cartas no certificadas; Deck Builder y partidas no.
- El plan de implementación posterior debe combinar las olas pendientes con la
  creación progresiva de evidencia y allowlist.
