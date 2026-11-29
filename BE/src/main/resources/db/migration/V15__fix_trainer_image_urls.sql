-- V15: Fix image URLs for Switch / Lysandre / Pokémon Catcher.
-- These three cards were added in V13 with custom IDs xy1-147..149 that don't
-- exist in the real XY Base Set (xy1 only goes to 146). The card IDs and effect
-- registry keys are intentionally kept as xy1-147/148/149; only the image_url
-- is corrected to point to the same card in its real XY-era printing so the
-- browser no longer receives a 404 for these three trainer images.
--
--   Switch         → Roaring Skies  xy6-91
--   Lysandre       → Flashfire      xy2-90
--   Pokémon Catcher → Kalos Starter Set xy0-36

UPDATE cards
SET image_url = 'https://images.pokemontcg.io/xy6/91_hq.png'
WHERE id = 'xy1-147';

UPDATE cards
SET image_url = 'https://images.pokemontcg.io/xy2/90_hq.png'
WHERE id = 'xy1-148';

UPDATE cards
SET image_url = 'https://images.pokemontcg.io/xy0/36_hq.png'
WHERE id = 'xy1-149';
