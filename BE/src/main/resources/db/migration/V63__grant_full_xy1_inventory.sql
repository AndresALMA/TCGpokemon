-- V63: Grant all xy1 cards (4 copies each) to every existing player.
-- V61 only covered xy1-1..26 (and missed xy1-11). This migration completes
-- the set for all existing players. ON CONFLICT ensures idempotency.

INSERT INTO player_cards (player_id, card_id, quantity, updated_at)
SELECT p.id, c.id, 4, NOW()
FROM players p
CROSS JOIN cards c
WHERE c.set_code = 'xy1'
ON CONFLICT (player_id, card_id)
DO UPDATE SET
    quantity = GREATEST(player_cards.quantity, EXCLUDED.quantity),
    updated_at = NOW();
