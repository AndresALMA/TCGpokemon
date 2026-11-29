// Genera thumbnails PNG por modelo de mascota renderizando cada GLB con
// <model-viewer> en un Chromium headless (Playwright ya es dependencia de E2E).
// Ver docs/MASCOTAS_3D_PLAN.md (Fase 1, paso 1).
import { chromium } from 'playwright';
import { createServer } from 'node:http';
import { readFile } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PETS_DIR = path.join(__dirname, '..', 'public', 'assets', 'ptcgl', 'pets');
const THUMB_DIR = path.join(PETS_DIR, 'thumbnails');

const MODELS = ['bulbasaur', 'charmander', 'charizard', 'gengar', 'snorlax', 'mewtwo'];

const MIME = { '.glb': 'model/gltf-binary', '.png': 'image/png', '.html': 'text/html' };

const server = createServer(async (req, res) => {
  const filePath = path.join(PETS_DIR, decodeURIComponent(req.url ?? '/'));
  try {
    const data = await readFile(filePath);
    res.writeHead(200, { 'Content-Type': MIME[path.extname(filePath)] ?? 'application/octet-stream' });
    res.end(data);
  } catch {
    res.writeHead(404);
    res.end();
  }
});

await new Promise((resolve) => server.listen(0, resolve));
const port = server.address().port;

const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: 512, height: 512 } });
page.on('console', (msg) => console.log('[console]', msg.text()));
page.on('pageerror', (err) => console.log('[pageerror]', err));

for (const name of MODELS) {
  const html = `<!doctype html><html><head>
    <script type="module" src="https://ajax.googleapis.com/ajax/libs/model-viewer/3.4.0/model-viewer.min.js"></script>
    <style>html,body{margin:0;background:transparent}model-viewer{width:512px;height:512px}</style>
    </head><body>
    <model-viewer src="/${name}.glb" camera-orbit="25deg 75deg auto" shadow-intensity="0" exposure="1"></model-viewer>
    </body></html>`;
  await page.goto(`http://localhost:${port}/__inline__`).catch(() => {});
  await page.setContent(html);
  const viewer = page.locator('model-viewer');
  await viewer.waitFor({ state: 'attached' });
  await page.waitForFunction(
    () => {
      const el = document.querySelector('model-viewer');
      return !!el && el.loaded;
    },
    { timeout: 30000 },
  );
  await page.waitForTimeout(300);
  await viewer.screenshot({ path: path.join(THUMB_DIR, `${name}.png`), omitBackground: true });
  console.log(`Thumbnail generado: ${name}.png`);
}

await browser.close();
server.close();
