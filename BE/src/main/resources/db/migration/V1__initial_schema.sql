-- V1: Initial schema matching JPA entities + Phase 1 new tables

-- ============================================================
-- CARD HIERARCHY (JOINED inheritance)
-- ============================================================

CREATE TABLE cards (
    id          VARCHAR(255) PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    supertype   VARCHAR(255) NOT NULL,
    rarity      VARCHAR(255),
    set_name    VARCHAR(255),
    set_code    VARCHAR(50),
    artist      VARCHAR(255),
    image_url   VARCHAR(512)
);

CREATE INDEX idx_cards_set_code ON cards(set_code);

CREATE TABLE pokemon_cards (
    id          VARCHAR(255) PRIMARY KEY REFERENCES cards(id) ON DELETE CASCADE,
    hp          INTEGER,
    evolves_from VARCHAR(255)
);

CREATE TABLE trainer_cards (
    id VARCHAR(255) PRIMARY KEY REFERENCES cards(id) ON DELETE CASCADE
);

CREATE TABLE energy_cards (
    id VARCHAR(255) PRIMARY KEY REFERENCES cards(id) ON DELETE CASCADE
);

-- ============================================================
-- POKEMON COLLECTION TABLES (@ElementCollection)
-- ============================================================

CREATE TABLE attacks (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    damage     VARCHAR(50),
    text       TEXT,
    pokemon_id VARCHAR(255) REFERENCES pokemon_cards(id) ON DELETE CASCADE
);

CREATE TABLE attack_costs (
    attack_id BIGINT REFERENCES attacks(id) ON DELETE CASCADE,
    cost      VARCHAR(100)
);

CREATE TABLE pokemon_types (
    pokemon_id VARCHAR(255) REFERENCES pokemon_cards(id) ON DELETE CASCADE,
    type       VARCHAR(100)
);

CREATE TABLE pokemon_subtypes (
    pokemon_id VARCHAR(255) REFERENCES pokemon_cards(id) ON DELETE CASCADE,
    subtype    VARCHAR(100)
);

CREATE TABLE pokemon_retreat_costs (
    pokemon_id VARCHAR(255) REFERENCES pokemon_cards(id) ON DELETE CASCADE,
    cost       VARCHAR(100)
);

CREATE TABLE pokemon_weaknesses (
    pokemon_id VARCHAR(255) REFERENCES pokemon_cards(id) ON DELETE CASCADE,
    type       VARCHAR(100),
    amount     VARCHAR(50)
);

CREATE TABLE pokemon_resistances (
    pokemon_id VARCHAR(255) REFERENCES pokemon_cards(id) ON DELETE CASCADE,
    type       VARCHAR(100),
    amount     VARCHAR(50)
);

CREATE TABLE pokemon_abilities (
    pokemon_id VARCHAR(255) REFERENCES pokemon_cards(id) ON DELETE CASCADE,
    name       VARCHAR(255),
    text       TEXT,
    type       VARCHAR(100)
);

-- ============================================================
-- TRAINER COLLECTION TABLES
-- ============================================================

CREATE TABLE trainer_subtypes (
    trainer_id VARCHAR(255) REFERENCES trainer_cards(id) ON DELETE CASCADE,
    subtype    VARCHAR(100)
);

CREATE TABLE trainer_rules (
    trainer_id VARCHAR(255) REFERENCES trainer_cards(id) ON DELETE CASCADE,
    rule       TEXT
);

-- ============================================================
-- ENERGY COLLECTION TABLES
-- ============================================================

CREATE TABLE energy_subtypes (
    energy_id VARCHAR(255) REFERENCES energy_cards(id) ON DELETE CASCADE,
    subtype   VARCHAR(100)
);

CREATE TABLE energy_rules (
    energy_id VARCHAR(255) REFERENCES energy_cards(id) ON DELETE CASCADE,
    rule      TEXT
);

-- ============================================================
-- PHASE 1: PLAYERS (must precede decks for FK)
-- ============================================================

CREATE TABLE players (
    id         BIGSERIAL PRIMARY KEY,
    username   VARCHAR(255) NOT NULL UNIQUE,
    email      VARCHAR(255) UNIQUE,
    created_at TIMESTAMP DEFAULT NOW()
);

-- ============================================================
-- DECKS
-- ============================================================

CREATE TABLE decks (
    id        BIGSERIAL PRIMARY KEY,
    name      VARCHAR(255) NOT NULL,
    player_id BIGINT REFERENCES players(id) ON DELETE SET NULL
);

CREATE INDEX idx_decks_player_id ON decks(player_id);

CREATE TABLE deck_cards (
    deck_id BIGINT       REFERENCES decks(id)  ON DELETE CASCADE,
    card_id VARCHAR(255) REFERENCES cards(id)  ON DELETE CASCADE
);

-- ============================================================
-- PHASE 1: GAME TABLES
-- ============================================================

CREATE TABLE games (
    id             BIGSERIAL PRIMARY KEY,
    status         VARCHAR(50) NOT NULL DEFAULT 'WAITING',
    state_snapshot JSONB,
    rng_seed       BIGINT,
    created_at     TIMESTAMP DEFAULT NOW(),
    updated_at     TIMESTAMP DEFAULT NOW()
);

CREATE INDEX idx_games_status ON games(status);

CREATE TABLE game_players (
    id              BIGSERIAL PRIMARY KEY,
    game_id         BIGINT NOT NULL REFERENCES games(id)   ON DELETE CASCADE,
    player_id       BIGINT          REFERENCES players(id),
    deck_id         BIGINT          REFERENCES decks(id),
    is_first_player BOOLEAN DEFAULT FALSE
);

CREATE TABLE game_action_log (
    id          BIGSERIAL PRIMARY KEY,
    game_id     BIGINT NOT NULL REFERENCES games(id) ON DELETE CASCADE,
    sequence    INTEGER NOT NULL,
    turn        INTEGER,
    player_id   BIGINT REFERENCES players(id),
    action_type VARCHAR(100),
    payload     JSONB,
    result      JSONB,
    created_at  TIMESTAMP DEFAULT NOW(),
    UNIQUE (game_id, sequence)
);

CREATE INDEX idx_game_action_log_game_id ON game_action_log(game_id, sequence);

-- Demo players for development
INSERT INTO players (username, email) VALUES
    ('player1', 'player1@pokemon.com'),
    ('player2', 'player2@pokemon.com');
