-- Cuatro nuevas mascotas 3D optimizadas, servidas desde /pet-models/:
--   - Rayquaza (#384) y Umbreon (#197): ya existían en pet_catalog sin GLB → agregar path.
--   - Flareon (#136) y Mew (#151): nuevas entradas RARE / LEGENDARY.

UPDATE pet_catalog
SET glb_asset_path = '/pet-models/rayquaza.glb'
WHERE pokemon_number = 384;

UPDATE pet_catalog
SET glb_asset_path = '/pet-models/umbreon.glb'
WHERE pokemon_number = 197;

INSERT INTO pet_catalog (pokemon_name, pokemon_number, rarity, glb_asset_path, thumbnail_url, is_active)
VALUES
    ('Flareon', 136, 'RARE',      '/pet-models/flareon.glb', '/pet-models/thumbnails/flareon.png', true),
    ('Mew',     151, 'LEGENDARY', '/pet-models/mew.glb',     '/pet-models/thumbnails/mew.png',     true);
