// Descarga thumbnails 2D (arte oficial) para las mascotas SIN modelo 3D, por número de Pokémon.
// Las 6 mascotas con GLB usan renders 3D generados por generate-pet-thumbnails.mjs; estas 14
// no tienen modelo, así que la tienda usa el arte oficial. Fuente: repo PokeAPI/sprites.
// Uso: node scripts/fetch-pet-artwork-thumbnails.mjs
import { writeFile } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const THUMB_DIR = path.join(__dirname, '..', 'public', 'assets', 'ptcgl', 'pets', 'thumbnails');
const BASE =
  'https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork';

// Mascotas del catálogo (pet_catalog) que no tienen GLB; nombre → número de Pokédex.
const MODELLESS_PETS = {
  pikachu: 25,
  eevee: 133,
  squirtle: 7,
  jigglypuff: 39,
  psyduck: 54,
  togepi: 175,
  marill: 183,
  lucario: 448,
  gardevoir: 282,
  umbreon: 197,
  dragonite: 149,
  tyranitar: 248,
  absol: 359,
  rayquaza: 384,
};

for (const [name, number] of Object.entries(MODELLESS_PETS)) {
  const res = await fetch(`${BASE}/${number}.png`);
  if (!res.ok) {
    console.error(`FALLÓ ${name} (#${number}): HTTP ${res.status}`);
    continue;
  }
  const buffer = Buffer.from(await res.arrayBuffer());
  await writeFile(path.join(THUMB_DIR, `${name}.png`), buffer);
  console.log(`Thumbnail descargada: ${name}.png (#${number})`);
}
