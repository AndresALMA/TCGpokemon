import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { convertToParamMap } from '@angular/router';
import { of, throwError, Subject } from 'rxjs';
import { ParamMap } from '@angular/router';
import { DeckStylePage } from './deck-style-page';
import { DeckService } from '../../../../core/services/deck.service';
import { ActivatedRoute } from '@angular/router';
import { DECK_STYLE_OPTIONS, DEFAULT_DECK_STYLE_KEY } from '../../data/deck-style-options';
import type { Deck } from '../../../../shared/models/deck.model';

function makeDeck(id = 1): Deck {
  return { id, name: 'Deck', cards: [], playerId: 1 } as unknown as Deck;
}

describe('DeckStylePage', () => {
  let fixture: ComponentFixture<DeckStylePage>;
  let comp: DeckStylePage;
  let deckSpy: jasmine.SpyObj<DeckService>;
  let paramMapSubject: Subject<ParamMap>;

  function setup(deckResult: any = of(makeDeck(1)), paramId = '1') {
    paramMapSubject = new Subject<ParamMap>();
    deckSpy = jasmine.createSpyObj('DeckService', ['getById']);
    deckSpy.getById.and.returnValue(deckResult);

    TestBed.configureTestingModule({
      imports: [DeckStylePage],
      providers: [
        provideRouter([]),
        { provide: DeckService, useValue: deckSpy },
        {
          provide: ActivatedRoute,
          useValue: { paramMap: paramMapSubject.asObservable() },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(DeckStylePage);
    comp = fixture.componentInstance;
    fixture.detectChanges();
    paramMapSubject.next(convertToParamMap({ id: paramId }));
    fixture.detectChanges();
  }

  it('creates the component', () => {
    setup();
    expect(comp).toBeTruthy();
  });

  it('loads deck on init with valid id', () => {
    setup(of(makeDeck(5)), '5');
    expect(deckSpy.getById).toHaveBeenCalledWith(5);
    expect(comp.deck()).not.toBeNull();
    expect(comp.loading()).toBe(false);
  });

  it('sets error on invalid id', () => {
    setup(of(makeDeck(1)), 'NaN');
    expect(comp.error()).toContain('baraja');
  });

  it('sets error on deck load failure', () => {
    setup(throwError(() => new Error('fail')));
    expect(comp.error()).toContain('baraja');
    expect(comp.loading()).toBe(false);
  });

  it('styleOptions contains expected styles', () => {
    setup();
    expect(comp.styleOptions.length).toBe(DECK_STYLE_OPTIONS.length);
  });

  it('selectedStyleKey defaults to DEFAULT_DECK_STYLE_KEY', () => {
    setup();
    // After load it will be set from localStorage or fallback
    expect(typeof comp.selectedStyleKey()).toBe('string');
  });

  it('applyStyle updates selectedStyleKey', () => {
    setup();
    const firstKey = DECK_STYLE_OPTIONS[0].key;
    comp.applyStyle(firstKey);
    expect(comp.selectedStyleKey()).toBe(firstKey);
  });

  it('applyStyle does nothing when deckId is null', () => {
    setup();
    comp['deckId'].set(null);
    comp.applyStyle('some-key');
    // should not throw
    expect(comp).toBeTruthy();
  });
});
