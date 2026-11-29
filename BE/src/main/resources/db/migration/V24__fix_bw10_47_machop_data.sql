-- V24: Fix bw10-47 — seeded as "Ninetales" (V6__seed_bw10_complete_set.sql),
-- but the canonical pokemontcg.io API confirms bw10-47 is "Machop" (Common,
-- HP 60, Fighting, Basic, Low Kick [Fighting, Colorless] 30, Weakness
-- Psychic ×2, Retreat Colorless×3). Ninetales does not belong to the bw10
-- (Plasma Blast) set at all — the original V6 row was a placeholder/copy
-- error never corrected. bw10-47 was seeded as a stub: a `cards` row with
-- wrong name/rarity/artist and an empty `pokemon_cards` row (no hp/types/
-- attacks/etc.), so this migration both corrects the wrong fields and adds
-- the missing child rows.
--
-- This bug blocks Batch 01 (docs/superpowers/plans/2026-06-07-batch-01-minimum-playable-core.md),
-- whose card list expects a real Machop at bw10-47, matching this exact
-- printed data (also captured verbatim in card-certification/bw10.json).
-- Source of truth: https://api.pokemontcg.io/v2/cards/bw10-47 (read-only
-- audit lookup, 2026-06-07; sync pipeline untouched).

-- ============================================================
-- 1. Correct the base `cards` row (name, rarity, artist)
-- ============================================================
UPDATE cards
SET name = 'Machop',
    rarity = 'Common',
    artist = 'sui'
WHERE id = 'bw10-47';

-- ============================================================
-- 2. Correct the `pokemon_cards` row (hp, evolves_from)
-- ============================================================
UPDATE pokemon_cards
SET hp = 60,
    evolves_from = NULL
WHERE id = 'bw10-47';

-- ============================================================
-- 3. POKEMON TYPES (1 row)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT 'bw10-47', 'Fighting'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-47');

-- ============================================================
-- 4. POKEMON SUBTYPES (1 row)
-- ============================================================
INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT 'bw10-47', 'Basic'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-47');

-- ============================================================
-- 5. WEAKNESSES (1 row)
-- ============================================================
INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT 'bw10-47', 'Psychic', '×2'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-47');

-- ============================================================
-- 6. RETREAT COSTS (3 rows — Colorless, Colorless, Colorless)
-- ============================================================
INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-47', c.cost
FROM (VALUES ('Colorless'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-47');

-- ============================================================
-- 7. ATTACKS (1 row — fixed-damage only, no effect text)
-- ============================================================
INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Low Kick', '30', NULL, 'bw10-47'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-47' AND name = 'Low Kick');

-- ============================================================
-- 8. ATTACK COSTS (2 rows — Fighting, Colorless)
-- ============================================================
INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Fighting'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-47' AND a.name = 'Low Kick'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);
