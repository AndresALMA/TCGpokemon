import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  HostListener,
  OnInit,
  computed,
  inject,
  signal,
  effect,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Title } from '@angular/platform-browser';
import { ActivatedRoute, NavigationEnd, Router } from '@angular/router';
import { Subject } from 'rxjs';
import { debounceTime, filter } from 'rxjs/operators';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CardService, BackendCard } from '../../../../core/services/card.service';
import { DeckService } from '../../../../core/services/deck.service';
import { DictionaryService } from '../../../../core/services/dictionary.service';
import { SessionService } from '../../../../core/services/session.service';
import { BoosterShopService } from '../../../../core/services/booster-shop.service';
import { Deck } from '../../../../shared/models/deck.model';
import {
  DEFAULT_DECK_STYLE_KEY,
  DECK_STYLE_STORAGE_KEY,
  deckStyleImageFor,
} from '../../data/deck-style-options';
import {
  DEFAULT_DECK_CUSTOMIZATION_SELECTION,
  DRAFT_DECK_CUSTOMIZATION_KEY,
  loadDeckCustomizationOverrides,
  saveDeckCustomizationOverrides,
  getCustomizationOption,
  DeckCustomizationSelection,
} from '../../data/deck-customization-options';
import { CardTiltDirective } from '../../../../shared/directives/card-tilt.directive';
import { FlyingCardLayer } from '../../../../shared/components/flying-card-layer/flying-card-layer';

interface DeckEntry {
  card: BackendCard;
  quantity: number;
}

interface DeckCardPreview {
  id: string;
  name?: string;
  imageUrl?: string;
  quantity: number;
}

interface DeckVisualTile {
  key: string;
  name: string;
  imageUrl: string;
  deck: Deck | null;
}

type DeckCardLike = { id: string; name?: string; imageUrl?: string };
type DeckFilter = 'recent' | 'favorites' | 'all';
type EditorCardType = 'all' | 'pokemon' | 'trainer' | 'energy';
type EditorSortMode = 'evolution' | 'name' | 'set';
type CollectionSupertypeFilter = '' | 'pokemon' | 'trainer' | 'energy';
type CardDropZone = 'collection' | 'deck' | null;
type SelectedCardTransition = '' | 'previous' | 'next';

const FAVORITE_DECKS_KEY = 'pokemon_tcg_favorite_deck_tiles';
const ACTIVE_DECK_KEY = 'pokemon_tcg_active_deck_id';
const DECK_COUNT_KEY = (playerId: number) => `pokemon_tcg_deck_count_${playerId}`;

@Component({
  selector: 'app-deck-builder-page',
  imports: [FormsModule, CardTiltDirective, FlyingCardLayer],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './deck-builder-page.html',
})
export class DeckBuilderPage implements OnInit {
  private cardService = inject(CardService);
  private deckService = inject(DeckService);
  private dictionaryService = inject(DictionaryService);
  private session = inject(SessionService);
  private boosterShop = inject(BoosterShopService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private titleService = inject(Title);

  allCards = signal<BackendCard[]>([]);
  entries = signal<DeckEntry[]>([]);
  decks = signal<Deck[]>([]);
  selectedDeckId = signal<number | null>(null);
  selectedDeckTileKey = signal('');
  activeDeckId = signal<number | null>(null);
  activeDeckFilter = signal<DeckFilter>('all');
  activeEditorType = signal<EditorCardType>('pokemon');
  editorSortMode = signal<EditorSortMode>('evolution');
  favoriteDeckKeys = signal<Set<string>>(new Set());
  deckStyleOverrides = signal<Record<string, string>>({});
  deckCustomizationOverrides = signal<Record<string, DeckCustomizationSelection>>({});
  deckName = signal('Mi mazo');
  loading = signal(false);
  saving = signal(false);
  renaming = signal(false);
  editingDeckName = signal(false);
  deleting = signal(false);
  duplicating = signal(false);
  error = signal('');

  filterName = signal('');
  filterSetId = signal('');
  filterType = signal('');
  filterSupertype = signal<CollectionSupertypeFilter>('');
  filterSubtype = signal('');
  filterRarity = signal('');
  showFilterPanel = signal(false);
  selectedCard = signal<BackendCard | null>(null);
  selectedCardOutgoing = signal<BackendCard | null>(null);
  selectedGalleryCard = signal<DeckCardPreview | null>(null);
  selectedCardTransition = signal<SelectedCardTransition>('');
  selectedCardTransitioning = signal(false);
  draggedCardId = signal<string | null>(null);
  activeDropZone = signal<CardDropZone>(null);
  deckPreviewPulsing = signal(false);
  deckPreviewIncoming = signal(false);
  deckCounterBumping = signal(false);
  highlightedDeckType = signal<EditorCardType | null>(null);
  recentlyAddedCardId = signal<string | null>(null);
  invalidAddCardId = signal<string | null>(null);
  invalidAddMessage = signal('');
  createDeckMode = signal(false);
  availableTypes = signal<string[]>([]);
  availableSubtypes = signal<string[]>([]);
  availableRarities = signal<string[]>([]);
  activeMobileSection = signal<'collection' | 'deck'>('collection');

  private readonly nameSearch$ = new Subject<string>();
  private readonly deckSearch$ = new Subject<string>();
  deckSearch = signal('');
  private readonly destroyRef = inject(DestroyRef);
  private selectedCardTransitionTimer: ReturnType<typeof setTimeout> | null = null;
  private deckFeedbackTimer: ReturnType<typeof setTimeout> | null = null;
  private deckMiniRevealTimer: ReturnType<typeof setTimeout> | null = null;
  private invalidAddFeedbackTimer: ReturnType<typeof setTimeout> | null = null;
  private deckCardClickTimer: ReturnType<typeof setTimeout> | null = null;
  private activeFlyingCardFlights = 0;
  private readonly activeFlyingCardCleanups = new Set<() => void>();
  private readonly deckCardClickDelayMs = 220;

  editDeckId = signal<number | null>(null);
  currentUrl = signal('');
  showImportModal = signal(false);
  importText = signal('');
  importErrors = signal<string[]>([]);
  isPublicDeck = signal(false);

  readonly Number = Number;

  constructor() {
    this.destroyRef.onDestroy(() => {
      this.clearFlyingCardAnimations();
      this.clearPendingDeckCardClick();
    });
  }

  showDeckEditor = computed(
    () =>
      this.createDeckMode() ||
      this.editDeckId() !== null ||
      this.currentUrl().startsWith('/deck-builder/new'),
  );

  selectedDeck = computed(() => {
    const selectedId = this.selectedDeckId();
    if (selectedId === null) return null;
    return this.decks().find((deck) => Number(deck.id) === selectedId) ?? null;
  });

  deckVisualTiles = computed<DeckVisualTile[]>(() => {
    return this.decks().map((deck) => ({
      key: `deck-${deck.id}`,
      name: deck.name,
      imageUrl: this.deckStyleImageForDeck(Number(deck.id)),
      deck,
    }));
  });

  visibleDeckTiles = computed(() => {
    const search = this.deckSearch().trim().toLowerCase();
    let tiles = this.deckVisualTiles();
    if (this.activeDeckFilter() === 'favorites') {
      tiles = tiles.filter((tile) => this.isFavorite(tile.key));
    }
    if (search) {
      tiles = tiles.filter((tile) => tile.name.toLowerCase().includes(search));
    }
    return tiles;
  });

  selectedDeckTile = computed(() => {
    const key = this.selectedDeckTileKey();
    if (!key) return null;
    return this.deckVisualTiles().find((tile) => tile.key === key) ?? null;
  });

  selectedDeckCardPreviews = computed<DeckCardPreview[]>(() => {
    const selected = this.selectedDeck() ?? this.selectedDeckTile()?.deck;
    if (!selected) return [];

    const grouped = new Map<string, DeckCardPreview>();
    for (const card of selected.cards as DeckCardLike[]) {
      const current = grouped.get(card.id);
      if (current) {
        current.quantity += 1;
        if (!current.name && card.name) current.name = card.name;
        if (!current.imageUrl && card.imageUrl) current.imageUrl = card.imageUrl;
        continue;
      }

      grouped.set(card.id, {
        id: card.id,
        name: card.name,
        imageUrl: card.imageUrl,
        quantity: 1,
      });
    }

    return [...grouped.values()];
  });

  ownedCatalogCards = computed(() =>
    this.allCards().filter(
      (card) =>
        card.certificationStatus === 'CERTIFIED' &&
        (this.isBasicEnergy(card) || this.collectionCardQuantity(card.id) > 0),
    ),
  );

  filteredCards = computed(() => {
    const name = this.filterName().toLowerCase();
    const setId = this.filterSetId();
    const type = this.filterType();
    const supertype = this.filterSupertype();
    const subtype = this.filterSubtype();
    const rarity = this.filterRarity();
    return this.ownedCatalogCards()
      .filter((c) => {
        if (c.certificationStatus !== 'CERTIFIED') return false;
        // Todas las cartas certificadas están disponibles para armar mazos,
        // independientemente del Pokédex/colección (el Pokédex es cosmético y
        // no condiciona la jugabilidad).
        if (name && !c.name.toLowerCase().includes(name)) return false;
        if (setId && c.setCode !== setId) return false;
        if (type && !(c.types ?? []).includes(type)) return false;
        if (supertype === 'pokemon' && !this.isPokemonCard(c)) return false;
        if (supertype === 'trainer' && c.supertype !== 'Trainer') return false;
        if (supertype === 'energy' && c.supertype !== 'Energy') return false;
        if (subtype && !(c.subtypes ?? []).includes(subtype)) return false;
        if (rarity && c.rarity !== rarity) return false;
        return true;
      })
      .sort((a, b) => this.compareCards(a, b));
  });
  availableSets = computed(() =>
    [
      ...new Set(
        this.ownedCatalogCards()
          .map((card) => card.setCode)
          .filter(Boolean),
      ),
    ].sort((a, b) => a.localeCompare(b)),
  );
  activeCollectionFilterCount = computed(
    () =>
      [
        this.filterSupertype(),
        this.filterType(),
        this.filterSubtype(),
        this.filterRarity(),
        this.filterSetId(),
      ].filter(Boolean).length,
  );

  totalCards = computed(() => this.entries().reduce((s, e) => s + e.quantity, 0));
  pokemonCount = computed(() => this.countEntriesBySupertype('pokemon'));
  trainerCount = computed(() => this.countEntriesBySupertype('trainer'));
  energyCount = computed(() => this.countEntriesBySupertype('energy'));
  visibleDeckEntries = computed(() => {
    const type = this.activeEditorType();
    if (type === 'all') return this.entries();
    return this.entries().filter((entry) => {
      if (type === 'pokemon') return this.isPokemonCard(entry.card);
      if (type === 'trainer') return entry.card.supertype === 'Trainer';
      if (type === 'energy') return entry.card.supertype === 'Energy';
      return true;
    });
  });
  selectedCardQuantity = computed(() => {
    const card = this.selectedCard();
    return card ? this.totalByName(card.name) : 0;
  });
  selectedCardAvailable = computed(() => {
    const card = this.selectedCard();
    return card ? this.availableCopies(card) : 0;
  });

  progressWidth = computed(() => Math.min((this.totalCards() / 60) * 100, 100));

  validationErrors = computed(() => {
    const entries = this.entries();
    const total = this.totalCards();
    const errors: string[] = [];

    if (total !== 60) {
      errors.push(`Necesitás exactamente 60 cartas (tenés ${total})`);
    }

    const hasBasicPokemon = entries.some(
      (e) => this.isPokemonCard(e.card) && (e.card.subtypes ?? []).includes('Basic'),
    );
    if (!hasBasicPokemon) {
      errors.push('Necesitás al menos 1 Pokémon Básico');
    }

    const uncertifiedNames = [
      ...new Set(
        entries
          .filter((entry) => entry.card.certificationStatus !== 'CERTIFIED')
          .map((entry) => entry.card.name),
      ),
    ].sort();
    if (uncertifiedNames.length > 0) {
      errors.push(`El mazo contiene cartas no certificadas: ${uncertifiedNames.join(', ')}`);
    }

    const overOwned = entries
      .filter(
        (entry) =>
          !this.isBasicEnergy(entry.card) &&
          entry.quantity > this.collectionCardQuantity(entry.card.id),
      )
      .map(
        (entry) =>
          `${entry.card.name} (${entry.quantity}/${this.collectionCardQuantity(entry.card.id)})`,
      );
    if (overOwned.length > 0) {
      errors.push(`No tenes suficientes copias en tu coleccion: ${overOwned.join(', ')}`);
    }

    const nameCounts = new Map<string, number>();
    for (const entry of entries) {
      if (this.isBasicEnergy(entry.card)) continue;
      const count = nameCounts.get(entry.card.name) ?? 0;
      nameCounts.set(entry.card.name, count + entry.quantity);
    }
    for (const [name, count] of nameCounts) {
      if (count > 4) {
        errors.push(`Máximo 4 copias de "${name}" (tenés ${count})`);
      }
    }

    const aceSpecTotal = entries
      .filter((e) => this.isAceSpec(e.card))
      .reduce((s, e) => s + e.quantity, 0);
    if (aceSpecTotal > 1) {
      errors.push('Solo 1 AS TÁCTICO (ACE SPEC) por mazo');
    }

    const specialEnergyTotal = entries
      .filter((e) => e.card.supertype === 'Energy' && (e.card.subtypes ?? []).includes('Special'))
      .reduce((s, e) => s + e.quantity, 0);
    if (specialEnergyTotal > 4) {
      errors.push(`Máximo 4 Energías Especiales (tenés ${specialEnergyTotal})`);
    }

    return errors;
  });

  isValid = computed(() => this.validationErrors().length === 0 && this.energyWarnings().length === 0);

  /**
   * Non-blocking playability check (house rule, not official TCG): every Pokémon with attacks
   * should have at least one attack payable with the energy types present in the deck. Colorless
   * costs accept any energy; Rainbow Energy covers any type; Double Colorless gives no typed
   * coverage. Returns one warning per Pokémon that can never attack with the current energies.
   */
  energyWarnings = computed<string[]>(() => {
    const entries = this.entries();
    const hasAnyEnergy = entries.some((e) => e.card.supertype === 'Energy' && e.quantity > 0);
    const availableTypes = new Set<string>();
    let hasRainbow = false;
    for (const e of entries) {
      if (e.card.supertype !== 'Energy' || e.quantity <= 0) continue;
      const name = e.card.name ?? '';
      if (name === 'Rainbow Energy') {
        hasRainbow = true;
      } else if (name !== 'Double Colorless Energy') {
        availableTypes.add(this.energyTypeFromName(name));
      }
    }

    const covers = (unit: string): boolean =>
      unit === 'Colorless' ? hasAnyEnergy : availableTypes.has(unit) || hasRainbow;
    const attackPlayable = (cost: string[] | undefined): boolean =>
      !cost || cost.length === 0 ? true : cost.every(covers);

    const warnings: string[] = [];
    const seen = new Set<string>();
    for (const e of entries) {
      if (!this.isPokemonCard(e.card)) continue;
      const attacks = e.card.attacks ?? [];
      if (attacks.length === 0 || seen.has(e.card.name)) continue;
      if (attacks.some((a) => attackPlayable(a.cost))) continue;
      seen.add(e.card.name);
      const missing = [
        ...new Set(
          attacks.flatMap((a) => a.cost ?? []).filter((u) => u !== 'Colorless' && !covers(u)),
        ),
      ];
      const detail = missing.length
        ? ` (falta energía ${missing.map((t) => this.energyTypeLabel(t)).join(', ')})`
        : '';
      warnings.push(`${e.card.name} no puede atacar con las energías del mazo${detail}`);
    }
    return warnings;
  });

  /** "Basic Fighting Energy" / "Fighting Energy" -> "Fighting" (mirrors the engine's extractType). */
  private energyTypeFromName(name: string): string {
    let n = name;
    if (n.startsWith('Basic ')) n = n.slice('Basic '.length);
    if (n.endsWith(' Energy')) n = n.slice(0, -' Energy'.length);
    return n;
  }

  private energyTypeLabel(type: string): string {
    const labels: Record<string, string> = {
      Fire: 'Fuego',
      Water: 'Agua',
      Grass: 'Planta',
      Lightning: 'Rayo',
      Psychic: 'Psíquica',
      Fighting: 'Lucha',
      Darkness: 'Oscura',
      Metal: 'Metálica',
      Fairy: 'Hada',
      Dragon: 'Dragón',
      Colorless: 'Incolora',
    };
    return labels[type] ?? type;
  }

  ngOnInit(): void {
    const player = this.session.currentPlayer();
    if (!player) {
      this.router.navigate(['/auth/login']);
      return;
    }
    this.loadDeckUiPreferences();
    this.nameSearch$
      .pipe(debounceTime(300), takeUntilDestroyed(this.destroyRef))
      .subscribe((v) => this.filterName.set(v));
    this.deckSearch$
      .pipe(debounceTime(300), takeUntilDestroyed(this.destroyRef))
      .subscribe((v) => this.deckSearch.set(v));
    this.currentUrl.set(this.router.url);
    this.applyRouteModeFromUrl(this.router.url);
    this.router.events
      .pipe(
        filter((event): event is NavigationEnd => event instanceof NavigationEnd),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((event) => {
        this.currentUrl.set(event.urlAfterRedirects);
        this.applyRouteModeFromUrl(event.urlAfterRedirects);
      });
    this.loadCards();
    this.loadTypes();
    this.cardService
      .grantCardsToPlayer(Number(player.id), this.boosterShop.ownedCards())
      .subscribe({ error: () => {} });
  }

  private applyRouteModeFromUrl(url: string): void {
    const match = url.match(/^\/deck-builder\/([^/?#]+)/);
    const idParam = match?.[1] ?? null;
    this.createDeckMode.set(idParam === 'new');
    this.editDeckId.set(idParam && idParam !== 'new' ? Number(idParam) : null);

    if (this.createDeckMode()) {
      const playerId = Number(this.session.currentPlayer()?.id ?? 0);
      const count = Number(localStorage.getItem(DECK_COUNT_KEY(playerId)) ?? 0) + 1;
      this.deckName.set(`Mazo #${count}`);
      this.entries.set([]);
      this.selectedDeckId.set(null);
      this.selectedDeckTileKey.set('');
      this.activeDeckId.set(null);
      this.isPublicDeck.set(false);
      this.titleService.setTitle('Crear mazo — Pokémon TCG');
      return;
    }

    if (this.editDeckId() !== null) {
      this.titleService.setTitle('Editar mazo — Pokémon TCG');
    } else {
      this.titleService.setTitle('Nuevo mazo — Pokémon TCG');
    }

    this.loadDecks();
  }

  private loadDecks(): void {
    const player = this.session.currentPlayer();
    if (!player) return;
    if (typeof this.deckService.getByPlayer !== 'function') return;
    this.loading.set(true);
    this.error.set('');
    this.deckService.getByPlayer(Number(player.id)).subscribe({
      next: (decks) => {
        this.decks.set(decks);

        // Sync database customizations to localStorage & signal
        const overrides = { ...this.deckCustomizationOverrides() };
        for (const deck of decks) {
          const existingOverride = overrides[String(deck.id)];
          overrides[String(deck.id)] = {
            deckBox:
              deck.deckBox ||
              existingOverride?.deckBox ||
              DEFAULT_DECK_CUSTOMIZATION_SELECTION.deckBox,
            sleeve:
              deck.sleeve ||
              existingOverride?.sleeve ||
              DEFAULT_DECK_CUSTOMIZATION_SELECTION.sleeve,
            coin: deck.coin || existingOverride?.coin || DEFAULT_DECK_CUSTOMIZATION_SELECTION.coin,
          };
        }
        this.deckCustomizationOverrides.set(overrides);
        saveDeckCustomizationOverrides(overrides);

        const editId = this.editDeckId();
        const storedActiveId = this.loadActiveDeckId(decks.map((d) => Number(d.id)));
        const initial = editId ?? storedActiveId ?? (decks.length > 0 ? Number(decks[0].id) : null);
        this.selectedDeckId.set(initial);
        this.selectedDeckTileKey.set(initial !== null ? `deck-${initial}` : '');
        this.activeDeckId.set(storedActiveId ?? initial);
        const selected = decks.find((deck) => Number(deck.id) === initial);
        if (selected) {
          this.deckName.set(selected.name);
          this.isPublicDeck.set(selected.isPublic ?? false);
        }
        this.loading.set(false);
      },
      error: () => {
        this.error.set('No se pudieron cargar las barajas.');
        this.loading.set(false);
      },
    });
  }

  selectDeck(deck: Deck): void {
    this.selectedDeckId.set(Number(deck.id));
    this.selectedDeckTileKey.set(`deck-${deck.id}`);
    this.deckName.set(deck.name);
    this.editingDeckName.set(false);
  }

  selectDeckTile(tile: DeckVisualTile): void {
    this.selectedDeckTileKey.set(tile.key);
    this.editingDeckName.set(false);
    if (tile.deck) {
      this.selectedDeckId.set(Number(tile.deck.id));
      this.deckName.set(tile.deck.name);
      return;
    }

    this.selectedDeckId.set(null);
    this.deckName.set(tile.name);
  }

  setDeckFilter(filter: DeckFilter): void {
    this.activeDeckFilter.set(filter);
  }

  goBackToDeckGallery(): void {
    this.router.navigate(['/deck-builder']);
  }

  startNewDeck(): void {
    this.router.navigateByUrl('/deck-builder/new');
  }

  setEditorType(type: EditorCardType): void {
    this.activeEditorType.set(type);
  }

  setEditorSortMode(mode: EditorSortMode): void {
    this.editorSortMode.set(mode);
  }

  /** Sort options for the custom collection-sort dropdown. */
  readonly sortModeOptions: ReadonlyArray<{ value: EditorSortMode; label: string }> = [
    { value: 'evolution', label: 'ORDENAR POR: CADENA DE EVOLUCION (A-Z)' },
    { value: 'name', label: 'ORDENAR POR: NOMBRE (A-Z)' },
    { value: 'set', label: 'ORDENAR POR: SET' },
  ];

  sortMenuOpen = signal(false);

  sortModeLabel(mode: EditorSortMode): string {
    return this.sortModeOptions.find((option) => option.value === mode)?.label ?? '';
  }

  toggleSortMenu(): void {
    this.sortMenuOpen.update((open) => !open);
  }

  selectSortMode(mode: EditorSortMode): void {
    this.setEditorSortMode(mode);
    this.sortMenuOpen.set(false);
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (!this.sortMenuOpen()) return;
    const target = event.target as HTMLElement | null;
    if (!target?.closest('.deck-edit-sort')) {
      this.sortMenuOpen.set(false);
    }
  }

  @HostListener('document:keydown.escape')
  onEscapeKey(): void {
    if (this.sortMenuOpen()) {
      this.sortMenuOpen.set(false);
    }
  }

  toggleFilterPanel(): void {
    this.showFilterPanel.update((open) => !open);
  }

  closeFilterPanel(): void {
    this.showFilterPanel.set(false);
  }

  clearCollectionFilters(): void {
    this.filterSupertype.set('');
    this.filterType.set('');
    this.filterSubtype.set('');
    this.filterRarity.set('');
    this.filterSetId.set('');
  }

  setCollectionSupertype(supertype: CollectionSupertypeFilter): void {
    this.filterSupertype.set(this.filterSupertype() === supertype ? '' : supertype);
  }

  setCollectionType(type: string): void {
    this.filterType.set(this.filterType() === type ? '' : type);
  }

  setCollectionSubtype(subtype: string): void {
    this.filterSubtype.set(this.filterSubtype() === subtype ? '' : subtype);
  }

  setCollectionRarity(rarity: string): void {
    this.filterRarity.set(this.filterRarity() === rarity ? '' : rarity);
  }

  setCollectionSet(setCode: string): void {
    this.filterSetId.set(this.filterSetId() === setCode ? '' : setCode);
  }

  selectCard(card: BackendCard): void {
    this.clearSelectedCardTransition();
    this.selectedCard.set(card);
  }

  openCardPreview(card: BackendCard, event: MouseEvent): void {
    event.stopPropagation();
    this.selectCard(card);
  }

  queueDeckCardRemoval(cardId: string): void {
    this.clearPendingDeckCardClick();
    this.deckCardClickTimer = setTimeout(() => {
      this.removeCard(cardId);
      this.deckCardClickTimer = null;
    }, this.deckCardClickDelayMs);
  }

  openDeckCardPreview(card: BackendCard, event: MouseEvent): void {
    this.clearPendingDeckCardClick();
    this.openCardPreview(card, event);
  }

  dealAnimationDelay(index: number): number {
    return Math.min(index, 24) * 28;
  }

  startCardDrag(card: BackendCard, source: 'collection' | 'deck', event: DragEvent): void {
    const transfer = event.dataTransfer;
    if (!transfer) return;

    transfer.effectAllowed = 'move';
    transfer.setData('text/plain', card.id);
    transfer.setData('application/x-pokemon-card-id', card.id);
    transfer.setData('application/x-pokemon-card-source', source);
    transfer.setDragImage(this.createCardDragPreview(card), 90, 126);

    this.draggedCardId.set(card.id);
  }

  updateCardDropZone(zone: CardDropZone, event: DragEvent): void {
    if (!event.dataTransfer) return;
    event.preventDefault();
    event.dataTransfer.dropEffect = 'move';
    this.activeDropZone.set(zone);
  }

  clearCardDropZone(): void {
    this.activeDropZone.set(null);
  }

  handleCardDrop(zone: 'collection' | 'deck', event: DragEvent): void {
    event.preventDefault();
    const transfer = event.dataTransfer;
    if (!transfer) return;

    const cardId =
      transfer.getData('application/x-pokemon-card-id') || transfer.getData('text/plain');
    if (!cardId) {
      this.clearCardDropZone();
      return;
    }

    const card = this.allCards().find((candidate) => candidate.id === cardId);
    if (!card) {
      this.clearCardDropZone();
      return;
    }

    if (zone === 'deck') {
      this.addCard(card);
    } else {
      this.removeCard(card.id);
    }

    this.clearCardDropZone();
  }

  endCardDrag(): void {
    this.draggedCardId.set(null);
    this.clearCardDropZone();
  }

  private createCardDragPreview(card: BackendCard): HTMLElement {
    const preview = document.createElement('div');
    preview.style.position = 'fixed';
    preview.style.left = '-1000px';
    preview.style.top = '-1000px';
    preview.style.width = '180px';
    preview.style.padding = '10px';
    preview.style.border = '4px solid #d70710';
    preview.style.borderRadius = '12px';
    preview.style.background = 'rgba(10, 10, 10, 0.96)';
    preview.style.boxShadow = '0 16px 26px rgba(0, 0, 0, 0.55)';
    preview.style.boxSizing = 'border-box';
    preview.style.display = 'grid';
    preview.style.gap = '8px';
    preview.style.justifyItems = 'center';
    preview.style.pointerEvents = 'none';

    const imageWrap = document.createElement('div');
    imageWrap.style.width = '152px';
    imageWrap.style.aspectRatio = '2.5 / 3.5';
    imageWrap.style.overflow = 'hidden';
    imageWrap.style.borderRadius = '8px';
    imageWrap.style.background = '#f7f7f3';
    imageWrap.style.boxShadow = '0 6px 12px rgba(0, 0, 0, 0.35)';

    if (card.imageUrl) {
      const img = document.createElement('img');
      img.src = card.imageUrl;
      img.alt = card.name;
      img.style.width = '100%';
      img.style.height = '100%';
      img.style.objectFit = 'cover';
      img.style.display = 'block';
      imageWrap.appendChild(img);
    } else {
      const fallback = document.createElement('div');
      fallback.textContent = card.name;
      fallback.style.display = 'grid';
      fallback.style.width = '100%';
      fallback.style.height = '100%';
      fallback.style.placeItems = 'center';
      fallback.style.padding = '12px';
      fallback.style.background = '#fff';
      fallback.style.color = '#303238';
      fallback.style.fontSize = '12px';
      fallback.style.fontWeight = '900';
      fallback.style.textAlign = 'center';
      imageWrap.appendChild(fallback);
    }

    const label = document.createElement('div');
    label.textContent = card.name;
    label.style.width = '100%';
    label.style.color = '#ffffff';
    label.style.fontSize = '12px';
    label.style.fontWeight = '900';
    label.style.textAlign = 'center';
    label.style.lineHeight = '1.1';
    label.style.whiteSpace = 'normal';

    preview.appendChild(imageWrap);
    preview.appendChild(label);

    document.body.appendChild(preview);
    requestAnimationFrame(() => preview.remove());
    return preview;
  }

  closeSelectedCard(): void {
    this.selectedCard.set(null);
    this.clearSelectedCardTransition();
  }

  openGalleryCardPreview(card: DeckCardPreview): void {
    this.clearSelectedCardTransition();
    this.selectedGalleryCard.set(card);
  }

  closeGalleryCardPreview(): void {
    this.selectedGalleryCard.set(null);
  }

  showPreviousCard(): void {
    if (this.selectedCardTransitioning()) return;
    const card = this.selectedCard();
    const cards = this.filteredCards();
    if (!card || cards.length === 0) return;
    const currentIndex = Math.max(
      0,
      cards.findIndex((candidate) => candidate.id === card.id),
    );
    const nextIndex = (currentIndex - 1 + cards.length) % cards.length;
    this.applySelectedCardTransition(cards[nextIndex], 'previous');
  }

  showNextCard(): void {
    if (this.selectedCardTransitioning()) return;
    const card = this.selectedCard();
    const cards = this.filteredCards();
    if (!card || cards.length === 0) return;
    const currentIndex = Math.max(
      0,
      cards.findIndex((candidate) => candidate.id === card.id),
    );
    const nextIndex = (currentIndex + 1) % cards.length;
    this.applySelectedCardTransition(cards[nextIndex], 'next');
  }

  private applySelectedCardTransition(
    card: BackendCard,
    direction: Exclude<SelectedCardTransition, ''>,
  ): void {
    const outgoing = this.selectedCard();
    this.clearSelectedCardTransition();
    this.selectedCardOutgoing.set(outgoing);
    this.selectedCardTransition.set(direction);
    this.selectedCardTransitioning.set(true);
    this.selectedCard.set(card);
    this.selectedCardTransitionTimer = setTimeout(() => {
      this.clearSelectedCardTransition();
    }, 620);
  }

  private clearSelectedCardTransition(): void {
    if (this.selectedCardTransitionTimer) {
      clearTimeout(this.selectedCardTransitionTimer);
      this.selectedCardTransitionTimer = null;
    }
    this.selectedCardOutgoing.set(null);
    this.selectedCardTransitioning.set(false);
    this.selectedCardTransition.set('');
  }

  onSelectedCardTransitionEnd(event: AnimationEvent): void {
    if (
      event.animationName !== 'selected-card-enter-next' &&
      event.animationName !== 'selected-card-enter-previous'
    ) {
      return;
    }
    if (this.selectedCardTransitionTimer) {
      clearTimeout(this.selectedCardTransitionTimer);
      this.selectedCardTransitionTimer = null;
    }
    this.clearSelectedCardTransition();
  }

  toggleFavorite(key: string, event?: Event): void {
    event?.stopPropagation();
    this.favoriteDeckKeys.update((current) => {
      const next = new Set(current);
      if (next.has(key)) {
        next.delete(key);
      } else {
        next.add(key);
      }
      this.persistFavoriteDeckKeys(next);
      return next;
    });
  }

  isFavorite(key: string): boolean {
    return this.favoriteDeckKeys().has(key);
  }

  createRandomDeck(): void {
    const player = this.session.currentPlayer();
    if (!player || this.saving()) return;
    this.saving.set(true);
    this.error.set('');
    this.deckService
      .createRandom({ name: `Baraja de ${player.username}`, playerId: Number(player.id) })
      .subscribe({
        next: (deck) => {
          this.decks.update((decks) => [deck, ...decks]);
          this.selectDeck(deck);
          this.saving.set(false);
        },
        error: (err) => {
          this.error.set(
            `Error al crear baraja (${err?.status ?? '?'}): ${err?.error?.message ?? 'intenta de nuevo'}`,
          );
          this.saving.set(false);
        },
      });
  }

  duplicateSelectedDeck(): void {
    const selected = this.selectedDeck();
    const player = this.session.currentPlayer();
    if (!selected || !player || this.duplicating()) return;

    this.duplicating.set(true);
    this.error.set('');

    const originalId = Number(selected.id);
    const originalKey = String(originalId);
    // deck.cards llega plano (una entrada por copia) — el BE espera el mismo formato
    const cardIds = (selected.cards as DeckCardLike[]).map((card) => card.id);
    const selection = this.deckCustomizationOverrides()[originalKey] ?? DEFAULT_DECK_CUSTOMIZATION_SELECTION;

    const request = {
      name: `Copia de ${selected.name}`,
      playerId: Number(player.id),
      cardIds,
      deckBox: selected.deckBox ?? selection.deckBox,
      sleeve: selected.sleeve ?? selection.sleeve,
      coin: selected.coin ?? selection.coin,
    };

    this.deckService.create(request).subscribe({
      next: (createdDeck) => {
        const newKey = String(createdDeck.id);

        // Clonar la personalización local (overrides + estilo) del mazo original al nuevo id
        const originalSelection = this.deckCustomizationOverrides()[originalKey];
        if (originalSelection) {
          const nextCustomizations = {
            ...this.deckCustomizationOverrides(),
            [newKey]: { ...originalSelection },
          };
          this.deckCustomizationOverrides.set(nextCustomizations);
          saveDeckCustomizationOverrides(nextCustomizations);
        }

        const originalStyle = this.deckStyleOverrides()[originalKey];
        if (originalStyle) {
          this.deckStyleOverrides.update((current) => {
            const nextStyles = { ...current, [newKey]: originalStyle };
            this.persistDeckStyles(nextStyles);
            return nextStyles;
          });
        }

        const playerId = Number(player.id);
        const nextCount = Number(localStorage.getItem(DECK_COUNT_KEY(playerId)) ?? 0) + 1;
        localStorage.setItem(DECK_COUNT_KEY(playerId), String(nextCount));

        this.decks.update((decks) => [createdDeck, ...decks]);
        this.selectDeck(createdDeck);
        this.duplicating.set(false);
      },
      error: (err) => {
        this.error.set(
          `Error al duplicar (${err?.status ?? '?'}): ${err?.error?.message ?? 'intentá de nuevo'}`,
        );
        this.duplicating.set(false);
      },
    });
  }

  deleteSelectedDeck(): void {
    const selected = this.selectedDeck();
    if (!selected || this.deleting()) return;
    this.deleting.set(true);
    this.error.set('');
    this.deckService.delete(Number(selected.id)).subscribe({
      next: () => {
        this.decks.update((decks) =>
          decks.filter((deck) => Number(deck.id) !== Number(selected.id)),
        );
        this.deckStyleOverrides.update((current) => {
          const nextStyles = { ...current };
          delete nextStyles[String(selected.id)];
          this.persistDeckStyles(nextStyles);
          return nextStyles;
        });
        const next = this.decks()[0] ?? null;
        this.selectedDeckId.set(next ? Number(next.id) : null);
        this.selectedDeckTileKey.set(next ? `deck-${next.id}` : '');
        if (Number(selected.id) === this.activeDeckId()) {
          const nextId = next ? Number(next.id) : null;
          this.activeDeckId.set(nextId);
          if (nextId !== null) localStorage.setItem(ACTIVE_DECK_KEY, String(nextId));
          else localStorage.removeItem(ACTIVE_DECK_KEY);
        }
        this.deckName.set(next?.name ?? 'Mi mazo');
        this.deleting.set(false);
      },
      error: () => {
        this.error.set('No se pudo eliminar la baraja.');
        this.deleting.set(false);
      },
    });
  }

  selectedDeckImage(): string {
    const selected = this.selectedDeck();
    if (selected) {
      return this.deckStyleImageForDeck(Number(selected.id));
    }

    const draftSelection =
      this.deckCustomizationOverrides()[DRAFT_DECK_CUSTOMIZATION_KEY] ??
      DEFAULT_DECK_CUSTOMIZATION_SELECTION;
    return getCustomizationOption('deckBox', draftSelection.deckBox).imageUrl;
  }

  selectedDeckCutoutImage(): string {
    return this.selectedDeckImage().replace(
      '/img/mazos_personalizados/',
      '/img/mazos_personalizados/cutouts/',
    );
  }

  deckStyleImageForDeck(deckId: number): string {
    const customizations = this.deckCustomizationOverrides();
    const selection = customizations[String(deckId)];
    if (selection && selection.deckBox) {
      const option = getCustomizationOption('deckBox', selection.deckBox);
      if (option && option.imageUrl) {
        return option.imageUrl;
      }
    }
    const key = this.deckStyleOverrides()[String(deckId)] ?? DEFAULT_DECK_STYLE_KEY;
    return deckStyleImageFor(key);
  }

  getDefaultCustomizationForStyle(styleKey?: string | null): { sleeve: string; coin: string } {
    const key = styleKey ?? DEFAULT_DECK_STYLE_KEY;
    const mappedKey = key === 'amorball' || key === 'AmorBall' ? 'AmorBall' : key;

    const styleDefaults: Record<string, { sleeve: string; coin: string }> = {
      mazoPredeterminado: {
        sleeve: 'CS_TCGL-default_redblue-t',
        coin: 'CN_TCGL_default_redblue-d',
      },
      Arceus: {
        sleeve: 'CS_Arceus_SWSH9_ETB-t',
        coin: 'CN_SinnohPartners',
      },
      PokeBall: {
        sleeve: 'CS_PokeBall_TCGL-default-t',
        coin: 'CN_PokeBall_TCGL-default',
      },
      AmorBall: {
        sleeve: 'CS_LoveBall_TCGL-default-t',
        coin: 'CN_LoveBall_TCGL-default',
      },
      Charizard: {
        sleeve: 'CS_CharizardXMega_ME2_ETB-t',
        coin: 'CN_CharizardGigantamax_GLDI-t',
      },
      Pikachu: {
        sleeve: 'CS_Pikachu_TCGL-sc-t',
        coin: 'CN_Pikachu_TCGL-sc',
      },
      Mew: {
        sleeve: 'CS_Mew_SWSH8_ETB-t',
        coin: 'CN_Mew',
      },
      TeamRocket: {
        sleeve: 'CS_TeamRocket_tcgl-bp-t',
        coin: 'CN_TCGL_default_darkness-d',
      },
    };

    return (
      styleDefaults[mappedKey] ?? {
        sleeve: DEFAULT_DECK_CUSTOMIZATION_SELECTION.sleeve,
        coin: DEFAULT_DECK_CUSTOMIZATION_SELECTION.coin,
      }
    );
  }

  selectedSleeveImage(): string {
    const editId = this.editDeckId();
    const customizations = this.deckCustomizationOverrides();
    const customizationKey = editId === null ? DRAFT_DECK_CUSTOMIZATION_KEY : String(editId);
    const selection = customizations[customizationKey];
    if (selection && selection.sleeve) {
      const option = getCustomizationOption('sleeve', selection.sleeve);
      if (option && option.imageUrl) {
        return option.imageUrl;
      }
    }
    const styleKey =
      editId !== null
        ? (this.deckStyleOverrides()[String(editId)] ?? DEFAULT_DECK_STYLE_KEY)
        : DEFAULT_DECK_STYLE_KEY;
    const defaults = this.getDefaultCustomizationForStyle(styleKey);
    return getCustomizationOption('sleeve', defaults.sleeve).imageUrl;
  }

  selectedCoinImage(): string {
    const editId = this.editDeckId();
    const customizations = this.deckCustomizationOverrides();
    const customizationKey = editId === null ? DRAFT_DECK_CUSTOMIZATION_KEY : String(editId);
    const selection = customizations[customizationKey];
    if (selection && selection.coin) {
      const option = getCustomizationOption('coin', selection.coin);
      if (option && option.imageUrl) {
        return option.imageUrl;
      }
    }
    const styleKey =
      editId !== null
        ? (this.deckStyleOverrides()[String(editId)] ?? DEFAULT_DECK_STYLE_KEY)
        : DEFAULT_DECK_STYLE_KEY;
    const defaults = this.getDefaultCustomizationForStyle(styleKey);
    return getCustomizationOption('coin', defaults.coin).imageUrl;
  }

  sleeveImageForTile(tile: DeckVisualTile): string {
    const id = tile.deck ? Number(tile.deck.id) : null;
    if (id !== null) {
      const selection = this.deckCustomizationOverrides()[String(id)];
      if (selection?.sleeve) {
        return getCustomizationOption('sleeve', selection.sleeve).imageUrl;
      }
      const styleKey = this.deckStyleOverrides()[String(id)] ?? DEFAULT_DECK_STYLE_KEY;
      const defaults = this.getDefaultCustomizationForStyle(styleKey);
      return getCustomizationOption('sleeve', defaults.sleeve).imageUrl;
    }

    return getCustomizationOption('sleeve', DEFAULT_DECK_CUSTOMIZATION_SELECTION.sleeve).imageUrl;
  }

  coinImageForTile(tile: DeckVisualTile): string {
    const id = tile.deck ? Number(tile.deck.id) : null;
    if (id !== null) {
      const selection = this.deckCustomizationOverrides()[String(id)];
      if (selection?.coin) {
        return getCustomizationOption('coin', selection.coin).imageUrl;
      }
      const styleKey = this.deckStyleOverrides()[String(id)] ?? DEFAULT_DECK_STYLE_KEY;
      const defaults = this.getDefaultCustomizationForStyle(styleKey);
      return getCustomizationOption('coin', defaults.coin).imageUrl;
    }

    return getCustomizationOption('coin', DEFAULT_DECK_CUSTOMIZATION_SELECTION.coin).imageUrl;
  }

  isSelectedDeckActive(): boolean {
    const selected = this.selectedDeck();
    return !!selected && Number(selected.id) === this.activeDeckId();
  }

  activateSelectedDeck(): void {
    const selected = this.selectedDeck();
    if (!selected) return;
    const id = Number(selected.id);
    this.activeDeckId.set(id);
    localStorage.setItem(ACTIVE_DECK_KEY, String(id));
  }

  private loadActiveDeckId(validIds: number[]): number | null {
    const raw = localStorage.getItem(ACTIVE_DECK_KEY);
    if (!raw) return null;
    const id = Number(raw);
    return validIds.includes(id) ? id : null;
  }

  startRenameSelectedDeck(): void {
    const selectedTile = this.selectedDeckTile();
    if (!selectedTile) return;
    this.deckName.set(selectedTile.name);
    this.editingDeckName.set(true);
  }

  editSelectedDeckCards(): void {
    const selected = this.selectedDeck();
    if (!selected) return;
    this.router.navigate(['/deck-builder', selected.id]);
  }

  editSelectedDeckStyle(): void {
    const deckId = this.editDeckId() ?? this.selectedDeck()?.id ?? 'new';
    this.router.navigate(['/deck-builder/customize', deckId]);
  }

  cancelRenameDeck(): void {
    const selectedTile = this.selectedDeckTile();
    this.deckName.set(selectedTile?.name ?? 'Mi mazo');
    this.editingDeckName.set(false);
  }

  saveSelectedDeckName(): void {
    const selected = this.selectedDeck();
    const selectedTile = this.selectedDeckTile();
    const nextName = this.deckName().trim();
    if (!selected || !selectedTile || !nextName || this.renaming()) return;

    this.renaming.set(true);
    this.error.set('');
    this.deckService
      .update(Number(selected.id), {
        name: nextName,
        playerId: Number(selected.playerId),
        cardIds: selected.cards.map((card) => card.id),
      })
      .subscribe({
        next: (updated) => {
          this.decks.update((decks) =>
            decks.map((deck) => (Number(deck.id) === Number(updated.id) ? updated : deck)),
          );
          this.selectDeck(updated);
          this.renaming.set(false);
        },
        error: () => {
          this.error.set('No se pudo renombrar la baraja.');
          this.renaming.set(false);
        },
      });
  }

  exportDeck(): void {
    const lines = this.entries().map((e) => {
      const parts = e.card.id.split('-');
      const number = parts.slice(1).join('-');
      return `${e.quantity} ${e.card.name} ${e.card.setCode} ${number}`;
    });
    const text = lines.join('\n');
    navigator.clipboard
      .writeText(text)
      .then(() => {
        this.error.set('');
      })
      .catch(() => {
        const blob = new Blob([text], { type: 'text/plain' });
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `${this.deckName()}.txt`;
        a.click();
        URL.revokeObjectURL(url);
      });
  }

  applyImport(): void {
    const lines = this.importText()
      .split('\n')
      .map((line) => line.trim())
      .filter((line) => line && !line.startsWith('//') && !line.startsWith('#'));

    const errors: string[] = [];
    const newEntries: DeckEntry[] = [];

    for (const line of lines) {
      const tokens = line.split(/\s+/);
      if (tokens.length < 2) {
        errors.push(`Linea invalida: "${line}"`);
        continue;
      }

      const qty = parseInt(tokens[0], 10);
      if (Number.isNaN(qty) || qty < 1) {
        errors.push(`Cantidad invalida: "${line}"`);
        continue;
      }

      let name: string;
      let setCode: string | null = null;
      const maybeSetCode = tokens[tokens.length - 2];
      const maybeNum = tokens[tokens.length - 1];
      if (tokens.length >= 4 && /^\d+$/.test(maybeNum) && /^[a-z0-9]+$/i.test(maybeSetCode)) {
        name = tokens.slice(1, -2).join(' ');
        setCode = maybeSetCode.toLowerCase();
      } else {
        name = tokens.slice(1).join(' ');
      }

      const matches = this.allCards().filter(
        (card) =>
          card.name.toLowerCase() === name.toLowerCase() &&
          (!setCode || card.setCode.toLowerCase() === setCode),
      );

      if (matches.length === 0) {
        errors.push(`Carta no encontrada: "${name}"${setCode ? ` (${setCode})` : ''}`);
        continue;
      }

      const card = matches.find((match) => match.certificationStatus === 'CERTIFIED');
      if (!card) {
        errors.push(`Carta no certificada: "${name}"${setCode ? ` (${setCode})` : ''}`);
        continue;
      }
      if (this.collectionCardQuantity(card.id) <= 0) {
        errors.push(`Carta fuera de tu coleccion: "${name}"${setCode ? ` (${setCode})` : ''}`);
        continue;
      }
      const existing = newEntries.find((entry) => entry.card.id === card.id);
      const nextQuantity = (existing?.quantity ?? 0) + qty;
      const ownedQuantity = this.collectionCardQuantity(card.id);
      if (nextQuantity > ownedQuantity) {
        errors.push(
          `No tenes suficientes copias de "${card.name}" (${nextQuantity}/${ownedQuantity})`,
        );
        continue;
      }
      if (existing) {
        existing.quantity = nextQuantity;
      } else {
        newEntries.push({ card, quantity: qty });
      }
    }

    this.importErrors.set(errors);
    if (errors.length === 0) {
      this.entries.set(newEntries);
      this.showImportModal.set(false);
      this.importText.set('');
    }
  }

  cardPreviewName(card: DeckCardPreview): string {
    return card.name ?? card.id;
  }

  private loadDeckUiPreferences(): void {
    try {
      const favoriteRaw = localStorage.getItem(FAVORITE_DECKS_KEY);
      const favorites = favoriteRaw ? (JSON.parse(favoriteRaw) as string[]) : [];
      this.favoriteDeckKeys.set(new Set(favorites));

      const stylesRaw = localStorage.getItem(DECK_STYLE_STORAGE_KEY);
      const styles = stylesRaw ? (JSON.parse(stylesRaw) as Record<string, string>) : {};
      this.deckStyleOverrides.set(styles);

      this.deckCustomizationOverrides.set(loadDeckCustomizationOverrides());
    } catch {
      this.favoriteDeckKeys.set(new Set());
      this.deckStyleOverrides.set({});
      this.deckCustomizationOverrides.set({});
    }
  }

  private persistFavoriteDeckKeys(keys: Set<string>): void {
    localStorage.setItem(FAVORITE_DECKS_KEY, JSON.stringify([...keys]));
  }

  private persistDeckStyles(styles: Record<string, string>): void {
    localStorage.setItem(DECK_STYLE_STORAGE_KEY, JSON.stringify(styles));
  }

  private loadTypes(): void {
    this.dictionaryService.getTypes().subscribe({
      next: (types) => this.availableTypes.set(types),
      error: () => {
        const derived = [...new Set(this.allCards().flatMap((c) => c.types ?? []))].sort();
        this.availableTypes.set(derived);
      },
    });

    this.dictionaryService.getSubtypes().subscribe({
      next: (subtypes) => this.availableSubtypes.set(subtypes),
      error: () => {
        const derived = [...new Set(this.allCards().flatMap((c) => c.subtypes ?? []))].sort();
        this.availableSubtypes.set(derived);
      },
    });

    this.dictionaryService.getRarities().subscribe({
      next: (rarities) => this.availableRarities.set(rarities),
      error: () => {
        const derived = [
          ...new Set(
            this.allCards()
              .map((c) => c.rarity)
              .filter(Boolean),
          ),
        ].sort();
        this.availableRarities.set(derived);
      },
    });
  }

  private loadCards(): void {
    this.loading.set(true);
    this.cardService.getAll().subscribe({
      next: (cards) => {
        this.allCards.set(cards);
        this.loading.set(false);
        const editId = this.editDeckId();
        if (editId !== null) {
          this.loadExistingDeck(editId, cards);
        }
      },
      error: () => {
        this.error.set('No se pudieron cargar las cartas.');
        this.loading.set(false);
      },
    });
  }

  private loadExistingDeck(id: number, cards: BackendCard[]): void {
    this.deckService.getById(id).subscribe({
      next: (deck) => {
        this.deckName.set(deck.name);
        this.isPublicDeck.set(deck.isPublic ?? false);

        // Sync database customizations to localStorage & signal
        const overrides = { ...this.deckCustomizationOverrides() };
        const existingOverride = overrides[String(id)];
        overrides[String(id)] = {
          deckBox:
            deck.deckBox ||
            existingOverride?.deckBox ||
            DEFAULT_DECK_CUSTOMIZATION_SELECTION.deckBox,
          sleeve:
            deck.sleeve || existingOverride?.sleeve || DEFAULT_DECK_CUSTOMIZATION_SELECTION.sleeve,
          coin: deck.coin || existingOverride?.coin || DEFAULT_DECK_CUSTOMIZATION_SELECTION.coin,
        };
        this.deckCustomizationOverrides.set(overrides);
        saveDeckCustomizationOverrides(overrides);

        const cardMap = new Map(cards.map((c) => [c.id, c]));
        // BE devuelve List<Card> — lista plana con una entrada por copia
        const quantityMap = new Map<string, number>();
        for (const deckCard of deck.cards) {
          quantityMap.set(deckCard.id, (quantityMap.get(deckCard.id) ?? 0) + 1);
        }
        const populated: DeckEntry[] = [];
        for (const [cardId, quantity] of quantityMap) {
          const card = cardMap.get(cardId);
          if (card) populated.push({ card, quantity });
        }
        this.entries.set(populated);
      },
      error: () => this.error.set('No se pudo cargar el mazo.'),
    });
  }

  setFilterName(value: string): void {
    this.nameSearch$.next(value);
  }

  setDeckSearch(value: string): void {
    this.deckSearch$.next(value);
  }

  quantityOf(cardId: string): number {
    return this.entries().find((e) => e.card.id === cardId)?.quantity ?? 0;
  }

  collectionCardQuantity(cardId: string): number {
    return this.boosterShop.ownedCards()[cardId] ?? 0;
  }

  availableCopies(card: BackendCard): number {
    if (this.isBasicEnergy(card)) return Math.max(0, 60 - this.quantityOf(card.id));
    return Math.max(0, this.collectionCardQuantity(card.id) - this.quantityOf(card.id));
  }

  private totalByName(name: string): number {
    return this.entries()
      .filter((entry) => entry.card.name === name)
      .reduce((sum, entry) => sum + entry.quantity, 0);
  }

  protected isBasicEnergy(card: BackendCard): boolean {
    return card.supertype === 'Energy' && !(card.subtypes ?? []).includes('Special');
  }

  private isSpecialEnergy(card: BackendCard): boolean {
    return card.supertype === 'Energy' && (card.subtypes ?? []).includes('Special');
  }

  private isPokemonCard(card: BackendCard): boolean {
    const normalized = card.supertype
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toLowerCase();
    return normalized === 'pokemon';
  }

  private isAceSpec(card: BackendCard): boolean {
    return (card.subtypes ?? []).includes('ACE SPEC');
  }

  private countEntriesBySupertype(type: EditorCardType): number {
    return this.entries()
      .filter((entry) => {
        if (type === 'pokemon') return this.isPokemonCard(entry.card);
        if (type === 'trainer') return entry.card.supertype === 'Trainer';
        if (type === 'energy') return entry.card.supertype === 'Energy';
        return true;
      })
      .reduce((total, entry) => total + entry.quantity, 0);
  }

  private compareCards(a: BackendCard, b: BackendCard): number {
    const mode = this.editorSortMode();
    if (mode === 'name') return a.name.localeCompare(b.name);
    if (mode === 'set') {
      const setCompare = a.setCode.localeCompare(b.setCode);
      return setCompare || a.name.localeCompare(b.name);
    }

    const stageOrder = (card: BackendCard): number => {
      const subtypes = card.subtypes ?? [];
      if (!this.isPokemonCard(card)) return card.supertype === 'Trainer' ? 4 : 5;
      if (subtypes.includes('Basic') || card.stage === 'BASIC') return 0;
      if (subtypes.includes('Stage 1') || card.stage === 'STAGE_1') return 1;
      if (subtypes.includes('Stage 2') || card.stage === 'STAGE_2') return 2;
      return 3;
    };

    const stageCompare = stageOrder(a) - stageOrder(b);
    return stageCompare || a.name.localeCompare(b.name);
  }

  canAdd(card: BackendCard): boolean {
    if (card.certificationStatus !== 'CERTIFIED') return false;
    if (this.totalCards() >= 60) return false;
    if (this.availableCopies(card) <= 0) return false;

    // Sin restricción de colección: todas las cartas certificadas se pueden
    // usar. Solo aplican las reglas de mazo del TCG (máx 4 copias, etc.).
    if (!this.isBasicEnergy(card) && this.totalByName(card.name) >= 4) return false;
    if (this.isAceSpec(card)) {
      const aceTotal = this.entries()
        .filter((e) => this.isAceSpec(e.card))
        .reduce((s, e) => s + e.quantity, 0);
      if (aceTotal >= 1) return false;
    }
    if (this.isSpecialEnergy(card)) {
      const specialTotal = this.entries()
        .filter((e) => this.isSpecialEnergy(e.card))
        .reduce((s, e) => s + e.quantity, 0);
      if (specialTotal >= 4) return false;
    }
    return true;
  }

  addCardFromCollection(card: BackendCard, event: MouseEvent): void {
    event.stopPropagation();
    if (!this.canAdd(card)) {
      this.triggerInvalidAddFeedback(card);
      return;
    }

    const animationStarted = this.animateCardToDeck(card, event, () =>
      this.finalizeAnimatedCardAdd(card),
    );
    if (!animationStarted) {
      this.finalizeAnimatedCardAdd(card);
    }
  }

  addCard(card: BackendCard): void {
    if (!this.canAdd(card)) return;
    this.entries.update((entries) => {
      const idx = entries.findIndex((e) => e.card.id === card.id);
      if (idx >= 0) {
        const updated = [...entries];
        updated[idx] = { ...updated[idx], quantity: updated[idx].quantity + 1 };
        return updated;
      }
      return [...entries, { card, quantity: 1 }];
    });
  }

  /**
   * Fills the editor with a random, rules-valid 60-card deck drawn from every
   * certified card (no collection/Pokédex restriction). Guarantees ≥1 Basic
   * Pokémon, ≤4 copies per name, ≤1 ACE SPEC, ≤4 Special Energy, and pads the
   * remainder with unlimited Basic Energy. Lets you test playability instantly.
   */
  fillRandomDeck(): void {
    const pool = this.ownedCatalogCards();
    if (pool.length === 0) {
      this.error.set('No tenes cartas disponibles en tu coleccion para generar un mazo.');
      return;
    }

    const shuffle = <T>(arr: T[]): T[] => {
      const copy = [...arr];
      for (let i = copy.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [copy[i], copy[j]] = [copy[j], copy[i]];
      }
      return copy;
    };

    const basicEnergies = pool.filter((c) => this.isBasicEnergy(c));
    const basicPokemon = pool.filter(
      (c) => this.isPokemonCard(c) && (c.subtypes ?? []).includes('Basic'),
    );
    const allPokemon = pool.filter((c) => this.isPokemonCard(c));
    const trainers = pool.filter((c) => c.supertype === 'Trainer' && !this.isAceSpec(c));
    const aceSpecs = pool.filter((c) => this.isAceSpec(c));

    // ── Determine dominant type(s) from available Basic Pokémon ─────────
    // Pick 1 type (60% chance) or 2 types (40%) to drive energy selection.
    const typesAvailable = [
      ...new Set(basicPokemon.flatMap((c) => c.types ?? []).filter((t) => t !== 'Colorless')),
    ];
    const numTypes = typesAvailable.length >= 2 && Math.random() < 0.4 ? 2 : 1;
    const chosenTypes = shuffle(typesAvailable).slice(0, numTypes);

    const isOfChosenType = (c: BackendCard): boolean =>
      chosenTypes.length === 0 || (c.types ?? []).some((t) => chosenTypes.includes(t));

    const typedBasics = basicPokemon.filter(isOfChosenType);
    const typedEvolved = allPokemon.filter(
      (c) => !(c.subtypes ?? []).includes('Basic') && isOfChosenType(c),
    );

    const entries: DeckEntry[] = [];
    const nameCount = new Map<string, number>();
    let total = 0;
    let aceUsed = 0;
    let specialEnergyUsed = 0;

    const tryAdd = (card: BackendCard, copies: number): void => {
      if (total >= 60 || copies <= 0) return;
      const basicEnergy = this.isBasicEnergy(card);
      const alreadyInDraft = entries.find((entry) => entry.card.id === card.id)?.quantity ?? 0;
      let max = this.collectionCardQuantity(card.id) - alreadyInDraft;
      if (!basicEnergy) max = Math.min(max, 4 - (nameCount.get(card.name) ?? 0));
      if (this.isAceSpec(card)) max = Math.min(max, 1 - aceUsed);
      if (this.isSpecialEnergy(card)) max = Math.min(max, 4 - specialEnergyUsed);
      const n = Math.min(copies, max, 60 - total);
      if (n <= 0) return;

      const idx = entries.findIndex((e) => e.card.id === card.id);
      if (idx >= 0) {
        entries[idx] = { ...entries[idx], quantity: entries[idx].quantity + n };
      } else {
        entries.push({ card, quantity: n });
      }
      total += n;
      if (!basicEnergy) nameCount.set(card.name, (nameCount.get(card.name) ?? 0) + n);
      if (this.isAceSpec(card)) aceUsed += n;
      if (this.isSpecialEnergy(card)) specialEnergyUsed += n;
    };

    // ── PHASE 1 — Basic Pokémon of the chosen type(s) (~12 slots) ───────
    // Use typedBasics first; fall back to full pool if the typed pool is too small.
    const basicsPool = typedBasics.length >= 2 ? typedBasics : basicPokemon;
    for (const card of shuffle(basicsPool)) {
      if (this.countPokemon(entries) >= 12) break;
      tryAdd(card, 3 + Math.floor(Math.random() * 2)); // 3–4 copies per name
    }
    if (this.countPokemon(entries) === 0 && basicPokemon.length > 0) {
      tryAdd(shuffle(basicPokemon)[0], 3);
    }

    // ── PHASE 2 — Evolution Pokémon of the same type(s) (~4–6 slots) ────
    // Keeps the theme coherent without needing complete evolution chains.
    for (const card of shuffle(typedEvolved)) {
      if (total >= 20) break;
      tryAdd(card, 1 + Math.floor(Math.random() * 2)); // 1–2 copies
    }

    // ── PHASE 3 — 1 ACE SPEC ────────────────────────────────────────────
    if (aceSpecs.length > 0) {
      tryAdd(shuffle(aceSpecs)[0], 1);
    }

    // ── PHASE 4 — Trainers (~14 slots) ──────────────────────────────────
    for (const card of shuffle(trainers)) {
      if (total >= 36) break;
      tryAdd(card, 1 + Math.floor(Math.random() * 3)); // 1–3 copies
    }

    // ── PHASE 5 — Energy selection with guaranteed coverage ─────────────
    // Build frequency map from all Pokémon attack costs in the draft.
    const energyCostFreq = new Map<string, number>();
    for (const entry of entries) {
      if (!this.isPokemonCard(entry.card)) continue;
      for (const attack of entry.card.attacks ?? []) {
        for (const cost of attack.cost ?? []) {
          if (cost !== 'Colorless') {
            energyCostFreq.set(cost, (energyCostFreq.get(cost) ?? 0) + 1);
          }
        }
      }
    }

    const totalCostFreq = [...energyCostFreq.values()].reduce((a, b) => a + b, 0) || 1;
    const neededEnergies: Array<{ card: BackendCard; weight: number }> = [];
    for (const [energyType, freq] of energyCostFreq) {
      const match = basicEnergies.find((c) =>
        c.name.toLowerCase().includes(energyType.toLowerCase()),
      );
      if (!match) continue;
      const existing = neededEnergies.find((e) => e.card.id === match.id);
      if (existing) {
        existing.weight += freq / totalCostFreq;
      } else {
        neededEnergies.push({ card: match, weight: freq / totalCostFreq });
      }
    }

    // Fallback: all attacks are Colorless or no attack data → type-matched or any energy.
    if (neededEnergies.length === 0) {
      const fallback = basicEnergies.filter((c) =>
        chosenTypes.some((t) => c.name.toLowerCase().includes(t.toLowerCase())),
      );
      const ef = fallback.length > 0 ? fallback : shuffle(basicEnergies).slice(0, 1);
      ef.forEach((card) => neededEnergies.push({ card, weight: 1 / ef.length }));
    }

    // Drop Pokémon whose attacks can only be paid with types that have no matching
    // basic energy (e.g. a hypothetical card with only "Dragon" costs).
    // Exception: keep the last remaining Basic Pokémon no matter what.
    const coveredTypes = new Set(
      neededEnergies.map(({ card }) => this.energyTypeFromName(card.name ?? '')),
    );
    for (let i = entries.length - 1; i >= 0; i--) {
      const entry = entries[i];
      if (!this.isPokemonCard(entry.card)) continue;
      const attacks = entry.card.attacks ?? [];
      if (attacks.length === 0) continue;
      const hasPlayable = attacks.some((a) =>
        (a.cost ?? []).every((t) => t === 'Colorless' || coveredTypes.has(t)),
      );
      if (hasPlayable) continue;
      const isBasic = (entry.card.subtypes ?? []).includes('Basic');
      const otherBasicsExist = entries.some(
        (e, idx) =>
          idx !== i && this.isPokemonCard(e.card) && (e.card.subtypes ?? []).includes('Basic'),
      );
      if (isBasic && !otherBasicsExist) continue;
      total -= entry.quantity;
      entries.splice(i, 1);
    }

    // Guarantee at least 1 of each needed energy type before proportional fill.
    for (const { card } of neededEnergies) {
      if (total >= 60) break;
      tryAdd(card, 1);
    }

    // Fill remaining slots proportionally.
    const slotsLeft = 60 - total;
    for (const { card, weight } of neededEnergies) {
      if (total >= 60) break;
      tryAdd(card, Math.floor(slotsLeft * weight));
    }
    // Pad any remainder (from rounding) with the primary energy type.
    if (total < 60 && neededEnergies.length > 0) {
      tryAdd(neededEnergies[0].card, 60 - total);
    }

    // ── PHASE 6 — Fallback (no Basic Energy exists in the pool) ─────────
    if (total < 60) {
      for (const card of shuffle(pool.filter((c) => !this.isBasicEnergy(c)))) {
        if (total >= 60) break;
        tryAdd(card, 60 - total);
      }
    }

    // ── PHASE 7 — Final energy-coverage sweep ───────────────────────────
    // Mirrors energyWarnings exactly: remove any Pokémon with no playable
    // attack given the deck's final energy lineup, then refill with energy.
    {
      const finalEnergyTypes = new Set<string>();
      let finalHasAnyEnergy = false;
      let finalHasRainbow = false;
      for (const e of entries) {
        if (e.card.supertype !== 'Energy' || e.quantity <= 0) continue;
        finalHasAnyEnergy = true;
        const n = e.card.name ?? '';
        if (n === 'Rainbow Energy') { finalHasRainbow = true; }
        else if (n !== 'Double Colorless Energy') {
          finalEnergyTypes.add(this.energyTypeFromName(n));
        }
      }
      const finalCovers = (unit: string): boolean =>
        unit === 'Colorless' ? finalHasAnyEnergy : finalEnergyTypes.has(unit) || finalHasRainbow;
      const finalPlayable = (cost: string[] | undefined): boolean =>
        !cost || cost.length === 0 || cost.every(finalCovers);

      for (let i = entries.length - 1; i >= 0; i--) {
        const entry = entries[i];
        if (!this.isPokemonCard(entry.card)) continue;
        const attacks = entry.card.attacks ?? [];
        if (attacks.length === 0 || attacks.some((a) => finalPlayable(a.cost))) continue;
        const isBasic = (entry.card.subtypes ?? []).includes('Basic');
        const otherBasicsExist = entries.some(
          (e, j) => j !== i && this.isPokemonCard(e.card) && (e.card.subtypes ?? []).includes('Basic'),
        );
        if (isBasic && !otherBasicsExist) continue;
        total -= entry.quantity;
        entries.splice(i, 1);
      }

      // Refill freed slots with primary energy (guaranteed to be playable).
      const refillCard = neededEnergies[0]?.card ?? basicEnergies[0];
      if (total < 60 && refillCard) {
        tryAdd(refillCard, 60 - total);
      }
    }

    // ── PHASE 8 — Guarantee exactly 60 cards ────────────────────────────
    // After Phase 7 may remove cards, fill any remaining gap. Priority:
    // 1. Needed energy types (already chosen, safe for energy coverage).
    // 2. Any other basic energy in the pool.
    // 3. Trainer cards (within 4/name limit, no energy-coverage risk).
    // Pokémon are intentionally skipped to avoid re-triggering energy warnings.
    if (total < 60) {
      for (const { card } of neededEnergies) {
        if (total >= 60) break;
        tryAdd(card, 60 - total);
      }
    }
    if (total < 60) {
      for (const card of basicEnergies) {
        if (total >= 60) break;
        tryAdd(card, 60 - total);
      }
    }
    if (total < 60) {
      for (const card of shuffle(trainers)) {
        if (total >= 60) break;
        tryAdd(card, Math.min(4 - (nameCount.get(card.name) ?? 0), 60 - total));
      }
    }

    if (total < 60) {
      this.error.set(
        'Tu coleccion no tiene suficientes copias disponibles para generar 60 cartas.',
      );
      return;
    }

    this.error.set('');
    this.entries.set(entries);
  }

  /** Counts Pokémon copies in an in-progress entry list (used while generating). */
  private countPokemon(entries: DeckEntry[]): number {
    return entries
      .filter((e) => this.isPokemonCard(e.card))
      .reduce((sum, e) => sum + e.quantity, 0);
  }

  private animateCardToDeck(card: BackendCard, event: MouseEvent, onComplete: () => void): boolean {
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return false;

    const layer = document.querySelector<HTMLElement>('[data-animation-layer="flying-card-layer"]');
    const source = this.findFlyingCardSource(card.id, event);
    const target = document.querySelector<HTMLElement>('[data-flying-card-target="deck-preview"]');
    if (!layer || !source || !target) return false;

    const sourceRect = source.getBoundingClientRect();
    const targetRect = target.getBoundingClientRect();
    if (
      sourceRect.width <= 0 ||
      sourceRect.height <= 0 ||
      targetRect.width <= 0 ||
      targetRect.height <= 0
    ) {
      return false;
    }

    const flyingCard = this.createFlyingCardCopy(card, source, sourceRect);
    layer.appendChild(flyingCard);
    this.activeFlyingCardFlights += 1;
    this.deckPreviewIncoming.set(true);

    const startLeft = sourceRect.left;
    const startTop = sourceRect.top;
    const targetCenterX = targetRect.left + targetRect.width / 2;
    const targetCenterY = targetRect.top + targetRect.height / 2;
    const endLeft = targetCenterX - sourceRect.width / 2;
    const endTop = targetCenterY - sourceRect.height / 2;
    const dx = endLeft - startLeft;
    const dy = endTop - startTop;
    const direction = dx >= 0 ? 1 : -1;
    const distance = Math.hypot(dx, dy);
    const flightDuration = this.clamp(Math.round(470 + distance * 0.35), 470, 650);
    const endScale = this.clamp((targetRect.width / sourceRect.width) * 0.24, 0.18, 0.3);
    const startRotate = direction * this.clamp(Math.abs(dx) * 0.01, 5, 10) * -1;
    const endRotate = direction * this.clamp(Math.abs(dx) * 0.008, 2, 6);
    const lift = this.clamp(Math.abs(dy) * 0.28, 92, 230);
    const drift = this.clamp(Math.abs(dx) * 0.16, 72, 190);
    const control1 = {
      x: startLeft + dx * 0.16 + direction * drift,
      y: startTop - lift,
    };
    const control2 = {
      x: startLeft + dx * 0.76 - direction * drift * 0.45,
      y: endTop - Math.max(64, lift * 0.34),
    };
    const ease = this.createEaseOutCubic();

    let finished = false;
    let frameId: number | null = null;
    let cleanupTimer: ReturnType<typeof setTimeout> | null = null;
    let released = false;

    const release = (): void => {
      if (released) return;
      released = true;
      if (frameId !== null) {
        cancelAnimationFrame(frameId);
        frameId = null;
      }
      if (cleanupTimer) {
        clearTimeout(cleanupTimer);
        cleanupTimer = null;
      }
      flyingCard.remove();
      this.activeFlyingCardCleanups.delete(release);
    };

    const finish = (): void => {
      if (finished) return;
      finished = true;
      release();
      this.activeFlyingCardFlights = Math.max(0, this.activeFlyingCardFlights - 1);
      if (this.activeFlyingCardFlights === 0) {
        this.deckPreviewIncoming.set(false);
      }
      onComplete();
    };

    const startTime = performance.now();
    const animate = (now: number): void => {
      const rawProgress = (now - startTime) / flightDuration;
      const progress = this.clamp(rawProgress, 0, 1);
      const eased = ease(progress);
      const x = this.cubicBezierPoint(eased, startLeft, control1.x, control2.x, endLeft);
      const y = this.cubicBezierPoint(eased, startTop, control1.y, control2.y, endTop);
      const scale = 1 - eased * (1 - endScale) + Math.sin(eased * Math.PI) * 0.014;
      const rotate =
        startRotate +
        (endRotate - startRotate) * eased +
        Math.sin(eased * Math.PI) * direction * 2.1;
      const opacity = progress < 0.82 ? 1 : this.clamp(1 - (progress - 0.82) / 0.18, 0, 1);
      const shadowSoftness = 20 + eased * 16;
      const shadowSpread = 0.18 + (1 - eased) * 0.08;

      flyingCard.style.transform = `translate3d(${(x - startLeft).toFixed(2)}px, ${(y - startTop).toFixed(2)}px, 0) rotate(${rotate.toFixed(2)}deg) scale(${scale.toFixed(3)})`;
      flyingCard.style.opacity = opacity.toFixed(3);
      flyingCard.style.filter = `saturate(${(1.04 + eased * 0.08).toFixed(3)}) brightness(${(1 + eased * 0.03).toFixed(3)})`;
      flyingCard.style.boxShadow = `0 ${Math.round(16 + eased * 10)}px ${Math.round(30 + shadowSoftness)}px rgba(12,16,24,${(0.36 + (1 - eased) * 0.08).toFixed(3)}), 0 0 ${Math.round(14 + eased * 16)}px rgba(215,7,16,${shadowSpread.toFixed(3)})`;

      if (progress < 1) {
        frameId = requestAnimationFrame(animate);
        return;
      }

      finish();
    };

    this.activeFlyingCardCleanups.add(release);
    frameId = requestAnimationFrame(animate);
    cleanupTimer = window.setTimeout(finish, flightDuration + 140);

    return true;
  }

  private findFlyingCardSource(cardId: string, event: MouseEvent): HTMLElement | null {
    const trigger = event.currentTarget instanceof HTMLElement ? event.currentTarget : null;
    const cardRoot = trigger?.closest('[data-deck-builder-card]');
    const localSource = cardRoot?.querySelector<HTMLElement>('[data-flying-card-source-image]');
    if (localSource) return localSource;

    return (
      Array.from(document.querySelectorAll<HTMLElement>('[data-flying-card-source-image]')).find(
        (element) => element.getAttribute('data-flying-card-card-id') === cardId,
      ) ?? null
    );
  }

  private createFlyingCardCopy(
    card: BackendCard,
    source: HTMLElement,
    sourceRect: DOMRect,
  ): HTMLElement {
    const copy =
      source instanceof HTMLImageElement && card.imageUrl
        ? document.createElement('img')
        : document.createElement('div');

    copy.className = 'flying-card-copy';
    copy.style.left = `${sourceRect.left}px`;
    copy.style.top = `${sourceRect.top}px`;
    copy.style.width = `${sourceRect.width}px`;
    copy.style.height = `${sourceRect.height}px`;

    if (copy instanceof HTMLImageElement && card.imageUrl) {
      copy.src = card.imageUrl;
      copy.alt = '';
      copy.decoding = 'async';
    } else {
      copy.textContent = card.name;
      copy.style.display = 'grid';
      copy.style.placeItems = 'center';
      copy.style.padding = '12px';
      copy.style.background =
        'linear-gradient(180deg, rgba(255,255,255,0.98), rgba(244,244,240,0.96))';
      copy.style.color = '#303238';
      copy.style.fontSize = '12px';
      copy.style.fontWeight = '900';
      copy.style.textAlign = 'center';
    }

    return copy;
  }

  private clearFlyingCardAnimations(): void {
    for (const cleanup of this.activeFlyingCardCleanups) {
      cleanup();
    }
    this.activeFlyingCardCleanups.clear();
    this.activeFlyingCardFlights = 0;
    this.deckPreviewIncoming.set(false);
  }

  private clamp(value: number, min: number, max: number): number {
    return Math.max(min, Math.min(max, value));
  }

  private createEaseOutCubic(): (value: number) => number {
    return (value: number) => 1 - Math.pow(1 - value, 3);
  }

  private cubicBezierPoint(t: number, p0: number, p1: number, p2: number, p3: number): number {
    const mt = 1 - t;
    return mt * mt * mt * p0 + 3 * mt * mt * t * p1 + 3 * mt * t * t * p2 + t * t * t * p3;
  }

  private finalizeAnimatedCardAdd(card: BackendCard): void {
    const beforeTotal = this.totalCards();
    this.addCard(card);
    if (this.totalCards() === beforeTotal) return;

    this.triggerDeckAddFeedback(card);
  }

  private triggerDeckAddFeedback(card: BackendCard): void {
    if (this.deckFeedbackTimer) {
      clearTimeout(this.deckFeedbackTimer);
    }
    if (this.deckMiniRevealTimer) {
      clearTimeout(this.deckMiniRevealTimer);
    }

    this.deckPreviewPulsing.set(false);
    this.deckCounterBumping.set(false);
    this.highlightedDeckType.set(null);
    this.recentlyAddedCardId.set(null);

    requestAnimationFrame(() => {
      this.deckPreviewPulsing.set(true);
      this.deckCounterBumping.set(true);
      this.highlightedDeckType.set(this.editorTypeForCard(card));
      this.recentlyAddedCardId.set(card.id);
    });

    this.deckFeedbackTimer = setTimeout(() => {
      this.deckPreviewPulsing.set(false);
      this.deckCounterBumping.set(false);
      this.highlightedDeckType.set(null);
      this.deckFeedbackTimer = null;
    }, 300);

    this.deckMiniRevealTimer = setTimeout(() => {
      this.recentlyAddedCardId.set(null);
      this.deckMiniRevealTimer = null;
    }, 420);
  }

  private editorTypeForCard(card: BackendCard): EditorCardType {
    if (this.isPokemonCard(card)) return 'pokemon';
    if (card.supertype === 'Trainer') return 'trainer';
    if (card.supertype === 'Energy') return 'energy';
    return 'all';
  }

  private triggerInvalidAddFeedback(card: BackendCard): void {
    if (this.invalidAddFeedbackTimer) {
      clearTimeout(this.invalidAddFeedbackTimer);
    }

    this.invalidAddCardId.set(null);
    this.invalidAddMessage.set(this.invalidAddReason(card));

    requestAnimationFrame(() => {
      this.invalidAddCardId.set(card.id);
    });

    this.invalidAddFeedbackTimer = setTimeout(() => {
      this.invalidAddCardId.set(null);
      this.invalidAddMessage.set('');
      this.invalidAddFeedbackTimer = null;
    }, 2200);
  }

  private invalidAddReason(card: BackendCard): string {
    if (card.certificationStatus !== 'CERTIFIED') return 'Carta no certificada';
    if (this.totalCards() >= 60) return 'Mazo lleno';
    if (!this.isBasicEnergy(card) && this.totalByName(card.name) >= 4) return 'Maximo de copias';
    if (this.isAceSpec(card)) {
      const aceTotal = this.entries()
        .filter((entry) => this.isAceSpec(entry.card))
        .reduce((sum, entry) => sum + entry.quantity, 0);
      if (aceTotal >= 1) return 'Solo 1 ACE SPEC';
    }
    if (this.isSpecialEnergy(card)) {
      const specialTotal = this.entries()
        .filter((entry) => this.isSpecialEnergy(entry.card))
        .reduce((sum, entry) => sum + entry.quantity, 0);
      if (specialTotal >= 4) return 'Maximo energias especiales';
    }
    return 'No cumple las reglas';
  }

  removeCard(cardId: string): void {
    this.entries.update((entries) => {
      const idx = entries.findIndex((e) => e.card.id === cardId);
      if (idx < 0) return entries;
      if (entries[idx].quantity <= 1) return entries.filter((e) => e.card.id !== cardId);
      const updated = [...entries];
      updated[idx] = { ...updated[idx], quantity: updated[idx].quantity - 1 };
      return updated;
    });
  }

  removeAllOf(cardId: string): void {
    this.entries.update((entries) => entries.filter((e) => e.card.id !== cardId));
  }

  clearDeck(): void {
    this.clearPendingDeckCardClick();
    this.entries.set([]);
  }

  private clearPendingDeckCardClick(): void {
    if (!this.deckCardClickTimer) return;
    clearTimeout(this.deckCardClickTimer);
    this.deckCardClickTimer = null;
  }

  saveDeck(): void {
    if (!this.isValid() || this.saving()) return;
    const player = this.session.currentPlayer()!;
    // El BE espera cardIds: string[] — lista plana con una entrada por copia de cada carta
    const cardIds = this.entries().flatMap((e) => Array<string>(e.quantity).fill(e.card.id));
    const nextName = this.deckName().trim() || 'Mi mazo';
    const editId = this.editDeckId();
    const customizations = loadDeckCustomizationOverrides();
    const customizationKey = editId === null ? DRAFT_DECK_CUSTOMIZATION_KEY : String(editId);
    const selection = customizations[customizationKey] ?? DEFAULT_DECK_CUSTOMIZATION_SELECTION;

    const request = {
      name: nextName,
      playerId: Number(player.id),
      cardIds,
      deckBox: selection.deckBox,
      sleeve: selection.sleeve,
      coin: selection.coin,
    };
    const wasCreatingDeck = this.createDeckMode();
    this.saving.set(true);
    this.error.set('');

    const op$ =
      editId !== null ? this.deckService.update(editId, request) : this.deckService.create(request);

    op$.subscribe({
      next: (savedDeck) => {
        if (wasCreatingDeck) {
          const playerId = Number(player.id);
          const next = Number(localStorage.getItem(DECK_COUNT_KEY(playerId)) ?? 0) + 1;
          localStorage.setItem(DECK_COUNT_KEY(playerId), String(next));
          const customizations = this.deckCustomizationOverrides();
          const draftCustomization = customizations[DRAFT_DECK_CUSTOMIZATION_KEY];
          if (draftCustomization) {
            const { [DRAFT_DECK_CUSTOMIZATION_KEY]: _discardedDraft, ...savedCustomizations } =
              customizations;
            const nextCustomizations = {
              ...savedCustomizations,
              [String(savedDeck.id)]: draftCustomization,
            };
            this.deckCustomizationOverrides.set(nextCustomizations);
            saveDeckCustomizationOverrides(nextCustomizations);
          }
        }
        this.decks.update((decks) => {
          const index = decks.findIndex((deck) => Number(deck.id) === Number(savedDeck.id));
          if (index < 0) return [savedDeck, ...decks];
          const next = [...decks];
          next[index] = savedDeck;
          return next;
        });
        this.selectDeck(savedDeck);
        this.editDeckId.set(Number(savedDeck.id));
        this.createDeckMode.set(false);
        this.saving.set(false);
        this.router.navigate(['/deck-builder']);
      },
      error: (err) => {
        this.error.set(
          `Error al guardar (${err?.status ?? '?'}): ${err?.error?.message ?? 'intentá de nuevo'}`,
        );
        this.saving.set(false);
      },
    });
  }

  deleteDeck(): void {
    const editId = this.editDeckId();
    if (editId === null || this.deleting()) return;
    this.deleting.set(true);
    this.error.set('');
    this.deckService.delete(editId).subscribe({
      next: () => this.router.navigate(['/lobby']),
      error: () => {
        this.error.set('No se pudo eliminar el mazo.');
        this.deleting.set(false);
      },
    });
  }
}
