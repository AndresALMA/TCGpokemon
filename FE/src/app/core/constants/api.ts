import { environment } from '../../../environments/environment';

const API_BASE = environment.apiBase;

export const API = {
  /** Backend health check (PingController) — used by the splash screen to warm the API. */
  ping: `${API_BASE}/ping`,

  auth: {
    checkEmail: `${API_BASE}/auth/check-email`,
    requestOtp: `${API_BASE}/auth/otp/request`,
    verifyOtp: `${API_BASE}/auth/otp/verify`,
    me: `${API_BASE}/auth/me`,
    logout: `${API_BASE}/auth/logout`,
  },

  players: {
    base: `${API_BASE}/players`,
    byId: (id: number) => `${API_BASE}/players/${id}`,
    cosmetics: (id: number) => `${API_BASE}/players/${id}/cosmetics`,
    unlockCosmetic: (id: number) => `${API_BASE}/players/${id}/cosmetics/unlock`,
    grantCards: (id: number) => `${API_BASE}/players/${id}/cards`,
  },

  decks: {
    base: `${API_BASE}/decks`,
    random: `${API_BASE}/decks/random`,
    public: `${API_BASE}/decks/public`,
    byId: (id: number) => `${API_BASE}/decks/${id}`,
    byPlayer: (playerId: number) => `${API_BASE}/decks/player/${playerId}`,
    visibility: (id: number) => `${API_BASE}/decks/${id}/visibility`,
    customization: (id: number) => `${API_BASE}/decks/${id}/customization`,
  },

  games: {
    base: `${API_BASE}/games`,
    byId: (id: string) => `${API_BASE}/games/${id}`,
    join: (id: string) => `${API_BASE}/games/${id}/join`,
    actions: (id: string) => `${API_BASE}/games/${id}/actions`,
    log: (id: string) => `${API_BASE}/games/${id}/log`,
    chat: (id: string) => `${API_BASE}/games/${id}/chat`,
    reconnect: (id: string) => `${API_BASE}/games/${id}/reconnect`,
    matchmaking: `${API_BASE}/games/matchmaking`,
    joinByCode: `${API_BASE}/games/join-by-code`,
    history: `${API_BASE}/games/history`,
    activeForPlayer: `${API_BASE}/games/active-for-player`,
  },

  cards: {
    base: `${API_BASE}/cards`,
    byId: (id: string) => `${API_BASE}/cards/${id}`,
  },

  dictionaries: {
    types: `${API_BASE}/dictionaries/types`,
    subtypes: `${API_BASE}/dictionaries/subtypes`,
    rarities: `${API_BASE}/dictionaries/rarities`,
  },

  pets: {
    catalog: `${API_BASE}/pets/catalog`,
    byPlayer: (id: number) => `${API_BASE}/players/${id}/pets`,
    active: (id: number) => `${API_BASE}/players/${id}/pets/active`,
    setActive: (id: number) => `${API_BASE}/players/${id}/pets/active`,
    purchase: (id: number) => `${API_BASE}/players/${id}/pets/purchase`,
    redeem: (id: number) => `${API_BASE}/players/${id}/pets/redeem`,
    credits: (id: number) => `${API_BASE}/players/${id}/credits`,
    achievements: (id: number) => `${API_BASE}/players/${id}/achievements`,
  },

  battlePass: {
    state: (playerId: number) => `${API_BASE}/battle-pass?playerId=${playerId}`,
    claim: (level: number, playerId: number) =>
      `${API_BASE}/battle-pass/rewards/${level}/claim?playerId=${playerId}`,
  },

  packs: {
    open: `${API_BASE}/packs/open`,
  },
} as const;
