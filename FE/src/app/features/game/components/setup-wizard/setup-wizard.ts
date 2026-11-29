import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { Card, PendingDecision, PlayerView } from '../../../../shared/models/game.model';
import { CardTiltDirective } from '../../../../shared/directives/card-tilt.directive';

/** PendingDecision types that drive the interactive setup / promotion wizard (post-C8 fidelity). */
const SETUP_DECISION_TYPES = new Set([
  'CHOOSE_FIRST_PLAYER',
  'CHOOSE_INITIAL_ACTIVE',
  'CHOOSE_INITIAL_BENCH',
  'CHOOSE_MULLIGAN_DRAWS',
  'CHOOSE_ACTIVE_PROMOTION',
]);

export function isSetupDecisionType(type: string | undefined | null): boolean {
  return !!type && SETUP_DECISION_TYPES.has(type);
}

@Component({
  selector: 'app-setup-wizard',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CardTiltDirective],
  templateUrl: './setup-wizard.html',
  styleUrl: './setup-wizard.css',
})
export class SetupWizardComponent {
  pendingDecision = input<PendingDecision | null>(null);
  viewerId = input<string>('');
  myView = input<PlayerView | null>(null);
  opponentName = input<string>('Rival');

  readonly resolve = output<string>();
  readonly currentAvailableIndex = signal(0);

  readonly isMine = computed(() => {
    const pd = this.pendingDecision();
    return !!pd && pd.playerId === this.viewerId();
  });

  /** Cards corresponding to the revealed options, for option types whose values are card ids. */
  readonly optionCards = computed<Map<string, Card>>(() => {
    const pd = this.pendingDecision();
    const hand = this.myView()?.hand ?? [];
    const map = new Map<string, Card>();
    if (!pd?.options) return map;
    for (const optionId of pd.options) {
      const card = hand.find((c) => c.id === optionId);
      if (card) map.set(optionId, card);
    }
    return map;
  });

  readonly availableBenchOptions = computed(() => {
    const decision = this.pendingDecision();
    if (decision?.type !== 'CHOOSE_INITIAL_BENCH') return [];
    return (decision.options ?? []).filter((optionId) => optionId !== 'DONE');
  });

  readonly normalizedAvailableIndex = computed(() => {
    const lastIndex = this.availableBenchOptions().length - 1;
    return Math.min(this.currentAvailableIndex(), Math.max(lastIndex, 0));
  });

  readonly currentAvailableOption = computed(
    () => this.availableBenchOptions()[this.normalizedAvailableIndex()] ?? null,
  );

  readonly currentAvailablePosition = computed(() =>
    this.availableBenchOptions().length === 0 ? 0 : this.normalizedAvailableIndex() + 1,
  );

  readonly canShowPreviousAvailable = computed(() => this.normalizedAvailableIndex() > 0);
  readonly canShowNextAvailable = computed(
    () => this.normalizedAvailableIndex() < this.availableBenchOptions().length - 1,
  );

  /** Mulligan draw count options, sorted numerically (DRAW_0, DRAW_1, ...). */
  readonly mulliganDrawOptions = computed<{ value: string; count: number }[]>(() => {
    const pd = this.pendingDecision();
    if (!pd?.options) return [];
    return pd.options
      .map((value) => ({ value, count: Number(value.replace('DRAW_', '')) }))
      .sort((a, b) => a.count - b.count);
  });

  benchCardForOption(optionId: string): Card | null {
    if (!optionId.startsWith('BENCH_')) return null;
    const index = Number(optionId.slice('BENCH_'.length));
    return this.myView()?.bench?.[index]?.card ?? null;
  }

  previousAvailableCard(): void {
    if (!this.canShowPreviousAvailable()) return;
    this.currentAvailableIndex.set(this.normalizedAvailableIndex() - 1);
  }

  nextAvailableCard(): void {
    if (!this.canShowNextAvailable()) return;
    this.currentAvailableIndex.set(this.normalizedAvailableIndex() + 1);
  }

  select(value: string): void {
    this.resolve.emit(value);
  }

  // ── Display helpers ──────────────────────────────────────

  titleFor(type: string | undefined): string {
    switch (type) {
      case 'CHOOSE_FIRST_PLAYER':
        return 'Lanzamiento de moneda';
      case 'CHOOSE_INITIAL_ACTIVE':
        return 'Elegí tu Pokémon Activo';
      case 'CHOOSE_INITIAL_BENCH':
        return 'Armá tu banca';
      case 'CHOOSE_MULLIGAN_DRAWS':
        return 'Robo por mulligan';
      case 'CHOOSE_ACTIVE_PROMOTION':
        return 'Pokémon fuera de combate';
      default:
        return '';
    }
  }

  waitingMessageFor(type: string | undefined): string {
    switch (type) {
      case 'CHOOSE_FIRST_PLAYER':
        return `${this.opponentName()} ganó el lanzamiento de moneda y está eligiendo quién juega primero...`;
      case 'CHOOSE_INITIAL_ACTIVE':
        return `${this.opponentName()} está eligiendo su Pokémon Activo...`;
      case 'CHOOSE_INITIAL_BENCH':
        return `${this.opponentName()} está armando su banca...`;
      case 'CHOOSE_MULLIGAN_DRAWS':
        return `${this.opponentName()} está decidiendo cuántas cartas robar...`;
      case 'CHOOSE_ACTIVE_PROMOTION':
        return `${this.opponentName()} está eligiendo su próximo Pokémon Activo...`;
      default:
        return 'Esperando a tu rival...';
    }
  }
}
