import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { DatePipe } from '@angular/common';
import { Title } from '@angular/platform-browser';
import { GameService } from '../../../../core/services/game.service';
import { SessionService } from '../../../../core/services/session.service';
import { GameHistory } from '../../../../shared/models/game.model';

@Component({
  selector: 'app-ranking-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe],
  template: `
    <div class="min-h-screen bg-od-bg">
      <!-- Header sticky -->
      <div class="sticky top-14 z-40 bg-od-bg/90 backdrop-blur-[12px] border-b border-white/5">
        <div class="max-w-3xl mx-auto px-4 py-3 flex items-center justify-between">
          <div>
            <h1 class="font-heading font-700 text-xl text-white">Historial</h1>
            <p class="text-xs text-slate-500 font-body mt-0.5">Tus partidas jugadas</p>
          </div>
          <button
            (click)="router.navigate(['/lobby'])"
            class="flex items-center gap-1.5 text-xs text-slate-400 hover:text-white
              border border-white/8 hover:border-white/20 rounded-lg px-3 py-1.5 transition-all duration-150"
          >
            <i class="fi fi-rr-arrow-left text-[10px] leading-none"></i>
            Lobby
          </button>
        </div>
      </div>

      <div class="max-w-3xl mx-auto px-4 py-6 space-y-4">
        @if (loading()) {
          <div class="flex justify-center py-20">
            <span
              class="w-10 h-10 border-2 border-holo-via/30 border-t-holo-via rounded-full animate-spin"
            ></span>
          </div>
        }

        @if (error()) {
          <div
            class="flex items-center gap-3 bg-red-500/8 border border-red-500/20 rounded-xl px-4 py-3 text-sm text-red-400 font-body"
            aria-live="polite"
            aria-atomic="true"
          >
            <i class="fi fi-rr-cross-circle text-base leading-none flex-shrink-0"></i>
            {{ error() }}
          </div>
        }

        @if (!loading() && !error() && history().length === 0) {
          <div class="flex flex-col items-center py-24 gap-4 text-center">
            <div
              class="w-16 h-16 rounded-2xl flex items-center justify-center
              bg-white/5 border border-white/8"
            >
              <i class="fi fi-rr-sword text-slate-500 text-2xl leading-none"></i>
            </div>
            <div>
              <p class="text-white font-heading font-600">Sin partidas aún</p>
              <p class="text-sm text-slate-500 font-body mt-1">
                Todavía no jugaste ninguna partida.
              </p>
            </div>
          </div>
        }

        @if (!loading() && !error() && history().length > 0) {
          <!-- Resumen -->
          <div class="od-glass rounded-2xl p-5">
            <h2
              class="text-[10px] uppercase tracking-widest text-slate-500 font-heading font-600 mb-4"
            >
              Resumen — {{ history().length }} partidas
            </h2>
            <div class="grid grid-cols-3 gap-4 text-center">
              <div>
                <p class="text-3xl font-heading font-700 text-emerald-400">{{ wins() }}</p>
                <p class="text-xs text-slate-500 font-body mt-1">Victorias</p>
              </div>
              <div>
                <p class="text-3xl font-heading font-700 text-red-400">{{ losses() }}</p>
                <p class="text-xs text-slate-500 font-body mt-1">Derrotas</p>
              </div>
              <div>
                <p class="text-3xl font-heading font-700 text-holo-via">{{ winRate() }}%</p>
                <p class="text-xs text-slate-500 font-body mt-1">Win rate</p>
              </div>
            </div>
          </div>

          <!-- Lista de partidas -->
          <div class="space-y-2">
            @for (entry of history(); track entry.gameId) {
              <div
                class="bg-white/4 border border-white/8 rounded-xl px-4 py-3
                flex items-center justify-between gap-3 animate-fade-in"
              >
                <div class="flex items-center gap-3">
                  <!-- Resultado badge -->
                  <div
                    class="w-8 h-8 flex-shrink-0 rounded-lg flex items-center justify-center
                    text-sm font-heading font-700"
                    [class.bg-emerald-500/15]="entry.result === 'WIN'"
                    [class.text-emerald-400]="entry.result === 'WIN'"
                    [class.bg-red-500/15]="entry.result === 'LOSS'"
                    [class.text-red-400]="entry.result === 'LOSS'"
                    [class.bg-white/8]="entry.result === 'DRAW'"
                    [class.text-slate-400]="entry.result === 'DRAW'"
                  >
                    {{ entry.result === 'WIN' ? 'V' : entry.result === 'LOSS' ? 'D' : '=' }}
                  </div>
                  <div>
                    <p class="text-sm font-heading font-600 text-white">
                      {{
                        entry.result === 'WIN'
                          ? 'Victoria'
                          : entry.result === 'LOSS'
                            ? 'Derrota'
                            : 'Empate'
                      }}
                    </p>
                    <p class="text-xs text-slate-500 font-body">
                      vs jugador #{{ entry.opponentId ?? '?' }} · Turno {{ entry.turn }}
                    </p>
                  </div>
                </div>
                <div class="text-right flex-shrink-0">
                  <p class="text-xs text-slate-500 font-mono">
                    {{ entry.playedAt | date: 'dd/MM/yy HH:mm' }}
                  </p>
                  <p class="text-[10px] text-slate-500 font-mono">
                    {{ entry.gameId.slice(0, 8) }}…
                  </p>
                </div>
              </div>
            }
          </div>
        }
      </div>
    </div>
  `,
})
export class RankingPage implements OnInit {
  readonly router = inject(Router);
  private gameService = inject(GameService);
  private session = inject(SessionService);
  private title = inject(Title);
  private destroyRef = inject(DestroyRef);

  history = signal<GameHistory[]>([]);
  loading = signal(true);
  error = signal('');

  wins = () => this.history().filter((h) => h.result === 'WIN').length;
  losses = () => this.history().filter((h) => h.result === 'LOSS').length;
  winRate = () => {
    const total = this.history().length;
    return total === 0 ? 0 : Math.round((this.wins() / total) * 100);
  };

  ngOnInit(): void {
    this.title.setTitle('Historial | Pokémon TCG');
    const player = this.session.currentPlayer();
    if (!player) {
      this.router.navigate(['/auth/login']);
      return;
    }
    this.gameService
      .getHistory(player.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (data) => {
          this.history.set(data);
          this.loading.set(false);
        },
        error: () => {
          this.loading.set(false);
          this.error.set('No se pudo cargar el historial. Verificá la conexión.');
        },
      });
  }
}
