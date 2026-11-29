import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HandComponent } from './hand';
import { Card } from '../../../shared/models/game.model';

describe('HandComponent', () => {
  let fixture: ComponentFixture<HandComponent>;
  let nativeEl: HTMLElement;

  function makeCards(count: number): Card[] {
    return Array.from({ length: count }, (_, i) => ({
      id: `card-${i}`,
      name: `Card ${i}`,
      supertype: 'Pokémon' as const,
      hp: 60,
      types: ['Grass'],
      evolvesFrom: '',
      subtypes: ['Basic'],
      retreatCost: [],
      weaknesses: [],
      resistances: [],
      abilities: [],
      attacks: [{ name: 'Tackle', damage: '10', cost: [], text: '' }],
      stage: 'BASIC' as const,
      ex: false,
      rarity: 'Common',
      setName: 'Base',
      setCode: 'base1',
      artist: '',
      imageUrl: `https://example.com/card${i}.png`,
    }));
  }

  function setInputs(overrides: {
    cards?: Card[] | null;
    handCount?: number;
    isOpponent?: boolean;
    selectedCardId?: string | null;
  }): void {
    fixture.componentRef.setInput('cards', overrides.cards ?? null);
    fixture.componentRef.setInput('handCount', overrides.handCount ?? 0);
    fixture.componentRef.setInput('isOpponent', overrides.isOpponent ?? false);
    fixture.componentRef.setInput('selectedCardId', overrides.selectedCardId ?? null);
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HandComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(HandComponent);
    nativeEl = fixture.nativeElement as HTMLElement;
  });

  // ── Empty/null state ──

  it('shows empty message when cards is null', () => {
    setInputs({ cards: null });
    expect(nativeEl.textContent).toContain('Sin cartas');
  });

  it('shows empty message when cards is empty array', () => {
    setInputs({ cards: [] });
    expect(nativeEl.textContent).toContain('Sin cartas');
  });

  // ── Opponent view: card backs ──

  it('shows card backs with count when isOpponent is true', () => {
    setInputs({ cards: makeCards(3), isOpponent: true });
    expect(nativeEl.textContent).toContain('3');
    // Should show "opponent hand" or count label
    expect(nativeEl.querySelector('[data-testid="card-back"]')).toBeTruthy();
  });

  it('shows correct count for opponent hand with many cards', () => {
    setInputs({ cards: makeCards(6), isOpponent: true });
    expect(nativeEl.textContent).toContain('6');
  });

  it('shows opponent card backs from handCount when cards are hidden', () => {
    setInputs({ cards: null, handCount: 4, isOpponent: true });
    expect(nativeEl.textContent).toContain('4');
    expect(nativeEl.querySelectorAll('[data-testid="card-back"]').length).toBe(4);
  });

  // ── Own view: face-up cards ──

  it('shows face-up cards for own hand', () => {
    setInputs({ cards: makeCards(3), isOpponent: false });
    const images = nativeEl.querySelectorAll('img');
    expect(images.length).toBe(3);
    expect(images[0].getAttribute('src')).toContain('card0');
  });

  it('shows card names for own hand', () => {
    setInputs({ cards: makeCards(2), isOpponent: false });
    expect(nativeEl.textContent).toContain('Card 0');
    expect(nativeEl.textContent).toContain('Card 1');
  });

  // ── Selection highlighting ──

  it('highlights selected card when selectedCardId matches', () => {
    const cards = makeCards(3);
    setInputs({ cards, selectedCardId: 'card-1' });
    const cardEls = nativeEl.querySelectorAll('[data-testid="hand-card"]');
    expect(cardEls.length).toBe(3);
    expect(cardEls[1].getAttribute('class')).toContain('is-selected');
  });

  it('does NOT highlight non-selected cards', () => {
    const cards = makeCards(3);
    setInputs({ cards, selectedCardId: 'card-1' });
    const cardEls = nativeEl.querySelectorAll('[data-testid="hand-card"]');
    expect(cardEls[0].getAttribute('class')).not.toContain('ring-holo-from');
    expect(cardEls[2].getAttribute('class')).not.toContain('ring-holo-from');
  });

  // ── Click event ──

  it('emits selectCard with card id on card click', () => {
    const selectSpy = jasmine.createSpy();
    const cards = makeCards(2);
    setInputs({ cards, isOpponent: false });

    const sub = fixture.componentRef.instance.selectCard.subscribe(selectSpy);
    const cardEls = nativeEl.querySelectorAll('[data-testid="hand-card"]');
    (cardEls[0] as HTMLElement).click();
    fixture.detectChanges();
    expect(selectSpy).toHaveBeenCalledWith('card-0');
    sub.unsubscribe();
  });

  // ── Drag (HTML5 dragstart) ──

  it('sets drag data on dragstart for own cards', () => {
    const cards = makeCards(1);
    setInputs({ cards, isOpponent: false });

    const cardEl = nativeEl.querySelector('[data-testid="hand-card"]')!;
    const dragEvent = new DragEvent('dragstart', { dataTransfer: new DataTransfer() });
    cardEl.dispatchEvent(dragEvent);
    expect(dragEvent.dataTransfer?.getData('text/plain')).toBe('card-0');
  });
});
