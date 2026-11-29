# Plan de implementación: Tablero de juego 1:1

Assets extraídos del juego oficial en: `public/assets/ptcgl/tablero/`

---

## Estructura de capas (de atrás hacia adelante)

```
┌─────────────────────────────────────────────────┐
│  Capa 5: Highlights / Interacciones             │  z-index: 50
│  Capa 4: Slots de cartas (activo + banca)       │  z-index: 30
│  Capa 3: Playmat + Outline                      │  z-index: 20
│  Capa 2: Fondo por tipo de energía (dinámico)   │  z-index: 10
│  Capa 1: Hex Tiling (patrón base, repeat)       │  z-index: 0
└─────────────────────────────────────────────────┘
```

---

## Capa 1 — Fondo hex (estático)

**Componente:** `game-board.ts`  
**CSS:**
```css
.board-bg {
  background-image: url('/assets/ptcgl/tablero/base/T_Gameboard_Hex_Tiling_Uniform.png');
  background-repeat: repeat;
  background-size: 128px 128px;
  width: 100%;
  height: 100%;
}
```

---

## Capa 2 — Fondo por tipo de energía (dinámico)

**Componente:** `game-board.ts`  
**Lógica:** Cambiar el fondo según el tipo del Pokémon activo del jugador.

| Tipo | Asset |
|------|-------|
| default / colorless | `tipos/colorless/T_Gameboard_Hex_Tiling.png` |
| fuego | `tipos/fire/T_Jumbotron_Fireboard_D.png` |
| agua | `tipos/water/T_VFX_Water_BeachSand_D.png` |
| planta | `tipos/grass/T_Grass_Base_D.png` |
| eléctrico | `tipos/lightning/T_VFX_Lightning_Background_D.png` |
| metal | `tipos/metal/T_VFX_Metal_ColorMap.png` |
| psíquico | `tipos/psychic/T_VFX_Psychic_Galaxy_RGBA.png` |
| lucha | `tipos/fighting/T_Board_Fighting_Capture.png` |
| dragón | `tipos/dragon/T_VFX_Dragon_Wing.png` |
| hada | `tipos/fairy/T_VFX_Fairy_Sakura_Fill.png` |

```typescript
// En game-board.ts
get boardBackground(): string {
  const type = this.gameState.activePlayer.activePokemon?.type ?? 'colorless';
  const map: Record<string, string> = {
    colorless: 'tipos/colorless/T_Gameboard_Hex_Tiling.png',
    fire:      'tipos/fire/T_Jumbotron_Fireboard_D.png',
    water:     'tipos/water/T_VFX_Water_BeachSand_D.png',
    grass:     'tipos/grass/T_Grass_Base_D.png',
    lightning: 'tipos/lightning/T_VFX_Lightning_Background_D.png',
    metal:     'tipos/metal/T_VFX_Metal_ColorMap.png',
    psychic:   'tipos/psychic/T_VFX_Psychic_Galaxy_RGBA.png',
    fighting:  'tipos/fighting/T_Board_Fighting_Capture.png',
    dragon:    'tipos/dragon/T_VFX_Dragon_Wing.png',
    fairy:     'tipos/fairy/T_VFX_Fairy_Sakura_Fill.png',
  };
  return `/assets/ptcgl/tablero/${map[type] ?? map['colorless']}`;
}
```

---

## Capa 3 — Playmat

**Componente:** `game-board.ts`  
**Assets:**
- `base/TEX_PlayMat_D.png` — la alfombra central (1024×1024)
- `base/TEX_PlayMat_Outline_D.png` — el marco/borde decorativo (2048×2048)

```html
<!-- En game-board.html -->
<div class="board-bg">
  <img class="playmat-outline" src="/assets/ptcgl/tablero/base/TEX_PlayMat_Outline_D.png" />
  <img class="playmat" src="/assets/ptcgl/tablero/base/TEX_PlayMat_D.png" />
  <!-- capas siguientes -->
</div>
```

**Referencia de posicionamiento:** `base/Gameboard_Blue_P.png` (2048×2048) — abrir esta imagen para ver exactamente dónde cae cada zona dentro del mat.

---

## Capa 4 — Slots de cartas

**Componente:** `pokemon-slot.ts` (ya existe)

Cada slot usa `base/cardSlot_Empty_Mesh_L.png` (146×146) cuando está vacío.

### Layout del tablero (coordenadas % sobre el mat 1024×1024)

```
LADO RIVAL (top):
  Activo rival:      left: 50%,  top: 28%
  Banca rival ×5:    left: 30%–70% (separados ~8%), top: 14%
  Premios rival ×6:  left: 8%,   top: 10%–38% (apilados)
  Mazo rival:        left: 88%,  top: 20%
  Descarte rival:    left: 88%,  top: 32%

LADO JUGADOR (bottom):
  Activo jugador:    left: 50%,  top: 72%
  Banca jugador ×5:  left: 30%–70% (separados ~8%), top: 86%
  Premios jugador ×6: left: 92%, top: 62%–90% (apilados)
  Mazo jugador:      left: 12%,  top: 80%
  Descarte jugador:  left: 12%,  top: 68%

CENTRO:
  Estadio:           left: 50%,  top: 50%
  Zona Perdida:      left: 50%,  top: 50% (encima del estadio)
  Jumbotron:         left: 50%,  top: 50% (fondo del centro)
```

> Estas coordenadas son aproximadas. Verificar contra `Gameboard_Blue_P.png` abriendo la imagen y midiendo en píxeles (dividir por 2048).

### Slot vacío
```html
<!-- pokemon-slot.html -->
<div class="slot" [class.slot--valid]="isValidTarget">
  <img *ngIf="!card" src="/assets/ptcgl/tablero/base/cardSlot_Empty_Mesh_L.png" class="slot-empty" />
  <app-card *ngIf="card" [card]="card" />
  <img *ngIf="isValidTarget" src="/assets/ptcgl/tablero/zonas/Highlight_Slot.png" class="slot-highlight" />
</div>
```

---

## Capa 5 — Highlights e interacciones

**Componente:** `pokemon-slot.ts` / `game-board.ts`

| Situación | Asset |
|-----------|-------|
| Slot válido para colocar carta | `zonas/Highlight_Slot.png` |
| Slot activo en turno | `zonas/T_VFX_Board_Interactions_Ring.png` |
| Hover sobre slot | `zonas/T_VFX_Board_Interactions_GradientRadial.png` |
| Selección múltiple de targets | `zonas/T_VFX_Board_Interactions_Square_Multiple.png` |
| Carta siendo arrastrada | `zonas/highlight_draggable.png` |
| Drop válido | `zonas/T_VFX_Highlight_Drop_Glow.png` |
| Movimiento inválido | `zonas/T_VFX_Highlight_Invalid_Aura.png` |
| Carta seleccionada en mano | `zonas/T_VFX_Highlight_Selected_Hand_Outline2.png` |

---

## Battle Log (panel lateral)

**Componente:** nuevo `battle-log.ts` o integrar en `game-board.ts`

| Asset | Uso |
|-------|-----|
| `zonas/icn_BattleLog.png` | Botón para abrir/cerrar el log |
| `zonas/battleLog_whiteSubA.png` | Fondo de cada entrada del log |
| `zonas/icn_BattleLog_CN_Heads.png` | Resultado moneda: cara |
| `zonas/icn_BattleLog_CN_Tails.png` | Resultado moneda: cruz |
| `zonas/T_VFX_UI_BattleLog_Knockout.png` | Ícono de KO en el log |
| `zonas/T_VFX_UI_BattleLog_Prize.png` | Ícono de premio ganado |
| `zonas/T_VFX_UI_BattleLog_Stadium_Entrance.png` | Carta estadio jugada |
| `zonas/T_VFX_UI_BattleLog_Revealed_Frame.png` | Marco al revelar carta |

---

## Jumbotron (marcador central)

El jumbotron es la pantalla central que muestra HP y estado.  
Asset base: `base/T_Board_Jumbotron_Default_D.png` (1024×512)

Posición: centro absoluto del tablero, detrás de los slots pero encima del playmat.

Para el TP: puede implementarse como un componente separado `jumbotron.ts` que muestre el HP de los Pokémon activos usando la imagen como fondo y texto superpuesto.

---

## Estados especiales del tablero

Implementar como overlays con `position: absolute; inset: 0` sobre todo el tablero:

| Estado | Carpeta | Cuándo mostrar |
|--------|---------|----------------|
| Setup inicial | `tipos/setup/` | `gameState.phase === 'setup'` |
| Turno del jugador empieza | `tipos/ostart/` o `tipos/pstart/` | Primer turno |
| KO | `tipos/ko/` | `pokemon.hp <= 0` |
| Victoria | `tipos/victory/` | `gameState.winner === currentPlayer` |
| Derrota | `tipos/loss/` | `gameState.winner !== currentPlayer` |
| Zona Perdida activa | `tipos/lost_zone/` | `gameState.lostZone.length > 0` |
| Carta Ace Spec jugada | `tipos/ace_spec/` | Al jugar una carta Ace Spec |
| Estadio activo | `tipos/stadium/` | `gameState.stadium !== null` |

---

## Orden de implementación sugerido

1. Capa 1: hex tiling repetido (CSS puro)
2. Capa 3: playmat centrado sobre el hex
3. Capa 4: slots posicionados con `cardSlot_Empty_Mesh_L.png`
4. Verificar posiciones contra `Gameboard_Blue_P.png`
5. Capa 2: fondo dinámico por tipo (empieza con colorless hardcodeado)
6. Capa 5: highlights en slots válidos del turno
7. Battle Log
8. Jumbotron
9. Estados especiales (KO, victory, loss) como overlays
