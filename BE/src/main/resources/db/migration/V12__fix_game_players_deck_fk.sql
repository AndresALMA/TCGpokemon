-- game_players.deck_id was declared without ON DELETE SET NULL.
-- Deleting a deck that is referenced by a game_players row fails with a FK violation.
-- Fix: drop the old constraint and re-add it with ON DELETE SET NULL.

ALTER TABLE game_players
    DROP CONSTRAINT IF EXISTS game_players_deck_id_fkey;

ALTER TABLE game_players
    ADD CONSTRAINT game_players_deck_id_fkey
        FOREIGN KEY (deck_id) REFERENCES decks(id) ON DELETE SET NULL;
