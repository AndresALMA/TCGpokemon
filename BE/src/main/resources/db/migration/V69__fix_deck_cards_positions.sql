-- V69: Fix deck_cards positions to be 0-based and contiguous.
-- V68 attempted this but failed because PostgreSQL checks the unique constraint
-- uq_deck_cards_deck_position per-row during UPDATE, causing duplicate-key errors
-- when renumbering overlapping positions. We drop the constraint first, renumber
-- all positions with ROW_NUMBER(), then restore the constraint.

ALTER TABLE deck_cards DROP CONSTRAINT IF EXISTS uq_deck_cards_deck_position;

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
