export interface DeckStyleOption {
  key: string;
  name: string;
  imageUrl: string;
}

export const DECK_STYLE_STORAGE_KEY = 'pokemon_tcg_deck_style_overrides';
export const DEFAULT_DECK_STYLE_KEY = 'mazoPredeterminado';

const CAJAS = '/img/mazos_personalizados';
const CAJAS_PTCGL = '/img/ptcgl/ptcgl/cosmeticos/cajas';

export const DECK_STYLE_OPTIONS: DeckStyleOption[] = [
  {
    key: 'mazoPredeterminado',
    name: 'Predeterminado',
    imageUrl: `${CAJAS}/mazoPredeterminado.png`,
  },
  {
    key: 'metagross_ex_de_maximo',
    name: 'Metagross EX Máximo',
    imageUrl: `${CAJAS}/metagross_ex_de_maximo.png`,
  },
  {
    key: 'mega_manectric_ex',
    name: 'Mega Manectric EX',
    imageUrl: `${CAJAS}/mega_manectric_ex.png`,
  },
  {
    key: 'mega_greninja_ex',
    name: 'Mega Greninja EX',
    imageUrl: `${CAJAS}/mega_greninja_ex.png`,
  },
  {
    key: 'dragapult_ex',
    name: 'Dragapult EX',
    imageUrl: `${CAJAS}/dragapult_ex.png`,
  },
  {
    key: 'mega_lucario_ex',
    name: 'Mega Lucario EX',
    imageUrl: `${CAJAS}/mega_lucario_ex.png`,
  },
  {
    key: 'mega_sharpedo_ex',
    name: 'Mega Sharpedo EX',
    imageUrl: `${CAJAS}/mega_sharpedo_ex.png`,
  },
  {
    key: 'mega_venusaur_ex',
    name: 'Mega Venusaur EX',
    imageUrl: `${CAJAS}/mega_venusaur_ex.png`,
  },
  {
    key: 'HibiscoRosa',
    name: 'Hibisco Rosa',
    imageUrl: `${CAJAS}/HibiscoRosa.png`,
  },
  {
    key: 'AmorBall',
    name: 'Amor Ball',
    imageUrl: `${CAJAS}/AmorBall.png`,
  },
  {
    key: 'Arceus',
    name: 'Arceus',
    imageUrl: `${CAJAS}/Arceus.png`,
  },
  {
    key: 'PokeBall',
    name: 'PokéBall',
    imageUrl: `${CAJAS}/PokeBall.png`,
  },
  {
    key: 'Charizard',
    name: 'Charizard Mega',
    imageUrl: `${CAJAS_PTCGL}/DB_CharizardXMega_ME2_ETB-t.png`,
  },
  {
    key: 'Pikachu',
    name: 'Pikachu',
    imageUrl: `${CAJAS_PTCGL}/DB_Pikachu_TCGL-sc-t.png`,
  },
  {
    key: 'Mew',
    name: 'Mew',
    imageUrl: `${CAJAS_PTCGL}/DB_Mew_SWSH8_ETB-t.png`,
  },
  {
    key: 'TeamRocket',
    name: 'Team Rocket',
    imageUrl: `${CAJAS_PTCGL}/DB_TeamRocket_tcgl-bp-t.png`,
  },
];

export function getDeckStyleOption(key?: string | null): DeckStyleOption {
  return DECK_STYLE_OPTIONS.find((option) => option.key === key) ?? DECK_STYLE_OPTIONS[0];
}

export function deckStyleImageFor(key?: string | null): string {
  return getDeckStyleOption(key).imageUrl;
}

export function loadDeckStyleOverrides(): Record<string, string> {
  try {
    const raw = localStorage.getItem(DECK_STYLE_STORAGE_KEY);
    return raw ? JSON.parse(raw) as Record<string, string> : {};
  } catch {
    return {};
  }
}

export function saveDeckStyleOverrides(styles: Record<string, string>): void {
  localStorage.setItem(DECK_STYLE_STORAGE_KEY, JSON.stringify(styles));
}
