import { InferCard } from './zod-schemas';

export interface Deck {
  id: number;
  name: string;
  playerId: number;
  isPublic: boolean;
  cards: InferCard[];
  deckBox?: string | null;
  sleeve?: string | null;
  coin?: string | null;
}

export interface CreateDeckRequest {
  name: string;
  playerId: number;
  cardIds: string[];
  deckBox?: string | null;
  sleeve?: string | null;
  coin?: string | null;
}

export interface CreateRandomDeckRequest {
  name: string;
  playerId: number;
}
