INSERT INTO player_cards (player_id, card_id, quantity, updated_at)
SELECT p.id, c.id, 4, NOW()
FROM players p
CROSS JOIN cards c
WHERE c.supertype = 'Energy'
ON CONFLICT (player_id, card_id)
DO UPDATE SET
    quantity = GREATEST(player_cards.quantity, EXCLUDED.quantity),
    updated_at = NOW();
