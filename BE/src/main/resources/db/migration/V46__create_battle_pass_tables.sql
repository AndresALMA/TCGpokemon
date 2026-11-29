CREATE TABLE battle_pass_progress (
    id              BIGSERIAL PRIMARY KEY,
    player_id       BIGINT NOT NULL UNIQUE REFERENCES players(id) ON DELETE CASCADE,
    season_id       VARCHAR(100) NOT NULL,
    level           INTEGER NOT NULL DEFAULT 1 CHECK (level BETWEEN 1 AND 100),
    xp              INTEGER NOT NULL DEFAULT 0 CHECK (xp >= 0),
    premium         BOOLEAN NOT NULL DEFAULT TRUE,
    ends_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    daily_reset_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE battle_pass_quests (
    id              BIGSERIAL PRIMARY KEY,
    progress_id     BIGINT NOT NULL REFERENCES battle_pass_progress(id) ON DELETE CASCADE,
    quest_code      VARCHAR(80) NOT NULL,
    action_type     VARCHAR(80) NOT NULL,
    description     VARCHAR(255) NOT NULL,
    target          INTEGER NOT NULL CHECK (target > 0),
    current_value   INTEGER NOT NULL DEFAULT 0 CHECK (current_value >= 0),
    xp_reward       INTEGER NOT NULL CHECK (xp_reward > 0),
    completed       BOOLEAN NOT NULL DEFAULT FALSE,
    expires_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    UNIQUE (progress_id, quest_code)
);

CREATE TABLE battle_pass_reward_claims (
    id              BIGSERIAL PRIMARY KEY,
    progress_id     BIGINT NOT NULL REFERENCES battle_pass_progress(id) ON DELETE CASCADE,
    season_id       VARCHAR(100) NOT NULL,
    reward_level    INTEGER NOT NULL CHECK (reward_level BETWEEN 1 AND 100),
    reward_type     VARCHAR(40) NOT NULL,
    reward_amount   INTEGER,
    reward_key      VARCHAR(120),
    claimed_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (progress_id, season_id, reward_level)
);

CREATE TABLE player_inventory_items (
    id          BIGSERIAL PRIMARY KEY,
    player_id   BIGINT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    item_type   VARCHAR(40) NOT NULL,
    item_key    VARCHAR(120) NOT NULL,
    quantity    INTEGER NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (player_id, item_type, item_key)
);

CREATE TABLE player_cards (
    id          BIGSERIAL PRIMARY KEY,
    player_id   BIGINT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    card_id     VARCHAR(255) NOT NULL REFERENCES cards(id) ON DELETE CASCADE,
    quantity    INTEGER NOT NULL DEFAULT 0 CHECK (quantity BETWEEN 0 AND 4),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (player_id, card_id)
);

CREATE TABLE battle_pass_action_events (
    id           BIGSERIAL PRIMARY KEY,
    progress_id  BIGINT NOT NULL REFERENCES battle_pass_progress(id) ON DELETE CASCADE,
    event_key    VARCHAR(180) NOT NULL,
    action_type  VARCHAR(80) NOT NULL,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (progress_id, event_key)
);

CREATE INDEX idx_battle_pass_quests_progress ON battle_pass_quests(progress_id);
CREATE INDEX idx_battle_pass_claims_progress ON battle_pass_reward_claims(progress_id);
CREATE INDEX idx_player_cards_player ON player_cards(player_id);
CREATE INDEX idx_inventory_player ON player_inventory_items(player_id);
