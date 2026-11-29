#!/usr/bin/env node
// Genera un lote de códigos de canje POKE-XXXX-XXXX para una mascota del catálogo (Fase 3 —
// docs/MASCOTAS_3D_PLAN.md). No se conecta a la DB: escribe un .sql con los INSERT para aplicar
// a mano (psql/cliente preferido), más un .txt con la lista plana de códigos para imprimir.
//
// Uso:
//   node scripts/generate-pet-redeem-codes.mjs --catalogId=3 --batch=mewtwo-launch-2026 --count=50
//
// Args:
//   --catalogId  id de pet_catalog (mascota a la que canjea TODO el lote — mapeo fijo por lote)
//   --batch      nombre del lote (texto libre, queda en pet_redeem_codes.batch)
//   --count      cantidad de códigos a generar (default 10)

import { writeFile } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import crypto from 'node:crypto';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const OUT_DIR = path.join(__dirname, 'output', 'redeem-codes');

// Sin 0/O ni 1/I: se confunden al imprimir/leer un código físico.
const ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';

function parseArgs() {
  const args = Object.fromEntries(
    process.argv.slice(2).map((arg) => {
      const [key, value] = arg.replace(/^--/, '').split('=');
      return [key, value];
    }),
  );

  const catalogId = Number(args.catalogId);
  const batch = args.batch;
  const count = Number(args.count ?? 10);

  if (!Number.isInteger(catalogId) || catalogId <= 0) {
    throw new Error('Falta --catalogId=<id numérico de pet_catalog>');
  }
  if (!batch || !batch.trim()) {
    throw new Error('Falta --batch=<nombre del lote>');
  }
  if (!Number.isInteger(count) || count <= 0) {
    throw new Error('--count debe ser un entero positivo');
  }

  return { catalogId, batch: batch.trim(), count };
}

function randomSegment(length) {
  let out = '';
  for (let i = 0; i < length; i++) {
    out += ALPHABET[crypto.randomInt(ALPHABET.length)];
  }
  return out;
}

function generateCodes(count) {
  const codes = new Set();
  while (codes.size < count) {
    codes.add(`POKE-${randomSegment(4)}-${randomSegment(4)}`);
  }
  return [...codes];
}

function escapeSql(value) {
  return value.replace(/'/g, "''");
}

async function main() {
  const { catalogId, batch, count } = parseArgs();
  const codes = generateCodes(count);

  const insertValues = codes
    .map((code) => `  ('${escapeSql(code)}', ${catalogId}, '${escapeSql(batch)}')`)
    .join(',\n');
  const sql =
    `-- Lote "${batch}" — ${count} códigos para pet_catalog_id=${catalogId}\n` +
    `-- Generado por scripts/generate-pet-redeem-codes.mjs el ${new Date().toISOString()}\n` +
    `INSERT INTO pet_redeem_codes (code, pet_catalog_id, batch) VALUES\n${insertValues};\n`;

  const { mkdir } = await import('node:fs/promises');
  await mkdir(OUT_DIR, { recursive: true });

  const stamp = new Date().toISOString().replace(/[:.]/g, '-');
  const sqlPath = path.join(OUT_DIR, `${batch}-${stamp}.sql`);
  const txtPath = path.join(OUT_DIR, `${batch}-${stamp}.txt`);

  await writeFile(sqlPath, sql, 'utf-8');
  await writeFile(txtPath, codes.join('\n') + '\n', 'utf-8');

  console.log(`Generados ${count} códigos para pet_catalog_id=${catalogId}, batch="${batch}"`);
  console.log(`SQL:  ${sqlPath}`);
  console.log(`Lista: ${txtPath}`);
}

main().catch((err) => {
  console.error(err.message);
  process.exit(1);
});
