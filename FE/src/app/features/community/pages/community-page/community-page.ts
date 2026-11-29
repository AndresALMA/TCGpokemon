import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { Title } from '@angular/platform-browser';
import { DeckService } from '../../../../core/services/deck.service';
import { Deck } from '../../../../shared/models/deck.model';

@Component({
  selector: 'app-community-page',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink],
  template: `
    <div class="od-page-shell min-h-screen">
      <div class="relative z-10 mx-auto max-w-5xl px-4 py-6 space-y-6">

        <!-- Header -->
        <div class="flex items-center justify-between">
          <div>
            <h1 class="font-heading text-2xl font-700 text-white">Comunidad</h1>
            <p class="text-sm text-slate-500 font-body mt-1">Mazos públicos compartidos por la comunidad</p>
          </div>
          <a routerLink="/deck-builder"
            class="flex items-center gap-2 rounded-xl border border-cyan-200/20 bg-cyan-300/10
              px-3 py-2 text-xs font-heading font-600 text-cyan-100 hover:bg-cyan-300/16
              transition-all duration-150">
            <i class="fi fi-rr-plus text-[10px] leading-none"></i>
            Compartir mazo
          </a>
        </div>

        @if (loading()) {
          <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            @for (_ of [1,2,3,4,5,6]; track $index) {
              <div class="od-pro-panel p-4 space-y-3 animate-pulse">
                <div class="h-4 bg-white/5 rounded w-3/4"></div>
                <div class="h-3 bg-white/5 rounded w-1/2"></div>
                <div class="h-3 bg-white/5 rounded w-1/3"></div>
              </div>
            }
          </div>
        } @else if (decks().length === 0) {
          <div class="flex flex-col items-center py-24 gap-4 text-center">
            <div class="w-16 h-16 rounded-2xl flex items-center justify-center bg-white/5 border border-white/8">
              <i class="fi fi-rr-users text-slate-500 text-2xl leading-none"></i>
            </div>
            <div>
              <p class="text-white font-heading font-600">Sin mazos públicos todavía</p>
              <p class="text-sm text-slate-500 font-body mt-1">
                Compartí tu mazo desde el editor y aparecerá acá.
              </p>
            </div>
            <a routerLink="/deck-builder"
              class="od-btn-primary px-5 py-2.5 text-sm">
              Crear mazo
            </a>
          </div>
        } @else {
          <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            @for (deck of decks(); track deck.id) {
              <div class="od-pro-panel p-5 flex flex-col gap-4 group hover:border-slate-600/60
                transition-all duration-150">

                <!-- Header -->
                <div class="flex items-start justify-between gap-2">
                  <div class="min-w-0">
                    <h3 class="font-heading text-sm font-700 text-white truncate">{{ deck.name }}</h3>
                    <p class="text-[10px] font-mono uppercase tracking-widest text-slate-600 mt-0.5">
                      Jugador #{{ deck.playerId }}
                    </p>
                  </div>
                  <div class="flex-shrink-0 flex h-8 w-8 items-center justify-center rounded-xl
                    border border-cyan-200/20 bg-cyan-300/10">
                    <i class="fi fi-rr-layers text-xs leading-none text-cyan-200"></i>
                  </div>
                </div>

                <!-- Stats -->
                <div class="grid grid-cols-2 gap-2 text-center">
                  <div class="rounded-lg bg-white/4 py-2">
                    <p class="font-heading font-700 text-white text-sm">{{ deck.cards.length }}</p>
                    <p class="text-[9px] text-slate-600 uppercase tracking-widest font-mono">Cartas</p>
                  </div>
                  <div class="rounded-lg bg-white/4 py-2">
                    <p class="font-heading font-700 text-white text-sm">{{ uniqueCards(deck) }}</p>
                    <p class="text-[9px] text-slate-600 uppercase tracking-widest font-mono">Únicas</p>
                  </div>
                </div>

                <!-- Footer -->
                <div class="flex items-center justify-between pt-1 border-t border-white/5">
                  <span class="font-mono text-[10px] text-slate-600">
                    {{ deck.cards.length }} cartas
                  </span>
                  <span class="flex items-center gap-1 text-[10px] font-mono text-emerald-400/70">
                    <i class="fi fi-rr-globe text-[9px] leading-none"></i>
                    Público
                  </span>
                </div>
              </div>
            }
          </div>
        }

      </div>
    </div>
  `,
})
export class CommunityPage implements OnInit {
  private deckService  = inject(DeckService);
  private title        = inject(Title);
  private destroyRef   = inject(DestroyRef);

  decks   = signal<Deck[]>([]);
  loading = signal(true);

  ngOnInit(): void {
    this.title.setTitle('Comunidad | Pokémon TCG');
    this.deckService.getPublic().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (d) => { this.decks.set(d); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }

  uniqueCards(deck: Deck): number {
    return new Set(deck.cards.map(c => c.id)).size;
  }
}
