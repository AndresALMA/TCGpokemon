import { test, expect } from '@playwright/test';

// E2E for the FE-side rule validations added in feature/fe-game-integration:
// attack energy cost, retreat blocking/cost payment, victory perspective,
// discard pile expansion and deck-search card resolution.

const apiBase = 'http://localhost:8080';
const GAME_ID = 'e2e-validation-game-001';
const PLAYER_ID = '1';

// ── Fixtures ──────────────────────────────────────────────────────────────────

const charizardCard = {
  id: 'xy1-11',
  name: 'Charizard-EX',
  supertype: 'Pokémon' as const,
  certificationStatus: 'CERTIFIED' as const,
  hp: 180,
  types: ['Fire'],
  evolvesFrom: '',
  subtypes: ['Basic', 'EX'],
  retreatCost: ['Colorless'],
  weaknesses: [{ type: 'Water', value: '×2' }],
  resistances: [],
  abilities: [],
  attacks: [
    { name: 'Fire Fang', damage: '30', cost: ['Fire', 'Colorless'], text: '' },
    { name: 'Combustion Blast', damage: '150', cost: ['Fire', 'Fire', 'Colorless', 'Colorless'], text: '' },
  ],
  stage: 'BASIC' as const,
  ex: true,
  rarity: 'Rare Holo EX',
  setName: 'XY',
  setCode: 'xy1',
  artist: 'Eske Yoshinob',
  imageUrl: 'https://images.pokemontcg.io/xy1/11.png',
};

const bulbasaurCard = {
  id: 'xy1-1',
  name: 'Bulbasaur',
  supertype: 'Pokémon' as const,
  certificationStatus: 'CERTIFIED' as const,
  hp: 60,
  types: ['Grass'],
  evolvesFrom: '',
  subtypes: ['Basic'],
  retreatCost: ['Colorless'],
  weaknesses: [{ type: 'Fire', value: '×2' }],
  resistances: [],
  abilities: [],
  attacks: [{ name: 'Vine Whip', damage: '10', cost: ['Grass', 'Colorless'], text: '' }],
  stage: 'BASIC' as const,
  ex: false,
  rarity: 'Common',
  setName: 'XY',
  setCode: 'xy1',
  artist: 'Mitsuhiro Arita',
  imageUrl: 'https://images.pokemontcg.io/xy1/1.png',
};

const fireEnergy = {
  id: 'fire-energy-1',
  name: 'Fire Energy',
  supertype: 'Energy' as const,
  certificationStatus: 'CERTIFIED' as const,
  subtypes: ['Basic'],
  rules: [] as string[],
  energyType: 'BASIC' as const,
  rarity: 'Common',
  setName: 'XY',
  setCode: 'xy1',
  artist: '',
  imageUrl: 'https://images.pokemontcg.io/xy1/energy-fire.png',
};

const turnFlags = {
  usedSupporterThisTurn: false,
  attachedEnergyThisTurn: false,
  retreatUsedThisTurn: false,
  hasPlayedFirstTurn: true,
};

const healthyStatus = {
  burned: false,
  poisoned: false,
  exclusiveCondition: null as string | null,
  exclusiveConditionAppliedTurn: null as number | null,
};

function pokemonInPlay(card: object, overrides: object = {}) {
  return {
    card,
    hp: 180,
    damageCounters: 0,
    attachedEnergies: [fireEnergy, { ...fireEnergy, id: 'fire-energy-2' }],
    attachedTool: null,
    statusConditions: healthyStatus,
    turnsInPlay: 2,
    ...overrides,
  };
}

function buildGameState(overrides: Partial<Record<string, unknown>> = {}) {
  return {
    gameId: GAME_ID,
    status: 'ACTIVE',
    turnPhase: 'MAIN',
    turn: 3,
    currentPlayerId: PLAYER_ID,
    gameOver: false,
    winnerId: null as string | null,
    viewerId: PLAYER_ID,
    stadium: null,
    pendingDecision: null,
    player1: {
      playerId: PLAYER_ID,
      playerName: 'player1',
      firstPlayer: true,
      handCount: 1,
      hand: [fireEnergy],
      deckCount: 30,
      prizeCount: 6,
      discardPile: [],
      active: pokemonInPlay(charizardCard),
      bench: [pokemonInPlay(bulbasaurCard, { hp: 60, attachedEnergies: [] })],
      turnFlags,
    },
    player2: {
      playerId: '2',
      playerName: 'player2',
      firstPlayer: false,
      handCount: 5,
      hand: null,
      deckCount: 28,
      prizeCount: 6,
      discardPile: [],
      active: pokemonInPlay(bulbasaurCard, { hp: 60, attachedEnergies: [] }),
      bench: [],
      turnFlags,
    },
    ...overrides,
  };
}

// ── Mock helpers ──────────────────────────────────────────────────────────────

async function seedPlayer(page: import('@playwright/test').Page) {
  await page.addInitScript(() => {
    localStorage.setItem(
      'pokemon_tcg_player',
      JSON.stringify({ id: 1, username: 'player1', email: 'p1@test.local', createdAt: '2026-01-01T00:00:00' }),
    );
  });
}

async function mockGameRoutes(
  page: import('@playwright/test').Page,
  gameState: ReturnType<typeof buildGameState>,
) {
  await page.routeWebSocket(/localhost:8080\/ws.*/, (ws) => {
    ws.close();
  });
  await page.route(`${apiBase}/games/${GAME_ID}*`, async (route) => {
    await route.fulfill({ status: 200, contentType: 'application/json', json: gameState });
  });
  await page.route(`${apiBase}/pets*`, async (route) => {
    await route.fulfill({ status: 200, contentType: 'application/json', json: null });
  });
}

const playerField = '.combatant-field.is-player';

// ── Tests ─────────────────────────────────────────────────────────────────────

test.describe('Game rule validations (FE mirrors BE)', () => {
  test.beforeEach(async ({ page }) => {
    await seedPlayer(page);
  });

  // ── 1. Attack without enough energy is disabled ───────────────────────────

  test('attack lacking energy cost is disabled, affordable attack is enabled', async ({ page }) => {
    // Active has Fire+Fire: Fire Fang (Fire+Colorless) affordable,
    // Combustion Blast (Fire Fire Colorless Colorless) is not.
    await mockGameRoutes(page, buildGameState());
    await page.goto(`/game/${GAME_ID}`);

    await expect(page.locator('[data-testid="game-board"]')).toBeVisible({ timeout: 8_000 });
    await expect(page.getByRole('button', { name: /Fire Fang/i })).toBeEnabled();
    await expect(page.getByRole('button', { name: /Combustion Blast/i })).toBeDisabled();
  });

  // ── 2. Retreat blocked while paralyzed ────────────────────────────────────

  test('retreat is blocked with visible reason when active is PARALYZED', async ({ page }) => {
    const state = buildGameState();
    state.player1.active = pokemonInPlay(charizardCard, {
      statusConditions: { ...healthyStatus, exclusiveCondition: 'PARALYZED', exclusiveConditionAppliedTurn: 3 },
    });
    await mockGameRoutes(page, state);
    await page.goto(`/game/${GAME_ID}`);

    await expect(page.locator('[data-testid="game-board"]')).toBeVisible({ timeout: 8_000 });
    await expect(page.locator('.command-hint')).toContainText('Paralizado');
  });

  // ── 3. Retreat pays its cost with energy discard indices ──────────────────

  test('confirming retreat sends RETREAT with energyIndicesToDiscard', async ({ page }) => {
    const state = buildGameState();
    await mockGameRoutes(page, state);

    let capturedBody: Record<string, unknown> | null = null;
    await page.route(`${apiBase}/games/${GAME_ID}/actions`, async (route) => {
      capturedBody = route.request().postDataJSON();
      await route.fulfill({ status: 200, contentType: 'application/json', json: state });
    });

    await page.goto(`/game/${GAME_ID}`);
    await expect(page.locator('[data-testid="game-board"]')).toBeVisible({ timeout: 8_000 });

    // Player slots: [active, bench0, empty...] — click bench0 to pick retreat target
    await page.locator(`${playerField} [data-testid="pokemon-slot"]`).nth(1).click();
    const confirmBtn = page.getByRole('button', { name: 'Confirmar' });
    await expect(confirmBtn).toBeVisible();
    await confirmBtn.click();

    await page.waitForResponse(`${apiBase}/games/${GAME_ID}/actions`);
    expect(capturedBody).toMatchObject({
      type: 'RETREAT',
      playerId: PLAYER_ID,
      targetBenchIndex: 0,
      energyIndicesToDiscard: [0],
    });
  });

  // ── 4. Victory modal perspective ──────────────────────────────────────────

  test('game over modal shows VICTORIA when viewer wins', async ({ page }) => {
    const state = buildGameState({ status: 'FINISHED', gameOver: true, winnerId: PLAYER_ID });
    await mockGameRoutes(page, state);
    await page.goto(`/game/${GAME_ID}`);

    await expect(page.locator('.game-result-modal')).toBeVisible({ timeout: 8_000 });
    await expect(page.locator('.game-result-modal')).toContainText('VICTORIA');
    await expect(page.locator('.game-result-modal')).toContainText('Ganaste');
    await expect(page.locator('.game-result-modal')).toContainText('player1');
  });

  test('game over modal shows DERROTA when opponent wins', async ({ page }) => {
    const state = buildGameState({ status: 'FINISHED', gameOver: true, winnerId: '2' });
    await mockGameRoutes(page, state);
    await page.goto(`/game/${GAME_ID}`);

    await expect(page.locator('.game-result-modal')).toBeVisible({ timeout: 8_000 });
    await expect(page.locator('.game-result-modal')).toContainText('DERROTA');
    await expect(page.locator('.game-result-modal')).toContainText('player2');
  });

  // ── 5. Discard pile expands with card list ────────────────────────────────

  test('clicking own discard stack opens the discard overlay with card names', async ({ page }) => {
    const state = buildGameState();
    state.player1.discardPile = [bulbasaurCard, fireEnergy];
    await mockGameRoutes(page, state);
    await page.goto(`/game/${GAME_ID}`);

    await expect(page.locator('[data-testid="game-board"]')).toBeVisible({ timeout: 8_000 });
    await page.locator(`${playerField} [data-testid="discard-stack"]`).click();

    const overlay = page.locator(`${playerField} [data-testid="discard-overlay"]`);
    await expect(overlay).toBeVisible();
    await expect(overlay).toContainText('Bulbasaur');
    await expect(overlay).toContainText('Fire Energy');

    await page.locator(`${playerField} [data-testid="discard-close"]`).click();
    await expect(overlay).not.toBeVisible();
  });

  // ── 6. Deck-search decision modal resolves card names ─────────────────────

  test('pending decision modal shows resolved card name instead of raw id', async ({ page }) => {
    const state = buildGameState({
      pendingDecision: { type: 'DECK_SEARCH', playerId: PLAYER_ID, options: ['xy1-1'] },
    });
    await mockGameRoutes(page, state);
    await page.route(`${apiBase}/cards/xy1-1`, async (route) => {
      await route.fulfill({ status: 200, contentType: 'application/json', json: bulbasaurCard });
    });
    await page.goto(`/game/${GAME_ID}`);

    const modal = page.locator('.deck-search-decision-modal');
    await expect(modal).toBeVisible({ timeout: 8_000 });
    await expect(modal).toContainText('Bulbasaur');
  });
});
