#!/usr/bin/env node
/**
 * Generates V40__seed_sv3pt5_complete_set.sql from sv3pt5.json
 * Skips the 13 cards already seeded in V23 (ON CONFLICT DO NOTHING handles it anyway)
 *
 * printedText format (examples):
 *   Pokémon: "Name: ...\nSupertype: Pokémon\nSubtypes: Basic\nHP: 70\n
 *             [Evolves from: ...]\n
 *             [Ability - Name: text]\n
 *             [Attack - Name [Cost] Damage: text]\n
 *             [Weakness: Fire ×2]\n
 *             [Resistance: Psychic -30]\n
 *             [Retreat cost: Colorless, Colorless]"
 *   Trainer: "Name: ...\nSupertype: Trainer\nSubtypes: Item\n..."
 *   Energy:  "Name: ...\nSupertype: Energy\nSubtypes: Basic\n..."
 */

const fs = require('fs');
const path = require('path');

const JSON_PATH = path.join(__dirname, '../BE/src/main/resources/card-certification/sv3pt5.json');
const OUT_PATH  = path.join(__dirname, '../BE/src/main/resources/db/migration/V40__seed_sv3pt5_complete_set.sql');

const raw  = JSON.parse(fs.readFileSync(JSON_PATH, 'utf-8'));
const cards = raw.cards;

// Cards already fully seeded in V23 — skip detail tables for these to avoid duplicates
// (base cards table uses ON CONFLICT (id) DO NOTHING, so it's safe)
const V23_SEEDED = new Set([
  'sv3pt5-13','sv3pt5-32','sv3pt5-43','sv3pt5-48','sv3pt5-50',
  'sv3pt5-63','sv3pt5-72','sv3pt5-86','sv3pt5-92','sv3pt5-96',
  'sv3pt5-116','sv3pt5-147','sv3pt5-207',
]);
const newCards = cards.filter(c => !V23_SEEDED.has(c.cardId));

// SQL escape single quotes
const esc = s => (s ?? '').replace(/'/g, "''");

// Rarity inference from card number + name (sv3pt5 / 151 patterns)
// Real rarity requires API data; we infer best-effort to keep the UI useful
function inferRarity(cardId, name) {
  const num = parseInt(cardId.split('-')[1], 10);
  if (num > 165) return 'Rare'; // secret rares / full arts
  if (name.endsWith(' ex') || name.includes('-EX')) return 'Double Rare';
  // 151 set approximate distribution (cards 1-165 are main set)
  // Odd numbers tend to be Basic (Commons); evolutionaries Uncommon; ex = Double Rare
  // This is a rough heuristic — good enough for UI tier coloring
  if (num >= 150) return 'Uncommon';
  return 'Common';
}

// Parse printedText into structured data
function parsePrintedText(pt) {
  const lines = pt.split('\n').map(l => l.trim()).filter(Boolean);
  const result = {
    supertype: 'Pokémon',
    subtypes: [],
    hp: null,
    evolvesFrom: null,
    attacks: [],     // {name, cost:[], damage, text}
    weakness: null,  // {type, amount}
    resistance: null,// {type, amount}
    retreatCost: [], // ['Colorless', ...]
    trainerSubtype: null,
    energySubtype: null,
  };

  for (const line of lines) {
    if (line.startsWith('Supertype: '))    { result.supertype = line.slice('Supertype: '.length); continue; }
    if (line.startsWith('Subtypes: '))     { result.subtypes = line.slice('Subtypes: '.length).split(',').map(s => s.trim()); continue; }
    if (line.startsWith('HP: '))           { result.hp = parseInt(line.slice('HP: '.length), 10); continue; }
    if (line.startsWith('Evolves from: ')) { result.evolvesFrom = line.slice('Evolves from: '.length); continue; }
    if (line.startsWith('Weakness: '))     {
      const wParts = line.slice('Weakness: '.length).trim().split(' ');
      result.weakness = { type: wParts[0], amount: wParts[1] ?? '×2' };
      continue;
    }
    if (line.startsWith('Resistance: '))   {
      const rParts = line.slice('Resistance: '.length).trim().split(' ');
      result.resistance = { type: rParts[0], amount: rParts[1] ?? '-30' };
      continue;
    }
    if (line.startsWith('Retreat cost: ')) {
      result.retreatCost = line.slice('Retreat cost: '.length).split(',').map(s => s.trim()).filter(Boolean);
      continue;
    }

    // Attack line: "Attack - Name [Cost1, Cost2] Damage: text" or "Attack - Name [Cost1] Damage"
    const attackMatch = line.match(/^Attack - (.+?)\[([^\]]*)\]\s*(\d+[+×]?)?(?::\s*(.+))?$/);
    if (attackMatch) {
      const [, name, costRaw, damage, text] = attackMatch;
      const cost = costRaw.split(',').map(c => c.trim()).filter(Boolean);
      result.attacks.push({
        name: name.trim(),
        cost,
        damage: damage ? damage.trim() : '0',
        text: text ? text.trim() : null,
      });
      continue;
    }

    // Ability line: skip (not stored in this schema)
    if (line.startsWith('Ability - ')) continue;
    if (line.startsWith('Poke-POWER') || line.startsWith('Poke-BODY')) continue;
    if (line.startsWith('Rule:')) continue;
  }

  // Determine trainer/energy subtype
  if (result.supertype === 'Trainer') {
    result.trainerSubtype = result.subtypes[0] ?? 'Item';
  }
  if (result.supertype === 'Energy') {
    result.energySubtype = result.subtypes[0] ?? 'Basic';
  }

  return result;
}

// Derive energy type from Pokémon's type (for attack cost labels)
// Not needed here but kept for clarity

// Build SQL
const lines = [];
lines.push('-- V40: Seed complete sv3pt5 (151) set — all 207 cards from certification manifest');
lines.push('-- Generated by scripts/gen_sv3pt5_migration.js');
lines.push('-- Source: BE/src/main/resources/card-certification/sv3pt5.json');
lines.push('-- ON CONFLICT DO NOTHING handles the 13 cards already in V23.');
lines.push('');

// ── 1. cards table ──────────────────────────────────────────────────────────
lines.push('-- ============================================================');
lines.push('-- 1. BASE cards table (207 rows)');
lines.push('-- ============================================================');
lines.push("INSERT INTO cards (id, name, supertype, rarity, set_name, set_code, artist, image_url) VALUES");
const cardRows = cards.map(c => {
  const parsed  = parsePrintedText(c.source.printedText);
  const rarity  = inferRarity(c.cardId, c.name);
  const imgUrl  = c.source.imageUrl;
  return `('${esc(c.cardId)}', '${esc(c.name)}', '${esc(parsed.supertype)}', '${esc(rarity)}', '151', 'sv3pt5', NULL, '${esc(imgUrl)}')`;
});
lines.push(cardRows.join(',\n') + '\nON CONFLICT (id) DO NOTHING;');
lines.push('');

// ── 2. Subtype tables ───────────────────────────────────────────────────────
// Use newCards (excludes V23) for detail tables; full cards for base table
const pokemonCards  = newCards.filter(c => parsePrintedText(c.source.printedText).supertype === 'Pokémon');
const trainerCards  = newCards.filter(c => parsePrintedText(c.source.printedText).supertype === 'Trainer');
const energyCards   = newCards.filter(c => parsePrintedText(c.source.printedText).supertype === 'Energy');

if (pokemonCards.length) {
  lines.push('-- ============================================================');
  lines.push(`-- 2. POKEMON_CARDS (${pokemonCards.length} rows)`);
  lines.push('-- ============================================================');
  lines.push("INSERT INTO pokemon_cards (id, hp, evolves_from) VALUES");
  const rows = pokemonCards.map(c => {
    const p = parsePrintedText(c.source.printedText);
    const hp = p.hp ?? 'NULL';
    const ef = p.evolvesFrom ? `'${esc(p.evolvesFrom)}'` : 'NULL';
    return `('${esc(c.cardId)}', ${hp}, ${ef})`;
  });
  lines.push(rows.join(',\n') + '\nON CONFLICT (id) DO NOTHING;');
  lines.push('');
}

if (trainerCards.length) {
  lines.push('-- ============================================================');
  lines.push(`-- 2b. TRAINER_CARDS (${trainerCards.length} rows)`);
  lines.push('-- ============================================================');
  lines.push("INSERT INTO trainer_cards (id) VALUES");
  const rows = trainerCards.map(c => `('${esc(c.cardId)}')`);
  lines.push(rows.join(',\n') + '\nON CONFLICT (id) DO NOTHING;');
  lines.push('');
}

if (energyCards.length) {
  lines.push('-- ============================================================');
  lines.push(`-- 2c. ENERGY_CARDS (${energyCards.length} rows)`);
  lines.push('-- ============================================================');
  lines.push("INSERT INTO energy_cards (id) VALUES");
  lines.push(energyCards.map(c => `('${esc(c.cardId)}')`).join(',\n') + '\nON CONFLICT (id) DO NOTHING;');
  lines.push('');
}

// ── 3. Types ────────────────────────────────────────────────────────────────
// Types are not in printedText! They come from the API. We derive a best-effort
// mapping from the Pokémon's weakness (opposite) or name for known ones.
// For now we skip types — they can be populated by the sync when API is available.

// ── 4. Subtypes ─────────────────────────────────────────────────────────────
const pokemonWithSubtypes = pokemonCards.map(c => ({
  id: c.cardId,
  subtypes: parsePrintedText(c.source.printedText).subtypes,
})).filter(x => x.subtypes.length > 0);

if (pokemonWithSubtypes.length) {
  lines.push('-- ============================================================');
  lines.push('-- 4. POKEMON_SUBTYPES');
  lines.push('-- ============================================================');
  lines.push("INSERT INTO pokemon_subtypes (pokemon_id, subtype) VALUES");
  const rows = [];
  pokemonWithSubtypes.forEach(({ id, subtypes }) => {
    subtypes.forEach(s => rows.push(`('${esc(id)}', '${esc(s)}')`));
  });
  lines.push(rows.join(',\n') + '\nON CONFLICT DO NOTHING;');
  lines.push('');
}

// ── 5. Weaknesses ───────────────────────────────────────────────────────────
const withWeakness = pokemonCards.filter(c => parsePrintedText(c.source.printedText).weakness);
if (withWeakness.length) {
  lines.push('-- ============================================================');
  lines.push('-- 5. WEAKNESSES');
  lines.push('-- ============================================================');
  lines.push("INSERT INTO pokemon_weaknesses (pokemon_id, type, amount) VALUES");
  const rows = withWeakness.map(c => {
    const w = parsePrintedText(c.source.printedText).weakness;
    return `('${esc(c.cardId)}', '${esc(w.type)}', '${esc(w.amount)}')`;
  });
  lines.push(rows.join(',\n') + '\nON CONFLICT DO NOTHING;');
  lines.push('');
}

// ── 6. Resistances ──────────────────────────────────────────────────────────
const withResistance = pokemonCards.filter(c => parsePrintedText(c.source.printedText).resistance);
if (withResistance.length) {
  lines.push('-- ============================================================');
  lines.push('-- 6. RESISTANCES');
  lines.push('-- ============================================================');
  lines.push("INSERT INTO pokemon_resistances (pokemon_id, type, amount) VALUES");
  const rows = withResistance.map(c => {
    const r = parsePrintedText(c.source.printedText).resistance;
    return `('${esc(c.cardId)}', '${esc(r.type)}', '${esc(r.amount)}')`;
  });
  lines.push(rows.join(',\n') + '\nON CONFLICT DO NOTHING;');
  lines.push('');
}

// ── 7. Retreat costs ────────────────────────────────────────────────────────
const withRetreat = pokemonCards.filter(c => parsePrintedText(c.source.printedText).retreatCost.length > 0);
if (withRetreat.length) {
  lines.push('-- ============================================================');
  lines.push('-- 7. RETREAT COSTS');
  lines.push('-- ============================================================');
  lines.push("INSERT INTO pokemon_retreat_costs (pokemon_id, cost) VALUES");
  const rows = [];
  withRetreat.forEach(c => {
    parsePrintedText(c.source.printedText).retreatCost.forEach(cost => {
      rows.push(`('${esc(c.cardId)}', '${esc(cost)}')`);
    });
  });
  lines.push(rows.join(',\n') + '\nON CONFLICT DO NOTHING;');
  lines.push('');
}

// ── 8. Attacks ──────────────────────────────────────────────────────────────
// Attacks use a serial PK so we insert and reference back by (pokemon_id, name)
const cardsWithAttacks = pokemonCards.filter(c => parsePrintedText(c.source.printedText).attacks.length > 0);
if (cardsWithAttacks.length) {
  lines.push('-- ============================================================');
  lines.push('-- 8. ATTACKS (attacks has no UNIQUE constraint — use WHERE NOT EXISTS)');
  lines.push('-- ============================================================');
  cardsWithAttacks.forEach(c => {
    parsePrintedText(c.source.printedText).attacks.forEach(a => {
      const txt = a.text ? `'${esc(a.text)}'` : 'NULL';
      lines.push(`INSERT INTO attacks (name, damage, text, pokemon_id)`);
      lines.push(`SELECT '${esc(a.name)}', '${esc(a.damage)}', ${txt}, '${esc(c.cardId)}'`);
      lines.push(`WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = '${esc(c.cardId)}' AND name = '${esc(a.name)}');`);
    });
  });
  lines.push('');

  // ── 9. Attack costs ─────────────────────────────────────────────────────────
  lines.push('-- ============================================================');
  lines.push('-- 9. ATTACK COSTS');
  lines.push('-- ============================================================');
  cardsWithAttacks.forEach(c => {
    parsePrintedText(c.source.printedText).attacks.forEach(a => {
      if (!a.cost.length) return;
      const costVals = a.cost.map(cost => `('${esc(cost)}')`).join(', ');
      lines.push(`INSERT INTO attack_costs (attack_id, cost)`);
      lines.push(`SELECT a.id, c.cost FROM attacks a, (VALUES ${costVals}) AS c(cost)`);
      lines.push(`WHERE a.pokemon_id = '${esc(c.cardId)}' AND a.name = '${esc(a.name)}'`);
      lines.push(`  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);`);
      lines.push('');
    });
  });
}

// ── 10. Energy subtypes ─────────────────────────────────────────────────────
if (energyCards.length) {
  lines.push('-- ============================================================');
  lines.push('-- 10. ENERGY SUBTYPES');
  lines.push('-- ============================================================');
  lines.push("INSERT INTO energy_subtypes (energy_id, subtype) VALUES");
  const rows = energyCards.map(c => {
    const p = parsePrintedText(c.source.printedText);
    const st = p.subtypes[0] ?? 'Basic';
    return `('${esc(c.cardId)}', '${esc(st)}')`;
  });
  lines.push(rows.join(',\n') + '\nON CONFLICT DO NOTHING;');
  lines.push('');
}

// ── 11. Trainer subtypes ────────────────────────────────────────────────────
if (trainerCards.length) {
  lines.push('-- ============================================================');
  lines.push('-- 11. TRAINER SUBTYPES');
  lines.push('-- ============================================================');
  lines.push("INSERT INTO trainer_subtypes (trainer_id, subtype) VALUES");
  const rows = [];
  trainerCards.forEach(c => {
    parsePrintedText(c.source.printedText).subtypes.forEach(s => {
      rows.push(`('${esc(c.cardId)}', '${esc(s)}')`);
    });
  });
  if (rows.length) {
    lines.push(rows.join(',\n') + '\nON CONFLICT DO NOTHING;');
  }
  lines.push('');
}

fs.writeFileSync(OUT_PATH, lines.join('\n'), 'utf-8');

// Stats
const parsed = cards.map(c => parsePrintedText(c.source.printedText));
const pokemon = parsed.filter(p => p.supertype === 'Pokémon').length;
const trainer = parsed.filter(p => p.supertype === 'Trainer').length;
const energy  = parsed.filter(p => p.supertype === 'Energy').length;
const attacks = parsed.reduce((sum, p) => sum + p.attacks.length, 0);
console.log(`Generated: ${OUT_PATH}`);
console.log(`Cards: ${cards.length} total — ${pokemon} Pokémon, ${trainer} Trainer, ${energy} Energy`);
console.log(`Attacks: ${attacks}`);
