-- Unify the in-game currency: the player balance (previously "coins") and the
-- separate, unspendable inventory "credits" become a single currency: credits.
--
-- 1. Fold any accumulated inventory credits into the spendable balance so no
--    player loses what the battle pass / duplicate-card conversion granted them.
UPDATE players p
SET coins = p.coins + COALESCE((
    SELECT i.quantity
    FROM player_inventory_items i
    WHERE i.player_id = p.id
      AND i.item_type = 'CURRENCY'
      AND i.item_key = 'credits'
), 0);

-- 2. Drop the now-obsolete inventory currency rows.
DELETE FROM player_inventory_items
WHERE item_type = 'CURRENCY' AND item_key = 'credits';

-- 3. Rename the balance column to its unified name.
ALTER TABLE players RENAME COLUMN coins TO credits;
