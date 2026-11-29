-- Grants the initial shop inventory to existing players.
-- New players receive the same starter bonus from PlayerServiceImpl.

INSERT INTO player_inventory_items (player_id, item_type, item_key, quantity, updated_at)
SELECT p.id, 'CURRENCY', 'credits', 10000, CURRENT_TIMESTAMP
FROM players p
ON CONFLICT (player_id, item_type, item_key)
DO UPDATE SET
    quantity = GREATEST(player_inventory_items.quantity, EXCLUDED.quantity),
    updated_at = CURRENT_TIMESTAMP;

WITH starter_cards(card_id, quantity) AS (
    VALUES
        ('xy1-1', 4),
        ('xy1-2', 4),
        ('xy1-3', 4),
        ('xy1-4', 4),
        ('xy1-5', 4),
        ('xy1-6', 4),
        ('xy1-7', 4),
        ('xy1-8', 4),
        ('xy1-9', 4),
        ('xy1-10', 4),
        ('xy1-12', 4),
        ('xy1-13', 4),
        ('xy1-14', 4),
        ('xy1-15', 4),
        ('xy1-16', 4),
        ('xy1-17', 4),
        ('xy1-18', 4),
        ('xy1-19', 4),
        ('xy1-20', 4),
        ('xy1-21', 4),
        ('xy1-22', 4),
        ('xy1-23', 4),
        ('xy1-24', 4),
        ('xy1-25', 4),
        ('xy1-26', 4)
)
INSERT INTO player_cards (player_id, card_id, quantity, updated_at)
SELECT p.id, sc.card_id, sc.quantity, CURRENT_TIMESTAMP
FROM players p
CROSS JOIN starter_cards sc
JOIN cards c ON c.id = sc.card_id
ON CONFLICT (player_id, card_id)
DO UPDATE SET
    quantity = GREATEST(player_cards.quantity, EXCLUDED.quantity),
    updated_at = CURRENT_TIMESTAMP;
