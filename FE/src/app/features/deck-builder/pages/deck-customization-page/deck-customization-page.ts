import { DOCUMENT, NgOptimizedImage } from '@angular/common';
import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, computed, inject, signal, effect } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DeckService } from '../../../../core/services/deck.service';
import { SessionService } from '../../../../core/services/session.service';
import { PlayerService } from '../../../../core/services/player.service';
import { PetService } from '../../../../core/services/pet.service';
import { ToastService } from '../../../../core/services/toast.service';
import { BoosterShopService } from '../../../../core/services/booster-shop.service';
import { Deck } from '../../../../shared/models/deck.model';
import {
  DECK_CUSTOMIZATION_CATEGORIES,
  DEFAULT_DECK_CUSTOMIZATION_SELECTION,
  DRAFT_DECK_CUSTOMIZATION_KEY,
  DeckCustomizationCategory,
  DeckCustomizationCategoryKey,
  DeckCustomizationOption,
  DeckCustomizationSelection,
  getCustomizationOption,
  loadDeckCustomizationOverrides,
  saveDeckCustomizationOverrides,
} from '../../data/deck-customization-options';

type SortFilter = 'newest' | 'oldest' | 'owned' | 'notOwned' | 'costAsc' | 'costDesc';

interface SortOption {
  value: SortFilter;
  label: string;
}

const SORT_OPTIONS: SortOption[] = [
  { value: 'newest', label: 'MÁS RECIENTE' },
  { value: 'oldest', label: 'MÁS ANTIGUO' },
  { value: 'owned', label: 'LO QUE POSEES' },
  { value: 'notOwned', label: 'LO QUE NO POSEES' },
  { value: 'costAsc', label: 'COSTE (BAJO-ALTO)' },
  { value: 'costDesc', label: 'COSTE (ALTO-BAJO)' },
];

@Component({
  selector: 'app-deck-customization-page',
  standalone: true,
  imports: [NgOptimizedImage, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './deck-customization-page.html',
  styleUrl: './deck-customization-page.css',
})
export class DeckCustomizationPage implements OnInit {
  private readonly deckService = inject(DeckService);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  private readonly playerService = inject(PlayerService);
  private readonly sessionService = inject(SessionService);
  private readonly petService = inject(PetService);
  private readonly toastService = inject(ToastService);
  private readonly shopService = inject(BoosterShopService);
  private readonly document = inject(DOCUMENT);

  readonly unlockedCosmetics = signal<Set<string>>(new Set());
  readonly playerCredits = signal<number>(0);

  readonly ownedKeysLower = computed(() => {
    const set = new Set<string>();
    for (const key of this.unlockedCosmetics()) {
      set.add(key.toLowerCase());
    }
    return set;
  });

  constructor() {
    effect((onCleanup) => {
      if (!this.modalOpen()) return;

      const previousOverflow = this.document.body.style.overflow;
      this.document.body.style.overflow = 'hidden';
      onCleanup(() => {
        this.document.body.style.overflow = previousOverflow;
      });
    });

    effect(() => {
      const player = this.sessionService.currentPlayer();
      if (player) {
        this.playerService.getUnlockedCosmetics(player.id).subscribe({
          next: (keys) => {
            this.unlockedCosmetics.set(new Set(keys));
          },
          error: () => {}
        });
        this.petService.getCredits(player.id).subscribe({
          next: (res) => {
            this.playerCredits.set(res.credits);
          },
          error: () => {}
        });
      } else {
        this.unlockedCosmetics.set(new Set());
        this.playerCredits.set(0);
      }
    });
  }

  // Modal properties
  readonly modalOpen = signal(false);
  readonly modalLeaving = signal(false);
  readonly purchasingOption = signal<DeckCustomizationOption | null>(null);
  readonly purchaseState = signal<'confirm' | 'loading' | 'success' | 'error'>('confirm');
  readonly purchaseError = signal<string>('');

  readonly categories = DECK_CUSTOMIZATION_CATEGORIES;

  readonly deck = signal<Deck | null>(null);
  readonly deckId = signal<number | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly draftMode = signal(false);
  readonly backLink = computed(() =>
    this.draftMode() ? ['/deck-builder/new'] : ['/deck-builder', this.deckId()],
  );

  readonly activeCategory = signal<DeckCustomizationCategoryKey>('deckBox');
  readonly selection = signal<DeckCustomizationSelection>(DEFAULT_DECK_CUSTOMIZATION_SELECTION);
  readonly previewMode = signal<'all' | 'centered'>('all');
  readonly previewAnimating = signal(false);
  readonly sortMode = signal<SortFilter>('oldest');
  readonly sortMenuOpen = signal(false);
  readonly sortOptions = SORT_OPTIONS;

  readonly activeCategoryData = computed<DeckCustomizationCategory>(() =>
    this.categories.find((c) => c.key === this.activeCategory()) ?? this.categories[0],
  );

  readonly selectedSortOption = computed(() =>
    this.sortOptions.find((option) => option.value === this.sortMode()) ?? this.sortOptions[1],
  );

  readonly visibleOptions = computed<DeckCustomizationOption[]>(() => {
    const options = this.activeCategoryData().options.map((option, index) => ({ option, index }));
    const mode = this.sortMode();

    if (mode === 'owned') {
      return options.filter(({ option }) => this.isItemOwned(option)).map(({ option }) => option);
    }

    if (mode === 'notOwned') {
      return options.filter(({ option }) => !this.isItemOwned(option)).map(({ option }) => option);
    }

    const sorted = [...options];

    if (mode === 'newest' || mode === 'oldest') {
      sorted.sort((a, b) => {
        const aDate = this.getItemDateValue(a.option);
        const bDate = this.getItemDateValue(b.option);
        const aValue = aDate ?? a.index;
        const bValue = bDate ?? b.index;
        return mode === 'newest' ? bValue - aValue : aValue - bValue;
      });
    }

    if (mode === 'costAsc' || mode === 'costDesc') {
      sorted.sort((a, b) => {
        const aCost = this.getItemCost(a.option);
        const bCost = this.getItemCost(b.option);
        if (aCost === null && bCost === null) return a.index - b.index;
        if (aCost === null) return 1;
        if (bCost === null) return -1;
        return mode === 'costAsc' ? aCost - bCost : bCost - aCost;
      });
    }

    return sorted.map(({ option }) => option);
  });

  readonly selectedDeckBox = computed(() => getCustomizationOption('deckBox', this.selection().deckBox));
  readonly selectedSleeve = computed(() => getCustomizationOption('sleeve', this.selection().sleeve));
  readonly selectedCoin = computed(() => getCustomizationOption('coin', this.selection().coin));

  readonly activePreviewOption = computed(() => {
    const cat = this.activeCategory();
    const sel = this.selection();
    if (cat === 'deckBox') return this.selectedDeckBox();
    if (cat === 'sleeve') return this.selectedSleeve();
    return this.selectedCoin();
  });

  readonly activePreviewName = computed(() => {
    const option = this.activePreviewOption();
    if (option.key.toLowerCase().includes('dragon')) return 'DRAGÓN';
    return option.name.toUpperCase();
  });

  setPreviewMode(mode: 'all' | 'centered'): void {
    this.previewMode.set(mode);
    this.triggerPreviewAnimation();
  }

  setSortMode(mode: SortFilter): void {
    this.sortMode.set(mode);
    this.sortMenuOpen.set(false);
  }

  toggleSortMenu(): void {
    this.sortMenuOpen.update((isOpen) => !isOpen);
  }

  stepPreview(direction: -1 | 1): void {
    const categories: DeckCustomizationCategoryKey[] = ['deckBox', 'sleeve', 'coin'];
    const currentIndex = categories.indexOf(this.activeCategory());
    const nextIndex = (currentIndex + direction + categories.length) % categories.length;
    this.activeCategory.set(categories[nextIndex]);
    this.triggerPreviewAnimation();
  }

  isOptionSelected(option: DeckCustomizationOption): boolean {
    const cat = this.activeCategory();
    const sel = this.selection();
    if (cat === 'deckBox') return option.key === sel.deckBox || option.key === this.resolveAlias('deckBox', sel.deckBox);
    if (cat === 'sleeve') return option.key === sel.sleeve || option.key === this.resolveAlias('sleeve', sel.sleeve);
    return option.key === sel.coin || option.key === this.resolveAlias('coin', sel.coin);
  }

  private resolveAlias(cat: DeckCustomizationCategoryKey, key: string): string {
    return getCustomizationOption(cat, key).key;
  }

  ngOnInit(): void {

    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const idParam = params.get('id');
      if (idParam === 'new') {
        this.draftMode.set(true);
        this.deckId.set(null);
        const overrides = loadDeckCustomizationOverrides();
        this.selection.set(
          overrides[DRAFT_DECK_CUSTOMIZATION_KEY] ?? DEFAULT_DECK_CUSTOMIZATION_SELECTION,
        );
        this.loading.set(false);
        return;
      }

      const id = Number(idParam);
      if (!Number.isFinite(id)) {
        this.error.set('No se pudo abrir la personalización.');
        this.loading.set(false);
        return;
      }

      this.deckId.set(id);
      this.loadDeck(id);
    });
  }

  setCategory(key: DeckCustomizationCategoryKey): void {
    this.activeCategory.set(key);
  }

  selectOption(option: DeckCustomizationOption): void {
    const player = this.sessionService.currentPlayer();
    if (!player) {
      this.toastService.push('Debés iniciar sesión para personalizar.', 'error');
      return;
    }

    if (!this.isItemOwned(option)) {
      const cost = option.cost ?? 250;
      this.purchasingOption.set(option);

      if (this.playerCredits() < cost) {
        this.purchaseState.set('confirm');
        this.purchaseError.set('No tenés suficientes créditos para adquirir este cosmético.');
        this.modalOpen.set(true);
        return;
      }

      this.purchaseState.set('confirm');
      this.purchaseError.set('');
      this.modalOpen.set(true);
    } else {
      this.applyOptionSelection(option);
    }
  }

  confirmPurchase(): void {
    const player = this.sessionService.currentPlayer();
    const option = this.purchasingOption();
    if (!player || !option) return;

    const cost = option.cost ?? 250;
    if (this.playerCredits() < cost) {
      this.purchaseState.set('confirm');
      this.purchaseError.set('No tenés suficientes créditos para adquirir este cosmético.');
      return;
    }

    this.purchaseState.set('loading');

    this.playerService.unlockCosmetic(player.id, option.key, cost).subscribe({
      next: () => {
        this.unlockedCosmetics.update(prev => {
          const next = new Set(prev);
          next.add(option.key);
          return next;
        });
        this.playerCredits.update(c => c - cost);
        this.shopService.credits.set(this.playerCredits());
        this.purchaseState.set('success');

        window.setTimeout(() => {
          this.applyOptionSelection(option);
          this.closeModal();
        }, 1600);
      },
      error: () => {
        this.purchaseState.set('error');
        this.purchaseError.set('Ocurrió un error al procesar el desbloqueo con el servidor.');
      }
    });
  }

  saveCustomization(): void {
    const deckId = this.deckId();
    if (deckId === null) {
      this.toastService.push('Selección guardada en borrador.', 'success');
      return;
    }

    const selection = this.selection();
    this.deckService.updateCustomization(deckId, selection).subscribe({
      next: () => {
        this.toastService.push('¡Estilo del mazo guardado con éxito! 💾', 'success');
      },
      error: () => {
        this.toastService.push('Error al guardar el estilo en el servidor.', 'error');
      }
    });
  }

  closeModal(): void {
    this.modalLeaving.set(true);
    window.setTimeout(() => {
      this.modalOpen.set(false);
      this.modalLeaving.set(false);
      this.purchasingOption.set(null);
    }, 200);
  }

  private applyOptionSelection(option: DeckCustomizationOption): void {
    const deckId = this.deckId();
    const current = this.selection();
    const updated: DeckCustomizationSelection = { ...current };

    const cat = this.activeCategory();
    if (cat === 'deckBox') updated.deckBox = option.key;
    else if (cat === 'sleeve') updated.sleeve = option.key;
    else if (cat === 'coin') updated.coin = option.key;

    this.selection.set(updated);
    this.persistSelection(
      deckId === null ? DRAFT_DECK_CUSTOMIZATION_KEY : String(deckId),
      updated,
    );

    this.triggerPreviewAnimation();
  }

  private triggerPreviewAnimation(): void {
    this.previewAnimating.set(false);
    window.setTimeout(() => this.previewAnimating.set(true), 0);
    window.setTimeout(() => this.previewAnimating.set(false), 420);
  }

  private getItemDateValue(option: DeckCustomizationOption): number | null {
    const rawDate = option.createdAt ?? option.releaseDate ?? option.date;
    if (rawDate) {
      const parsed = rawDate instanceof Date ? rawDate.getTime() : new Date(rawDate).getTime();
      if (Number.isFinite(parsed)) return parsed;
    }

    if (option.id !== undefined) {
      const numericId = Number(option.id);
      if (Number.isFinite(numericId)) return numericId;
    }

    return null;
  }

  private getItemCost(option: DeckCustomizationOption): number | null {
    const cost = option.cost ?? option.price ?? option.currencyCost ?? option.crystals ?? option.coins;
    return Number.isFinite(Number(cost)) ? Number(cost) : null;
  }

  isItemOwned(option: DeckCustomizationOption): boolean {
    const keyLower = option.key.toLowerCase();
    if (keyLower.includes('default') || keyLower.includes('redblue') || keyLower.includes('blank')) {
      return true;
    }
    return this.ownedKeysLower().has(keyLower);
  }

  private loadDeck(deckId: number): void {
    this.loading.set(true);
    this.error.set('');

    this.deckService.getById(deckId).subscribe({
      next: (deck) => {
        this.deck.set(deck);
        const overrides = loadDeckCustomizationOverrides();
        const serverCustomization = deck.deckBox && deck.sleeve && deck.coin ? {
          deckBox: deck.deckBox,
          sleeve: deck.sleeve,
          coin: deck.coin
        } : null;
        this.selection.set(serverCustomization ?? overrides[String(deckId)] ?? DEFAULT_DECK_CUSTOMIZATION_SELECTION);
        this.loading.set(false);
      },
      error: () => {
        this.deck.set(null);
        this.error.set('No se pudo cargar la baraja.');
        this.loading.set(false);
      },
    });
  }

  private persistSelection(storageKey: string, selection: DeckCustomizationSelection): void {
    const next = { ...loadDeckCustomizationOverrides(), [storageKey]: selection };
    saveDeckCustomizationOverrides(next);
  }
}
