import { BattlePassInventory } from './battle-pass.model';

/**
 * A single card result returned by the server after opening a booster pack.
 */
export interface PackCardResult {
  id: string;
  name: string;
  imageUrl: string;
  rarity: string;
  quantity: number;
  duplicateCredits: number;
  isNew: boolean;
}

/**
 * Server response for POST /packs/open.
 */
export interface PackOpenResponse {
  cards: PackCardResult[];
  inventory: BattlePassInventory;
}
