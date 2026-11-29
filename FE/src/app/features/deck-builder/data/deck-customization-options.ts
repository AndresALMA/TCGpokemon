export type DeckCustomizationCategoryKey = 'deckBox' | 'sleeve' | 'coin';

export interface DeckCustomizationOption {
  key: string;
  name: string;
  imageUrl: string;
  cost?: number;
  createdAt?: string | number | Date;
  releaseDate?: string | number | Date;
  date?: string | number | Date;
  id?: string | number;
  owned?: boolean;
  isOwned?: boolean;
  unlocked?: boolean;
  acquired?: boolean;
  quantity?: number;
  price?: number;
  currencyCost?: number;
  crystals?: number;
  coins?: number;
}

export interface DeckCustomizationCategory {
  key: DeckCustomizationCategoryKey;
  title: string;
  iconUrl: string;
  previewLabel: string;
  options: DeckCustomizationOption[];
}

export interface DeckCustomizationSelection {
  deckBox: string;
  sleeve: string;
  coin: string;
}

const COIN_IMAGE_FILES = [
  'CN_AlcremieVanillaCreamStrawberry_TCGL-sc.png',
  'CN_AlolaPartners.png',
  'CN_Bulbasaur_TCGL-sc.png',
  'CN_CharizardGigantamax.png',
  'CN_CharizardGigantamax_GLDI-t.png',
  'CN_CharizardPikachuMewtwo.png',
  'CN_CharizardXMega_ME2_ETB_LBLR-t.png',
  'CN_Charmander_TCGL-sc.png',
  'CN_Cutiefly_TCGL-sc.png',
  'CN_DeerlingAutumnForm_TCGL-sc.png',
  'CN_DeerlingSpringForm_TCGL-sc.png',
  'CN_DeerlingSummerForm_TCGL-sc.png',
  'CN_DeerlingWinterForm_TCGL-sc.png',
  'CN_Delibird_TCGL-sc.png',
  'CN_DiancieMega-02_PNKR-t.png',
  'CN_Diglett_TCGL-sc.png',
  'CN_DondozoTatsugiri_TCGL-sc.png',
  'CN_Drampa_TCGL-sc.png',
  'CN_Dratini_TCGL-sc.png',
  'CN_EeveePokeween2025_TCGL-event.png',
  'CN_Energy.png',
  'CN_GalarPartners.png',
  'CN_Gastly_TCGL-sc.png',
  'CN_GengarMega-02_PRPR-t.png',
  'CN_Greavard_TCGL-sc.png',
  'CN_Growlithe_TCGL-sc.png',
  'CN_HoennPartners.png',
  'CN_KalosPartners.png',
  'CN_Lechonk_TCGL-sc.png',
  'CN_LoveBall_TCGL-default.png',
  'CN_Luvdisc_TCGL-sc.png',
  'CN_Manaphy.png',
  'CN_Manaphy_LBL-t.png',
  'CN_Meditite_TCGL-sc.png',
  'CN_Mew.png',
  'CN_Mew_PNKR-t.png',
  'CN_NinetalesAlolan.png',
  'CN_NinetalesAlolan_BLUF-t.png',
  'CN_Pikachu_TCGL-sc.png',
  'CN_Pikachu-02.png',
  'CN_Pikachu-02_YEL-SLV-t.png',
  'CN_PikachuMECodeCard_TCGL-default.png',
  'CN_PikachuSWSH7-5.png',
  'CN_PikachuSWSH7-5_LGDSL-t.png',
  'CN_PokeBall_TCGL-default.png',
  'CN_Riolu_TCGL-sc.png',
  'CN_Scorbunny_TCGL-sc.png',
  'CN_SinnohPartners.png',
  'CN_SinnohPartners_GLD-t.png',
  'CN_Smoliv_TCGL-sc.png',
  'CN_Snom_TCGL-sc.png',
  'CN_Snorlax_LGD-t.png',
  'CN_Snorlax_TCGL-sc.png',
  'CN_Snubbull_TCGL-sc.png',
  'CN_Squirtle_TCGL-sc.png',
  'CN_Stantler_TCGL-sc.png',
  'CN_TCGL_default_colorless-d.png',
  'CN_TCGL_default_darkness-d.png',
  'CN_TCGL_default_dragon-d.png',
  'CN_TCGL_default_energy-n.png',
  'CN_TCGL_default_fairy-d.png',
  'CN_TCGL_default_fighting-d.png',
  'CN_TCGL_default_fire-d.png',
  'CN_TCGL_default_grass-d.png',
  'CN_TCGL_default_lightning-d.png',
  'CN_TCGL_default_metal-d.png',
  'CN_TCGL_default_psychic-d.png',
  'CN_TCGL_default_redblue-d.png',
  'CN_TCGL_default_redblue-n.png',
  'CN_TCGL_default_water-d.png',
  'CN_TCGL-event_ME3.png',
  'CN_TCGL-event_ME4.png',
  'CN_TCGL-sc_Autumn.png',
  'CN_TCGL-sc_Beach.png',
  'CN_TCGL-sc_Candy.png',
  'CN_TCGL-sc_Cornucopia.png',
  'CN_TCGL-sc_Fireworks.png',
  'CN_TCGL-sc_Flowers.png',
  'CN_TCGL-sc_Halloween_MTL.png',
  'CN_TCGL-sc_Halloween2023.png',
  'CN_TCGL-sc_Halloween2024.png',
  'CN_TCGL-sc_Holidays2022_MTL.png',
  'CN_TCGL-sc_Holidays2023.png',
  'CN_TCGL-sc_NewYears2023_MTL.png',
  'CN_TCGL-sc_NewYears2024.png',
  'CN_TCGL-sc_Spring.png',
  'CN_TCGL-sc_Summer.png',
  'CN_TCGL-sc_WagaraKagome.png',
  'CN_TCGL-sc_WagaraSeigaiha.png',
  'CN_TCGL-sc_Windmills.png',
  'CN_TCGL-sc_Winter_MTL.png',
  'CN_Toedscool_TCGL-sc.png',
  'CN_Togepi_TCGL-sc.png',
  'CN_UnovaPartners.png',
  'CN_UrshifuRapidStrikeGigantamax.png',
  'CN_UrshifuRapidStrikeGigantamax_BLUST-t.png',
  'CN_UrshifuSingleStrikeGigantamax.png',
  'CN_UrshifuSingleStrikeGigantamax_REDI-t.png',
  'CN_Wooloo_TCGL-sc.png',
  'CN_WooperPaldean_TCGL-sc.png',
  'CN_ZygardeCore_ME3_ETB_GRN-t.png',
] as const;

const COIN_KEY_ALIASES: Record<string, string> = {
  default_redblue: 'CN_TCGL_default_redblue-d',
  pokeball: 'CN_PokeBall_TCGL-default',
  loveball: 'CN_LoveBall_TCGL-default',
  mew: 'CN_Mew',
  pikachu: 'CN_Pikachu-02',
  charizard_gigantamax: 'CN_CharizardGigantamax',
  charizard_mega: 'CN_CharizardXMega_ME2_ETB_LBLR-t',
  sinnoh_partners: 'CN_SinnohPartners',
  halloween_2024: 'CN_TCGL-sc_Halloween2024',
  autumn: 'CN_TCGL-sc_Autumn',
  flowers: 'CN_TCGL-sc_Flowers',
  fireworks: 'CN_TCGL-sc_Fireworks',
};

const INVALID_COIN_IMAGE_FILES = new Set<string>([
  'CN_Mew.png',
  'CN_PikachuSWSH7-5.png',
  'CN_Energy.png',
  'CN_Pikachu-02.png',
  'CN_Manaphy.png',
  'CN_NinetalesAlolan.png',
  'CN_UrshifuRapidStrikeGigantamax.png',
  'CN_UrshifuSingleStrikeGigantamax.png',
  'CN_CharizardGigantamax.png',
  'CN_HoennPartners.png',
  'CN_AlolaPartners.png',
  'CN_KalosPartners.png',
  'CN_SinnohPartners.png',
  'CN_GalarPartners.png',
  'CN_CharizardPikachuMewtwo.png',
  'CN_UnovaPartners.png',
]);

const SLEEVE_IMAGE_FILES = [
  'CS_AlcremieVanillaCreamStrawberry_TCGL-sc-t.png',
  'CS_Arceus_SWSH9_ETB-t.png',
  'CS_Bulbasaur_TCGL-sc-t.png',
  'CS_CalyrexIceRider_SWSH6_ETB-t.png',
  'CS_CalyrexShadowRider_SWSH6_ETB-t.png',
  'CS_Charizard_Scorching_PC-t.png',
  'CS_CharizardXMega_ME2_ETB-t.png',
  'CS_CharizardXMega_UPC-t.png',
  'CS_Charmander_TCGL-sc-t.png',
  'CS_CopperajahGigantamax_SWSH2_ETB-t.png',
  'CS_Cutiefly_TCGL-sc-t.png',
  'CS_Darkrai_SWSH10_ETB-t.png',
  'CS_DeerlingAutumnForm_TCGL-sc-t.png',
  'CS_DeerlingSpringForm_TCGL-sc-t.png',
  'CS_DeerlingSummerForm_TCGL-sc-t.png',
  'CS_DeerlingWinterForm_TCGL-sc-t.png',
  'CS_Delibird_TCGL-sc-t.png',
  'CS_Diglett_TCGL-sc-t.png',
  'CS_DondozoTatsugiri_TCGL-sc-t.png',
  'CS_Drampa_TCGL-sc-t.png',
  'CS_Dratini_TCGL-sc-t.png',
  'CS_EeveePokeween2025_TCGL-event-t.png',
  'CS_Eternatus_SWSH3_ETB-t.png',
  'CS_Gastly_TCGL-sc-t.png',
  'CS_Greavard_TCGL-sc-t.png',
  'CS_Growlithe_TCGL-sc-t.png',
  'CS_Lechonk_TCGL-sc-t.png',
  'CS_LoveBall_TCGL-default-t.png',
  'CS_Luvdisc_TCGL-sc-t.png',
  'CS_Meditite_TCGL-sc-t.png',
  'CS_Mew_SWSH8_ETB-t.png',
  'CS_Pikachu_SWSH7-5_ETB-t.png',
  'CS_Pikachu_TCGL-sc-t.png',
  'CS_PikachuGigantamaxSWSH4_ETB-t.png',
  'CS_PikachuMECodeCard_TCGL-default-t.png',
  'CS_PokeBall_TCGL-default-t.png',
  'CS_Riolu_TCGL-sc-t.png',
  'CS_Scorbunny_TCGL-sc-t.png',
  'CS_Smoliv_TCGL-sc-t.png',
  'CS_Snom_TCGL-sc-t.png',
  'CS_Snorlax_TCGL-sc-t.png',
  'CS_Snubbull_TCGL-sc-t.png',
  'CS_Squirtle_TCGL-sc-t.png',
  'CS_Stantler_TCGL-sc-t.png',
  'CS_SylveonFriends_SWSH7_ETB-t.png',
  'CS_TCGL-default_blank-t.png',
  'CS_TCGL-default_energy-colorless-t.png',
  'CS_TCGL-default_energy-darkness-t.png',
  'CS_TCGL-default_energy-dragon-t.png',
  'CS_TCGL-default_energy-fairy-t.png',
  'CS_TCGL-default_energy-fighting-t.png',
  'CS_TCGL-default_energy-fire-t.png',
  'CS_TCGL-default_energy-grass-t.png',
  'CS_TCGL-default_energy-lightning-t.png',
  'CS_TCGL-default_energy-metal-t.png',
  'CS_TCGL-default_energy-psychic-t.png',
  'CS_TCGL-default_energy-water-t.png',
  'CS_TCGL-default_redblue-t.png',
  'CS_TCGL-event_CharizardTeraDarkness-t.png',
  'CS_TCGL-event_cpn26-08_1-t.png',
  'CS_TCGL-event_ME3-t.png',
  'CS_TCGL-event_ME4-t.png',
  'CS_TCGL-sc_Autumn-t.png',
  'CS_TCGL-sc_Beach-t.png',
  'CS_TCGL-sc_Candy-t.png',
  'CS_TCGL-sc_Cornucopia-t.png',
  'CS_TCGL-sc_Fireworks-t.png',
  'CS_TCGL-sc_Flowers-t.png',
  'CS_TCGL-sc_Halloween2023-t.png',
  'CS_TCGL-sc_Halloween2024-t.png',
  'CS_TCGL-sc_Halloween-t.png',
  'CS_TCGL-sc_Holidays2022-t.png',
  'CS_TCGL-sc_Holidays2023-t.png',
  'CS_TCGL-sc_NewYears2023-t.png',
  'CS_TCGL-sc_NewYears2024-t.png',
  'CS_TCGL-sc_Spring-t.png',
  'CS_TCGL-sc_Summer-t.png',
  'CS_TCGL-sc_WagaraKagome-t.png',
  'CS_TCGL-sc_WagaraSeigaiha-t.png',
  'CS_TCGL-sc_Windmills-t.png',
  'CS_TCGL-sc_Winter-t.png',
  'CS_TeamRocket_tcgl-bp-t.png',
  'CS_Toedscool_TCGL-sc-t.png',
  'CS_Togepi_TCGL-sc-t.png',
  'CS_TrainersToolkit2025-t.png',
  'CS_UmbreonFriends_SWSH7_ETB-t.png',
  'CS_UrshifuRapidStrikeGigantamax_SWSH5_ETB-t.png',
  'CS_UrshifuSingleStrikeGigantamax_SWSH5_ETB-t.png',
  'CS_Wooloo_Fluffy_Flock_PC-t.png',
  'CS_Wooloo_TCGL-sc-t.png',
  'CS_WooperPaldean_TCGL-sc-t.png',
  'CS_Zacian_SWSH1_ETB-t.png',
  'CS_Zamazenta_SWSH1_ETB-t.png',
  'CS_ZygardeCoreCell_ME3_ETB-t.png',
] as const;

const SLEEVE_KEY_ALIASES: Record<string, string> = {
  default_blank: 'CS_TCGL-default_blank-t',
  default_redblue: 'CS_TCGL-default_redblue-t',
  arceus: 'CS_Arceus_SWSH9_ETB-t',
  pokeball: 'CS_PokeBall_TCGL-default-t',
  loveball: 'CS_LoveBall_TCGL-default-t',
  mew: 'CS_Mew_SWSH8_ETB-t',
  pikachu: 'CS_Pikachu_TCGL-sc-t',
  pikachu_gigantamax: 'CS_PikachuGigantamaxSWSH4_ETB-t',
  pikachu_me_code_card: 'CS_PikachuMECodeCard_TCGL-default-t',
  umbreon_friends: 'CS_UmbreonFriends_SWSH7_ETB-t',
  trainers_toolkit_2025: 'CS_TrainersToolkit2025-t',
  charizard_scorching: 'CS_Charizard_Scorching_PC-t',
  charizard_mega: 'CS_CharizardXMega_UPC-t',
  charizard_mega_etb: 'CS_CharizardXMega_ME2_ETB-t',
  urshifu_rapid_strike: 'CS_UrshifuRapidStrikeGigantamax_SWSH5_ETB-t',
  urshifu_single_strike: 'CS_UrshifuSingleStrikeGigantamax_SWSH5_ETB-t',
  zacian: 'CS_Zacian_SWSH1_ETB-t',
  zamazenta: 'CS_Zamazenta_SWSH1_ETB-t',
};

const DECK_BOX_IMAGE_FILES = [
  'DB_AlcremieVanillaCreamStrawberry_TCGL-sc-t.png',
  'DB_Arceus_SWSH9_ETB-t.png',
  'DB_Bulbasaur_TCGL-sc-t.png',
  'DB_CalyrexIceRider_SWSH6_ETB-t.png',
  'DB_CalyrexShadowRider_SWSH6_ETB-t.png',
  'DB_CharizardXMega_ME2_ETB-t.png',
  'DB_CharizardXMega_UPC-t.png',
  'DB_Charmander_TCGL-sc-t.png',
  'DB_CopperajahGigantamax_SWSH2_ETB-t.png',
  'DB_Cutiefly_TCGL-sc-t.png',
  'DB_Darkrai_SWSH10_ETB-t.png',
  'DB_DeerlingAutumnForm_TCGL-sc-t.png',
  'DB_DeerlingSpringForm_TCGL-sc-t.png',
  'DB_DeerlingSummerForm_TCGL-sc-t.png',
  'DB_DeerlingWinterForm_TCGL-sc-t.png',
  'DB_Delibird_TCGL-sc-t.png',
  'DB_Diglett_TCGL-sc-t.png',
  'DB_DondozoTatsugiri_TCGL-sc-t.png',
  'DB_Drampa_TCGL-sc-t.png',
  'DB_Dratini_TCGL-sc-t.png',
  'DB_EeveePokeween2025_TCGL-event-t.png',
  'DB_Eternatus_SWSH3_ETB-t.png',
  'DB_Gastly_TCGL-sc-t.png',
  'DB_Greavard_TCGL-sc-t.png',
  'DB_Growlithe_TCGL-sc-t.png',
  'DB_Lechonk_TCGL-sc-t.png',
  'DB_LoveBall_TCGL-default-t.png',
  'DB_Luvdisc_TCGL-sc-t.png',
  'DB_Meditite_TCGL-sc-t.png',
  'DB_Mew_SWSH8_ETB-t.png',
  'DB_Pikachu_SWSH7-5_ETB-t.png',
  'DB_Pikachu_TCGL-sc-t.png',
  'DB_PikachuGigantamax_SWSH4_ETB-t.png',
  'DB_PikachuMECodeCard_TCGL-default-t.png',
  'DB_PokeBall_TCGL-default-t.png',
  'DB_Riolu_TCGL-sc-t.png',
  'DB_Scorbunny_TCGL-sc-t.png',
  'DB_Smoliv_TCGL-sc-t.png',
  'DB_Snom_TCGL-sc-t.png',
  'DB_Snorlax_TCGL-sc-t.png',
  'DB_Snubbull_TCGL-sc-t.png',
  'DB_Squirtle_TCGL-sc-t.png',
  'DB_Stantler_TCGL-sc-t.png',
  'DB_SylveonFriends_SWSH7_ETB-t.png',
  'DB_TCGL-default_energy-colorless-t.png',
  'DB_TCGL-default_energy-darkness-t.png',
  'DB_TCGL-default_energy-dragon-t.png',
  'DB_TCGL-default_energy-fairy-t.png',
  'DB_TCGL-default_energy-fighting-t.png',
  'DB_TCGL-default_energy-fire-t.png',
  'DB_TCGL-default_energy-grass-t.png',
  'DB_TCGL-default_energy-lightning-t.png',
  'DB_TCGL-default_energy-metal-t.png',
  'DB_TCGL-default_energy-psychic-t.png',
  'DB_TCGL-default_energy-water-t.png',
  'DB_TCGL-default_redblue-t.png',
  'DB_TCGL-event_CharizardTeraDarkness-t.png',
  'DB_TCGL-event_cpn26-08_1-t.png',
  'DB_TCGL-event_ME3-t.png',
  'DB_TCGL-event_ME4-t.png',
  'DB_TCGL-sc_Autumn-t.png',
  'DB_TCGL-sc_Beach-t.png',
  'DB_TCGL-sc_Candy-t.png',
  'DB_TCGL-sc_Cornucopia-t.png',
  'DB_TCGL-sc_Fireworks-t.png',
  'DB_TCGL-sc_Flowers-t.png',
  'DB_TCGL-sc_Halloween2023-t.png',
  'DB_TCGL-sc_Halloween2024-t.png',
  'DB_TCGL-sc_Halloween-t.png',
  'DB_TCGL-sc_Holidays2022-t.png',
  'DB_TCGL-sc_Holidays2023-t.png',
  'DB_TCGL-sc_NewYears2023-t.png',
  'DB_TCGL-sc_NewYears2024-t.png',
  'DB_TCGL-sc_Spring-t.png',
  'DB_TCGL-sc_Summer-t.png',
  'DB_TCGL-sc_WagaraKagome-t.png',
  'DB_TCGL-sc_WagaraSeigaiha-t.png',
  'DB_TCGL-sc_Windmills-t.png',
  'DB_TCGL-sc_Winter-t.png',
  'DB_TeamRocket_tcgl-bp-t.png',
  'DB_Toedscool_TCGL-sc-t.png',
  'DB_Togepi_TCGL-sc-t.png',
  'DB_UmbreonFriends_SWSH7_ETB-t.png',
  'DB_UrshifuRapidStrikeGigantamax_SWSH5_ETB-t.png',
  'DB_UrshifuSingleStrikeGigantamax_SWSH5_ETB-t.png',
  'DB_Wooloo_TCGL-sc-t.png',
  'DB_WooperPaldean_TCGL-sc-t.png',
  'DB_Zacian_SWSH1_ETB-t.png',
  'DB_Zamazenta_SWSH1_ETB-t.png',
  'DB_ZygardeCoreCell_ME3_ETB-t.png',
] as const;

const DECK_BOX_KEY_ALIASES: Record<string, string> = {
  mazoPredeterminado: 'DB_TCGL-default_redblue-t',
  Arceus: 'DB_Arceus_SWSH9_ETB-t',
  PokeBall: 'DB_PokeBall_TCGL-default-t',
  LoveBall: 'DB_LoveBall_TCGL-default-t',
  amorball: 'DB_LoveBall_TCGL-default-t',
};

function coinLabelFromFileName(fileName: string): string {
  return fileName
    .replace(/^CN_/, '')
    .replace(/\.png$/i, '')
    .replace(/_/g, ' ')
    .replace(/\bTCGL\b/g, 'TCGL')
    .replace(/\s+/g, ' ')
    .trim();
}

function createCoinOption(fileName: string): DeckCustomizationOption {
  const key = fileName.replace(/\.png$/i, '');
  return {
    key,
    name: coinLabelFromFileName(fileName),
    imageUrl: `/img/ptcgl/ptcgl/cosmeticos/monedas/${fileName}`,
    cost: 250,
  };
}

function sleeveLabelFromFileName(fileName: string): string {
  return fileName
    .replace(/^CS_/, '')
    .replace(/-t\.png$/i, '')
    .replace(/\.png$/i, '')
    .replace(/_/g, ' ')
    .replace(/\bTCGL\b/g, 'TCGL')
    .replace(/\s+/g, ' ')
    .trim();
}

function createSleeveOption(fileName: string): DeckCustomizationOption {
  const key = fileName.replace(/\.png$/i, '');
  return {
    key,
    name: sleeveLabelFromFileName(fileName),
    imageUrl: `/img/ptcgl/ptcgl/cosmeticos/fundas/${fileName}`,
    cost: 250,
  };
}

function deckBoxLabelFromFileName(fileName: string): string {
  return fileName
    .replace(/^DB_/, '')
    .replace(/-t\.png$/i, '')
    .replace(/\.png$/i, '')
    .replace(/_/g, ' ')
    .replace(/\bTCGL\b/g, 'TCGL')
    .replace(/\s+/g, ' ')
    .trim();
}

function createDeckBoxOption(fileName: string): DeckCustomizationOption {
  const key = fileName.replace(/\.png$/i, '');
  return {
    key,
    name: deckBoxLabelFromFileName(fileName),
    imageUrl: `/img/ptcgl/ptcgl/cosmeticos/cajas/${fileName}`,
    cost: 250,
  };
}

export const DECK_CUSTOMIZATION_STORAGE_KEY = 'pokemon_tcg_deck_customization_overrides';
export const DRAFT_DECK_CUSTOMIZATION_KEY = 'draft-new-deck';

export const DEFAULT_DECK_CUSTOMIZATION_SELECTION: DeckCustomizationSelection = {
  deckBox: 'DB_TCGL-default_energy-dragon-t',
  sleeve: 'CS_TCGL-default_energy-dragon-t',
  coin: 'CN_TCGL_default_dragon-d',
};

export const DECK_CUSTOMIZATION_CATEGORIES: DeckCustomizationCategory[] = [
  {
    key: 'deckBox',
    title: 'CAJAS PARA CARTAS',
    previewLabel: 'Caja para cartas',
    iconUrl: '/img/ptcgl/ptcgl/menu_principal/sprites/icn_DeckBoxes.png',
    options: DECK_BOX_IMAGE_FILES.map(createDeckBoxOption),
  },
  {
    key: 'sleeve',
    title: 'FUNDAS PARA CARTAS',
    previewLabel: 'Fundas para cartas',
    iconUrl: '/img/ptcgl/ptcgl/menu_principal/sprites/icn_CardSleeves.png',
    options: SLEEVE_IMAGE_FILES.map(createSleeveOption),
  },
  {
    key: 'coin',
    title: 'MONEDAS',
    previewLabel: 'Moneda',
    iconUrl: '/img/ptcgl/ptcgl/menu_principal/sprites/icn_Coin.png',
    options: COIN_IMAGE_FILES
      .filter((fileName) => !INVALID_COIN_IMAGE_FILES.has(fileName))
      .map(createCoinOption),
  },
];

export function getCustomizationCategory(key: DeckCustomizationCategoryKey): DeckCustomizationCategory {
  return DECK_CUSTOMIZATION_CATEGORIES.find((category) => category.key === key) ?? DECK_CUSTOMIZATION_CATEGORIES[0];
}

export function getCustomizationOption(
  categoryKey: DeckCustomizationCategoryKey,
  optionKey?: string | null,
): DeckCustomizationOption {
  const category = getCustomizationCategory(categoryKey);
  let resolvedKey = optionKey;
  if (optionKey && categoryKey === 'deckBox') {
    resolvedKey = DECK_BOX_KEY_ALIASES[optionKey] ?? optionKey;
  }
  if (optionKey && categoryKey === 'sleeve') {
    resolvedKey = SLEEVE_KEY_ALIASES[optionKey] ?? optionKey;
  }
  if (optionKey && categoryKey === 'coin') {
    resolvedKey = COIN_KEY_ALIASES[optionKey] ?? optionKey;
  }
  return category.options.find((option) => option.key === resolvedKey) ?? category.options[0];
}

export function loadDeckCustomizationOverrides(): Record<string, DeckCustomizationSelection> {
  try {
    const raw = localStorage.getItem(DECK_CUSTOMIZATION_STORAGE_KEY);
    return raw ? JSON.parse(raw) as Record<string, DeckCustomizationSelection> : {};
  } catch {
    return {};
  }
}

export function saveDeckCustomizationOverrides(
  overrides: Record<string, DeckCustomizationSelection>,
): void {
  localStorage.setItem(DECK_CUSTOMIZATION_STORAGE_KEY, JSON.stringify(overrides));
}
