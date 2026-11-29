export type PetRarity = 'COMMON' | 'RARE' | 'LEGENDARY';

export interface PetCatalog {
  id: number;
  pokemonName: string;
  pokemonNumber: number;
  rarity: PetRarity;
  glbAssetPath: string;
  thumbnailUrl: string | null;
  price: number;
}

export interface PlayerPet {
  playerPetId: number;
  catalogId: number;
  pokemonName: string;
  pokemonNumber: number;
  rarity: PetRarity;
  glbAssetPath: string;
  thumbnailUrl: string | null;
  acquiredAt: string;
  activePet: boolean;
}

export interface PetPurchaseResult {
  pet: PlayerPet;
  credits: number;
}

/**
 * Mascotas con clips de animación fusionados (idle/greet/victory). En v1 solo Mewtwo
 * trae el GLB animado (ver docs/MASCOTAS_3D_PLAN.md); el resto es estático con auto-rotate.
 */
const ANIMATED_PET_PATHS = new Set(['/pet-models/mewtwo.glb']);

export function isAnimatedPetPath(glbAssetPath: string | null | undefined): boolean {
  return !!glbAssetPath && ANIMATED_PET_PATHS.has(glbAssetPath);
}

export interface Achievement {
  code: string;
  name: string;
  description: string;
  coinsReward: number;
  earnedAt: string;
}
