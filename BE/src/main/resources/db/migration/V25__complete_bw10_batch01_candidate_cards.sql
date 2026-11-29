-- V25: Complete the catalog data for the 6 Batch 01 bw10 candidates that
-- V10__seed_bw10_missing_cards.sql only seeded as stubs (base `cards` row +
-- `pokemon_cards (id, hp, evolves_from)`, with no types/subtypes/weaknesses/
-- resistances/retreat_costs/attacks/attack_costs). Those child rows are
-- normally completed by the live pokemontcg.io sync, which stays disabled in
-- tests/CI (pokemon.tcg.sync.enabled=false) — the same gap already found and
-- fixed for sv3pt5 in V23. Without this seed, Task 1 (data-integrity
-- evidence, docs/superpowers/plans/2026-06-07-batch-01-minimum-playable-core.md)
-- cannot assert these 6 cards' types/weaknesses/retreat/attacks.
--
-- Affected cards: bw10-6 (Karrablast), bw10-25 (Snover), bw10-31 (Tynamo),
-- bw10-45 (Golett), bw10-62 (Bagon), bw10-72 (Porygon).
--
-- Source of truth for printed text: BE/src/main/resources/card-certification/bw10.json
-- (source.printedText, verbatim). The "type" field — absent from printedText —
-- was sourced directly from https://api.pokemontcg.io/v2/cards/{id} on 2026-06-07
-- (read-only audit lookup, sync pipeline untouched).

-- ============================================================
-- 1. POKEMON TYPES (6 rows)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type
FROM (VALUES
    ('bw10-6',  'Grass'),
    ('bw10-25', 'Water'),
    ('bw10-31', 'Lightning'),
    ('bw10-45', 'Psychic'),
    ('bw10-62', 'Dragon'),
    ('bw10-72', 'Colorless')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = v.pokemon_id);

-- ============================================================
-- 2. POKEMON SUBTYPES (6 rows — all Basic)
-- ============================================================
INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, 'Basic'
FROM (VALUES ('bw10-6'), ('bw10-25'), ('bw10-31'), ('bw10-45'), ('bw10-62'), ('bw10-72')) AS v(pokemon_id)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = v.pokemon_id);

-- ============================================================
-- 3. WEAKNESSES (6 rows)
-- ============================================================
INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount
FROM (VALUES
    ('bw10-6',  'Fire',     '×2'),
    ('bw10-25', 'Metal',    '×2'),
    ('bw10-31', 'Fighting', '×2'),
    ('bw10-45', 'Darkness', '×2'),
    ('bw10-62', 'Dragon',   '×2'),
    ('bw10-72', 'Fighting', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = v.pokemon_id);

-- (No resistances — none of these 6 print a Resistance line, confirmed via
-- both card-certification/bw10.json printedText and the live API.)

-- ============================================================
-- 4. RETREAT COSTS (8 rows — Snover and Golett print multi-cost retreats)
-- ============================================================
INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT v.pokemon_id, v.cost
FROM (VALUES
    ('bw10-6',  'Colorless'),
    ('bw10-25', 'Colorless'),
    ('bw10-25', 'Colorless'),
    ('bw10-31', 'Colorless'),
    ('bw10-45', 'Colorless'),
    ('bw10-45', 'Colorless'),
    ('bw10-45', 'Colorless'),
    ('bw10-62', 'Colorless'),
    ('bw10-72', 'Colorless')
) AS v(pokemon_id, cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = v.pokemon_id);

-- ============================================================
-- 5. ATTACKS (9 rows — fixed-damage only, no effect text)
-- ============================================================
INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT v.name, v.damage, NULL, v.pokemon_id
FROM (VALUES
    ('Peck',         '20', 'bw10-6'),
    ('Beat',         '20', 'bw10-25'),
    ('Razor Leaf',   '40', 'bw10-25'),
    ('Razor Fin',    '20', 'bw10-31'),
    ('Beat',         '10', 'bw10-45'),
    ('Mega Punch',   '50', 'bw10-45'),
    ('Headbutt',     '10', 'bw10-62'),
    ('Dragon Claw',  '20', 'bw10-62'),
    ('Tackle',       '10', 'bw10-72')
) AS v(name, damage, pokemon_id)
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = v.pokemon_id AND name = v.name);

-- ============================================================
-- 6. ATTACK COSTS — looked up by (pokemon_id, attack name) since this
--    migration only just inserted these attacks (ids are fresh/unique here).
-- ============================================================
INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-6' AND a.name = 'Peck'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-25' AND a.name = 'Beat'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Grass'), ('Grass'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-25' AND a.name = 'Razor Leaf'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Lightning')) AS c(cost)
WHERE a.pokemon_id = 'bw10-31' AND a.name = 'Razor Fin'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-45' AND a.name = 'Beat'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Psychic'), ('Psychic'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-45' AND a.name = 'Mega Punch'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-62' AND a.name = 'Headbutt'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Fire'), ('Water')) AS c(cost)
WHERE a.pokemon_id = 'bw10-62' AND a.name = 'Dragon Claw'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-72' AND a.name = 'Tackle'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);
