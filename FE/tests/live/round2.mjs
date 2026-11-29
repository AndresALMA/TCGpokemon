import { chromium } from '@playwright/test';
const [gameId, sesP1, sesP2] = process.argv.slice(2);
const BASE = 'http://localhost:4200';
const log = (t, m) => console.log(`[${t}] ${m}`);
const toasts = (page) => page.locator('[aria-live] p').allTextContents().catch(() => []);

async function makePlayer(browser, session, player) {
  const ctx = await browser.newContext({ viewport: { width: 1480, height: 900 } });
  await ctx.addCookies([{ name: 'pokemon_session', value: session, domain: 'localhost', path: '/' }]);
  const page = await ctx.newPage();
  await page.goto(BASE);
  await page.evaluate((p) => localStorage.setItem('pokemon_tcg_player', JSON.stringify(p)), player);
  await page.goto(`${BASE}/game/${gameId}`);
  await page.waitForTimeout(4000);
  return page;
}

const browser = await chromium.launch({ headless: true });
const p1 = await makePlayer(browser, sesP1, { id: 3, username: 'hola12345', email: 'leoomoscovich@gmail.com', avatar: null });
const p2 = await makePlayer(browser, sesP2, { id: 5, username: 'gdfsokgd', email: 'leoomoscovich123@gmail.com', avatar: null });

const turnOf = async (p) => (await p.locator('.pb-turn-indicator').textContent().catch(() => '?'))?.trim();
log('P1', `indicador: ${await turnOf(p1)}`);
log('P2', `indicador: ${await turnOf(p2)}`);

// P1: adjuntar energía → click energía en mano, luego click en activo
const hand = p1.locator('.pb-hand-card, [class*="pb-hand"] img, [class*="hand"] [class*="card"]');
log('P1', `mano: ${await hand.count()} cartas`);
await hand.first().click();
await p1.waitForTimeout(500);
const msg1 = await p1.locator('.pb-action-message').textContent().catch(() => null);
log('P1', `mensaje: ${msg1}`);
// click en el pokemon activo propio
const myActive = p1.locator('.pb-active--own, [class*="active"][class*="own"], .pb-row--own .pb-card').first();
await myActive.click().catch(async () => {
  log('P1', 'no encontré slot activo propio con esos selectores');
});
await p1.waitForTimeout(1500);
log('P1', `toasts tras adjuntar: ${JSON.stringify(await toasts(p1))}`);

// P1: terminar turno
await p1.locator('.pb-endturn').click();
await p1.waitForTimeout(2500);
log('P1', `indicador post-endturn: ${await turnOf(p1)}`);
log('P2', `indicador post-endturn: ${await turnOf(p2)}`);

// P2: atacar (turno 2 — permitido)
const atk = p2.locator('.pb-attack-btn');
const n = await atk.count();
log('P2', `botones de ataque: ${n}`);
for (let i = 0; i < n; i++) {
  const b = atk.nth(i);
  log('P2', `"${(await b.textContent())?.trim()}" disabled=${await b.isDisabled()}`);
}
if (n > 0 && !(await atk.first().isDisabled())) {
  await atk.first().click();
  await p2.waitForTimeout(2000);
  log('P2', `toasts tras atacar: ${JSON.stringify(await toasts(p2))}`);
  log('P1', `toasts en P1 (evento rival): ${JSON.stringify(await toasts(p1))}`);
}
await p1.screenshot({ path: 'tests/live/r2-p1.png' });
await p2.screenshot({ path: 'tests/live/r2-p2.png' });
await browser.close();
