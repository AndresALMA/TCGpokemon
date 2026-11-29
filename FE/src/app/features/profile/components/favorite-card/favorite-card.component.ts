import { Component, ChangeDetectionStrategy, input } from '@angular/core';
import { BackendCard } from '../../../../core/services/card.service';

@Component({
  selector: 'app-favorite-card',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: [`
    .fav-card-container {
      border: 1px solid rgba(var(--theme-color-rgb), 0.2);
      background: linear-gradient(180deg, rgba(15, 23, 42, 0.4), rgba(8, 8, 12, 0.95));
      box-shadow: 0 10px 30px rgba(var(--theme-color-rgb), 0.06), inset 0 1px 1px rgba(255, 255, 255, 0.05);
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    }

    .fav-card-container:hover {
      border-color: rgba(var(--theme-color-rgb), 0.55);
      box-shadow: 0 0 25px rgba(var(--theme-color-rgb), 0.18);
      transform: translateY(-3.5px);
    }

    /* Temas Elementales para el borde y sombras */
    .theme-fire { --theme-color-rgb: 239, 68, 68; }
    .theme-water { --theme-color-rgb: 59, 130, 246; }
    .theme-grass { --theme-color-rgb: 16, 185, 129; }
    .theme-electric { --theme-color-rgb: 234, 179, 8; }
    .theme-psychic { --theme-color-rgb: 168, 85, 247; }
    .theme-dragon { --theme-color-rgb: 197, 160, 89; }
    .theme-metal { --theme-color-rgb: 148, 163, 184; }
    .theme-dark { --theme-color-rgb: 63, 63, 70; }

    /* Imagen con proporción TCG */
    .tcg-img-wrapper {
      position: relative;
      width: 125px;
      aspect-ratio: 2.5 / 3.5;
      border-radius: 12px;
      overflow: hidden;
      border: 2px solid rgba(var(--theme-color-rgb), 0.25);
      box-shadow: 0 8px 20px rgba(0, 0, 0, 0.6);
      transition: all 0.3s ease;
    }

    .fav-card-container:hover .tcg-img-wrapper {
      transform: scale(1.05);
      border-color: rgba(var(--theme-color-rgb), 0.75);
      box-shadow: 0 12px 28px rgba(0, 0, 0, 0.75), 0 0 15px rgba(var(--theme-color-rgb), 0.4);
    }

    /* Brillo shimmer holográfico */
    .tcg-img-wrapper::before {
      content: '';
      position: absolute;
      top: -50%;
      left: -60%;
      width: 30%;
      height: 200%;
      background: linear-gradient(
        to right,
        rgba(255, 255, 255, 0) 0%,
        rgba(255, 255, 255, 0.45) 50%,
        rgba(255, 255, 255, 0) 100%
      );
      transform: rotate(25deg);
      pointer-events: none;
      z-index: 5;
      opacity: 0;
    }

    .fav-card-container:hover .tcg-img-wrapper::before {
      animation: shine-sweep 0.9s cubic-bezier(0.25, 1, 0.5, 1);
      opacity: 1;
    }

    @keyframes shine-sweep {
      0% { left: -60%; }
      100% { left: 140%; }
    }
  `],
  template: `
    <div class="fav-card-container theme-{{ activeTheme() }} rounded-2xl p-6 flex flex-col items-center justify-between h-full text-center">
      <div class="w-full flex items-center justify-between border-b border-white/5 pb-2 mb-4">
        <h4 class="font-heading text-xs font-700 text-slate-400 uppercase tracking-widest flex items-center gap-1.5">
          <i class="fi fi-rr-heart text-red-500 text-sm"></i>
          Carta Preferida
        </h4>
        <span class="rounded bg-white/5 px-2 py-0.5 font-mono text-[8px] text-slate-500 uppercase">
          Automática
        </span>
      </div>

      <div class="flex-1 flex flex-col items-center justify-center gap-4">
        @if (favoriteCardDetails(); as card) {
          <!-- Imagen de la carta exhibida -->
          <div class="tcg-img-wrapper">
            <img [src]="card.imageUrl" [alt]="card.name" class="w-full h-full object-cover" />
          </div>

          <!-- Detalles del Pokémon -->
          <div class="space-y-1">
            <h4 class="font-heading text-sm font-800 text-white truncate max-w-[220px]">
              {{ card.name }}
            </h4>
            <p class="text-[11px] text-slate-400 truncate max-w-[200px] font-body">
              Artista: {{ card.artist || 'Desconocido' }}
            </p>
            <div class="flex items-center justify-center gap-1.5 pt-1.5 flex-wrap">
              <span class="rounded bg-slate-950/60 border border-white/5 px-2 py-0.5 font-mono text-[9px] text-slate-400 uppercase">
                {{ card.rarity || 'Común' }}
              </span>
              <span class="rounded bg-slate-950/60 border border-white/5 px-2 py-0.5 font-mono text-[9px] text-slate-400 uppercase">
                {{ card.setName }}
              </span>
            </div>
          </div>
        } @else {
          <!-- Estado vacío -->
          <div class="w-[90px] aspect-[2.5/3.5] rounded-xl border border-dashed border-slate-700/60 bg-slate-950/20 flex flex-col items-center justify-center text-center p-2">
            <i class="fi fi-rr-playing-cards text-xl text-slate-650 mb-1"></i>
            <span class="text-[8px] text-slate-500 font-mono">Sin cartas</span>
          </div>
          <div class="space-y-1 mt-2">
            <h4 class="font-heading text-xs font-700 text-slate-450">Sin favoritos</h4>
            <p class="text-[9.5px] text-slate-500 font-body leading-relaxed max-w-[200px]">
              Crea mazos con tus cartas para calcular tu Pokémon preferido.
            </p>
          </div>
        }
      </div>
    </div>
  `,
})
export class FavoriteCardComponent {
  readonly favoriteCardDetails = input<BackendCard | null>(null);
  readonly activeTheme = input.required<string>();
}
