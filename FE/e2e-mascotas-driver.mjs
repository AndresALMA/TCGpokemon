import { chromium } from 'playwright';

const SHOT_DIR = 'e2e-shots';
import fs from 'fs';
fs.mkdirSync(SHOT_DIR, { recursive: true });

const log = (...args) => console.log('[e2e]', ...args);

const browser = await chromium.launch();
const context = await browser.newContext();
const page = await context.newPage();
page.on('console', (msg) => {
  if (msg.type() === 'error') log('console error:', msg.text());
});

const uid = 'EXT-TEST-' + Date.now();
log('Step 1: splash with ?uid=', uid);
await page.goto(`http://localhost:4200/?uid=${uid}`);
await page.waitForTimeout(400);
const storedUidEarly = await page.evaluate(() => sessionStorage.getItem('ptcgl-external-uid'));
log('sessionStorage ptcgl-external-uid (early, on splash) =', storedUidEarly);
await page.waitForTimeout(2500);
const storedUid = await page.evaluate(() => sessionStorage.getItem('ptcgl-external-uid'));
log('sessionStorage ptcgl-external-uid (after redirect) =', storedUid);
await page.screenshot({ path: `${SHOT_DIR}/01-splash.png` });

await page.waitForURL('**/auth', { timeout: 15000 }).catch(() => {});
await page.screenshot({ path: `${SHOT_DIR}/02-auth.png` });
log('URL after splash:', page.url());

const email = `e2etest${Date.now()}@example.com`;
const username = `e2euser${Date.now() % 100000}`;

// Try to find email input
await page.waitForTimeout(1000);
const emailInput = page.locator('input[type="email"], input[placeholder*="mail" i]').first();
await emailInput.fill(email);
await page.screenshot({ path: `${SHOT_DIR}/03-email-filled.png` });

const continueBtn = page.getByRole('button', { name: /continuar|siguiente|next|enviar/i }).first();
await continueBtn.click({ timeout: 5000 }).catch(async () => {
  await page.keyboard.press('Enter');
});
await page.waitForTimeout(1500);
await page.screenshot({ path: `${SHOT_DIR}/04-after-email-submit.png` });

// Might ask for username (new account) before OTP
const usernameInput = page.locator('input[placeholder*="entrenador" i], input[placeholder*="usuario" i], input[placeholder*="username" i]').first();
if (await usernameInput.isVisible().catch(() => false)) {
  await usernameInput.fill(username);
  await page.screenshot({ path: `${SHOT_DIR}/05-username-filled.png` });
  const cont2 = page.getByRole('button', { name: /continuar|siguiente|next|crear|registrar/i }).first();
  await cont2.click({ timeout: 5000 }).catch(async () => { await page.keyboard.press('Enter'); });
  await page.waitForTimeout(5000);
  await page.screenshot({ path: `${SHOT_DIR}/06-after-username-submit.png` });
}

log('current URL:', page.url());
await page.screenshot({ path: `${SHOT_DIR}/07-otp-screen.png` });

// Read the OTP code from the backend console log (ConsoleEmailServiceImpl)
const { execSync } = await import('child_process');
await page.waitForTimeout(1000);
const beLogPath = process.env.USERPROFILE
  ? `${process.env.USERPROFILE}\\AppData\\Local\\Temp\\be.log`
  : '/tmp/be.log';
const beLog = fs.readFileSync(beLogPath, 'utf-8');
const lines = beLog.split('\n').filter((l) => l.includes('código:') && l.includes(email));
const lastOtpLine = lines[lines.length - 1] || '';
const match = lastOtpLine.match(/código:\s*(\d+)/);
const otpCode = match ? match[1] : null;
log('OTP line found:', lastOtpLine.trim());
log('OTP code:', otpCode);

if (otpCode) {
  const digitInputs = page.locator('input[maxlength="1"]');
  const count = await digitInputs.count();
  log('OTP digit inputs found:', count);
  for (let i = 0; i < otpCode.length && i < count; i++) {
    await digitInputs.nth(i).fill(otpCode[i]);
  }
  await page.waitForTimeout(1500);
  await page.screenshot({ path: `${SHOT_DIR}/08-otp-filled.png` });
  log('URL after OTP:', page.url());
  await page.waitForTimeout(1000);
  await page.screenshot({ path: `${SHOT_DIR}/09-after-otp.png` });
  log('final URL:', page.url());
}

await browser.close();
log('done — check screenshots in', SHOT_DIR);
log('EMAIL=' + email, 'USERNAME=' + username, 'UID=' + uid);
