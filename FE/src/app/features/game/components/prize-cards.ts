import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
  selector: 'app-prize-cards',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="prize-console">
      <p>Premios</p>
      <div class="prize-grid">
        @for (i of [0,1,2,3,4,5]; track i) {
          <div data-testid="prize-slot" class="prize-slot" [class.is-filled]="i < prizeCount()">
            @if (i < prizeCount()) {
              <div data-testid="prize-filled">
                <span>?</span>
              </div>
            } @else {
              <div data-testid="prize-empty"></div>
            }
          </div>
        }
      </div>
      <strong>{{ prizeCount() }}/6</strong>
    </div>
  `,
})
export class PrizeCardsComponent {
  readonly prizeCount = input<number>(0);
}
