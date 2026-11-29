import { ComponentFixture, TestBed } from '@angular/core/testing';
import { PtcglBoardComponent } from './ptcgl-board';
import {
  Card,
  GameStateView,
  PokemonCard,
  PokemonInPlayView,
  PlayerView,
} from '../../../../shared/models/game.model';

describe('PtcglBoardComponent', () => {
  let fixture: ComponentFixture<PtcglBoardComponent>;
  let nativeEl: HTMLElement;

  function makePokemonCard(overrides: Partial<PokemonCard> = {}): PokemonCard {
    return {
      id: 'p1',
      name: 'Charmander',
      supertype: 'Pokémon',
      hp: 60,
      types: ['Fire'],
      evolvesFrom: '',
      subtypes: ['Basic'],
      retreatCost: [],
      weaknesses: [],
      resistances: [],
      abilities: [],
      attacks: [{ name: 'Ember', damage: '30', cost: [], text: '' }],
      stage: 'BASIC' as const,
      ex: false,
      rarity: 'Common',
      setName: 'Base',
      setCode: 'base1',
      artist: '',
      imageUrl: 'https://example.com/p1.png',
      ...overrides,
    };
  }

  function makePokemonInPlay(overrides: Partial<PokemonInPlayView> = {}): PokemonInPlayView {
    return {
      card: makePokemonCard(),
      hp: 60,
      damageCounters: 0,
      attachedEnergies: [],
      attachedTool: null,
      statusConditions: {
        burned: false,
        poisoned: false,
        exclusiveCondition: null,
        exclusiveConditionAppliedTurn: null,
      },
      turnsInPlay: 1,
      ...overrides,
    };
  }

  function makeHandCard(overrides: Partial<Card> = {}): Card {
    return {
      id: 'h1',
      name: 'Squirtle',
      supertype: 'Pokémon',
      hp: 50,
      types: ['Water'],
      evolvesFrom: '',
      subtypes: ['Basic'],
      retreatCost: [],
      weaknesses: [],
      resistances: [],
      abilities: [],
      attacks: [],
      stage: 'BASIC',
      ex: false,
      rarity: 'Common',
      setName: 'Base',
      setCode: 'base1',
      artist: '',
      imageUrl: '',
      ...overrides,
    } as Card;
  }

  function makePlayerView(
    id: string,
    name: string,
    overrides: Partial<PlayerView> = {},
  ): PlayerView {
    return {
      playerId: id,
      playerName: name,
      firstPlayer: id === 'p1',
      handCount: 3,
      hand: [makeHandCard()],
      deckCount: 20,
      prizeCount: 6,
      discardPile: [],
      active: makePokemonInPlay(),
      bench: [],
      turnFlags: {
        usedSupporterThisTurn: false,
        attachedEnergyThisTurn: false,
        retreatUsedThisTurn: false,
        hasPlayedFirstTurn: true,
      },
      ...overrides,
    };
  }

  function makeGameState(overrides: Partial<GameStateView> = {}): GameStateView {
    return {
      gameId: 'game-1',
      status: 'ACTIVE' as const,
      turnPhase: 'MAIN' as const,
      turn: 3,
      currentPlayerId: 'p1',
      gameOver: false,
      winnerId: null,
      viewerId: 'p1',
      stadium: null,
      player1: makePlayerView('p1', 'Ash'),
      player2: makePlayerView('p2', 'Misty'),
      pendingDecision: null,
      ...overrides,
    };
  }

  function setInputs(
    overrides: {
      state?: GameStateView;
      myView?: PlayerView | null;
      opponentView?: PlayerView | null;
      isMyTurn?: boolean;
    } = {},
  ): void {
    const state = overrides.state ?? makeGameState();
    fixture.componentRef.setInput('state', state);
    fixture.componentRef.setInput('myView', overrides.myView ?? state.player1);
    fixture.componentRef.setInput('opponentView', overrides.opponentView ?? state.player2);
    fixture.componentRef.setInput('isMyTurn', overrides.isMyTurn ?? true);
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PtcglBoardComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(PtcglBoardComponent);
    nativeEl = fixture.nativeElement as HTMLElement;
  });

  it('creates the component', () => {
    setInputs();
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('renders the board stage with both players data', () => {
    setInputs();
    const board = nativeEl.querySelector('[data-testid="ptcgl-board"]');
    expect(board).toBeTruthy();
    expect(nativeEl.textContent).toContain('Misty');
  });

  it('applies the fire theme when own active is a Fire type', () => {
    setInputs();
    const board = nativeEl.querySelector('[data-testid="ptcgl-board"]');
    expect(board?.getAttribute('data-board-theme')).toBe('fire');
  });

  it('renders 5 bench slots including empties', () => {
    setInputs();
    const benchCards = nativeEl.querySelectorAll('.pb-bench-cards--player .pb-bench-card');
    expect(benchCards.length).toBe(5);
  });

  it('shows the end-turn button enabled when it is my turn', () => {
    setInputs({ isMyTurn: true });
    const btn = nativeEl.querySelector('.pb-endturn') as HTMLButtonElement;
    expect(btn.disabled).toBe(false);
  });

  it('disables the end-turn button when it is not my turn', () => {
    setInputs({ isMyTurn: false });
    const btn = nativeEl.querySelector('.pb-endturn') as HTMLButtonElement;
    expect(btn.disabled).toBe(true);
  });

  it('emits endTurn when the button is clicked', () => {
    setInputs({ isMyTurn: true });
    const spy = jasmine.createSpy();
    const sub = fixture.componentInstance.endTurn.subscribe(spy);

    (nativeEl.querySelector('.pb-endturn') as HTMLElement).click();

    expect(spy).toHaveBeenCalled();
    sub.unsubscribe();
  });

  it('emits selectCard when a hand card is clicked', () => {
    setInputs();
    const spy = jasmine.createSpy();
    const sub = fixture.componentInstance.selectCard.subscribe(spy);

    (nativeEl.querySelector('.pb-hand-card') as HTMLElement).click();

    expect(spy).toHaveBeenCalledWith('h1');
    sub.unsubscribe();
  });

  it('opens the in-card attack overlay when own active is clicked on my turn', () => {
    setInputs({ isMyTurn: true });
    const spy = jasmine.createSpy();
    const sub = fixture.componentInstance.selectActive.subscribe(spy);

    (nativeEl.querySelector('.pb-active--player') as HTMLElement).click();
    fixture.detectChanges();

    // No selectActive emit (that path is for pending hand actions); overlay opens instead.
    expect(spy).not.toHaveBeenCalled();
    expect(fixture.componentInstance.activeExpanded()).toBe(true);
    expect(nativeEl.querySelector('.pb-cardview')).toBeTruthy();
    sub.unsubscribe();
  });

  it('emits selectActive when own active is clicked with a hand card selected', () => {
    setInputs({ isMyTurn: true });
    fixture.componentRef.setInput('selectedCardId', 'h1');
    fixture.detectChanges();
    const spy = jasmine.createSpy();
    const sub = fixture.componentInstance.selectActive.subscribe(spy);

    (nativeEl.querySelector('.pb-active--player') as HTMLElement).click();

    expect(spy).toHaveBeenCalled();
    expect(fixture.componentInstance.activeExpanded()).toBe(false);
    sub.unsubscribe();
  });

  it('shows the WAITING overlay when game status is WAITING', () => {
    setInputs({ state: makeGameState({ status: 'WAITING' }) });
    expect(nativeEl.textContent).toContain('Esperando oponente');
  });

  it('shows the game over overlay with result', () => {
    setInputs({ state: makeGameState({ gameOver: true, winnerId: 'p1' }) });
    expect(nativeEl.textContent).toContain('GANASTE');
  });

  // ── Plan §7: rotación por condición (90° dormido/paralizado, 180° confundido) ──

  describe('statusRotationClass (plan §7 — rotación visual por condición)', () => {
    it('returns rotated-90 for ASLEEP', () => {
      const p = makePokemonInPlay({ statusConditions: { burned: false, poisoned: false, exclusiveCondition: 'ASLEEP', exclusiveConditionAppliedTurn: 1 } });
      expect(fixture.componentInstance.statusRotationClass(p)).toBe('pb-pokemon--rotated-90');
    });

    it('returns rotated-90 for PARALYZED', () => {
      const p = makePokemonInPlay({ statusConditions: { burned: false, poisoned: false, exclusiveCondition: 'PARALYZED', exclusiveConditionAppliedTurn: 1 } });
      expect(fixture.componentInstance.statusRotationClass(p)).toBe('pb-pokemon--rotated-90');
    });

    it('returns rotated-180 for CONFUSED', () => {
      const p = makePokemonInPlay({ statusConditions: { burned: false, poisoned: false, exclusiveCondition: 'CONFUSED', exclusiveConditionAppliedTurn: 1 } });
      expect(fixture.componentInstance.statusRotationClass(p)).toBe('pb-pokemon--rotated-180');
    });

    it('returns empty string when no exclusive condition', () => {
      const p = makePokemonInPlay({ statusConditions: { burned: true, poisoned: false, exclusiveCondition: null, exclusiveConditionAppliedTurn: null } });
      expect(fixture.componentInstance.statusRotationClass(p)).toBe('');
    });

    it('returns empty string for null pokemon', () => {
      expect(fixture.componentInstance.statusRotationClass(null)).toBe('');
    });
  });

  // ── Plan §7: HP / contadores de daño ──────────────────────────

  describe('remainingHp and hpPercent (plan §7 — HP visible en tiempo real)', () => {
    // damageCounters is the number of physical 10-HP counters (matches the
    // real card game), so remaining HP = hp - damageCounters * 10.
    it('calculates remaining HP correctly', () => {
      const p = makePokemonInPlay({ hp: 100, damageCounters: 3 });
      expect(fixture.componentInstance.remainingHp(p)).toBe(70);
    });

    it('clamps remaining HP to 0 when damage exceeds hp', () => {
      const p = makePokemonInPlay({ hp: 60, damageCounters: 8 });
      expect(fixture.componentInstance.remainingHp(p)).toBe(0);
    });

    it('returns 0 for null pokemon', () => {
      expect(fixture.componentInstance.remainingHp(null)).toBe(0);
    });

    it('calculates HP percent correctly', () => {
      const p = makePokemonInPlay({ hp: 100, damageCounters: 3 });
      expect(fixture.componentInstance.hpPercent(p)).toBe(70);
    });

    it('returns 0 percent when hp is 0', () => {
      const p = makePokemonInPlay({ hp: 0, damageCounters: 0 });
      expect(fixture.componentInstance.hpPercent(p)).toBe(0);
    });

    it('clamps hp percent to 0 when fully damaged', () => {
      const p = makePokemonInPlay({ hp: 60, damageCounters: 6 });
      expect(fixture.componentInstance.hpPercent(p)).toBe(0);
    });
  });

  // ── Plan §7: condiciones especiales — marcadores Burned/Poisoned ──

  describe('hasStatus and statusLabel (plan §7 — marcadores de condición)', () => {
    it('hasStatus returns true when burned', () => {
      const p = makePokemonInPlay({ statusConditions: { burned: true, poisoned: false, exclusiveCondition: null, exclusiveConditionAppliedTurn: null } });
      expect(fixture.componentInstance.hasStatus(p)).toBeTrue();
    });

    it('hasStatus returns true when poisoned', () => {
      const p = makePokemonInPlay({ statusConditions: { burned: false, poisoned: true, exclusiveCondition: null, exclusiveConditionAppliedTurn: null } });
      expect(fixture.componentInstance.hasStatus(p)).toBeTrue();
    });

    it('hasStatus returns true when ASLEEP', () => {
      const p = makePokemonInPlay({ statusConditions: { burned: false, poisoned: false, exclusiveCondition: 'ASLEEP', exclusiveConditionAppliedTurn: 1 } });
      expect(fixture.componentInstance.hasStatus(p)).toBeTrue();
    });

    it('hasStatus returns false when no condition', () => {
      const p = makePokemonInPlay({ statusConditions: { burned: false, poisoned: false, exclusiveCondition: null, exclusiveConditionAppliedTurn: null } });
      expect(fixture.componentInstance.hasStatus(p)).toBeFalse();
    });

    it('statusLabel shows QUEMADO and DORMIDO simultaneously (burned coexists with exclusive)', () => {
      const p = makePokemonInPlay({ statusConditions: { burned: true, poisoned: false, exclusiveCondition: 'ASLEEP', exclusiveConditionAppliedTurn: 1 } });
      expect(fixture.componentInstance.statusLabel(p)).toContain('QUEMADO');
      expect(fixture.componentInstance.statusLabel(p)).toContain('DORMIDO');
    });

    it('statusLabel shows CONFUNDIDO', () => {
      const p = makePokemonInPlay({ statusConditions: { burned: false, poisoned: false, exclusiveCondition: 'CONFUSED', exclusiveConditionAppliedTurn: 1 } });
      expect(fixture.componentInstance.statusLabel(p)).toBe('CONFUNDIDO');
    });

    it('statusLabel shows PARALIZADO', () => {
      const p = makePokemonInPlay({ statusConditions: { burned: false, poisoned: false, exclusiveCondition: 'PARALYZED', exclusiveConditionAppliedTurn: 1 } });
      expect(fixture.componentInstance.statusLabel(p)).toBe('PARALIZADO');
    });

    it('statusLabel shows ENVENENADO', () => {
      const p = makePokemonInPlay({ statusConditions: { burned: false, poisoned: true, exclusiveCondition: null, exclusiveConditionAppliedTurn: null } });
      expect(fixture.componentInstance.statusLabel(p)).toBe('ENVENENADO');
    });
  });

  // ── Plan §7: debilidades y resistencias ───────────────────────

  describe('weaknessLabel and resistanceLabel (plan §7 — debilidad/resistencia visible)', () => {
    it('formats weakness label correctly', () => {
      const p = makePokemonInPlay({ card: makePokemonCard({ weaknesses: [{ type: 'Water', value: '2' }] }) });
      expect(fixture.componentInstance.weaknessLabel(p)).toBe('Water ×2');
    });

    it('returns empty string when no weakness', () => {
      const p = makePokemonInPlay({ card: makePokemonCard({ weaknesses: [] }) });
      expect(fixture.componentInstance.weaknessLabel(p)).toBe('');
    });

    it('formats resistance label correctly', () => {
      const p = makePokemonInPlay({ card: makePokemonCard({ resistances: [{ type: 'Psychic', value: '-20' }] }) });
      expect(fixture.componentInstance.resistanceLabel(p)).toBe('Psychic -20');
    });

    it('returns empty string when no resistance', () => {
      const p = makePokemonInPlay({ card: makePokemonCard({ resistances: [] }) });
      expect(fixture.componentInstance.resistanceLabel(p)).toBe('');
    });
  });

  // ── Plan §7: energías adjuntas — orbes visuales ───────────────

  describe('attachedEnergyTypes (plan §7 — energías adjuntas visibles)', () => {
    it('expands Double Colorless Energy into two Colorless units', () => {
      const energy = { id: 'e1', name: 'Double Colorless Energy', supertype: 'Energy' } as Card;
      const p = makePokemonInPlay({ attachedEnergies: [energy] });
      expect(fixture.componentInstance.attachedEnergyTypes(p)).toEqual(['Colorless', 'Colorless']);
    });

    it('maps Rainbow Energy to Rainbow wildcard', () => {
      const energy = { id: 'e2', name: 'Rainbow Energy', supertype: 'Energy' } as Card;
      const p = makePokemonInPlay({ attachedEnergies: [energy] });
      expect(fixture.componentInstance.attachedEnergyTypes(p)).toEqual(['Rainbow']);
    });

    it('extracts type from "Fire Energy"', () => {
      const energy = { id: 'e3', name: 'Fire Energy', supertype: 'Energy' } as Card;
      const p = makePokemonInPlay({ attachedEnergies: [energy] });
      expect(fixture.componentInstance.attachedEnergyTypes(p)).toEqual(['Fire']);
    });

    it('returns empty array when no energies attached', () => {
      const p = makePokemonInPlay({ attachedEnergies: [] });
      expect(fixture.componentInstance.attachedEnergyTypes(p)).toEqual([]);
    });
  });

  // ── Plan §7: dimming de cartas según turno y flags ────────────

  describe('handCardDimReason (plan §7 — panel con botones habilitados/deshabilitados)', () => {
    it('dims Supporter on first player first turn', () => {
      setInputs({
        myView: makePlayerView('p1', 'Ash', {
          firstPlayer: true,
          turnFlags: { usedSupporterThisTurn: false, attachedEnergyThisTurn: false, retreatUsedThisTurn: false, hasPlayedFirstTurn: false },
        }),
      });
      const supporter = { id: 's1', name: 'Professor\'s Research', supertype: 'Trainer', subtypes: ['Supporter'] } as Card;
      expect(fixture.componentInstance.handCardDimReason(supporter)).not.toBeNull();
    });

    it('dims Supporter when one already played this turn', () => {
      setInputs({
        myView: makePlayerView('p1', 'Ash', {
          turnFlags: { usedSupporterThisTurn: true, attachedEnergyThisTurn: false, retreatUsedThisTurn: false, hasPlayedFirstTurn: true },
        }),
      });
      const supporter = { id: 's1', name: 'Professor\'s Research', supertype: 'Trainer', subtypes: ['Supporter'] } as Card;
      expect(fixture.componentInstance.handCardDimReason(supporter)).not.toBeNull();
    });

    it('dims Energy when one already attached this turn', () => {
      setInputs({
        myView: makePlayerView('p1', 'Ash', {
          turnFlags: { usedSupporterThisTurn: false, attachedEnergyThisTurn: true, retreatUsedThisTurn: false, hasPlayedFirstTurn: true },
        }),
      });
      const energy = { id: 'e1', name: 'Fire Energy', supertype: 'Energy' } as Card;
      expect(fixture.componentInstance.handCardDimReason(energy)).not.toBeNull();
    });

    it('does not dim Item trainer cards', () => {
      setInputs({
        myView: makePlayerView('p1', 'Ash', {
          turnFlags: { usedSupporterThisTurn: false, attachedEnergyThisTurn: false, retreatUsedThisTurn: false, hasPlayedFirstTurn: true },
        }),
      });
      const item = { id: 'i1', name: 'Potion', supertype: 'Trainer', subtypes: ['Item'] } as Card;
      expect(fixture.componentInstance.handCardDimReason(item)).toBeNull();
    });
  });

  // ── missingCostUnits — orbes de costo faltante ────────────────

  describe('missingCostUnits', () => {
    it('returns the unmet cost types when active lacks sufficient energy', () => {
      const fireEnergy = { id: 'e1', name: 'Fire Energy', supertype: 'Energy' } as Card;
      setInputs({
        myView: makePlayerView('p1', 'Ash', {
          active: makePokemonInPlay({ attachedEnergies: [fireEnergy] }),
        }),
      });
      const atk = { name: 'Flamethrower', damage: '90', cost: ['Fire', 'Fire', 'Colorless'], text: '' };
      const missing = fixture.componentInstance.missingCostUnits(atk);
      expect(missing).toContain('Fire');
      expect(missing).toContain('Colorless');
    });

    it('returns empty array when active can fully afford the attack cost', () => {
      const fire1 = { id: 'e1', name: 'Fire Energy', supertype: 'Energy' } as Card;
      const fire2 = { id: 'e2', name: 'Fire Energy', supertype: 'Energy' } as Card;
      setInputs({
        myView: makePlayerView('p1', 'Ash', {
          active: makePokemonInPlay({ attachedEnergies: [fire1, fire2] }),
        }),
      });
      const atk = { name: 'Ember', damage: '30', cost: ['Fire'], text: '' };
      expect(fixture.componentInstance.missingCostUnits(atk)).toEqual([]);
    });

    it('returns full cost when active has no energies attached', () => {
      setInputs({
        myView: makePlayerView('p1', 'Ash', {
          active: makePokemonInPlay({ attachedEnergies: [] }),
        }),
      });
      const atk = { name: 'Scratch', damage: '10', cost: ['Colorless'], text: '' };
      expect(fixture.componentInstance.missingCostUnits(atk)).toEqual(['Colorless']);
    });
  });

  // ── Plan §7: costo de retiro visible en el activo ─────────────

  describe('retreat cost display (plan §7 — info visible en el tablero)', () => {
    it('renders retreat cost orbs on own active slot', () => {
      setInputs({
        myView: makePlayerView('p1', 'Ash', {
          active: makePokemonInPlay({
            card: makePokemonCard({ retreatCost: ['Colorless', 'Colorless'] }),
          }),
        }),
      });
      const retreatEl = nativeEl.querySelector('[data-testid="retreat-cost-player"]');
      expect(retreatEl).toBeTruthy();
      const orbs = retreatEl!.querySelectorAll('.pb-cost-orb');
      expect(orbs.length).toBe(2);
    });

    it('renders retreat cost orbs on opponent active slot', () => {
      setInputs({
        opponentView: makePlayerView('p2', 'Misty', {
          active: makePokemonInPlay({
            card: makePokemonCard({ retreatCost: ['Colorless'] }),
          }),
        }),
      });
      const retreatEl = nativeEl.querySelector('[data-testid="retreat-cost-opp"]');
      expect(retreatEl).toBeTruthy();
      const orbs = retreatEl!.querySelectorAll('.pb-cost-orb');
      expect(orbs.length).toBe(1);
    });

    it('hides retreat cost element when retreat cost is empty (free retreater)', () => {
      setInputs({
        myView: makePlayerView('p1', 'Ash', {
          active: makePokemonInPlay({
            card: makePokemonCard({ retreatCost: [] }),
          }),
        }),
      });
      const retreatEl = nativeEl.querySelector('[data-testid="retreat-cost-player"]');
      expect(retreatEl).toBeFalsy();
    });
  });

  // ── costOrbClass — clase CSS por tipo de energía ──────────────

  describe('costOrbClass', () => {
    const cases: [string, string][] = [
      ['Fire',      'pb-orb--fire'],
      ['Water',     'pb-orb--water'],
      ['Grass',     'pb-orb--grass'],
      ['Lightning', 'pb-orb--lightning'],
      ['Psychic',   'pb-orb--psychic'],
      ['Fighting',  'pb-orb--fighting'],
      ['Darkness',  'pb-orb--darkness'],
      ['Metal',     'pb-orb--metal'],
      ['Colorless', 'pb-orb--colorless'],
      ['Rainbow',   'pb-orb--rainbow'],
    ];

    for (const [type, expected] of cases) {
      it(`maps ${type} → ${expected}`, () => {
        setInputs();
        expect(fixture.componentInstance.costOrbClass(type)).toBe(expected);
      });
    }

    it('falls back to pb-orb--colorless for unknown types', () => {
      setInputs();
      expect(fixture.componentInstance.costOrbClass('UnknownType')).toBe('pb-orb--colorless');
    });
  });

  // ── range — utilidad para slots vacíos ────────────────────────

  describe('range', () => {
    it('returns an array of indices from 0 to n-1', () => {
      setInputs();
      expect(fixture.componentInstance.range(3)).toEqual([0, 1, 2]);
    });

    it('returns empty array for n=0', () => {
      setInputs();
      expect(fixture.componentInstance.range(0)).toEqual([]);
    });

    it('returns empty array for negative n', () => {
      setInputs();
      expect(fixture.componentInstance.range(-1)).toEqual([]);
    });
  });
});
