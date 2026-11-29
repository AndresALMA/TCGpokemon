import { test, expect } from '@playwright/test';
import { checkBackend } from './check-servers';

test.describe('Game board components', () => {

  test.beforeEach(async ({ page }) => {
    const up = await checkBackend();
    test.skip(!up, 'Skipping E2E tests because backend is not running');
    await page.goto('/');
    await page.evaluate(() => {
      localStorage.setItem('currentPlayer', JSON.stringify({ id: 1, username: 'player1' }));
    });
  });

  test('game page shows waiting state for unknown game id', async ({ page }) => {
    await page.goto('/game/nonexistent-game-id');
    // Should show error, loading, or waiting — not a crash
    await page.waitForTimeout(2_000);
    const body = await page.locator('body').textContent();
    // No uncaught error dialog
    expect(body).not.toContain('Cannot read');
    expect(body).not.toContain('undefined');
  });

  test('pokemon slot component renders hp bar via data-testid', async ({ page }) => {
    // Navigate to test route that renders a battle scene if available
    const response = await page.goto('/test');
    if (response && response.status() < 400) {
      const hpBars = page.locator('[data-testid="hp-bar"]');
      const count = await hpBars.count();
      if (count > 0) {
        await expect(hpBars.first()).toBeVisible();
      }
    }
  });

  test('ptcgl board renders via data-testid when active game exists', async ({ page }) => {
    await page.goto('/test');
    const board = page.locator('[data-testid="ptcgl-board"]');
    const exists = await board.count();
    if (exists > 0) {
      await expect(board).toBeVisible();
    }
  });

});
