-- V49 estableció los paths en /assets/ptcgl/pets/*.glb (directorio ignorado por git).
-- Los modelos optimizados se mueven a /pet-models/ (versionado en el repo).
-- Los thumbnails también se actualizan al nuevo directorio.

UPDATE pet_catalog
SET glb_asset_path = REPLACE(glb_asset_path, '/assets/ptcgl/pets/', '/pet-models/')
WHERE glb_asset_path LIKE '/assets/ptcgl/pets/%';

UPDATE pet_catalog
SET thumbnail_url = REPLACE(thumbnail_url, '/assets/ptcgl/pets/thumbnails/', '/pet-models/thumbnails/')
WHERE thumbnail_url LIKE '/assets/ptcgl/pets/thumbnails/%';
