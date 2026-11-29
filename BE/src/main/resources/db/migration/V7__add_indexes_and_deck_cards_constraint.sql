-- Index on cards.set_code for catalog filter queries
CREATE INDEX IF NOT EXISTS idx_cards_set_code ON cards(set_code);

-- Backfill NULL positions in deck_cards with sequential values per deck
WITH numbered AS (
    SELECT ctid,
           ROW_NUMBER() OVER (PARTITION BY deck_id ORDER BY ctid) - 1 AS rn
    FROM deck_cards
    WHERE position IS NULL
)
UPDATE deck_cards
SET position = numbered.rn
FROM numbered
WHERE deck_cards.ctid = numbered.ctid;

-- Enforce NOT NULL on position now that all rows have values
ALTER TABLE deck_cards ALTER COLUMN position SET NOT NULL;

-- Ensure no duplicate positions within the same deck
ALTER TABLE deck_cards ADD CONSTRAINT uq_deck_cards_deck_position UNIQUE (deck_id, position);
