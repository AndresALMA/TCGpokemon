import { Card } from '../../../shared/models/game.model';

// Mirrors BE engine/energy/EnergyCostMatcher.java — keep both in sync.

const COLORLESS = 'Colorless';
const DOUBLE_COLORLESS = 'Double Colorless Energy';
const RAINBOW = 'Rainbow Energy';
const WILDCARD = 'WILDCARD';

/** True if the attached energies cover the attack/retreat cost. */
export function canAfford(
  attachedEnergies: Card[] | null | undefined,
  cost: string[] | null | undefined,
): boolean {
  if (!cost || cost.length === 0) return true;

  const available = buildAvailableUnits(attachedEnergies ?? []);

  for (const unit of cost) {
    if (unit === COLORLESS) continue;
    if (!consumeUnit(available, unit)) return false;
  }
  for (const unit of cost) {
    if (unit !== COLORLESS) continue;
    if (available.length === 0) return false;
    available.shift();
  }
  return true;
}

/**
 * Picks the indices of attached energies that cover the cost, or null if impossible.
 * Greedy mirror of canAfford: specific costs consume exact-type cards first, then
 * Rainbow wildcards; Colorless consumes whatever remains.
 */
export function selectEnergyIndicesForCost(
  attachedEnergies: Card[] | null | undefined,
  cost: string[] | null | undefined,
): number[] | null {
  if (!cost || cost.length === 0) return [];
  const cards = attachedEnergies ?? [];
  const taken = new Set<number>();

  const unitsOf = (card: Card): string[] => {
    const name = card.name ?? '';
    if (name === DOUBLE_COLORLESS) return [COLORLESS, COLORLESS];
    if (name === RAINBOW) return [WILDCARD];
    return [extractType(name)];
  };

  const findCard = (predicate: (units: string[]) => boolean): number => {
    for (let i = 0; i < cards.length; i++) {
      if (!taken.has(i) && predicate(unitsOf(cards[i]))) return i;
    }
    return -1;
  };

  let pendingUnits = 0; // surplus units from already-taken cards (e.g. Double Colorless)

  for (const unit of cost.filter((c) => c !== COLORLESS)) {
    let idx = findCard((units) => units.includes(unit));
    if (idx === -1) idx = findCard((units) => units.includes(WILDCARD));
    if (idx === -1) return null;
    taken.add(idx);
    pendingUnits += unitsOf(cards[idx]).length - 1;
  }

  for (const _ of cost.filter((c) => c === COLORLESS)) {
    if (pendingUnits > 0) {
      pendingUnits--;
      continue;
    }
    const idx = findCard(() => true);
    if (idx === -1) return null;
    taken.add(idx);
    pendingUnits += unitsOf(cards[idx]).length - 1;
  }

  return [...taken].sort((a, b) => a - b);
}

/**
 * Returns the cost units that the attached energies cannot cover (mirrors canAfford's greedy
 * matching). Empty array means the cost is fully payable. Used to tell the player exactly which
 * energy types are still missing (e.g. ["Fighting"]).
 */
export function unmetCostUnits(
  attachedEnergies: Card[] | null | undefined,
  cost: string[] | null | undefined,
): string[] {
  if (!cost || cost.length === 0) return [];
  const available = buildAvailableUnits(attachedEnergies ?? []);
  const unmet: string[] = [];

  for (const unit of cost) {
    if (unit === COLORLESS) continue;
    if (!consumeUnit(available, unit)) unmet.push(unit);
  }
  for (const unit of cost) {
    if (unit !== COLORLESS) continue;
    if (available.length === 0) unmet.push(COLORLESS);
    else available.shift();
  }
  return unmet;
}

function buildAvailableUnits(attachedEnergies: Card[]): string[] {
  const units: string[] = [];
  for (const card of attachedEnergies) {
    const name = card.name;
    if (!name) continue;
    if (name === DOUBLE_COLORLESS) {
      units.push(COLORLESS, COLORLESS);
    } else if (name === RAINBOW) {
      units.push(WILDCARD);
    } else {
      units.push(extractType(name));
    }
  }
  return units;
}

function consumeUnit(available: string[], cost: string): boolean {
  let idx = available.indexOf(cost);
  if (idx === -1) idx = available.indexOf(WILDCARD);
  if (idx === -1) return false;
  available.splice(idx, 1);
  return true;
}

/** "Fire Energy" -> "Fire"; "Basic Psychic Energy" -> "Psychic" (mirrors BE extractType). */
export function extractType(energyCardName: string): string {
  let name = energyCardName;
  if (name.startsWith('Basic ')) name = name.slice('Basic '.length);
  if (name.endsWith(' Energy')) name = name.slice(0, -' Energy'.length);
  return name;
}
