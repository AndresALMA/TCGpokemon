CREATE TABLE user_sessions (
    session_id VARCHAR(255) PRIMARY KEY,
    player_id BIGINT REFERENCES players(id),
    created_at TIMESTAMP
);
