CREATE TABLE pet_catalog (
    id          BIGSERIAL PRIMARY KEY,
    pokemon_name    VARCHAR(100) NOT NULL,
    pokemon_number  INTEGER,
    rarity          VARCHAR(20)  NOT NULL CHECK (rarity IN ('COMMON','RARE','LEGENDARY')),
    glb_asset_path  VARCHAR(300) NOT NULL,
    thumbnail_url   VARCHAR(300),
    is_active       BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE player_pets (
    id              BIGSERIAL PRIMARY KEY,
    player_id       BIGINT NOT NULL REFERENCES players(id),
    pet_catalog_id  BIGINT NOT NULL REFERENCES pet_catalog(id),
    acquired_at     TIMESTAMP NOT NULL DEFAULT NOW(),
    source          VARCHAR(20) NOT NULL CHECK (source IN ('WEBHOOK','ADMIN')),
    is_active_pet   BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_player_pets_player ON player_pets(player_id);

INSERT INTO pet_catalog (pokemon_name, pokemon_number, rarity, glb_asset_path, thumbnail_url) VALUES
    ('Pikachu',    25,  'COMMON',    '/assets/pets/pikachu.glb',    '/assets/pets/thumbnails/pikachu.png'),
    ('Eevee',      133, 'COMMON',    '/assets/pets/eevee.glb',      '/assets/pets/thumbnails/eevee.png'),
    ('Bulbasaur',  1,   'COMMON',    '/assets/pets/bulbasaur.glb',  '/assets/pets/thumbnails/bulbasaur.png'),
    ('Charmander', 4,   'COMMON',    '/assets/pets/charmander.glb', '/assets/pets/thumbnails/charmander.png'),
    ('Squirtle',   7,   'COMMON',    '/assets/pets/squirtle.glb',   '/assets/pets/thumbnails/squirtle.png'),
    ('Jigglypuff', 39,  'COMMON',    '/assets/pets/jigglypuff.glb', '/assets/pets/thumbnails/jigglypuff.png'),
    ('Psyduck',    54,  'COMMON',    '/assets/pets/psyduck.glb',    '/assets/pets/thumbnails/psyduck.png'),
    ('Snorlax',    143, 'COMMON',    '/assets/pets/snorlax.glb',    '/assets/pets/thumbnails/snorlax.png'),
    ('Togepi',     175, 'COMMON',    '/assets/pets/togepi.glb',     '/assets/pets/thumbnails/togepi.png'),
    ('Marill',     183, 'COMMON',    '/assets/pets/marill.glb',     '/assets/pets/thumbnails/marill.png'),
    ('Gengar',     94,  'RARE',      '/assets/pets/gengar.glb',     '/assets/pets/thumbnails/gengar.png'),
    ('Lucario',    448, 'RARE',      '/assets/pets/lucario.glb',    '/assets/pets/thumbnails/lucario.png'),
    ('Gardevoir',  282, 'RARE',      '/assets/pets/gardevoir.glb',  '/assets/pets/thumbnails/gardevoir.png'),
    ('Umbreon',    197, 'RARE',      '/assets/pets/umbreon.glb',    '/assets/pets/thumbnails/umbreon.png'),
    ('Dragonite',  149, 'RARE',      '/assets/pets/dragonite.glb',  '/assets/pets/thumbnails/dragonite.png'),
    ('Tyranitar',  248, 'RARE',      '/assets/pets/tyranitar.glb',  '/assets/pets/thumbnails/tyranitar.png'),
    ('Absol',      359, 'RARE',      '/assets/pets/absol.glb',      '/assets/pets/thumbnails/absol.png'),
    ('Charizard',  6,   'LEGENDARY', '/assets/pets/charizard.glb',  '/assets/pets/thumbnails/charizard.png'),
    ('Mewtwo',     150, 'LEGENDARY', '/assets/pets/mewtwo.glb',     '/assets/pets/thumbnails/mewtwo.png'),
    ('Rayquaza',   384, 'LEGENDARY', '/assets/pets/rayquaza.glb',   '/assets/pets/thumbnails/rayquaza.png');
