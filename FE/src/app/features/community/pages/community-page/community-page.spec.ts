import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { CommunityPage } from './community-page';
import { DeckService } from '../../../../core/services/deck.service';
import type { Deck } from '../../../../shared/models/deck.model';

function makeDeck(id = 1): Deck {
  return {
    id,
    name: 'Test Deck',
    playerId: 5,
    cards: [{ id: 'c1' }, { id: 'c2' }, { id: 'c1' }],
    isPublic: true,
  } as unknown as Deck;
}

describe('CommunityPage', () => {
  let fixture: ComponentFixture<CommunityPage>;
  let comp: CommunityPage;
  let deckSpy: jasmine.SpyObj<DeckService>;

  function setup(result: any) {
    deckSpy = jasmine.createSpyObj('DeckService', ['getPublic']);
    deckSpy.getPublic.and.returnValue(result);

    TestBed.configureTestingModule({
      imports: [CommunityPage],
      providers: [
        provideRouter([]),
        { provide: DeckService, useValue: deckSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(CommunityPage);
    comp = fixture.componentInstance;
    fixture.detectChanges();
  }

  it('creates the component', () => {
    setup(of([]));
    expect(comp).toBeTruthy();
  });

  it('loads decks and sets loading false on success', () => {
    const decks = [makeDeck(1)];
    setup(of(decks));
    expect(comp.decks()).toEqual(decks);
    expect(comp.loading()).toBe(false);
  });

  it('sets loading false on error', () => {
    setup(throwError(() => new Error('fail')));
    expect(comp.loading()).toBe(false);
  });

  it('uniqueCards() counts unique card IDs', () => {
    setup(of([]));
    const deck = makeDeck(1);
    expect(comp.uniqueCards(deck)).toBe(2); // c1 and c2
  });
});
