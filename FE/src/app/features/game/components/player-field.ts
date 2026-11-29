import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { PlayerView } from '../../../shared/models/game.model';
import { PokemonSlotComponent } from './pokemon-slot';
import { HandComponent } from './hand';
import { DiscardPileComponent } from './discard-pile';
import { PrizeCardsComponent } from './prize-cards';

@Component({
  selector: 'app-player-field',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [PokemonSlotComponent, HandComponent, DiscardPileComponent, PrizeCardsComponent],
  template: `
    <div class="combatant-field" [class.is-opponent]="isOpponent()" [class.is-player]="!isOpponent()">
      <aside class="combatant-hud">
        <div class="pilot-mark">
          <div class="pilot-avatar">
            {{ player().playerName[0]?.toUpperCase() ?? '?' }}
          </div>
          <div class="pilot-meta">
            <p>{{ player().playerName }}</p>
            <span>
              {{ isOpponent() ? 'Rival' : 'Vos' }}
            </span>
          </div>
        </div>

        <div class="resource-dials">
          <div class="resource-dial"><strong>{{ player().handCount }}</strong><span>Mano</span></div>
          <div class="resource-dial"><strong>{{ player().deckCount }}</strong><span>Deck</span></div>
        </div>
      </aside>

      <main class="field-playmat">
        <section class="active-zone">
          <span class="zone-label">Activo</span>
          <div class="active-pad">
            <app-pokemon-slot
              [pokemon]="player().active"
              [isActive]="true"
              [isOpponent]="isOpponent()"
              [highlighted]="highlightedSlots().has('active')"
              (select)="onSelectActive()"
              (dropCard)="onDropActive($event)"
            />
          </div>
        </section>

        <section class="bench-zone">
          <span class="zone-label">Banca {{ player().bench.length }}/5</span>
          <div class="bench-slots">
            @for (p of player().bench; track $index) {
              <app-pokemon-slot
                [pokemon]="p"
                [isActive]="false"
                [isOpponent]="isOpponent()"
                [highlighted]="highlightedSlots().has($index.toString())"
                (select)="onSelectBench($index)"
                (dropCard)="onDropBench($event, $index)"
              />
            }
            @for (i of emptyBenchSlots(); track i) {
              <app-pokemon-slot
                [pokemon]="null"
                [isActive]="false"
                [isOpponent]="isOpponent()"
                [highlighted]="highlightedSlots().has(i.toString())"
                (select)="onSelectBench(i)"
                (dropCard)="onDropBench($event, i)"
              />
            }
          </div>
        </section>

        @if (!isOpponent()) {
          <section class="hand-zone">
            <app-hand
              [cards]="player().hand"
              [handCount]="player().handCount"
              [isOpponent]="false"
              [selectedCardId]="selectedCardId()"
              (selectCard)="onSelectCard($event)"
            />
          </section>
        } @else {
          <section class="hand-zone hand-zone-opponent">
            <app-hand [handCount]="player().handCount" [isOpponent]="true" />
          </section>
        }
      </main>

      <aside class="field-stacks">
        <div class="deck-stack">
          <span>Deck</span>
          <strong>{{ player().deckCount }}</strong>
        </div>
        <app-prize-cards [prizeCount]="player().prizeCount" />
        <app-discard-pile
          [discardPile]="player().discardPile"
          [isExpanded]="discardExpanded()"
          (toggleExpand)="onToggleDiscard()"
        />
      </aside>
    </div>
  `,
})
export class PlayerFieldComponent {
  readonly player = input.required<PlayerView>();
  readonly isOpponent = input(false);
  readonly viewerId = input<string>('');
  readonly selectedCardId = input<string | null>(null);
  readonly highlightedSlots = input<Set<string>>(new Set());
  readonly selectActive = output<void>();
  readonly selectBench = output<number>();
  readonly selectCard = output<string>();
  readonly dropActive = output<string>();
  readonly dropBench = output<{ cardId: string; index: number }>();

  protected readonly emptyBenchSlots = computed<number[]>(() => {
    const count = this.player().bench.length;
    if (count >= 5) return [];
    return Array.from({ length: 5 - count }, (_, i) => count + i);
  });

  protected onSelectActive(): void {
    if (!this.isOpponent()) this.selectActive.emit();
  }

  protected onSelectBench(index: number): void {
    if (!this.isOpponent()) this.selectBench.emit(index);
  }

  protected onSelectCard(cardId: string): void {
    if (!this.isOpponent()) this.selectCard.emit(cardId);
  }

  protected onDropActive(cardId: string): void {
    if (!this.isOpponent()) this.dropActive.emit(cardId);
  }

  protected onDropBench(cardId: string, index: number): void {
    if (!this.isOpponent()) this.dropBench.emit({ cardId, index });
  }

  protected readonly discardExpanded = signal(false);

  protected onToggleDiscard(): void {
    this.discardExpanded.update((expanded) => !expanded);
  }
}
