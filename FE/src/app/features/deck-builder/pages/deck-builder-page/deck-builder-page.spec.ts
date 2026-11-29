import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, provideRouter } from '@angular/router';
import { of, Subject } from 'rxjs';
import { signal } from '@angular/core';
import { CardService, BackendCard } from '../../../../core/services/card.service';
import { DeckService } from '../../../../core/services/deck.service';
import { SessionService } from '../../../../core/services/session.service';
import { BoosterShopService } from '../../../../core/services/booster-shop.service';
import { DeckBuilderPage } from './deck-builder-page';

// --------------- helpers de stubs de carta ---------------

function makeCard(partial: Partial<BackendCard> & { id: string; name: string }): BackendCard {
  return {
    supertype: 'Pokemon',
    rarity: 'Common',
    setName: 'XY',
    setCode: 'xy1',
    artist: 'Test',
    imageUrl: 'img.png',
    certificationStatus: 'CERTIFIED',
    subtypes: [],
    types: [],
    ...partial,
  };
}

const basicPokemon = makeCard({ id: 'xy1-1', name: 'Bulbasaur', subtypes: ['Basic'] });
const nonBasicCard = makeCard({
  id: 'xy1-2',
  name: 'Ivy Trainer',
  supertype: 'Trainer',
  subtypes: [],
});
const aceSpecCard = makeCard({
  id: 'bw10-ace',
  name: 'Computer Search',
  supertype: 'Trainer',
  subtypes: ['ACE SPEC'],
});
const basicEnergy = makeCard({
  id: 'xy1-e',
  name: 'Grass Energy',
  supertype: 'Energy',
  subtypes: [],
});
const specialEnergy = makeCard({
  id: 'xy1-se',
  name: 'Double Dragon Energy',
  supertype: 'Energy',
  subtypes: ['Special'],
});

// --------------- setup compartido ---------------

function buildDeps(ownedCards: Record<string, number> | null = null) {
  const cards$ = new Subject<BackendCard[]>();
  return {
    cards$,
    CardServiceStub: {
      getAll: () => cards$.asObservable(),
      grantCardsToPlayer: () => of(undefined),
    },
    DeckServiceStub: { getById: () => of({ id: 1, name: 'x', playerId: 1, cards: [] }) },
    SessionServiceStub: { currentPlayer: () => ({ id: 1, name: 'Ash' }) },
    BoosterShopServiceStub: {
      ownedCards: signal(
        ownedCards ?? (new Proxy({}, { get: () => 99 }) as Record<string, number>),
      ),
    },
    RouterStub: { navigate: jasmine.createSpy('navigate') },
    ActivatedRouteStub: { snapshot: { paramMap: { get: () => null } } },
  };
}

async function createComponent(deps = buildDeps()): Promise<ComponentFixture<DeckBuilderPage>> {
  await TestBed.configureTestingModule({
    imports: [DeckBuilderPage],
    providers: [
      provideRouter([]),
      { provide: CardService, useValue: deps.CardServiceStub },
      { provide: DeckService, useValue: deps.DeckServiceStub },
      { provide: SessionService, useValue: deps.SessionServiceStub },
      { provide: BoosterShopService, useValue: deps.BoosterShopServiceStub },
      { provide: ActivatedRoute, useValue: deps.ActivatedRouteStub },
    ],
  }).compileComponents();
  const fixture = TestBed.createComponent(DeckBuilderPage);
  fixture.detectChanges();
  return fixture;
}

// --------------- specs ---------------

describe('DeckBuilderPage certification', () => {
  it('shows only certified cards in the catalog', async () => {
    const blocked = makeCard({
      id: 'xy1-blocked',
      name: 'Blocked',
      certificationStatus: 'BLOCKED',
    });
    const inReview = makeCard({
      id: 'xy1-review',
      name: 'Review',
      certificationStatus: 'IN_REVIEW',
    });
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([basicPokemon, blocked, inReview]);
    deps.cards$.complete();

    expect(comp.filteredCards().map((card) => card.id)).toEqual([basicPokemon.id]);
  });

  it('shows only cards owned by the player in the catalog', async () => {
    const unowned = makeCard({ id: 'xy1-99', name: 'Unowned Card' });
    const deps = buildDeps({ [basicPokemon.id]: 2 });
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([basicPokemon, unowned]);
    deps.cards$.complete();

    expect(comp.filteredCards().map((card) => card.id)).toEqual([basicPokemon.id]);
  });

  it('prevents adding an uncertified card', async () => {
    const blocked = makeCard({
      id: 'xy1-blocked',
      name: 'Blocked',
      certificationStatus: 'BLOCKED',
    });
    const fixture = await createComponent(buildDeps());

    expect(fixture.componentInstance.canAdd(blocked)).toBeFalse();
  });

  it('prevents adding more copies than the player owns', async () => {
    const deps = buildDeps({ [basicPokemon.id]: 1 });
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([basicPokemon]);
    deps.cards$.complete();
    comp.entries.set([{ card: basicPokemon, quantity: 2 }]);

    expect(comp.canAdd(basicPokemon)).toBeFalse();
    expect(comp.validationErrors()).toContain(
      `No tenes suficientes copias en tu coleccion: ${basicPokemon.name} (2/1)`,
    );
  });

  it('keeps a legacy blocked card visible but makes the deck invalid', async () => {
    const blocked = makeCard({
      id: 'xy1-blocked',
      name: 'Blocked',
      certificationStatus: 'BLOCKED',
      subtypes: ['Basic'],
    });
    const fixture = await createComponent(buildDeps());
    const comp = fixture.componentInstance;

    comp.entries.set([
      { card: blocked, quantity: 1 },
      { card: basicEnergy, quantity: 59 },
    ]);

    expect(comp.isValid()).toBeFalse();
    expect(comp.validationErrors()).toContain('El mazo contiene cartas no certificadas: Blocked');
  });

  it('reports and rejects an uncertified imported card', async () => {
    const blocked = makeCard({
      id: 'xy1-25',
      name: 'Blocked Import',
      certificationStatus: 'BLOCKED',
    });
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;
    deps.cards$.next([blocked]);
    deps.cards$.complete();
    comp.importText.set('1 Blocked Import xy1 25');

    comp.applyImport();

    expect(comp.entries()).toEqual([]);
    expect(comp.importErrors()).toContain('Carta no certificada: "Blocked Import" (xy1)');
  });
});

describe('DeckBuilderPage — validaciones live', () => {
  it('estado inicial: mazo vacío genera error de 60 cartas y de Pokémon Básico', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([]);
    deps.cards$.complete();

    const errors = comp.validationErrors();
    expect(errors).toContain('Necesitás exactamente 60 cartas (tenés 0)');
    expect(errors).toContain('Necesitás al menos 1 Pokémon Básico');
  });

  it('addCard() incrementa el total y refleja el error actualizado', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([basicPokemon]);
    deps.cards$.complete();

    comp.addCard(basicPokemon);

    expect(comp.totalCards()).toBe(1);
    const errors = comp.validationErrors();
    expect(errors).toContain('Necesitás exactamente 60 cartas (tenés 1)');
    // Pokémon Básico ya presente — ese error no debe aparecer
    expect(errors).not.toContain('Necesitás al menos 1 Pokémon Básico');
  });

  it('addCardFromCollection() agrega una copia con click directo', async () => {
    spyOn(window, 'matchMedia').and.returnValue({ matches: true } as MediaQueryList);
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;
    const event = new MouseEvent('click');
    spyOn(event, 'stopPropagation');

    deps.cards$.next([basicPokemon]);
    deps.cards$.complete();

    comp.addCardFromCollection(basicPokemon, event);

    expect(event.stopPropagation).toHaveBeenCalled();
    expect(comp.quantityOf(basicPokemon.id)).toBe(1);
  });

  it('addCardFromCollection() no agrega cuando la carta esta bloqueada por reglas', async () => {
    spyOn(window, 'requestAnimationFrame').and.callFake((cb: FrameRequestCallback) => {
      cb(0);
      return 0;
    });
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;
    const event = new MouseEvent('click');
    spyOn(event, 'stopPropagation');

    deps.cards$.next([nonBasicCard]);
    deps.cards$.complete();
    comp.entries.set([{ card: nonBasicCard, quantity: 4 }]);

    comp.addCardFromCollection(nonBasicCard, event);

    expect(event.stopPropagation).toHaveBeenCalled();
    expect(comp.quantityOf(nonBasicCard.id)).toBe(4);
    expect(comp.invalidAddCardId()).toBe(nonBasicCard.id);
  });

  it('removeCard() descuenta una copia por click y elimina al llegar a cero', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([basicPokemon]);
    deps.cards$.complete();
    comp.entries.set([{ card: basicPokemon, quantity: 2 }]);

    comp.removeCard(basicPokemon.id);
    expect(comp.quantityOf(basicPokemon.id)).toBe(1);

    comp.removeCard(basicPokemon.id);
    expect(comp.quantityOf(basicPokemon.id)).toBe(0);
  });

  it('el boton Vaciar mazo limpia las entradas y restaura disponibilidad', async () => {
    const deps = buildDeps({ [basicPokemon.id]: 2, [nonBasicCard.id]: 3 });
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([basicPokemon, nonBasicCard]);
    deps.cards$.complete();
    comp.createDeckMode.set(true);
    comp.entries.set([
      { card: basicPokemon, quantity: 2 },
      { card: nonBasicCard, quantity: 3 },
    ]);
    fixture.detectChanges();

    expect(comp.availableCopies(basicPokemon)).toBe(0);

    const clearButton = fixture.nativeElement.querySelector(
      'button[aria-label="Vaciar mazo"]',
    ) as HTMLButtonElement;
    expect(clearButton).not.toBeNull();
    expect(clearButton.disabled).toBeFalse();

    clearButton.click();
    fixture.detectChanges();


    expect(comp.entries()).toEqual([]);
    expect(comp.totalCards()).toBe(0);
    expect(comp.availableCopies(basicPokemon)).toBe(2);
    expect(clearButton.disabled).toBeTrue();
  });

  it('queueDeckCardRemoval() quita una copia despues del delay de click simple', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([basicPokemon]);
    deps.cards$.complete();
    comp.entries.set([{ card: basicPokemon, quantity: 2 }]);

    comp.queueDeckCardRemoval(basicPokemon.id);
    expect(comp.quantityOf(basicPokemon.id)).toBe(2);

    await new Promise((resolve) => setTimeout(resolve, 230));
    expect(comp.quantityOf(basicPokemon.id)).toBe(1);
  });

  it('openDeckCardPreview() cancela el click pendiente y no modifica el mazo', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;
    const event = new MouseEvent('dblclick');
    spyOn(event, 'stopPropagation');

    deps.cards$.next([basicPokemon]);
    deps.cards$.complete();
    comp.entries.set([{ card: basicPokemon, quantity: 2 }]);

    comp.queueDeckCardRemoval(basicPokemon.id);
    comp.openDeckCardPreview(basicPokemon, event);
    await new Promise((resolve) => setTimeout(resolve, 230));

    expect(event.stopPropagation).toHaveBeenCalled();
    expect(comp.selectedCard()).toEqual(basicPokemon);
    expect(comp.quantityOf(basicPokemon.id)).toBe(2);
  });

  it('openCardPreview() abre la vista grande sin modificar el mazo', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;
    const event = new MouseEvent('click');
    spyOn(event, 'stopPropagation');

    deps.cards$.next([basicPokemon]);
    deps.cards$.complete();

    comp.openCardPreview(basicPokemon, event);

    expect(event.stopPropagation).toHaveBeenCalled();
    expect(comp.selectedCard()).toEqual(basicPokemon);
    expect(comp.totalCards()).toBe(0);
  });

  it('la inspección de carta seleccionada no muestra INTERCAMBIAR ni mini-card duplicada', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;
    const event = new MouseEvent('dblclick');

    deps.cards$.next([basicPokemon]);
    deps.cards$.complete();
    comp.createDeckMode.set(true);
    comp.entries.set([{ card: basicPokemon, quantity: 1 }]);

    comp.openDeckCardPreview(basicPokemon, event);
    fixture.detectChanges();

    const overlay = fixture.nativeElement.querySelector(
      '.selected-card-overlay',
    ) as HTMLElement | null;

    expect(overlay).not.toBeNull();
    expect(overlay?.textContent).not.toContain('INTERCAMBIAR');
    expect(overlay?.querySelector('.selected-card-thumb')).toBeNull();
  });

  it('cierra la carta seleccionada al hacer click en el backdrop', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([basicPokemon]);
    deps.cards$.complete();
    comp.createDeckMode.set(true);
    comp.selectCard(basicPokemon);
    fixture.detectChanges();

    const overlay = fixture.nativeElement.querySelector('.selected-card-overlay') as HTMLElement;
    overlay.dispatchEvent(new MouseEvent('click', { bubbles: true }));
    fixture.detectChanges();

    expect(comp.selectedCard()).toBeNull();
    expect(fixture.nativeElement.querySelector('.selected-card-overlay')).toBeNull();
  });

  it('mantiene abierta la carta seleccionada al hacer click dentro del layout visible', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([basicPokemon]);
    deps.cards$.complete();
    comp.createDeckMode.set(true);
    comp.selectCard(basicPokemon);
    fixture.detectChanges();

    for (const selector of [
      '.selected-card-standard',
      '.selected-card-transition-stage',
      '.selected-card-controls',
    ]) {
      const visibleLayout = fixture.nativeElement.querySelector(selector) as HTMLElement;
      visibleLayout.dispatchEvent(new MouseEvent('click', { bubbles: true }));
      fixture.detectChanges();

      expect(comp.selectedCard()).toEqual(basicPokemon);
      expect(fixture.nativeElement.querySelector('.selected-card-overlay')).not.toBeNull();
    }
  });

  it('mantiene abierta la carta seleccionada al navegar con las flechas', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([basicPokemon, nonBasicCard]);
    deps.cards$.complete();
    comp.createDeckMode.set(true);
    comp.selectCard(basicPokemon);
    fixture.detectChanges();

    const nextButton = fixture.nativeElement.querySelector(
      '.selected-card-nav.is-right',
    ) as HTMLButtonElement;
    nextButton.dispatchEvent(new MouseEvent('click', { bubbles: true }));
    fixture.detectChanges();

    expect(comp.selectedCard()).toEqual(nonBasicCard);
    expect(fixture.nativeElement.querySelector('.selected-card-overlay')).not.toBeNull();

    comp.closeSelectedCard();
  });

  it('exceder límite de copias: validationErrors incluye el mensaje correcto', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([nonBasicCard]);
    deps.cards$.complete();

    // Forzamos directamente 5 copias (canAdd bloquea tras 4; manipulamos entries)
    comp.entries.set([{ card: nonBasicCard, quantity: 5 }]);

    const errors = comp.validationErrors();
    expect(errors).toContain(`Máximo 4 copias de "${nonBasicCard.name}" (tenés 5)`);
  });

  it('canAdd() bloquea agregar la 5ª copia de una carta no-básica', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([nonBasicCard]);
    deps.cards$.complete();

    comp.entries.set([{ card: nonBasicCard, quantity: 4 }]);

    expect(comp.canAdd(nonBasicCard)).toBeFalse();
  });

  it('bloqueo de 2º ACE SPEC: canAdd() devuelve false al intentar agregar otro', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([aceSpecCard]);
    deps.cards$.complete();

    comp.entries.set([{ card: aceSpecCard, quantity: 1 }]);

    expect(comp.canAdd(aceSpecCard)).toBeFalse();
  });

  it('bloqueo de 2º ACE SPEC: validationErrors incluye el mensaje correcto con 2 ACE SPEC', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    const aceSpec2 = makeCard({
      id: 'bw10-ace2',
      name: 'Scramble Switch',
      supertype: 'Trainer',
      subtypes: ['ACE SPEC'],
    });
    deps.cards$.next([aceSpecCard, aceSpec2]);
    deps.cards$.complete();

    comp.entries.set([
      { card: aceSpecCard, quantity: 1 },
      { card: aceSpec2, quantity: 1 },
    ]);

    const errors = comp.validationErrors();
    expect(errors).toContain('Solo 1 AS TÁCTICO (ACE SPEC) por mazo');
  });

  it('excepción de Energía Básica: canAdd() permite más de 4 copias', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([basicEnergy]);
    deps.cards$.complete();

    comp.entries.set([{ card: basicEnergy, quantity: 4 }]);

    expect(comp.canAdd(basicEnergy)).toBeTrue();
  });

  it('excepción de Energía Básica: validationErrors no incluye error de copia para más de 4', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([basicEnergy]);
    deps.cards$.complete();

    comp.entries.set([{ card: basicEnergy, quantity: 10 }]);

    const errors = comp.validationErrors();
    expect(errors).not.toContain(jasmine.stringContaining(`"${basicEnergy.name}"`));
  });

  it('Energía Especial: validationErrors incluye mensaje al exceder 4', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([specialEnergy]);
    deps.cards$.complete();

    comp.entries.set([{ card: specialEnergy, quantity: 5 }]);

    const errors = comp.validationErrors();
    expect(errors).toContain('Máximo 4 Energías Especiales (tenés 5)');
  });

  it('isValid es false con mazo incompleto y true con un mazo de 60 cartas válido', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;

    deps.cards$.next([basicPokemon, basicEnergy]);
    deps.cards$.complete();

    expect(comp.isValid()).toBeFalse();

    // 1 básico + 59 energías básicas = 60 cartas válidas
    comp.entries.set([
      { card: basicPokemon, quantity: 1 },
      { card: basicEnergy, quantity: 59 },
    ]);

    expect(comp.isValid()).toBeTrue();
  });
});

describe('DeckBuilderPage — sin sesión', () => {
  it('redirige a "/" si no hay jugador en sesión', async () => {
    const cards$ = new Subject<BackendCard[]>();

    await TestBed.configureTestingModule({
      imports: [DeckBuilderPage],
      providers: [
        provideRouter([]),
        { provide: CardService, useValue: { getAll: () => cards$.asObservable() } },
        { provide: DeckService, useValue: { getById: () => of(null) } },
        { provide: SessionService, useValue: { currentPlayer: () => null } },
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: { get: () => null } } } },
      ],
    }).compileComponents();

    const router = TestBed.inject(Router);
    spyOn(router, 'navigate');

    const fixture = TestBed.createComponent(DeckBuilderPage);
    fixture.detectChanges();

    expect(router.navigate).toHaveBeenCalledWith(['/auth/login']);
  });
});

describe('DeckBuilderPage — advertencia de cobertura de energía', () => {
  const fightingMon = makeCard({
    id: 'xy1-100',
    name: 'Timburr',
    subtypes: ['Basic'],
    types: ['Fighting'],
    attacks: [{ name: 'Pummel', damage: '20', cost: ['Fighting', 'Colorless'] }],
  });
  const fightingEnergy = makeCard({
    id: 'xy1-fe',
    name: 'Fighting Energy',
    supertype: 'Energy',
    subtypes: [],
  });
  const darknessEnergy = makeCard({
    id: 'xy1-de',
    name: 'Darkness Energy',
    supertype: 'Energy',
    subtypes: [],
  });
  const rainbowEnergy = makeCard({
    id: 'xy1-rb',
    name: 'Rainbow Energy',
    supertype: 'Energy',
    subtypes: ['Special'],
  });

  it('advierte cuando un Pokémon no tiene energía de su tipo de ataque', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;
    deps.cards$.next([fightingMon, darknessEnergy]);
    deps.cards$.complete();

    comp.entries.set([
      { card: fightingMon, quantity: 1 },
      { card: darknessEnergy, quantity: 3 },
    ]);

    const warnings = comp.energyWarnings();
    expect(warnings.length).toBe(1);
    expect(warnings[0]).toContain('Timburr');
    expect(warnings[0]).toContain('Lucha');
  });

  it('no advierte cuando el mazo tiene la energía del tipo requerido', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;
    deps.cards$.next([fightingMon, fightingEnergy]);
    deps.cards$.complete();

    comp.entries.set([
      { card: fightingMon, quantity: 1 },
      { card: fightingEnergy, quantity: 2 },
    ]);

    expect(comp.energyWarnings()).toEqual([]);
  });

  it('Rainbow Energy cubre cualquier tipo', async () => {
    const deps = buildDeps();
    const fixture = await createComponent(deps);
    const comp = fixture.componentInstance;
    deps.cards$.next([fightingMon, rainbowEnergy]);
    deps.cards$.complete();

    comp.entries.set([
      { card: fightingMon, quantity: 1 },
      { card: rainbowEnergy, quantity: 2 },
    ]);

    expect(comp.energyWarnings()).toEqual([]);
  });
});
