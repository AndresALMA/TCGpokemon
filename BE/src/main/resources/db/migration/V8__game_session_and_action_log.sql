-- V8: Lobby/session support — reconcile games table with JPA entity and add seat ordering.
--
-- Context (C5 §5.1/§5.2): the GameEntity has always mapped a `game_id` business key
-- (UUID) that was missing from the V1 `games` table. With spring.jpa.hibernate.ddl-auto=validate
-- against PostgreSQL this would fail schema validation at boot. This migration adds the column
-- and a `seat` column on game_players so the create→join lobby flow can tell player 1 from player 2.

-- 1) games.game_id : business UUID used by the application layer (unique, not null).
ALTER TABLE games ADD COLUMN game_id VARCHAR(255);
UPDATE games SET game_id = CAST(id AS VARCHAR) WHERE game_id IS NULL;
ALTER TABLE games ALTER COLUMN game_id SET NOT NULL;
ALTER TABLE games ADD CONSTRAINT uq_games_game_id UNIQUE (game_id);

-- 2) games.version : optimistic-lock column (JPA @Version) guarding concurrent snapshot updates.
ALTER TABLE games ADD COLUMN version BIGINT;

-- 3) game_players.seat : 1 = creator (player 1), 2 = joiner (player 2).
ALTER TABLE game_players ADD COLUMN seat SMALLINT;
