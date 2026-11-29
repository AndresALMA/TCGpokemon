-- V19: Add Charizard-EX (xy1-11) and seed the "Charizard EX Fire" starter deck for player 1.
--
-- Deck strategy: Charizard-EX is the main attacker (Basic, 180 HP).
-- Delphox line provides draw support via the Mystical Fire ability.
-- Rare Candy accelerates evolution on turn 2.
-- 16 Fire Energies ensure consistent attacking.

-- ============================================================
-- 1. Charizard-EX card (Basic Pokemon)
-- ============================================================

INSERT INTO cards (id, name, supertype, rarity, set_name, set_code, artist, image_url)
VALUES ('xy1-11', 'Charizard-EX', 'Pokémon', 'Rare Holo EX', 'XY', 'xy1',
        '5ban Graphics', 'https://images.pokemontcg.io/xy1/11_hq.png')
ON CONFLICT (id) DO NOTHING;

INSERT INTO pokemon_cards (id, hp, evolves_from)
VALUES ('xy1-11', 180, NULL)
ON CONFLICT (id) DO NOTHING;

INSERT INTO pokemon_types (pokemon_id, type)
SELECT 'xy1-11', 'Fire'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'xy1-11' AND type = 'Fire');

INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT 'xy1-11', 'EX'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'xy1-11' AND subtype = 'EX');

INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT 'xy1-11', 'Water', '×2'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'xy1-11' AND type = 'Water');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'xy1-11', 'Colorless'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'xy1-11');

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'xy1-11', 'Colorless'
WHERE (SELECT COUNT(*) FROM pokemon_retreat_costs WHERE pokemon_id = 'xy1-11') < 2;

INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'xy1-11', 'Colorless'
WHERE (SELECT COUNT(*) FROM pokemon_retreat_costs WHERE pokemon_id = 'xy1-11') < 3;

-- Combustion Blast: [R][R][C][C] — 150 — Discard 2 Fire Energy
INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Combustion Blast', '150',
       'Discard 2 Fire Energy attached to this Pokémon.',
       'xy1-11'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'xy1-11' AND name = 'Combustion Blast');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost
FROM attacks a,
     (VALUES ('Fire'), ('Fire'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'xy1-11' AND a.name = 'Combustion Blast'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- Wild Blaze: [R][R][R][R][C] — 300 — Discard your hand
INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Wild Blaze', '300',
       'Discard your hand.',
       'xy1-11'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'xy1-11' AND name = 'Wild Blaze');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost
FROM attacks a,
     (VALUES ('Fire'), ('Fire'), ('Fire'), ('Fire'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'xy1-11' AND a.name = 'Wild Blaze'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

-- ============================================================
-- 2. Deck: "Charizard EX Fire" for player 1
-- ============================================================

INSERT INTO decks (name, player_id)
SELECT 'Charizard EX Fire', 1
WHERE NOT EXISTS (
    SELECT 1 FROM decks WHERE name = 'Charizard EX Fire' AND player_id = 1
);

-- ============================================================
-- 3. Deck cards (60 cards, with positions)
--    Pokemon (15):  4× Charizard-EX, 4× Fennekin, 3× Braixen, 2× Delphox,
--                   1× Slugma, 1× Magcargo
--    Trainers (29): 4× Prof. Sycamore, 4× Ultra Ball, 4× Rare Candy,
--                   4× Switch, 3× Lysandre, 3× Muscle Band,
--                   4× Professor's Letter, 3× Bicycle
--    Energy (16):   16× Fire Energy
-- ============================================================

INSERT INTO deck_cards (deck_id, card_id, position)
SELECT d.id, c.card_id, c.pos
FROM decks d,
(VALUES
  -- Pokémon (15)
  ('xy1-11',  1), ('xy1-11',  2), ('xy1-11',  3), ('xy1-11',  4),
  ('xy1-24',  5), ('xy1-24',  6), ('xy1-24',  7), ('xy1-24',  8),
  ('xy1-25',  9), ('xy1-25', 10), ('xy1-25', 11),
  ('xy1-26', 12), ('xy1-26', 13),
  ('xy1-20', 14),
  ('xy1-21', 15),
  -- Trainers (29)
  ('xy1-122', 16), ('xy1-122', 17), ('xy1-122', 18), ('xy1-122', 19),
  ('bw10-90', 20), ('bw10-90', 21), ('bw10-90', 22), ('bw10-90', 23),
  ('bw10-85', 24), ('bw10-85', 25), ('bw10-85', 26), ('bw10-85', 27),
  ('xy1-147', 28), ('xy1-147', 29), ('xy1-147', 30), ('xy1-147', 31),
  ('xy1-148', 32), ('xy1-148', 33), ('xy1-148', 34),
  ('xy1-121', 35), ('xy1-121', 36), ('xy1-121', 37),
  ('xy1-123', 38), ('xy1-123', 39), ('xy1-123', 40), ('xy1-123', 41),
  ('bw10-99', 42), ('bw10-99', 43), ('bw10-99', 44),
  -- Energy (16)
  ('xy1-133', 45), ('xy1-133', 46), ('xy1-133', 47), ('xy1-133', 48),
  ('xy1-133', 49), ('xy1-133', 50), ('xy1-133', 51), ('xy1-133', 52),
  ('xy1-133', 53), ('xy1-133', 54), ('xy1-133', 55), ('xy1-133', 56),
  ('xy1-133', 57), ('xy1-133', 58), ('xy1-133', 59), ('xy1-133', 60)
) AS c(card_id, pos)
WHERE d.name = 'Charizard EX Fire' AND d.player_id = 1
  AND NOT EXISTS (
      SELECT 1 FROM deck_cards dc WHERE dc.deck_id = d.id
  );
