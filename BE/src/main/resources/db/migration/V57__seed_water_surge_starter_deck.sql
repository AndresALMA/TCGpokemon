-- V57: Seed a second, single-type "Water Surge" Starter deck for ALL players,
-- so the existing Darkness/Fighting "Starter Set" (V41) isn't the only deck
-- new/test accounts can pick — useful to actually test full match flow with
-- coherent, certified decks instead of hand-built ones with mismatched energy.
-- 60 cards per deck: 30 Pokémon + 12 Trainers + 18 Basic Water Energy.
-- All card IDs verified CERTIFIED in BE/src/main/resources/card-certification/xy1.json,
-- attack costs verified to need only Water/Colorless (no off-type energy needed).

-- ============================================================
-- 1. Insert "Water Surge" deck for every player (idempotent)
-- ============================================================
INSERT INTO decks (name, player_id, is_public)
SELECT 'Water Surge', p.id, true
FROM players p
WHERE NOT EXISTS (
    SELECT 1 FROM decks WHERE name = 'Water Surge' AND player_id = p.id
);

-- ============================================================
-- 2. Deck cards (60 cards per deck, with positions)
--    Pokémon (30): 3× Blastoise-EX, 4× Shellder, 2× Cloyster,
--                  3× Staryu, 2× Starmie, 4× Lapras, 3× Corsola,
--                  2× Panpour, 1× Simipour, 3× Froakie,
--                  2× Frogadier, 1× Greninja
--    Trainers (12): 1× Shauna, 2× Prof. Sycamore, 2× Prof.'s Letter,
--                   2× Super Potion, 1× Evosoda, 1× Great Ball,
--                   1× Max Revive, 1× Switch, 1× Muscle Band
--    Energy (18):   18× Water Energy
-- ============================================================
INSERT INTO deck_cards (deck_id, card_id, position)
SELECT d.id, c.card_id, c.pos
FROM decks d,
(VALUES
  -- Pokémon (30) — positions 0-29
  ('xy1-29',  0), ('xy1-29',  1), ('xy1-29',  2),                     -- 3× Blastoise-EX
  ('xy1-31',  3), ('xy1-31',  4), ('xy1-31',  5), ('xy1-31',  6),     -- 4× Shellder
  ('xy1-32',  7), ('xy1-32',  8),                                      -- 2× Cloyster
  ('xy1-33',  9), ('xy1-33', 10), ('xy1-33', 11),                     -- 3× Staryu
  ('xy1-34', 12), ('xy1-34', 13),                                      -- 2× Starmie
  ('xy1-35', 14), ('xy1-35', 15), ('xy1-35', 16), ('xy1-35', 17),     -- 4× Lapras
  ('xy1-36', 18), ('xy1-36', 19), ('xy1-36', 20),                     -- 3× Corsola
  ('xy1-37', 21), ('xy1-37', 22),                                      -- 2× Panpour
  ('xy1-38', 23),                                                      -- 1× Simipour
  ('xy1-39', 24), ('xy1-39', 25), ('xy1-39', 26),                     -- 3× Froakie
  ('xy1-40', 27), ('xy1-40', 28),                                      -- 2× Frogadier
  ('xy1-41', 29),                                                      -- 1× Greninja
  -- Trainers (12) — positions 30-41
  ('xy1-127', 30),                    -- 1× Shauna
  ('xy1-122', 31), ('xy1-122', 32),  -- 2× Professor Sycamore
  ('xy1-123', 33), ('xy1-123', 34),  -- 2× Professor's Letter
  ('xy1-128', 35), ('xy1-128', 36),  -- 2× Super Potion
  ('xy1-116', 37),                    -- 1× Evosoda
  ('xy1-118', 38),                    -- 1× Great Ball
  ('xy1-120', 39),                    -- 1× Max Revive
  ('xy1-147', 40),                    -- 1× Switch
  ('xy1-121', 41),                    -- 1× Muscle Band
  -- Energy (18) — positions 42-59
  ('xy1-134', 42), ('xy1-134', 43), ('xy1-134', 44), ('xy1-134', 45),
  ('xy1-134', 46), ('xy1-134', 47), ('xy1-134', 48), ('xy1-134', 49),
  ('xy1-134', 50), ('xy1-134', 51), ('xy1-134', 52), ('xy1-134', 53),
  ('xy1-134', 54), ('xy1-134', 55), ('xy1-134', 56), ('xy1-134', 57),
  ('xy1-134', 58), ('xy1-134', 59)
) AS c(card_id, pos)
WHERE d.name = 'Water Surge'
  AND NOT EXISTS (
      SELECT 1 FROM deck_cards dc WHERE dc.deck_id = d.id
  );
