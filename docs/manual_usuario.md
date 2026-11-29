# Manual de Usuario — Pokémon TCG Digital

**Proyecto:** TPI Pokémon TCG 2w1-04  
**Stack:** Angular 21 + Spring Boot 3  
**Fecha:** 2026-06-09

---

## 1. Requisitos previos

| Componente | Versión mínima |
|---|---|
| Navegador | Chrome 120 / Firefox 120 / Edge 120 |
| Conexión | Internet o red local con el servidor activo |

El backend expone el frontend compilado en `http://localhost:8080` (o la URL del servidor de producción). No se requiere instalación adicional por parte del usuario.

---

## 2. Registro e inicio de sesión

1. Ingresar a la URL de la aplicación.
2. En la pantalla de bienvenida, hacer clic en **"Registrarse"**.
3. Completar el formulario: nombre de usuario y contraseña.
4. Confirmar el registro; el sistema envía un **código OTP** (One-Time Password) para verificar la identidad.
5. Ingresar el código OTP recibido y confirmar.
6. Una vez verificado, acceder con usuario y contraseña mediante el formulario de **"Iniciar sesión"**.

> Si ya tenés cuenta, ir directamente al paso 6.

---

## 3. Construir un mazo

Un mazo válido en Pokémon TCG debe cumplir:

- Exactamente **60 cartas**.
- Máximo **4 copias** del mismo Pokémon o Entrenador (por nombre).
- Energías Básicas: **sin límite de copias**.
- Máximo **4 Energías Especiales** en total.
- Al menos **1 Pokémon Básico**.
- Máximo **1 carta AS TÁCTICO** en todo el mazo.

### Pasos

1. En el menú principal, ir a **"Mis Mazos"** → **"Nuevo Mazo"**.
2. Asignar un nombre al mazo.
3. Usar el **buscador de cartas** (panel izquierdo) para filtrar por nombre, tipo o set (xy1 o bw10 son los sets compatibles con el motor actual).
4. Hacer clic en **"+"** junto a la carta para agregarla al mazo.
5. El panel derecho muestra el conteo en tiempo real. Las reglas de validación se marcan en rojo si se violan.
6. Una vez completadas las 60 cartas, hacer clic en **"Guardar Mazo"**.

> El sistema rechaza guardar un mazo inválido y muestra el error específico (ej. "Se necesitan exactamente 60 cartas", "Solo se permite 1 AS TÁCTICO").

---

## 4. Buscar partida (Matchmaking)

1. Desde el menú principal, ir a **"Jugar"**.
2. Seleccionar el mazo con el que se quiere jugar.
3. Hacer clic en **"Buscar partida"**.
4. La aplicación empareja automáticamente con otro jugador que también esté buscando partida.
5. Cuando se encuentra oponente, ambos jugadores son redirigidos al tablero de juego.

> Si no hay oponentes disponibles, la pantalla de espera permanece activa hasta encontrar uno.

---

## 5. El tablero de juego

```
┌──────────────────────────────────────────────────────────┐
│  PREMIOS OPONENTE (6)   │   MAZO OPONENTE   │   MANO (N)  │
│─────────────────────────────────────────────────────────-│
│           BANCA OPONENTE (hasta 5 Pokémon)               │
│                  [ POKÉMON ACTIVO OPONENTE ]              │
│─────────────────────────────────────────────────────────-│
│                  [ POKÉMON ACTIVO PROPIO  ]               │
│           BANCA PROPIA   (hasta 5 Pokémon)               │
│─────────────────────────────────────────────────────────-│
│  PREMIOS PROPIOS (6)    │   MAZO PROPIO     │   DESCARTE  │
│─────────────────────────────────────────────────────────-│
│  [MANO PROPIA — cartas visibles]                         │
└──────────────────────────────────────────────────────────┘
```

### Zonas del tablero

| Zona | Descripción |
|---|---|
| Pokémon Activo | El Pokémon que puede atacar y recibir daño directo |
| Banca | Hasta 5 Pokémon en reserva |
| Mano | Cartas disponibles para jugar en el turno |
| Mazo | Cartas restantes (boca abajo) |
| Descarte | Cartas usadas o eliminadas |
| Premios | 6 cartas que se toman al noquear al rival; tomarlas todas = victoria |

---

## 6. Flujo de un turno

Cada turno sigue estas fases en orden:

### 6.1 DRAW — Robar carta
- Al inicio de tu turno, automáticamente robas 1 carta de tu mazo.
- **Excepción:** el jugador que va primero no roba en su primer turno.
- Si el mazo está vacío al intentar robar, **perdés la partida**.

### 6.2 MAIN — Acciones libres
En esta fase podés realizar cualquier combinación de:

**Bajar un Pokémon Básico a la Banca**
1. Seleccionar la carta de Pokémon Básico en tu mano.
2. Hacer clic en un slot vacío de la Banca.

**Evolucionar un Pokémon**
1. Seleccionar la carta de evolución en tu mano.
2. Hacer clic en el Pokémon base en tu Activo o Banca.
- No se puede evolucionar en el primer turno, ni en el turno en que el Pokémon entró al campo.

**Unir Energía (1 por turno)**
1. Seleccionar la carta de Energía en tu mano.
2. Arrastrarla o hacer clic sobre el Pokémon al que querés unirla.
- Solo se puede unir **1 energía por turno**.

**Jugar carta de Entrenador**
- **Objeto (Item)**: hacer clic → efecto inmediato. Sin límite por turno.
- **Partidario (Supporter)**: hacer clic → efecto inmediato. **Solo 1 por turno**.
- **Estadio**: hacer clic → reemplaza el estadio activo. Solo 1 por turno.
- **Herramienta (Tool)**: arrastrar sobre un Pokémon. Máximo 1 herramienta por Pokémon.

**Retirar el Pokémon Activo**
1. Hacer clic en **"Retirar"** (zona del Activo propio).
2. Seleccionar el Pokémon de la Banca que lo reemplazará.
3. Descartar energías iguales al costo de retirada del Pokémon.
- Solo se puede retirar **1 vez por turno** y no si el Pokémon está Dormido o Paralizado.

### 6.3 ATTACK — Atacar (opcional)
1. Hacer clic en el Pokémon Activo propio para ver sus ataques.
2. Verificar que tengás las energías requeridas (los ataques sin costo se muestran en gris si no se puede usar).
3. Hacer clic en el nombre del ataque para ejecutarlo.
4. Si el ataque requiere selección (ej. un Pokémon de la Banca), aparece un panel de selección.
5. El sistema resuelve el ataque automáticamente:
   - Aplica daño (con debilidad ×2 y resistencia −20).
   - Aplica efectos adicionales (estados, descartes, etc.).
   - Verifica si el defensor fue Noqueado.
6. Tras atacar, el turno pasa automáticamente al oponente.

> Atacar es **opcional** — podés pasar sin atacar haciendo clic en "Terminar turno".

---

## 7. Condiciones especiales

| Estado | Efecto |
|---|---|
| **Quemado** | Entre turnos: si sale cara → 2 contadores de daño al Pokémon |
| **Envenenado** | Entre turnos: 1 contador de daño automático |
| **Dormido** | No puede atacar ni retirar. Entre turnos: cara = despierta, cruz = sigue dormido |
| **Paralizado** | No puede atacar ni retirar. Se cura al final del turno en que fue paralizado |
| **Confundido** | Al atacar: cara = ataque normal, cruz = 3 contadores de daño al propio Pokémon, turno termina |

Los estados se eliminan al **retirar** o **evolucionar** el Pokémon afectado.

---

## 8. Noquear un Pokémon

- Un Pokémon es Noqueado cuando sus **contadores de daño × 10 ≥ su HP**.
- El dueño del Pokémon que lo noquea toma **1 carta de Premio** (o **2 si era Pokémon-EX**).
- El jugador cuyo Pokémon fue noqueado elige un Pokémon de su Banca para reemplazarlo.

---

## 9. Condiciones de victoria

| Condición | Resultado |
|---|---|
| Tomar la última carta de Premio | **Victoria** |
| El oponente no tiene Pokémon en el campo | **Victoria** |
| Tu mazo se vacía al intentar robar | **Derrota** |

**Muerte Súbita:** si ambas condiciones se cumplen simultáneamente (ej. último Premio + último Pokémon en el mismo turno), se inicia una partida de Muerte Súbita con 1 Premio cada uno y el mismo mazo.

---

## 10. Ranking

- Ir al menú principal → **"Ranking"**.
- Se muestra la tabla de posiciones de todos los jugadores registrados, ordenada por puntaje.
- El puntaje se actualiza automáticamente al finalizar cada partida.

---

## 11. Pokédex

- Ir al menú principal → **"Pokédex"**.
- Explorar todas las cartas disponibles (xy1 y bw10).
- Hacer clic en una carta para ver sus detalles completos (ataques, debilidades, resistencias).

---

## 12. Preguntas frecuentes

**¿Puedo jugar sin construir un mazo?**
No. Es necesario tener al menos un mazo guardado para buscar partida.

**¿Qué pasa si cierro el navegador durante una partida?**
La partida queda activa en el servidor. Al volver a ingresar, el sistema detecta la partida en curso y te reconecta automáticamente.

**¿Qué sets de cartas están disponibles?**
El motor de efectos soporta los sets **XY Base (xy1)** y **BW Boundaries Crossed (bw10)**. Dentro de xy1, 137 de 149 cartas tienen sus efectos completamente implementados.

**¿Por qué no puedo usar cierto ataque?**
El botón del ataque se muestra inactivo si no tenés las energías requeridas. Revisá los íconos de energía junto al nombre del ataque.
