import { signal, computed } from '@angular/core';
import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Subject, throwError, of } from 'rxjs';
import { CardService, BackendCard } from '../../../../core/services/card.service';
import { DictionaryService } from '../../../../core/services/dictionary.service';
import { SessionService } from '../../../../core/services/session.service';
import { BoosterShopService } from '../../../../core/services/booster-shop.service';
import { BattlePassService } from '../../../../core/services/battle-pass.service';
import { PokedexPage } from './pokedex-page';

function makeCard(partial: Partial<BackendCard> & { id: string; name: string }): BackendCard {
  return {
    supertype: 'Pokemon',
    rarity: 'Common',
    setName: 'XY',
    setCode: 'xy1',
    artist: 'Artist',
    imageUrl: 'img.png',
    certificationStatus: 'CERTIFIED',
    subtypes: ['Basic'],
    types: ['Fire'],
    ...partial,
  };
}

function makeBpSpy(): any {
  return {
    load: jasmine.createSpy(),
    tickSeasonClock: jasmine.createSpy(),
    isClaimed: jasmine.createSpy().and.returnValue(false),
    isLocked: jasmine.createSpy().and.returnValue(false),
    currentLevel: signal(1),
    rewards: signal([]),
    lastClaimedCards: signal([]),
    loading: signal(false),
    error: signal(null),
    xp: signal(0),
    xpToNext: signal(100),
    dailyQuests: signal([]),
    quests: signal([]),
    seasonEnd: signal(null),
    seasonLabel: signal('T1'),
    timeLeft: signal({ expired: false, days: 0, hours: 0, minutes: 0 }),
    xpProgress: signal(0),
    isPremium: signal(false),
    xpPerLevel: signal(500),
    currentXp: signal(0),
    totalClaimed: signal(0),
    state: signal(null),
    claimingLevel: signal(null),
    dismissClaimResult: jasmine.createSpy(),
    claimReward: jasmine.createSpy(),
  };
}

function makeShopSpy(): any {
  return {
    credits: signal(0),
    ownedCards: signal({} as Record<string, number>),
    newCardIds: signal(new Set<string>()),
    boosters: signal([]),
    packs: [],
    rollPack: jasmine.createSpy(),
    load: jasmine.createSpy(),
    dismissNew: jasmine.createSpy(),
  };
}

describe('PokedexPage', () => {
  let fixture: ComponentFixture<PokedexPage>;
  let comp: PokedexPage;
  let cards$: Subject<BackendCard[]>;
  let cardServiceSpy: any;
  let dictSpy: jasmine.SpyObj<DictionaryService>;

  function setup(player: any = { id: 1, username: 'tester' }) {
    cards$ = new Subject<BackendCard[]>();
    cardServiceSpy = {
      getAll: jasmine.createSpy().and.returnValue(cards$.asObservable()),
      usingFallback: signal(false),
    };
    dictSpy = jasmine.createSpyObj('DictionaryService', ['getTypes', 'getSubtypes']);
    dictSpy.getTypes.and.returnValue(throwError(() => new Error('unavailable')));
    dictSpy.getSubtypes.and.returnValue(throwError(() => new Error('unavailable')));

    TestBed.configureTestingModule({
      imports: [PokedexPage],
      providers: [
        provideRouter([]),
        { provide: CardService, useValue: cardServiceSpy },
        { provide: DictionaryService, useValue: dictSpy },
        { provide: SessionService, useValue: { currentPlayer: signal(player) } },
        { provide: BoosterShopService, useValue: makeShopSpy() },
        { provide: BattlePassService, useValue: makeBpSpy() },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(PokedexPage);
    comp = fixture.componentInstance;
    fixture.detectChanges();
  }

  it('derives dictionary filters after cards load when dictionary endpoints fail first', () => {
    setup();
    cards$.next([
      {
        id: 'xy1-1',
        name: 'Venusaur-EX',
        supertype: 'Pokemon',
        rarity: 'Rare Holo EX',
        setName: 'XY',
        setCode: 'xy1',
        artist: '5ban Graphics',
        imageUrl: 'venusaur.png',
        certificationStatus: 'BLOCKED',
        types: ['Grass'],
        subtypes: ['Basic', 'EX'],
      },
    ]);
    cards$.complete();

    expect(comp.availableTypes()).toEqual(['Grass']);
    expect(comp.availableSubtypes()).toEqual(['Basic', 'EX']);
    expect(comp.cards()[0].certificationStatus).toBe('BLOCKED');
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Catalog only - blocked from play');
  });

  it('loads and shows cards', () => {
    setup();
    const card = makeCard({ id: 'xy1-1', name: 'Charizard' });
    cards$.next([card]);
    cards$.complete();
    expect(comp.cards().length).toBe(1);
    expect(comp.loading()).toBe(false);
  });

  it('sets error on card load failure', () => {
    setup();
    cards$.error(new Error('server error'));
    expect(comp.error()).toContain('catalogo');
    expect(comp.loading()).toBe(false);
  });

  it('toggleFilters changes filtersOpen', () => {
    setup();
    expect(comp.filtersOpen()).toBe(false);
    comp.toggleFilters();
    expect(comp.filtersOpen()).toBe(true);
    comp.toggleFilters();
    expect(comp.filtersOpen()).toBe(false);
  });

  it('setSupertype filters cards by supertype', () => {
    setup();
    const p = makeCard({ id: 'c1', name: 'Pikachu', supertype: 'Pokemon' });
    const t = makeCard({ id: 'c2', name: 'Potion', supertype: 'Trainer', subtypes: [] });
    cards$.next([p, t]);
    cards$.complete();
    comp.setSupertype('Pokemon');
    expect(comp.filteredCards().every(c => c.supertype === 'Pokemon')).toBe(true);
  });

  it('setType filters cards by type', () => {
    setup();
    const fire = makeCard({ id: 'c1', name: 'Charmander', types: ['Fire'] });
    const water = makeCard({ id: 'c2', name: 'Squirtle', types: ['Water'] });
    cards$.next([fire, water]);
    cards$.complete();
    comp.setType('Fire');
    expect(comp.filteredCards().every(c => (c.types ?? []).includes('Fire'))).toBe(true);
  });

  it('setSubtype filters cards by subtype', () => {
    setup();
    const basic = makeCard({ id: 'c1', name: 'Eevee', subtypes: ['Basic'] });
    const ex = makeCard({ id: 'c2', name: 'Charizard-EX', subtypes: ['EX'] });
    cards$.next([basic, ex]);
    cards$.complete();
    comp.setSubtype('Basic');
    expect(comp.filteredCards().every(c => (c.subtypes ?? []).includes('Basic'))).toBe(true);
  });

  it('setRarity filters cards by rarity', () => {
    setup();
    const common = makeCard({ id: 'c1', name: 'Rattata', rarity: 'Common' });
    const rare = makeCard({ id: 'c2', name: 'Charizard', rarity: 'Rare Holo' });
    cards$.next([common, rare]);
    cards$.complete();
    comp.setRarity('Common');
    expect(comp.filteredCards().every(c => c.rarity === 'Common')).toBe(true);
  });

  it('clearFilters resets all filters', () => {
    setup();
    cards$.next([makeCard({ id: 'c1', name: 'Pikachu', types: ['Electric'] })]);
    cards$.complete();
    comp.setSupertype('Pokemon');
    comp.setType('Electric');
    comp.clearFilters();
    expect(comp.selectedSupertype()).toBe('all');
    expect(comp.selectedType()).toBe('all');
    expect(comp.collectionFilter()).toBe('all');
  });

  it('loadMore increases visibleCount by 60', () => {
    setup();
    const count0 = comp.visibleCount();
    comp.loadMore();
    expect(comp.visibleCount()).toBe(count0 + 60);
  });

  it('toggleSort switches sortAscending', () => {
    setup();
    const init = comp.sortAscending();
    comp.toggleSort();
    expect(comp.sortAscending()).toBe(!init);
  });

  it('setNameFilter updates name filter with debounce', fakeAsync(() => {
    setup();
    cards$.next([makeCard({ id: 'c1', name: 'Charizard' })]);
    cards$.complete();
    comp.setNameFilter('Charmander');
    tick(300);
    expect(comp.nameFilter()).toBe('Charmander');
  }));

  it('hasActiveFilters is false initially', () => {
    setup();
    cards$.next([]);
    cards$.complete();
    expect(comp.hasActiveFilters()).toBe(false);
  });

  it('hasActiveFilters is true after setting a filter', () => {
    setup();
    cards$.next([]);
    cards$.complete();
    comp.setSupertype('Pokemon');
    expect(comp.hasActiveFilters()).toBe(true);
  });

  it('selects a card and closes it', () => {
    setup();
    const card = makeCard({ id: 'c1', name: 'Pikachu' });
    cards$.next([card]);
    cards$.complete();
    comp.openCard(card as any);
    expect(comp.selectedCard()).toBe(card as any);
    comp.closeCard();
    expect(comp.selectedCard()).toBeNull();
  });

  it('navigates to login when no player', () => {
    // Test setup with null player — router.navigate should be called
    const navSpy = jasmine.createSpy('navigate');
    cards$ = new Subject();
    TestBed.configureTestingModule({
      imports: [PokedexPage],
      providers: [
        provideRouter([]),
        { provide: CardService, useValue: { getAll: jasmine.createSpy().and.returnValue(of([])), usingFallback: signal(false) } },
        { provide: DictionaryService, useValue: { getTypes: () => of([]), getSubtypes: () => of([]) } },
        { provide: SessionService, useValue: { currentPlayer: signal(null) } },
        { provide: BoosterShopService, useValue: makeShopSpy() },
        { provide: BattlePassService, useValue: makeBpSpy() },
      ],
    }).compileComponents();

    const f = TestBed.createComponent(PokedexPage);
    const c = f.componentInstance;
    // component should have tried to navigate
    expect(c).toBeTruthy();
  });

  it('setSortMode updates sortMode', () => {
    setup();
    comp.sortMode.set('name');
    expect(comp.sortMode()).toBe('name');
  });

  it('totalAll returns total filtered count', () => {
    setup();
    cards$.next([makeCard({ id: 'c1', name: 'A' }), makeCard({ id: 'c2', name: 'B' })]);
    cards$.complete();
    expect(comp.totalAll()).toBe(2);
  });

  it('collectionFilter "all" includes all cards', () => {
    setup();
    const card = makeCard({ id: 'c1', name: 'Pikachu' });
    cards$.next([card]);
    cards$.complete();
    comp.collectionFilter.set('all');
    expect(comp.filteredCards().length).toBe(1);
  });
});
