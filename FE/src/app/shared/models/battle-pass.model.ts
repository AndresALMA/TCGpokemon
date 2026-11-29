export type BattlePassRewardType =
  | 'BOOSTER'
  | 'COINS'
  | 'CREDITS'
  | 'CARD'
  | 'DECK_BOX'
  | 'SLEEVE'
  | 'COIN'
  | 'COMPLETE';

export type BattlePassRewardStatus = 'LOCKED' | 'AVAILABLE' | 'CLAIMED';

export interface DailyQuest {
  id: string;
  actionType: string;
  description: string;
  current: number;
  target: number;
  xpReward: number;
  completed: boolean;
  expiresAt: string;
}

export interface BattlePassReward {
  level: number;
  type: BattlePassRewardType;
  label: string;
  amount: number;
  itemKey: string | null;
  imageUrl: string | null;
  premium: boolean;
  status: BattlePassRewardStatus;
}

export interface BattlePassInventory {
  credits: number;
  items: Record<string, number>;
  cards: Record<string, number>;
}

export interface BattlePassState {
  seasonId: string;
  level: number;
  xp: number;
  xpRequired: number;
  premium: boolean;
  endsAt: string;
  dailyResetAt: string;
  quests: DailyQuest[];
  rewards: BattlePassReward[];
  inventory: BattlePassInventory;
}

export interface BattlePassCardReward {
  id: string;
  name: string;
  imageUrl: string | null;
  rarity: string | null;
  quantity: number;
  duplicateCredits: number;
  isNew: boolean;
}

export interface BattlePassClaimResponse {
  reward: BattlePassReward;
  cards: BattlePassCardReward[];
  state: BattlePassState;
}
