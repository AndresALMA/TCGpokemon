import { CardCertificationStatus } from '../../../../shared/models/card-certification.model';

export interface SetInfo {
  id: string;
  name: string;
  series?: string;
  printedTotal?: number;
  total?: number;
  ptcgoCode?: string;
  releaseDate?: string;
}

export interface PokemonCard {
  id: string;
  name: string;
  images: { small: string; large: string };
  types?: string[];
  hp?: string;
  supertype?: string;
  subtype?: string;
  subtypes?: string[];
  rarity?: string;
  set: SetInfo;
  attacks?: { name: string; damage: string; cost: string[]; text?: string }[];
  evolvesFrom?: string;
  artist?: string;
  certificationStatus: CardCertificationStatus;
}

export type SetId = string;
