import { canAfford, selectEnergyIndicesForCost, unmetCostUnits } from './energy-cost';
import { Card } from '../../../shared/models/game.model';

function energy(name: string): Card {
  return {
    id: name,
    name,
    supertype: 'Energy',
    subtypes: ['Basic'],
    rules: [],
    energyType: 'BASIC',
    rarity: 'Common',
    setName: 'Base',
    setCode: 'base1',
    artist: '',
    imageUrl: '',
  } as Card;
}

describe('canAfford (mirrors BE EnergyCostMatcher)', () => {
  it('returns true for empty or null cost', () => {
    expect(canAfford([], [])).toBeTrue();
    expect(canAfford([], null)).toBeTrue();
    expect(canAfford(null, undefined)).toBeTrue();
  });

  it('matches specific cost with exact type', () => {
    expect(canAfford([energy('Fire Energy')], ['Fire'])).toBeTrue();
    expect(canAfford([energy('Water Energy')], ['Fire'])).toBeFalse();
  });

  it('satisfies Colorless with any energy', () => {
    expect(canAfford([energy('Water Energy')], ['Colorless'])).toBeTrue();
    expect(canAfford([], ['Colorless'])).toBeFalse();
  });

  it('consumes specific costs before Colorless', () => {
    // Fire + Colorless with only one Fire: not affordable
    expect(canAfford([energy('Fire Energy')], ['Fire', 'Colorless'])).toBeFalse();
    expect(
      canAfford([energy('Fire Energy'), energy('Water Energy')], ['Fire', 'Colorless']),
    ).toBeTrue();
  });

  it('counts Double Colorless Energy as two units', () => {
    expect(canAfford([energy('Double Colorless Energy')], ['Colorless', 'Colorless'])).toBeTrue();
    // But it cannot satisfy a specific (typed) cost
    expect(canAfford([energy('Double Colorless Energy')], ['Fire'])).toBeFalse();
  });

  it('treats Rainbow Energy as wildcard', () => {
    expect(canAfford([energy('Rainbow Energy')], ['Psychic'])).toBeTrue();
  });

  it('handles "Basic <Type> Energy" printings', () => {
    expect(canAfford([energy('Basic Psychic Energy')], ['Psychic'])).toBeTrue();
  });
});

describe('selectEnergyIndicesForCost', () => {
  it('returns [] for free cost', () => {
    expect(selectEnergyIndicesForCost([], [])).toEqual([]);
    expect(selectEnergyIndicesForCost([energy('Fire Energy')], null)).toEqual([]);
  });

  it('returns null when cost cannot be covered', () => {
    expect(selectEnergyIndicesForCost([energy('Water Energy')], ['Fire'])).toBeNull();
    expect(selectEnergyIndicesForCost([], ['Colorless'])).toBeNull();
  });

  it('picks exact-type cards for specific costs', () => {
    const attached = [energy('Water Energy'), energy('Fire Energy')];
    expect(selectEnergyIndicesForCost(attached, ['Fire'])).toEqual([1]);
  });

  it('covers Colorless with remaining cards', () => {
    const attached = [energy('Fire Energy'), energy('Water Energy')];
    expect(selectEnergyIndicesForCost(attached, ['Fire', 'Colorless'])).toEqual([0, 1]);
  });

  it('uses Double Colorless surplus for additional Colorless costs', () => {
    const attached = [energy('Double Colorless Energy')];
    expect(selectEnergyIndicesForCost(attached, ['Colorless', 'Colorless'])).toEqual([0]);
  });
});

describe('unmetCostUnits', () => {
  it('returns [] when the cost is fully payable', () => {
    expect(
      unmetCostUnits(
        [energy('Fighting Energy'), energy('Darkness Energy')],
        ['Fighting', 'Colorless'],
      ),
    ).toEqual([]);
    expect(unmetCostUnits([], [])).toEqual([]);
  });

  it('reports the specific type still missing (Timburr Pummel with only Darkness)', () => {
    // 3 Darkness on a [Fighting, Colorless] attack: Fighting is unmet, Colorless is covered.
    const attached = [
      energy('Darkness Energy'),
      energy('Darkness Energy'),
      energy('Darkness Energy'),
    ];
    expect(unmetCostUnits(attached, ['Fighting', 'Colorless'])).toEqual(['Fighting']);
  });

  it('reports a missing Colorless when nothing is attached', () => {
    expect(unmetCostUnits([], ['Colorless'])).toEqual(['Colorless']);
  });
});
