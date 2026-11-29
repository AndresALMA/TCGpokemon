-- Fase 3 (Mascotas 3D): códigos canjeables de figuras físicas.
-- Cada código pertenece a un lote (batch) generado para UN pet_catalog_id fijo
-- (un lote = N figuras físicas del mismo Pokémon). Single-use: una vez canjeado
-- queda is_redeemed = true y no puede volver a usarse.

CREATE TABLE pet_redeem_codes (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(20) NOT NULL UNIQUE,
    pet_catalog_id  BIGINT NOT NULL REFERENCES pet_catalog(id),
    batch           VARCHAR(50),
    is_redeemed     BOOLEAN NOT NULL DEFAULT FALSE,
    redeemed_by     BIGINT REFERENCES players(id),
    redeemed_at     TIMESTAMP,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_pet_redeem_codes_code ON pet_redeem_codes(code);
