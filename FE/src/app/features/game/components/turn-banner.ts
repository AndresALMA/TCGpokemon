import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

@Component({
  selector: 'app-turn-banner',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div data-testid="turn-banner" class="turn-overlay" [class.is-player-turn]="isMyTurn()">
      <span data-testid="turn-dot"></span>
      @if (isMyTurn()) {
        Tu turno — Turno {{ turn() }} | {{ turnPhase() }}
      } @else {
        Turno de {{ currentPlayerName() }} — Turno {{ turn() }} | {{ turnPhase() }}
      }
    </div>
  `,
})
export class TurnBannerComponent {
  readonly currentPlayerId = input.required<string>();
  readonly viewerId = input.required<string>();
  readonly turn = input.required<number>();
  readonly turnPhase = input.required<string>();
  readonly player1Id = input<string>('p1');
  readonly player1Name = input.required<string>();
  readonly player2Name = input.required<string>();

  protected readonly isMyTurn = computed(() => this.currentPlayerId() === this.viewerId());

  protected readonly currentPlayerName = computed(() =>
    this.currentPlayerId() === this.player1Id() ? this.player1Name() : this.player2Name(),
  );
}
