-- V30: Complete bw10-50 (Machamp) — seeded by V10__seed_bw10_missing_cards.sql
-- as a stub: only the base `cards` row (name 'Machamp', rarity 'Rare', artist
-- 'Kouki Saitou' — matching the live API, identity correct) and a bare
-- `pokemon_cards (id, hp, evolves_from)` row, with no types/subtypes/
-- weaknesses/retreat_costs/attacks/attack_costs. Same V10-stub gap class as
-- V25/V27/V28/V29.
--
-- Discovered during Batch 02 Task 2 (Cluster A reconciliation) while wiring
-- up bw10-50's "Knock Off" attack (registered against the existing
-- discardRandomOpponentHand primitive — see EffectRegistryFactory). Both of
-- the card's printed attacks are seeded here for data completeness, even
-- though only "Knock Off" has a registered effect: "Reinforced Lariat"
-- (+40 dmg if this Pokémon has a Pokémon Tool attached) needs a new
-- Tool-attachment-conditional-bonus-damage primitive that doesn't exist yet
-- — out of Batch 02 scope per docs/superpowers/plans/2026-06-08-batch-02-ola-
-- reconciliation.md ("any new primitive not already exercised by OLA 0–2 ...
-- belong to Batches 03–07"). The card stays BLOCKED until that primitive
-- lands; this migration only ensures its catalog data is correct and
-- complete so "Knock Off" can be exercised end-to-end now.
--
-- Source of truth for printed text: card-certification/bw10.json
-- (source.printedText, verbatim). The "type" field — absent from printedText,
-- same gap V25/V28/V29 documented — was sourced directly from
-- https://api.pokemontcg.io/v2/cards/bw10-50 (read-only audit lookup,
-- 2026-06-08; sync pipeline untouched): Machamp is Fighting-type, consistent
-- with its [Fighting, ...] attack costs.

-- ============================================================
-- 1. POKEMON TYPES (1 row)
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT 'bw10-50', 'Fighting'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-50');

-- ============================================================
-- 2. POKEMON SUBTYPES (1 row)
-- ============================================================
INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT 'bw10-50', 'Stage 2'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-50');

-- ============================================================
-- 3. WEAKNESSES (1 row)
-- ============================================================
INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT 'bw10-50', 'Psychic', '×2'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-50');

-- (No resistance — printedText prints no Resistance line for bw10-50.)

-- ============================================================
-- 4. RETREAT COSTS (3 rows — Colorless, Colorless, Colorless)
-- ============================================================
INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-50', c.cost
FROM (VALUES ('Colorless'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-50');

-- ============================================================
-- 5. ATTACKS (2 rows)
-- ============================================================
INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT v.name, v.damage, v.text, 'bw10-50'
FROM (VALUES
    ('Knock Off',         '60',   'Discard a random card from your opponent''s hand.'),
    ('Reinforced Lariat', '80+',  'If this Pokémon has a Pokémon Tool card attached to it, this attack does 40 more damage.')
) AS v(name, damage, text)
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-50' AND name = v.name);

-- ============================================================
-- 6. ATTACK COSTS (7 rows — Knock Off: Fighting, Colorless, Colorless;
--    Reinforced Lariat: Fighting, Fighting, Colorless, Colorless)
-- ============================================================
INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Fighting'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-50' AND a.name = 'Knock Off'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost FROM attacks a, (VALUES ('Fighting'), ('Fighting'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-50' AND a.name = 'Reinforced Lariat'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);
