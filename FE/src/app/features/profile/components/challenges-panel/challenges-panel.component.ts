import { Component, ChangeDetectionStrategy, input, output, signal, computed } from '@angular/core';
import { GameHistory } from '../../../../shared/models/game.model';
import { Deck } from '../../../../shared/models/deck.model';

interface FloatingXp {
  id: number;
  x: number;
  y: number;
  text: string;
}

@Component({
  selector: 'app-challenges-panel',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: [`
    /* Grid de desafíos bento */
    .challenges-grid {
      display: grid;
      grid-template-columns: 1fr;
      gap: 20px;
    }
    @media (min-width: 640px) {
      .challenges-grid {
        grid-template-columns: repeat(2, 1fr);
      }
    }
    @media (min-width: 1024px) {
      .challenges-grid {
        grid-template-columns: repeat(3, 1fr);
      }
    }

    /* Tarjeta de desafío */
    .challenge-card {
      background: rgba(15, 23, 42, 0.45);
      border: 1px solid rgba(255, 255, 255, 0.05);
      backdrop-filter: blur(12px);
      -webkit-backdrop-filter: blur(12px);
      border-radius: 20px;
      padding: 20px;
      position: relative;
      overflow: hidden;
      display: flex;
      flex-direction: column;
      justify-content: space-between;
      gap: 16px;
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
      box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
    }

    .challenge-card:hover {
      border-color: rgba(var(--theme-color-rgb), 0.2);
      box-shadow: 0 8px 24px rgba(0, 0, 0, 0.35), 0 0 15px rgba(var(--theme-color-rgb), 0.05);
      transform: translateY(-2px);
    }

    /* Estados de las tarjetas */
    .challenge-card.claimable {
      border-color: rgba(16, 185, 129, 0.35);
      box-shadow: 0 0 20px rgba(16, 185, 129, 0.15), inset 0 0 10px rgba(16, 185, 129, 0.03);
      animation: claimable-glow 2.5s ease-in-out infinite alternate;
    }

    @keyframes claimable-glow {
      0% {
        box-shadow: 0 0 15px rgba(16, 185, 129, 0.1), inset 0 0 5px rgba(16, 185, 129, 0.02);
      }
      100% {
        box-shadow: 0 0 25px rgba(16, 185, 129, 0.25), inset 0 0 12px rgba(16, 185, 129, 0.06);
      }
    }

    .challenge-card.claimed {
      opacity: 0.6;
      border-color: rgba(255, 255, 255, 0.02);
      background: rgba(10, 10, 15, 0.2);
      box-shadow: none;
      pointer-events: none;
    }

    /* Barra de progreso */
    .progress-bar-container {
      width: 100%;
      height: 6px;
      background: rgba(255, 255, 255, 0.04);
      border-radius: 99px;
      overflow: hidden;
      position: relative;
    }

    .progress-bar-fill {
      height: 100%;
      border-radius: 99px;
      transition: width 0.6s cubic-bezier(0.34, 1.56, 0.64, 1);
    }

    .progress-in-progress {
      background: linear-gradient(90deg, #06b6d4, #3b82f6);
      box-shadow: 0 0 8px rgba(6, 186, 212, 0.5);
    }

    .progress-completed {
      background: linear-gradient(90deg, #10b981, #34d399);
      box-shadow: 0 0 8px rgba(16, 185, 129, 0.5);
    }

    /* Botón de reclamar */
    .claim-btn {
      background: linear-gradient(135deg, #10b981, #059669);
      color: #022c22;
      font-family: var(--font-heading);
      font-weight: 800;
      font-size: 11px;
      letter-spacing: 0.1em;
      text-transform: uppercase;
      padding: 10px 16px;
      border-radius: 12px;
      border: none;
      cursor: pointer;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 6px;
      transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
      box-shadow: 0 4px 12px rgba(16, 185, 129, 0.3);
      width: 100%;
    }

    .claim-btn:hover {
      transform: scale(1.03);
      box-shadow: 0 6px 18px rgba(16, 185, 129, 0.5), 0 0 10px rgba(52, 211, 153, 0.3);
      background: linear-gradient(135deg, #34d399, #10b981);
    }

    .claim-btn:active {
      transform: scale(0.97);
    }

    /* Partículas de XP flotantes */
    .floating-xp-container {
      position: fixed;
      pointer-events: none;
      z-index: 9999;
      inset: 0;
    }

    .xp-float-particle {
      position: absolute;
      color: #34d399;
      font-family: var(--font-heading);
      font-weight: 800;
      font-size: 14px;
      text-shadow: 0 0 10px rgba(52, 211, 153, 0.8), 0 0 20px rgba(16, 185, 129, 0.4);
      animation: float-up-fade 0.9s cubic-bezier(0.25, 1, 0.5, 1) forwards;
      pointer-events: none;
    }

    @keyframes float-up-fade {
      0% {
        transform: translate(-50%, -50%) translateY(0) scale(0.8);
        opacity: 0;
      }
      20% {
        transform: translate(-50%, -50%) translateY(-10px) scale(1.2);
        opacity: 1;
      }
      100% {
        transform: translate(-50%, -50%) translateY(-50px) scale(1);
        opacity: 0;
        filter: blur(1px);
      }
    }
  `],
  template: `
    <!-- Contenedor global de partículas flotantes de XP -->
    <div class="floating-xp-container">
      @for (particle of floatingXps(); track particle.id) {
        <div class="xp-float-particle" 
          [style.left.px]="particle.x" 
          [style.top.px]="particle.y">
          {{ particle.text }}
        </div>
      }
    </div>

    <div class="space-y-6">
      <!-- Encabezado de la pestaña -->
      <div class="flex items-center justify-between border-b border-white/5 pb-3">
        <h2 class="font-heading text-base font-800 text-white flex items-center gap-2">
          <i class="fi fi-rr-trophy text-emerald-400 text-sm"></i>
          Misiones y Desafíos de Liga
        </h2>
        <span class="rounded-lg bg-emerald-950/30 border border-emerald-500/20 px-2.5 py-0.5 font-mono text-[10px] text-emerald-400 uppercase tracking-widest font-700">
          Progreso Activo
        </span>
      </div>

      <!-- Cuadrícula Bento de desafíos -->
      <div class="challenges-grid">
        @for (challenge of challenges(); track challenge.id) {
          <div class="challenge-card" 
            [class.claimable]="challenge.unlocked && !challenge.isClaimed"
            [class.claimed]="challenge.isClaimed"
            [style.--theme-color-rgb]="challenge.unlocked ? '16, 185, 129' : '6, 182, 212'">
            
            <!-- Cuerpo superior -->
            <div class="space-y-2 text-left">
              <div class="flex items-start justify-between gap-2">
                <h4 class="font-heading text-xs font-800 text-white tracking-wide uppercase">
                  {{ challenge.title }}
                </h4>
                
                @if (challenge.isClaimed) {
                  <span class="text-[8px] bg-slate-900 border border-white/5 text-slate-500 font-mono font-700 uppercase px-1.5 py-0.5 rounded flex items-center gap-1">
                    <i class="fi fi-rr-check text-[7px] text-slate-500"></i> Reclamado
                  </span>
                } @else if (challenge.unlocked) {
                  <span class="text-[8px] bg-emerald-500/10 border border-emerald-500/20 text-emerald-400 font-mono font-700 uppercase px-1.5 py-0.5 rounded">
                    Completado
                  </span>
                } @else {
                  <span class="text-[8px] bg-slate-900 border border-white/5 text-slate-400 font-mono font-700 uppercase px-1.5 py-0.5 rounded">
                    En Curso
                  </span>
                }
              </div>
              <p class="text-[11px] text-slate-400 font-body leading-relaxed min-h-[32px]">
                {{ challenge.description }}
              </p>
            </div>

            <!-- Sección de Progreso e Interacción -->
            <div class="space-y-3">
              <div class="flex justify-between items-center text-[10px] font-mono">
                <span class="text-slate-500 uppercase tracking-wider">Recompensa</span>
                <span class="text-emerald-400 font-800">+{{ challenge.xpReward }} XP</span>
              </div>

              <!-- Barra de progreso visual -->
              <div class="space-y-1.5">
                <div class="progress-bar-container">
                  <div class="progress-bar-fill"
                    [style.width.%]="challenge.progressPercent"
                    [class.progress-completed]="challenge.unlocked"
                    [class.progress-in-progress]="!challenge.unlocked">
                  </div>
                </div>
                <div class="flex justify-between items-center text-[9px] font-mono text-slate-500">
                  <span>{{ challenge.progressPercent }}%</span>
                  <span>{{ challenge.current }} / {{ challenge.target }}</span>
                </div>
              </div>

              <!-- Botón de Acción -->
              <div class="pt-1">
                @if (challenge.isClaimed) {
                  <button class="w-full py-2 bg-slate-900 border border-white/5 text-slate-600 rounded-xl font-heading font-700 text-[10px] uppercase tracking-wider cursor-not-allowed flex items-center justify-center gap-1.5" disabled>
                    <i class="fi fi-rr-check-double text-slate-600"></i>
                    Recompensa Obtenida
                  </button>
                } @else if (challenge.unlocked) {
                  <button (click)="claimReward($event, challenge)" 
                    class="claim-btn cursor-pointer">
                    <i class="fi fi-rr-sparkles"></i>
                    Reclamar XP
                  </button>
                } @else {
                  <button class="w-full py-2 bg-slate-950/40 border border-white/5 text-slate-500 rounded-xl font-heading font-700 text-[10px] uppercase tracking-wider cursor-not-allowed" disabled>
                    Bloqueado
                  </button>
                }
              </div>
            </div>
          </div>
        }
      </div>
    </div>
  `,
})
export class ChallengesPanelComponent {
  readonly history = input.required<GameHistory[]>();
  readonly decks = input.required<Deck[]>();
  readonly uniqueCardCount = input.required<number>();
  readonly wins = input.required<number>();
  readonly maxWinStreak = input.required<number>();
  readonly claimedChallenges = input.required<string[]>();

  readonly challengeClaimed = output<string>();

  readonly floatingXps = signal<FloatingXp[]>([]);
  private nextParticleId = 0;

  challenges = computed(() => {
    const gamesPlayed = this.history().length;
    const w = this.wins();
    const dCount = this.decks().length;
    const cards = this.uniqueCardCount();
    const streak = this.maxWinStreak();
    
    // Volcano unlocked check
    const volcanoUnlocked = this.history().some(h => h.result === 'WIN' && h.turn && h.turn <= 10);
    
    // Has full deck check (cards >= 60)
    const hasFullDeck = this.decks().some(d => d.cards && d.cards.length >= 60);

    const claimed = this.claimedChallenges();

    const list = [
      {
        id: 'play_1',
        title: 'Novato en Combate',
        description: 'Juega tu primera partida.',
        xpReward: 100,
        current: Math.min(gamesPlayed, 1),
        target: 1,
        unlocked: gamesPlayed >= 1
      },
      {
        id: 'win_1',
        title: 'Primera Sangre',
        description: 'Gana tu primera partida.',
        xpReward: 150,
        current: Math.min(w, 1),
        target: 1,
        unlocked: w >= 1
      },
      {
        id: 'collection_15',
        title: 'Coleccionista Iniciado',
        description: 'Colecciona al menos 15 cartas únicas en tus mazos.',
        xpReward: 150,
        current: Math.min(cards, 15),
        target: 15,
        unlocked: cards >= 15
      },
      {
        id: 'decks_3',
        title: 'Ingeniero de Mazos',
        description: 'Crea 3 o más mazos en el Deck Builder.',
        xpReward: 200,
        current: Math.min(dCount, 3),
        target: 3,
        unlocked: dCount >= 3
      },
      {
        id: 'streak_3',
        title: 'Racha de Victorias',
        description: 'Logra una racha de 3 victorias consecutivas.',
        xpReward: 300,
        current: Math.min(streak, 3),
        target: 3,
        unlocked: streak >= 3
      },
      {
        id: 'speed_win',
        title: 'Estratega Relámpago',
        description: 'Gana una partida en 10 turnos o menos.',
        xpReward: 300,
        current: volcanoUnlocked ? 1 : 0,
        target: 1,
        unlocked: volcanoUnlocked
      },
      {
        id: 'play_10',
        title: 'Entrenador Dedicado',
        description: 'Juega un total de 10 partidas.',
        xpReward: 300,
        current: Math.min(gamesPlayed, 10),
        target: 10,
        unlocked: gamesPlayed >= 10
      },
      {
        id: 'win_15',
        title: 'Gran Campeón',
        description: 'Gana un total de 15 partidas.',
        xpReward: 500,
        current: Math.min(w, 15),
        target: 15,
        unlocked: w >= 15
      },
      {
        id: 'full_deck',
        title: 'Arsenal Completo',
        description: 'Construye al menos un mazo completo con 60 cartas.',
        xpReward: 400,
        current: hasFullDeck ? 1 : 0,
        target: 1,
        unlocked: hasFullDeck
      }
    ];

    return list.map(c => {
      const isClaimed = claimed.includes(c.id);
      const progressPercent = Math.round((c.current / c.target) * 100);
      return {
        ...c,
        isClaimed,
        progressPercent: isNaN(progressPercent) ? 0 : progressPercent
      };
    });
  });

  claimReward(event: MouseEvent, challenge: any): void {
    event.stopPropagation();
    
    // Spawn floating particle at click position
    const clickX = event.clientX;
    const clickY = event.clientY;
    const particleId = this.nextParticleId++;

    const newParticle: FloatingXp = {
      id: particleId,
      x: clickX,
      y: clickY,
      text: `+${challenge.xpReward} XP`
    };

    this.floatingXps.update(prev => [...prev, newParticle]);

    // Emit the event to notify parent component
    this.challengeClaimed.emit(challenge.id);

    // Remove particle after animation ends
    setTimeout(() => {
      this.floatingXps.update(prev => prev.filter(p => p.id !== particleId));
    }, 900);
  }
}
