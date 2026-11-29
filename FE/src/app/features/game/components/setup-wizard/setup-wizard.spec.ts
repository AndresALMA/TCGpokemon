import { ComponentFixture, TestBed } from '@angular/core/testing';
import { SetupWizardComponent, isSetupDecisionType } from './setup-wizard';
import { PlayerView, PokemonCard } from '../../../../shared/models/game.model';

function buildPokemonCard(id: string, name: string, stage: PokemonCard['stage'] = 'BASIC'): PokemonCard {
  return {
    id,
    name,
    supertype: 'Pokémon',
    rarity: 'Common',
    setName: 'Test',
    setCode: 'tst',
    artist: '',
    imageUrl: '',
    hp: 60,
    types: ['Colorless'],
    evolvesFrom: '',
    subtypes: ['Basic'],
    retreatCost: [],
    weaknesses: [],
    resistances: [],
    abilities: [],
    attacks: [],
    stage,
    ex: false,
  };
}

function buildMyView(overrides: Partial<PlayerView> = {}): PlayerView {
  return {
    playerId: '42',
    playerName: 'Alice',
    firstPlayer: true,
    handCount: 0,
    hand: [],
    deckCount: 40,
    prizeCount: 6,
    discardPile: [],
    active: null,
    bench: [],
    turnFlags: { usedSupporterThisTurn: false, attachedEnergyThisTurn: false, retreatUsedThisTurn: false, hasPlayedFirstTurn: false },
    ...overrides,
  };
}

describe('SetupWizardComponent', () => {
  let fixture: ComponentFixture<SetupWizardComponent>;
  let component: SetupWizardComponent;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [SetupWizardComponent] });
    fixture = TestBed.createComponent(SetupWizardComponent);
    component = fixture.componentInstance;
  });

  it('isSetupDecisionType identifies the setup-flow decision types only', () => {
    expect(isSetupDecisionType('CHOOSE_FIRST_PLAYER')).toBe(true);
    expect(isSetupDecisionType('CHOOSE_INITIAL_ACTIVE')).toBe(true);
    expect(isSetupDecisionType('CHOOSE_INITIAL_BENCH')).toBe(true);
    expect(isSetupDecisionType('CHOOSE_MULLIGAN_DRAWS')).toBe(true);
    expect(isSetupDecisionType('CHOOSE_ACTIVE_PROMOTION')).toBe(true);
    expect(isSetupDecisionType('SEARCH_POKEMON')).toBe(false);
    expect(isSetupDecisionType(undefined)).toBe(false);
  });

  it('shows the waiting state when the decision belongs to the opponent', () => {
    fixture.componentRef.setInput('pendingDecision', {
      type: 'CHOOSE_FIRST_PLAYER',
      playerId: '99',
      options: null,
    });
    fixture.componentRef.setInput('viewerId', '42');
    fixture.componentRef.setInput('opponentName', 'Bob');
    fixture.detectChanges();

    expect(component.isMine()).toBe(false);
    expect(component.waitingMessageFor('CHOOSE_FIRST_PLAYER')).toContain('Bob');
  });

  it('emits the selected option when the owning player picks GO_FIRST', () => {
    fixture.componentRef.setInput('pendingDecision', {
      type: 'CHOOSE_FIRST_PLAYER',
      playerId: '42',
      options: ['GO_FIRST', 'GO_SECOND'],
    });
    fixture.componentRef.setInput('viewerId', '42');
    fixture.detectChanges();

    let emitted: string | undefined;
    component.resolve.subscribe((value) => (emitted = value));
    component.select('GO_FIRST');

    expect(component.isMine()).toBe(true);
    expect(emitted).toBe('GO_FIRST');
  });

  it('maps CHOOSE_INITIAL_ACTIVE options to hand cards', () => {
    const charmander = buildPokemonCard('xy1-1', 'Charmander');
    fixture.componentRef.setInput('pendingDecision', {
      type: 'CHOOSE_INITIAL_ACTIVE',
      playerId: '42',
      options: ['xy1-1'],
    });
    fixture.componentRef.setInput('viewerId', '42');
    fixture.componentRef.setInput('myView', buildMyView({ hand: [charmander] }));
    fixture.detectChanges();

    expect(component.optionCards().get('xy1-1')?.name).toBe('Charmander');
  });

  it('parses CHOOSE_MULLIGAN_DRAWS options into sorted draw counts', () => {
    fixture.componentRef.setInput('pendingDecision', {
      type: 'CHOOSE_MULLIGAN_DRAWS',
      playerId: '42',
      options: ['DRAW_2', 'DRAW_0', 'DRAW_1'],
    });
    fixture.componentRef.setInput('viewerId', '42');
    fixture.detectChanges();

    expect(component.mulliganDrawOptions()).toEqual([
      { value: 'DRAW_0', count: 0 },
      { value: 'DRAW_1', count: 1 },
      { value: 'DRAW_2', count: 2 },
    ]);
  });

  it('resolves CHOOSE_ACTIVE_PROMOTION options to bench cards by index', () => {
    const squirtle = buildPokemonCard('xy1-2', 'Squirtle');
    fixture.componentRef.setInput('pendingDecision', {
      type: 'CHOOSE_ACTIVE_PROMOTION',
      playerId: '42',
      options: ['BENCH_0'],
    });
    fixture.componentRef.setInput('viewerId', '42');
    fixture.componentRef.setInput(
      'myView',
      buildMyView({
        bench: [
          {
            card: squirtle,
            hp: 60,
            damageCounters: 0,
            attachedEnergies: [],
            attachedTool: null,
            statusConditions: { burned: false, poisoned: false, exclusiveCondition: null, exclusiveConditionAppliedTurn: null },
            turnsInPlay: 1,
          },
        ],
      }),
    );
    fixture.detectChanges();

    expect(component.benchCardForOption('BENCH_0')?.name).toBe('Squirtle');
    expect(component.benchCardForOption('not-a-bench-option')).toBeNull();
  });
});
