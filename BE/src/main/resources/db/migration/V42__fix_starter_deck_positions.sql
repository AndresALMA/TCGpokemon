-- V42: Fix Starter Set deck positions to 0-based.
-- V41 mistakenly used 1-based positions (1-60), but Hibernate's @OrderColumn
-- defaults to base=0, creating a gap (null at index 0) when loading.

DELETE FROM deck_cards
WHERE deck_id IN (SELECT id FROM decks WHERE name = 'Starter Set');

INSERT INTO deck_cards (deck_id, card_id, position)
SELECT d.id, c.card_id, c.pos
FROM decks d,
(VALUES
  -- Pokémon (30) — positions 0-29
  ('xy1-78',  0), ('xy1-78',  1),   -- 2× Yveltal
  ('xy1-71',  2),                     -- 1× Krookodile
  ('xy1-70',  3), ('xy1-70',  4),   -- 2× Krokorok
  ('xy1-69',  5), ('xy1-69',  6), ('xy1-69',  7),  -- 3× Sandile
  ('xy1-76',  8),                     -- 1× Malamar
  ('xy1-75',  9), ('xy1-75', 10),   -- 2× Inkay
  ('xy1-72', 11), ('xy1-72', 12),   -- 2× Zorua
  ('xy1-59', 13),                     -- 1× Dugtrio
  ('xy1-58', 14), ('xy1-58', 15),   -- 2× Diglett
  ('xy1-66', 16), ('xy1-66', 17),   -- 2× Gurdurr
  ('xy1-65', 18), ('xy1-65', 19),   -- 2× Timburr
  ('xy1-60', 20), ('xy1-60', 21),   -- 2× Rhyhorn
  ('xy1-109', 22), ('xy1-109', 23), -- 2× Herdier
  ('xy1-108', 24), ('xy1-108', 25), -- 2× Lillipup
  ('xy1-102', 26), ('xy1-102', 27), -- 2× Taillow
  ('xy1-101', 28), ('xy1-101', 29), -- 2× Dunsparce
  -- Trainers (12) — positions 30-41
  ('xy1-127', 30),                    -- 1× Shauna
  ('xy1-122', 31), ('xy1-122', 32),  -- 2× Professor Sycamore
  ('xy1-123', 33), ('xy1-123', 34),  -- 2× Professor's Letter
  ('xy1-128', 35), ('xy1-128', 36),  -- 2× Super Potion
  ('xy1-116', 37),                    -- 1× Evosoda
  ('xy1-118', 38),                    -- 1× Great Ball
  ('xy1-120', 39),                    -- 1× Max Revive
  ('xy1-125', 40),                    -- 1× Roller Skates
  ('xy1-126', 41),                    -- 1× Shadow Circle
  -- Energy (18) — positions 42-59
  ('xy1-138', 42), ('xy1-138', 43), ('xy1-138', 44), ('xy1-138', 45),
  ('xy1-138', 46), ('xy1-138', 47), ('xy1-138', 48), ('xy1-138', 49),
  ('xy1-138', 50), ('xy1-138', 51), ('xy1-138', 52), ('xy1-138', 53),
  ('xy1-137', 54), ('xy1-137', 55), ('xy1-137', 56),
  ('xy1-137', 57), ('xy1-137', 58), ('xy1-137', 59)
) AS c(card_id, pos)
WHERE d.name = 'Starter Set'
  AND NOT EXISTS (
      SELECT 1 FROM deck_cards dc WHERE dc.deck_id = d.id
  );
