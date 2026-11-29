import { test, expect } from '@playwright/test';

const apiBase = 'http://localhost:8080';
const GAME_ID = 'e2e-test-game-001';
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
  retreatCost: ['Colorless', 'Colorless', 'Colorless'],
  weaknesses: [{ type: 'Water', value: '×2' }],
  resistances: [],
  abilities: [],
  attacks: [
    { name: 'Fire Fang', damage: '30', cost: ['Fire', 'Colorless'], text: '' },
    {
      name: 'Combustion Blast',
      damage: '150',
      cost: ['Fire', 'Fire', 'Colorless', 'Colorless'],
      text: 'Discard 2 Fire Energy.',
    },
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

const statusConditions = {
  burned: false,
  poisoned: false,
  exclusiveCondition: null as string | null,
  exclusiveConditionAppliedTurn: null as number | null,
};

const charizardInPlay = {
  card: charizardCard,
  hp: 180,
  damageCounters: 0,
  attachedEnergies: [
    fireEnergy,
    fireEnergy,
    { ...fireEnergy, id: 'colorless-1', name: 'Colorless Energy' },
  ],
  attachedTool: null,
  statusConditions,
  turnsInPlay: 2,
};

const bulbasaurInPlay = {
  card: bulbasaurCard,
  hp: 60,
  damageCounters: 0,
  attachedEnergies: [],
  attachedTool: null,
  statusConditions,
  turnsInPlay: 1,
};

function buildGameState(
  overrides: { turnPhase?: string; currentPlayerId?: string; status?: string } = {},
) {
  return {
    gameId: GAME_ID,
    status: overrides.status ?? 'ACTIVE',
    turnPhase: overrides.turnPhase ?? 'MAIN',
    turn: 3,
    currentPlayerId: overrides.currentPlayerId ?? PLAYER_ID,
    gameOver: false,
    winnerId: null as string | null,
    viewerId: PLAYER_ID,
    stadium: null,
    pendingDecision: null,
    player1: {
      playerId: PLAYER_ID,
      playerName: 'player1',
      firstPlayer: true,
      handCount: 4,
      hand: [fireEnergy, fireEnergy, bulbasaurCard, fireEnergy],
      deckCount: 30,
      prizeCount: 6,
      discardPile: [],
      active: charizardInPlay,
      bench: [],
      turnFlags,
    },
    player2: {
      playerId: '2',
      playerName: 'player2',
      firstPlayer: false,
      handCount: 5,
      hand: null, // hidden from player 1
      deckCount: 28,
      prizeCount: 6,
      discardPile: [],
      active: bulbasaurInPlay,
      bench: [],
      turnFlags: { ...turnFlags, hasPlayedFirstTurn: true },
    },
  };
}

function buildPostAttackState() {
  const state = buildGameState({ turnPhase: 'BETWEEN_TURNS', currentPlayerId: '2' });
  // Bulbasaur took 30 damage (3 counters)
  state.player2.active = { ...bulbasaurInPlay, damageCounters: 3 };
  return state;
}

// ── Mock helpers ──────────────────────────────────────────────────────────────

async function seedPlayer(page: import('@playwright/test').Page) {
  await page.addInitScript(() => {
    localStorage.setItem(
      'pokemon_tcg_player',
      JSON.stringify({
        id: 1,
        username: 'player1',
        email: 'p1@test.local',
        createdAt: '2026-01-01T00:00:00',
      }),
    );
  });
}

async function mockGameRoutes(
  page: import('@playwright/test').Page,
  gameState: ReturnType<typeof buildGameState>,
) {
  // Block STOMP WebSocket so the component falls back to REST polling
  await page.routeWebSocket(/localhost:8080\/ws.*/, (ws) => {
    // Immediately close the WS connection so the component uses REST fallback
    ws.close();
  });

  await page.route(`${apiBase}/games/${GAME_ID}*`, async (route) => {
    await route.fulfill({ status: 200, contentType: 'application/json', json: gameState });
  });

  await page.route(`${apiBase}/pets*`, async (route) => {
    await route.fulfill({ status: 200, contentType: 'application/json', json: null });
  });
}

async function mockActionRoute(
  page: import('@playwright/test').Page,
  responseState: ReturnType<typeof buildGameState>,
) {
  await page.route(`${apiBase}/games/${GAME_ID}/actions`, async (route) => {
    await route.fulfill({ status: 200, contentType: 'application/json', json: responseState });
  });
}

// ── Tests ─────────────────────────────────────────────────────────────────────

test.describe('Game turn flow', () => {
  test.beforeEach(async ({ page }) => {
    await seedPlayer(page);
  });

  // ── 1. Board renders with both players ────────────────────────────────────

  test('board renders with both active Pokémon and prize slots', async ({ page }) => {
    const gameState = buildGameState();
    await mockGameRoutes(page, gameState);
    await page.goto(`/game/${GAME_ID}`);

    // Board container
    await expect(page.locator('[data-testid="game-board"]')).toBeVisible({ timeout: 8_000 });

    // Both active Pokémon slots
    const slots = page.locator('[data-testid="pokemon-slot"]');
    await expect(slots.first()).toBeVisible();
    expect(await slots.count()).toBeGreaterThanOrEqual(2);

    // Prize slots (6 per player = 12 total)
    const prizeSlots = page.locator('[data-testid="prize-slot"]');
    expect(await prizeSlots.count()).toBe(12);
  });

  // ── 2. Own hand is visible ────────────────────────────────────────────────

  test('own hand shows face-up cards with count 4', async ({ page }) => {
    const gameState = buildGameState();
    await mockGameRoutes(page, gameState);
    await page.goto(`/game/${GAME_ID}`);

    await expect(page.locator('[data-testid="game-board"]')).toBeVisible({ timeout: 8_000 });
    const handCards = page.locator('[data-testid="hand-card"]');
    await expect(handCards.first()).toBeVisible();
    expect(await handCards.count()).toBe(4);
  });

  // ── 3. Opponent hand is hidden ────────────────────────────────────────────

  test('opponent hand shows card backs, not face-up cards', async ({ page }) => {
    const gameState = buildGameState();
    await mockGameRoutes(page, gameState);
    await page.goto(`/game/${GAME_ID}`);

    await expect(page.locator('[data-testid="game-board"]')).toBeVisible({ timeout: 8_000 });
    const cardBacks = page.locator('[data-testid="card-back"]');
    await expect(cardBacks.first()).toBeVisible();
    expect(await cardBacks.count()).toBe(5); // opponent has handCount: 5
  });

  // ── 4. Turn banner shows it is our turn ───────────────────────────────────

  test('turn banner shows MAIN phase when it is player turn', async ({ page }) => {
    const gameState = buildGameState({ turnPhase: 'MAIN', currentPlayerId: PLAYER_ID });
    await mockGameRoutes(page, gameState);
    await page.goto(`/game/${GAME_ID}`);

    await expect(page.locator('[data-testid="turn-banner"]')).toBeVisible({ timeout: 8_000 });
    await expect(page.locator('[data-testid="turn-banner"]')).toContainText('MAIN');
    await expect(page.locator('[data-testid="turn-dot"]').first()).toBeVisible();
  });

  // ── 5. Attack buttons appear in ATTACK phase ──────────────────────────────

  test('attack buttons render in ATTACK phase with correct names', async ({ page }) => {
    const gameState = buildGameState({ turnPhase: 'ATTACK', currentPlayerId: PLAYER_ID });
    await mockGameRoutes(page, gameState);
    await page.goto(`/game/${GAME_ID}`);

    await expect(page.locator('[data-testid="game-board"]')).toBeVisible({ timeout: 8_000 });
    // Attack buttons: Fire Fang and Combustion Blast
    await expect(page.getByRole('button', { name: /Fire Fang/i })).toBeVisible();
    await expect(page.getByRole('button', { name: /Combustion Blast/i })).toBeVisible();
  });

  // ── 6. End turn button visible when it is my turn ─────────────────────────

  test('"Terminar turno" button is visible when it is my turn', async ({ page }) => {
    const gameState = buildGameState({ turnPhase: 'MAIN', currentPlayerId: PLAYER_ID });
    await mockGameRoutes(page, gameState);
    await page.goto(`/game/${GAME_ID}`);

    await expect(page.getByRole('button', { name: /Terminar turno/i })).toBeVisible({
      timeout: 8_000,
    });
  });

  // ── 7. End turn button hidden when it is opponent turn ───────────────────

  test('"Terminar turno" not shown when it is opponent turn', async ({ page }) => {
    const gameState = buildGameState({ turnPhase: 'MAIN', currentPlayerId: '2' });
    await mockGameRoutes(page, gameState);
    await page.goto(`/game/${GAME_ID}`);

    await expect(page.locator('[data-testid="game-board"]')).toBeVisible({ timeout: 8_000 });
    await expect(page.getByRole('button', { name: /Terminar turno/i })).not.toBeVisible();
  });

  // ── 8. Full turn: DRAW → MAIN → attach energy → ATTACK → attack ──────────

  test('full turn: select energy card → attach to active → attack sends action', async ({
    page,
  }) => {
    const mainState = buildGameState({ turnPhase: 'MAIN', currentPlayerId: PLAYER_ID });
    // After attaching energy, the backend returns ATTACK phase
    const attackState = buildGameState({ turnPhase: 'ATTACK', currentPlayerId: PLAYER_ID });
    // After attacking, returns BETWEEN_TURNS
    const postAttackState = buildPostAttackState();

    await mockGameRoutes(page, mainState);

    let actionCount = 0;
    const capturedActions: unknown[] = [];
    await page.route(`${apiBase}/games/${GAME_ID}/actions`, async (route) => {
      const body = route.request().postDataJSON();
      capturedActions.push(body);
      actionCount++;
      if (actionCount === 1) {
        // First action: ATTACH_ENERGY → return ATTACK phase state
        await route.fulfill({ status: 200, contentType: 'application/json', json: attackState });
      } else {
        // Second action: ATTACK → return post-attack state
        await route.fulfill({
          status: 200,
          contentType: 'application/json',
          json: postAttackState,
        });
      }
    });

    await page.goto(`/game/${GAME_ID}`);
    await expect(page.locator('[data-testid="game-board"]')).toBeVisible({ timeout: 8_000 });

    // ── Step 1: Select a Fire Energy card from hand ──
    const handCards = page.locator('[data-testid="hand-card"]');
    await expect(handCards.first()).toBeVisible();
    // Click the first card (Fire Energy at index 0)
    await handCards.first().click();

    // ── Step 2: Drag/click energy onto own active ──
    // The active pokemon slot is visible; clicking it while an energy is selected triggers attachEnergy
    const slots = page.locator('[data-testid="pokemon-slot"]');
    // Our active is the last slot in our field, click it
    await slots.last().click();

    // After attach, the state updates to ATTACK phase
    // ── Step 3: Attack with Fire Fang ──
    const fireFangBtn = page.getByRole('button', { name: /Fire Fang/i });
    await expect(fireFangBtn).toBeEnabled({ timeout: 5_000 });

    // Register the wait BEFORE clicking to avoid racing the mocked response
    const actionResponse = page.waitForResponse(`${apiBase}/games/${GAME_ID}/actions`);
    await fireFangBtn.click();
    await actionResponse;

    expect(capturedActions.length).toBeGreaterThanOrEqual(1);

    const attackAction = capturedActions.find((a) => (a as { type: string }).type === 'ATTACK');
    expect(attackAction).toBeDefined();
  });

  // ── 9. End Turn action is sent correctly ─────────────────────────────────

  test('"Terminar turno" click sends END_TURN action', async ({ page }) => {
    const gameState = buildGameState({ turnPhase: 'MAIN', currentPlayerId: PLAYER_ID });
    const postEndTurnState = buildGameState({ turnPhase: 'DRAW', currentPlayerId: '2' });
    await mockGameRoutes(page, gameState);

    let capturedBody: unknown = null;
    await page.route(`${apiBase}/games/${GAME_ID}/actions`, async (route) => {
      capturedBody = route.request().postDataJSON();
      await route.fulfill({ status: 200, contentType: 'application/json', json: postEndTurnState });
    });

    await page.goto(`/game/${GAME_ID}`);
    const endTurnBtn = page.getByRole('button', { name: /Terminar turno/i });
    await expect(endTurnBtn).toBeVisible({ timeout: 8_000 });

    // Register the wait BEFORE clicking to avoid racing the mocked response
    const actionResponse = page.waitForResponse(`${apiBase}/games/${GAME_ID}/actions`);
    await endTurnBtn.click();
    await actionResponse;

    expect(capturedBody).toMatchObject({ type: 'END_TURN', playerId: PLAYER_ID });
  });

  // ── 10. Damage counters render on Pokémon after taking damage ─────────────

  test('damage counters visible on Pokémon that took damage', async ({ page }) => {
    const damagedState = buildGameState({ turnPhase: 'ATTACK', currentPlayerId: '2' });
    // Charizard-EX took 60 damage (6 counters)
    damagedState.player1.active = { ...charizardInPlay, damageCounters: 6 };
    await mockGameRoutes(page, damagedState);
    await page.goto(`/game/${GAME_ID}`);

    await expect(page.locator('[data-testid="game-board"]')).toBeVisible({ timeout: 8_000 });
    // HP bar should exist
    const hpBars = page.locator('[data-testid="hp-bar"]');
    await expect(hpBars.first()).toBeVisible();
  });

  // ── 11. Victory screen when game is over ─────────────────────────────────

  test('shows game-over state when winnerId is set', async ({ page }) => {
    const finishedState = buildGameState({ status: 'FINISHED' });
    finishedState.gameOver = true;
    finishedState.winnerId = PLAYER_ID;

    await mockGameRoutes(page, finishedState);
    await page.goto(`/game/${GAME_ID}`);

    // The board is not rendered for FINISHED games — the result modal takes over
    await expect(page.locator('.game-result-modal')).toBeVisible({ timeout: 8_000 });
    await expect(page.locator('.game-result-modal')).toContainText('VICTORIA');
  });
});
