import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { Card } from '../../../shared/models/game.model';
import { CardTiltDirective } from '../../../shared/directives/card-tilt.directive';

@Component({
  selector: 'app-discard-pile',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CardTiltDirective],
  template: `
    <div class="discard-console">
      <button type="button" data-testid="discard-stack" class="discard-stack" (click)="toggleExpand.emit()">
        <div class="discard-stack-art">
          <div></div>
          <div>
            @if (discardPile().length > 0) {
              {{ discardPile()[discardPile().length - 1].name.slice(0, 6) }}...
            } @else {
              vacio
            }
          </div>
        </div>
        <div>
          <span>{{ discardPile().length }}</span>
          <p>Desc.</p>
        </div>
      </button>

      @if (isExpanded() && discardPile().length > 0) {
        <div data-testid="discard-overlay" class="discard-overlay">
          <div class="discard-overlay-head">
            <span>Descartes ({{ discardPile().length }})</span>
            <button type="button" data-testid="discard-close" (click)="toggleExpand.emit()">
              <i class="fi fi-rr-cross text-[9px] leading-none"></i>
            </button>
          </div>
          <div class="discard-list">
            @for (card of discardPile(); track $index) {
              <div class="discard-item">
                @if (card.imageUrl) {
                  <img [src]="card.imageUrl" [alt]="card.name" loading="lazy" cardTilt draggable="false" />
                } @else {
                  <div>{{ card.supertype.slice(0, 2) }}</div>
                }
                <span>{{ card.name }}</span>
              </div>
            }
          </div>
        </div>
      }
    </div>
  `,
})
export class DiscardPileComponent {
  readonly discardPile = input<Card[]>([]);
  readonly isExpanded = input(false);
  readonly toggleExpand = output<void>();
}
