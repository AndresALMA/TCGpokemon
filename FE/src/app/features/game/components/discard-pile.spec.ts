import { ComponentFixture, TestBed } from '@angular/core/testing';
import { DiscardPileComponent } from './discard-pile';
import { Card } from '../../../shared/models/game.model';

describe('DiscardPileComponent', () => {
  let fixture: ComponentFixture<DiscardPileComponent>;
  let nativeEl: HTMLElement;

  function makeDiscardCards(): Card[] {
    return [
      {
        id: 'poke1', name: 'Pikachu', supertype: 'Pokémon' as const,
        hp: 60, types: ['Electric'], evolvesFrom: '', subtypes: ['Basic'],
        retreatCost: [], weaknesses: [], resistances: [],
        abilities: [], attacks: [{ name: 'Thunder', damage: '40', cost: [], text: '' }],
        stage: 'BASIC' as const, ex: false,
        rarity: 'Common', setName: 'Base', setCode: 'base1', artist: '', imageUrl: '',
      },
      {
        id: 'en1', name: 'Electric Energy', supertype: 'Energy' as const,
        subtypes: ['Basic'], rules: [], energyType: 'BASIC' as const,
        rarity: 'Common', setName: 'Base', setCode: 'base1', artist: '', imageUrl: '',
      },
    ];
  }

  function setInputs(overrides: { discardPile?: Card[] }): void {
    fixture.componentRef.setInput('discardPile', overrides.discardPile ?? []);
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DiscardPileComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(DiscardPileComponent);
    nativeEl = fixture.nativeElement as HTMLElement;
  });

  it('shows empty discard pile message when empty', () => {
    setInputs({ discardPile: [] });
    expect(nativeEl.textContent).toContain('vacio');
    expect(nativeEl.textContent).toContain('0');
  });

  it('shows count badge with number of cards', () => {
    setInputs({ discardPile: makeDiscardCards() });
    expect(nativeEl.textContent).toContain('2');
  });

  it('shows count badge with large number', () => {
    setInputs({ discardPile: Array.from({ length: 15 }, (_, i) => ({
      id: `c${i}`, name: `Card ${i}`, supertype: 'Pokémon' as const,
      hp: 60, types: ['Grass'], evolvesFrom: '', subtypes: ['Basic'],
      retreatCost: [], weaknesses: [], resistances: [], abilities: [],
      attacks: [{ name: 'Tackle', damage: '10', cost: [], text: '' }],
      stage: 'BASIC' as const, ex: false,
      rarity: 'Common', setName: 'Base', setCode: 'base1', artist: '', imageUrl: '',
    })) });
    expect(nativeEl.textContent).toContain('15');
  });

  it('shows top card preview', () => {
    setInputs({ discardPile: makeDiscardCards() });
    // Top card name is truncated to 6 chars in the preview
    expect(nativeEl.textContent).toContain('Electr');
  });

  it('emits toggleExpand on click', () => {
    const toggleSpy = jasmine.createSpy();
    setInputs({ discardPile: makeDiscardCards() });

    const sub = fixture.componentRef.instance.toggleExpand.subscribe(toggleSpy);
    (nativeEl.querySelector('[data-testid="discard-stack"]') as HTMLElement).click();
    fixture.detectChanges();
    expect(toggleSpy).toHaveBeenCalled();
    sub.unsubscribe();
  });

  it('shows expanded overlay when isExpanded is true', () => {
    fixture.componentRef.setInput('discardPile', makeDiscardCards());
    fixture.componentRef.setInput('isExpanded', true);
    fixture.detectChanges();

    const overlay = nativeEl.querySelector('[data-testid="discard-overlay"]');
    expect(overlay).toBeTruthy();
    expect(overlay?.textContent).toContain('Pikachu');
    expect(overlay?.textContent).toContain('Electric Energy');
  });

  it('does NOT show overlay when isExpanded is false', () => {
    setInputs({ discardPile: makeDiscardCards() });
    expect(nativeEl.querySelector('[data-testid="discard-overlay"]')).toBeFalsy();
  });

  it('emits toggleExpand when close button in overlay is clicked', () => {
    const toggleSpy = jasmine.createSpy();
    fixture.componentRef.setInput('discardPile', makeDiscardCards());
    fixture.componentRef.setInput('isExpanded', true);
    fixture.detectChanges();

    const sub = fixture.componentRef.instance.toggleExpand.subscribe(toggleSpy);
    (nativeEl.querySelector('[data-testid="discard-close"]') as HTMLElement).click();
    fixture.detectChanges();
    expect(toggleSpy).toHaveBeenCalled();
    sub.unsubscribe();
  });
});
