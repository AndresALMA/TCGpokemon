import { ComponentFixture, TestBed } from '@angular/core/testing';
import { PlayerFieldComponent } from './player-field';
import { PlayerView, PokemonCard, PokemonInPlayView, Card } from '../../../shared/models/game.model';

describe('PlayerFieldComponent', () => {
  let fixture: ComponentFixture<PlayerFieldComponent>;
  let nativeEl: HTMLElement;

  function makePokemonCard(overrides: Partial<PokemonCard> = {}): PokemonCard {
    return {
      id: 'p1', name: 'Pikachu', supertype: 'Pokémon',
      hp: 60, types: ['Electric'], evolvesFrom: '', subtypes: ['Basic'],
      retreatCost: [], weaknesses: [], resistances: [],
      abilities: [], attacks: [{ name: 'Thunder', damage: '40', cost: [], text: '' }],
      stage: 'BASIC' as const, ex: false,
      rarity: 'Common', setName: 'Base', setCode: 'base1', artist: '', imageUrl: '',
      ...overrides,
    };
  }

  function makePokemonInPlay(overrides: Partial<PokemonInPlayView> = {}): PokemonInPlayView {
    return {
      card: makePokemonCard(),
      hp: 60, damageCounters: 10,
      attachedEnergies: [], attachedTool: null,
      statusConditions: { burned: false, poisoned: false, exclusiveCondition: null, exclusiveConditionAppliedTurn: null },
      turnsInPlay: 1,
      ...overrides,
    };
  }

  function makePlayerView(overrides: Partial<PlayerView> = {}): PlayerView {
    return {
      playerId: 'player-1',
      playerName: 'Ash',
      firstPlayer: true,
      handCount: 3,
      hand: [
        { id: 'h1', name: 'Potion', supertype: 'Trainer' as const, subtypes: ['Item'], rules: ['Heal 30'], trainerType: 'ITEM' as const, rarity: 'Common', setName: 'Base', setCode: 'base1', artist: '', imageUrl: '' },
        { id: 'h2', name: 'Energy', supertype: 'Energy' as const, subtypes: ['Basic'], rules: [], energyType: 'BASIC' as const, rarity: 'Common', setName: 'Base', setCode: 'base1', artist: '', imageUrl: '' },
        { id: 'h3', name: 'Bulbasaur', supertype: 'Pokémon' as const, hp: 60, types: ['Grass'], evolvesFrom: '', subtypes: ['Basic'], retreatCost: [], weaknesses: [], resistances: [], abilities: [], attacks: [], stage: 'BASIC' as const, ex: false, rarity: 'Common', setName: 'Base', setCode: 'base1', artist: '', imageUrl: '' },
      ],
      deckCount: 20,
      prizeCount: 6,
      discardPile: [],
      active: makePokemonInPlay(),
      bench: [],
      turnFlags: { usedSupporterThisTurn: false, attachedEnergyThisTurn: false, retreatUsedThisTurn: false, hasPlayedFirstTurn: true },
      ...overrides,
    };
  }

  function setInputs(overrides: {
    player?: PlayerView;
    isOpponent?: boolean;
    viewerId?: string;
    selectedCardId?: string | null;
  } = {}): void {
    fixture.componentRef.setInput('player', overrides.player ?? makePlayerView());
    fixture.componentRef.setInput('isOpponent', overrides.isOpponent ?? false);
    fixture.componentRef.setInput('viewerId', overrides.viewerId ?? 'player-1');
    fixture.componentRef.setInput('selectedCardId', overrides.selectedCardId ?? null);
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PlayerFieldComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(PlayerFieldComponent);
    nativeEl = fixture.nativeElement as HTMLElement;
  });

  it('shows player name', () => {
    setInputs({ player: makePlayerView({ playerName: 'Misty' }) });
    expect(nativeEl.textContent).toContain('Misty');
  });

  it('shows active Pokemon slot', () => {
    setInputs();
    const slot = nativeEl.querySelector('[data-testid="pokemon-slot"]');
    expect(slot).toBeTruthy();
    expect(nativeEl.textContent).toContain('Pikachu');
  });

  it('shows empty active slot when no active Pokemon', () => {
    setInputs({ player: makePlayerView({ active: null }) });
    expect(nativeEl.textContent).toContain('+');
  });

  it('shows bench slots (5)', () => {
    setInputs({ player: makePlayerView({
      bench: [
        makePokemonInPlay({ card: makePokemonCard({ id: 'b1', name: 'Bulbasaur' }) }),
        makePokemonInPlay({ card: makePokemonCard({ id: 'b2', name: 'Charmander' }) }),
      ],
    }) });
    // Should see bench pokemon names
    expect(nativeEl.textContent).toContain('Bulbasaur');
    expect(nativeEl.textContent).toContain('Charmander');
  });

  it('shows bench count including empty slots', () => {
    setInputs({ player: makePlayerView({ bench: [makePokemonInPlay()] }) });
    const slots = nativeEl.querySelectorAll('[data-testid="pokemon-slot"]');
    // Active + bench = 6 total slots (1 active + 5 bench)
    expect(slots.length).toBe(6);
  });

  it('shows hand via HandComponent', () => {
    setInputs();
    expect(nativeEl.textContent).toContain('Potion');
  });

  it('shows discard pile via DiscardPileComponent', () => {
    setInputs();
    expect(nativeEl.textContent).toContain('0');
  });

  it('shows prize cards via PrizeCardsComponent', () => {
    setInputs();
    expect(nativeEl.textContent).toContain('Premios');
    expect(nativeEl.textContent).toContain('6');
  });

  it('shows deck count', () => {
    setInputs();
    expect(nativeEl.textContent).toContain('20');
  });

  it('shows handCount for opponent', () => {
    setInputs({ isOpponent: true, viewerId: 'player-1' });
    expect(nativeEl.textContent).toContain('3');
  });

  it('shows opponent hand as card backs, never face-up', () => {
    setInputs({ isOpponent: true, player: makePlayerView({ hand: null, handCount: 4 }) });
    expect(nativeEl.querySelectorAll('[data-testid="card-back"]').length).toBe(4);
    expect(nativeEl.querySelector('[data-testid="hand-card"]')).toBeNull();
  });

  it('shows correct label for own field', () => {
    setInputs({ player: makePlayerView({ playerName: 'Ash' }), isOpponent: false });
    expect(nativeEl.textContent).toContain('Ash');
  });

  it('emits selectCard when own hand card is clicked', () => {
    const selectSpy = jasmine.createSpy();
    setInputs({ isOpponent: false });
    const sub = fixture.componentRef.instance.selectCard.subscribe(selectSpy);

    (nativeEl.querySelector('[data-testid="hand-card"]') as HTMLElement).click();

    expect(selectSpy).toHaveBeenCalledWith('h1');
    sub.unsubscribe();
  });

  it('emits selectActive when own active slot is clicked', () => {
    const selectSpy = jasmine.createSpy();
    setInputs({ isOpponent: false });
    const sub = fixture.componentRef.instance.selectActive.subscribe(selectSpy);

    (nativeEl.querySelector('[data-testid="pokemon-slot"]') as HTMLElement).click();

    expect(selectSpy).toHaveBeenCalled();
    sub.unsubscribe();
  });

  it('does not emit own field events for opponent field', () => {
    const selectCardSpy = jasmine.createSpy();
    const selectActiveSpy = jasmine.createSpy();
    setInputs({ isOpponent: true });
    const cardSub = fixture.componentRef.instance.selectCard.subscribe(selectCardSpy);
    const activeSub = fixture.componentRef.instance.selectActive.subscribe(selectActiveSpy);

    (nativeEl.querySelector('[data-testid="pokemon-slot"]') as HTMLElement).click();

    expect(selectCardSpy).not.toHaveBeenCalled();
    expect(selectActiveSpy).not.toHaveBeenCalled();
    cardSub.unsubscribe();
    activeSub.unsubscribe();
  });

  it('emits dropActive when a card is dropped on own active slot', () => {
    const dropSpy = jasmine.createSpy();
    setInputs({ isOpponent: false });
    const sub = fixture.componentRef.instance.dropActive.subscribe(dropSpy);
    const slot = nativeEl.querySelector('[data-testid="pokemon-slot"]')!;
    const event = new DragEvent('drop', { dataTransfer: new DataTransfer() });
    event.dataTransfer?.setData('text/plain', 'h2');

    slot.dispatchEvent(event);

    expect(dropSpy).toHaveBeenCalledWith('h2');
    sub.unsubscribe();
  });

  it('expands and collapses discard pile on stack click', () => {
    const discardCard: Card = {
      id: 'd1', name: 'Oran Berry', supertype: 'Trainer' as const, subtypes: ['Item'],
      rules: [], trainerType: 'ITEM' as const,
      rarity: 'Common', setName: 'Base', setCode: 'base1', artist: '', imageUrl: '',
    };
    setInputs({ player: makePlayerView({ discardPile: [discardCard] }) });

    expect(nativeEl.querySelector('[data-testid="discard-overlay"]')).toBeNull();

    (nativeEl.querySelector('[data-testid="discard-stack"]') as HTMLElement).click();
    fixture.detectChanges();
    expect(nativeEl.querySelector('[data-testid="discard-overlay"]')).toBeTruthy();
    expect(nativeEl.textContent).toContain('Oran Berry');

    (nativeEl.querySelector('[data-testid="discard-close"]') as HTMLElement).click();
    fixture.detectChanges();
    expect(nativeEl.querySelector('[data-testid="discard-overlay"]')).toBeNull();
  });

  it('emits dropBench with card id and bench index', () => {
    const dropSpy = jasmine.createSpy();
    setInputs({ isOpponent: false });
    const sub = fixture.componentRef.instance.dropBench.subscribe(dropSpy);
    const slots = nativeEl.querySelectorAll('[data-testid="pokemon-slot"]');
    const event = new DragEvent('drop', { dataTransfer: new DataTransfer() });
    event.dataTransfer?.setData('text/plain', 'h3');

    (slots[1] as HTMLElement).dispatchEvent(event);

    expect(dropSpy).toHaveBeenCalledWith({ cardId: 'h3', index: 0 });
    sub.unsubscribe();
  });
});
