-- V49 dejó thumbnail_url = NULL para los 14 Pokémon sin modelo 3D (solo 6 tienen GLB).
-- Ahora todos tienen una thumbnail 2D (arte oficial) en /assets/ptcgl/pets/thumbnails/<name>.png
-- para que la tienda muestre una imagen en cada mascota. El glb_asset_path sigue NULL en estos
-- 14 (el tablero usa el fallback de silueta); solo agregamos la imagen del catálogo/tienda.

UPDATE pet_catalog SET thumbnail_url = '/assets/ptcgl/pets/thumbnails/pikachu.png'    WHERE pokemon_number = 25;
UPDATE pet_catalog SET thumbnail_url = '/assets/ptcgl/pets/thumbnails/eevee.png'      WHERE pokemon_number = 133;
UPDATE pet_catalog SET thumbnail_url = '/assets/ptcgl/pets/thumbnails/squirtle.png'   WHERE pokemon_number = 7;
UPDATE pet_catalog SET thumbnail_url = '/assets/ptcgl/pets/thumbnails/jigglypuff.png' WHERE pokemon_number = 39;
UPDATE pet_catalog SET thumbnail_url = '/assets/ptcgl/pets/thumbnails/psyduck.png'    WHERE pokemon_number = 54;
UPDATE pet_catalog SET thumbnail_url = '/assets/ptcgl/pets/thumbnails/togepi.png'     WHERE pokemon_number = 175;
UPDATE pet_catalog SET thumbnail_url = '/assets/ptcgl/pets/thumbnails/marill.png'     WHERE pokemon_number = 183;
UPDATE pet_catalog SET thumbnail_url = '/assets/ptcgl/pets/thumbnails/lucario.png'    WHERE pokemon_number = 448;
UPDATE pet_catalog SET thumbnail_url = '/assets/ptcgl/pets/thumbnails/gardevoir.png'  WHERE pokemon_number = 282;
UPDATE pet_catalog SET thumbnail_url = '/assets/ptcgl/pets/thumbnails/umbreon.png'    WHERE pokemon_number = 197;
UPDATE pet_catalog SET thumbnail_url = '/assets/ptcgl/pets/thumbnails/dragonite.png'  WHERE pokemon_number = 149;
UPDATE pet_catalog SET thumbnail_url = '/assets/ptcgl/pets/thumbnails/tyranitar.png'  WHERE pokemon_number = 248;
UPDATE pet_catalog SET thumbnail_url = '/assets/ptcgl/pets/thumbnails/absol.png'      WHERE pokemon_number = 359;
UPDATE pet_catalog SET thumbnail_url = '/assets/ptcgl/pets/thumbnails/rayquaza.png'   WHERE pokemon_number = 384;
