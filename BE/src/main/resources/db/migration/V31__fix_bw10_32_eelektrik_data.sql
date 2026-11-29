-- V26: Fix bw10-32 — seeded as "Zapdos" (V6__seed_bw10_complete_set.sql's
-- own comment admits its ~51 rows were "representative cards" picked without
-- checking real Plasma Blast card numbers). The canonical pokemontcg.io API
-- confirms bw10-32 is "Eelektrik" (Common, HP 80, Lightning, Stage 1 evolving
-- from Tynamo, Thunder Wave [Lightning] 20 / Headbutt [Colorless, Colorless]
-- 30, Weakness Fighting ×2, Retreat Colorless). This also completes the
-- printed evolution line: Tynamo (bw10-31, certified in Batch 01) ->
-- Eelektrik (bw10-32) -> Eelektross (bw10-33, already seeded correctly by
-- V10__seed_bw10_missing_cards.sql). Zapdos does not appear at #32 in the
-- real Plasma Blast set — the original V6 row was a placeholder never
-- corrected. bw10-32 was seeded as a stub: a `cards` row with the wrong
-- name/rarity/artist and an empty `pokemon_cards` row (no hp/types/attacks),
-- so this migration both corrects the wrong fields and adds the missing
-- child rows, following the exact pattern of V24 (bw10-47 Machop).
--
-- This bug blocks Batch 02 (docs/superpowers/plans/2026-06-08-batch-02-ola-reconciliation.md),
-- whose Cluster A expects a real Eelektrik at bw10-32, matching this exact
-- printed data (also captured verbatim in card-certification/bw10.json).
-- Source of truth: https://api.pokemontcg.io/v2/cards/bw10-32 (read-only
-- audit lookup, 2026-06-07; sync pipeline untouched).

-- ============================================================
-- 1. Correct the base `cards` row (name, rarity, artist)
-- ============================================================
UPDATE cards
SET name = 'Eelektrik',
    rarity = 'Common',
    artist = 'Hideki Ishikawa'
WHERE id = 'bw10-32';

-- ============================================================
-- 2. Correct the `pokemon_cards` row (hp, evolves_from)
-- ============================================================
UPDATE pokemon_cards
SET hp = 80,
    evolves_from = 'Tynamo'
WHERE id = 'bw10-32';

-- ============================================================
-- 3. POKEMON TYPES (1 row)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT 'bw10-32', 'Lightning'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-32');

-- ============================================================
-- 4. POKEMON SUBTYPES (1 row)
-- ============================================================
INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT 'bw10-32', 'Stage 1'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-32');

-- ============================================================
-- 5. WEAKNESSES (1 row)
-- ============================================================
INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT 'bw10-32', 'Fighting', '×2'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-32');

-- ============================================================
-- 6. RETREAT COSTS (1 row — Colorless)
-- ============================================================
INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-32', c.cost
FROM (VALUES ('Colorless')) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-32');

-- ============================================================
-- 7. ATTACKS (2 rows)
-- ============================================================
INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Thunder Wave', '20', 'Flip a coin. If heads, the Defending Pokémon is now Paralyzed.', 'bw10-32'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-32' AND name = 'Thunder Wave');

INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Headbutt', '30', NULL, 'bw10-32'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-32' AND name = 'Headbutt');

-- ============================================================
-- 8. ATTACK COSTS
-- ============================================================
INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Lightning')) AS c(cost)
WHERE a.pokemon_id = 'bw10-32' AND a.name = 'Thunder Wave'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-32' AND a.name = 'Headbutt'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);
