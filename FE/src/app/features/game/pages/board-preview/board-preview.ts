import { ChangeDetectionStrategy, Component } from '@angular/core';

/**
 * Recreación visual estática del tablero de Pokémon TCG Live.
 * Sin lógica de juego: solo composición, perspectiva y assets reales de /assets/ptcgl.
 * Las caras de carta vienen del CDN oficial del set xy1; reemplazar las URLs de
 * CARD_FACES / ACTIVE_CARDS cuando exista una fuente local.
 */

const PTCGL = '/assets/ptcgl';

/** Temas del campo de batalla según el tipo del Pokémon activo. */
export type BoardTheme = 'fire' | 'water' | 'grass' | 'electric' | 'psychic' | 'dark' | 'neutral';

/** Assets locales verificados en FE/public/assets/ptcgl */
export const BOARD_ASSETS = {
  cardBack: `${PTCGL}/recursos_base/cardBack.png`,
  mat: `${PTCGL}/tablero/base/Gameboard_Blue_P.png`,
  hexTiling: `${PTCGL}/tablero/base/T_Gameboard_Hex_Tiling_Uniform.png`,
  diamondPattern: `${PTCGL}/tablero/base/TEX_Gameboard_ME_DiamondPattern.png`,
  cardShadow: `${PTCGL}/tablero/ui/cardShadow.png`,
  cardSide: `${PTCGL}/tablero/ui/cardSide.png`,
  logIcon: `${PTCGL}/tablero/zonas/icn_BattleLog_mag.png`,
  emptySlot: `${PTCGL}/tablero/zonas/cardSlot_Empty_Mesh_L.png`,
} as const;

/** Caras de carta (set xy1) — placeholder remoto, fácilmente reemplazable. */
const XY1 = (id: number, hires = false) =>
  `https://images.pokemontcg.io/xy1/${id}${hires ? '_hires' : ''}.png`;

const SV1 = (id: number, hires = false) =>
  `https://images.pokemontcg.io/sv1/${id}${hires ? '_hires' : ''}.png`;

@Component({
  selector: 'app-board-preview',
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './board-preview.html',
  styleUrl: './board-preview.css',
})
export class BoardPreviewPage {
  readonly assets = BOARD_ASSETS;

  /**
   * Tema del campo según el tipo del activo (en PTCGL el tablero cambia de skin).
   * 'fire' usa fallback CSS (lava); 'water' usa la base azul original.
   */
  currentBoardTheme: BoardTheme = 'fire';

  /** Carta activa del rival (arriba) y del jugador (abajo) — fuego, a juego con el tema. */
  readonly opponentActive = XY1(13, true);
  readonly playerActive = XY1(29, true);

  /** Mano del jugador: 6 cartas planas recortadas por el borde inferior. */
  readonly playerHand = [XY1(1), XY1(24), XY1(46), XY1(60), XY1(92), XY1(106)];

  /** Estado visible de bancas y descartes según la captura de referencia. */
  readonly opponentBench = [XY1(59, true)];
  readonly playerBench = [XY1(29, true), XY1(1, true)];
  readonly opponentDiscard = XY1(59, true);
  readonly playerDiscard = SV1(230, true);

  /** Cantidades fijas para la captura objetivo. */
  readonly opponentHandCount = 7; // fila superior central
  readonly opponentPrizeCount = 2; // bloque arriba-izquierda
  readonly playerPrizeCount = 3; // bloque abajo-izquierda

  readonly counters = {
    opponentDeck: 25,
    playerDeck: 20,
  };

  /** Helper para iterar n veces en el template. */
  range(n: number): number[] {
    return Array.from({ length: n }, (_, i) => i);
  }
}
