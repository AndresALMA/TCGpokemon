-- V71: Persist in-game chat messages for the duration of a live match
--
-- WHY: Until now the chat was fire-and-forget — ChatController relayed each message
-- over WebSocket and never stored it. The frontend kept messages only in a component
-- signal, so closing/reopening the chat panel (or a reconnect) lost the whole history.
-- The move log (game_action_log) is already persisted and replayed; chat now follows
-- the same pattern so both players always see the full conversation of the match.
--
-- LIFECYCLE: rows live only while the game is in progress. The chat service purges a
-- game's messages once it reaches FINISHED, so the conversation is intentionally gone
-- when the match ends. ON DELETE CASCADE also drops them if the game row is deleted.

CREATE TABLE game_chat_message (
    id         BIGSERIAL PRIMARY KEY,
    game_id    BIGINT NOT NULL REFERENCES games(id) ON DELETE CASCADE,
    player_id  BIGINT REFERENCES players(id),
    username   VARCHAR(100) NOT NULL,
    text       VARCHAR(280) NOT NULL,
    sent_at    TIMESTAMP NOT NULL DEFAULT NOW()
);

-- History is always read ordered by time for a single game.
CREATE INDEX idx_game_chat_message_game_id ON game_chat_message(game_id, sent_at);
