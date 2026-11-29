-- V64: Fix image URL suffix for the three synthetic trainer cards added in V13.
-- V15 pointed them to real XY-era printings but used _hq.png, which does not
-- exist on images.pokemontcg.io. The correct large-image suffix is _hires.png.
--
--   xy1-147 (Switch)           → xy6/91_hires.png
--   xy1-148 (Lysandre)         → xy2/90_hires.png
--   xy1-149 (Pokémon Catcher)  → xy0/36_hires.png

UPDATE cards SET image_url = 'https://images.pokemontcg.io/xy6/91_hires.png' WHERE id = 'xy1-147';
UPDATE cards SET image_url = 'https://images.pokemontcg.io/xy2/90_hires.png' WHERE id = 'xy1-148';
UPDATE cards SET image_url = 'https://images.pokemontcg.io/xy0/36_hires.png' WHERE id = 'xy1-149';
