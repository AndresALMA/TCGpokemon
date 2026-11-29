import { ChangeDetectionStrategy, Component, computed, effect, input, output, signal } from '@angular/core';
import { Card, PokemonInPlayView } from '../../../shared/models/game.model';
import { StatusBadgeComponent } from './status-badge';
import { CardTiltDirective } from '../../../shared/directives/card-tilt.directive';

@Component({
  selector: 'app-pokemon-slot',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [StatusBadgeComponent, CardTiltDirective],
  template: `
    <div
      data-testid="pokemon-slot"
      class="game-pokemon-slot"
      [class.is-active]="isActive()"
      [class.is-bench]="!isActive()"
      [class.is-empty]="pokemon() === null"
      [class.is-highlighted]="highlighted()"
      [class.is-opponent]="isOpponent()"
      (click)="select.emit()"
      (dragover)="onDragOver($event)"
      (drop)="onDrop($event)"
    >
      @if (pokemon(); as p) {
        <div class="pokemon-card-face">
          @if (p.card.imageUrl) {
            <img
              cardTilt
              [src]="p.card.imageUrl"
              [alt]="p.card.name"
              class="pokemon-art"
              [class]="cardRotation()"
              [class.animate-damage-flash]="flashing()"
              loading="lazy"
              draggable="false"
            />
          } @else {
            <div class="pokemon-art pokemon-art-empty">
              {{ p.card.name }}
            </div>
          }

          @if (p.attachedTool) {
            <span data-testid="attached-tool" class="tool-chip" [attr.title]="p.attachedTool.name">
              <i class="fi fi-rr-wrench"></i>
              {{ p.attachedTool.name }}
            </span>
          }
        </div>

        <p class="pokemon-name">{{ p.card.name }}</p>

        <div class="hp-console">
          <div class="hp-track">
            <div
              data-testid="hp-bar"
              class="hp-fill"
              [class.bg-green-500]="hpPercent() > 50"
              [class.bg-yellow-500]="hpPercent() <= 50 && hpPercent() >= 20"
              [class.bg-red-500]="hpPercent() < 20"
              [style.width.%]="hpPercent()"
            ></div>
          </div>
          <span>{{ remainingHp() }}/{{ p.hp }}</span>
        </div>

        @if (hasStatus()) {
          <div class="status-row">
            <app-status-badge [statusConditions]="p.statusConditions" />
          </div>
        }

        @if (p.attachedEnergies.length > 0) {
          <div class="energy-row">
            @for (e of p.attachedEnergies; track $index) {
              <span
                data-testid="attached-energy"
                class="energy-orb {{ getEnergyTypeClass(e) }}"
                [attr.title]="e.name"
              ></span>
            }
          </div>
        }
      } @else {
        <div class="empty-slot-mark">
          <span>+</span>
        </div>
      }
    </div>
  `,
})
export class PokemonSlotComponent {
  readonly pokemon = input<PokemonInPlayView | null>(null);
  readonly isActive = input(false);
  readonly isOpponent = input(false);
  readonly highlighted = input(false);
  readonly select = output<void>();
  readonly dropCard = output<string>();

  protected readonly flashing = signal(false);

  constructor() {
    effect(() => {
      const p = this.pokemon();
      if (p && p.damageCounters > 0) {
        this.flashing.set(true);
        setTimeout(() => this.flashing.set(false), 550);
      }
    });
  }

  protected readonly remainingHp = computed(() => {
    const p = this.pokemon();
    if (!p || p.hp === null) return 0;
    return Math.max(0, p.hp - p.damageCounters * 10);
  });

  protected readonly hpPercent = computed(() => {
    const p = this.pokemon();
    if (!p || p.hp === null || p.hp === 0) return 0;
    return Math.max(0, Math.round(((p.hp - p.damageCounters * 10) / p.hp) * 100));
  });

  protected readonly cardRotation = computed(() => {
    const p = this.pokemon();
    if (!p) return '';
    switch (p.statusConditions.exclusiveCondition) {
      case 'ASLEEP':
        return 'rotate-90';
      case 'CONFUSED':
        return 'rotate-180';
      case 'PARALYZED':
        return '-rotate-90';
      default:
        return '';
    }
  });

  protected readonly hasStatus = computed(() => {
    const p = this.pokemon();
    if (!p) return false;
    const sc = p.statusConditions;
    return sc.burned || sc.poisoned || sc.exclusiveCondition !== null;
  });

  protected onDragOver(event: DragEvent): void {
    event.preventDefault();
  }

  protected onDrop(event: DragEvent): void {
    event.preventDefault();
    const cardId = event.dataTransfer?.getData('text/plain');
    if (cardId) {
      this.dropCard.emit(cardId);
    }
  }

  protected getEnergyTypeClass(card: Card): string {
    const name = card.name?.toLowerCase() ?? '';
    if (name.includes('grass')) return 'energy-grass';
    if (name.includes('fire')) return 'energy-fire';
    if (name.includes('water')) return 'energy-water';
    if (name.includes('lightning')) return 'energy-lightning';
    if (name.includes('psychic')) return 'energy-psychic';
    if (name.includes('fighting')) return 'energy-fighting';
    if (name.includes('darkness')) return 'energy-darkness';
    if (name.includes('metal')) return 'energy-metal';
    if (name.includes('fairy')) return 'energy-fairy';
    if (name.includes('dragon')) return 'energy-dragon';
    if (name.includes('rainbow')) return 'energy-rainbow';
    if (name.includes('double colorless') || name.includes('colorless')) return 'energy-colorless';
    return 'energy-unknown';
  }
}
