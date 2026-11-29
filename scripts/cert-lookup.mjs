#!/usr/bin/env node
// Look up specific card IDs inside a card-certification reference doc
// (the ~192KB implementation-baseline.json or a reconciliation ledger .md)
// WITHOUT loading the whole file into the model's context.
//
// Usage:
//   node scripts/cert-lookup.mjs <path-to-json-or-md> <cardId1,cardId2,...>
//
// Examples:
//   node scripts/cert-lookup.mjs docs/card-certification/2026-06-07-implementation-baseline.json bw10-7,bw10-12
//   node scripts/cert-lookup.mjs docs/card-certification/2026-06-08-batch-02-reconciliation-ledger.md bw10-50,xy1-116
//
// For JSON baselines: prints only the matching entries from the `cards` array.
// For Markdown ledgers: prints only the table rows whose first cell matches
// one of the given card IDs (the per-card verdict + notes line).

import { readFile } from 'node:fs/promises';
import { resolve } from 'node:path';

const [, , filePath, idsArg] = process.argv;

if (!filePath || !idsArg) {
  console.error('Usage: node scripts/cert-lookup.mjs <file.json|file.md> <cardId1,cardId2,...>');
  process.exit(1);
}

const wantedIds = new Set(idsArg.split(',').map((id) => id.trim()).filter(Boolean));
const resolvedPath = resolve(filePath);
const raw = await readFile(resolvedPath, 'utf8');

if (filePath.endsWith('.json')) {
  const data = JSON.parse(raw);
  const cards = Array.isArray(data.cards) ? data.cards : [];
  const matches = cards.filter((card) => wantedIds.has(card.cardId));
  const missing = [...wantedIds].filter((id) => !matches.some((m) => m.cardId === id));
  console.log(JSON.stringify(matches, null, 2));
  if (missing.length > 0) {
    console.error(`\nNot found in ${filePath}: ${missing.join(', ')}`);
  }
} else {
  // Markdown: a "ledger" table row looks like `| cardId | Name | ... |`
  const lines = raw.split(/\r?\n/);
  const found = new Set();
  for (const line of lines) {
    const trimmed = line.trim();
    if (!trimmed.startsWith('|')) continue;
    const firstCell = trimmed.split('|')[1]?.trim();
    if (firstCell && wantedIds.has(firstCell)) {
      console.log(line);
      found.add(firstCell);
    }
  }
  const missing = [...wantedIds].filter((id) => !found.has(id));
  if (missing.length > 0) {
    console.error(`\nNot found as table rows in ${filePath}: ${missing.join(', ')}`);
    console.error('(they may be referenced only in prose — grep the file directly for those IDs)');
  }
}
