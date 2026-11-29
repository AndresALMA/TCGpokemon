import { NgOptimizedImage } from '@angular/common';
import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DeckService } from '../../../../core/services/deck.service';
import { Deck } from '../../../../shared/models/deck.model';
import {
  DECK_STYLE_OPTIONS,
  DEFAULT_DECK_STYLE_KEY,
  getDeckStyleOption,
  loadDeckStyleOverrides,
  saveDeckStyleOverrides,
} from '../../data/deck-style-options';

@Component({
  selector: 'app-deck-style-page',
  standalone: true,
  imports: [NgOptimizedImage, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './deck-style-page.html',
  styleUrl: './deck-style-page.css',
})
export class DeckStylePage implements OnInit {
  private readonly deckService = inject(DeckService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly styleOptions = DECK_STYLE_OPTIONS;
  readonly deck = signal<Deck | null>(null);
  readonly deckId = signal<number | null>(null);
  readonly selectedStyleKey = signal(DEFAULT_DECK_STYLE_KEY);
  readonly loading = signal(true);
  readonly error = signal('');

  readonly selectedStyle = computed(() => getDeckStyleOption(this.selectedStyleKey()));
  readonly backLink = computed(() => {
    const id = this.deckId();
    return id === null ? ['/deck-builder'] : ['/deck-builder', id];
  });

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const id = Number(params.get('id'));
      if (!Number.isFinite(id)) {
        this.error.set('No se pudo abrir la baraja.');
        this.loading.set(false);
        return;
      }

      this.deckId.set(id);
      this.loadDeck(id);
    });
  }

  applyStyle(styleKey: string): void {
    const deckId = this.deckId();
    if (deckId === null) return;

    this.selectedStyleKey.set(styleKey);
    this.persistStyle(deckId, styleKey);
  }

  goBack(): void {
    void this.router.navigate(this.backLink());
  }

  private loadDeck(deckId: number): void {
    this.loading.set(true);
    this.error.set('');

    this.deckService.getById(deckId).subscribe({
      next: (deck) => {
        this.deck.set(deck);
        const styles = loadDeckStyleOverrides();
        this.selectedStyleKey.set(styles[String(deckId)] ?? DEFAULT_DECK_STYLE_KEY);
        this.loading.set(false);
      },
      error: () => {
        this.deck.set(null);
        this.error.set('No se pudo cargar la baraja.');
        this.loading.set(false);
      },
    });
  }

  private persistStyle(deckId: number, styleKey: string): void {
    const next = { ...loadDeckStyleOverrides(), [String(deckId)]: styleKey };
    saveDeckStyleOverrides(next);
  }

}
