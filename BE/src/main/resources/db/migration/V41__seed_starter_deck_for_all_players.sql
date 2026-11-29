-- V41: Seed "Starter Set" deck for ALL players.
-- 60 cards per deck: 30 Pokémon + 12 Trainers + 18 Basic Energy.
-- Matches the FE starter set ownedCards grant (booster-shop.service.ts STARTER_SET).

-- ============================================================
-- 1. Insert "Starter Set" deck for every player (idempotent)
-- ============================================================
INSERT INTO decks (name, player_id, is_public)
SELECT 'Starter Set', p.id, true
FROM players p
WHERE NOT EXISTS (
    SELECT 1 FROM decks WHERE name = 'Starter Set' AND player_id = p.id
);

-- ============================================================
-- 2. Deck cards (60 cards per deck, with positions)
--    Pokémon (30): 2× Yveltal, 1× Krookodile, 2× Krokorok,
--                  3× Sandile, 1× Malamar, 2× Inkay, 2× Zorua,
--                  1× Dugtrio, 2× Diglett, 2× Gurdurr, 2× Timburr,
--                  2× Rhyhorn, 2× Herdier, 2× Lillipup, 2× Taillow,
--                  2× Dunsparce
--    Trainers (12): 1× Shauna, 2× Prof. Sycamore, 2× Prof.'s Letter,
--                   2× Super Potion, 1× Evosoda, 1× Great Ball,
--                   1× Max Revive, 1× Roller Skates, 1× Shadow Circle
--    Energy (18):   12× Darkness Energy, 6× Fighting Energy
-- ============================================================
INSERT INTO deck_cards (deck_id, card_id, position)
SELECT d.id, c.card_id, c.pos
FROM decks d,
(VALUES
  -- Pokémon (30) — positions 1-30
  ('xy1-78',  1), ('xy1-78',  2),   -- 2× Yveltal
  ('xy1-71',  3),                     -- 1× Krookodile
  ('xy1-70',  4), ('xy1-70',  5),   -- 2× Krokorok
  ('xy1-69',  6), ('xy1-69',  7), ('xy1-69',  8),  -- 3× Sandile
  ('xy1-76',  9),                     -- 1× Malamar
  ('xy1-75', 10), ('xy1-75', 11),   -- 2× Inkay
  ('xy1-72', 12), ('xy1-72', 13),   -- 2× Zorua
  ('xy1-59', 14),                     -- 1× Dugtrio
  ('xy1-58', 15), ('xy1-58', 16),   -- 2× Diglett
  ('xy1-66', 17), ('xy1-66', 18),   -- 2× Gurdurr
  ('xy1-65', 19), ('xy1-65', 20),   -- 2× Timburr
  ('xy1-60', 21), ('xy1-60', 22),   -- 2× Rhyhorn
  ('xy1-109', 23), ('xy1-109', 24), -- 2× Herdier
  ('xy1-108', 25), ('xy1-108', 26), -- 2× Lillipup
  ('xy1-102', 27), ('xy1-102', 28), -- 2× Taillow
  ('xy1-101', 29), ('xy1-101', 30), -- 2× Dunsparce
  -- Trainers (12) — positions 31-42
  ('xy1-127', 31),                    -- 1× Shauna
  ('xy1-122', 32), ('xy1-122', 33),  -- 2× Professor Sycamore
  ('xy1-123', 34), ('xy1-123', 35),  -- 2× Professor's Letter
  ('xy1-128', 36), ('xy1-128', 37),  -- 2× Super Potion
  ('xy1-116', 38),                    -- 1× Evosoda
  ('xy1-118', 39),                    -- 1× Great Ball
  ('xy1-120', 40),                    -- 1× Max Revive
  ('xy1-125', 41),                    -- 1× Roller Skates
  ('xy1-126', 42),                    -- 1× Shadow Circle
  -- Energy (18) — positions 43-60
  ('xy1-138', 43), ('xy1-138', 44), ('xy1-138', 45), ('xy1-138', 46),
  ('xy1-138', 47), ('xy1-138', 48), ('xy1-138', 49), ('xy1-138', 50),
  ('xy1-138', 51), ('xy1-138', 52), ('xy1-138', 53), ('xy1-138', 54),
  ('xy1-137', 55), ('xy1-137', 56), ('xy1-137', 57),
  ('xy1-137', 58), ('xy1-137', 59), ('xy1-137', 60)
) AS c(card_id, pos)
WHERE d.name = 'Starter Set'
  AND NOT EXISTS (
      SELECT 1 FROM deck_cards dc WHERE dc.deck_id = d.id
  );
