-- Fix deck card positions to be 0-indexed for deck 1 (seeded in V19)
UPDATE deck_cards SET position = position - 1 WHERE deck_id = 1;

-- Add avatar column to players table
ALTER TABLE players ADD COLUMN IF NOT EXISTS avatar VARCHAR(255) DEFAULT NULL;
