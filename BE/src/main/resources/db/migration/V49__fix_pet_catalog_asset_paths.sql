-- V37 sembró pet_catalog con paths placeholder (/assets/pets/*.glb) que nunca existieron.
-- Los assets reales entregados viven en /assets/ptcgl/pets/*.glb (Fase 1, Mascotas 3D).
-- Solo 6 de los 20 Pokémon tienen modelo 3D por ahora; el resto pasa a NULL para que
-- el frontend (pet-viewer) use el fallback de silueta en vez de un GLB roto.
ALTER TABLE pet_catalog ALTER COLUMN glb_asset_path DROP NOT NULL;

UPDATE pet_catalog SET glb_asset_path = NULL, thumbnail_url = NULL;

UPDATE pet_catalog
SET glb_asset_path = '/assets/ptcgl/pets/bulbasaur.glb',
    thumbnail_url  = '/assets/ptcgl/pets/thumbnails/bulbasaur.png'
WHERE pokemon_number = 1;

UPDATE pet_catalog
SET glb_asset_path = '/assets/ptcgl/pets/charmander.glb',
    thumbnail_url  = '/assets/ptcgl/pets/thumbnails/charmander.png'
WHERE pokemon_number = 4;

UPDATE pet_catalog
SET glb_asset_path = '/assets/ptcgl/pets/charizard.glb',
    thumbnail_url  = '/assets/ptcgl/pets/thumbnails/charizard.png'
WHERE pokemon_number = 6;

UPDATE pet_catalog
SET glb_asset_path = '/assets/ptcgl/pets/gengar.glb',
    thumbnail_url  = '/assets/ptcgl/pets/thumbnails/gengar.png'
WHERE pokemon_number = 94;

UPDATE pet_catalog
SET glb_asset_path = '/assets/ptcgl/pets/snorlax.glb',
    thumbnail_url  = '/assets/ptcgl/pets/thumbnails/snorlax.png'
WHERE pokemon_number = 143;

-- El export de Meshy AI ("Emerald Serpent") es Mewtwo (#150, LEGENDARY); clips
-- idle/greet/victory fusionados en un solo GLB (ver FE/scripts/merge-mewtwo-animations.mjs).
UPDATE pet_catalog
SET glb_asset_path = '/assets/ptcgl/pets/mewtwo.glb',
    thumbnail_url  = '/assets/ptcgl/pets/thumbnails/mewtwo.png'
WHERE pokemon_number = 150;
