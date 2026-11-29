-- V68: Fix deck_cards positions to be 0-based and contiguous.
-- Decks with position=-1 or gaps cause Hibernate PersistentList to throw
-- IndexOutOfBoundsException when loading the cards collection.
-- We drop the unique constraint first to avoid duplicate-key errors during
-- the in-place renumber (PostgreSQL checks UNIQUE per-row during UPDATE),
-- then restore it after positions are clean.

ALTER TABLE deck_cards DROP CONSTRAINT uq_deck_cards_deck_position;

WITH ranked AS (
    SELECT ctid,
           ROW_NUMBER() OVER (PARTITION BY deck_id ORDER BY position) - 1 AS new_position
    FROM deck_cards
)
UPDATE deck_cards dc
SET position = ranked.new_position
FROM ranked
WHERE dc.ctid = ranked.ctid
  AND dc.position != ranked.new_position;

ALTER TABLE deck_cards ADD CONSTRAINT uq_deck_cards_deck_position UNIQUE (deck_id, position);
