-- V18: Add indexes on FK columns that are queried frequently but have no index
--
-- WHY: PostgreSQL does NOT automatically create indexes for foreign key columns
-- (unlike primary keys and unique constraints). The FK constraint only enforces
-- referential integrity via a sequential scan on the referenced table during
-- INSERT/DELETE. Without indexes, joins and WHERE clauses on these columns force
-- full sequential scans as data grows.
--
-- Columns reviewed from V1 schema and their status:
--   game_players.game_id       → FK, used in every lobby/join query — MISSING ✗
--   deck_cards.deck_id         → FK, used in every deck load query   — MISSING ✗
--   game_action_log.game_id    → already indexed (V1 idx_game_action_log_game_id) ✓
--   decks.player_id            → already indexed (V1 idx_decks_player_id) ✓
--   cards.set_code             → already indexed (V1 idx_cards_set_code) ✓
--   games.status               → already indexed (V1 idx_games_status) ✓

CREATE INDEX IF NOT EXISTS idx_game_players_game_id ON game_players(game_id);
CREATE INDEX IF NOT EXISTS idx_deck_cards_deck_id   ON deck_cards(deck_id);
