import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  input,
  output,
  signal,
} from '@angular/core';
import type { BackendCard } from '../../../core/services/card.service';
import { PendingDecision } from '../../../shared/models/game.model';
import { CardTiltDirective } from '../../../shared/directives/card-tilt.directive';

const TITLES: Partial<Record<string, string>> = {
  SEARCH_POKEMON: 'Buscar un Pokémon en el mazo',
  SEARCH_SUPPORTER: 'Buscar un Supporter en el mazo',
  SEARCH_DECK_ANY_CARD: 'Buscar una carta en el mazo',
  SEARCH_STAGE2_TO_BENCH: 'Elegir Pokémon Etapa 2 para la Banca',
  EVOLVE_FROM_DECK: 'Evolucionar desde el mazo',
  REVIVE_POKEMON: 'Revivir un Pokémon del descarte',
  GRABBER_TO_BOTTOM: 'Elegí la carta a enviar al fondo',
  ATTACH_FROM_DISCARD_TO_BENCH: 'Adjuntar energía del descarte',
  REORDER_TOP_DECK: 'Ordenar las cartas superiores del mazo',
  OPPONENT_TOP_REVEAL: 'Carta revelada del mazo rival',
  ERIKA_INVITATION: 'Invitación de Erika — elige Pokémon Planta',
  CHOOSE_PRIZE_CARD: 'Elegir carta(s) de premio',
  PEEK_PRIZE: 'Mirar una carta de premio',
  REVEAL_PRIZE: 'Revelar una carta de premio',
  SWAP_PRIZE: 'Intercambiar carta de premio',
  PLAY_FROM_PRIZE: 'Jugar Pokémon desde la zona de premios',
  CHOOSE_BENCH_DISCARD: 'Elegir Pokémon de banca para descartar',
};

@Component({
  selector: 'app-decision-modal',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CardTiltDirective],
  styles: [`
    .dm-modal {
      background: rgba(10,10,20,0.96);
      border: 1px solid rgba(255,255,255,0.12);
      border-radius: 12px;
      padding: 24px;
      max-width: 540px;
      width: 90vw;
      max-height: 80vh;
      overflow-y: auto;
      display: flex;
      flex-direction: column;
      gap: 16px;
    }
    .dm-kicker {
      font-size: 0.65rem;
      font-weight: 700;
      letter-spacing: 0.12em;
      color: var(--od-gold, #c9a84c);
      text-transform: uppercase;
    }
    .dm-title {
      font-size: 1.1rem;
      font-weight: 700;
      color: #fff;
      margin: 0;
    }
    .dm-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(90px, 1fr));
      gap: 8px;
    }
    .dm-card-btn {
      position: relative;
      border: 2px solid transparent;
      border-radius: 8px;
      background: rgba(255,255,255,0.05);
      cursor: pointer;
      padding: 0;
      overflow: hidden;
      transition: border-color 0.15s;
      display: flex;
      flex-direction: column;
      align-items: center;
    }
    .dm-card-btn:hover { border-color: rgba(255,255,255,0.3); }
    .dm-card-btn.is-selected { border-color: var(--od-gold, #c9a84c); }
    .dm-card-btn img { width: 100%; aspect-ratio: 245/342; object-fit: cover; border-radius: 6px; }
    .dm-card-fallback { width: 100%; aspect-ratio: 245/342; display: flex; align-items: center; justify-content: center; font-size: 0.65rem; color: rgba(255,255,255,0.5); padding: 4px; text-align: center; }
    .dm-card-name { font-size: 0.6rem; color: rgba(255,255,255,0.6); padding: 2px 4px 4px; text-align: center; }
    .dm-check { position: absolute; top: 4px; right: 4px; background: var(--od-gold, #c9a84c); color: #000; border-radius: 50%; width: 18px; height: 18px; display: flex; align-items: center; justify-content: center; font-size: 0.65rem; font-weight: 700; }
    .dm-order-badge { position: absolute; top: 4px; left: 4px; background: rgba(0,0,0,0.8); color: #fff; border-radius: 50%; width: 20px; height: 20px; display: flex; align-items: center; justify-content: center; font-size: 0.7rem; font-weight: 700; }
    .dm-bench-list { display: flex; flex-direction: column; gap: 8px; }
    .dm-bench-btn { background: rgba(255,255,255,0.07); border: 1px solid rgba(255,255,255,0.15); border-radius: 8px; padding: 10px 16px; color: #fff; font-size: 0.9rem; cursor: pointer; text-align: left; transition: background 0.15s; }
    .dm-bench-btn:hover { background: rgba(255,255,255,0.12); }
    .dm-reveal-card { max-width: 200px; border-radius: 8px; margin: 0 auto; display: block; }
    .dm-reveal-fallback { text-align: center; padding: 16px; color: rgba(255,255,255,0.6); }
    .dm-actions { display: flex; gap: 8px; justify-content: flex-end; flex-wrap: wrap; }
    .dm-btn-confirm { background: var(--od-gold, #c9a84c); color: #000; border: none; border-radius: 6px; padding: 8px 18px; font-weight: 700; cursor: pointer; font-size: 0.85rem; }
    .dm-btn-confirm:disabled { opacity: 0.4; cursor: not-allowed; }
    .dm-btn-skip { background: transparent; border: 1px solid rgba(255,255,255,0.25); color: rgba(255,255,255,0.6); border-radius: 6px; padding: 8px 14px; cursor: pointer; font-size: 0.85rem; }
    .dm-btn-skip:hover { border-color: rgba(255,255,255,0.5); color: #fff; }
    .dm-prize-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(80px, 1fr)); gap: 8px; }
    .dm-prize-slot { position: relative; border: 2px solid transparent; border-radius: 8px; background: rgba(255,255,255,0.05); cursor: pointer; padding: 0; overflow: hidden; transition: border-color 0.15s; }
    .dm-prize-slot:hover { border-color: rgba(255,255,255,0.3); }
    .dm-prize-slot.is-selected { border-color: var(--od-gold, #c9a84c); }
    .dm-prize-back { width: 100%; aspect-ratio: 245/342; object-fit: cover; border-radius: 6px; }
    .dm-prize-label { font-size: 0.6rem; color: rgba(255,255,255,0.5); text-align: center; padding: 2px 4px 4px; }
  `],
  template: `
    <div class="dm-modal">
      <span class="dm-kicker">DECISIÓN</span>
      <h2 class="dm-title">{{ title() }}</h2>

      <!-- OPPONENT_TOP_REVEAL: read-only display -->
      @if (isReadOnly()) {
        <div>
          @for (optId of (decision().options ?? []); track optId) {
            @if (cardMap().get(optId); as card) {
              @if (card.imageUrl) {
                <img class="dm-reveal-card" cardTilt [src]="card.imageUrl" [alt]="card.name" draggable="false" />
              } @else {
                <div class="dm-reveal-fallback">{{ card.name }}</div>
              }
            } @else {
              <div class="dm-reveal-fallback">{{ optId }}</div>
            }
          }
        </div>
        <div class="dm-actions">
          <button type="button" class="dm-btn-confirm" (click)="resolved.emit('ACK')">Entendido</button>
        </div>
      }

      <!-- CHOOSE_PRIZE_CARD: face-down card backs, multi-select up to maxSelections -->
      @else if (isPrizeSelection()) {
        <p style="font-size:0.8rem;color:rgba(255,255,255,0.6)">
          Seleccioná {{ decision().minSelections ?? 1 }} carta(s) de premio
        </p>
        <div class="dm-prize-grid">
          @for (optId of (decision().options ?? []); track optId) {
            @let sel = selected().has(optId);
            <button
              type="button"
              class="dm-prize-slot"
              [class.is-selected]="sel"
              (click)="toggleSelected(optId)"
            >
              <img
                class="dm-prize-back"
                src="assets/card-back.png"
                alt="Premio"
                draggable="false"
              />
              <div class="dm-prize-label">Premio {{ parsePrizeIndex(optId) + 1 }}</div>
              @if (sel) {
                <span class="dm-check">✓</span>
              }
            </button>
          }
        </div>
        <div class="dm-actions">
          <button type="button" class="dm-btn-confirm" [disabled]="!canConfirmMulti()" (click)="confirmMulti()">
            Confirmar ({{ selected().size }}/{{ decision().minSelections ?? 1 }})
          </button>
        </div>
      }

      <!-- ATTACH_FROM_DISCARD_TO_BENCH phase 2: bench slot buttons -->
      @else if (isBenchTargetPhase()) {
        <div class="dm-bench-list">
          @for (optId of (decision().options ?? []); track optId) {
            @let idx = parseBenchIndex(optId);
            <button type="button" class="dm-bench-btn" (click)="resolved.emit(optId)">
              Banca #{{ idx + 1 }}
            </button>
          }
        </div>
        @if (decision().may) {
          <div class="dm-actions">
            <button type="button" class="dm-btn-skip" (click)="skip()">Omitir</button>
          </div>
        }
      }

      <!-- REORDER_TOP_DECK: click-to-order -->
      @else if (isReorder()) {
        <p style="font-size:0.8rem;color:rgba(255,255,255,0.6)">Hacé clic en las cartas en el orden que querés que queden arriba</p>
        <div class="dm-grid">
          @for (optId of (decision().options ?? []); track optId) {
            @let pos = orderPos(optId);
            <button
              type="button"
              class="dm-card-btn"
              cardTilt
              [class.is-selected]="pos > 0"
              (click)="toggleOrder(optId)"
            >
              @if (cardMap().get(optId); as card) {
                @if (card.imageUrl) {
                  <img [src]="card.imageUrl" [alt]="card.name" loading="lazy" draggable="false" />
                } @else {
                  <div class="dm-card-fallback">{{ card.name }}</div>
                }
                <span class="dm-card-name">{{ card.name }}</span>
              } @else {
                <div class="dm-card-fallback">{{ optId }}</div>
              }
              @if (pos > 0) {
                <span class="dm-order-badge">{{ pos }}</span>
              }
            </button>
          }
        </div>
        <div class="dm-actions">
          @if (decision().may) {
            <button type="button" class="dm-btn-skip" (click)="skip()">Omitir</button>
          }
          <button type="button" class="dm-btn-confirm" [disabled]="!reorderComplete()" (click)="confirmReorder()">
            Confirmar orden
          </button>
        </div>
      }

      <!-- CHOOSE_BENCH_DISCARD: select bench Pokémon to discard (multi-select by bench slot) -->
      @else if (isBenchDiscard()) {
        <p style="font-size:0.8rem;color:rgba(255,255,255,0.6)">
          Seleccioná {{ decision().minSelections ?? 1 }} Pokémon de banca para descartar
        </p>
        <div class="dm-bench-list">
          @for (optId of (decision().options ?? []); track optId) {
            @let idx = parseBenchIndex(optId);
            @let sel = selected().has(optId);
            <button
              type="button"
              class="dm-bench-btn"
              [class.is-selected]="sel"
              style="border-color: {{sel ? 'var(--od-gold,#c9a84c)' : 'rgba(255,255,255,0.15)'}}"
              (click)="toggleSelected(optId)"
            >
              Banca #{{ idx + 1 }}
              @if (sel) {
                <span style="margin-left:8px;color:var(--od-gold,#c9a84c);font-weight:700">✓</span>
              }
            </button>
          }
        </div>
        <div class="dm-actions">
          <button type="button" class="dm-btn-confirm" [disabled]="!canConfirmMulti()" (click)="confirmMulti()">
            Confirmar ({{ selected().size }}/{{ decision().minSelections ?? 1 }})
          </button>
        </div>
      }

      <!-- Multi-select (ERIKA_INVITATION and others with maxSelections > 1) -->
      @else if (isMultiSelect()) {
        <div class="dm-grid">
          @for (optId of (decision().options ?? []); track optId) {
            @let sel = selected().has(optId);
            <button
              type="button"
              class="dm-card-btn"
              cardTilt
              [class.is-selected]="sel"
              (click)="toggleSelected(optId)"
            >
              @if (cardMap().get(optId); as card) {
                @if (card.imageUrl) {
                  <img [src]="card.imageUrl" [alt]="card.name" loading="lazy" draggable="false" />
                } @else {
                  <div class="dm-card-fallback">{{ card.name }}</div>
                }
                <span class="dm-card-name">{{ card.name }}</span>
              } @else {
                <div class="dm-card-fallback">{{ optId }}</div>
              }
              @if (sel) {
                <span class="dm-check">✓</span>
              }
            </button>
          }
        </div>
        <div class="dm-actions">
          @if (decision().may) {
            <button type="button" class="dm-btn-skip" (click)="skip()">Omitir</button>
          }
          <button type="button" class="dm-btn-confirm" [disabled]="!canConfirmMulti()" (click)="confirmMulti()">
            Confirmar ({{ selected().size }}/{{ decision().maxSelections ?? 1 }})
          </button>
        </div>
      }

      <!-- Default: single-select card grid (covers all remaining search/evolve/revive/grabber types) -->
      @else {
        <div class="dm-grid">
          @for (optId of (decision().options ?? []); track optId) {
            <button type="button" class="dm-card-btn" cardTilt (click)="resolved.emit(optId)">
              @if (cardMap().get(optId); as card) {
                @if (card.imageUrl) {
                  <img [src]="card.imageUrl" [alt]="card.name" loading="lazy" draggable="false" />
                } @else {
                  <div class="dm-card-fallback">{{ card.name }}</div>
                }
                <span class="dm-card-name">{{ card.name }}</span>
              } @else {
                <div class="dm-card-fallback">{{ optId }}</div>
              }
            </button>
          }
        </div>
        @if (decision().options?.length === 0) {
          <p style="color:rgba(255,255,255,0.5);text-align:center">No hay opciones disponibles.</p>
        }
        @if (decision().may) {
          <div class="dm-actions">
            <button type="button" class="dm-btn-skip" (click)="skip()">Omitir</button>
          </div>
        }
      }
    </div>
  `,
})
export class DecisionModalComponent {
  readonly decision = input.required<PendingDecision>();
  readonly cardMap = input<ReadonlyMap<string, BackendCard>>(new Map());

  readonly resolved = output<string>();
  readonly resolvedMany = output<string[]>();

  protected readonly selected = signal<Set<string>>(new Set());
  protected readonly orderedIds = signal<string[]>([]);

  constructor() {
    // Reset selection/order state whenever the decision type changes so stale
    // state from a previous decision does not leak into the next one.
    effect(() => {
      this.decision().type;
      this.selected.set(new Set());
      this.orderedIds.set([]);
    }, { allowSignalWrites: true });
  }

  protected readonly title = computed(() => TITLES[this.decision().type] ?? 'Elegir una carta');
  protected readonly isReadOnly = computed(() => this.decision().type === 'OPPONENT_TOP_REVEAL');
  protected readonly isReorder = computed(() => this.decision().type === 'REORDER_TOP_DECK');
  protected readonly isPrizeSelection = computed(() => this.decision().type === 'CHOOSE_PRIZE_CARD');
  protected readonly isMultiSelect = computed(
    () => !this.isPrizeSelection() && (this.decision().maxSelections ?? 1) > 1
  );
  protected readonly isBenchTargetPhase = computed(() => {
    const opts = this.decision().options ?? [];
    return (
      this.decision().type === 'ATTACH_FROM_DISCARD_TO_BENCH' &&
      opts.length > 0 &&
      opts[0].startsWith('BENCH_')
    );
  });

  protected readonly isBenchDiscard = computed(
    () => this.decision().type === 'CHOOSE_BENCH_DISCARD'
  );

  parseBenchIndex(optId: string): number {
    return parseInt(optId.substring('BENCH_'.length), 10);
  }

  parsePrizeIndex(optId: string): number {
    return parseInt(optId.substring('PRIZE_'.length), 10);
  }

  protected toggleSelected(id: string): void {
    const max = this.decision().maxSelections ?? 1;
    const s = new Set(this.selected());
    if (s.has(id)) {
      s.delete(id);
    } else if (s.size < max) {
      s.add(id);
    }
    this.selected.set(s);
  }

  protected canConfirmMulti = computed(
    () => this.selected().size >= (this.decision().minSelections ?? 1)
  );

  protected confirmMulti(): void {
    this.resolvedMany.emit([...this.selected()]);
  }

  protected toggleOrder(id: string): void {
    const current = this.orderedIds();
    if (current.includes(id)) {
      this.orderedIds.set(current.filter(x => x !== id));
    } else {
      this.orderedIds.set([...current, id]);
    }
  }

  protected orderPos(id: string): number {
    return this.orderedIds().indexOf(id) + 1;
  }

  protected reorderComplete = computed(
    () => this.orderedIds().length === (this.decision().options?.length ?? 0)
  );

  protected confirmReorder(): void {
    this.resolvedMany.emit(this.orderedIds());
  }

  protected skip(): void {
    this.resolved.emit('SKIP');
  }
}
