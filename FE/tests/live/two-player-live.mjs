// Pasada en vivo de dos jugadores sobre partida real — diagnóstico, no test CI.
// Uso: node tests/live/two-player-live.mjs <gameId> <sessionP1> <sessionP2>
import { chromium } from '@playwright/test';

const [gameId, sesP1, sesP2] = process.argv.slice(2);
const BASE = 'http://localhost:4200';
const findings = [];
const log = (tag, msg) => { findings.push(`[${tag}] ${msg}`); console.log(`[${tag}] ${msg}`); };

async function makePlayer(browser, name, session, player) {
  const ctx = await browser.newContext({ viewport: { width: 1480, height: 900 } });
  await ctx.addCookies([{ name: 'pokemon_session', value: session, domain: 'localhost', path: '/' }]);
  const page = await ctx.newPage();
  page.on('console', (m) => { if (m.type() === 'error') log(name, `console.error: ${m.text().slice(0, 200)}`); });
  await page.goto(BASE);
  await page.evaluate((p) => localStorage.setItem('pokemon_tcg_player', JSON.stringify(p)), player);
  await page.goto(`${BASE}/game/${gameId}`);
  await page.waitForTimeout(5000);
  return page;
}

function toasts(page) {
  return page.locator('.toast, [class*="toast"]').allTextContents().catch(() => []);
}

const browser = await chromium.launch({ headless: true });
const p1 = await makePlayer(browser, 'P1', sesP1, { id: 3, username: 'hola12345', email: 'leoomoscovich@gmail.com', avatar: null });
const p2 = await makePlayer(browser, 'P2', sesP2, { id: 5, username: 'gdfsokgd', email: 'leoomoscovich123@gmail.com', avatar: null });

await p1.screenshot({ path: 'tests/live/shot-p1-initial.png' });
await p2.screenshot({ path: 'tests/live/shot-p2-initial.png' });

// ── Diagnóstico P1 (es su turno) ──
const handCards = p1.locator('.pb-hand-card, [class*="hand"] [class*="card"]');
log('P1', `cartas visibles en mano: ${await handCards.count()}`);

const attackButtons = p1.locator('.pb-attack-btn');
const atkCount = await attackButtons.count();
log('P1', `botones de ataque: ${atkCount}`);
for (let i = 0; i < atkCount; i++) {
  const b = attackButtons.nth(i);
  log('P1', `ataque "${(await b.textContent())?.trim()}" disabled=${await b.isDisabled()}`);
}

const endTurn = p1.locator('button', { hasText: /terminar turno/i }).first();
log('P1', `botón terminar turno visible=${await endTurn.isVisible().catch(() => false)}`);

// Intento: click en primera carta de la mano y reporto mensaje de acción
if (await handCards.count() > 0) {
  await handCards.first().click();
  await p1.waitForTimeout(800);
  const msg = await p1.locator('[class*="action-message"], [class*="actionMessage"], .pb-action-message').allTextContents().catch(() => []);
  log('P1', `mensaje tras click en mano: ${JSON.stringify(msg)} | toasts: ${JSON.stringify(await toasts(p1))}`);
  await p1.screenshot({ path: 'tests/live/shot-p1-hand-selected.png' });
}

// Intento atacar si hay botón habilitado
for (let i = 0; i < atkCount; i++) {
  const b = attackButtons.nth(i);
  if (!(await b.isDisabled())) {
    await b.click();
    await p1.waitForTimeout(1500);
    log('P1', `click ataque #${i} → toasts: ${JSON.stringify(await toasts(p1))}`);
    break;
  }
}

// Terminar turno y verificar que P2 recibe el turno por WS
if (await endTurn.isVisible().catch(() => false)) {
  await endTurn.click();
  await p1.waitForTimeout(2500);
  const p2Turn = await p2.locator('text=/tu turno|input ready/i').count().catch(() => 0);
  log('SYNC', `tras END_TURN de P1, indicador de turno en P2: ${p2Turn > 0 ? 'OK' : 'NO VISIBLE'}`);
  await p2.screenshot({ path: 'tests/live/shot-p2-after-endturn.png' });
}

await p1.screenshot({ path: 'tests/live/shot-p1-final.png' });
console.log('\n===== RESUMEN =====');
findings.forEach((f) => console.log(f));
await browser.close();
