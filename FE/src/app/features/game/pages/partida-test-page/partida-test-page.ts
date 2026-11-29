import { ChangeDetectionStrategy, Component, HostListener, signal } from '@angular/core';
import { PetViewerComponent } from '../../../../shared/components/pet-viewer/pet-viewer';
import { CardTiltDirective } from '../../../../shared/directives/card-tilt.directive';

/**
 * Laboratorio visual del nuevo tablero "Arena premium" (sucesor de board-preview).
 * Recrea FE/mockups/game-board-arena-v2.html como pantalla Angular real, con assets
 * PTCGL reales, mascotas 3D vía app-pet-viewer y animaciones cinematográficas.
 * Sin lógica de juego: es la maqueta que se irá conectando a GameService más adelante.
 */

const PTCGL = '/assets/ptcgl';

export type ArenaTheme =
  | 'neutral'
  | 'fire'
  | 'water'
  | 'grass'
  | 'electric'
  | 'psychic'
  | 'dark'
  | 'metal'
  | 'fighting';

export const ARENA_THEMES: { value: ArenaTheme; label: string }[] = [
  { value: 'neutral', label: 'Neutral' },
  { value: 'fire', label: 'Fuego' },
  { value: 'water', label: 'Agua' },
  { value: 'grass', label: 'Planta' },
  { value: 'electric', label: 'Eléctrico' },
  { value: 'psychic', label: 'Psíquico' },
  { value: 'dark', label: 'Siniestro' },
  { value: 'metal', label: 'Metálico' },
  { value: 'fighting', label: 'Lucha' },
];

const XY1 = (id: number, hires = false) =>
  `https://images.pokemontcg.io/xy1/${id}${hires ? '_hires' : ''}.png`;

@Component({
  selector: 'app-partida-test-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [PetViewerComponent, CardTiltDirective],
  templateUrl: './partida-test-page.html',
  styleUrl: './partida-test-page.css',
})
export class PartidaTestPage {
  readonly assets = {
    cardBack: `${PTCGL}/recursos_base/cardBack.png`,
    deckPlatform: `${PTCGL}/tablero/plataformas/TX_PlayerPlatform_neutral_02_C.png`,
    hexTiling: `${PTCGL}/tablero/base/T_Gameboard_Hex_Tiling_Uniform.png`,
  } as const;

  readonly theme = signal<ArenaTheme>('neutral');
  readonly themes = ARENA_THEMES;

  readonly chatOpen = signal(false);
  readonly utilityDrawerOpen = signal(false);
  readonly devPanelOpen = signal(false);

  /** Tilt sutil de cámara sobre toda la arena, siguiendo el mouse (look-around premium). */
  readonly tiltX = signal(0);
  readonly tiltY = signal(0);

  readonly rivalActive = XY1(13, true);
  readonly playerActive = XY1(29, true);
  readonly playerHand = [XY1(1), XY1(24), XY1(46), XY1(60), XY1(92), XY1(106)];

  readonly opponentBench = [true, false, true, false, false];
  readonly playerBench = [true, false, true, true, false];

  readonly log = [
    { text: 'Rival robó una carta', time: '12:42' },
    { text: 'Rival jugó Oleaje', time: '12:43' },
    { text: 'Robaste una carta', time: '12:43' },
    { text: 'Tu turno', time: '12:44' },
  ];

  setTheme(value: string): void {
    this.theme.set(value as ArenaTheme);
  }

  toggleDevPanel(): void {
    this.devPanelOpen.update((v) => !v);
  }

  toggleChat(): void {
    this.chatOpen.update((v) => !v);
  }

  toggleUtilityDrawer(): void {
    this.utilityDrawerOpen.update((v) => !v);
  }

  @HostListener('pointermove', ['$event'])
  onPointerMove(event: PointerEvent): void {
    const nx = event.clientX / window.innerWidth - 0.5;
    const ny = event.clientY / window.innerHeight - 0.5;
    this.tiltY.set(nx * 3.2);
    this.tiltX.set(-ny * 2.4);
  }

  @HostListener('pointerleave')
  onPointerLeave(): void {
    this.tiltX.set(0);
    this.tiltY.set(0);
  }
}
