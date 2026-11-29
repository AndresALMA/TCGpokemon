-- V56: Complete catalog data for 40 bw10 Pokémon cards seeded as bare stubs
-- by V6__seed_bw10_complete_set.sql (base `cards` row + `pokemon_cards(id, hp,
-- evolves_from)` only). Found via a full audit of the catalog after the same
-- gap broke Blastoise (bw10-16, fixed in V55): 57 of 84 bw10 Pokémon cards had
-- no rows in pokemon_types/pokemon_subtypes/pokemon_weaknesses/
-- pokemon_retreat_costs/attacks. This migration completes the 40 cards whose
-- `cards.name` already matches the real printed card for that ID. The other
-- 17 bw10 ids have a deeper identity bug (wrong species, or even wrong
-- supertype — e.g. bw10-91 is seeded as Pokémon "Jirachi" but the real card
-- is the Trainer/Energy "Plasma Energy") and are intentionally left for a
-- separate, more careful fix.
--
-- Source of truth for printed text: pokemontcg.io (matches FE/public/bw10.json).


-- ============================================================
-- bw10-10: Genesect (#10)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-10', 'Grass')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-10');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-10', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-10');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-10', 'Fire', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-10');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-10', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-10');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Call for Family', NULL, 'Search your deck for 2 Grass Basic Pokémon and put them onto your Bench. Shuffle your deck afterward.', 'bw10-10'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-10' AND name = 'Call for Family');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-10' AND a.name = 'Call for Family'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Jet Impact', '80+', 'Flip a coin. If heads, this attack does 20 more damage.', 'bw10-10'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-10' AND name = 'Jet Impact');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Grass'),
    ('Grass'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-10' AND a.name = 'Jet Impact'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-102: Exeggcute (#102)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-102', 'Grass')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-102');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-102', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-102');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-102', 'Fire', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-102');

INSERT INTO pokemon_resistances (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-102', 'Water', '-20')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_resistances WHERE pokemon_id = 'bw10-102');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-102', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-102');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Seed Bomb', '20', NULL, 'bw10-102'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-102' AND name = 'Seed Bomb');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Grass'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-102' AND a.name = 'Seed Bomb'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-103: Virizion (#103)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-103', 'Grass')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-103');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-103', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-103');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-103', 'Fire', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-103');

INSERT INTO pokemon_resistances (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-103', 'Water', '-20')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_resistances WHERE pokemon_id = 'bw10-103');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-103', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-103');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Double Draw', NULL, 'Draw 2 cards.', 'bw10-103'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-103' AND name = 'Double Draw');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-103' AND a.name = 'Double Draw'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Leaf Wallop', '40', 'During your next turn, this Pokémon''s Leaf Wallop does 40 more damage (before applying Weakness and Resistance).', 'bw10-103'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-103' AND name = 'Leaf Wallop');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Grass'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-103' AND a.name = 'Leaf Wallop'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-104: Dusknoir (#104)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-104', 'Psychic')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-104');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-104', 'Stage 2')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-104');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-104', 'Darkness', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-104');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-104', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-104');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Shadow Punch', '60', 'This attack''s damage isn''t affected by Resistance.', 'bw10-104'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-104' AND name = 'Shadow Punch');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Psychic'),
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-104' AND a.name = 'Shadow Punch'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-13: Volcarona (#13)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-13', 'Fire')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-13');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-13', 'Stage 1'),
    ('bw10-13', 'Team Plasma')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-13');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-13', 'Water', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-13');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-13', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-13');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Solar Transporter', NULL, 'Reveal the top 5 cards of your deck and put all Team Plasma cards you find there into your hand. Discard the other cards.', 'bw10-13'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-13' AND name = 'Solar Transporter');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-13' AND a.name = 'Solar Transporter'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Leech Life', '50', 'Heal from this Pokémon the same amount of damage you did to the Defending Pokémon.', 'bw10-13'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-13' AND name = 'Leech Life');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Fire'),
    ('Fire'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-13' AND a.name = 'Leech Life'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-17: Lapras (#17)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-17', 'Water')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-17');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-17', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-17');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-17', 'Metal', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-17');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-17', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-17');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Cleanse Away', NULL, 'Heal 30 damage from each of your Benched Pokémon.', 'bw10-17'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-17' AND name = 'Cleanse Away');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Water'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-17' AND a.name = 'Cleanse Away'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Surf', '70', NULL, 'bw10-17'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-17' AND name = 'Surf');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Water'),
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-17' AND a.name = 'Surf'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-19: Octillery (#19)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-19', 'Water')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-19');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-19', 'Stage 1'),
    ('bw10-19', 'Team Plasma')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-19');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-19', 'Lightning', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-19');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-19', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-19');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Sharpshooting', NULL, 'This attack does 30 damage to 1 of your opponent''s Pokémon. (Don''t apply Weakness and Resistance for Benched Pokémon.)', 'bw10-19'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-19' AND name = 'Sharpshooting');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Water')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-19' AND a.name = 'Sharpshooting'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Bubble Beam', '40', 'Flip a coin. If heads, the Defending Pokémon is now Paralyzed.', 'bw10-19'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-19' AND name = 'Bubble Beam');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Water'),
    ('Water')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-19' AND a.name = 'Bubble Beam'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-20: Suicune (#20)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-20', 'Water')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-20');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-20', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-20');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-20', 'Grass', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-20');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-20', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-20');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Aurora Beam', '70', NULL, 'bw10-20'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-20' AND name = 'Aurora Beam');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Water'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-20' AND a.name = 'Aurora Beam'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-22: Glalie (#22)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-22', 'Water')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-22');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-22', 'Stage 1'),
    ('bw10-22', 'Team Plasma')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-22');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-22', 'Metal', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-22');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-22', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-22');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Powder Snow', '30', 'The Defending Pokémon is now Asleep.', 'bw10-22'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-22' AND name = 'Powder Snow');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Water'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-22' AND a.name = 'Powder Snow'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Reflect Energy', '60', 'Move a Water Energy from this Pokémon to 1 of your Benched Pokémon.', 'bw10-22'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-22' AND name = 'Reflect Energy');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Water'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-22' AND a.name = 'Reflect Energy'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-23: Froslass (#23)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-23', 'Water')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-23');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-23', 'Stage 1'),
    ('bw10-23', 'Team Plasma')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-23');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-23', 'Metal', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-23');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-23', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-23');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Blizzard', '30', 'Does 10 damage to each of your opponent''s Benched Pokémon. (Don''t apply Weakness and Resistance for Benched Pokémon.)', 'bw10-23'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-23' AND name = 'Blizzard');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Water'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-23' AND a.name = 'Blizzard'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-24: Relicanth (#24)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-24', 'Water')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-24');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-24', 'Basic'),
    ('bw10-24', 'Team Plasma')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-24');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-24', 'Grass', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-24');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-24', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-24');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Fossil Hunt', NULL, 'Put 2 Item cards that have Fossil in their names from your discard pile into your hand.', 'bw10-24'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-24' AND name = 'Fossil Hunt');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-24' AND a.name = 'Fossil Hunt'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Water Gun', '30', NULL, 'bw10-24'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-24' AND name = 'Water Gun');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Water'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-24' AND a.name = 'Water Gun'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-26: Abomasnow (#26)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-26', 'Water')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-26');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-26', 'Stage 1')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-26');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-26', 'Metal', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-26');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-26', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-26');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Razor Leaf', '40', NULL, 'bw10-26'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-26' AND name = 'Razor Leaf');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Grass'),
    ('Grass')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-26' AND a.name = 'Razor Leaf'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Bang Heads', '80', 'Both this Pokémon and the Defending Pokémon are now Confused.', 'bw10-26'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-26' AND name = 'Bang Heads');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Grass'),
    ('Grass'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-26' AND a.name = 'Bang Heads'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-28: Carracosta (#28)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-28', 'Water')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-28');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-28', 'Stage 1')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-28');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-28', 'Grass', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-28');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-28', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-28');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Fossil Clutch', '50+', 'You may discard an Item card that has Fossil in its name from your hand. If you do, this attack does 50 more damage.', 'bw10-28'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-28' AND name = 'Fossil Clutch');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Water'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-28' AND a.name = 'Fossil Clutch'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Waterfall', '80', NULL, 'bw10-28'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-28' AND name = 'Waterfall');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Water'),
    ('Water'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-28' AND a.name = 'Waterfall'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-29: Ducklett (#29)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-29', 'Water')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-29');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-29', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-29');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-29', 'Lightning', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-29');

INSERT INTO pokemon_resistances (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-29', 'Fighting', '-20')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_resistances WHERE pokemon_id = 'bw10-29');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-29', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-29');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Splatter', NULL, 'This attack does 20 damage to 1 of your opponent''s Pokémon. (Don''t apply Weakness and Resistance for Benched Pokémon.)', 'bw10-29'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-29' AND name = 'Splatter');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Water'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-29' AND a.name = 'Splatter'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-33: Eelektross (#33)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-33', 'Lightning')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-33');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-33', 'Stage 2'),
    ('bw10-33', 'Team Plasma')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-33');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-33', 'Fighting', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-33');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-33', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-33');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Crush and Burn', '30×', 'Discard as many Energy attached to your Pokémon as you like. This attack does 30 damage times the number of Energy cards you discarded.', 'bw10-33'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-33' AND name = 'Crush and Burn');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Lightning'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-33' AND a.name = 'Crush and Burn'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Thunder Tempest', '50×', 'Flip 4 coins. This attack does 50 damage times the number of heads.', 'bw10-33'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-33' AND name = 'Thunder Tempest');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Lightning'),
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-33' AND a.name = 'Thunder Tempest'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-34: Drifloon (#34)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-34', 'Psychic')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-34');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-34', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-34');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-34', 'Darkness', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-34');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-34', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-34');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Creepy Wind', NULL, 'Flip a coin. If heads, the Defending Pokémon is now Confused.', 'bw10-34'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-34' AND name = 'Creepy Wind');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Psychic')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-34' AND a.name = 'Creepy Wind'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Wind Blast', NULL, 'This attack does 40 damage to 1 of your opponent''s Benched Pokémon. (Don''t apply Weakness and Resistance for Benched Pokémon.)', 'bw10-34'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-34' AND name = 'Wind Blast');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-34' AND a.name = 'Wind Blast'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-36: Uxie (#36)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-36', 'Psychic')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-36');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-36', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-36');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-36', 'Psychic', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-36');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-36', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-36');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Psypower', NULL, 'Put 3 damage counters on your opponent''s Pokémon in any way you like.', 'bw10-36'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-36' AND name = 'Psypower');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Psychic')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-36' AND a.name = 'Psypower'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-37: Mesprit (#37)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-37', 'Psychic')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-37');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-37', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-37');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-37', 'Psychic', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-37');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-37', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-37');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Psyshot', '30', NULL, 'bw10-37'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-37' AND name = 'Psyshot');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Psychic'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-37' AND a.name = 'Psyshot'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-4: Cradily (#4)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-4', 'Grass')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-4');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-4', 'Stage 1')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-4');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-4', 'Fire', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-4');

INSERT INTO pokemon_resistances (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-4', 'Water', '-20')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_resistances WHERE pokemon_id = 'bw10-4');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-4', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-4');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Lifesplosion', NULL, 'For each Energy attached to this Pokémon, search your deck for a Stage 2 Pokémon and put it onto your Bench. Shuffle your deck afterward.', 'bw10-4'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-4' AND name = 'Lifesplosion');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Grass')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-4' AND a.name = 'Lifesplosion'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Spiral Drain', '60', 'Heal 20 damage from this Pokémon.', 'bw10-4'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-4' AND name = 'Spiral Drain');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Grass'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-4' AND a.name = 'Spiral Drain'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-40: Musharna (#40)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-40', 'Psychic')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-40');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-40', 'Stage 1')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-40');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-40', 'Psychic', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-40');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-40', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-40');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Precognitive Dream', NULL, 'Draw 3 cards. This Pokémon is now Asleep.', 'bw10-40'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-40' AND name = 'Precognitive Dream');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Psychic')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-40' AND a.name = 'Precognitive Dream'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Psybeam', '60', 'The Defending Pokémon is now Confused.', 'bw10-40'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-40' AND name = 'Psybeam');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Psychic'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-40' AND a.name = 'Psybeam'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-42: Solosis (#42)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-42', 'Psychic')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-42');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-42', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-42');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-42', 'Psychic', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-42');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-42', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-42');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Hide', NULL, 'Flip a coin. If heads, prevent all effects of attacks, including damage, done to this Pokémon during your opponent''s next turn.', 'bw10-42'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-42' AND name = 'Hide');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Psychic')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-42' AND a.name = 'Hide'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-44: Reuniclus (#44)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-44', 'Psychic')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-44');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-44', 'Stage 2')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-44');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-44', 'Psychic', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-44');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-44', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-44');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Barrier Attack', '30', 'During your opponent''s next turn, any damage done to this Pokémon by attacks is reduced by 30 (after applying Weakness and Resistance).', 'bw10-44'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-44' AND name = 'Barrier Attack');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Psychic')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-44' AND a.name = 'Barrier Attack'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Telekinesis of Nobility', '70', 'Switch this Pokémon with 1 of your Benched Pokémon.', 'bw10-44'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-44' AND name = 'Telekinesis of Nobility');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Psychic'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-44' AND a.name = 'Telekinesis of Nobility'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-46: Golurk (#46)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-46', 'Psychic')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-46');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-46', 'Stage 1')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-46');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-46', 'Darkness', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-46');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-46', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-46');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Iron Fist of Justice', '60', 'If you have any Team Plasma Pokémon in play, this attack does nothing.', 'bw10-46'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-46' AND name = 'Iron Fist of Justice');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-46' AND a.name = 'Iron Fist of Justice'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Shadow Punch', '80', 'This attack''s damage isn''t affected by Resistance.', 'bw10-46'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-46' AND name = 'Shadow Punch');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Psychic'),
    ('Psychic'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-46' AND a.name = 'Shadow Punch'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-48: Machoke (#48)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-48', 'Fighting')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-48');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-48', 'Stage 1')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-48');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-48', 'Psychic', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-48');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-48', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-48');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Last-Chance Chop', '20+', 'If this Pokémon''s remaining HP is 10, this attack does 70 more damage.', 'bw10-48'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-48' AND name = 'Last-Chance Chop');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-48' AND a.name = 'Last-Chance Chop'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Seismic Toss', '60', NULL, 'bw10-48'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-48' AND name = 'Seismic Toss');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Fighting'),
    ('Fighting'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-48' AND a.name = 'Seismic Toss'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-49: Machamp (#49)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-49', 'Fighting')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-49');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-49', 'Stage 2')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-49');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-49', 'Psychic', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-49');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-49', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-49');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Close Combat', '120', 'Flip a coin. If tails, during your opponent''s next turn, any damage done to this Pokémon by attacks is increased by 30 (after applying Weakness and Resistance).', 'bw10-49'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-49' AND name = 'Close Combat');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Fighting'),
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-49' AND a.name = 'Close Combat'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-5: Tropius (#5)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-5', 'Grass')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-5');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-5', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-5');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-5', 'Lightning', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-5');

INSERT INTO pokemon_resistances (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-5', 'Fighting', '-20')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_resistances WHERE pokemon_id = 'bw10-5');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-5', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-5');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Return', '10', 'Draw cards until you have 6 cards in your hand.', 'bw10-5'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-5' AND name = 'Return');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Grass')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-5' AND a.name = 'Return'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Energy Press', '20+', 'Does 20 more damage for each Energy attached to the Defending Pokémon.', 'bw10-5'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-5' AND name = 'Energy Press');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Grass'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-5' AND a.name = 'Energy Press'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-51: Throh (#51)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-51', 'Fighting')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-51');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-51', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-51');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-51', 'Psychic', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-51');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-51', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-51');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Freestyle Strike', '30×', 'Flip 2 coins. This attack does 30 damage times the number of heads.', 'bw10-51'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-51' AND name = 'Freestyle Strike');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Fighting'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-51' AND a.name = 'Freestyle Strike'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Shoulder Throw', '80-', 'Does 80 damage minus 20 damage for each Colorless in the Defending Pokémon''s Retreat Cost.', 'bw10-51'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-51' AND name = 'Shoulder Throw');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Fighting'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-51' AND a.name = 'Shoulder Throw'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-52: Sawk (#52)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-52', 'Fighting')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-52');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-52', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-52');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-52', 'Psychic', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-52');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-52', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-52');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Kick of Righteousness', '10+', 'If the Defending Pokémon is a Team Plasma Pokémon, this attack does 40 more damage.', 'bw10-52'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-52' AND name = 'Kick of Righteousness');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-52' AND a.name = 'Kick of Righteousness'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Low Sweep', '60', NULL, 'bw10-52'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-52' AND name = 'Low Sweep');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Fighting'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-52' AND a.name = 'Low Sweep'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-53: Archen (#53)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-53', 'Fighting')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-53');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-53', 'Restored')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-53');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-53', 'Grass', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-53');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-53', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-53');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Wing Attack', '20', NULL, 'bw10-53'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-53' AND name = 'Wing Attack');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-53' AND a.name = 'Wing Attack'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-56: Houndoom (#56)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-56', 'Darkness')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-56');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-56', 'Stage 1')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-56');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-56', 'Fighting', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-56');

INSERT INTO pokemon_resistances (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-56', 'Psychic', '-20')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_resistances WHERE pokemon_id = 'bw10-56');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-56', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-56');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Dark Clamp', '30', 'The Defending Pokémon can''t retreat during your opponent''s next turn.', 'bw10-56'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-56' AND name = 'Dark Clamp');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Darkness'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-56' AND a.name = 'Dark Clamp'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Blazing Claws', '60+', 'If the Defending Pokémon is a Team Plasma Pokémon, this attack does 60 more damage, and the Defending Pokémon is now Burned.', 'bw10-56'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-56' AND name = 'Blazing Claws');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Darkness'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-56' AND a.name = 'Blazing Claws'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-59: Aggron (#59)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-59', 'Metal')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-59');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-59', 'Stage 2')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-59');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-59', 'Fire', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-59');

INSERT INTO pokemon_resistances (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-59', 'Psychic', '-20')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_resistances WHERE pokemon_id = 'bw10-59');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-59', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-59');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Knock Back', '50', 'Your opponent switches the Defending Pokémon with 1 of his or her Benched Pokémon.', 'bw10-59'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-59' AND name = 'Knock Back');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Metal'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-59' AND a.name = 'Knock Back'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Aura of the Land', '80', 'Does 20 damage to each Benched Pokémon (both yours and your opponent''s). (Don''t apply Weakness and Resistance for Benched Pokémon.)', 'bw10-59'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-59' AND name = 'Aura of the Land');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Metal'),
    ('Metal'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-59' AND a.name = 'Aura of the Land'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-60: Jirachi-EX (#60)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-60', 'Metal')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-60');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-60', 'Basic'),
    ('bw10-60', 'EX')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-60');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-60', 'Fire', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-60');

INSERT INTO pokemon_resistances (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-60', 'Psychic', '-20')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_resistances WHERE pokemon_id = 'bw10-60');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-60', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-60');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Hypnostrike', '60', 'Both this Pokémon and the Defending Pokémon are now Asleep.', 'bw10-60'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-60' AND name = 'Hypnostrike');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Metal'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-60' AND a.name = 'Hypnostrike'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-64: Salamence (#64)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-64', 'Dragon')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-64');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-64', 'Stage 2')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-64');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-64', 'Dragon', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-64');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-64', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-64');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Gaia Crush', '100', 'Discard any Stadium card in play.', 'bw10-64'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-64' AND name = 'Gaia Crush');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Fire'),
    ('Water'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-64' AND a.name = 'Gaia Crush'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-65: Dialga-EX (#65)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-65', 'Dragon')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-65');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-65', 'Basic'),
    ('bw10-65', 'EX'),
    ('bw10-65', 'Team Plasma')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-65');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-65', 'Dragon', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-65');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-65', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-65');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Reverse Edge', '50', 'Flip a coin. If heads, put a card from your discard pile into your hand.', 'bw10-65'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-65' AND name = 'Reverse Edge');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Psychic'),
    ('Metal'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-65' AND a.name = 'Reverse Edge'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Fast Forward', '90', 'For each Plasma Energy attached to this Pokémon, discard the top card of your opponent''s deck.', 'bw10-65'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-65' AND name = 'Fast Forward');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless'),
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-65' AND a.name = 'Fast Forward'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-67: Axew (#67)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-67', 'Dragon')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-67');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-67', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-67');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-67', 'Dragon', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-67');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-67', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-67');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Strong Bond', NULL, 'Search your deck for a Supporter card named Iris, reveal it, and put it into your hand. Shuffle your deck afterward.', 'bw10-67'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-67' AND name = 'Strong Bond');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-67' AND a.name = 'Strong Bond'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Dragon Claw', '20', NULL, 'bw10-67'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-67' AND name = 'Dragon Claw');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Fighting'),
    ('Metal')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-67' AND a.name = 'Dragon Claw'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-70: Druddigon (#70)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-70', 'Dragon')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-70');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-70', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-70');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-70', 'Dragon', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-70');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-70', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-70');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Big Swing', '40', 'Flip 2 coins. If either of them is tails, this attack does nothing.', 'bw10-70'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-70' AND name = 'Big Swing');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Fire')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-70' AND a.name = 'Big Swing'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Shred', '60', 'This attack''s damage isn''t affected by any effects on the Defending Pokémon.', 'bw10-70'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-70' AND name = 'Shred');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Water'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-70' AND a.name = 'Shred'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-71: Kangaskhan (#71)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-71', 'Colorless')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-71');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-71', 'Basic')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-71');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-71', 'Fighting', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-71');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-71', c.cost FROM (VALUES
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-71');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Call for Family', NULL, 'Search your deck for 2 Basic Pokémon and put them onto your Bench. Shuffle your deck afterward.', 'bw10-71'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-71' AND name = 'Call for Family');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-71' AND a.name = 'Call for Family'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Comet Punch', '20×', 'Flip 4 coins. This attack does 20 damage times the number of heads.', 'bw10-71'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-71' AND name = 'Comet Punch');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-71' AND a.name = 'Comet Punch'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-74: Porygon-Z (#74)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-74', 'Colorless')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-74');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-74', 'Stage 2'),
    ('bw10-74', 'Team Plasma')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-74');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-74', 'Fighting', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-74');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-74', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-74');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Tri Attack', '50×', 'Flip 3 coins. This attack does 50 damage times the number of heads.', 'bw10-74'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-74' AND name = 'Tri Attack');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless'),
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-74' AND a.name = 'Tri Attack'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-77: Chatot (#77)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-77', 'Colorless')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-77');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-77', 'Basic'),
    ('bw10-77', 'Team Plasma')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-77');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-77', 'Lightning', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-77');

INSERT INTO pokemon_resistances (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-77', 'Fighting', '-20')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_resistances WHERE pokemon_id = 'bw10-77');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-77', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-77');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Misinformation', NULL, 'Discard all Pokémon Tool cards attached to each of your opponent''s Pokémon.', 'bw10-77'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-77' AND name = 'Misinformation');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-77' AND a.name = 'Misinformation'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Tone-Deaf', '20', 'The Defending Pokémon is now Confused.', 'bw10-77'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-77' AND name = 'Tone-Deaf');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Colorless'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-77' AND a.name = 'Tone-Deaf'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- bw10-9: Virizion-EX (#9)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT v.pokemon_id, v.type FROM (VALUES
    ('bw10-9', 'Grass')
) AS v(pokemon_id, type)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-9');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT v.pokemon_id, v.subtype FROM (VALUES
    ('bw10-9', 'Basic'),
    ('bw10-9', 'EX')
) AS v(pokemon_id, subtype)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-9');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-9', 'Fire', '×2')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-9');

INSERT INTO pokemon_resistances (pokemon_id, type, amount)
SELECT v.pokemon_id, v.type, v.amount FROM (VALUES
    ('bw10-9', 'Water', '-20')
) AS v(pokemon_id, type, amount)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_resistances WHERE pokemon_id = 'bw10-9');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-9', c.cost FROM (VALUES
    ('Colorless')
) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-9');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Emerald Slash', '50', 'You may search your deck for 2 Grass Energy cards and attach them to 1 of your Benched Pokémon. Shuffle your deck afterward.', 'bw10-9'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-9' AND name = 'Emerald Slash');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES
    ('Grass'),
    ('Colorless')
) AS c(cost)
WHERE a.pokemon_id = 'bw10-9' AND a.name = 'Emerald Slash'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);
