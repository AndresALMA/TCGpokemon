-- Align created_at and updated_at column constraints with JPA entity non-nullability constraints
UPDATE players SET created_at = NOW() WHERE created_at IS NULL;
UPDATE games SET created_at = NOW() WHERE created_at IS NULL;
UPDATE games SET updated_at = NOW() WHERE updated_at IS NULL;
UPDATE game_action_log SET created_at = NOW() WHERE created_at IS NULL;

ALTER TABLE players ALTER COLUMN created_at SET NOT NULL;
ALTER TABLE games ALTER COLUMN created_at SET NOT NULL;
ALTER TABLE games ALTER COLUMN updated_at SET NOT NULL;
ALTER TABLE game_action_log ALTER COLUMN created_at SET NOT NULL;

-- Drop redundant unique index on game_action_log(game_id, sequence) since UNIQUE constraint already creates it
DROP INDEX IF EXISTS idx_game_action_log_game_id;
