import { Component, ChangeDetectionStrategy, input, signal } from '@angular/core';

@Component({
  selector: 'app-gym-badges',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: [`
    /* Vitrina de Medallas y Efecto Neón */
    .badges-vitrine {
      display: flex;
      justify-content: space-around;
      align-items: center;
      gap: 16px;
      padding: 16px 8px;
    }

    .badge-wrapper {
      position: relative;
      display: flex;
      flex-direction: column;
      align-items: center;
      cursor: pointer;
    }

    .badge-icon {
      width: 72px;
      height: 72px;
      border-radius: 50%;
      background: rgba(15, 23, 42, 0.6);
      border: 1px solid rgba(255, 255, 255, 0.05);
      display: flex;
      align-items: center;
      justify-content: center;
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
      position: relative;
      overflow: hidden; /* Important for shimmer */
    }

    /* Medalla desbloqueada con resplandor neón */
    .badge-icon.unlocked {
      border-color: rgba(var(--badge-glow-color-rgb), 0.3);
      color: var(--badge-glow-color);
      animation: idle-badge-glow 4s ease-in-out infinite alternate;
    }

    @keyframes idle-badge-glow {
      0% {
        box-shadow: 0 0 12px rgba(var(--badge-glow-color-rgb), 0.12),
                    inset 0 0 6px rgba(var(--badge-glow-color-rgb), 0.06);
      }
      100% {
        box-shadow: 0 0 22px rgba(var(--badge-glow-color-rgb), 0.28),
                    inset 0 0 10px rgba(var(--badge-glow-color-rgb), 0.15);
      }
    }

    .badge-icon.unlocked:hover {
      transform: scale(1.15) translateY(-2px);
      border-color: var(--badge-glow-color);
      box-shadow: 0 0 25px var(--badge-glow-color),
                  inset 0 0 12px rgba(var(--badge-glow-color-rgb), 0.25);
    }

    /* Shimmer holográfico premium */
    .badge-icon.unlocked::before {
      content: '';
      position: absolute;
      top: -50%;
      left: -60%;
      width: 30%;
      height: 200%;
      background: linear-gradient(
        to right,
        rgba(255, 255, 255, 0) 0%,
        rgba(255, 255, 255, 0.5) 50%,
        rgba(255, 255, 255, 0) 100%
      );
      transform: rotate(25deg);
      pointer-events: none;
      z-index: 5;
      opacity: 0;
    }

    .badge-wrapper:hover .badge-icon.unlocked::before {
      animation: shine-sweep 0.85s cubic-bezier(0.25, 1, 0.5, 1);
      opacity: 1;
    }

    @keyframes shine-sweep {
      0% {
        left: -60%;
      }
      100% {
        left: 140%;
      }
    }

    /* Medalla bloqueada */
    .badge-icon.locked {
      opacity: 0.25;
      filter: grayscale(100%) blur(0.5px);
      color: #475569;
    }

    .badge-icon.locked:hover {
      opacity: 0.4;
      transform: scale(1.05);
    }

    .lock-overlay {
      position: absolute;
      inset: 0;
      display: flex;
      align-items: center;
      justify-content: center;
      color: #64748b;
      font-size: 14px;
      text-shadow: 0 1px 3px rgba(0, 0, 0, 0.8);
      pointer-events: none;
    }

    /* Tooltip de Medalla TCG */
    .badge-tooltip {
      position: absolute;
      bottom: 85px;
      left: 50%;
      transform: translateX(-50%) translateY(8px);
      width: 225px;
      padding: 12px;
      border-radius: 12px;
      background: rgba(8, 8, 12, 0.96);
      border: 1px solid rgba(255, 255, 255, 0.12);
      box-shadow: 0 10px 25px rgba(0, 0, 0, 0.8), 0 0 10px rgba(var(--badge-glow-color-rgb), 0.12);
      z-index: 50;
      opacity: 0;
      pointer-events: none;
      visibility: hidden;
      transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
      backdrop-filter: blur(8px);
      text-align: left;
    }

    .badge-wrapper:hover .badge-tooltip {
      opacity: 1;
      visibility: visible;
      transform: translateX(-50%) translateY(0);
    }

    /* Triángulo indicador del tooltip */
    .badge-tooltip::after {
      content: '';
      position: absolute;
      top: 100%;
      left: 50%;
      transform: translateX(-50%);
      border-width: 6px;
      border-style: solid;
      border-color: rgba(8, 8, 12, 0.96) transparent transparent transparent;
    }

    /* Animación de Entrada Suave */
    @keyframes fadeInBadge {
      from {
        opacity: 0;
        transform: translateY(8px);
      }
      to {
        opacity: 1;
        transform: translateY(0);
      }
    }
    .animate-fade-in {
      animation: fadeInBadge 0.35s cubic-bezier(0.16, 1, 0.3, 1) forwards;
    }
  `],
  template: `
    <!-- Medallas de Gimnasio (Desplegable) -->
    <div class="space-y-4">
      <div class="flex items-center justify-between border-b border-white/5 pb-2">
        <h4 class="font-heading text-sm font-700 text-slate-200 flex items-center gap-1.5 text-left">
          <i class="fi fi-rr-trophy text-slate-400 text-xs"></i>
          Medallas de Gimnasio (Kanto)
        </h4>
        <button (click)="showAllBadges.set(!showAllBadges())"
          class="text-xs font-heading font-600 text-cyan-400 hover:text-cyan-300 transition-colors cursor-pointer bg-transparent border-none">
          {{ showAllBadges() ? 'Ver desbloqueadas' : 'Ver todas' }}
        </button>
      </div>

      <!-- Fila de Medallas Desbloqueadas (Por defecto) -->
      @if (!showAllBadges()) {
        <div class="flex flex-wrap gap-4 py-2 justify-start min-h-[72px]">
          @for (badge of badges(); track badge.id) {
            @if (badge.unlocked) {
              <div class="badge-wrapper group">
                <!-- Medalla con color de neón dinámico -->
                <div class="badge-icon unlocked w-14 h-14"
                  [style.--badge-glow-color]="badge.neonColor"
                  [style.--badge-glow-color-rgb]="badge.neonColorRgb || '203,213,225'"
                  [innerHTML]="badge.safeSvg">
                </div>
                
                <!-- Tooltip interactivo -->
                <div class="badge-tooltip" [style.--badge-glow-color-rgb]="badge.neonColorRgb || '203,213,225'">
                  <div class="flex items-center justify-between mb-1.5">
                    <h4 class="font-heading font-700 text-xs text-white">{{ badge.name }}</h4>
                    <span class="text-[9px] font-mono font-700 uppercase tracking-widest px-1.5 py-0.5 rounded bg-emerald-500/10 text-emerald-400">
                      Desbloqueada
                    </span>
                  </div>
                  <p class="text-[10px] text-slate-400 font-body mb-2 leading-relaxed">
                    {{ badge.description }}
                  </p>
                  <div class="border-t border-white/5 pt-1.5">
                    <p class="text-[9px] text-slate-500 font-mono uppercase tracking-wider">Requisito:</p>
                    <p class="text-[10px] text-white font-body mb-1">{{ badge.condition }}</p>
                    <p class="text-[9px] text-slate-500 font-mono uppercase tracking-wider">Progreso:</p>
                    <p class="text-[10px] font-mono font-700 text-emerald-400">
                      {{ badge.progressText }}
                    </p>
                  </div>
                </div>
              </div>
            }
          }
          @if (wins() === 0) {
            <p class="text-[11px] text-slate-500 font-body py-2">No has desbloqueado ninguna medalla aún. ¡Gana tu primera partida para obtener la Medalla Roca!</p>
          }
        </div>
      } @else {
        <!-- Cuadrícula Desplegada de todas las Medallas -->
        <div class="grid grid-cols-4 sm:grid-cols-4 gap-4 py-3 justify-items-center animate-fade-in">
          @for (badge of badges(); track badge.id) {
            <div class="badge-wrapper group">
              
              <!-- Medalla con color de neón dinámico -->
              <div class="badge-icon w-14 h-14"
                [class.unlocked]="badge.unlocked"
                [class.locked]="!badge.unlocked"
                [style.--badge-glow-color]="badge.neonColor"
                [style.--badge-glow-color-rgb]="badge.neonColorRgb || '203,213,225'"
                [innerHTML]="badge.safeSvg">
              </div>

              <!-- Candado superpuesto para bloqueadas -->
              @if (!badge.unlocked) {
                <div class="lock-overlay">
                  <i class="fi fi-rr-lock text-xs"></i>
                </div>
              }

              <!-- Tooltip interactivo -->
              <div class="badge-tooltip" [style.--badge-glow-color-rgb]="badge.neonColorRgb || '203,213,225'">
                <div class="flex items-center justify-between mb-1.5">
                  <h4 class="font-heading font-700 text-xs text-white">{{ badge.name }}</h4>
                  <span class="text-[9px] font-mono font-700 uppercase tracking-widest px-1.5 py-0.5 rounded"
                    [class.bg-emerald-500\/10]="badge.unlocked"
                    [class.text-emerald-400]="badge.unlocked"
                    [class.bg-slate-500\/10]="!badge.unlocked"
                    [class.text-slate-400]="!badge.unlocked">
                    {{ badge.unlocked ? 'Desbloqueada' : 'Bloqueada' }}
                  </span>
                </div>
                <p class="text-[10px] text-slate-400 font-body mb-2 leading-relaxed">
                  {{ badge.description }}
                </p>
                <div class="border-t border-white/5 pt-1.5">
                  <p class="text-[9px] text-slate-500 font-mono uppercase tracking-wider">Requisito:</p>
                  <p class="text-[10px] text-white font-body mb-1">{{ badge.condition }}</p>
                  <p class="text-[9px] text-slate-500 font-mono uppercase tracking-wider">Progreso:</p>
                  <p class="text-[10px] font-mono font-700"
                    [class.text-emerald-400]="badge.unlocked"
                    [class.text-cyan-400]="!badge.unlocked">
                    {{ badge.progressText }}
                  </p>
                </div>
              </div>
            </div>
          }
        </div>
      }
    </div>
  `,
})
export class GymBadgesComponent {
  readonly badges = input.required<any[]>();
  readonly wins = input.required<number>();

  readonly showAllBadges = signal(false);
}
