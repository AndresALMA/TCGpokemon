-- V23: Seed the 19 sv3pt5 (Scarlet & Violet 151) Batch 01 candidate Pokémon
-- plus Basic Psychic Energy (sv3pt5-207) — REAL API data from pokemontcg.io.
--
-- These 20 entries are the sv3pt5 share of the 39-card "minimum playable
-- core" named in docs/superpowers/plans/2026-06-07-batch-01-minimum-playable-core.md.
-- Without this seed, the local catalog has no sv3pt5 rows (no prior migration
-- seeded this set and external sync stays disabled in tests/CI), which would
-- make Task 1 (data-integrity evidence) impossible to satisfy for these cards.
--
-- Source of truth for printed text: BE/src/main/resources/card-certification/sv3pt5.json
-- (source.printedText, verbatim). The "type" field — absent from printedText —
-- was sourced directly from https://api.pokemontcg.io/v2/cards/{id} on 2026-06-07
-- (read-only audit lookup, sync pipeline untouched).

-- ============================================================
-- 1. BASE cards table (20 rows)
-- ============================================================
INSERT INTO cards (id, name, supertype, rarity, set_name, set_code, artist, image_url) VALUES
('sv3pt5-13',  'Weedle',               'Pokémon', 'Common',     '151', 'sv3pt5', 'nisimono',          'https://images.pokemontcg.io/sv3pt5/13_hires.png'),
('sv3pt5-32',  'Nidoran ♂',            'Pokémon', 'Common',     '151', 'sv3pt5', 'Shiburingaru',      'https://images.pokemontcg.io/sv3pt5/32_hires.png'),
('sv3pt5-43',  'Oddish',               'Pokémon', 'Common',     '151', 'sv3pt5', 'Sekio',             'https://images.pokemontcg.io/sv3pt5/43_hires.png'),
('sv3pt5-48',  'Venonat',              'Pokémon', 'Common',     '151', 'sv3pt5', 'Kagemaru Himeno',   'https://images.pokemontcg.io/sv3pt5/48_hires.png'),
('sv3pt5-50',  'Diglett',              'Pokémon', 'Common',     '151', 'sv3pt5', 'Miki Tanaka',       'https://images.pokemontcg.io/sv3pt5/50_hires.png'),
('sv3pt5-63',  'Abra',                 'Pokémon', 'Common',     '151', 'sv3pt5', 'Mitsuhiro Arita',   'https://images.pokemontcg.io/sv3pt5/63_hires.png'),
('sv3pt5-72',  'Tentacool',            'Pokémon', 'Common',     '151', 'sv3pt5', 'miki kudo',         'https://images.pokemontcg.io/sv3pt5/72_hires.png'),
('sv3pt5-86',  'Seel',                 'Pokémon', 'Common',     '151', 'sv3pt5', 'aoki',              'https://images.pokemontcg.io/sv3pt5/86_hires.png'),
('sv3pt5-92',  'Gastly',               'Pokémon', 'Common',     '151', 'sv3pt5', 'Tomokazu Komiya',   'https://images.pokemontcg.io/sv3pt5/92_hires.png'),
('sv3pt5-96',  'Drowzee',              'Pokémon', 'Common',     '151', 'sv3pt5', 'Mousho',            'https://images.pokemontcg.io/sv3pt5/96_hires.png'),
('sv3pt5-116', 'Horsea',               'Pokémon', 'Common',     '151', 'sv3pt5', 'aspara',            'https://images.pokemontcg.io/sv3pt5/116_hires.png'),
('sv3pt5-147', 'Dratini',              'Pokémon', 'Common',     '151', 'sv3pt5', 'Sanosuke Sakuma',   'https://images.pokemontcg.io/sv3pt5/147_hires.png'),
('sv3pt5-207', 'Basic Psychic Energy', 'Energy',  'Hyper Rare', '151', 'sv3pt5', NULL,                'https://images.pokemontcg.io/sv3pt5/207_hires.png')
ON CONFLICT (id) DO NOTHING;

-- ============================================================
-- 2. POKEMON_CARDS (12 rows — all Basic, evolves_from = NULL)
-- ============================================================
INSERT INTO pokemon_cards (id, hp, evolves_from) VALUES
('sv3pt5-13',  50, NULL),
('sv3pt5-32',  60, NULL),
('sv3pt5-43',  60, NULL),
('sv3pt5-48',  70, NULL),
('sv3pt5-50',  50, NULL),
('sv3pt5-63',  50, NULL),
('sv3pt5-72',  60, NULL),
('sv3pt5-86',  80, NULL),
('sv3pt5-92',  50, NULL),
('sv3pt5-96',  80, NULL),
('sv3pt5-116', 60, NULL),
('sv3pt5-147', 60, NULL)
ON CONFLICT (id) DO NOTHING;

INSERT INTO energy_cards (id) VALUES ('sv3pt5-207') ON CONFLICT (id) DO NOTHING;

-- ============================================================
-- 3. POKEMON TYPES (12 rows — sourced from api.pokemontcg.io, 2026-06-07)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type) VALUES
('sv3pt5-13',  'Grass'),
('sv3pt5-32',  'Darkness'),
('sv3pt5-43',  'Grass'),
('sv3pt5-48',  'Grass'),
('sv3pt5-50',  'Fighting'),
('sv3pt5-63',  'Psychic'),
('sv3pt5-72',  'Water'),
('sv3pt5-86',  'Water'),
('sv3pt5-92',  'Psychic'),
('sv3pt5-96',  'Psychic'),
('sv3pt5-116', 'Water'),
('sv3pt5-147', 'Dragon')
ON CONFLICT DO NOTHING;

-- ============================================================
-- 4. POKEMON SUBTYPES (12 rows — all Basic)
-- ============================================================
INSERT INTO pokemon_subtypes (pokemon_id, subtype) VALUES
('sv3pt5-13',  'Basic'),
('sv3pt5-32',  'Basic'),
('sv3pt5-43',  'Basic'),
('sv3pt5-48',  'Basic'),
('sv3pt5-50',  'Basic'),
('sv3pt5-63',  'Basic'),
('sv3pt5-72',  'Basic'),
('sv3pt5-86',  'Basic'),
('sv3pt5-92',  'Basic'),
('sv3pt5-96',  'Basic'),
('sv3pt5-116', 'Basic'),
('sv3pt5-147', 'Basic')
ON CONFLICT DO NOTHING;

-- ============================================================
-- 5. WEAKNESSES (11 rows — Dratini sv3pt5-147 prints no Weakness line)
-- ============================================================
INSERT INTO pokemon_weaknesses (pokemon_id, type, amount) VALUES
('sv3pt5-13',  'Fire',      '×2'),
('sv3pt5-32',  'Fighting',  '×2'),
('sv3pt5-43',  'Fire',      '×2'),
('sv3pt5-48',  'Fire',      '×2'),
('sv3pt5-50',  'Grass',     '×2'),
('sv3pt5-63',  'Darkness',  '×2'),
('sv3pt5-72',  'Lightning', '×2'),
('sv3pt5-86',  'Lightning', '×2'),
('sv3pt5-92',  'Darkness',  '×2'),
('sv3pt5-96',  'Darkness',  '×2'),
('sv3pt5-116', 'Lightning', '×2')
ON CONFLICT DO NOTHING;

-- ============================================================
-- 6. RESISTANCES (3 rows — Abra, Gastly, Drowzee print Fighting -30)
-- ============================================================
INSERT INTO pokemon_resistances (pokemon_id, type, amount) VALUES
('sv3pt5-63', 'Fighting', '-30'),
('sv3pt5-92', 'Fighting', '-30'),
('sv3pt5-96', 'Fighting', '-30')
ON CONFLICT DO NOTHING;

-- ============================================================
-- 7. RETREAT COSTS (15 rows — Venonat/Seel/Drowzee print Colorless, Colorless)
-- ============================================================
INSERT INTO pokemon_retreat_costs (pokemon_id, cost) VALUES
('sv3pt5-13',  'Colorless'),
('sv3pt5-32',  'Colorless'),
('sv3pt5-43',  'Colorless'),
('sv3pt5-48',  'Colorless'),
('sv3pt5-48',  'Colorless'),
('sv3pt5-50',  'Colorless'),
('sv3pt5-63',  'Colorless'),
('sv3pt5-72',  'Colorless'),
('sv3pt5-86',  'Colorless'),
('sv3pt5-86',  'Colorless'),
('sv3pt5-92',  'Colorless'),
('sv3pt5-96',  'Colorless'),
('sv3pt5-96',  'Colorless'),
('sv3pt5-116', 'Colorless'),
('sv3pt5-147', 'Colorless')
ON CONFLICT DO NOTHING;

-- ============================================================
-- 8. ATTACKS (18 rows — fixed-damage only, no effect text)
-- ============================================================
INSERT INTO attacks (name, damage, text, pokemon_id) VALUES
('Ram',               '10', NULL, 'sv3pt5-13'),
('Bug Bite',          '20', NULL, 'sv3pt5-13'),
('Horn Attack',       '20', NULL, 'sv3pt5-32'),
('Razor Leaf',        '20', NULL, 'sv3pt5-43'),
('Gnaw',              '10', NULL, 'sv3pt5-48'),
('Beam',              '40', NULL, 'sv3pt5-48'),
('Headbutt Bounce',   '10', NULL, 'sv3pt5-50'),
('Mud-Slap',          '30', NULL, 'sv3pt5-50'),
('Psyshot',           '20', NULL, 'sv3pt5-63'),
('Tingle',            '10', NULL, 'sv3pt5-72'),
('Watering',          '20', NULL, 'sv3pt5-72'),
('Chilly',            '20', NULL, 'sv3pt5-86'),
('Suffocating Gas',   '20', NULL, 'sv3pt5-92'),
('Zen Headbutt',      '30', NULL, 'sv3pt5-96'),
('Rain Splash',       '10', NULL, 'sv3pt5-116'),
('Sharp Fin',         '40', NULL, 'sv3pt5-116'),
('Beat',              '10', NULL, 'sv3pt5-147'),
('Draconic Whip',     '40', NULL, 'sv3pt5-147')
ON CONFLICT DO NOTHING;

-- ============================================================
-- 9. ATTACK COSTS — looked up by (pokemon_id, attack name) since this
--    migration only just inserted these attacks (ids are fresh/unique here).
-- ============================================================
INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Grass')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-13' AND a.name = 'Ram'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-13' AND a.name = 'Bug Bite'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Darkness')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-32' AND a.name = 'Horn Attack'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-43' AND a.name = 'Razor Leaf'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-48' AND a.name = 'Gnaw'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Grass'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-48' AND a.name = 'Beam'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Fighting')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-50' AND a.name = 'Headbutt Bounce'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Fighting'), ('Fighting')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-50' AND a.name = 'Mud-Slap'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Psychic')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-63' AND a.name = 'Psyshot'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Water')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-72' AND a.name = 'Tingle'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-72' AND a.name = 'Watering'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Water')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-86' AND a.name = 'Chilly'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Psychic')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-92' AND a.name = 'Suffocating Gas'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Psychic'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-96' AND a.name = 'Zen Headbutt'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Water')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-116' AND a.name = 'Rain Splash'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Water'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-116' AND a.name = 'Sharp Fin'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Water')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-147' AND a.name = 'Beat'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Water'), ('Lightning')) AS c(cost)
WHERE a.pokemon_id = 'sv3pt5-147' AND a.name = 'Draconic Whip'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- 10. ENERGY SUBTYPES (1 row)
-- ============================================================
INSERT INTO energy_subtypes (energy_id, subtype) VALUES
('sv3pt5-207', 'Basic')
ON CONFLICT DO NOTHING;
