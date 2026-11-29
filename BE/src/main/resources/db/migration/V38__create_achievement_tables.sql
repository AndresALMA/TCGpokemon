CREATE TABLE achievements (
    id           BIGSERIAL PRIMARY KEY,
    code         VARCHAR(60) NOT NULL UNIQUE,
    name         VARCHAR(100) NOT NULL,
    description  VARCHAR(300),
    coins_reward INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE player_achievements (
    id             BIGSERIAL PRIMARY KEY,
    player_id      BIGINT NOT NULL REFERENCES players(id),
    achievement_id BIGINT NOT NULL REFERENCES achievements(id),
    earned_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (player_id, achievement_id)
);

CREATE INDEX idx_player_achievements_player ON player_achievements(player_id);

INSERT INTO achievements (code, name, description, coins_reward) VALUES
    ('FIRST_WIN',       'Primera Victoria',     'Gana tu primera partida.',          100),
    ('WIN_STREAK_3',    'Racha de 3',           'Gana 3 partidas consecutivas.',     150),
    ('REACH_10_WINS',   '10 Victorias',         'Acumula 10 victorias totales.',     200),
    ('REACH_50_WINS',   '50 Victorias',         'Acumula 50 victorias totales.',     500),
    ('FIRST_GAME',      'Bienvenido al Juego',  'Completa tu primera partida.',       50),
    ('WIN_FLAWLESS',    'Victoria Perfecta',    'Gana sin perder ni un Pokémon.',    250);
