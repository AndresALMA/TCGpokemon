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

// turno completo de un jugador: adjuntar energía si hay, atacar si puede, sino end turn
async function playTurn(page, tag) {
  const indicator = (await page.locator('.pb-turn-indicator').textContent())?.trim();
  log(tag, `indicador: ${indicator}`);
  if (!indicator?.startsWith('Tu turno')) return false;

  // 1. buscar una energía en la mano (alt termina en Energy) y adjuntarla al activo
  const energy = page.locator('.pb-hand img[alt*="Energy"]').first();
  if (await energy.count()) {
    await energy.click();
    await page.waitForTimeout(400);
    await page.locator('.pb-active--player').click();
    await page.waitForTimeout(1200);
    log(tag, `adjuntar energía → toasts: ${JSON.stringify(await toasts(page))}`);
  } else {
    log(tag, 'sin energías en mano');
  }

  // 2. intentar atacar
  const atk = page.locator('.pb-attack-btn');
  if ((await atk.count()) && !(await atk.first().isDisabled())) {
    await atk.first().click();
    await page.waitForTimeout(1500);
    log(tag, `atacar → toasts: ${JSON.stringify(await toasts(page))}`);
  }

  // 3. terminar turno si sigue siendo mi turno (el ataque pudo haberlo cerrado)
  const still = (await page.locator('.pb-turn-indicator').textContent())?.trim();
  if (still?.startsWith('Tu turno')) {
    await page.locator('.pb-endturn').click();
    await page.waitForTimeout(2000);
  }
  return true;
}

const browser = await chromium.launch({ headless: true });
const p1 = await makePlayer(browser, sesP1, { id: 3, username: 'hola12345', email: 'leoomoscovich@gmail.com', avatar: null });
const p2 = await makePlayer(browser, sesP2, { id: 5, username: 'gdfsokgd', email: 'leoomoscovich123@gmail.com', avatar: null });

// jugar 6 medio-turnos alternados
for (let round = 0; round < 6; round++) {
  const played = (await playTurn(p1, `P1.r${round}`)) || (await playTurn(p2, `P2.r${round}`));
  if (!played) { log('SYS', 'nadie tiene el turno?'); break; }
  await p1.waitForTimeout(1000);
}

// estado final
for (const [p, tag] of [[p1, 'P1'], [p2, 'P2']]) {
  const hp = await p.locator('.pb-active-hp').allTextContents().catch(() => []);
  log(tag, `HPs visibles: ${JSON.stringify(hp)} | indicador: ${(await p.locator('.pb-turn-indicator').textContent())?.trim()}`);
}
await p1.screenshot({ path: 'tests/live/r3-p1.png' });
await p2.screenshot({ path: 'tests/live/r3-p2.png' });
await browser.close();
