import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { Card } from '../../../shared/models/game.model';
import { CardTiltDirective } from '../../../shared/directives/card-tilt.directive';

/**
 * Component representing the cards in a player's hand.
 * Supports rendering actual cards with images/drag-start events for the viewer,
 * and card back proxies (quantity-only representation) for the opponent.
 */
@Component({
  selector: 'app-hand',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CardTiltDirective],
  template: `
    <div class="game-hand">
      @if (isOpponent()) {
        <div class="opponent-hand-track">
          <span>{{ opponentCardCount() }} cartas</span>
          @for (cardBack of cardBacks(); track cardBack) {
            <div
              data-testid="card-back"
              class="game-card-back"
              title="Carta del oponente"
            ></div>
          }
        </div>
      } @else if (!cards() || cards()!.length === 0) {
        <p class="empty-hand">Sin cartas</p>
      } @else {
        <div class="hand-track">
          @for (card of cards()!; track $index) {
            <button
              type="button"
              data-testid="hand-card"
              class="hand-card"
              cardTilt
              [class.is-selected]="selectedCardId() === card.id"
              (click)="selectCard.emit(card.id)"
              draggable="false"
              (dragstart)="onDragStart($event, card.id)"
            >
              @if (card.imageUrl) {
                <img [src]="card.imageUrl" [alt]="card.name" loading="lazy" draggable="false" />
              } @else {
                <div class="hand-card-fallback">
                  {{ card.name }}
                </div>
              }
              <p>{{ card.name }}</p>
            </button>
          }
        </div>
      }
    </div>
  `,
})
export class HandComponent {
  /** The visible list of card details in the player's own hand. */
  readonly cards = input<Card[] | null>(null);

  /** Fallback card count when details are secured/hidden (e.g. for opponent's hand). */
  readonly handCount = input(0);

  /** Flag indicating if this hand belongs to the opponent (hides face-up details). */
  readonly isOpponent = input(false);

  /** The ID of the currently selected card in the player's hand. */
  readonly selectedCardId = input<string | null>(null);

  /** Event emitted when a hand card is clicked. */
  readonly selectCard = output<string>();

  /** Computed total number of cards in this hand. */
  protected readonly opponentCardCount = computed(() => this.cards()?.length ?? this.handCount());

  /** Helper computed array to generate card backs list. */
  protected readonly cardBacks = computed(() =>
    Array.from({ length: this.opponentCardCount() }, (_, index) => index),
  );

  /**
   * Sets transfer data on HTML5 DragStart events for cards in play.
   *
   * @param event  the dragstart mouse event
   * @param cardId the ID of the dragged card
   */
  protected onDragStart(event: DragEvent, cardId: string): void {
    event.dataTransfer?.setData('text/plain', cardId);
  }
}
