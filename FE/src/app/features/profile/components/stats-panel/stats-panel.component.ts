import { Component, ChangeDetectionStrategy, input, computed } from '@angular/core';
import { DatePipe } from '@angular/common';
import { GameHistory } from '../../../../shared/models/game.model';
import { Deck } from '../../../../shared/models/deck.model';

@Component({
  selector: 'app-stats-panel',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe],
  styles: [`
    /* Tarjetas de estadísticas con degradados dinámicos y hover */
    .stat-card-gradient {
      position: relative;
      border: 1px solid rgba(148, 163, 184, 0.16);
      background: linear-gradient(180deg, rgba(15, 23, 42, 0.85), rgba(8, 13, 24, 0.95));
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
      overflow: hidden; /* Clips the sweep effect */
    }

    .stat-card-gradient:hover {
      border-color: rgba(56, 189, 248, 0.3);
      box-shadow: 0 0 25px rgba(56, 189, 248, 0.22);
      transform: translateY(-3.5px);
    }

    /* Efecto premium de barrido neón diagonal */
    .stat-card-gradient::after {
      content: '';
      position: absolute;
      top: -50%;
      left: -100%;
      width: 50%;
      height: 200%;
      background: linear-gradient(
        to right,
        rgba(255, 255, 255, 0) 0%,
        rgba(56, 189, 248, 0.15) 30%,
        rgba(255, 255, 255, 0.3) 50%,
        rgba(56, 189, 248, 0.15) 70%,
        rgba(255, 255, 255, 0) 100%
      );
      transform: rotate(30deg);
      pointer-events: none;
      z-index: 5;
      opacity: 0;
    }

    .stat-card-gradient:hover::after {
      animation: stats-glow-sweep 1.1s cubic-bezier(0.25, 1, 0.5, 1);
      opacity: 1;
    }

    @keyframes stats-glow-sweep {
      0% {
        left: -110%;
      }
      100% {
        left: 140%;
      }
    }

    /* Scrollbar thin utility */
    .scrollbar-thin::-webkit-scrollbar {
      width: 4px;
      height: 4px;
    }
    .scrollbar-thin::-webkit-scrollbar-track {
      background: rgba(15, 23, 42, 0.2);
      border-radius: 4px;
    }
    .scrollbar-thin::-webkit-scrollbar-thumb {
      background: rgba(255, 255, 255, 0.15);
      border-radius: 4px;
    }
    .scrollbar-thin::-webkit-scrollbar-thumb:hover {
      background: rgba(255, 255, 255, 0.3);
    }

    .od-holo-text {
      background: linear-gradient(135deg, #60a5fa, #a78bfa, #34d399);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
    }
  `],
  template: `
    <!-- Panel de Estadísticas Avanzadas y Registro de Combate (Card 2) -->
    <section class="od-pro-panel p-4 sm:p-8 space-y-8 animate-fade-in">
      <div class="flex items-center justify-between border-b border-white/5 pb-3">
        <h2 class="font-heading text-base font-800 text-white flex items-center gap-2">
          <i class="fi fi-rr-stats text-cyan-400 text-sm"></i>
          Estadísticas y Registro de Combate
        </h2>
        <span class="rounded-lg bg-cyan-400/10 border border-cyan-400/20 px-2.5 py-0.5 font-mono text-[10px] text-cyan-400 uppercase tracking-widest font-700">
          Historial Técnico
        </span>
      </div>

      <!-- KPIs Grid -->
      <div class="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
        <!-- Partidas Jugadas -->
        <div class="stat-card-gradient rounded-xl p-3 sm:p-4 text-center">
          <p class="text-2xl font-heading font-700 text-cyan-400">{{ history().length }}</p>
          <p class="text-[10px] text-slate-500 font-body mt-1 uppercase tracking-widest">Partidas</p>
        </div>
        <!-- Partidas Ganadas -->
        <div class="stat-card-gradient rounded-xl p-3 sm:p-4 text-center">
          <p class="text-2xl font-heading font-700 text-emerald-400">{{ wins() }}</p>
          <p class="text-[10px] text-slate-500 font-body mt-1 uppercase tracking-widest">Ganadas</p>
        </div>
        <!-- Partidas Perdidas -->
        <div class="stat-card-gradient rounded-xl p-3 sm:p-4 text-center">
          <p class="text-2xl font-heading font-700 text-red-400">{{ losses() }}</p>
          <p class="text-[10px] text-slate-500 font-body mt-1 uppercase tracking-widest">Perdidas</p>
        </div>
        <!-- Win Rate -->
        <div class="stat-card-gradient rounded-xl p-3 sm:p-4 text-center">
          <p class="text-2xl font-heading font-700 od-holo-text">{{ winRate() }}%</p>
          <p class="text-[10px] text-slate-500 font-body mt-1 uppercase tracking-widest">Win Rate</p>
        </div>
        <!-- Racha Máxima -->
        <div class="stat-card-gradient rounded-xl p-3 sm:p-4 text-center">
          <p class="text-2xl font-heading font-700 text-amber-400">{{ maxWinStreak() }}</p>
          <p class="text-[10px] text-slate-500 font-body mt-1 uppercase tracking-widest">Racha Máx.</p>
        </div>
        <!-- Duración Promedio -->
        <div class="stat-card-gradient rounded-xl p-3 sm:p-4 text-center">
          <p class="text-2xl font-heading font-700 text-purple-400">{{ averageTurns() }}</p>
          <p class="text-[10px] text-slate-500 font-body mt-1 uppercase tracking-widest">Avg. Turnos</p>
        </div>
      </div>

      <!-- Grid de Combate y Rendimiento -->
      <div class="grid grid-cols-1 md:grid-cols-2 gap-6 pt-2">
        
        <!-- Columna Izquierda: Historial de Partidas -->
        <div class="space-y-4">
          <h3 class="font-heading text-sm font-700 text-slate-200 flex items-center gap-1.5 border-b border-white/5 pb-2 text-left">
            <i class="fi fi-rr-time-past text-slate-400 text-xs"></i>
            Últimas 10 Partidas
          </h3>

          @if (history().length === 0) {
            <p class="text-xs text-slate-500 text-center py-10 font-body">No has jugado ninguna partida todavía.</p>
          } @else {
            <div class="max-h-[320px] overflow-y-auto space-y-2.5 pr-2 scrollbar-thin">
              @for (match of history().slice(0, 10); track match.playedAt) {
                <div class="flex items-center justify-between p-3 rounded-xl bg-slate-950/40 border border-slate-900/60 hover:bg-slate-900/40 transition-colors">
                  <div class="flex items-center gap-3 min-w-0">
                    <span class="flex-shrink-0 w-12 text-center text-[9px] font-heading font-900 px-2 py-1 rounded-lg uppercase tracking-wider"
                      [class.bg-emerald-500\/10]="match.result === 'WIN'"
                      [class.text-emerald-400]="match.result === 'WIN'"
                      [class.border]="match.result === 'WIN'"
                      [class.border-emerald-500\/25]="match.result === 'WIN'"
                      [class.bg-red-500\/10]="match.result === 'LOSS'"
                      [class.text-red-400]="match.result === 'LOSS'"
                      [class.border]="match.result === 'LOSS'"
                      [class.border-red-500\/25]="match.result === 'LOSS'"
                      [class.bg-slate-500\/10]="match.result === 'DRAW'"
                      [class.text-slate-400]="match.result === 'DRAW'"
                      [class.border]="match.result === 'DRAW'"
                      [class.border-slate-500\/25]="match.result === 'DRAW'">
                      {{ match.result === 'WIN' ? 'Victoria' : match.result === 'LOSS' ? 'Derrota' : 'Empate' }}
                    </span>
                    
                    <div class="min-w-0 text-left">
                      <p class="text-xs font-heading font-700 text-white truncate">
                        vs Oponente #{{ match.opponentId }}
                      </p>
                      <p class="text-[9.5px] text-slate-500 font-mono mt-0.5 truncate uppercase">
                        {{ getDeckName(match.deckId) }} • Turno: {{ match.turn }}
                      </p>
                    </div>
                  </div>

                  <span class="flex-shrink-0 text-[10px] text-slate-550 font-mono">
                    {{ match.playedAt | date:'dd MMM yyyy' }}
                  </span>
                </div>
              }
            </div>
          }
        </div>

        <!-- Columna Derecha: Rendimiento de Mazos -->
        <div class="space-y-4">
          <h3 class="font-heading text-sm font-700 text-slate-200 flex items-center gap-1.5 border-b border-white/5 pb-2 text-left">
            <i class="fi fi-rr-chart-histogram text-slate-400 text-xs"></i>
            Rendimiento de Mazos
          </h3>

          @if (decks().length === 0) {
            <p class="text-xs text-slate-500 text-center py-10 font-body">Crea un mazo para ver su rendimiento.</p>
          } @else {
            <div class="max-h-[320px] overflow-y-auto space-y-3.5 pr-2 scrollbar-thin">
              @for (dRate of decksWinRate(); track dRate.id) {
                <div class="space-y-1 text-left">
                  <div class="flex justify-between text-xs font-heading font-700 text-slate-300">
                    <span class="truncate pr-4">{{ dRate.name }}</span>
                    <span class="font-mono text-cyan-400 flex-shrink-0">
                      {{ dRate.winRate }}%
                      <span class="text-[9px] text-slate-500 font-normal">({{ dRate.wins }}/{{ dRate.total }} W)</span>
                    </span>
                  </div>
                  <div class="w-full h-2 rounded-full bg-slate-950 border border-white/5 overflow-hidden">
                    <div class="h-full rounded-full transition-all duration-500"
                      [style.width.%]="dRate.winRate"
                      [class.bg-emerald-500]="dRate.winRate >= 60"
                      [class.bg-cyan-500]="dRate.winRate >= 45 && dRate.winRate < 60"
                      [class.bg-amber-500]="dRate.winRate >= 30 && dRate.winRate < 45"
                      [class.bg-red-500]="dRate.winRate < 30">
                    </div>
                  </div>
                </div>
              }
            </div>
          }
        </div>
      </div>

      <!-- Panel de Tendencia y Racha Reciente (SVG Chart) -->
      <div class="bg-slate-950/30 border border-white/5 rounded-2xl p-6 space-y-6 mt-6">
        <div class="flex items-center justify-between border-b border-white/5 pb-2">
          <h4 class="font-heading text-sm font-700 text-slate-200 flex items-center gap-1.5 text-left">
            <i class="fi fi-rr-chart-line-up text-slate-400 text-xs"></i>
            Tendencia de Rendimiento y Racha de Victorias
          </h4>
          <span class="rounded bg-white/5 px-2 py-0.5 font-mono text-[9px] text-slate-500 uppercase">
            últimas 10 partidas
          </span>
        </div>

        @if (recentMatchesTrend().length === 0) {
          <p class="text-xs text-slate-500 text-center py-8 font-body">No hay suficientes combates registrados para trazar tu tendencia de rendimiento.</p>
        } @else {
          <!-- Burbujas de Racha Reciente (Visual) -->
          <div class="flex items-center justify-center gap-3 py-2 flex-wrap">
            @for (match of recentMatchesTrend(); track match.index) {
              <div class="relative group">
                <span class="flex h-7 w-7 items-center justify-center rounded-full text-[10px] font-heading font-800 uppercase transition-all duration-200 border cursor-default"
                  [class.bg-emerald-500\/10]="match.result === 'WIN'"
                  [class.text-emerald-400]="match.result === 'WIN'"
                  [class.border-emerald-500\/25]="match.result === 'WIN'"
                  [class.shadow-[0_0_10px_rgba(16,185,129,0.25)]]="match.result === 'WIN'"
                  [class.bg-red-500\/10]="match.result === 'LOSS'"
                  [class.text-red-400]="match.result === 'LOSS'"
                  [class.border-red-500\/25]="match.result === 'LOSS'"
                  [class.shadow-[0_0_10px_rgba(239,68,68,0.25)]]="match.result === 'LOSS'"
                  [class.bg-slate-500\/10]="match.result === 'DRAW'"
                  [class.text-slate-400]="match.result === 'DRAW'"
                  [class.border-slate-500\/25]="match.result === 'DRAW'">
                  {{ match.result === 'WIN' ? 'V' : match.result === 'LOSS' ? 'D' : 'E' }}
                </span>
                
                <!-- Tooltip flotante interactivo para racha -->
                <div class="absolute bottom-9 left-1/2 -translate-x-1/2 w-44 p-2.5 bg-slate-950 border border-white/10 rounded-xl shadow-2xl text-left pointer-events-none opacity-0 group-hover:opacity-100 transition-all duration-150 transform translate-y-1 z-35 backdrop-blur-md">
                  <div class="flex items-center justify-between mb-1 border-b border-white/5 pb-1">
                    <span class="text-[9px] font-heading font-700 text-white">Partida {{ match.index }}</span>
                    <span class="text-[8px] font-mono uppercase px-1.5 py-0.5 rounded"
                      [class.bg-emerald-500\/10]="match.result === 'WIN'"
                      [class.text-emerald-400]="match.result === 'WIN'"
                      [class.bg-red-500\/10]="match.result === 'LOSS'"
                      [class.text-red-400]="match.result === 'LOSS'"
                      [class.bg-slate-500\/10]="match.result === 'DRAW'"
                      [class.text-slate-400]="match.result === 'DRAW'">
                      {{ match.result === 'WIN' ? 'Victoria' : match.result === 'LOSS' ? 'Derrota' : 'Empate' }}
                    </span>
                  </div>
                  <p class="text-[10px] text-slate-300 font-body">vs Oponente #{{ match.opponentId }}</p>
                  <p class="text-[9.5px] text-slate-400 font-mono truncate mt-0.5">{{ match.deckName }}</p>
                  <p class="text-[8.5px] text-slate-500 font-mono mt-1">{{ match.playedAt | date:'dd MMM yyyy' }}</p>
                </div>
              </div>
            }
          </div>

          <!-- Gráfico de Tendencia SVG -->
          <div class="relative w-full h-[155px] bg-slate-950/20 rounded-xl border border-white/5 p-4 flex items-center justify-center">
            <svg viewBox="0 0 600 120" class="w-full h-full overflow-visible">
              <!-- Defs para degradados y filtros de sombra neón -->
              <defs>
                <linearGradient id="trendGradient" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stop-color="rgba(56, 189, 248, 0.22)" />
                  <stop offset="100%" stop-color="rgba(56, 189, 248, 0)" />
                </linearGradient>
                <filter id="neonGlow" x="-20%" y="-20%" width="140%" height="140%">
                  <feDropShadow dx="0" dy="0" stdDeviation="4" flood-color="#38bdf8" flood-opacity="0.5" />
                </filter>
              </defs>

              <!-- Líneas de división de fondo (Y-axis) -->
              <line x1="20" y1="20" x2="580" y2="20" stroke="rgba(255,255,255,0.04)" stroke-width="1" stroke-dasharray="3,3" />
              <line x1="20" y1="60" x2="580" y2="60" stroke="rgba(255,255,255,0.04)" stroke-width="1" stroke-dasharray="3,3" />
              <line x1="20" y1="100" x2="580" y2="100" stroke="rgba(255,255,255,0.04)" stroke-width="1" stroke-dasharray="3,3" />

              <!-- Área sombreada bajo la línea -->
              @if (trendSvgPath()) {
                <path [attr.d]="trendSvgPath() + ' L 580 100 L 20 100 Z'" fill="url(#trendGradient)" />
                <!-- La curva de rendimiento con resplandor neón -->
                <path [attr.d]="trendSvgPath()" fill="none" stroke="#38bdf8" stroke-width="2.5" filter="url(#neonGlow)" />
              }

              <!-- Puntos de Datos Interactivos -->
              @for (pt of trendSvgPoints(); track pt.x) {
                <g class="group/point">
                  <!-- Círculo de interacción hover más grande -->
                  <circle [attr.cx]="pt.x" [attr.cy]="pt.y" r="8" fill="rgba(56, 189, 248, 0.15)" class="opacity-0 group-hover/point:opacity-100 transition-opacity cursor-pointer" />
                  <!-- Punto central coloreado según resultado -->
                  <circle [attr.cx]="pt.x" [attr.cy]="pt.y" r="4.5" 
                    [attr.fill]="pt.result === 'WIN' ? '#10b981' : pt.result === 'LOSS' ? '#ef4444' : '#94a3b8'" 
                    stroke="#0a0a0f" stroke-width="1.5" class="cursor-pointer" />
                  
                  <!-- Tooltip flotante en SVG mediante foreignObject -->
                  <foreignObject [attr.x]="pt.x - 70" [attr.y]="pt.y - 72" width="140" height="65" class="pointer-events-none opacity-0 group-hover/point:opacity-100 transition-all duration-150 overflow-visible z-40">
                    <div class="bg-slate-950/95 border border-white/10 rounded-xl p-1.5 text-center shadow-2xl backdrop-blur-sm">
                      <p class="text-[9px] font-heading font-800 text-sky-400">Rendimiento: {{ pt.winRate }}%</p>
                      <p class="text-[8.5px] text-slate-300 truncate mt-0.5">{{ pt.deckName }}</p>
                      <p class="text-[7.5px] text-slate-500 font-mono mt-0.5">Vs Op. #{{ pt.opponent }}</p>
                    </div>
                  </foreignObject>
                </g>
              }
            </svg>
            
            <!-- Etiquetas Y-axis en los extremos -->
            <span class="absolute left-6 top-3.5 text-[8px] font-mono text-slate-500">100% WR</span>
            <span class="absolute left-6 top-1/2 -translate-y-1/2 text-[8px] font-mono text-slate-500">50% WR</span>
            <span class="absolute left-6 bottom-3.5 text-[8px] font-mono text-slate-500">0% WR</span>
          </div>
        }
      </div>
    </section>
  `,
})
export class StatsPanelComponent {
  readonly history = input.required<GameHistory[]>();
  readonly decks = input.required<Deck[]>();

  // Reactively calculate wins, losses, winRate, winStreak and avgTurns inside the component
  readonly wins = computed(() => this.history().filter(h => h.result === 'WIN').length);
  readonly losses = computed(() => this.history().filter(h => h.result === 'LOSS').length);
  
  readonly winRate = computed(() => {
    const total = this.history().length;
    return total === 0 ? 0 : Math.round((this.wins() / total) * 100);
  });

  readonly maxWinStreak = computed(() => {
    const hist = [...this.history()].sort((a, b) => new Date(a.playedAt).getTime() - new Date(b.playedAt).getTime());
    let maxStreak = 0;
    let currentStreak = 0;
    for (const game of hist) {
      if (game.result === 'WIN') {
        currentStreak++;
        if (currentStreak > maxStreak) {
          maxStreak = currentStreak;
        }
      } else {
        currentStreak = 0;
      }
    }
    return maxStreak;
  });

  readonly averageTurns = computed(() => {
    const hist = this.history();
    if (hist.length === 0) return 0;
    const totalTurns = hist.reduce((sum, h) => sum + (h.turn || 0), 0);
    return Math.round((totalTurns / hist.length) * 10) / 10;
  });

  readonly recentMatchesTrend = computed(() => {
    const last10 = [...this.history()]
      .sort((a, b) => new Date(a.playedAt).getTime() - new Date(b.playedAt).getTime())
      .slice(-10);

    if (last10.length === 0) return [];

    let winsCount = 0;
    return last10.map((match, idx) => {
      if (match.result === 'WIN') winsCount++;
      const cumulativeWinRate = Math.round((winsCount / (idx + 1)) * 100);
      return {
        index: idx + 1,
        opponentId: match.opponentId,
        result: match.result,
        deckName: this.getDeckName(match.deckId),
        playedAt: match.playedAt,
        winRate: cumulativeWinRate
      };
    });
  });

  readonly trendSvgPath = computed(() => {
    const data = this.recentMatchesTrend();
    if (data.length <= 1) return '';
    
    const width = 600;
    const height = 120;
    const padding = 20;
    const chartW = width - padding * 2;
    const chartH = height - padding * 2;
    
    return data.map((pt, idx) => {
      const x = padding + (idx / (data.length - 1)) * chartW;
      const y = padding + chartH - (pt.winRate / 100) * chartH;
      return `${idx === 0 ? 'M' : 'L'} ${x} ${y}`;
    }).join(' ');
  });

  readonly trendSvgPoints = computed(() => {
    const data = this.recentMatchesTrend();
    if (data.length === 0) return [];
    
    const width = 600;
    const height = 120;
    const padding = 20;
    const chartW = width - padding * 2;
    const chartH = height - padding * 2;
    
    return data.map((pt, idx) => {
      const x = padding + (idx / Math.max(data.length - 1, 1)) * chartW;
      const y = padding + chartH - (pt.winRate / 100) * chartH;
      return {
        x,
        y,
        winRate: pt.winRate,
        result: pt.result,
        deckName: pt.deckName,
        opponent: pt.opponentId,
        playedAt: pt.playedAt
      };
    });
  });

  readonly decksWinRate = computed(() => {
    const hist = this.history();
    return this.decks().map(deck => {
      const deckMatches = hist.filter(h => h.deckId === deck.id);
      const total = deckMatches.length;
      const wins = deckMatches.filter(h => h.result === 'WIN').length;
      const winRate = total === 0 ? 0 : Math.round((wins / total) * 100);
      return {
        id: deck.id,
        name: deck.name,
        wins,
        total,
        winRate
      };
    }).sort((a, b) => b.winRate - a.winRate);
  });

  getDeckName(deckId: number | null | undefined): string {
    if (!deckId) return 'Mazo Desconocido';
    const d = this.decks().find(x => x.id === deckId);
    return d ? d.name : 'Mazo Desconocido';
  }
}
