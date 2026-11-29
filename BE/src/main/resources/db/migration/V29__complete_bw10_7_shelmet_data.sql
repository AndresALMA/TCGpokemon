-- V29: Complete bw10-7 (Shelmet) — seeded by V10__seed_bw10_missing_cards.sql
-- as a stub: only the base `cards` row (name 'Shelmet', rarity 'Common',
-- artist 'Sumiyoshi Kizuki' — matching the live API, so the identity is
-- correct) and a bare `pokemon_cards (id, hp, evolves_from)` row, with no
-- types/subtypes/weaknesses/retreat_costs/attacks/attack_costs. Same V10-stub
-- gap class already found and completed for 6 Batch-01 candidates (V25),
-- bw10-32/bw10-47 (V26/V24), bw10-18 (V27), and 10 Batch-02 candidates (V28)
-- — this card was simply missed from V28's audit pass (its registry entry
-- was tucked among the Cluster A "Yawn" registrations but the card itself
-- was not in the 15-card stub-gap list compiled at the time).
--
-- Without this seed, bw10-7's registered "Yawn" sleep-on-use effect (OLA 0,
-- commit b2c0220) can never be exercised end-to-end: there is no `attacks`
-- row for the registry's cardId#attackName lookup key to match against at
-- runtime. This blocks Batch 02 (Cluster A) certification.
--
-- Source of truth for printed text: card-certification/bw10.json
-- (source.printedText, verbatim — two attacks "Yawn [Colorless]: The
-- Defending Pokémon is now Asleep." and "Ram [Grass, Colorless] 20",
-- Weakness Fire ×2, Retreat cost Colorless ×3). The "type" field — absent
-- from printedText, same gap V25/V28 documented — was sourced directly from
-- https://api.pokemontcg.io/v2/cards/bw10-7 (read-only audit lookup,
-- 2026-06-08; sync pipeline untouched): Shelmet is Grass-type, consistent
-- with its [Grass, Colorless] "Ram" attack cost.

-- ============================================================
-- 1. POKEMON TYPES (1 row)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT 'bw10-7', 'Grass'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-7');

-- ============================================================
-- 2. POKEMON SUBTYPES (1 row)
-- ============================================================
INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT 'bw10-7', 'Basic'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-7');

-- ============================================================
-- 3. WEAKNESSES (1 row)
-- ============================================================
INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT 'bw10-7', 'Fire', '×2'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-7');

-- (No resistance — printedText prints no Resistance line for bw10-7.)

-- ============================================================
-- 4. RETREAT COSTS (3 rows — Colorless, Colorless, Colorless)
-- ============================================================
INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-7', c.cost
FROM (VALUES ('Colorless'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-7');

-- ============================================================
-- 5. ATTACKS (2 rows)
-- ============================================================
INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT v.name, v.damage, v.text, 'bw10-7'
FROM (VALUES
    ('Yawn', NULL, 'The Defending Pokémon is now Asleep.'),
    ('Ram',  '20', NULL)
) AS v(name, damage, text)
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-7' AND name = v.name);

-- ============================================================
-- 6. ATTACK COSTS (3 rows — Yawn: Colorless; Ram: Grass, Colorless)
-- ============================================================
INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-7' AND a.name = 'Yawn'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Grass'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-7' AND a.name = 'Ram'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);
