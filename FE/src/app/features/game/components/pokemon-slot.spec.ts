import { ComponentFixture, TestBed } from '@angular/core/testing';
import { PokemonSlotComponent } from './pokemon-slot';
import { PokemonInPlayView, PokemonCard, StatusEffectSet, Card } from '../../../shared/models/game.model';

describe('PokemonSlotComponent', () => {
  let fixture: ComponentFixture<PokemonSlotComponent>;
  let nativeEl: HTMLElement;

  function makePokemonCard(overrides: Partial<PokemonCard> = {}): PokemonCard {
    return {
      id: 'xy1-1',
      name: 'Venusaur-EX',
      supertype: 'Pokémon',
      hp: 140,
      types: ['Grass', 'Colorless'],
      evolvesFrom: 'Bulbasaur',
      subtypes: ['Basic', 'EX'],
      retreatCost: ['Colorless', 'Colorless'],
      weaknesses: [{ type: 'Fire', value: '×2' }],
      resistances: [{ type: 'Water', value: '-20' }],
      abilities: [{ name: 'Overgrow', text: 'Heal 10', type: 'Poke-Power' }],
      attacks: [{ name: 'Vine Whip', damage: '60', cost: ['Grass', 'Colorless'], text: '' }],
      stage: 'STAGE_2',
      ex: true,
      rarity: 'Rare Holo EX',
      setName: 'XY',
      setCode: 'xy1',
      artist: '5ban Graphics',
      imageUrl: 'https://example.com/venusaur.png',
      ...overrides,
    };
  }

  function makePokemonInPlay(overrides: Partial<PokemonInPlayView> = {}): PokemonInPlayView {
    return {
      card: makePokemonCard(),
      hp: 140,
      damageCounters: 4,
      attachedEnergies: [],
      attachedTool: null,
      statusConditions: { burned: false, poisoned: false, exclusiveCondition: null, exclusiveConditionAppliedTurn: null },
      turnsInPlay: 1,
      ...overrides,
    };
  }

  function setInputs(overrides: {
    pokemon?: PokemonInPlayView | null;
    isActive?: boolean;
    isOpponent?: boolean;
  }): void {
    fixture.componentRef.setInput('pokemon', overrides.pokemon ?? null);
    fixture.componentRef.setInput('isActive', overrides.isActive ?? false);
    fixture.componentRef.setInput('isOpponent', overrides.isOpponent ?? false);
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PokemonSlotComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(PokemonSlotComponent);
    nativeEl = fixture.nativeElement as HTMLElement;
  });

  // ── Empty/null state ──

  it('shows empty slot placeholder when pokemon is null', () => {
    setInputs({ pokemon: null });
    expect(nativeEl.textContent).toContain('+');
  });

  it('shows empty slot placeholder when pokemon is null with isActive=true', () => {
    setInputs({ pokemon: null, isActive: true });
    expect(nativeEl.textContent).toContain('+');
  });

  it('applies dashed border style on empty slot', () => {
    setInputs({ pokemon: null });
    const slot = nativeEl.querySelector('[data-testid="pokemon-slot"]');
    expect(slot?.getAttribute('class')).toContain('is-empty');
  });

  // ── Pokemon rendering ──

  it('renders pokemon card image', () => {
    setInputs({ pokemon: makePokemonInPlay() });
    const img = nativeEl.querySelector('img');
    expect(img).toBeTruthy();
    expect(img?.getAttribute('src')).toBe('https://example.com/venusaur.png');
    expect(img?.getAttribute('alt')).toBe('Venusaur-EX');
  });

  it('renders pokemon name', () => {
    setInputs({ pokemon: makePokemonInPlay() });
    expect(nativeEl.textContent).toContain('Venusaur-EX');
  });

  it('shows HP value and current HP', () => {
    setInputs({ pokemon: makePokemonInPlay({ hp: 140, damageCounters: 4 }) });
    expect(nativeEl.textContent).toContain('100/140');
  });

  // ── HP bar colors ──
  // damageCounters is the number of physical 10-HP counters (matches the
  // real card game), so remaining HP = hp - damageCounters * 10.

  it('shows green HP bar when HP > 50% remaining', () => {
    setInputs({ pokemon: makePokemonInPlay({ hp: 140, damageCounters: 3 }) });
    const bar = nativeEl.querySelector('[data-testid="hp-bar"]');
    expect(bar).toBeTruthy();
    // HP% = (140-30)/140 = 78% > 50% → green
    expect(bar?.getAttribute('class')).toContain('bg-green');
  });

  it('shows yellow HP bar when HP 20-50% remaining', () => {
    setInputs({ pokemon: makePokemonInPlay({ hp: 140, damageCounters: 8 }) });
    const bar = nativeEl.querySelector('[data-testid="hp-bar"]');
    expect(bar).toBeTruthy();
    // HP% = (140-80)/140 = 43% → yellow
    expect(bar?.getAttribute('class')).toContain('bg-yellow');
  });

  it('shows red HP bar when HP < 20% remaining', () => {
    setInputs({ pokemon: makePokemonInPlay({ hp: 140, damageCounters: 13 }) });
    const bar = nativeEl.querySelector('[data-testid="hp-bar"]');
    expect(bar).toBeTruthy();
    // HP% = (140-130)/140 = 7% < 20% → red
    expect(bar?.getAttribute('class')).toContain('bg-red');
  });

  // ── Status badges ──

  it('shows StatusBadgeComponent when pokemon has status conditions', () => {
    const status: StatusEffectSet = { burned: true, poisoned: false, exclusiveCondition: null, exclusiveConditionAppliedTurn: null };
    setInputs({ pokemon: makePokemonInPlay({ statusConditions: status }) });
    expect(nativeEl.textContent).toContain('🔥');
  });

  // ── Attached energies ──

  it('shows attached energies as styled orbs with specific energy type classes', () => {
    const energies: Card[] = [
      { id: 'gr1', name: 'Grass Energy', supertype: 'Energy', subtypes: ['Basic'], rules: [], energyType: 'BASIC', rarity: 'Common', setName: 'XY', setCode: 'xy1', artist: '', imageUrl: '' },
    ];
    setInputs({ pokemon: makePokemonInPlay({ attachedEnergies: energies }) });
    const energyEls = nativeEl.querySelectorAll('[data-testid="attached-energy"]');
    expect(energyEls.length).toBe(1);
    expect(energyEls[0].getAttribute('class')).toContain('energy-orb');
    expect(energyEls[0].getAttribute('class')).toContain('energy-grass');
    expect(energyEls[0].getAttribute('title')).toBe('Grass Energy');
  });

  // ── Attached tool ──

  it('shows attached tool indicator with real tool name and wrench icon', () => {
    const tool = {
      id: 'tool1', name: 'Eviolite', supertype: 'Trainer' as const, subtypes: ['Pokémon Tool'], rules: ['Reduces damage'], trainerType: 'POKEMON_TOOL' as const,
      rarity: 'Uncommon', setName: 'XY', setCode: 'xy1', artist: '', imageUrl: '',
    };
    setInputs({ pokemon: makePokemonInPlay({ attachedTool: tool }) });
    const toolEl = nativeEl.querySelector('[data-testid="attached-tool"]');
    expect(toolEl).toBeTruthy();
    expect(toolEl?.textContent).toContain('Eviolite');
    const icon = toolEl?.querySelector('i');
    expect(icon).toBeTruthy();
    expect(icon?.getAttribute('class')).toContain('fi');
    expect(icon?.getAttribute('class')).toContain('fi-rr-wrench');
  });

  it('does NOT show tool indicator when tool is null', () => {
    setInputs({ pokemon: makePokemonInPlay({ attachedTool: null }) });
    expect(nativeEl.querySelector('[data-testid="attached-tool"]')).toBeFalsy();
  });

  // ── Active vs bench styling ──

  it('applies active border when isActive is true', () => {
    setInputs({ pokemon: makePokemonInPlay(), isActive: true });
    const slot = nativeEl.querySelector('[data-testid="pokemon-slot"]');
    expect(slot?.getAttribute('class')).toContain('is-active');
  });

  // ── Click event ──

  it('emits select on click', () => {
    const selectSpy = jasmine.createSpy();
    fixture.componentRef.setInput('pokemon', makePokemonInPlay());
    fixture.componentRef.setInput('isActive', false);
    fixture.componentRef.setInput('isOpponent', false);
    fixture.detectChanges();

    const sub = fixture.componentRef.instance.select.subscribe(selectSpy);
    nativeEl.querySelector('[data-testid="pokemon-slot"]')?.dispatchEvent(new Event('click'));
    fixture.detectChanges();
    expect(selectSpy).toHaveBeenCalled();
    sub.unsubscribe();
  });

  it('emits select on click for empty slot', () => {
    const selectSpy = jasmine.createSpy();
    fixture.componentRef.setInput('pokemon', null);
    fixture.componentRef.setInput('isActive', false);
    fixture.componentRef.setInput('isOpponent', false);
    fixture.detectChanges();

    const sub = fixture.componentRef.instance.select.subscribe(selectSpy);
    nativeEl.querySelector('[data-testid="pokemon-slot"]')?.dispatchEvent(new Event('click'));
    fixture.detectChanges();
    expect(selectSpy).toHaveBeenCalled();
    sub.unsubscribe();
  });

  // ── Drag-drop events ──

  it('prevents default on dragover (drop zone)', () => {
    setInputs({ pokemon: makePokemonInPlay() });
    const slot = nativeEl.querySelector('[data-testid="pokemon-slot"]')!;
    const event = new Event('dragover');
    const preventDefaultSpy = spyOn(event, 'preventDefault');
    slot.dispatchEvent(event);
    expect(preventDefaultSpy).toHaveBeenCalled();
  });

  it('prevents default on drop', () => {
    setInputs({ pokemon: makePokemonInPlay() });
    const slot = nativeEl.querySelector('[data-testid="pokemon-slot"]')!;
    const event = new Event('drop');
    const preventDefaultSpy = spyOn(event, 'preventDefault');
    slot.dispatchEvent(event);
    expect(preventDefaultSpy).toHaveBeenCalled();
  });

  it('emits dropped card id from dataTransfer', () => {
    const dropSpy = jasmine.createSpy();
    setInputs({ pokemon: makePokemonInPlay() });
    const sub = fixture.componentRef.instance.dropCard.subscribe(dropSpy);
    const slot = nativeEl.querySelector('[data-testid="pokemon-slot"]')!;
    const event = new DragEvent('drop', { dataTransfer: new DataTransfer() });
    event.dataTransfer?.setData('text/plain', 'card-1');

    slot.dispatchEvent(event);

    expect(dropSpy).toHaveBeenCalledWith('card-1');
    sub.unsubscribe();
  });
});
