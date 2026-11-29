-- xy1 cards were seeded with _hq.png suffix which is not a valid pokemontcg.io URL format.
-- The correct large image format is _hires.png.
UPDATE cards
SET image_url = REPLACE(image_url, '_hq.png', '_hires.png')
WHERE image_url LIKE '%_hq.png';
