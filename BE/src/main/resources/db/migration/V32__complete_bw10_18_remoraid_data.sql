-- V27: Complete bw10-18 (Remoraid) — seeded by V10__seed_bw10_missing_cards.sql
-- as a stub: only the base `cards` row and a bare `pokemon_cards (id, hp,
-- evolves_from)` row, with no types/subtypes/weaknesses/retreat_costs/
-- attacks/attack_costs. This is the exact same V10-stub gap already found
-- and completed for 6 other candidates by V25 (and for bw10-32/bw10-47 by
-- V26/V24) — the live pokemontcg.io sync that normally fills these child
-- rows stays disabled in tests/CI (pokemon.tcg.sync.enabled=false).
--
-- Without this seed, bw10-18's registered "Bubble Beam" paralysis-on-heads
-- effect (OLA 0, commit b2c0220) can never be exercised end-to-end: there is
-- no `attacks` row for the registry's cardId#attackName lookup key to match
-- against at runtime. This blocks Batch 02 (Cluster A) certification.
--
-- The base `cards`/`pokemon_cards` rows seeded by V10 are already correct
-- (name 'Remoraid', hp 60, evolves_from NULL — matching printedText), so
-- only the missing child rows are inserted here; no UPDATE needed.
--
-- Source of truth for printed text: card-certification/bw10.json
-- (source.printedText, verbatim — single attack "Bubble Beam [Water, Water]
-- 20: Flip a coin. If heads, the Defending Pokémon is now Paralyzed.",
-- Weakness Lightning ×2, Retreat cost Colorless). The "type" field — absent
-- from printedText, same gap V25 documented — was sourced directly from
-- https://api.pokemontcg.io/v2/cards/bw10-18 (read-only audit lookup,
-- 2026-06-08; sync pipeline untouched): Remoraid is Water-type, consistent
-- with its [Water, Water] attack cost.

-- ============================================================
-- 1. POKEMON TYPES (1 row)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT 'bw10-18', 'Water'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-18');

-- ============================================================
-- 2. POKEMON SUBTYPES (1 row)
-- ============================================================
INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT 'bw10-18', 'Basic'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-18');

-- ============================================================
-- 3. WEAKNESSES (1 row)
-- ============================================================
INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT 'bw10-18', 'Lightning', '×2'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-18');

-- (No resistance — printedText prints no Resistance line for bw10-18.)

-- ============================================================
-- 4. RETREAT COSTS (1 row — Colorless)
-- ============================================================
INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-18', c.cost
FROM (VALUES ('Colorless')) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-18');

-- ============================================================
-- 5. ATTACKS (1 row)
-- ============================================================
INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Bubble Beam', '20', 'Flip a coin. If heads, the Defending Pokémon is now Paralyzed.', 'bw10-18'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-18' AND name = 'Bubble Beam');

-- ============================================================
-- 6. ATTACK COSTS (2 rows — Water, Water)
-- ============================================================
INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Water'), ('Water')) AS c(cost)
WHERE a.pokemon_id = 'bw10-18' AND a.name = 'Bubble Beam'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);
