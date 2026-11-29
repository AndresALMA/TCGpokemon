import { ComponentFixture, TestBed } from '@angular/core/testing';
import { DecisionModalComponent } from './decision-modal';
import type { BackendCard } from '../../../core/services/card.service';
import type { PendingDecision } from '../../../shared/models/game.model';

describe('DecisionModalComponent', () => {
  let fixture: ComponentFixture<DecisionModalComponent>;
  let comp: DecisionModalComponent;
  let nativeEl: HTMLElement;

  function makeDecision(
    type: PendingDecision['type'],
    overrides: Partial<Omit<PendingDecision, 'type'>> = {},
  ): PendingDecision {
    return {
      type,
      playerId: 'p1',
      options: ['card-001', 'card-002'],
      minSelections: 1,
      maxSelections: 1,
      allowedValues: null,
      allowedActions: [],
      selectionKind: 'CARD',
      may: false,
      ...overrides,
    } as PendingDecision;
  }

  function makeCard(id: string, name: string, imageUrl = ''): BackendCard {
    return { id, name, supertype: 'Pokémon', imageUrl } as BackendCard;
  }

  function setDecision(
    decision: PendingDecision,
    cardMap: ReadonlyMap<string, BackendCard> = new Map(),
  ): void {
    fixture.componentRef.setInput('decision', decision);
    fixture.componentRef.setInput('cardMap', cardMap);
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DecisionModalComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(DecisionModalComponent);
    comp = fixture.componentInstance;
    nativeEl = fixture.nativeElement as HTMLElement;
  });

  it('creates the component', () => {
    setDecision(makeDecision('SEARCH_POKEMON'));
    expect(comp).toBeTruthy();
  });

  // ── title() ────────────────────────────────────────────────

  describe('title()', () => {
    const KNOWN_TITLES: Array<[PendingDecision['type'], string]> = [
      ['SEARCH_POKEMON', 'Buscar un Pokémon en el mazo'],
      ['SEARCH_SUPPORTER', 'Buscar un Supporter en el mazo'],
      ['SEARCH_DECK_ANY_CARD', 'Buscar una carta en el mazo'],
      ['SEARCH_STAGE2_TO_BENCH', 'Elegir Pokémon Etapa 2 para la Banca'],
      ['EVOLVE_FROM_DECK', 'Evolucionar desde el mazo'],
      ['REVIVE_POKEMON', 'Revivir un Pokémon del descarte'],
      ['GRABBER_TO_BOTTOM', 'Elegí la carta a enviar al fondo'],
      ['ATTACH_FROM_DISCARD_TO_BENCH', 'Adjuntar energía del descarte'],
      ['REORDER_TOP_DECK', 'Ordenar las cartas superiores del mazo'],
      ['OPPONENT_TOP_REVEAL', 'Carta revelada del mazo rival'],
      ['ERIKA_INVITATION', 'Invitación de Erika — elige Pokémon Planta'],
      ['CHOOSE_PRIZE_CARD', 'Elegir carta(s) de premio'],
      ['PEEK_PRIZE', 'Mirar una carta de premio'],
      ['REVEAL_PRIZE', 'Revelar una carta de premio'],
      ['SWAP_PRIZE', 'Intercambiar carta de premio'],
      ['PLAY_FROM_PRIZE', 'Jugar Pokémon desde la zona de premios'],
      ['CHOOSE_BENCH_DISCARD', 'Elegir Pokémon de banca para descartar'],
    ];

    for (const [type, expected] of KNOWN_TITLES) {
      it(`maps ${type} → "${expected}"`, () => {
        setDecision(makeDecision(type));
        expect(nativeEl.querySelector('.dm-title')?.textContent?.trim()).toBe(expected);
      });
    }

    it('falls back to "Elegir una carta" for types without a mapping', () => {
      setDecision(makeDecision('CHOOSE_FIRST_PLAYER'));
      expect(nativeEl.querySelector('.dm-title')?.textContent?.trim()).toBe('Elegir una carta');
    });
  });

  // ── parseBenchIndex() / parsePrizeIndex() ──────────────────

  describe('parseBenchIndex()', () => {
    beforeEach(() => setDecision(makeDecision('CHOOSE_BENCH_DISCARD')));

    it('extracts 0 from BENCH_0', () => {
      expect(comp.parseBenchIndex('BENCH_0')).toBe(0);
    });

    it('extracts 3 from BENCH_3', () => {
      expect(comp.parseBenchIndex('BENCH_3')).toBe(3);
    });
  });

  describe('parsePrizeIndex()', () => {
    beforeEach(() =>
      setDecision(makeDecision('CHOOSE_PRIZE_CARD', { options: ['PRIZE_0'] })),
    );

    it('extracts 0 from PRIZE_0', () => {
      expect(comp.parsePrizeIndex('PRIZE_0')).toBe(0);
    });

    it('extracts 5 from PRIZE_5', () => {
      expect(comp.parsePrizeIndex('PRIZE_5')).toBe(5);
    });
  });

  // ── State reset on decision change ────────────────────────

  describe('state reset when decision type changes', () => {
    it('resets selection so confirm becomes disabled again', () => {
      setDecision(makeDecision('ERIKA_INVITATION', {
        options: ['c1', 'c2'], maxSelections: 2, minSelections: 1,
      }));
      (nativeEl.querySelectorAll('.dm-card-btn')[0] as HTMLElement).click();
      fixture.detectChanges();
      expect((nativeEl.querySelector('.dm-btn-confirm') as HTMLButtonElement).disabled).toBe(false);

      setDecision(makeDecision('CHOOSE_PRIZE_CARD', {
        options: ['PRIZE_0', 'PRIZE_1'], maxSelections: 1, minSelections: 1,
      }));
      expect((nativeEl.querySelector('.dm-btn-confirm') as HTMLButtonElement).disabled).toBe(true);
    });

    it('resets order state so confirm becomes disabled again', () => {
      setDecision(makeDecision('REORDER_TOP_DECK', { options: ['c1', 'c2'] }));
      const [first, second] = Array.from(
        nativeEl.querySelectorAll('.dm-card-btn'),
      ) as HTMLElement[];
      first.click(); second.click();
      fixture.detectChanges();
      expect((nativeEl.querySelector('.dm-btn-confirm') as HTMLButtonElement).disabled).toBe(false);

      setDecision(makeDecision('SEARCH_POKEMON', { options: ['c3'] }));
      setDecision(makeDecision('REORDER_TOP_DECK', { options: ['c3', 'c4'] }));
      expect((nativeEl.querySelector('.dm-btn-confirm') as HTMLButtonElement).disabled).toBe(true);
    });
  });

  // ── DOM: OPPONENT_TOP_REVEAL (read-only path) ──────────────

  describe('DOM — OPPONENT_TOP_REVEAL', () => {
    it('shows the "Entendido" confirm button', () => {
      setDecision(
        makeDecision('OPPONENT_TOP_REVEAL', { options: ['c1'] }),
        new Map([['c1', makeCard('c1', 'Pikachu', 'https://img/pika.png')]]),
      );
      const btn = nativeEl.querySelector('.dm-btn-confirm');
      expect(btn?.textContent?.trim()).toBe('Entendido');
    });

    it('emits ACK via resolved when Entendido is clicked', () => {
      setDecision(makeDecision('OPPONENT_TOP_REVEAL', { options: ['c1'] }));
      const spy = jasmine.createSpy();
      const sub = comp.resolved.subscribe(spy);

      (nativeEl.querySelector('.dm-btn-confirm') as HTMLElement).click();

      expect(spy).toHaveBeenCalledWith('ACK');
      sub.unsubscribe();
    });

    it('shows the card image when cardMap has an imageUrl', () => {
      setDecision(
        makeDecision('OPPONENT_TOP_REVEAL', { options: ['c1'] }),
        new Map([['c1', makeCard('c1', 'Pikachu', 'https://img/pika.png')]]),
      );
      const img = nativeEl.querySelector('img.dm-reveal-card') as HTMLImageElement;
      expect(img).toBeTruthy();
      expect(img.src).toContain('pika.png');
    });

    it('shows dm-reveal-fallback when card imageUrl is empty', () => {
      setDecision(
        makeDecision('OPPONENT_TOP_REVEAL', { options: ['c1'] }),
        new Map([['c1', makeCard('c1', 'Pikachu', '')]]),
      );
      expect(nativeEl.querySelector('.dm-reveal-fallback')).toBeTruthy();
      expect(nativeEl.textContent).toContain('Pikachu');
    });

    it('shows optId as fallback when card is not in cardMap', () => {
      setDecision(makeDecision('OPPONENT_TOP_REVEAL', { options: ['unknown-id'] }));
      expect(nativeEl.textContent).toContain('unknown-id');
    });
  });

  // ── DOM: CHOOSE_PRIZE_CARD (prize selection path) ──────────

  describe('DOM — CHOOSE_PRIZE_CARD', () => {
    it('renders one prize slot per option', () => {
      setDecision(makeDecision('CHOOSE_PRIZE_CARD', {
        options: ['PRIZE_0', 'PRIZE_1', 'PRIZE_2'],
        maxSelections: 1, minSelections: 1,
      }));
      expect(nativeEl.querySelectorAll('.dm-prize-slot').length).toBe(3);
    });

    it('confirm button is disabled initially (nothing selected)', () => {
      setDecision(makeDecision('CHOOSE_PRIZE_CARD', {
        options: ['PRIZE_0', 'PRIZE_1'],
        maxSelections: 1, minSelections: 1,
      }));
      const btn = nativeEl.querySelector('.dm-btn-confirm') as HTMLButtonElement;
      expect(btn.disabled).toBe(true);
    });

    it('confirm button enables after selecting a prize', () => {
      setDecision(makeDecision('CHOOSE_PRIZE_CARD', {
        options: ['PRIZE_0', 'PRIZE_1'],
        maxSelections: 1, minSelections: 1,
      }));
      (nativeEl.querySelectorAll('.dm-prize-slot')[0] as HTMLElement).click();
      fixture.detectChanges();
      const btn = nativeEl.querySelector('.dm-btn-confirm') as HTMLButtonElement;
      expect(btn.disabled).toBe(false);
    });

    it('shows a checkmark on the selected prize slot', () => {
      setDecision(makeDecision('CHOOSE_PRIZE_CARD', {
        options: ['PRIZE_0', 'PRIZE_1'],
        maxSelections: 1, minSelections: 1,
      }));
      (nativeEl.querySelectorAll('.dm-prize-slot')[0] as HTMLElement).click();
      fixture.detectChanges();
      expect(nativeEl.querySelector('.dm-check')).toBeTruthy();
    });

    it('shows 1-based prize label (PRIZE_0 → "Premio 1")', () => {
      setDecision(makeDecision('CHOOSE_PRIZE_CARD', {
        options: ['PRIZE_0'],
        maxSelections: 1, minSelections: 1,
      }));
      expect(nativeEl.textContent).toContain('Premio 1');
    });

    it('emits resolvedMany when confirm is clicked after selection', () => {
      setDecision(makeDecision('CHOOSE_PRIZE_CARD', {
        options: ['PRIZE_0', 'PRIZE_1'],
        maxSelections: 1, minSelections: 1,
      }));
      const spy = jasmine.createSpy();
      const sub = comp.resolvedMany.subscribe(spy);

      (nativeEl.querySelectorAll('.dm-prize-slot')[0] as HTMLElement).click();
      fixture.detectChanges();
      (nativeEl.querySelector('.dm-btn-confirm') as HTMLElement).click();

      expect(spy).toHaveBeenCalledWith(['PRIZE_0']);
      sub.unsubscribe();
    });

    it('stays disabled when minSelections is 2 and only 1 is selected', () => {
      setDecision(makeDecision('CHOOSE_PRIZE_CARD', {
        options: ['PRIZE_0', 'PRIZE_1'],
        maxSelections: 2, minSelections: 2,
      }));
      (nativeEl.querySelectorAll('.dm-prize-slot')[0] as HTMLElement).click();
      fixture.detectChanges();
      const btn = nativeEl.querySelector('.dm-btn-confirm') as HTMLButtonElement;
      expect(btn.disabled).toBe(true);
    });
  });

  // ── DOM: REORDER_TOP_DECK ──────────────────────────────────

  describe('DOM — REORDER_TOP_DECK', () => {
    it('renders one card button per option', () => {
      setDecision(makeDecision('REORDER_TOP_DECK', { options: ['c1', 'c2', 'c3'] }));
      expect(nativeEl.querySelectorAll('.dm-card-btn').length).toBe(3);
    });

    it('confirm button is disabled until all cards are ordered', () => {
      setDecision(makeDecision('REORDER_TOP_DECK', { options: ['c1', 'c2'] }));
      const btn = nativeEl.querySelector('.dm-btn-confirm') as HTMLButtonElement;
      expect(btn.disabled).toBe(true);
    });

    it('confirm button enables once all cards are ordered', () => {
      setDecision(makeDecision('REORDER_TOP_DECK', { options: ['c1', 'c2'] }));
      const [first, second] = Array.from(
        nativeEl.querySelectorAll('.dm-card-btn'),
      ) as HTMLElement[];
      first.click();
      second.click();
      fixture.detectChanges();
      const btn = nativeEl.querySelector('.dm-btn-confirm') as HTMLButtonElement;
      expect(btn.disabled).toBe(false);
    });

    it('shows an order badge with position after clicking a card', () => {
      setDecision(makeDecision('REORDER_TOP_DECK', { options: ['c1', 'c2'] }));
      (nativeEl.querySelectorAll('.dm-card-btn')[1] as HTMLElement).click();
      fixture.detectChanges();
      expect(nativeEl.querySelector('.dm-order-badge')?.textContent?.trim()).toBe('1');
    });

    it('removes order when the same card is clicked again', () => {
      setDecision(makeDecision('REORDER_TOP_DECK', { options: ['c1', 'c2'] }));
      const btn = nativeEl.querySelectorAll('.dm-card-btn')[0] as HTMLElement;
      btn.click();
      fixture.detectChanges();
      btn.click();
      fixture.detectChanges();
      expect(nativeEl.querySelector('.dm-order-badge')).toBeNull();
    });

    it('emits resolvedMany with card order when confirm is clicked', () => {
      setDecision(makeDecision('REORDER_TOP_DECK', { options: ['c1', 'c2'] }));
      const spy = jasmine.createSpy();
      const sub = comp.resolvedMany.subscribe(spy);

      const [first, second] = Array.from(
        nativeEl.querySelectorAll('.dm-card-btn'),
      ) as HTMLElement[];
      second.click(); // c2 first
      first.click();  // then c1
      fixture.detectChanges();
      (nativeEl.querySelector('.dm-btn-confirm') as HTMLElement).click();

      expect(spy).toHaveBeenCalledWith(['c2', 'c1']);
      sub.unsubscribe();
    });

    it('shows Omitir when may is true', () => {
      setDecision(makeDecision('REORDER_TOP_DECK', { options: ['c1', 'c2'], may: true }));
      expect(nativeEl.querySelector('.dm-btn-skip')).toBeTruthy();
    });

    it('clicking Omitir emits SKIP', () => {
      setDecision(makeDecision('REORDER_TOP_DECK', { options: ['c1'], may: true }));
      const spy = jasmine.createSpy();
      const sub = comp.resolved.subscribe(spy);

      (nativeEl.querySelector('.dm-btn-skip') as HTMLElement).click();

      expect(spy).toHaveBeenCalledWith('SKIP');
      sub.unsubscribe();
    });
  });

  // ── DOM: ATTACH_FROM_DISCARD_TO_BENCH (bench target path) ──

  describe('DOM — ATTACH_FROM_DISCARD_TO_BENCH bench target', () => {
    it('renders one bench button per option', () => {
      setDecision(makeDecision('ATTACH_FROM_DISCARD_TO_BENCH', {
        options: ['BENCH_0', 'BENCH_2'],
      }));
      expect(nativeEl.querySelectorAll('.dm-bench-btn').length).toBe(2);
    });

    it('bench button text shows 1-based slot number', () => {
      setDecision(makeDecision('ATTACH_FROM_DISCARD_TO_BENCH', {
        options: ['BENCH_0', 'BENCH_2'],
      }));
      const labels = Array.from(nativeEl.querySelectorAll('.dm-bench-btn')).map(
        (b) => b.textContent?.trim(),
      );
      expect(labels[0]).toContain('Banca #1');
      expect(labels[1]).toContain('Banca #3');
    });

    it('clicking a bench button emits that optId via resolved', () => {
      setDecision(makeDecision('ATTACH_FROM_DISCARD_TO_BENCH', {
        options: ['BENCH_0', 'BENCH_2'],
      }));
      const spy = jasmine.createSpy();
      const sub = comp.resolved.subscribe(spy);

      (nativeEl.querySelectorAll('.dm-bench-btn')[1] as HTMLElement).click();

      expect(spy).toHaveBeenCalledWith('BENCH_2');
      sub.unsubscribe();
    });

    it('shows Omitir when may is true', () => {
      setDecision(makeDecision('ATTACH_FROM_DISCARD_TO_BENCH', {
        options: ['BENCH_0'], may: true,
      }));
      expect(nativeEl.textContent).toContain('Omitir');
    });

    it('hides Omitir when may is false', () => {
      setDecision(makeDecision('ATTACH_FROM_DISCARD_TO_BENCH', {
        options: ['BENCH_0'], may: false,
      }));
      expect(nativeEl.querySelector('.dm-btn-skip')).toBeNull();
    });
  });

  // ── DOM: CHOOSE_BENCH_DISCARD ──────────────────────────────

  describe('DOM — CHOOSE_BENCH_DISCARD', () => {
    it('renders one bench button per option', () => {
      setDecision(makeDecision('CHOOSE_BENCH_DISCARD', {
        options: ['BENCH_1', 'BENCH_3'],
        minSelections: 1, maxSelections: 2,
      }));
      expect(nativeEl.querySelectorAll('.dm-bench-btn').length).toBe(2);
    });

    it('confirm button is disabled initially', () => {
      setDecision(makeDecision('CHOOSE_BENCH_DISCARD', {
        options: ['BENCH_1', 'BENCH_3'],
        minSelections: 1, maxSelections: 2,
      }));
      const btn = nativeEl.querySelector('.dm-btn-confirm') as HTMLButtonElement;
      expect(btn.disabled).toBe(true);
    });

    it('confirm emits resolvedMany after selecting a bench slot', () => {
      setDecision(makeDecision('CHOOSE_BENCH_DISCARD', {
        options: ['BENCH_1', 'BENCH_3'],
        minSelections: 1, maxSelections: 2,
      }));
      const spy = jasmine.createSpy();
      const sub = comp.resolvedMany.subscribe(spy);

      (nativeEl.querySelectorAll('.dm-bench-btn')[0] as HTMLElement).click();
      fixture.detectChanges();
      (nativeEl.querySelector('.dm-btn-confirm') as HTMLElement).click();

      expect(spy).toHaveBeenCalledWith(['BENCH_1']);
      sub.unsubscribe();
    });
  });

  // ── DOM: multi-select (ERIKA_INVITATION) ──────────────────

  describe('DOM — multi-select (ERIKA_INVITATION)', () => {
    it('renders one card button per option', () => {
      setDecision(makeDecision('ERIKA_INVITATION', {
        options: ['c1', 'c2', 'c3'],
        maxSelections: 2, minSelections: 1,
      }));
      expect(nativeEl.querySelectorAll('.dm-card-btn').length).toBe(3);
    });

    it('confirm button is disabled until minSelections are met', () => {
      setDecision(makeDecision('ERIKA_INVITATION', {
        options: ['c1', 'c2'],
        maxSelections: 2, minSelections: 2,
      }));
      const btn = nativeEl.querySelector('.dm-btn-confirm') as HTMLButtonElement;
      expect(btn.disabled).toBe(true);
    });

    it('shows checkmark on selected card', () => {
      setDecision(makeDecision('ERIKA_INVITATION', {
        options: ['c1', 'c2'],
        maxSelections: 2, minSelections: 1,
      }));
      (nativeEl.querySelectorAll('.dm-card-btn')[0] as HTMLElement).click();
      fixture.detectChanges();
      expect(nativeEl.querySelector('.dm-check')).toBeTruthy();
    });

    it('deselects card when clicked again', () => {
      setDecision(makeDecision('ERIKA_INVITATION', {
        options: ['c1', 'c2'],
        maxSelections: 2, minSelections: 1,
      }));
      const btn0 = nativeEl.querySelectorAll('.dm-card-btn')[0] as HTMLElement;
      btn0.click();
      fixture.detectChanges();
      btn0.click();
      fixture.detectChanges();
      expect(nativeEl.querySelector('.dm-check')).toBeNull();
    });

    it('does not select more than maxSelections cards', () => {
      setDecision(makeDecision('ERIKA_INVITATION', {
        options: ['c1', 'c2', 'c3'],
        maxSelections: 2, minSelections: 1,
      }));
      const btns = Array.from(nativeEl.querySelectorAll('.dm-card-btn')) as HTMLElement[];
      btns[0].click();
      btns[1].click();
      btns[2].click(); // exceeds max
      fixture.detectChanges();
      expect(nativeEl.querySelectorAll('.dm-check').length).toBe(2);
    });

    it('emits resolvedMany with selected ids when confirm is clicked', () => {
      setDecision(makeDecision('ERIKA_INVITATION', {
        options: ['c1', 'c2'],
        maxSelections: 2, minSelections: 1,
      }));
      const spy = jasmine.createSpy();
      const sub = comp.resolvedMany.subscribe(spy);

      (nativeEl.querySelectorAll('.dm-card-btn')[0] as HTMLElement).click();
      fixture.detectChanges();
      (nativeEl.querySelector('.dm-btn-confirm') as HTMLElement).click();

      expect(spy).toHaveBeenCalledWith(['c1']);
      sub.unsubscribe();
    });

    it('shows Omitir when may is true', () => {
      setDecision(makeDecision('ERIKA_INVITATION', {
        options: ['c1'], maxSelections: 2, minSelections: 1, may: true,
      }));
      expect(nativeEl.querySelector('.dm-btn-skip')).toBeTruthy();
    });

    it('clicking Omitir emits SKIP', () => {
      setDecision(makeDecision('ERIKA_INVITATION', {
        options: ['c1'], maxSelections: 2, minSelections: 1, may: true,
      }));
      const spy = jasmine.createSpy();
      const sub = comp.resolved.subscribe(spy);

      (nativeEl.querySelector('.dm-btn-skip') as HTMLElement).click();

      expect(spy).toHaveBeenCalledWith('SKIP');
      sub.unsubscribe();
    });
  });

  // ── DOM: default single-select ─────────────────────────────

  describe('DOM — default single-select (SEARCH_POKEMON)', () => {
    it('renders one card button per option', () => {
      setDecision(makeDecision('SEARCH_POKEMON', { options: ['c1', 'c2'] }));
      expect(nativeEl.querySelectorAll('.dm-card-btn').length).toBe(2);
    });

    it('clicking a card button emits that optId via resolved', () => {
      setDecision(makeDecision('SEARCH_POKEMON', { options: ['c1', 'c2'] }));
      const spy = jasmine.createSpy();
      const sub = comp.resolved.subscribe(spy);

      (nativeEl.querySelectorAll('.dm-card-btn')[1] as HTMLElement).click();

      expect(spy).toHaveBeenCalledWith('c2');
      sub.unsubscribe();
    });

    it('shows card image when cardMap provides an imageUrl', () => {
      setDecision(
        makeDecision('SEARCH_POKEMON', { options: ['c1'] }),
        new Map([['c1', makeCard('c1', 'Bulbasaur', 'https://img/bulba.png')]]),
      );
      const img = nativeEl.querySelector('img') as HTMLImageElement;
      expect(img.src).toContain('bulba.png');
    });

    it('shows dm-card-fallback when card has no imageUrl', () => {
      setDecision(
        makeDecision('SEARCH_POKEMON', { options: ['c1'] }),
        new Map([['c1', makeCard('c1', 'Bulbasaur', '')]]),
      );
      expect(nativeEl.querySelector('.dm-card-fallback')).toBeTruthy();
      expect(nativeEl.textContent).toContain('Bulbasaur');
    });

    it('shows optId as fallback when not in cardMap', () => {
      setDecision(makeDecision('SEARCH_POKEMON', { options: ['unknown-id'] }));
      expect(nativeEl.textContent).toContain('unknown-id');
    });

    it('shows "No hay opciones disponibles" when options is empty', () => {
      setDecision(makeDecision('SEARCH_POKEMON', { options: [] }));
      expect(nativeEl.textContent).toContain('No hay opciones disponibles');
    });

    it('shows Omitir when may is true', () => {
      setDecision(makeDecision('SEARCH_POKEMON', { options: ['c1'], may: true }));
      expect(nativeEl.querySelector('.dm-btn-skip')).toBeTruthy();
    });

    it('clicking Omitir emits SKIP', () => {
      setDecision(makeDecision('SEARCH_POKEMON', { options: ['c1'], may: true }));
      const spy = jasmine.createSpy();
      const sub = comp.resolved.subscribe(spy);

      (nativeEl.querySelector('.dm-btn-skip') as HTMLElement).click();

      expect(spy).toHaveBeenCalledWith('SKIP');
      sub.unsubscribe();
    });

    it('hides Omitir when may is false', () => {
      setDecision(makeDecision('SEARCH_POKEMON', { options: ['c1'], may: false }));
      expect(nativeEl.querySelector('.dm-btn-skip')).toBeNull();
    });
  });
});
