import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { CardService, BackendCard } from '../../../../core/services/card.service';
import { CardTiltDirective } from '../../../../shared/directives/card-tilt.directive';

@Component({
  selector: 'app-battle-scene',
  templateUrl: './battle-scene.html',
  styleUrl: './battle-scene.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  standalone: true,
  imports: [CardTiltDirective],
})
export class BattleScene {
  private cardService = inject(CardService);

  readonly pokemon1 = signal<BackendCard | null>(null);
  readonly pokemon2 = signal<BackendCard | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');

  constructor() {
    this.loadBattleCards();
  }

  goBack(): void {
    window.history.back();
  }

  private loadBattleCards(): void {
    this.cardService.getAll({ type: 'Pokémon' }).subscribe({
      next: (cards) => {
        const pool = cards.filter((c) => c.hp && c.imageUrl);
        const shuffled = [...pool].sort(() => Math.random() - 0.5);
        this.pokemon1.set(shuffled[0] ?? null);
        this.pokemon2.set(shuffled[1] ?? null);
        this.loading.set(false);
      },
      error: (e: Error) => {
        this.error.set(e.message ?? 'No se pudo cargar las cartas.');
        this.loading.set(false);
      },
    });
  }
}
