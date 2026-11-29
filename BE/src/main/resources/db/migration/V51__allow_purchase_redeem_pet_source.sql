-- V37 creó player_pets.source con CHECK (source IN ('WEBHOOK','ADMIN')).
-- La tienda de mascotas (Fase 4) inserta source = 'PURCHASE' (y Fase 3 usará 'REDEEM'),
-- lo que violaba el CHECK y devolvía 409 al comprar. Ampliamos el CHECK para incluir ambos.
-- Migración nueva (V37 ya aplicada es inmutable). El constraint inline de V37 se autogenera
-- como player_pets_source_check en PostgreSQL.

ALTER TABLE player_pets DROP CONSTRAINT IF EXISTS player_pets_source_check;

ALTER TABLE player_pets
    ADD CONSTRAINT player_pets_source_check
    CHECK (source IN ('WEBHOOK', 'ADMIN', 'PURCHASE', 'REDEEM'));
