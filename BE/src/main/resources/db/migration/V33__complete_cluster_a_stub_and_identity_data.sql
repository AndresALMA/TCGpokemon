-- V28: Complete catalog data for the 15 Cluster A / B bw10 cards discovered
-- during Batch 02 reconciliation (docs/superpowers/plans/2026-06-08-batch-02-
-- ola-reconciliation.md) to have effects registered against attack names that
-- are never seeded by any prior migration — they silently depend on the live
-- pokemontcg.io sync, which stays disabled in tests/CI
-- (pokemon.tcg.sync.enabled=false). Without this seed, none of these 15
-- cards' OLA 0/1 effects can be exercised end-to-end, blocking Batch 02
-- certification for all of Cluster A plus bw10-61.
--
-- Two distinct gap classes, consolidated into one migration per user decision
-- (token-budget goal — "patch don't fragment", see plan doc):
--
-- (A) WRONG IDENTITY (5 cards) — V6__seed_bw10_complete_set.sql seeded these
--     ids with completely wrong placeholder names/rarities/artists (the same
--     "Zapdos/Ninetales-class" bug already fixed by V24/V26):
--       bw10-15 'Wailord'   -> Wartortle   bw10-21 'Milotic'  -> Snorunt
--       bw10-57 'Meowstic'  -> Aron        bw10-63 'Alakazam' -> Shelgon
--       bw10-73 'Aurorus'   -> Porygon2
--     These need full UPDATE (cards + pokemon_cards) + child-row INSERTs,
--     following the V24/V26 pattern.
--
-- (B) CORRECT-IDENTITY STUBS (10 cards) — V10__seed_bw10_missing_cards.sql
--     seeded only `cards` + `pokemon_cards (id, hp, evolves_from)` with no
--     child rows (same gap class as V25/V27):
--       bw10-12 Larvesta, bw10-14 Squirtle, bw10-30 Kyurem-EX, bw10-39 Munna,
--       bw10-43 Duosion, bw10-55 Houndour, bw10-58 Lairon, bw10-61 Escavalier,
--       bw10-68 Fraxure, bw10-75 Teddiursa.
--     These need only child-row INSERTs, following the V25/V27 pattern.
--
-- Source of truth for printed text (name/hp/evolves_from/subtypes/weaknesses/
-- resistances/retreat/attacks/attack_costs): card-certification/bw10.json
-- (source.printedText, verbatim). Fields absent from printedText — "type"
-- (all 15 cards) and "rarity"/"artist" (the 5 identity-correction cards only,
-- needed for the `UPDATE cards SET name=, rarity=, artist=` statements) — were
-- sourced directly from https://api.pokemontcg.io/v2/cards/{id} (read-only
-- audit lookup, 2026-06-08; sync pipeline untouched), the exact convention
-- established by V24/V25/V26/V27.

-- ============================================================
-- PART A — WRONG-IDENTITY CARDS: correct base rows (5 cards)
-- ============================================================

-- bw10-15: 'Wailord' (Rare Holo, Shin Nagasawa) -> Wartortle (Uncommon, Akira Komayama)
UPDATE cards SET name = 'Wartortle', rarity = 'Uncommon', artist = 'Akira Komayama' WHERE id = 'bw10-15';
UPDATE pokemon_cards SET hp = 80, evolves_from = 'Squirtle' WHERE id = 'bw10-15';

-- bw10-21: 'Milotic' (Rare, Atsushi Hashimoto) -> Snorunt (Common, Kyoko Umemoto)
UPDATE cards SET name = 'Snorunt', rarity = 'Common', artist = 'Kyoko Umemoto' WHERE id = 'bw10-21';
UPDATE pokemon_cards SET hp = 60, evolves_from = NULL WHERE id = 'bw10-21';

-- bw10-57: 'Meowstic' (Rare Holo, Shin Nagasawa) -> Aron (Common, Shigenori Negishi)
UPDATE cards SET name = 'Aron', rarity = 'Common', artist = 'Shigenori Negishi' WHERE id = 'bw10-57';
UPDATE pokemon_cards SET hp = 60, evolves_from = NULL WHERE id = 'bw10-57';

-- bw10-63: 'Alakazam' (Rare Holo, Shin Nagasawa) -> Shelgon (Uncommon, Akira Komayama)
UPDATE cards SET name = 'Shelgon', rarity = 'Uncommon', artist = 'Akira Komayama' WHERE id = 'bw10-63';
UPDATE pokemon_cards SET hp = 80, evolves_from = 'Bagon' WHERE id = 'bw10-63';

-- bw10-73: 'Aurorus' (Rare Holo, Shin Nagasawa) -> Porygon2 (Uncommon, HiRON)
UPDATE cards SET name = 'Porygon2', rarity = 'Uncommon', artist = 'HiRON' WHERE id = 'bw10-73';
UPDATE pokemon_cards SET hp = 80, evolves_from = 'Porygon' WHERE id = 'bw10-73';

-- ============================================================
-- 1. POKEMON TYPES (15 rows)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type
FROM (VALUES
    ('bw10-15', 'Water'),
    ('bw10-21', 'Water'),
    ('bw10-57', 'Metal'),
    ('bw10-63', 'Dragon'),
    ('bw10-73', 'Colorless'),
    ('bw10-12', 'Fire'),
    ('bw10-14', 'Water'),
    ('bw10-30', 'Water'),
    ('bw10-39', 'Psychic'),
    ('bw10-43', 'Psychic'),
    ('bw10-55', 'Darkness'),
    ('bw10-58', 'Metal'),
    ('bw10-61', 'Metal'),
    ('bw10-68', 'Dragon'),
    ('bw10-75', 'Colorless')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = v.pokemon_id);

-- ============================================================
-- 2. POKEMON SUBTYPES (16 rows — bw10-30 prints "Basic, EX")
-- ============================================================
INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype
FROM (VALUES
    ('bw10-15', 'Stage 1'),
    ('bw10-21', 'Basic'),
    ('bw10-57', 'Basic'),
    ('bw10-63', 'Stage 1'),
    ('bw10-73', 'Stage 1'),
    ('bw10-12', 'Basic'),
    ('bw10-14', 'Basic'),
    ('bw10-30', 'Basic'),
    ('bw10-30', 'EX'),
    ('bw10-39', 'Basic'),
    ('bw10-43', 'Stage 1'),
    ('bw10-55', 'Basic'),
    ('bw10-58', 'Stage 1'),
    ('bw10-61', 'Stage 1'),
    ('bw10-68', 'Stage 1'),
    ('bw10-75', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = v.pokemon_id);

-- ============================================================
-- 3. WEAKNESSES (15 rows)
-- ============================================================
INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount
FROM (VALUES
    ('bw10-15', 'Grass',    '×2'),
    ('bw10-21', 'Metal',    '×2'),
    ('bw10-57', 'Fire',     '×2'),
    ('bw10-63', 'Dragon',   '×2'),
    ('bw10-73', 'Fighting', '×2'),
    ('bw10-12', 'Water',    '×2'),
    ('bw10-14', 'Grass',    '×2'),
    ('bw10-30', 'Metal',    '×2'),
    ('bw10-39', 'Psychic',  '×2'),
    ('bw10-43', 'Psychic',  '×2'),
    ('bw10-55', 'Fighting', '×2'),
    ('bw10-58', 'Fire',     '×2'),
    ('bw10-61', 'Fire',     '×2'),
    ('bw10-68', 'Dragon',   '×2'),
    ('bw10-75', 'Fighting', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = v.pokemon_id);

-- ============================================================
-- 4. RESISTANCES (3 rows — bw10-57, bw10-58, bw10-61 print Psychic -20)
-- ============================================================
INSERT INTO pokemon_resistances (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount
FROM (VALUES
    ('bw10-57', 'Psychic', '-20'),
    ('bw10-58', 'Psychic', '-20'),
    ('bw10-61', 'Psychic', '-20')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_resistances WHERE pokemon_id = v.pokemon_id);

-- ============================================================
-- 5. RETREAT COSTS (29 rows — printed costs vary 1-4 Colorless)
-- ============================================================
INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT v.pokemon_id, v.cost
FROM (VALUES
    ('bw10-15', 'Colorless'), ('bw10-15', 'Colorless'),
    ('bw10-21', 'Colorless'), ('bw10-21', 'Colorless'),
    ('bw10-57', 'Colorless'), ('bw10-57', 'Colorless'),
    ('bw10-63', 'Colorless'), ('bw10-63', 'Colorless'), ('bw10-63', 'Colorless'),
    ('bw10-73', 'Colorless'),
    ('bw10-12', 'Colorless'), ('bw10-12', 'Colorless'), ('bw10-12', 'Colorless'),
    ('bw10-14', 'Colorless'),
    ('bw10-30', 'Colorless'), ('bw10-30', 'Colorless'), ('bw10-30', 'Colorless'),
    ('bw10-39', 'Colorless'),
    ('bw10-43', 'Colorless'),
    ('bw10-55', 'Colorless'),
    ('bw10-58', 'Colorless'), ('bw10-58', 'Colorless'), ('bw10-58', 'Colorless'), ('bw10-58', 'Colorless'),
    ('bw10-61', 'Colorless'), ('bw10-61', 'Colorless'), ('bw10-61', 'Colorless'),
    ('bw10-68', 'Colorless'), ('bw10-68', 'Colorless'),
    ('bw10-75', 'Colorless'), ('bw10-75', 'Colorless')
) AS v(pokemon_id, cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = v.pokemon_id);

-- ============================================================
-- 6. ATTACKS (28 rows)
-- ============================================================
INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT v.name, v.damage, v.text, v.pokemon_id
FROM (VALUES
    ('Bubble',           NULL,   'Flip a coin. If heads, the Defending Pokémon is now Paralyzed.', 'bw10-15'),
    ('Double Spin',      '30×',  'Flip 2 coins. This attack does 30 damage times the number of heads.', 'bw10-15'),
    ('Powder Snow',      NULL,   'The Defending Pokémon is now Asleep.', 'bw10-21'),
    ('Headbutt',         '20',   NULL, 'bw10-21'),
    ('Iron Head',        '10×',  'Flip a coin until you get tails. This attack does 10 damage times the number of heads.', 'bw10-57'),
    ('Headbutt',         '30',   NULL, 'bw10-57'),
    ('Knock Away',       '10+',  'Flip a coin. If heads, this attack does 20 more damage.', 'bw10-63'),
    ('Rollout',          '50',   NULL, 'bw10-63'),
    ('Destructive Beam', '30',   'Flip a coin. If heads, discard an Energy attached to the Defending Pokémon.', 'bw10-73'),
    ('Flare',            '10',   NULL, 'bw10-12'),
    ('Ember',            '30',   'Discard an Energy attached to this Pokémon.', 'bw10-12'),
    ('Bubble',           NULL,   'Flip a coin. If heads, the Defending Pokémon is now Paralyzed.', 'bw10-14'),
    ('Water Gun',        '20',   NULL, 'bw10-14'),
    ('Outrage',          '30+',  'Does 10 more damage for each damage counter on this Pokémon.', 'bw10-30'),
    ('Giga Frost',       '150',  'Discard 2 Water Energy attached to this Pokémon.', 'bw10-30'),
    ('Mumble',           '10',   NULL, 'bw10-39'),
    ('Focused Wish',     '10+',  'Flip a coin. If heads, this attack does 20 more damage.', 'bw10-39'),
    ('Focused Wish',     '20+',  'Flip a coin. If heads, this attack does 20 more damage.', 'bw10-43'),
    ('Roar',             NULL,   'Your opponent switches the Defending Pokémon with 1 of his or her Benched Pokémon.', 'bw10-55'),
    ('Ambush',           '20+',  'Flip a coin. If heads, this attack does 10 more damage.', 'bw10-55'),
    ('Metal Claw',       '20',   NULL, 'bw10-58'),
    ('Iron Head',        '50×',  'Flip a coin until you get tails. This attack does 50 damage times the number of heads.', 'bw10-58'),
    ('Steamroll',        '40',   'Does 20 damage to 1 of your opponent''s Benched Pokémon. (Don''t apply Weakness and Resistance for Benched Pokémon.)', 'bw10-61'),
    ('Slashing Strike',  '80',   'This Pokémon can''t use Slashing Strike during your next turn.', 'bw10-61'),
    ('Paralyzing Gaze',  NULL,   'Flip a coin. If heads, the Defending Pokémon is now Paralyzed.', 'bw10-68'),
    ('Dragon Claw',      '40',   NULL, 'bw10-68'),
    ('Fury Swipes',      '10×',  'Flip 3 coins. This attack does 10 damage times the number of heads.', 'bw10-75')
) AS v(name, damage, text, pokemon_id)
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = v.pokemon_id AND name = v.name);

-- ============================================================
-- 7. ATTACK COSTS — looked up by (pokemon_id, attack name); each of these
--    cards' attacks is being inserted fresh by this same migration, so the
--    (pokemon_id, name) pair uniquely identifies the new row (V25/V27 pattern).
-- ============================================================
INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Water')) AS c(cost)
WHERE a.pokemon_id = 'bw10-15' AND a.name = 'Bubble'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Water'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-15' AND a.name = 'Double Spin'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Water')) AS c(cost)
WHERE a.pokemon_id = 'bw10-21' AND a.name = 'Powder Snow'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Water'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-21' AND a.name = 'Headbutt'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Metal')) AS c(cost)
WHERE a.pokemon_id = 'bw10-57' AND a.name = 'Iron Head'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Metal'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-57' AND a.name = 'Headbutt'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-63' AND a.name = 'Knock Away'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Fire'), ('Water'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-63' AND a.name = 'Rollout'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-73' AND a.name = 'Destructive Beam'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Fire')) AS c(cost)
WHERE a.pokemon_id = 'bw10-12' AND a.name = 'Flare'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Fire'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-12' AND a.name = 'Ember'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Water')) AS c(cost)
WHERE a.pokemon_id = 'bw10-14' AND a.name = 'Bubble'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Water'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-14' AND a.name = 'Water Gun'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-30' AND a.name = 'Outrage'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Water'), ('Water'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-30' AND a.name = 'Giga Frost'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-39' AND a.name = 'Mumble'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Psychic'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-39' AND a.name = 'Focused Wish'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Psychic'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-43' AND a.name = 'Focused Wish'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-55' AND a.name = 'Roar'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Darkness'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-55' AND a.name = 'Ambush'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Metal')) AS c(cost)
WHERE a.pokemon_id = 'bw10-58' AND a.name = 'Metal Claw'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Metal'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-58' AND a.name = 'Iron Head'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Metal'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-61' AND a.name = 'Steamroll'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Metal'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-61' AND a.name = 'Slashing Strike'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-68' AND a.name = 'Paralyzing Gaze'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Fighting'), ('Metal')) AS c(cost)
WHERE a.pokemon_id = 'bw10-68' AND a.name = 'Dragon Claw'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-75' AND a.name = 'Fury Swipes'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);
