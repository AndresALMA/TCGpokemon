import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  input,
  OnDestroy,
  output,
  signal,
} from '@angular/core';
import {
  Attack,
  Card,
  GameStateView,
  PlayerView,
  PokemonInPlayView,
} from '../../../../shared/models/game.model';
import {
  PetViewerComponent,
  PetAnimationState,
} from '../../../../shared/components/pet-viewer/pet-viewer';
import { isAnimatedPetPath } from '../../../../shared/models/pet.model';
import { CardTiltDirective } from '../../../../shared/directives/card-tilt.directive';
import { extractType, unmetCostUnits } from '../../utils/energy-cost';

const PTCGL = '/img/ptcgl/ptcgl';

/** Temas del campo de batalla según el tipo del Pokémon activo propio. */
export type BoardTheme = 'fire' | 'water' | 'grass' | 'electric' | 'psychic' | 'dark' | 'neutral';

/** Assets locales servidos desde FE/img como /img por angular.json. */
export const PTCGL_BOARD_ASSETS = {
  cardBack: `${PTCGL}/recursos_base/cardBack.png`,
  hexTiling: `${PTCGL}/tablero/base/T_Gameboard_Hex_Tiling_Uniform.png`,
  diamondPattern: `${PTCGL}/tablero/base/TEX_Gameboard_ME_DiamondPattern.png`,
  logIcon: `${PTCGL}/tablero/zonas/icn_BattleLog_mag.png`,
} as const;

/** Mapa de tipo de carta (PokemonCard.types[0]) → tema visual del tablero. */
const TYPE_TO_THEME: Record<string, BoardTheme> = {
  fire: 'fire',
  water: 'water',
  grass: 'grass',
  lightning: 'electric',
  electric: 'electric',
  psychic: 'psychic',
  darkness: 'dark',
  dark: 'dark',
};

/**
 * Tablero PTCGL — presentacional, alimenta la estética de board-preview con datos
 * reales de la partida. Sin servicios inyectados: todo entra por @Input y sale por @Output,
 * espejando el contrato de GameBoardComponent para minimizar el cambio en GamePage.
 */
@Component({
  selector: 'app-ptcgl-board',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [PetViewerComponent, CardTiltDirective],
  templateUrl: './ptcgl-board.html',
  styleUrl: './ptcgl-board.css',
})
export class PtcglBoardComponent implements OnDestroy {
  readonly assets = PTCGL_BOARD_ASSETS;

  // ── Inputs ──────────────────────────────────────────────────
  readonly state = input.required<GameStateView>();
  readonly myView = input<PlayerView | null>(null);
  readonly opponentView = input<PlayerView | null>(null);
  readonly isMyTurn = input(false);
  readonly selectedCardId = input<string | null>(null);
  readonly highlightedTargets = input<Set<string>>(new Set());
  readonly retreatPendingBenchIndex = input<number | null>(null);
  readonly actionMessage = input('');
  readonly canRetreat = input(false);
  readonly retreatBlockReason = input<string | null>(null);
  /** Razón por la que cada ataque está bloqueado (paralelo a myAttacks); null = usable. */
  readonly attackBlockReasons = input<(string | null)[]>([]);
  readonly ownPetPath = input<string | null>(null);
  readonly opponentPetPath = input<string | null>(null);
  readonly petAnimating = input(false);
  readonly pendingAction = input(false);

  // ── Outputs — espejan los handlers de GamePage ───────────────
  readonly selectCard = output<string>();
  readonly selectActive = output<void>();
  readonly selectBench = output<number>();
  readonly dropActive = output<string>();
  readonly dropBench = output<{ cardId: string; index: number }>();
  readonly attack = output<number>();
  readonly endTurn = output<void>();
  readonly confirmRetreat = output<void>();
  readonly cancelRetreat = output<void>();
  readonly useAbility = output<{ sourceBenchIndex: number; abilityName: string }>();
  readonly goToLobby = output<void>();
  readonly previewCard = output<string>();

  /** Whether the own active card is expanded into the in-card attack overlay. */
  readonly activeExpanded = signal(false);

  // ── Card hover preview (2-second delay, shown on left panel) ──
  readonly hoveredCardUrl = signal<string | null>(null);
  private hoverTimerId: ReturnType<typeof setTimeout> | null = null;

  // ── Hit feedback (floating damage number + shake) on the active slots ──
  /** Last seen (cardId, damageCounters) per active slot, to diff against on each render. */
  private lastOpponentActive: { cardId: string; damageCounters: number } | null = null;
  private lastOwnActive: { cardId: string; damageCounters: number } | null = null;
  readonly opponentHit = signal<number | null>(null);
  readonly ownHit = signal<number | null>(null);
  private opponentHitTimeout?: ReturnType<typeof setTimeout>;
  private ownHitTimeout?: ReturnType<typeof setTimeout>;

  // ── Pet emotes (own pet only, animated GLBs — today Mewtwo) ──
  readonly petEmote = signal<PetAnimationState>('idle');
  readonly emoteMenuOpen = signal(false);
  /** Opponent's emote, driven from WebSocket by GamePage so the rival's pet reacts in sync. */
  readonly opponentEmote = input<PetAnimationState>('idle');
  /** Emitted when the player triggers an emote, so GamePage can broadcast it over WS. */
  readonly emote = output<PetAnimationState>();
  /** True when the own pet has animation clips (greet/dance), i.e. it can emote. */
  readonly canEmote = computed(() => isAnimatedPetPath(this.ownPetPath()));
  /** True when the opponent's pet can show emotes (animated GLB). */
  readonly opponentCanEmote = computed(() => isAnimatedPetPath(this.opponentPetPath()));

  toggleEmoteMenu(): void {
    if (this.canEmote()) this.emoteMenuOpen.set(!this.emoteMenuOpen());
  }

  /** Plays a one-shot emote/dance locally, broadcasts it, then resets to idle for replay. */
  playEmote(state: PetAnimationState): void {
    this.petEmote.set(state);
    this.emoteMenuOpen.set(false);
    this.emote.emit(state);
    setTimeout(() => this.petEmote.set('idle'), 3500);
  }

  constructor() {
    // Auto-close the attack overlay when the turn ends or the active leaves play.
    effect(() => {
      if (this.activeExpanded() && (!this.isMyTurn() || !this.myView()?.active)) {
        this.activeExpanded.set(false);
      }
    });

    // Floating damage number + shake when an active Pokemon takes a hit.
    // damageCounters is in physical 10-HP counter units (matches remainingHp/hpPercent).
    effect(() => {
      this.detectHit(this.opponentView()?.active ?? null, 'opponent');
    });
    effect(() => {
      this.detectHit(this.myView()?.active ?? null, 'own');
    });
  }

  private detectHit(active: PokemonInPlayView | null, side: 'opponent' | 'own'): void {
    const last = side === 'opponent' ? this.lastOpponentActive : this.lastOwnActive;
    const cardId = active?.card?.id ?? null;

    if (!active || !cardId) {
      if (side === 'opponent') this.lastOpponentActive = null;
      else this.lastOwnActive = null;
      return;
    }

    const current = { cardId, damageCounters: active.damageCounters };
    if (side === 'opponent') this.lastOpponentActive = current;
    else this.lastOwnActive = current;

    // Same Pokemon as last render, and damage counters went up → it just got hit.
    if (last && last.cardId === cardId && current.damageCounters > last.damageCounters) {
      const amount = (current.damageCounters - last.damageCounters) * 10;
      const hitSignal = side === 'opponent' ? this.opponentHit : this.ownHit;
      hitSignal.set(amount);
      const existingTimeout = side === 'opponent' ? this.opponentHitTimeout : this.ownHitTimeout;
      if (existingTimeout) clearTimeout(existingTimeout);
      const timeout = setTimeout(() => hitSignal.set(null), 900);
      if (side === 'opponent') this.opponentHitTimeout = timeout;
      else this.ownHitTimeout = timeout;
    }
  }

  /**
   * Click on the own active slot. If a hand card is pending (energy/play/evolve), defer to GamePage.
   * Otherwise, on our turn, open the in-card attack overlay; if it's not our turn, fall back to
   * GamePage (which opens the card preview).
   */
  onActiveClick(): void {
    if (this.selectedCardId() || this.retreatPendingBenchIndex() !== null) {
      this.selectActive.emit();
      return;
    }
    if (this.isMyTurn() && this.myView()?.active) {
      this.activeExpanded.set(true);
      return;
    }
    this.selectActive.emit();
  }

  closeActive(): void {
    this.activeExpanded.set(false);
  }

  onAttackFromCard(index: number): void {
    this.attack.emit(index);
    this.activeExpanded.set(false);
  }

  /**
   * Expands a Pokémon's attached energies into per-unit type labels for orb rendering:
   * Double Colorless → 2 Colorless, Rainbow → wildcard, others → their element type.
   */
  attachedEnergyTypes(p: PokemonInPlayView | null | undefined): string[] {
    if (!p?.attachedEnergies?.length) return [];
    const types: string[] = [];
    for (const e of p.attachedEnergies) {
      const name = e.name ?? '';
      if (name === 'Double Colorless Energy') {
        types.push('Colorless', 'Colorless');
      } else if (name === 'Rainbow Energy') {
        types.push('Rainbow');
      } else {
        types.push(extractType(name));
      }
    }
    return types;
  }

  // Whether own active is confused
  readonly activeIsConfused = computed(
    () => this.myView()?.active?.statusConditions.exclusiveCondition === 'CONFUSED',
  );

  // ── Tema del tablero según el tipo del activo propio ─────────
  readonly boardTheme = computed<BoardTheme>(() => {
    const raw = this.myView()?.active?.card.types?.[0]?.toLowerCase() ?? '';
    return TYPE_TO_THEME[raw] ?? 'neutral';
  });

  // ── Bancas: hasta 5 slots, completando con vacíos ─────────────
  readonly opponentBenchSlots = computed(() => this.benchSlots(this.opponentView()));
  readonly myBenchSlots = computed(() => this.benchSlots(this.myView()));

  private benchSlots(player: PlayerView | null): (PokemonInPlayView | null)[] {
    const bench = player?.bench ?? [];
    const slots: (PokemonInPlayView | null)[] = [...bench];
    while (slots.length < 5) slots.push(null);
    return slots.slice(0, 5);
  }

  // ── Descarte: última carta o null (slot vacío) ────────────────
  readonly opponentDiscardTop = computed(() => {
    const pile = this.opponentView()?.discardPile ?? [];
    return pile.length > 0 ? pile[pile.length - 1] : null;
  });

  readonly myDiscardTop = computed(() => {
    const pile = this.myView()?.discardPile ?? [];
    return pile.length > 0 ? pile[pile.length - 1] : null;
  });

  readonly myLostZoneCount = computed(() => this.myView()?.lostZone?.length ?? 0);
  readonly opponentLostZoneCount = computed(() => this.opponentView()?.lostZone?.length ?? 0);
  readonly myLostZoneTop = computed(() => this.myView()?.lostZone?.at(-1) ?? null);
  readonly opponentLostZoneTop = computed(() => this.opponentView()?.lostZone?.at(-1) ?? null);

  // ── Ataques del activo propio (solo si es mi turno) ───────────
  readonly myAttacks = computed<Attack[]>(() => this.myView()?.active?.card.attacks ?? []);

  readonly myAbilities = computed(() => {
    const me = this.myView();
    const entries: { sourceBenchIndex: number; name: string; text: string; pokemonName: string }[] =
      [];
    if (me?.active?.card.abilities?.length) {
      for (const ab of me.active.card.abilities) {
        entries.push({
          sourceBenchIndex: -1,
          name: ab.name,
          text: ab.text,
          pokemonName: me.active.card.name,
        });
      }
    }
    me?.bench.forEach((bp, i) => {
      for (const ab of bp.card.abilities ?? []) {
        entries.push({
          sourceBenchIndex: i,
          name: ab.name,
          text: ab.text,
          pokemonName: bp.card.name,
        });
      }
    });
    return entries;
  });

  // ── Helpers de plantilla ───────────────────────────────────────

  costOrbClass(type: string): string {
    const map: Record<string, string> = {
      Fire: 'pb-orb--fire',
      Water: 'pb-orb--water',
      Grass: 'pb-orb--grass',
      Lightning: 'pb-orb--lightning',
      Psychic: 'pb-orb--psychic',
      Fighting: 'pb-orb--fighting',
      Darkness: 'pb-orb--darkness',
      Metal: 'pb-orb--metal',
      Fairy: 'pb-orb--fairy',
      Dragon: 'pb-orb--dragon',
      Colorless: 'pb-orb--colorless',
      Rainbow: 'pb-orb--rainbow',
    };
    return map[type] ?? 'pb-orb--colorless';
  }

  range(n: number): number[] {
    return Array.from({ length: Math.max(0, n) }, (_, i) => i);
  }

  remainingHp(p: PokemonInPlayView | null): number {
    if (!p || p.hp === null) return 0;
    return Math.max(0, p.hp - p.damageCounters * 10);
  }

  hpPercent(p: PokemonInPlayView | null): number {
    if (!p || p.hp === null || p.hp === 0) return 0;
    return Math.max(0, Math.round(((p.hp - p.damageCounters * 10) / p.hp) * 100));
  }

  hasStatus(p: PokemonInPlayView | null): boolean {
    if (!p) return false;
    const sc = p.statusConditions;
    return sc.burned || sc.poisoned || sc.exclusiveCondition !== null;
  }

  statusLabel(p: PokemonInPlayView | null): string {
    if (!p) return '';
    const labels: string[] = [];
    if (p.statusConditions.burned) labels.push('QUEMADO');
    if (p.statusConditions.poisoned) labels.push('ENVENENADO');
    switch (p.statusConditions.exclusiveCondition) {
      case 'ASLEEP':
        labels.push('DORMIDO');
        break;
      case 'CONFUSED':
        labels.push('CONFUNDIDO');
        break;
      case 'PARALYZED':
        labels.push('PARALIZADO');
        break;
    }
    return labels.join(' / ');
  }

  attackReason(index: number): string | null {
    return this.attackBlockReasons()[index] ?? null;
  }

  /** Cost units of an attack that the active's attached energies can't yet pay (for orb hints). */
  missingCostUnits(atk: Attack): string[] {
    return unmetCostUnits(this.myView()?.active?.attachedEnergies, atk.cost);
  }
  statusRotationClass(p: PokemonInPlayView | null | undefined): string {
    const cond = p?.statusConditions.exclusiveCondition;
    if (cond === 'ASLEEP' || cond === 'PARALYZED') return 'pb-pokemon--rotated-90';
    if (cond === 'CONFUSED') return 'pb-pokemon--rotated-180';
    return '';
  }

  weaknessLabel(p: PokemonInPlayView | null | undefined): string {
    if (!p?.card.weaknesses?.length) return '';
    return p.card.weaknesses.map((w) => `${w.type} ×${w.value}`).join(', ');
  }

  resistanceLabel(p: PokemonInPlayView | null | undefined): string {
    if (!p?.card.resistances?.length) return '';
    return p.card.resistances.map((r) => `${r.type} ${r.value}`).join(', ');
  }

  isHighlighted(key: string): boolean {
    return this.highlightedTargets().has(key);
  }

  handCardDimReason(card: Card): string | null {
    const me = this.myView();
    const flags = me?.turnFlags;
    if (!flags) return null;
    if (
      me?.firstPlayer &&
      !flags.hasPlayedFirstTurn &&
      card.supertype === 'Trainer' &&
      card.subtypes?.includes('Supporter')
    ) {
      return 'No podés jugar Supporter en tu primer turno';
    }
    if (
      flags.usedSupporterThisTurn &&
      card.supertype === 'Trainer' &&
      card.subtypes?.includes('Supporter')
    ) {
      return 'Ya jugaste un Supporter este turno';
    }
    if (flags.attachedEnergyThisTurn && card.supertype === 'Energy') {
      return 'Ya adjuntaste una Energía este turno';
    }
    return null;
  }

  readonly isFirstTurnAttackBlocked = computed(() => {
    const me = this.myView();
    return !!me?.firstPlayer && !me.turnFlags?.hasPlayedFirstTurn;
  });

  // ── Drag & drop ─────────────────────────────────────────────

  onDragOver(event: DragEvent): void {
    event.preventDefault();
  }

  onDropOnActive(event: DragEvent): void {
    event.preventDefault();
    const cardId = event.dataTransfer?.getData('text/plain');
    if (cardId) this.dropActive.emit(cardId);
  }

  onDropOnBench(event: DragEvent, index: number): void {
    event.preventDefault();
    const cardId = event.dataTransfer?.getData('text/plain');
    if (cardId) this.dropBench.emit({ cardId, index });
  }

  onHandDragStart(event: DragEvent, cardId: string): void {
    event.dataTransfer?.setData('text/plain', cardId);
  }

  onUseAbility(sourceBenchIndex: number, abilityName: string): void {
    this.useAbility.emit({ sourceBenchIndex, abilityName });
  }

  onCardHoverStart(url: string | null): void {
    if (!url) return;
    this.clearHoverTimer();
    this.hoverTimerId = setTimeout(() => this.hoveredCardUrl.set(url), 2000);
  }

  onCardHoverEnd(): void {
    this.clearHoverTimer();
    this.hoveredCardUrl.set(null);
  }

  private clearHoverTimer(): void {
    if (this.hoverTimerId !== null) {
      clearTimeout(this.hoverTimerId);
      this.hoverTimerId = null;
    }
  }

  ngOnDestroy(): void {
    this.clearHoverTimer();
  }
}
