-- V54: Fix Charizard EX Fire deck positions to dense 0-based, regardless of
-- their current state.
-- V19 used 1-based positions (1-60), but Hibernate's @OrderColumn defaults to
-- base=0. V34 already shifted player 1's deck to 0-based; V40 (seeded for
-- player 2 after V34 ran) copied those already-0-based positions, so a flat
-- "position - 1" shift double-shifts player 2's deck. Some decks may also
-- carry pre-existing duplicate/gap positions unrelated to that ordering bug.
-- Re-rank every row by its current position (ties broken by ctid) and assign
-- dense positions 0..N-1, via a temporary negative offset so the unique
-- constraint (deck_id, position) is never violated mid-update.
-- V42 already fixed the same issue for "Starter Set" decks.

WITH ranked AS (
    SELECT dc.ctid AS row_ctid,
           ROW_NUMBER() OVER (PARTITION BY dc.deck_id ORDER BY dc.position, dc.ctid) AS rn
    FROM deck_cards dc
    JOIN decks d ON d.id = dc.deck_id
    WHERE d.name = 'Charizard EX Fire'
)
UPDATE deck_cards
SET position = -ranked.rn
FROM ranked
WHERE deck_cards.ctid = ranked.row_ctid;

UPDATE deck_cards
SET position = -position - 1
WHERE deck_id IN (SELECT id FROM decks WHERE name = 'Charizard EX Fire')
  AND position < 0;
