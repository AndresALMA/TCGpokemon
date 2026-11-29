import {
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  HostListener,
  inject,
  signal,
} from '@angular/core';
import { Router } from '@angular/router';
import { Title } from '@angular/platform-browser';
import { forkJoin, of, Subject } from 'rxjs';
import { FormsModule } from '@angular/forms';
import { NgStyle, UpperCasePipe } from '@angular/common';
import { catchError, debounceTime, map } from 'rxjs/operators';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { PokemonCard, SetId } from '../../domain/models/pokemon-card';
import { CardService, BackendCard } from '../../../../core/services/card.service';
import { DictionaryService } from '../../../../core/services/dictionary.service';
import { SessionService } from '../../../../core/services/session.service';
import { BoosterShopService } from '../../../../core/services/booster-shop.service';
import { BattlePassService } from '../../../../core/services/battle-pass.service';
import { CardTiltDirective } from '../../../../shared/directives/card-tilt.directive';

type CollectionFilter = 'all' | 'owned' | 'unowned';
type SortMode = 'number' | 'name' | 'rarity' | 'type';

interface SetSummary {
  id: SetId;
  name: string;
  image: string;
  accent: string;
  owned: number;
  total: number;
  percentage: number;
}

const TYPE_COLORS: Record<string, string> = {
  Fire: '#ef4444',
  Water: '#3b82f6',
  Grass: '#22c55e',
  Lightning: '#eab308',
  Psychic: '#a855f7',
  Fighting: '#f97316',
  Darkness: '#6366f1',
  Metal: '#94a3b8',
  Dragon: '#06b6d4',
  Colorless: '#cbd5e1',
  Fairy: '#ec4899',
};

@Component({
  selector: 'app-pokedex-page',
  templateUrl: './pokedex-page.html',
  styleUrl: './pokedex-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, NgStyle, CardTiltDirective, UpperCasePipe],
})
export class PokedexPage {
  readonly cards = signal<PokemonCard[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');

  readonly selectedCard = signal<PokemonCard | null>(null);
  readonly isFlipped = signal(false);
  readonly tiltX = signal(0);
  readonly tiltY = signal(0);

  private readonly router = inject(Router);
  private readonly session = inject(SessionService);
  private readonly cardService = inject(CardService);
  private readonly dictService = inject(DictionaryService);
  readonly shopService = inject(BoosterShopService);
  private readonly battlePassService = inject(BattlePassService);
  private readonly title = inject(Title);
  private readonly destroyRef = inject(DestroyRef);

  readonly usingFallback = computed(() => this.cardService.usingFallback());

  readonly selectedSet = signal<SetId>('all');
  readonly collectionFilter = signal<CollectionFilter>('all');
  readonly selectedSupertype = signal<string>('all');
  readonly selectedSubtype = signal<string>('all');
  readonly selectedType = signal<string>('all');
  readonly selectedRarity = signal<string>('all');
  readonly nameFilter = signal<string>('');
  private readonly nameSearch$ = new Subject<string>();
  readonly sortAscending = signal(true);
  readonly sortMode = signal<SortMode>('number');
  readonly filtersOpen = signal(false);

  readonly availableTypes = signal<string[]>([]);
  readonly availableSubtypes = signal<string[]>([]);

  getOwnedCount(cardId: string): number {
    return this.shopService.ownedCards()[cardId] ?? 0;
  }

  isNew(cardId: string): boolean {
    return this.shopService.newCardIds().has(cardId);
  }

  isRare(card: PokemonCard): boolean {
    return !!card.rarity && card.rarity.toLowerCase().includes('rare');
  }

  getTypeColor(card: PokemonCard): string {
    const firstType = card.types?.[0] ?? '';
    return TYPE_COLORS[firstType] ?? '#facc15';
  }

  toggleFilters(): void {
    this.filtersOpen.update((v) => !v);
  }

  setSet(value: SetId): void {
    this.selectedSet.set(value);
    this.visibleCount.set(60);
  }

  setCollectionFilter(value: string): void {
    this.collectionFilter.set(value as CollectionFilter);
  }

  setSortMode(value: string): void {
    this.sortMode.set(value as SortMode);
  }

  toggleSort(): void {
    this.sortAscending.update((v) => !v);
  }

  readonly cardsBySet = computed(() => {
    const map = new Map<string, PokemonCard[]>();
    for (const c of this.cards()) {
      const sid = c.set?.id ?? 'unknown';
      if (!map.has(sid)) map.set(sid, []);
      map.get(sid)!.push(c);
    }
    return map;
  });

  readonly selectedSetCards = computed(() => {
    const setId = this.selectedSet();
    return setId === 'all' ? this.cards() : (this.cardsBySet().get(setId) ?? []);
  });

  readonly setSummaries = computed<SetSummary[]>(() => {
    const ownedMap = this.shopService.ownedCards();
    return [...this.cardsBySet().entries()]
      .map(([id, setCards], index) => {
        const first = setCards[0];
        const pack = this.shopService.packs.find((p) => p.setCode === id);
        const owned = setCards.filter((c) => (ownedMap[c.id] ?? 0) > 0).length;
        const total = setCards.length;
        return {
          id,
          name: first?.set?.name || id.toUpperCase(),
          image: pack?.packImage || first?.images?.small || '',
          accent: pack?.themeColor || this.paletteForIndex(index),
          owned,
          total,
          percentage: total ? Math.round((owned / total) * 100) : 0,
        };
      })
      .sort((a, b) => a.name.localeCompare(b.name));
  });

  readonly selectedSetSummary = computed(() => {
    const selected = this.selectedSet();
    if (selected === 'all') return this.allSetsSummary();
    return this.setSummaries().find((set) => set.id === selected) ?? this.allSetsSummary();
  });

  readonly uniqueSupertypes = computed<string[]>(() => {
    const set = new Set<string>();
    this.selectedSetCards().forEach((c) => c.supertype && set.add(c.supertype));
    return [...set].sort();
  });

  readonly availableRarities = computed(() =>
    [
      ...new Set(
        this.selectedSetCards()
          .map((c) => c.rarity)
          .filter((r): r is string => !!r),
      ),
    ].sort(),
  );

  readonly filteredCards = computed<PokemonCard[]>(() => {
    const st = this.selectedSupertype();
    const sb = this.selectedSubtype();
    const tp = this.selectedType();
    const rarity = this.selectedRarity();
    const name = this.nameFilter().toLowerCase().trim();
    const cf = this.collectionFilter();
    const ownedMap = this.shopService.ownedCards();
    const asc = this.sortAscending();
    const sort = this.sortMode();

    return this.selectedSetCards()
      .filter((c) => {
        if (name && !c.name.toLowerCase().includes(name)) return false;
        if (st !== 'all' && c.supertype !== st) return false;
        if (sb !== 'all') {
          const subs = c.subtypes ?? (c.subtype ? [c.subtype] : []);
          if (!subs.includes(sb)) return false;
        }
        if (tp !== 'all' && !c.types?.includes(tp)) return false;
        if (rarity !== 'all' && (c.rarity ?? '') !== rarity) return false;
        const qty = ownedMap[c.id] ?? 0;
        if (cf === 'owned' && qty === 0) return false;
        if (cf === 'unowned' && qty > 0) return false;
        return true;
      })
      .sort((a, b) => {
        const result = this.compareCards(a, b, sort);
        return asc ? result : -result;
      });
  });

  readonly ownedBySet = computed(() => {
    const ownedMap = this.shopService.ownedCards();
    const acc: Record<string, number> = {};
    for (const c of this.cards()) {
      if ((ownedMap[c.id] ?? 0) > 0) {
        const sid = c.set?.id ?? 'unknown';
        acc[sid] = (acc[sid] ?? 0) + 1;
      }
    }
    return acc;
  });

  readonly setTotals = computed(() => {
    const totals: Record<string, number> = {};
    for (const [sid, cards] of this.cardsBySet()) {
      totals[sid] = cards.length;
    }
    return totals;
  });

  readonly totalAll = computed(() => this.selectedSetCards().length);
  readonly totalOwned = computed(() => {
    const ownedMap = this.shopService.ownedCards();
    return this.selectedSetCards().filter((c) => (ownedMap[c.id] ?? 0) > 0).length;
  });
  readonly totalUnowned = computed(() => this.totalAll() - this.totalOwned());
  readonly overallOwned = computed(() => {
    const ownedMap = this.shopService.ownedCards();
    return this.cards().filter((c) => (ownedMap[c.id] ?? 0) > 0).length;
  });

  readonly hasActiveFilters = computed(
    () =>
      this.collectionFilter() !== 'all' ||
      this.selectedSupertype() !== 'all' ||
      this.selectedSubtype() !== 'all' ||
      this.selectedType() !== 'all' ||
      this.selectedRarity() !== 'all' ||
      this.nameFilter().trim() !== '',
  );

  readonly visibleCount = signal(60);
  readonly visibleCards = computed(() => this.filteredCards().slice(0, this.visibleCount()));

  loadMore(): void {
    this.visibleCount.update((n) => n + 60);
  }

  setSupertype(value: string): void {
    this.selectedSupertype.set(value);
  }

  setSubtype(value: string): void {
    this.selectedSubtype.set(value);
  }

  setType(value: string): void {
    this.selectedType.set(value);
  }

  setRarity(value: string): void {
    this.selectedRarity.set(value);
  }

  setNameFilter(value: string): void {
    this.nameSearch$.next(value);
  }

  clearFilters(): void {
    this.collectionFilter.set('all');
    this.selectedSupertype.set('all');
    this.selectedSubtype.set('all');
    this.selectedType.set('all');
    this.selectedRarity.set('all');
    this.nameFilter.set('');
    this.visibleCount.set(60);
  }

  @HostListener('document:keydown.escape')
  onEscKey(): void {
    if (this.selectedCard()) this.closeCard();
  }

  constructor() {
    this.title.setTitle('Cartadex | Pokemon TCG');
    if (!this.session.currentPlayer()) {
      this.router.navigate(['/auth/login']);
      return;
    }
    this.nameSearch$
      .pipe(debounceTime(300), takeUntilDestroyed(this.destroyRef))
      .subscribe((v) => this.nameFilter.set(v));
    this.battlePassService.load();
    this.loadCards();
    this.loadDictionaries();
  }

  private loadDictionaries(): void {
    forkJoin({
      types: this.dictService.getTypes().pipe(catchError(() => of([] as string[]))),
      subtypes: this.dictService.getSubtypes().pipe(catchError(() => of([] as string[]))),
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(({ types, subtypes }) => {
        if (types.length) this.availableTypes.set(types);
        if (subtypes.length) this.availableSubtypes.set(subtypes);
      });
  }

  private loadCards(): void {
    this.cardService
      .getAll()
      .pipe(
        map((backendCards) => backendCards.map((c) => this.mapToPokedexCard(c))),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (cards) => this.initCards(cards),
        error: () => {
          this.error.set('No se pudo cargar el catalogo. ¿Esta el backend corriendo?');
          this.loading.set(false);
        },
      });
  }

  private mapToPokedexCard(c: BackendCard): PokemonCard {
    const large = (c.imageUrl ?? '').replace('_hq.png', '_hires.png');
    const small = large.replace('_hires.png', '.png');
    return {
      id: c.id,
      name: c.name,
      supertype: c.supertype,
      rarity: c.rarity ?? '',
      artist: c.artist ?? '',
      hp: c.hp?.toString() ?? '',
      types: c.types ?? [],
      subtypes: c.subtypes ?? [],
      evolvesFrom: c.evolvesFrom ?? '',
      attacks: c.attacks ?? [],
      certificationStatus: c.certificationStatus,
      set: {
        id: c.setCode,
        name: c.setName,
        ptcgoCode: c.setCode?.toUpperCase() ?? '',
        series: '',
        releaseDate: '',
      },
      images: { small, large },
    };
  }

  private initCards(allCards: PokemonCard[]): void {
    this.cards.set(allCards);
    if (this.selectedSet() !== 'all' && !this.cardsBySet().has(this.selectedSet())) {
      this.selectedSet.set('all');
    }
    if (this.availableTypes().length === 0) {
      this.availableTypes.set([...new Set(allCards.flatMap((c) => c.types ?? []))].sort());
    }
    if (this.availableSubtypes().length === 0) {
      this.availableSubtypes.set(
        [...new Set(allCards.flatMap((c) => c.subtypes ?? (c.subtype ? [c.subtype] : [])))].sort(),
      );
    }
    this.loading.set(false);
  }

  openCard(card: PokemonCard): void {
    this.selectedCard.set(card);
    this.isFlipped.set(false);
    this.tiltX.set(0);
    this.tiltY.set(0);
  }

  closeCard(): void {
    const card = this.selectedCard();
    if (card) this.shopService.dismissNew(card.id);
    this.selectedCard.set(null);
    this.isFlipped.set(false);
  }

  toggleFlip(): void {
    this.isFlipped.update((v) => !v);
  }

  onCardMouseMove(event: MouseEvent): void {
    if (this.isFlipped()) return;
    const target = event.currentTarget as HTMLElement;
    const rect = target.getBoundingClientRect();
    const x = event.clientX - rect.left;
    const y = event.clientY - rect.top;
    const cx = rect.width / 2;
    const cy = rect.height / 2;
    this.tiltY.set(((x - cx) / cx) * 18);
    this.tiltX.set(-((y - cy) / cy) * 18);
  }

  onCardMouseLeave(): void {
    this.tiltX.set(0);
    this.tiltY.set(0);
  }

  private readonly SET_LOGOS: Record<string, string> = {
    xy1: '/img/sets/xy1-logo.png',
    bw10: '/img/sets/bw10-logo.png',
    sv3pt5: '/img/sets/sv3pt5-logo.png',
  };

  readonly selectedCardSetLogo = computed(() => {
    const setId = this.selectedCard()?.set?.id ?? '';
    return this.SET_LOGOS[setId] ?? null;
  });

  readonly cardTiltStyle = computed(() => ({
    transform: `rotateX(${this.tiltX()}deg) rotateY(${this.tiltY()}deg) scale3d(1.04,1.04,1.04)`,
    transition: 'transform 0.1s ease-out',
  }));

  readonly cardNumberMap = computed(() => {
    const map = new Map<string, string>();
    for (const c of this.cards()) {
      const num = (c.id.split('-')[1] || '0').toString().padStart(3, '0');
      map.set(c.id, num);
    }
    return map;
  });

  readonly cardNumber = (card: PokemonCard): string => this.cardNumberMap().get(card.id) ?? '000';

  private allSetsSummary(): SetSummary {
    const total = this.cards().length;
    const owned = this.overallOwned();
    return {
      id: 'all',
      name: 'Todas las colecciones',
      image: '',
      accent: '#facc15',
      owned,
      total,
      percentage: total ? Math.round((owned / total) * 100) : 0,
    };
  }

  private compareCards(a: PokemonCard, b: PokemonCard, mode: SortMode): number {
    if (mode === 'name') return a.name.localeCompare(b.name);
    if (mode === 'rarity')
      return (
        (a.rarity ?? '').localeCompare(b.rarity ?? '') ||
        this.cardNumberValue(a) - this.cardNumberValue(b)
      );
    if (mode === 'type') {
      const typeA = a.types?.[0] ?? a.supertype ?? '';
      const typeB = b.types?.[0] ?? b.supertype ?? '';
      return typeA.localeCompare(typeB) || this.cardNumberValue(a) - this.cardNumberValue(b);
    }
    return this.cardNumberValue(a) - this.cardNumberValue(b);
  }

  private cardNumberValue(card: PokemonCard): number {
    const number = Number.parseInt(card.id.split('-')[1] ?? '0', 10);
    return Number.isFinite(number) ? number : 0;
  }

  private paletteForIndex(index: number): string {
    const palette = ['#38bdf8', '#22c55e', '#f97316', '#a78bfa', '#facc15', '#fb7185'];
    return palette[index % palette.length];
  }
}
