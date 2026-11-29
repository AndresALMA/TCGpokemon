import { test, expect } from '@playwright/test';
import { checkBackend } from './check-servers';

const apiBase = 'http://localhost:8080';

async function mockApi(page: import('@playwright/test').Page) {
  await page.route(`${apiBase}/players`, async (route) => {
    await route.fulfill({
      json: [{ id: 1, username: 'player1', email: 'player1@test.local', createdAt: '2026-01-01T00:00:00' }],
    });
  });
  await page.route(`${apiBase}/games**`, async (route) => {
    await route.fulfill({ json: [] });
  });
  await page.route(`${apiBase}/decks/player/1`, async (route) => {
    await route.fulfill({ json: [] });
  });
  await page.route(`${apiBase}/cards**`, async (route) => {
    await route.fulfill({
      json: [{
        id: 'xy1-1',
        name: 'Venusaur-EX',
        supertype: 'Pokemon',
        rarity: 'Rare Holo EX',
        setName: 'XY',
        setCode: 'xy1',
        artist: 'Eske Yoshinob',
        imageUrl: 'https://images.pokemontcg.io/xy1/1.png',
        hp: 180,
        types: ['Grass'],
        subtypes: ['Basic', 'EX'],
        attacks: [{ name: 'Poison Powder', damage: '60', cost: ['Grass', 'Colorless'] }],
      }],
    });
  });
  await page.route(`${apiBase}/dictionaries/types`, async (route) => {
    await route.fulfill({ json: ['Grass', 'Fire', 'Water'] });
  });
  await page.route(`${apiBase}/dictionaries/subtypes`, async (route) => {
    await route.fulfill({ json: ['Basic', 'EX'] });
  });
  await page.route(`${apiBase}/dictionaries/rarities`, async (route) => {
    await route.fulfill({ json: ['Rare Holo EX'] });
  });
}

async function seedPlayer(page: import('@playwright/test').Page) {
  await page.addInitScript(() => {
    localStorage.setItem(
      'pokemon_tcg_player',
      JSON.stringify({ id: 1, username: 'player1', email: 'player1@test.local', createdAt: '2026-01-01T00:00:00' }),
    );
  });
}

test.describe('Lobby flow', () => {
  test.beforeEach(async ({ page }) => {
    await mockApi(page);
  });

  test.beforeEach(async () => {
    const up = await checkBackend();
    test.skip(!up, 'Skipping E2E tests because backend is not running');
  });

  test('player select renders and navigates to lobby', async ({ page }) => {
    await page.goto('/');
    await expect(page.getByRole('heading', { name: /Seleccionar jugador/i })).toBeVisible();
    await page.getByRole('button', { name: /player1/i }).click();
    await expect(page).toHaveURL(/\/lobby$/);
    await expect(page.getByRole('heading', { name: 'Battle Console' })).toBeVisible();
  });

  test('lobby page loads and shows game list or empty state', async ({ page }) => {
    await seedPlayer(page);
    await page.goto('/lobby');
    await expect(page.getByRole('heading', { name: 'Battle Console' })).toBeVisible();
    await expect(page.getByText(/No hay salas esperando/i)).toBeVisible();
  });

  test('cartadex page loads and shows cards', async ({ page }) => {
    await seedPlayer(page);
    await page.goto('/pokedex');
    await expect(page).toHaveTitle(/Cartadex/i);
    await expect(page.locator('.cardex-card').first()).toBeVisible();
    await expect(page.getByText('Venusaur-EX').first()).toBeVisible();
  });

  test('deck builder page renders', async ({ page }) => {
    await seedPlayer(page);
    await page.goto('/deck-builder');
    await expect(page.getByRole('heading', { name: /Nuevo mazo/i })).toBeVisible();
  });

});
